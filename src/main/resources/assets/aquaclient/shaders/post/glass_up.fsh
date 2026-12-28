#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:globals.glsl>

uniform sampler2D InSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

// Back to full size. After a wide blur nothing is left of the small copy's grid; after a narrow one four samples
// between its pixels hide it.
void main() {
    if (MenuBlurRadius >= 4) {
        fragColor = vec4(texture(InSampler, texCoord).rgb, 1.0);
        return;
    }
    vec2 step = 0.5 / InSize;
    fragColor = vec4((texture(InSampler, texCoord + step).rgb + texture(InSampler, texCoord - step).rgb
        + texture(InSampler, texCoord + vec2(step.x, -step.y)).rgb + texture(InSampler, texCoord + vec2(-step.x, step.y)).rgb) / 4.0, 1.0);
}
