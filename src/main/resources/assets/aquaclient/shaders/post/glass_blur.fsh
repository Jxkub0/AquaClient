#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:globals.glsl>

uniform sampler2D InSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(std140) uniform GlassBlur {
    vec2 BlurDir;
    float Strength;
};

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

// Works on a small copy of the screen, so few samples reach far. Those next to the middle count most.
void main() {
    vec2 texel = BlurDir / OutSize;
    float reach = max(1.0, float(MenuBlurRadius) * Strength * OutSize.y / ScreenSize.y);
    int count = int(clamp(ceil(reach), 1.0, 12.0));
    float pace = reach / float(count), total = 0.0;
    vec3 sum = vec3(0.0);
    for (int i = -count; i <= count; i++) {
        float weight = 1.0 - abs(float(i)) / float(count + 1);
        sum += texture(InSampler, texCoord + texel * float(i) * pace).rgb * weight;
        total += weight;
    }
    fragColor = vec4(sum / total, 1.0);
}
