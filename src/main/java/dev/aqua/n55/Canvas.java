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
import java.util.Arrays;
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
    /** Meteor's projection while ours is in place. */
    private static final Matrix4f METEOR = new Matrix4f();

    private Canvas() {}

    static void begin() { MESH.begin(); }

    static void end() {
        MESH.end();
        if (MESH.getIndicesCount() == 0) return;
        GpuBufferSlice projection = RenderSystem.getProjectionMatrixBuffer();
        ProjectionType type = RenderSystem.getProjectionType();
        METEOR.set(RenderUtils.projection);
        boolean in3d = Utils.rendering3D;
        RenderSystem.getModelViewStack().pushMatrix().identity();
        Utils.unscaledProjection();
        MeshRenderer.begin().attachments(Minecraft.getInstance().gameRenderer.mainRenderTarget())
            .pipeline(MeteorRenderPipelines.WORLD_COLORED).mesh(MESH).end();
        RenderSystem.getModelViewStack().popMatrix();
        RenderSystem.setProjectionMatrix(projection, type);
        RenderUtils.projection.set(METEOR);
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

    /** Points round a rectangle with round corners. */
    private static final int ROUND = 6, OUTLINE = 4 * ROUND, STEPS = 36;
    /** One shape at a time is put together in these. */
    private static final float[] AX = new float[OUTLINE + 1], AY = new float[OUTLINE + 1], BX = new float[OUTLINE + 1], BY = new float[OUTLINE + 1];
    private static final int[] A = new int[OUTLINE + 1], B = new int[OUTLINE + 1], AT = new int[8], RING = new int[STEPS], LAST = new int[STEPS];
    private static final float[] CORNER_COS = new float[OUTLINE], CORNER_SIN = new float[OUTLINE];

    static {
        for (int i = 0; i < OUTLINE; i++) {
            double angle = Math.PI / 2 * (i / ROUND + 2 + (double) (i % ROUND) / (ROUND - 1));
            CORNER_COS[i] = (float) Math.cos(angle);
            CORNER_SIN[i] = (float) Math.sin(angle);
        }
    }

    private static void outline(float x, float y, float w, float h, float radius, float[] xs, float[] ys) {
        float r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
        for (int i = 0; i < OUTLINE; i++) {
            int corner = i / ROUND;
            boolean right = corner == 1 || corner == 2, low = corner >= 2;
            xs[i] = (right ? x + w - r : x + r) + CORNER_COS[i] * r;
            ys[i] = (low ? y + h - r : y + r) + CORNER_SIN[i] * r;
        }
    }

    static void roundedRect(float x, float y, float w, float h, float radius, int argb) {
        outline(x, y, w, h, radius, AX, AY);
        fillConvex(AX, AY, OUTLINE, argb);
    }

    /** A band this wide round the outside of the rectangle, from one color to the other. */
    static void frame(float x, float y, float w, float h, float radius, float band, int inner, int outer) {
        int n = OUTLINE + 1;
        outline(x, y, w, h, radius, AX, AY);
        outline(x - band, y - band, w + 2 * band, h + 2 * band, radius + band, BX, BY);
        AX[n - 1] = AX[0];
        AY[n - 1] = AY[0];
        BX[n - 1] = BX[0];
        BY[n - 1] = BY[0];
        Arrays.fill(A, inner);
        Arrays.fill(B, outer);
        strip(AX, AY, A, BX, BY, B, n);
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
        int[] at = AT;
        for (int i = 0; i < 4; i++) {
            int c = i == 0 || i == 3 ? clear : argb;
            float off = i == 0 ? -outer : i == 1 ? -inner : i == 2 ? inner : outer;
            at[i * 2] = vertex(x0 + nx * off, y0 + ny * off, c);
            at[i * 2 + 1] = vertex(x1 + nx * off, y1 + ny * off, c);
        }
        for (int i = 0; i < 6; i += 2) MESH.quad(at[i], at[i + 1], at[i + 3], at[i + 2]);
    }

    static void circle(float cx, float cy, float size, int argb) {
        float inner = Math.max(0.1f, size / 2 - 0.5f), outer = size / 2 + 0.5f;
        int steps = steps(outer);
        middle(cx, cy, argb, steps, 2);
        ring(cx, cy, inner, argb, steps, true);
        ring(cx, cy, outer, argb & 0xFFFFFF, steps, false);
    }

    static void glow(float cx, float cy, float radius, int argb) {
        int steps = steps(radius);
        middle(cx, cy, argb, steps, 3);
        ring(cx, cy, radius * 0.3f, faded(argb, 0.5f), steps, true);
        ring(cx, cy, radius * 0.6f, faded(argb, 0.17f), steps, false);
        ring(cx, cy, radius, argb & 0xFFFFFF, steps, false);
    }

    private static int faded(int argb, float t) { return Math.round((argb >>> 24) * t) << 24 | argb & 0xFFFFFF; }

    private static int steps(float radius) { return Math.clamp((int) (radius * 1.5f), 10, STEPS); }

    private static void middle(float cx, float cy, int color, int steps, int rings) {
        MESH.ensureCapacity(1 + rings * steps, steps * 3 + (rings - 1) * steps * 6);
        LAST[0] = vertex(cx, cy, color);
    }

    /** Joined to the ring before it, or, for the first one, to the middle. */
    private static void ring(float cx, float cy, float radius, int color, int steps, boolean first) {
        for (int i = 0; i < steps; i++) {
            double angle = i * 2 * Math.PI / steps;
            RING[i] = vertex(cx + (float) Math.cos(angle) * radius, cy + (float) Math.sin(angle) * radius, color);
        }
        for (int i = 0; i < steps; i++) {
            int next = (i + 1) % steps;
            if (first) MESH.triangle(LAST[0], RING[i], RING[next]);
            else MESH.quad(LAST[i], RING[i], RING[next], LAST[next]);
        }
        System.arraycopy(RING, 0, LAST, 0, steps);
    }
}
