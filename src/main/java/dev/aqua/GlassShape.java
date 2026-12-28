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
import java.util.Arrays;
import java.util.Objects;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;

/**
 * One pane, glow, orb or line of glass as a single mesh. A pane used to be some forty rectangles, each of which the
 * game sorted and drew by itself; now it is one element, with corners that are smooth at any size.
 */
final class GlassShape implements GuiElementRenderState {
    private enum Kind { PANE, GLOW, ORB, VIGNETTE, LINE, CELLS }

    /** How much one layer of a glow or orb adds. */
    private static final float LAYER = 0.035f;
    /** Collects the vertices of the shape being built, x and y of each. The render thread builds one at a time. */
    private static float[] spots = new float[1024];
    private static int[] colors = new int[512];
    private static int filled;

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

    /**
     * Shapes that were drawn lately. Most of the glass is the same from one frame to the next: then the same object is
     * handed to the game again, with its corners already worked out. A slot is simply overwritten when another shape wants it.
     */
    private static final GlassShape[] KNOWN = new GlassShape[1 << 12];

    /** What the shape was asked for with, before anything was rounded. */
    private float askX, askY, askW, askH, askRadius, askBand;
    private float[] mesh;
    private int[] inks;
    private int builds;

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

    private static int slot(Kind kind, Matrix3x2fc pose, float x, float y, float w, float h, float radius, float band, int fill, int edge,
                            int top) {
        int hash = kind.ordinal();
        hash = 31 * hash + Float.floatToRawIntBits(x);
        hash = 31 * hash + Float.floatToRawIntBits(y);
        hash = 31 * hash + Float.floatToRawIntBits(w);
        hash = 31 * hash + Float.floatToRawIntBits(h);
        hash = 31 * hash + Float.floatToRawIntBits(radius);
        hash = 31 * hash + Float.floatToRawIntBits(band);
        hash = 31 * hash + Float.floatToRawIntBits(pose.m00());
        hash = 31 * hash + Float.floatToRawIntBits(pose.m20());
        hash = 31 * hash + Float.floatToRawIntBits(pose.m21());
        hash = 31 * hash + fill;
        hash = 31 * hash + edge;
        hash = 31 * hash + top;
        hash *= 0x9E3779B9;
        return hash >>> 20;
    }

    /** The shape in this slot if it is the very same one, or null. */
    private static GlassShape known(int slot, Kind kind, Matrix3x2fc pose, float x, float y, float w, float h, float radius, float band,
                                    int fill, int edge, int top, ScreenRectangle scissor) {
        GlassShape s = KNOWN[slot];
        return s != null && s.kind == kind && s.askX == x && s.askY == y && s.askW == w && s.askH == h && s.askRadius == radius
            && s.askBand == band && s.fill == fill && s.edge == edge && s.top == top && same(s.pose, pose) && Objects.equals(s.scissor, scissor)
            ? s : null;
    }

    static boolean same(Matrix3x2fc a, Matrix3x2fc b) {
        return a.m00() == b.m00() && a.m01() == b.m01() && a.m10() == b.m10() && a.m11() == b.m11() && a.m20() == b.m20() && a.m21() == b.m21();
    }

    private GlassShape keep(int slot, float x, float y, float w, float h, float radius, float band) {
        askX = x;
        askY = y;
        askW = w;
        askH = h;
        askRadius = radius;
        askBand = band;
        return KNOWN[slot] = this;
    }

    /** After a resource reload, when everything is looked at anew. */
    static void forget() { Arrays.fill(KNOWN, null); }

    /** A rounded rectangle; band is the width of its border, top the color of the border's upper side. */
    static GlassShape pane(Matrix3x2fc at, float guiScale, float x, float y, float w, float h, float radius, float band,
                           int fill, int edge, int top, ScreenRectangle scissor) {
        int slot = slot(Kind.PANE, at, x, y, w, h, radius, band, fill, edge, top);
        GlassShape known = known(slot, Kind.PANE, at, x, y, w, h, radius, band, fill, edge, top, scissor);
        float pixel = 1 / Math.max(0.001f, (Math.abs(at.m00()) + Math.abs(at.m01())) * guiScale);
        if (known != null && known.pixel == pixel) return known;
        Matrix3x2f pose = new Matrix3x2f(at);
        float rawX = x, rawY = y, rawW = w, rawH = h;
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
            fill, edge, top, pixel, scissor).keep(slot, rawX, rawY, rawW, rawH, radius, band);
    }

    /** moved: how far the pose moves everything, in pixels. */
    private static float snap(float at, float moved, float pixel) {
        return (Math.round(at / pixel + moved) - moved) * pixel;
    }

    static GlassShape glow(Matrix3x2fc pose, float x, float y, float w, float h, float radius, float reach, int layers, int color,
                           ScreenRectangle scissor) {
        int slot = slot(Kind.GLOW, pose, x, y, w, h, radius, reach, color, layers, 0);
        GlassShape known = known(slot, Kind.GLOW, pose, x, y, w, h, radius, reach, color, layers, 0, scissor);
        return known != null ? known : new GlassShape(Kind.GLOW, new Matrix3x2f(pose), layers, x, y, w, h, Math.min(radius, Math.min(w, h) / 2),
            reach, color, layers, 0, reach, scissor).keep(slot, x, y, w, h, radius, reach);
    }

    static GlassShape orb(Matrix3x2fc pose, float cx, float cy, float radius, int color, ScreenRectangle scissor) {
        int slot = slot(Kind.ORB, pose, cx, cy, 0, 0, radius, 0, color, 0, 0);
        GlassShape known = known(slot, Kind.ORB, pose, cx, cy, 0, 0, radius, 0, color, 0, 0, scissor);
        return known != null ? known : new GlassShape(Kind.ORB, new Matrix3x2f(pose), 0, cx - radius, cy - radius, 2 * radius, 2 * radius, radius, 0,
            color, 0, 0, 0, scissor).keep(slot, cx, cy, 0, 0, radius, 0);
    }

    /** A colored light coming in from all four sides. */
    static GlassShape vignette(Matrix3x2fc pose, float w, float h, float depth, int color) {
        int slot = slot(Kind.VIGNETTE, pose, 0, 0, w, h, depth, 0, color, 0, 0);
        GlassShape known = known(slot, Kind.VIGNETTE, pose, 0, 0, w, h, depth, 0, color, 0, 0, null);
        return known != null ? known : new GlassShape(Kind.VIGNETTE, new Matrix3x2f(pose), 0, 0, 0, w, h, depth, 0, color, 0, 0, 0, null)
            .keep(slot, 0, 0, w, h, depth, 0);
    }

    static GlassShape line(Matrix3x2fc pose, float x0, float y0, float x1, float y1, float width, int color, ScreenRectangle scissor) {
        return new GlassShape(Kind.LINE, new Matrix3x2f(pose), width, Math.min(x0, x1), Math.min(y0, y1), Math.abs(x1 - x0), Math.abs(y1 - y0),
            x1 < x0 ? -1 : 1, y1 < y0 ? -1 : 1, color, 0, 0, width, scissor);
    }

    /** The picture itself tells one from another, as pictures are never changed. */
    static GlassShape cells(Matrix3x2fc pose, byte[] cells, int color, ScreenRectangle scissor) {
        int id = System.identityHashCode(cells), slot = slot(Kind.CELLS, pose, 0, 0, 0, 0, 0, 0, color, id, 0);
        GlassShape known = known(slot, Kind.CELLS, pose, 0, 0, 0, 0, 0, 0, color, id, 0, scissor);
        if (known != null && known.cells == cells) return known;
        int w = 0, h = 0;
        for (int i = 0; i < cells.length; i += 4) {
            w = Math.max(w, cells[i + 2]);
            h = Math.max(h, cells[i + 3]);
        }
        GlassShape shape = new GlassShape(Kind.CELLS, new Matrix3x2f(pose), 0, 0, 0, w, h, 0, 0, color, id, 0, 0, scissor);
        shape.cells = cells;
        return shape.keep(slot, 0, 0, 0, 0, 0, 0);
    }

    @Override public RenderPipeline pipeline() { return RenderPipelines.GUI; }
    @Override public TextureSetup textureSetup() { return TextureSetup.noTexture(); }
    @Override public ScreenRectangle scissorArea() { return scissor; }
    @Override public ScreenRectangle bounds() { return bounds; }

    /** The same thing to look at, whether or not it is the same object. */
    boolean alike(GlassShape o) {
        return o == this || kind == o.kind && x == o.x && y == o.y && w == o.w && h == o.h && radius == o.radius && band == o.band && pixel == o.pixel
            && fill == o.fill && edge == o.edge && top == o.top && cells == o.cells && same(pose, o.pose) && Objects.equals(scissor, o.scissor);
    }

    @Override public void buildVertices(VertexConsumer out) { write(out, 0, 0, 1); }

    /** Moved, and then scaled. */
    void write(VertexConsumer out, float dx, float dy, float scale) {
        float[] at = mesh;
        int[] ink = inks;
        int count;
        if (at == null) {
            filled = 0;
            build();
            count = filled;
            at = spots;
            ink = colors;
            // What moves or fades is new every frame: only what comes a second time is worth keeping.
            if (++builds == 2) {
                mesh = Arrays.copyOf(spots, 2 * count);
                inks = Arrays.copyOf(colors, count);
            }
        } else count = ink.length;
        for (int i = 0; i < count; i++) out.addVertex((at[2 * i] + dx) * scale, (at[2 * i + 1] + dy) * scale, 0).setColor(ink[i]);
    }

    private void build() {
        switch (kind) {
            case PANE -> pane();
            case GLOW -> glow();
            case ORB -> orb();
            case VIGNETTE -> vignette();
            case LINE -> line();
            case CELLS -> {
                for (int i = 0; i < cells.length; i += 4) rectangle(cells[i], cells[i + 1], cells[i + 2], cells[i + 3], fill);
            }
        }
    }

    private void vertex(float x, float y, int color) {
        if (filled == colors.length) {
            colors = Arrays.copyOf(colors, 2 * filled);
            spots = Arrays.copyOf(spots, 4 * filled);
        }
        spots[2 * filled] = pose.m00 * x + pose.m10 * y + pose.m20;
        spots[2 * filled + 1] = pose.m01 * x + pose.m11 * y + pose.m21;
        colors[filled++] = color;
    }

    private void rectangle(float x1, float y1, float x2, float y2, int color) {
        vertex(x1, y1, color);
        vertex(x1, y2, color);
        vertex(x2, y2, color);
        vertex(x2, y1, color);
    }

    // ---- panes ----
    private void pane() {
        if (radius < pixel && edge == 0) {
            rectangle(x, y, x + w, y + h, fill);
            return;
        }
        int n = steps(radius);
        float half = pixel / 2;
        if (edge == 0) {
            ring(n, half, fill & 0xFFFFFF, fill & 0xFFFFFF, -half, fill, fill);
            inside(n, -half, fill);
            return;
        }
        ring(n, half, edge & 0xFFFFFF, top & 0xFFFFFF, -half, edge, top);
        ring(n, -half, edge, top, half - band, edge, top);
        if (2 * band >= Math.min(w, h)) return;
        ring(n, half - band, edge, top, -half - band, fill, fill);
        if (fill >>> 24 != 0) inside(n, -half - band, fill);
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

    private void ring(int n, float outer, int outerSide, int outerTop, float inner, int innerSide, int innerTop) {
        int all = 4 * (n + 1);
        float ax = 0, ay = 0, bx = 0, by = 0;
        int ac = 0, bc = 0;
        for (int k = 0; k <= all; k++) {
            int corner = k / (n + 1) % 4, i = k % (n + 1);
            float cx = px(n, corner, i, outer), cy = py(n, corner, i, outer), dx = px(n, corner, i, inner), dy = py(n, corner, i, inner);
            int cc = upper(n, corner, i, outerSide, outerTop), dc = upper(n, corner, i, innerSide, innerTop);
            if (k > 0) {
                vertex(ax, ay, ac);
                vertex(bx, by, bc);
                vertex(dx, dy, dc);
                vertex(cx, cy, cc);
            }
            ax = cx;
            ay = cy;
            bx = dx;
            by = dy;
            ac = cc;
            bc = dc;
        }
    }

    private void inside(int n, float moved, int color) {
        for (int half = 0; half < 2; half++)
            for (int i = 0; i < n; i++) {
                // Both corners of a half reach the same height at the same step.
                int right = half == 0 ? 1 : 2, left = half == 0 ? 0 : 3, a = i, b = i + 1;
                strip(px(n, left, n - a, moved), py(n, left, n - a, moved), px(n, right, a, moved),
                    px(n, left, n - b, moved), py(n, left, n - b, moved), px(n, right, b, moved), color);
            }
        rectangle(px(n, 0, 0, moved), py(n, 0, 0, moved), px(n, 2, 0, moved), py(n, 2, 0, moved), color);
    }

    private void strip(float l1, float y1, float r1, float l2, float y2, float r2, int color) {
        vertex(l1, y1, color);
        vertex(l2, y2, color);
        vertex(r2, y2, color);
        vertex(r1, y1, color);
    }

    // ---- light ----
    /** What is left of a color under this many layers of it. */
    private static int layered(int color, float layers) {
        return Theme.alpha(color, 1 - (float) Math.pow(1 - LAYER, layers));
    }

    private void glow() {
        int n = steps(radius + band / 2), clear = fill & 0xFFFFFF, full = layered(fill, pixel), mid = layered(fill, pixel * 0.42f);
        inside(n, 0, full);
        ring(n, band / 2, mid, mid, 0, full, full);
        ring(n, band, clear, clear, band / 2, mid, mid);
    }

    private void orb() {
        float cx = x + radius, cy = y + radius, before = 0;
        int inner = layered(fill, 8);
        for (int ring = 1; ring <= ORB_RINGS; ring++) {
            float r = radius * ring / ORB_RINGS;
            int outer = ring == ORB_RINGS ? fill & 0xFFFFFF : layered(fill, 8f * (ORB_RINGS - ring) / ORB_RINGS);
            for (int i = 0; i < ORB_STEPS; i++) {
                vertex(cx + ORB_COS[i] * r, cy + ORB_SIN[i] * r, outer);
                vertex(cx + ORB_COS[i] * before, cy + ORB_SIN[i] * before, inner);
                vertex(cx + ORB_COS[i + 1] * before, cy + ORB_SIN[i + 1] * before, inner);
                vertex(cx + ORB_COS[i + 1] * r, cy + ORB_SIN[i + 1] * r, outer);
            }
            before = r;
            inner = outer;
        }
    }

    private void vignette() {
        int n = MOST, rings = 4;
        for (int ring = 0; ring < rings; ring++) {
            float a = (float) ring / rings, b = (float) (ring + 1) / rings;
            // The shape's radius is the depth of the light: at 0 its outline is the window's, further in it gets rounder.
            int ca = Theme.alpha(fill, (1 - a) * (1 - a)), cb = Theme.alpha(fill, (1 - b) * (1 - b));
            for (int corner = 0; corner < 4; corner++)
                for (int i = 0; i <= n; i++) {
                    int next = i == n ? (corner + 1) % 4 : corner, j = i == n ? 0 : i + 1;
                    vertex(deep(px(n, corner, i, 0), corner, true, a), deep(py(n, corner, i, 0), corner, false, a), ca);
                    vertex(deep(px(n, corner, i, 0), corner, true, b), deep(py(n, corner, i, 0), corner, false, b), cb);
                    vertex(deep(px(n, next, j, 0), next, true, b), deep(py(n, next, j, 0), next, false, b), cb);
                    vertex(deep(px(n, next, j, 0), next, true, a), deep(py(n, next, j, 0), next, false, a), ca);
                }
        }
    }

    /** From the window's corner (t = 0) to the rounded outline, moved in by the depth (t = 1). */
    private float deep(float at, int corner, boolean across, float t) {
        boolean far = across ? corner == 1 || corner == 2 : corner >= 2;
        float side = far ? (across ? w : h) : 0, in = far ? at - radius : at + radius;
        return side + (in - side) * t;
    }

    private void line() {
        float x0 = radius > 0 ? x : x + w, x1 = radius > 0 ? x + w : x, y0 = band > 0 ? y : y + h, y1 = band > 0 ? y + h : y;
        float length = (float) Math.hypot(w, h), nx = -(y1 - y0) / length * pixel / 2, ny = (x1 - x0) / length * pixel / 2;
        vertex(x0 + nx, y0 + ny, fill);
        vertex(x1 + nx, y1 + ny, fill);
        vertex(x1 - nx, y1 - ny, fill);
        vertex(x0 - nx, y0 - ny, fill);
    }
}
