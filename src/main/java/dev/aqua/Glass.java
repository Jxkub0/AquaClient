/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/** The Liquid Glass painter, shared by the screens and the in-game HUD. */
final class Glass {
    private static final Style FONT = Style.EMPTY.withFont(
        new FontDescription.Resource(Identifier.fromNamespaceAndPath("aquaclient", "ui")));

    /** Set by the owner at the start of every frame. */
    GuiGraphicsExtractor g;
    /** Fades everything drawn through this painter. */
    float alpha = 1;

    /** Eases current towards target; the same curve at any frame rate, scaled by the Animation Speed setting. */
    static float ease(float current, float target, float ms) {
        float next = target + (current - target) * (float) Math.exp(-ms * Config.data.animationSpeed / 80);
        return Math.abs(target - next) < 0.002f ? target : next;
    }

    void fill(int x1, int y1, int x2, int y2, int color) {
        int c = alpha < 1 ? Theme.alpha(color, alpha) : color;
        if (c >>> 24 != 0) g.fill(x1, y1, x2, y2, c);
    }

    private void span(int x1, int y, int x2, int color) { if (x2 > x1) fill(x1, y, x2, y + 1, color); }

    /** Rounded rect with anti-aliased corners and optional 1px border (specular on top). */
    void box(float x, float y, float w, float h, float r, int fill, int edge) { box(x, y, w, h, r, fill, edge, 2); }

    /** res = corner steps per unit. The border is 1px either way; 1 needs about half the rectangles of 2. */
    void box(float x, float y, float w, float h, float r, int fill, int edge, int res) {
        g.pose().pushMatrix();
        g.pose().scale(1f / res, 1f / res);
        int left = Math.round(x * res), top = Math.round(y * res), wide = Math.round(w * res), high = Math.round(h * res);
        if (wide <= 0 || high <= 0) { g.pose().popMatrix(); return; }
        int radius = Math.min(Math.round(r * res * Config.data.cornerRounding / 12), Math.min(wide, high) / 2);
        int straight = Math.max(radius, res);
        for (int row = 0; row < high; row++) {
            if (row == straight && high - straight > row) {
                int y1 = top + row, y2 = top + high - straight;
                if (edge == 0) fill(left, y1, left + wide, y2, fill);
                else {
                    fill(left, y1, left + res, y2, edge);
                    fill(left + res, y1, left + wide - res, y2, fill);
                    fill(left + wide - res, y1, left + wide, y2, edge);
                }
                row = high - straight - 1;
                continue;
            }
            float d = row < radius ? radius - row - 0.5f : row >= high - radius ? row - (high - radius) + 0.5f : 0;
            float in = d > 0 ? radius - (float) Math.sqrt(radius * radius - d * d) : 0;
            int i = (int) Math.ceil(in), l = left + i, rt = left + wide - i, yy = top + row;
            boolean cap = row < res || row >= high - res;
            int ec = edge == 0 ? fill : row < res && Theme.liquid() ? Theme.specular() : edge;
            if (i > in) {
                int aa = Theme.alpha(ec, i - in);
                span(l - 1, yy, l, aa);
                span(rt, yy, rt + 1, aa);
            }
            if (cap) span(l, yy, rt, ec);
            else if (edge != 0) {
                int t = d > 0 ? res + 1 : res;
                span(l, yy, l + t, edge);
                span(l + t, yy, rt - t, fill);
                span(rt - t, yy, rt, edge);
            } else span(l, yy, rt, fill);
        }
        g.pose().popMatrix();
    }

    void glow(float x, float y, float w, float h, float r, int color, int layers) {
        if (!Theme.liquid()) return;
        for (int i = 1; i <= layers; i++) box(x - i * 2, y - i * 2, w + i * 4, h + i * 4, r + i, Theme.alpha(color, 0.035f), 0);
    }

    /** Soft ambient light: stacked translucent circles. */
    void orb(float cx, float cy, float radius, int color) {
        if (!Theme.liquid()) return;
        for (int layer = 1; layer <= 8; layer++) {
            float r = radius * layer / 8;
            for (float dy = -r; dy < r; dy += 4) {
                float mid = dy + 2, half = (float) Math.sqrt(Math.max(0, r * r - mid * mid));
                fill(Math.round(cx - half), Math.round(cy + dy), Math.round(cx + half),
                    Math.round(cy + dy + 4), Theme.alpha(color, 0.035f));
            }
        }
    }

    private Component ui(String s) { return Component.literal(s).withStyle(FONT); }

    float textWidth(String s, float px) { return Minecraft.getInstance().font.width(ui(s)) * px * Config.data.fontSize / 176f; }

    /** px = font size; cy = vertical centre. */
    void text(String s, float x, float cy, float px, int color) {
        int c = alpha < 1 ? Theme.alpha(color, alpha) : color;
        if (c >>> 24 == 0) return;
        float k = px * Config.data.fontSize / 176f;
        g.pose().pushMatrix();
        g.pose().translate(x, cy - 4.5f * k);
        g.pose().scale(k, k);
        g.text(Minecraft.getInstance().font, ui(s), 0, 0, c, false);
        g.pose().popMatrix();
    }

    void centered(String s, float cx, float cy, float px, int color) {
        text(s, cx - textWidth(s, px) / 2, cy, px, color);
    }

    /** Left-aligned text, shrunk to fit max, cut with an ellipsis if still too long. */
    void line(String s, float x, float cy, float px, int color, float max) {
        float width = textWidth(s, px), size = width > max ? Math.max(px * 0.8f, px * max / width) : px;
        // A shrunk text is as wide as max, give or take the rounding of its glyphs.
        if (textWidth(s, size) > max + 1) {
            int end = s.length();
            while (end > 0 && textWidth(s.substring(0, end) + "…", size) > max + 1) end--;
            s = s.substring(0, end) + "…";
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
