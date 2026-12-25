#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:oit.glsl>
#ifdef AFFECTED_BY_FOG_AND_LIGHT
#include <minecraft:fog.glsl>
layout(location = 0) in float sphericalVertexDistance;
layout(location = 1) in float cylindricalVertexDistance;
#endif

uniform sampler2D Sampler0;
layout(location = 2) in vec4 vertexColor;
layout(location = 3) in vec2 texel;
layout(location = 4) in vec2 corner;
#ifndef OIT_ALPHA_ONLY
layout(location = 0) out vec4 fragColor;
#endif

// GlyphRenderState binds NEAREST for the whole sheet. Interpolate the three
// distances before taking the median, without changing adjacent bitmap glyphs.
vec3 distances(vec2 size) {
    vec2 p = texel - 0.5;
    vec2 w = fract(p);
    // The one-texel gap between atlas cells can contain undefined data.
    ivec2 origin = ivec2(round(texel - corner * size));
    ivec2 base = ivec2(floor(p));
    ivec2 lo = max(base, origin);
    ivec2 hi = min(base + 1, origin + ivec2(size) - 1);
    return mix(mix(texelFetch(Sampler0, lo, 0).rgb, texelFetch(Sampler0, ivec2(hi.x, lo.y), 0).rgb, w.x),
               mix(texelFetch(Sampler0, ivec2(lo.x, hi.y), 0).rgb, texelFetch(Sampler0, hi, 0).rgb, w.x), w.y);
}

void main() {
    vec2 span = max(fwidth(texel), vec2(1e-8));
    vec3 d = distances(round(span / max(fwidth(corner), vec2(1e-8))));
    float median = max(min(d.r, d.g), min(max(d.r, d.g), d.b));
    // The MSDF encodes an eight-texel distance range.
    float range = max(0.5 * dot(vec2(8.0), 1.0 / span), 1.0);
    vec4 color = vertexColor;
    color.a *= clamp((median - 0.5) * range + 0.5, 0.0, 1.0);
    if (color.a < 0.005) discard;
#ifdef OIT_ALPHA_ONLY
    executeAlphaOnlyPhase(gl_FragCoord.z, color.a);
#else
    #ifdef AFFECTED_BY_FOG_AND_LIGHT
    color = apply_fog(color, sphericalVertexDistance, cylindricalVertexDistance,
                      FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
    #endif
    #ifdef OIT_ACCUMULATE
    color = sampleColorForAccumulation(color);
    #endif
    fragColor = color;
#endif
}
