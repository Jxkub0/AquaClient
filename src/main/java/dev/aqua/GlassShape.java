/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2f;

/**
 * One pane, glow, orb or line of glass as a single mesh. A pane used to be some forty rectangles, each of which the
 * game sorted and drew by itself; now it is one element, with corners that are smooth at any size.
 */
final class GlassShape implements GuiElementRenderState {
    private enum Kind { PANE, GLOW, ORB, VIGNETTE, LINE, CELLS }

    /** How much one layer of a glow or orb adds. */
    private static final float LAYER = 0.035f;
    private static final int MOST = 12, ORB_STEPS = 36, ORB_RINGS = 5;
    /** Quarter circles by number of steps. */
    private static final float[][] COS = new float[MOST + 1][], SIN = new float[MOST + 1][];
    private static final float[] ORB_COS = new float[ORB_STEPS + 1], ORB_SIN = new float[ORB_STEPS + 1];

    static {
        for (int n = 1; n <= MOST; n++) {
            COS[n] = new float[n + 1];
            SIN[n] = new float[n + 1];
            for (int i = 0; i <= n; i++) {
                COS[n][i] = (float) Math.cos(Math.PI / 2 * i / n);
                SIN[n][i] = (float) Math.sin(Math.PI / 2 * i / n);
            }
        }
        for (int i = 0; i <= ORB_STEPS; i++) {
            ORB_COS[i] = (float) Math.cos(2 * Math.PI * i / ORB_STEPS);
            ORB_SIN[i] = (float) Math.sin(2 * Math.PI * i / ORB_STEPS);
        }
    }

    private final Kind kind;
    private final Matrix3x2f pose;
    /** The size of a pixel of the window in the units of the pose. */
    private final float pixel;
    private final float x, y, w, h, radius, band;
    private final int fill, edge, top;
    private final ScreenRectangle scissor, bounds;
    private byte[] cells;

    private GlassShape(Kind kind, Matrix3x2f pose, float pixel, float x, float y, float w, float h, float radius, float band,
                       int fill, int edge, int top, float reach, ScreenRectangle scissor) {
        this.kind = kind;
        this.pose = pose;
        this.pixel = pixel;
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
        this.radius = radius;
        this.band = band;
        this.fill = fill;
        this.edge = edge;
        this.top = top;
        this.scissor = scissor;
        int left = (int) Math.floor(x - reach), up = (int) Math.floor(y - reach);
        ScreenRectangle all = new ScreenRectangle(left, up, (int) Math.ceil(x + w + reach) - left, (int) Math.ceil(y + h + reach) - up)
            .transformMaxBounds(pose);
        this.bounds = scissor == null ? all : scissor.intersection(all);
    }

    /** A rounded rectangle; band is the width of its border, top the color of the border's upper side. */
    static GlassShape pane(Matrix3x2f pose, float guiScale, float x, float y, float w, float h, float radius, float band,
                           int fill, int edge, int top, ScreenRectangle scissor) {
        float scale = Math.abs(pose.m00) + Math.abs(pose.m01), pixel = 1 / Math.max(0.001f, scale * guiScale);
        // On whole pixels of the window straight sides stay crisp.
        if (pose.m01 == 0 && pose.m00 > 0) {
            float x1 = snap(x, pose.m20 * guiScale, pixel), y1 = snap(y, pose.m21 * guiScale, pixel);
            float x2 = Math.max(x1 + pixel, snap(x + w, pose.m20 * guiScale, pixel)), y2 = Math.max(y1 + pixel, snap(y + h, pose.m21 * guiScale, pixel));
            x = x1;
            y = y1;
            w = x2 - x1;
            h = y2 - y1;
        }
        return new GlassShape(Kind.PANE, pose, pixel, x, y, w, h, Math.min(radius, Math.min(w, h) / 2), Math.max(band, pixel),
            fill, edge, top, pixel, scissor);
    }

    /** moved: how far the pose moves everything, in pixels. */
    private static float snap(float at, float moved, float pixel) {
        return (Math.round(at / pixel + moved) - moved) * pixel;
    }

    static GlassShape glow(Matrix3x2f pose, float x, float y, float w, float h, float radius, float reach, int layers, int color,
                           ScreenRectangle scissor) {
        return new GlassShape(Kind.GLOW, pose, layers, x, y, w, h, Math.min(radius, Math.min(w, h) / 2), reach, color, 0, 0, reach, scissor);
    }

    static GlassShape orb(Matrix3x2f pose, float cx, float cy, float radius, int color, ScreenRectangle scissor) {
        return new GlassShape(Kind.ORB, pose, 0, cx - radius, cy - radius, 2 * radius, 2 * radius, radius, 0, color, 0, 0, 0, scissor);
    }

    /** A colored light coming in from all four sides. */
    static GlassShape vignette(Matrix3x2f pose, float w, float h, float depth, int color) {
        return new GlassShape(Kind.VIGNETTE, pose, 0, 0, 0, w, h, depth, 0, color, 0, 0, 0, null);
    }

    static GlassShape line(Matrix3x2f pose, float x0, float y0, float x1, float y1, float width, int color, ScreenRectangle scissor) {
        return new GlassShape(Kind.LINE, pose, width, Math.min(x0, x1), Math.min(y0, y1), Math.abs(x1 - x0), Math.abs(y1 - y0),
            x1 < x0 ? -1 : 1, y1 < y0 ? -1 : 1, color, 0, 0, width, scissor);
    }

    static GlassShape cells(Matrix3x2f pose, byte[] cells, int color, ScreenRectangle scissor) {
        int w = 0, h = 0;
        for (int i = 0; i < cells.length; i += 4) {
            w = Math.max(w, cells[i + 2]);
            h = Math.max(h, cells[i + 3]);
        }
        GlassShape shape = new GlassShape(Kind.CELLS, pose, 0, 0, 0, w, h, 0, 0, color, 0, 0, 0, scissor);
        shape.cells = cells;
        return shape;
    }

    @Override public RenderPipeline pipeline() { return RenderPipelines.GUI; }
    @Override public TextureSetup textureSetup() { return TextureSetup.noTexture(); }
    @Override public ScreenRectangle scissorArea() { return scissor; }
    @Override public ScreenRectangle bounds() { return bounds; }

    @Override
    public void buildVertices(VertexConsumer out) {
        switch (kind) {
            case PANE -> pane(out);
            case GLOW -> glow(out);
            case ORB -> orb(out);
            case VIGNETTE -> vignette(out);
            case LINE -> line(out);
            case CELLS -> {
                for (int i = 0; i < cells.length; i += 4) rectangle(out, cells[i], cells[i + 1], cells[i + 2], cells[i + 3], fill);
            }
        }
    }

    private void vertex(VertexConsumer out, float x, float y, int color) { out.addVertexWith2DPose(pose, x, y).setColor(color); }

    private void rectangle(VertexConsumer out, float x1, float y1, float x2, float y2, int color) {
        vertex(out, x1, y1, color);
        vertex(out, x1, y2, color);
        vertex(out, x2, y2, color);
        vertex(out, x2, y1, color);
    }

    // ---- panes ----
    private void pane(VertexConsumer out) {
        if (radius < pixel && edge == 0) {
            rectangle(out, x, y, x + w, y + h, fill);
            return;
        }
        int n = steps(radius);
        float half = pixel / 2;
        if (edge == 0) {
            ring(out, n, half, fill & 0xFFFFFF, fill & 0xFFFFFF, -half, fill, fill);
            inside(out, n, -half, fill);
            return;
        }
        ring(out, n, half, edge & 0xFFFFFF, top & 0xFFFFFF, -half, edge, top);
        ring(out, n, -half, edge, top, half - band, edge, top);
        if (2 * band >= Math.min(w, h)) return;
        ring(out, n, half - band, edge, top, -half - band, fill, fill);
        if (fill >>> 24 != 0) inside(out, n, -half - band, fill);
    }

    private int steps(float radius) {
        float size = pixel > 0 && kind == Kind.PANE ? radius / pixel : radius;
        return radius <= 0 ? 1 : Math.clamp((int) (size * 0.6f) + 2, 2, MOST);
    }

    /** The outline moved outwards by out, at step i of the quarter that starts at corner (0 top left, then clockwise). */
    private float px(int n, int corner, int i, float out) {
        boolean right = corner == 1 || corner == 2;
        float along = radius + out, middle = right ? x + w - radius : x + radius;
        if (along < 0) return right ? middle + along : middle - along;
        float c = corner == 0 || corner == 2 ? COS[n][i] : SIN[n][i];
        return right ? middle + along * c : middle - along * c;
    }

    private float py(int n, int corner, int i, float out) {
        boolean low = corner >= 2;
        float along = radius + out, middle = low ? y + h - radius : y + radius;
        if (along < 0) return low ? middle + along : middle - along;
        float s = corner == 0 || corner == 2 ? SIN[n][i] : COS[n][i];
        return low ? middle + along * s : middle - along * s;
    }

    /** Colors of the upper side fade into those of the others round the corners. */
    private static int upper(int n, int corner, int i, int side, int top) {
        if (corner >= 2 || side == top) return side;
        float s = corner == 0 ? SIN[n][i] : COS[n][i];
        return Theme.blend(side, top, (s - 0.6f) / 0.4f);
    }

    private void ring(VertexConsumer out, int n, float outer, int outerSide, int outerTop, float inner, int innerSide, int innerTop) {
        int all = 4 * (n + 1);
        float ax = 0, ay = 0, bx = 0, by = 0;
        int ac = 0, bc = 0;
        for (int k = 0; k <= all; k++) {
            int corner = k / (n + 1) % 4, i = k % (n + 1);
            float cx = px(n, corner, i, outer), cy = py(n, corner, i, outer), dx = px(n, corner, i, inner), dy = py(n, corner, i, inner);
            int cc = upper(n, corner, i, outerSide, outerTop), dc = upper(n, corner, i, innerSide, innerTop);
            if (k > 0) {
                vertex(out, ax, ay, ac);
                vertex(out, bx, by, bc);
                vertex(out, dx, dy, dc);
                vertex(out, cx, cy, cc);
            }
            ax = cx;
            ay = cy;
            bx = dx;
            by = dy;
            ac = cc;
            bc = dc;
        }
    }

    private void inside(VertexConsumer out, int n, float moved, int color) {
        for (int half = 0; half < 2; half++)
            for (int i = 0; i < n; i++) {
                // Both corners of a half reach the same height at the same step.
                int right = half == 0 ? 1 : 2, left = half == 0 ? 0 : 3, a = i, b = i + 1;
                strip(out, px(n, left, n - a, moved), py(n, left, n - a, moved), px(n, right, a, moved),
                    px(n, left, n - b, moved), py(n, left, n - b, moved), px(n, right, b, moved), color);
            }
        rectangle(out, px(n, 0, 0, moved), py(n, 0, 0, moved), px(n, 2, 0, moved), py(n, 2, 0, moved), color);
    }

    private void strip(VertexConsumer out, float l1, float y1, float r1, float l2, float y2, float r2, int color) {
        vertex(out, l1, y1, color);
        vertex(out, l2, y2, color);
        vertex(out, r2, y2, color);
        vertex(out, r1, y1, color);
    }

    // ---- light ----
    /** What is left of a color under this many layers of it. */
    private static int layered(int color, float layers) {
        return Theme.alpha(color, 1 - (float) Math.pow(1 - LAYER, layers));
    }

    private void glow(VertexConsumer out) {
        int n = steps(radius + band / 2), clear = fill & 0xFFFFFF, full = layered(fill, pixel), mid = layered(fill, pixel * 0.42f);
        inside(out, n, 0, full);
        ring(out, n, band / 2, mid, mid, 0, full, full);
        ring(out, n, band, clear, clear, band / 2, mid, mid);
    }

    private void orb(VertexConsumer out) {
        float cx = x + radius, cy = y + radius, before = 0;
        int inner = layered(fill, 8);
        for (int ring = 1; ring <= ORB_RINGS; ring++) {
            float r = radius * ring / ORB_RINGS;
            int outer = ring == ORB_RINGS ? fill & 0xFFFFFF : layered(fill, 8f * (ORB_RINGS - ring) / ORB_RINGS);
            for (int i = 0; i < ORB_STEPS; i++) {
                vertex(out, cx + ORB_COS[i] * r, cy + ORB_SIN[i] * r, outer);
                vertex(out, cx + ORB_COS[i] * before, cy + ORB_SIN[i] * before, inner);
                vertex(out, cx + ORB_COS[i + 1] * before, cy + ORB_SIN[i + 1] * before, inner);
                vertex(out, cx + ORB_COS[i + 1] * r, cy + ORB_SIN[i + 1] * r, outer);
            }
            before = r;
            inner = outer;
        }
    }

    private void vignette(VertexConsumer out) {
        int n = MOST, rings = 4;
        for (int ring = 0; ring < rings; ring++) {
            float a = (float) ring / rings, b = (float) (ring + 1) / rings;
            // The shape's radius is the depth of the light: at 0 its outline is the window's, further in it gets rounder.
            int ca = Theme.alpha(fill, (1 - a) * (1 - a)), cb = Theme.alpha(fill, (1 - b) * (1 - b));
            for (int corner = 0; corner < 4; corner++)
                for (int i = 0; i <= n; i++) {
                    int next = i == n ? (corner + 1) % 4 : corner, j = i == n ? 0 : i + 1;
                    vertex(out, deep(px(n, corner, i, 0), corner, true, a), deep(py(n, corner, i, 0), corner, false, a), ca);
                    vertex(out, deep(px(n, corner, i, 0), corner, true, b), deep(py(n, corner, i, 0), corner, false, b), cb);
                    vertex(out, deep(px(n, next, j, 0), next, true, b), deep(py(n, next, j, 0), next, false, b), cb);
                    vertex(out, deep(px(n, next, j, 0), next, true, a), deep(py(n, next, j, 0), next, false, a), ca);
                }
        }
    }

    /** From the window's corner (t = 0) to the rounded outline, moved in by the depth (t = 1). */
    private float deep(float at, int corner, boolean across, float t) {
        boolean far = across ? corner == 1 || corner == 2 : corner >= 2;
        float side = far ? (across ? w : h) : 0, in = far ? at - radius : at + radius;
        return side + (in - side) * t;
    }

    private void line(VertexConsumer out) {
        float x0 = radius > 0 ? x : x + w, x1 = radius > 0 ? x + w : x, y0 = band > 0 ? y : y + h, y1 = band > 0 ? y + h : y;
        float length = (float) Math.hypot(w, h), nx = -(y1 - y0) / length * pixel / 2, ny = (x1 - x0) / length * pixel / 2;
        vertex(out, x0 + nx, y0 + ny, fill);
        vertex(out, x1 + nx, y1 + ny, fill);
        vertex(out, x1 - nx, y1 - ny, fill);
        vertex(out, x0 - nx, y0 - ny, fill);
    }
}
