/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/** Draws on a 1288x724 virtual canvas (half the mockup size) scaled to any window. */
abstract class GlassScreen extends Screen {
    private static final Style FONT = Style.EMPTY.withFont(
        new FontDescription.Resource(Identifier.fromNamespaceAndPath("aquaclient", "ui")));

    interface Drag { void to(float x); }
    private record Hit(float x, float y, float w, float h, Runnable left, Runnable right, Drag drag) {}

    private final List<Hit> hits = new ArrayList<>();
    private Drag dragging;
    private float scale, ox, oy;
    protected GuiGraphicsExtractor g;
    protected float mx, my;
    private long last = System.currentTimeMillis();
    private float frameMs;
    private Integer vanillaBlur;
    private final Map<String, Float> knobs = new HashMap<>();

    GlassScreen() { super(Component.literal("Aqua Client")); }

    protected abstract void draw();

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        g = graphics;
        scale = Math.min(width / 1288f, height / 724f);
        ox = (width - 1288 * scale) / 2;
        oy = (height - 724 * scale) / 2;
        mx = (mouseX - ox) / scale;
        my = (mouseY - oy) / scale;
        hits.clear();
        long now = System.currentTimeMillis();
        frameMs = now - last;
        last = now;
        applyBlur();
        g.pose().pushMatrix();
        g.pose().translate(ox, oy);
        g.pose().scale(scale, scale);
        draw();
        g.pose().popMatrix();
    }

    /** Blur depth drives the vanilla menu blur while this screen is open. */
    private void applyBlur() {
        var option = minecraft.options.menuBackgroundBlurriness();
        if (vanillaBlur == null) vanillaBlur = option.get();
        int wanted = Math.round(Config.data.blurDepth);
        if (option.get() != wanted) option.set(wanted);
    }

    @Override
    public void removed() {
        if (vanillaBlur != null) minecraft.options.menuBackgroundBlurriness().set(vanillaBlur);
        vanillaBlur = null;
        Config.save();
        super.removed();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        // Flat style: no blur in-world. The title screen still needs the vanilla background.
        if (Theme.liquid() || minecraft.level == null) super.extractBackground(graphics, mouseX, mouseY, delta);
    }

    /** Eases current towards target at the configured animation speed. */
    protected float approach(float current, float target) {
        return current + (target - current) * Math.min(1, frameMs * Config.data.animationSpeed / 80f);
    }

    protected static float sizeFactor() {
        return switch (Config.data.buttonSize) {
            case COMPACT -> 0.85f;
            case NORMAL -> 1;
            case LARGE -> 1.15f;
        };
    }

    @Override public boolean isPauseScreen() { return false; }

    // ---- input ----
    protected void click(float x, float y, float w, float h, Runnable left) { hits.add(new Hit(x, y, w, h, left, null, null)); }
    protected void click(float x, float y, float w, float h, Runnable left, Runnable right) { hits.add(new Hit(x, y, w, h, left, right, null)); }
    protected void drag(float x, float y, float w, float h, Drag d) { hits.add(new Hit(x, y, w, h, null, null, d)); }
    /** Makes everything drawn so far unclickable (used under popups). */
    protected void blockBelow() { hits.clear(); }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
        float x = (float) (e.x() - ox) / scale, y = (float) (e.y() - oy) / scale;
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (x < h.x || y < h.y || x >= h.x + h.w || y >= h.y + h.h) continue;
            if (h.drag != null && e.button() == 0) { dragging = h.drag; dragging.to(x); }
            else {
                Runnable r = e.button() == 0 ? h.left : h.right;
                if (r != null) r.run();
            }
            return true;
        }
        return super.mouseClicked(e, doubled);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (dragging == null) return super.mouseDragged(e, dx, dy);
        dragging.to((float) (e.x() - ox) / scale);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        dragging = null;
        return super.mouseReleased(e);
    }

    // ---- drawing ----
    private void span(int x1, int y, int x2, int color) { if (x2 > x1) g.fill(x1, y, x2, y + 1, color); }

    /** Rounded rect with anti-aliased corners and optional 1px border (specular on top). */
    protected void box(float x, float y, float w, float h, float r, int fill, int edge) {
        g.pose().pushMatrix();
        g.pose().scale(0.5f, 0.5f);
        int left = Math.round(x * 2), top = Math.round(y * 2), wide = Math.round(w * 2), high = Math.round(h * 2);
        if (wide <= 0 || high <= 0) { g.pose().popMatrix(); return; }
        int radius = Math.min(Math.round(r * 2 * Config.data.cornerRounding / 12), Math.min(wide, high) / 2);
        int straight = Math.max(radius, 2);
        for (int row = 0; row < high; row++) {
            if (row == straight && high - straight > row) {
                int y1 = top + row, y2 = top + high - straight;
                if (edge == 0) g.fill(left, y1, left + wide, y2, fill);
                else {
                    g.fill(left, y1, left + 2, y2, edge);
                    g.fill(left + 2, y1, left + wide - 2, y2, fill);
                    g.fill(left + wide - 2, y1, left + wide, y2, edge);
                }
                row = high - straight - 1;
                continue;
            }
            float d = row < radius ? radius - row - 0.5f : row >= high - radius ? row - (high - radius) + 0.5f : 0;
            float in = d > 0 ? radius - (float) Math.sqrt(radius * radius - d * d) : 0;
            int i = (int) Math.ceil(in), l = left + i, rt = left + wide - i, yy = top + row;
            boolean cap = row < 2 || row >= high - 2;
            int ec = edge == 0 ? fill : row < 2 && Theme.liquid() ? Theme.specular() : edge;
            if (i > in) {
                int aa = Theme.alpha(ec, i - in);
                span(l - 1, yy, l, aa);
                span(rt, yy, rt + 1, aa);
            }
            if (cap) span(l, yy, rt, ec);
            else if (edge != 0) {
                int t = d > 0 ? 3 : 2;
                span(l, yy, l + t, edge);
                span(l + t, yy, rt - t, fill);
                span(rt - t, yy, rt, edge);
            } else span(l, yy, rt, fill);
        }
        g.pose().popMatrix();
    }

    protected void glow(float x, float y, float w, float h, float r, int color) {
        if (!Theme.liquid()) return;
        for (int i = 1; i <= 5; i++) box(x - i * 2, y - i * 2, w + i * 4, h + i * 4, r + i, Theme.alpha(color, 0.035f), 0);
    }

    /** Soft ambient light: stacked translucent circles. */
    protected void orb(float cx, float cy, float radius, int color) {
        if (!Theme.liquid()) return;
        for (int layer = 1; layer <= 8; layer++) {
            float r = radius * layer / 8;
            for (float dy = -r; dy < r; dy += 4) {
                float mid = dy + 2, half = (float) Math.sqrt(Math.max(0, r * r - mid * mid));
                g.fill(Math.round(cx - half), Math.round(cy + dy), Math.round(cx + half),
                    Math.round(cy + dy + 4), Theme.alpha(color, 0.035f));
            }
        }
    }

    // ---- widgets ----
    protected boolean hovered(float x, float y, float w, float h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    protected void button(float x, float y, float w, float h, String label, boolean selected, Runnable action) {
        if (selected) glow(x, y, w, h, h / 2, Theme.accent());
        box(x, y, w, h, h / 2, selected || hovered(x, y, w, h) ? Theme.active() : Theme.pill(),
            selected ? Theme.specular() : Theme.edge());
        centered(label, x + w / 2, y + h / 2, 15, Theme.text());
        click(x, y, w, h, action);
    }

    protected void toggle(String key, float x, float y, boolean on) {
        float f = sizeFactor(), k = approach(knobs.getOrDefault(key, on ? 1f : 0f), on ? 1 : 0);
        knobs.put(key, k);
        box(x, y, 37 * f, 20 * f, 10, on ? Theme.alpha(Theme.accent(), 0.5f) : Theme.pill(), Theme.edge());
        box(x + (3 + 17 * k) * f, y + 3 * f, 14 * f, 14 * f, 7, Theme.alpha(Theme.WHITE, 0.92f), 0);
    }

    protected void segments(float x, float y, float w, int active, IntConsumer pick, String... names) {
        float f = sizeFactor(), h = 27 * f, each = (w - 4) / names.length;
        box(x, y, w, h, 8, Theme.pill(), Theme.edge());
        for (int i = 0; i < names.length; i++) {
            int index = i;
            float sx = x + 2 + i * each;
            if (i == active) box(sx, y + 2, each, h - 4, 6, Theme.active(), Theme.edge());
            fitted(names[i], sx + each / 2, y + h / 2, 14, i == active ? Theme.text() : Theme.dim(), each - 4);
            click(sx, y, each, h, () -> pick.accept(index));
        }
    }

    /** value and the callback are both 0..1. */
    protected void slider(float x, float cy, float w, float value, Consumer<Float> set) {
        box(x, cy - 3, w, 6, 3, Theme.pill(), Theme.edge());
        box(x, cy - 3, w * value, 6, 3, Theme.alpha(Theme.accent(), 0.5f), 0);
        float f = sizeFactor();
        box(x + w * value - 8 * f, cy - 8 * f, 16 * f, 16 * f, 8, Theme.alpha(Theme.WHITE, 0.85f), Theme.edge());
        drag(x - 8, cy - 10, w + 16, 20, px -> set.accept(Math.clamp((px - x) / w, 0f, 1f)));
    }

    private Component ui(String s) { return Component.literal(s).withStyle(FONT); }

    protected float textWidth(String s, float px) { return font.width(ui(s)) * px * Config.data.fontSize / 176f; }

    /** px = font size; cy = vertical centre. */
    protected void text(String s, float x, float cy, float px, int color) {
        float k = px * Config.data.fontSize / 176f;
        g.pose().pushMatrix();
        g.pose().translate(x, cy - 4.5f * k);
        g.pose().scale(k, k);
        g.text(font, ui(s), 0, 0, color, false);
        g.pose().popMatrix();
    }

    protected void centered(String s, float cx, float cy, float px, int color) {
        text(s, cx - textWidth(s, px) / 2, cy, px, color);
    }

    /** Left-aligned text, shrunk to fit max, cut with an ellipsis if still too long. */
    protected void line(String s, float x, float cy, float px, int color, float max) {
        float width = textWidth(s, px), size = width > max ? Math.max(px * 0.8f, px * max / width) : px;
        if (textWidth(s, size) > max) {
            int end = s.length();
            while (end > 0 && textWidth(s.substring(0, end) + "…", size) > max) end--;
            s = s.substring(0, end) + "…";
        }
        text(s, x, cy, size, color);
    }

    /** Centred text, shrunk if wider than max. */
    protected void fitted(String s, float cx, float cy, float px, int color, float max) {
        float width = textWidth(s, px);
        centered(s, cx, cy, width > max ? px * max / width : px, color);
    }

    /** Branding sits on the world, so it stays white in every theme. */
    protected void header(float y, float px, String name) {
        float size = px * 16 / Config.data.fontSize;
        float x = 644 - textWidth("Aqua Client", size) / 2;
        if (Theme.liquid())
            for (int d = 1; d <= 3; d++)
                for (int i = 0; i < 8; i++)
                    text("Aqua Client", x + (float) Math.cos(i * Math.PI / 4) * d * 1.5f,
                        y + (float) Math.sin(i * Math.PI / 4) * d * 1.5f, size, Theme.alpha(Theme.accent(), 0.05f));
        for (float b = 0; b <= 1.5f; b += 0.75f) text("Aqua Client", x + b, y, size, Theme.WHITE);
        centered(name + " • Minecraft 26.3", 644, y + px * 0.75f, 20, 0xCCFFFFFF);
    }

    private static final Map<String, String> ICONS = Map.of(
        "Favorites", "....#....|...###...|#########|.#######.|..#####..|..##.##..|.##...##.",
        "Combat", ".......##|......###|.....###.|#...###..|.#.###...|..###....|..##.....|.#..#....|#....#...",
        "Movement", "..###....|..###....|..###....|..####...|..#######|.########|.########",
        "Render", "..#####..|.##...##.|##..#..##|#..###..#|##..#..##|.##...##.|..#####..",
        "World", "..#####..|.#.###.#.|#..##...#|##.......|###..##.#|#....####|.#....##.|..#####..",
        "Player", "...###...|..#####..|..#####..|...###...|.........|.#######.|#########|#########",
        "Addons", "....#....|..#####..|#########|####.####|####.####|.###.###.|...#.#...",
        "Settings", "...###...|.#.###.#.|..#####..|###...###|###...###|..#####..|.#.###.#.|...###...",
        "Lock", "..#####..|.##...##.|.#.....#.|#########|####.####|####.####|#########");

    protected void icon(String name, float x, float cy, int color) {
        String[] rows = ICONS.getOrDefault(name, "").split("\\|");
        g.pose().pushMatrix();
        g.pose().translate(x, cy - rows.length * 0.75f);
        g.pose().scale(1.5f, 1.5f);
        for (int r = 0; r < rows.length; r++)
            for (int c = 0; c < rows[r].length(); c++)
                if (rows[r].charAt(c) == '#') g.fill(c, r, c + 1, r + 1, color);
        g.pose().popMatrix();
    }
}
