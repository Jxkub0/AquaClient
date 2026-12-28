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

// Works on a small copy of the screen, so few samples reach far. Those next to the middle count most; every sample is
// taken between two pixels, in proportion to what they count, so the texture unit reads both for the price of one.
void main() {
    vec2 texel = BlurDir / OutSize;
    float reach = max(1.0, float(MenuBlurRadius) * Strength * OutSize.y / ScreenSize.y);
    int count = int(clamp(ceil(reach), 1.0, 12.0));
    float pace = reach / float(count), last = float(count + 1), total = 1.0;
    vec3 sum = texture(InSampler, texCoord).rgb;
    for (int i = 1; i <= count; i += 2) {
        float near = 1.0 - float(i) / last, far = 1.0 - float(i + 1) / last, weight = near + far;
        vec2 step = texel * pace * (float(i) + far / weight);
        sum += (texture(InSampler, texCoord + step).rgb + texture(InSampler, texCoord - step).rgb) * weight;
        total += 2.0 * weight;
    }
    fragColor = vec4(sum / total, 1.0);
}
