#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;

layout(std140) uniform ColorGradingConfig {
    // Brightness (added), contrast, saturation (both multipliers), warmth (-1 cold to 1 warm)
    vec4 Grade;
    // Vibrance (-1 to 1), tint (-1 green to 1 magenta), vignette (0 to 1), unused
    vec4 Look;
};

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

const vec3 LUMA = vec3(0.2126, 0.7152, 0.0722);

void main() {
    vec3 color = texture(InSampler, texCoord).rgb;

    color += Grade.x;
    color = (color - 0.5) * Grade.y + 0.5;

    float luma = dot(color, LUMA);
    color = mix(vec3(luma), color, Grade.z);
    // Vibrance lifts dull colors more than ones that are already strong, so skin and sky don't blow out
    float chroma = max(color.r, max(color.g, color.b)) - min(color.r, min(color.g, color.b));
    color = mix(vec3(luma), color, 1.0 + Look.x * (1.0 - clamp(chroma, 0.0, 1.0)));

    color += vec3(0.07, 0.015, -0.07) * Grade.w;
    color += vec3(0.035, -0.05, 0.035) * Look.y;

    // Darkens the corners, a little more along the long side of the screen
    vec2 fromCenter = (texCoord - 0.5) * vec2(1.0, 0.8);
    color *= 1.0 - Look.z * smoothstep(0.2, 0.75, length(fromCenter));

    fragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
