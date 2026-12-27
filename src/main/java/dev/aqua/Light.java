/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import meteordevelopment.meteorclient.renderer.MeshBuilder;
import meteordevelopment.meteorclient.renderer.Renderer3D;
import meteordevelopment.meteorclient.utils.render.color.Color;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import org.joml.Vector3fc;

/** Soft glowing shapes in the world: every edge fades out to nothing. */
final class Light {
    private static final int PETALS = 8;

    private Light() {}

    static Color fade(Color c, double alpha) { return new Color(c.r, c.g, c.b, (int) (c.a * Math.clamp(alpha, 0, 1))); }

    static Color mix(Color a, Color b, double t) {
        double k = Math.clamp(t, 0, 1);
        return new Color((int) (a.r + (b.r - a.r) * k), (int) (a.g + (b.g - a.g) * k), (int) (a.b + (b.b - a.b) * k),
            (int) (a.a + (b.a - a.a) * k));
    }

    /** Seconds, for animations. */
    static double now() { return System.nanoTime() / 1e9; }

    /** A round glow that faces the camera. */
    static void glow(Renderer3D r, double x, double y, double z, double size, Color c) {
        Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
        Vector3fc left = camera.leftVector(), up = camera.upVector();
        MeshBuilder mesh = r.triangles;
        mesh.ensureCapacity(PETALS + 1, PETALS * 3);
        Color rim = fade(c, 0);
        int centre = mesh.vec3(x, y, z).color(c).next(), first = -1, before = -1;
        for (int i = 0; i < PETALS; i++) {
            double a = i * 2 * Math.PI / PETALS, u = Math.cos(a) * size, v = Math.sin(a) * size;
            int at = mesh.vec3(x + left.x() * u + up.x() * v, y + left.y() * u + up.y() * v, z + left.z() * u + up.z() * v)
                .color(rim).next();
            if (first < 0) first = at;
            else mesh.triangle(centre, before, at);
            before = at;
        }
        mesh.triangle(centre, before, first);
    }

    /** A four-cornered patch with a colour per corner, given in order around it. */
    static void patch(Renderer3D r, double x1, double y1, double z1, Color c1, double x2, double y2, double z2, Color c2,
                      double x3, double y3, double z3, Color c3, double x4, double y4, double z4, Color c4) {
        MeshBuilder mesh = r.triangles;
        mesh.ensureQuadCapacity();
        mesh.quad(mesh.vec3(x1, y1, z1).color(c1).next(), mesh.vec3(x2, y2, z2).color(c2).next(),
            mesh.vec3(x3, y3, z3).color(c3).next(), mesh.vec3(x4, y4, z4).color(c4).next());
    }

    /** A flat ring that runs from colour a to b and back once around. */
    static void ring(Renderer3D r, double x, double y, double z, double radius, double width, Color a, Color b) {
        double inner = Math.max(0, radius - width), outer = radius + width;
        int steps = 48;
        for (int i = 0; i < steps; i++) {
            double t1 = (double) i / steps, t2 = (double) (i + 1) / steps;
            double c1 = Math.cos(t1 * 2 * Math.PI), s1 = Math.sin(t1 * 2 * Math.PI);
            double c2 = Math.cos(t2 * 2 * Math.PI), s2 = Math.sin(t2 * 2 * Math.PI);
            Color from = around(a, b, t1), to = around(a, b, t2), none1 = fade(from, 0), none2 = fade(to, 0);
            for (double edge : new double[] {inner, outer})
                patch(r, x + c1 * radius, y, z + s1 * radius, from, x + c2 * radius, y, z + s2 * radius, to,
                    x + c2 * edge, y, z + s2 * edge, none2, x + c1 * edge, y, z + s1 * edge, none1);
        }
    }

    /** The colour at t (0..1) of a circle. */
    static Color around(Color a, Color b, double t) { return mix(a, b, 1 - Math.abs(2 * t - 1)); }
}
