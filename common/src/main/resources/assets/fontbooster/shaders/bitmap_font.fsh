#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D Sampler0;

layout(location = 0) in vec4 glyphColor;
layout(location = 1) in vec2 texel;
layout(location = 2) in vec2 corner;
layout(location = 0) out vec4 fragColor;

vec4 premultiplied(ivec2 p) {
    vec4 sampleColor = texelFetch(Sampler0, p, 0);
    return vec4(sampleColor.rgb * sampleColor.a, sampleColor.a);
}

void main() {
    // Only blend across a texel boundary if the screen pixel straddles it.
    vec2 span = fwidth(texel);
    vec2 footprint = clamp(span, 0.0001, 1.0);
    vec2 boundary = round(texel);
    vec2 weight = clamp((texel - boundary) / footprint + 0.5, 0.0, 1.0);

    // Both coordinates undergo the same transform. Their derivative ratio gives
    // the glyph size in texels, so even a shifted shadow cannot read atlas padding.
    vec2 size = round(span / fwidth(corner));
    ivec2 origin = ivec2(round(texel - corner * size));
    ivec2 lo = max(ivec2(boundary) - 1, origin);
    ivec2 hi = min(ivec2(boundary), origin + ivec2(size) - 1);

    vec4 tl = premultiplied(lo);
    vec4 tr = premultiplied(ivec2(hi.x, lo.y));
    vec4 bl = premultiplied(ivec2(lo.x, hi.y));
    vec4 br = premultiplied(hi);
    vec4 top = mix(tl, tr, weight.x);
    vec4 bottom = mix(bl, br, weight.x);
    vec4 color = mix(top, bottom, weight.y);
    if (color.a <= 0.0) discard;

    // Apply the contrast curve to the sampled mask, before text tint and opacity.
    // Keep authored translucency and avoid thickening strokes during minification.
    vec4 alpha = vec4(tl.a, tr.a, bl.a, br.a);
    float coverage = color.a;
    if (all(equal(alpha, round(alpha)))) {
        float magnification = 1.0 - smoothstep(0.7, 1.0, max(span.x, span.y));
        coverage = mix(coverage, smoothstep(0.3, 0.5, coverage), magnification);
    }
    fragColor = vec4(color.rgb / color.a, coverage) * glyphColor;
}
