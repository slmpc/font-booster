#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec2 UV0;
layout(location = 2) in vec4 Color;

layout(location = 0) out vec4 glyphColor;
layout(location = 1) out vec2 texel;
layout(location = 2) out vec2 corner;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    glyphColor = Color * ColorModulator;

    // FontTexture packs 256x256 sheets and nudges both UV edges inward by 0.01 texel.
    // Recover the exact grid and the quad's local coordinates before interpolation.
    vec2 uv = UV0 * 256.0;
    texel = round(uv);
    corner = step(0.5, fract(uv));
}
