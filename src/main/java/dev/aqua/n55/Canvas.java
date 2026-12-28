/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 *
 * Ported from 55N Client with its author's permission.
 */

package dev.aqua.n55;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.blaze3d.ProjectionType;
import meteordevelopment.meteorclient.renderer.MeshBuilder;
import meteordevelopment.meteorclient.renderer.MeshRenderer;
import meteordevelopment.meteorclient.renderer.MeteorRenderPipelines;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.render.RenderUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;

/**
 * Screen-pixel shapes over the world but under your hand and the HUD. Everything of a frame goes into one mesh;
 * edges fade over a pixel instead of using 55N's line shader.
 */
final class Canvas {
    private static final MeshBuilder MESH = new MeshBuilder(MeteorRenderPipelines.WORLD_COLORED);
    private static final Color COLOR = new Color();

    private Canvas() {}

    static void begin() { MESH.begin(); }

    static void end() {
        MESH.end();
        if (MESH.getIndicesCount() == 0) return;
        GpuBufferSlice projection = RenderSystem.getProjectionMatrixBuffer();
        ProjectionType type = RenderSystem.getProjectionType();
        Matrix4f meteor = new Matrix4f(RenderUtils.projection);
        boolean in3d = Utils.rendering3D;
        RenderSystem.getModelViewStack().pushMatrix().identity();
        Utils.unscaledProjection();
        MeshRenderer.begin().attachments(Minecraft.getInstance().gameRenderer.mainRenderTarget())
            .pipeline(MeteorRenderPipelines.WORLD_COLORED).mesh(MESH).end();
        RenderSystem.getModelViewStack().popMatrix();
        RenderSystem.setProjectionMatrix(projection, type);
        RenderUtils.projection.set(meteor);
        Utils.rendering3D = in3d;
    }

    private static int vertex(float x, float y, int argb) {
        COLOR.set(argb >> 16 & 0xFF, argb >> 8 & 0xFF, argb & 0xFF, argb >>> 24);
        return MESH.vec3(x, y, 0).color(COLOR).next();
    }

    static void fillConvex(float[] xs, float[] ys, int n, int argb) {
        if (n < 3 || argb >>> 24 == 0) return;
        MESH.ensureCapacity(n, (n - 2) * 3);
        int first = vertex(xs[0], ys[0], argb), before = vertex(xs[1], ys[1], argb);
        for (int i = 2; i < n; i++) {
            int at = vertex(xs[i], ys[i], argb);
            MESH.triangle(first, before, at);
            before = at;
        }
    }

    /** The band between two edges of n points each, every point with its own color. */
    static void strip(float[] ax, float[] ay, int[] a, float[] bx, float[] by, int[] b, int n) {
        MESH.ensureCapacity(n * 2, (n - 1) * 6);
        int lastA = vertex(ax[0], ay[0], a[0]), lastB = vertex(bx[0], by[0], b[0]);
        for (int i = 1; i < n; i++) {
            int nextA = vertex(ax[i], ay[i], a[i]), nextB = vertex(bx[i], by[i], b[i]);
            MESH.quad(lastA, nextA, nextB, lastB);
            lastA = nextA;
            lastB = nextB;
        }
    }

    static void line(float x0, float y0, float x1, float y1, float width, int argb) {
        float dx = x1 - x0, dy = y1 - y0, length = (float) Math.sqrt(dx * dx + dy * dy);
        if (length < 0.01f || argb >>> 24 == 0) return;
        float nx = -dy / length, ny = dx / length, inner = Math.max(0, width / 2 - 0.5f), outer = width / 2 + 0.5f;
        int clear = argb & 0xFFFFFF;
        MESH.ensureCapacity(8, 18);
        int[] at = new int[8];
        float[] off = {-outer, -inner, inner, outer};
        for (int i = 0; i < 4; i++) {
            int c = i == 0 || i == 3 ? clear : argb;
            at[i * 2] = vertex(x0 + nx * off[i], y0 + ny * off[i], c);
            at[i * 2 + 1] = vertex(x1 + nx * off[i], y1 + ny * off[i], c);
        }
        for (int i = 0; i < 6; i += 2) MESH.quad(at[i], at[i + 1], at[i + 3], at[i + 2]);
    }

    static void circle(float cx, float cy, float size, int argb) {
        disc(cx, cy, new float[] {Math.max(0.1f, size / 2 - 0.5f), size / 2 + 0.5f}, new int[] {argb, argb & 0xFFFFFF}, argb);
    }

    static void glow(float cx, float cy, float radius, int argb) {
        disc(cx, cy, new float[] {radius * 0.3f, radius * 0.6f, radius},
            new int[] {faded(argb, 0.5f), faded(argb, 0.17f), argb & 0xFFFFFF}, argb);
    }

    private static int faded(int argb, float t) { return Math.round((argb >>> 24) * t) << 24 | argb & 0xFFFFFF; }

    private static void disc(float cx, float cy, float[] radii, int[] colors, int middle) {
        int steps = Math.clamp((int) (radii[radii.length - 1] * 1.5f), 10, 36);
        MESH.ensureCapacity(1 + radii.length * steps, steps * 3 + (radii.length - 1) * steps * 6);
        int centre = vertex(cx, cy, middle);
        int[][] at = new int[radii.length][steps];
        for (int r = 0; r < radii.length; r++)
            for (int i = 0; i < steps; i++) {
                double angle = i * 2 * Math.PI / steps;
                at[r][i] = vertex(cx + (float) Math.cos(angle) * radii[r], cy + (float) Math.sin(angle) * radii[r], colors[r]);
            }
        for (int i = 0; i < steps; i++) {
            int next = (i + 1) % steps;
            MESH.triangle(centre, at[0][i], at[0][next]);
            for (int r = 1; r < radii.length; r++) MESH.quad(at[r - 1][i], at[r][i], at[r][next], at[r - 1][next]);
        }
    }
}
