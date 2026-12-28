#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;
uniform sampler2D PrevSampler;

layout(std140) uniform MotionBlurConfig {
    vec4 Blur; // x: share of the previous frame
};

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

void main() {
    vec4 current = texture(InSampler, texCoord);
    vec4 previous = texture(PrevSampler, texCoord);
    // The trail starts out empty (cleared to transparent) until a frame has been kept in it
    float amount = previous.a > 0.0 ? Blur.x : 0.0;
    fragColor = vec4(mix(current.rgb, previous.rgb, amount), 1.0);
}
