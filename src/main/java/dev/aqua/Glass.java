/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.util.HashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/** The Liquid Glass painter, shared by the screens and the in-game HUD. */
final class Glass {
    static final Style FONT = Style.EMPTY.withFont(
        new FontDescription.Resource(Identifier.fromNamespaceAndPath("aquaclient", "ui")));

    /** Set by the owner at the start of every frame. */
    GuiGraphicsExtractor g;
    /** Fades everything drawn through this painter. */
    float alpha = 1;
    /** Corner Rounding for what is drawn next, or below 0 for that of the settings. */
    float corner = -1;
    boolean border = true;
    /** The border's width, in the units things are drawn in. */
    float band = 1;

    /** While set, shapes go onto this picture instead of the screen. */
    Backdrop onto;

    private void add(GlassShape shape) {
        if (onto != null) onto.add(shape);
        else g.guiRenderState.addGuiElement(shape);
    }

    static boolean still() { return Config.data.reduceMotion || !Config.data.transitions; }

    /** Eases current towards target; the same curve at any frame rate, scaled by the Animation Speed setting. */
    static float ease(float current, float target, float ms) {
        if (still()) return target;
        float next = target + (current - target) * (float) Math.exp(-ms * Config.data.animationSpeed / 80);
        return Math.abs(target - next) < 0.002f ? target : next;
    }

    private static int guiScale() { return Minecraft.getInstance().getWindow().getGuiScale(); }

    private ScreenRectangle scissor() { return g.scissorStack.peek(); }

    private int faded(int color) { return alpha < 1 ? Theme.alpha(color, alpha) : color; }

    /** Radii follow the Corner Rounding setting, or the widget's own. */
    private float rounded(float r) { return r * (corner < 0 ? Config.data.cornerRounding : corner) / 12; }

    void fill(int x1, int y1, int x2, int y2, int color) {
        int c = faded(color);
        if (c >>> 24 != 0) g.fill(x1, y1, x2, y2, c);
    }

    /** Rounded rect with smooth corners and optional 1px border (specular on top). */
    void box(float x, float y, float w, float h, float r, int fill, int edge) {
        if (!border) edge = 0;
        if (w <= 0 || h <= 0 || (fill | edge) >>> 24 == 0) return;
        int side = faded(edge), top = edge != 0 && Theme.liquid() ? faded(Theme.specular()) : side;
        add(GlassShape.pane(g.pose(), guiScale(), x, y, w, h, rounded(r), band,
            faded(fill), side, top, scissor()));
    }

    /** A circle that is not filled. */
    void ring(float cx, float cy, float radius, float thick, int color) {
        int c = faded(color);
        if (c >>> 24 != 0) add(GlassShape.pane(g.pose(), guiScale(), cx - radius, cy - radius,
            2 * radius, 2 * radius, radius, thick, c & 0xFFFFFF, c, c, scissor()));
    }

    void stroke(float x0, float y0, float x1, float y1, float width, int color) {
        int c = faded(color);
        if (c >>> 24 != 0 && (x0 != x1 || y0 != y1))
            add(GlassShape.line(g.pose(), x0, y0, x1, y1, width, c, scissor()));
    }

    void glow(float x, float y, float w, float h, float r, int color, int layers) {
        int c = faded(color);
        if (!Theme.liquid() || c >>> 24 == 0) return;
        add(GlassShape.glow(g.pose(), x, y, w, h, rounded(r), 2 * layers + 1, layers, c, scissor()));
    }

    /** Soft ambient light. */
    void orb(float cx, float cy, float radius, int color) {
        int c = faded(color);
        if (!Theme.liquid() || c >>> 24 == 0) return;
        add(GlassShape.orb(g.pose(), cx, cy, radius, c, scissor()));
    }

    /** A small picture out of rectangles: left, top, right and bottom of each. */
    void cells(float x, float y, float size, byte[] cells, int color) {
        int c = faded(color);
        if (c >>> 24 == 0) return;
        g.pose().pushMatrix();
        g.pose().translate(x, y).scale(size);
        add(GlassShape.cells(g.pose(), cells, c, scissor()));
        g.pose().popMatrix();
    }

    void vignette(float w, float h, float depth, int color) {
        int c = faded(color);
        if (c >>> 24 != 0) add(GlassShape.vignette(g.pose(), w, h, depth, c));
    }

    // ---- text ----
    /** What the font made of a string. Building that every frame was most of the menu's garbage. */
    private static final class Written {
        final FormattedCharSequence shape;
        final int width;
        private GlyphRun[] runs;
        /** The last time it had to be cut. */
        float cutPx, cutMax;
        String cut;

        Written(String s) {
            shape = Component.literal(s).withStyle(FONT).getVisualOrderText();
            width = Minecraft.getInstance().font.width(shape);
        }

        /** The letters as one mesh for each texture they are on, usually a single one. */
        GlyphRun[] runs() {
            if (runs == null || GlyphRun.gone(runs)) runs = GlyphRun.of(shape);
            return runs;
        }
    }

    private static final int MOST_WRITTEN = 1500;
    private static final HashMap<String, Written> WRITTEN = new HashMap<>();

    private static Written written(String s) {
        Written w = WRITTEN.get(s);
        if (w != null) return w;
        // Numbers that change all the time would pile up.
        if (WRITTEN.size() >= MOST_WRITTEN) WRITTEN.clear();
        WRITTEN.put(s, w = new Written(s));
        return w;
    }

    /** The font may be another one after a resource reload. */
    static void forget() {
        WRITTEN.clear();
        GlassShape.forget();
        GlyphRun.forget();
        WindowSkin.forget();
        Backdrop.forget();
    }

    float textWidth(String s, float px) { return written(s).width * px * Config.data.fontSize / 176f; }

    /** px = font size; cy = vertical centre. */
    void text(String s, float x, float cy, float px, int color) {
        int c = faded(color);
        if (c >>> 24 == 0 || s.isEmpty()) return;
        float k = px * Config.data.fontSize / 176f;
        g.pose().pushMatrix();
        g.pose().translate(x, cy - 4.5f * k);
        g.pose().scale(k, k);
        for (GlyphRun run : written(s).runs()) g.guiRenderState.addGuiElement(run.at(g.pose(), c, scissor()));
        g.pose().popMatrix();
    }

    void centered(String s, float cx, float cy, float px, int color) {
        text(s, cx - textWidth(s, px) / 2, cy, px, color);
    }

    /** The same as textWidth, for what is only tried out. */
    private static float measured(String s, float px) {
        return Minecraft.getInstance().font.width(Component.literal(s).withStyle(FONT)) * px * Config.data.fontSize / 176f;
    }

    /** Left-aligned text, shrunk to fit max, cut with an ellipsis if still too long. */
    void line(String s, float x, float cy, float px, int color, float max) {
        float width = textWidth(s, px), size = width > max ? Math.max(px * 0.8f, px * max / width) : px;
        // A shrunk text is as wide as max, give or take the rounding of its glyphs.
        if (textWidth(s, size) > max + 1) {
            Written w = written(s);
            float drawn = size * Config.data.fontSize;
            if (w.cut == null || w.cutPx != drawn || w.cutMax != max) {
                int end = s.length();
                while (end > 0 && measured(s.substring(0, end) + "…", size) > max + 1) end--;
                w.cut = s.substring(0, end) + "…";
                w.cutPx = drawn;
                w.cutMax = max;
            }
            s = w.cut;
        }
        text(s, x, cy, size, color);
    }

    /** Left-aligned text, shrunk as far as needed but never cut: for fixed labels. */
    void label(String s, float x, float cy, float px, int color, float max) {
        float width = textWidth(s, px);
        text(s, x, cy, width > max ? px * max / width : px, color);
    }

    /** Centred text, shrunk if wider than max. */
    void fitted(String s, float cx, float cy, float px, int color, float max) {
        float width = textWidth(s, px);
        centered(s, cx, cy, width > max ? px * max / width : px, color);
    }
}
