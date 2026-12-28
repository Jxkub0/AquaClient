#version 330
#extension GL_ARB_separate_shader_objects : require

// First half of finding how far each pixel is from the hand: the distance to the nearest hand pixel
// in the same row, within Reach. The second pass looks along the column to finish it off.
// The hand is drawn after the depth buffer is cleared, so anything but the far plane (0.0, depth runs backwards) is hand.

uniform sampler2D DepthSampler;

layout(std140) uniform HandAuraConfig {
    vec4 Color;
    // Reach (pixels), strength, hand tint, outline width (pixels)
    vec4 Params;
    // Sheen position across the screen (below 0 when off), rim strength, rim width (pixels), unused
    vec4 Effects;
    vec4 SheenColor;
};

layout(location = 0) out vec4 fragColor;

void main() {
    ivec2 size = textureSize(DepthSampler, 0);
    ivec2 at = ivec2(gl_FragCoord.xy);
    int reach = int(Params.x);
    float nearest = float(reach + 1);
    for (int dx = -reach; dx <= reach; dx++) {
        ivec2 p = ivec2(clamp(at.x + dx, 0, size.x - 1), at.y);
        if (texelFetch(DepthSampler, p, 0).r > 0.0) nearest = min(nearest, abs(float(dx)));
    }
    // Stored as a fraction of reach + 1, so 1.0 means nothing found
    fragColor = vec4(nearest / float(reach + 1), 0.0, 0.0, 1.0);
}
