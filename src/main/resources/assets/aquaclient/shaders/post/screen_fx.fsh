#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D SceneSampler;
uniform sampler2D HistorySampler;

layout(std140) uniform ScreenFx {
    vec4 Tone;  // brightness, contrast, saturation, warmth
    vec4 Tint;  // rgb, strength
    vec4 Extra; // vignette, share of the previous frame
};

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

void main() {
    vec3 color = texture(SceneSampler, texCoord).rgb;
    color = (color - 0.5) * Tone.y + 0.5 + Tone.x;
    float luma = dot(color, vec3(0.2126, 0.7152, 0.0722));
    color = mix(vec3(luma), color, Tone.z);
    color *= vec3(1.0 + 0.2 * Tone.w, 1.0, 1.0 - 0.2 * Tone.w);
    color = mix(color, Tint.rgb * (0.25 + luma), Tint.a);
    vec2 off = texCoord - 0.5;
    color *= 1.0 - Extra.x * smoothstep(0.1, 0.6, dot(off, off) * 1.2);
    fragColor = vec4(mix(clamp(color, 0.0, 1.0), texture(HistorySampler, texCoord).rgb, Extra.y), 1.0);
}
