#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;
uniform sampler2D DepthSampler;
uniform sampler2D SpreadSampler;

layout(std140) uniform HandAuraConfig {
    vec4 Color;
    // Reach (pixels), strength, hand tint, outline width (pixels)
    vec4 Params;
    // Sheen position across the screen (below 0 when off), rim strength, rim width (pixels), unused
    vec4 Effects;
    vec4 SheenColor;
};

bool isHand(ivec2 p, ivec2 size) {
    return texelFetch(DepthSampler, clamp(p, ivec2(0), size - 1), 0).r > 0.0;
}

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

void main() {
    vec4 scene = texture(InSampler, texCoord);
    ivec2 size = textureSize(DepthSampler, 0);
    ivec2 at = ivec2(gl_FragCoord.xy);
    int reach = int(Params.x);
    vec3 color = scene.rgb;

    if (texelFetch(DepthSampler, at, 0).r > 0.0) {
        // On the hand itself: an optional tint, and a band of light sweeping across now and then
        color = mix(color, Color.rgb * (0.6 + 0.4 * dot(color, vec3(0.333))), Params.z);
        // Rim: light along the inside of the silhouette, strongest right at the edge
        if (Effects.y > 0.0) {
            int width = max(1, int(Effects.z));
            float edge = 0.0;
            for (int d = 1; d <= width && edge == 0.0; d++) {
                bool open = !isHand(at + ivec2(d, 0), size) || !isHand(at - ivec2(d, 0), size)
                        || !isHand(at + ivec2(0, d), size) || !isHand(at - ivec2(0, d), size);
                if (open) edge = 1.0 - float(d - 1) / float(width);
            }
            color += Color.rgb * edge * Effects.y;
        }
        if (Effects.x >= 0.0) {
            float across = texCoord.x * 0.8 + texCoord.y * 0.6;
            float band = 1.0 - smoothstep(0.0, 0.07, abs(across - Effects.x));
            color += band * 0.4 * SheenColor.rgb;
        }
        fragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
        return;
    }

    // Distance to the nearest hand pixel: each row's nearest (from the first pass) combined down the column
    float best = 1e9;
    for (int dy = -reach; dy <= reach; dy++) {
        ivec2 p = ivec2(at.x, clamp(at.y + dy, 0, size.y - 1));
        float row = texelFetch(SpreadSampler, p, 0).r;
        if (row > 0.999) continue;
        float dx = floor(row * float(reach + 1) + 0.5);
        best = min(best, dx * dx + float(dy * dy));
    }
    float dist = sqrt(best);
    if (dist <= Params.x) {
        float falloff = 1.0 - dist / max(Params.x, 1.0);
        float glow = falloff * falloff * Params.y;
        color += Color.rgb * glow;
        // A crisp line right round the edge
        if (Params.w > 0.0) {
            float line = 1.0 - smoothstep(Params.w - 0.5, Params.w + 0.75, dist);
            color = mix(color, mix(Color.rgb, vec3(1.0), 0.25), line * min(1.0, Params.y + 0.2));
        }
    }
    fragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
