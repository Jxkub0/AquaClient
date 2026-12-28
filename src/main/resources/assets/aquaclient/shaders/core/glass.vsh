#version 330
#extension GL_ARB_separate_shader_objects : require

// 55N Glass: passes view-space position and normal on so the fragment shader can work out
// how directly each pixel faces the camera (the rim) and where the highlight falls.

#include <minecraft:light.glsl>
#include <minecraft:fog.glsl>
#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>
#include <minecraft:sample_lightmap.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;
layout(location = 3) in ivec2 UV1;
layout(location = 4) in ivec2 UV2;
layout(location = 5) in vec3 Normal;

#ifndef OIT_ALPHA_ONLY
uniform sampler2D Sampler2;
#endif

layout(location = 0) out float sphericalVertexDistance;
layout(location = 1) out float cylindricalVertexDistance;
layout(location = 2) out vec4 tintColor;
layout(location = 3) out vec4 lightColor;
layout(location = 4) out vec2 uv;
layout(location = 5) out vec3 eyeNormal;
layout(location = 6) out vec3 eyePos;
layout(location = 7) out float shade;

void main() {
    vec4 eye = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * eye;
    eyePos = eye.xyz;
    eyeNormal = mat3(ModelViewMat) * Normal;

    sphericalVertexDistance = fog_spherical_distance(Position);
    cylindricalVertexDistance = fog_cylindrical_distance(Position);

    vec2 lit = minecraft_compute_light(Light0_Direction, Light1_Direction, Normal);
    shade = clamp(max(lit.x, lit.y), 0.0, 1.0);
    tintColor = Color;
#ifdef OIT_ALPHA_ONLY
    lightColor = vec4(1.0);
#else
    lightColor = sample_lightmap(Sampler2, UV2);
#endif
    uv = UV0;
}
