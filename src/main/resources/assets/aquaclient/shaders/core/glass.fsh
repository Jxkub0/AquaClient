#version 330
#extension GL_ARB_separate_shader_objects : require

// 55N Glass. Bodies sample an edge mask (red = how close to a box edge) and are almost clear
// between their glowing edges; items and gear (ITEM) keep their shape from their own texture,
// with brighter parts a little more solid. Both get a rim that brightens toward grazing angles,
// a small highlight from above, and back faces seen through the front drawn fainter.

#include <minecraft:fog.glsl>
#include <minecraft:dynamictransforms.glsl>
#include <minecraft:oit.glsl>

uniform sampler2D Sampler0;

layout(location = 0) in float sphericalVertexDistance;
layout(location = 1) in float cylindricalVertexDistance;
layout(location = 2) in vec4 tintColor;
layout(location = 3) in vec4 lightColor;
layout(location = 4) in vec2 uv;
layout(location = 5) in vec3 eyeNormal;
layout(location = 6) in vec3 eyePos;
layout(location = 7) in float shade;

#ifndef OIT_ALPHA_ONLY
layout(location = 0) out vec4 fragColor;
#endif

const vec3 HIGHLIGHT_DIR = vec3(-0.35, 0.8, 0.45);

void main() {
    vec4 texel = texture(Sampler0, uv);

#ifdef GUI
    vec3 toEye = vec3(0.0, 0.0, 1.0);
#else
    vec3 toEye = normalize(-eyePos);
#endif
    vec3 normal = normalize(eyeNormal);
    float facing = dot(normal, toEye);
    float backFace = step(facing, 0.0);
    normal *= (backFace > 0.5) ? -1.0 : 1.0;
    float rim = pow(1.0 - abs(facing), 2.2);

#ifdef ARMOR
    // Armor keeps its own look (shape, colors, trims), just see-through like stained glass
    if (texel.a < 0.1) discard;
    float brightness = dot(texel.rgb, vec3(0.299, 0.587, 0.114));
    float edge = 0.0;
    float pane = 0.34 + 0.22 * brightness;
    vec3 glassTint = texel.rgb * tintColor.rgb;
#elif defined(ITEM)
    if (texel.a < 0.1) discard;
    float brightness = dot(texel.rgb, vec3(0.299, 0.587, 0.114));
    float edge = 0.0;
#ifdef GUI
    float pane = 0.42 + 0.3 * brightness;
#else
    float pane = 0.2 + 0.28 * brightness;
#endif
    vec3 glassTint = mix(vec3(0.9, 0.95, 1.0), tintColor.rgb, 0.3);
#else
    if (texel.a < 0.5) discard;
    float edge = texel.r;
    float pane = 0.09;
    vec3 glassTint = tintColor.rgb;
#endif

    float highlight = pow(max(0.0, dot(reflect(-toEye, normal), normalize(HIGHLIGHT_DIR))), 18.0) * (1.0 - backFace);
    float alpha = pane * (1.0 - 0.55 * backFace)
            + 0.28 * rim
            + 0.9 * edge * (1.0 - 0.75 * backFace)
            + 0.3 * highlight;
#ifdef ARMOR
    vec3 color = mix(glassTint, vec3(1.0), clamp(0.15 + 0.45 * rim + highlight, 0.0, 1.0));
#else
    vec3 color = mix(glassTint, vec3(1.0), clamp(0.2 + 0.5 * rim + edge + highlight, 0.0, 1.0));
#endif
    color *= mix(vec3(1.0), lightColor.rgb, 0.5);
    color += 0.05 * shade;

    vec4 result = vec4(color, clamp(alpha, 0.0, 1.0) * tintColor.a * ColorModulator.a);
#ifdef OIT_ALPHA_ONLY
    executeAlphaOnlyPhase(gl_FragCoord.z, result.a);
#else
    vec4 fog = FogColor;
#ifdef OIT_ACCUMULATE
    result = sampleColorForAccumulation(result);
    fog.rgb *= result.a;
#endif
    fragColor = apply_fog(result, sphericalVertexDistance, cylindricalVertexDistance,
            FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, fog);
#endif
}
