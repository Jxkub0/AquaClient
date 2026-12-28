#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

// Back to full size; four samples between the pixels of the small copy hide its grid.
void main() {
    vec2 step = 0.5 / InSize;
    fragColor = vec4((texture(InSampler, texCoord + step).rgb + texture(InSampler, texCoord - step).rgb
        + texture(InSampler, texCoord + vec2(step.x, -step.y)).rgb + texture(InSampler, texCoord + vec2(-step.x, step.y)).rgb) / 4.0, 1.0);
}
