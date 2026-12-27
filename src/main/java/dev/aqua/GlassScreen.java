/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Draws on a 1288x724 virtual canvas (half the mockup size) scaled to any window. */
abstract class GlassScreen extends Screen {
    interface Drag { void to(float x, float y); }
    private record Hit(float x, float y, float w, float h, Runnable left, Runnable right, Drag drag) {}

    private final List<Hit> hits = new ArrayList<>();
    private Drag dragging;
    private float scale, ox, oy;
    protected final Glass glass = new Glass();
    protected GuiGraphicsExtractor g;
    protected float mx, my;
    private long last = System.nanoTime();
    private float frameMs;
    private Integer vanillaBlur;
    private final Map<String, Float> knobs = new HashMap<>();
    /** Open/close progress 0..1. Screens that do not animate start fully open. */
    private float opened = 1;
    private boolean closing;
    private int closingTicks;

    GlassScreen() { super(Component.literal("Aqua Client")); }

    protected abstract void draw();

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        g = graphics;
        glass.g = graphics;
        long now = System.nanoTime();
        // Capped, so a hitch does not skip an animation.
        frameMs = Math.min(100, (now - last) / 1e6f);
        last = now;
        opened = Math.clamp(opened + (closing ? -1 : 1) * frameMs * Config.data.animationSpeed / 180f, 0f, 1f);
        float left = 1 - opened, open = 1 - left * left * left;
        glass.alpha = open;
        // Growing the canvas itself keeps the mouse lined up with what is on screen.
        scale = Math.min(width / 1288f, height / 724f) * (0.92f + 0.08f * open);
        ox = (width - 1288 * scale) / 2;
        oy = (height - 724 * scale) / 2;
        mx = (mouseX - ox) / scale;
        my = (mouseY - oy) / scale;
        hits.clear();
        applyBlur(open);
        g.pose().pushMatrix();
        g.pose().translate(ox, oy);
        g.pose().scale(scale, scale);
        draw();
        g.pose().popMatrix();
        glass.alpha = 1;
        Toasts.draw(graphics, true);
    }

    /** Call from the constructor to scale and fade in. */
    protected void animateOpen() { opened = 0; }

    protected boolean closing() { return closing; }

    /** Plays the opening backwards, then calls finishClose. */
    protected void animateClose() { closing = true; }

    protected void finishClose() {}

    @Override
    public void tick() {
        super.tick();
        // The tick count covers a minimised window, which draws no frames.
        if (closing && (opened <= 0 || ++closingTicks > 10)) finishClose();
    }

    /** Blur depth drives the vanilla menu blur while this screen is open. */
    private void applyBlur(float open) {
        var option = minecraft.options.menuBackgroundBlurriness();
        if (vanillaBlur == null) vanillaBlur = option.get();
        int wanted = Math.round(Config.data.blurDepth * open);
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

    /** The whole window in canvas units; on wide or tall windows it extends past the canvas. */
    protected float viewX() { return -ox / scale; }
    protected float viewY() { return -oy / scale; }
    protected float viewWidth() { return width / scale; }
    protected float viewHeight() { return height / scale; }

    /** Eases current towards target at the configured animation speed. */
    protected float approach(float current, float target) {
        return Glass.ease(current, target, frameMs);
    }

    /** A value remembered under key that eases towards target. It starts out at rest. */
    protected float eased(String key, float target) {
        float value = approach(knobs.getOrDefault(key, target), target);
        knobs.put(key, value);
        return value;
    }

    protected float hover(String key, float x, float y, float w, float h) {
        return eased("hover/" + key, hovered(x, y, w, h) ? 1 : 0);
    }

    protected static float sizeFactor() {
        return switch (Config.data.buttonSize) {
            case COMPACT -> 0.85f;
            case NORMAL -> 1;
            case LARGE -> 1.15f;
        };
    }

    /** Our text fields are invisible widgets: Tab and the arrows must not move the focus to one out of sight. */
    @Override
    public boolean keyPressed(KeyEvent e) {
        int key = e.key();
        if (key == InputConstants.KEY_TAB || key == InputConstants.KEY_UP || key == InputConstants.KEY_DOWN
            || key == InputConstants.KEY_LEFT || key == InputConstants.KEY_RIGHT) {
            if (getFocused() != null) getFocused().keyPressed(e);
            return true;
        }
        return super.keyPressed(e);
    }

    /** Whether key presses currently go into a text field or a keybind. */
    protected boolean typing() { return getFocused() instanceof EditBox; }

    @Override public boolean isPauseScreen() { return false; }

    // ---- input ----
    protected void click(float x, float y, float w, float h, Runnable left) { hits.add(new Hit(x, y, w, h, left, null, null)); }
    protected void click(float x, float y, float w, float h, Runnable left, Runnable right) { hits.add(new Hit(x, y, w, h, left, right, null)); }
    protected void drag(float x, float y, float w, float h, Drag d) { drag(x, y, w, h, d, null); }
    protected void drag(float x, float y, float w, float h, Drag d, Runnable right) { hits.add(new Hit(x, y, w, h, null, right, d)); }
    /** Makes everything drawn so far unclickable (used under popups). */
    protected void blockBelow() { hits.clear(); }
    /** Draws something that is on its way out and must not react any more. */
    protected void inert(Runnable drawing) {
        int before = hits.size();
        drawing.run();
        hits.subList(before, hits.size()).clear();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
        if (closing) return true;
        float x = (float) (e.x() - ox) / scale, y = (float) (e.y() - oy) / scale;
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (x < h.x || y < h.y || x >= h.x + h.w || y >= h.y + h.h) continue;
            if (h.drag != null && e.button() == InputConstants.MOUSE_BUTTON_LEFT) { dragging = h.drag; dragging.to(x, y); }
            else {
                Runnable r = e.button() == InputConstants.MOUSE_BUTTON_LEFT ? h.left
                    : e.button() == InputConstants.MOUSE_BUTTON_RIGHT ? h.right : null;
                if (r != null) r.run();
            }
            return true;
        }
        return super.mouseClicked(e, doubled);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (dragging == null) return super.mouseDragged(e, dx, dy);
        dragging.to((float) (e.x() - ox) / scale, (float) (e.y() - oy) / scale);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        dragging = null;
        return super.mouseReleased(e);
    }

    // ---- drawing (shared with the HUD, see Glass) ----
    protected void box(float x, float y, float w, float h, float r, int fill, int edge) { glass.box(x, y, w, h, r, fill, edge); }
    protected void glow(float x, float y, float w, float h, float r, int color) { glass.glow(x, y, w, h, r, color, 5); }
    protected void orb(float cx, float cy, float radius, int color) { glass.orb(cx, cy, radius, color); }
    protected float textWidth(String s, float px) { return glass.textWidth(s, px); }
    protected void text(String s, float x, float cy, float px, int color) { glass.text(s, x, cy, px, color); }
    protected void centered(String s, float cx, float cy, float px, int color) { glass.centered(s, cx, cy, px, color); }
    protected void line(String s, float x, float cy, float px, int color, float max) { glass.line(s, x, cy, px, color, max); }
    protected void label(String s, float x, float cy, float px, int color, float max) { glass.label(s, x, cy, px, color, max); }
    protected void fitted(String s, float cx, float cy, float px, int color, float max) { glass.fitted(s, cx, cy, px, color, max); }

    // ---- widgets ----
    protected boolean hovered(float x, float y, float w, float h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    protected void button(float x, float y, float w, float h, String label, boolean selected, Runnable action) {
        float lit = selected ? 1 : hover(x + "," + y, x, y, w, h);
        if (selected) glow(x, y, w, h, h / 2, Theme.accent());
        box(x, y, w, h, h / 2, Theme.blend(Theme.pill(), Theme.active(), lit),
            selected ? Theme.specular() : Theme.edge());
        fitted(label, x + w / 2, y + h / 2, 15, Theme.text(), w - 16);
        click(x, y, w, h, action);
    }

    protected void toggle(String key, float x, float y, boolean on) {
        float f = sizeFactor(), k = eased(key, on ? 1 : 0);
        float lit = hover("toggle/" + key, x, y, 37 * f, 20 * f);
        box(x, y, 37 * f, 20 * f, 10, Theme.blend(Theme.blend(Theme.pill(), Theme.active(), lit),
            Theme.alpha(Theme.accent(), 0.5f + 0.12f * lit), k), Theme.blend(Theme.edge(), Theme.specular(), lit));
        box(x + (3 + 17 * k) * f, y + 3 * f, 14 * f, 14 * f, 7, Theme.alpha(Theme.WHITE, 0.92f), 0);
    }

    protected void segments(float x, float y, float w, int active, IntConsumer pick, String... names) {
        float f = sizeFactor(), h = 27 * f, each = (w - 4) / names.length;
        box(x, y, w, h, 8, Theme.pill(), Theme.edge());
        for (int i = 0; i < names.length; i++) {
            int index = i;
            float sx = x + 2 + i * each;
            if (i == active) box(sx, y + 2, each, h - 4, 6, Theme.active(), Theme.edge());
            fitted(names[i], sx + each / 2, y + h / 2, 14, i == active ? Theme.text() : Theme.dim(), each - 12);
            click(sx, y, each, h, () -> pick.accept(index));
        }
    }

    /** value and the callback are both 0..1. */
    protected void slider(float x, float cy, float w, float value, Consumer<Float> set) {
        box(x, cy - 3, w, 6, 3, Theme.pill(), Theme.edge());
        box(x, cy - 3, w * value, 6, 3, Theme.alpha(Theme.accent(), 0.5f), 0);
        float f = sizeFactor();
        box(x + w * value - 8 * f, cy - 8 * f, 16 * f, 16 * f, 8, Theme.alpha(Theme.WHITE, 0.85f), Theme.edge());
        drag(x - 8, cy - 10, w + 16, 20, (px, py) -> set.accept(Math.clamp((px - x) / w, 0f, 1f)));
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
        centered(name + " • " + AddonStore.GAME, 644, y + px * 0.75f, 20, 0xCCFFFFFF);
    }

    private static final Map<String, String> ICONS = Map.of(
        "Favorites", "....#....|...###...|#########|.#######.|..#####..|..##.##..|.##...##.",
        "Combat", ".......##|......###|.....###.|#...###..|.#.###...|..###....|..##.....|.#..#....|#....#...",
        "Movement", "..###....|..###....|..###....|..####...|..#######|.########|.########",
        "Render", "..#####..|.##...##.|##..#..##|#..###..#|##..#..##|.##...##.|..#####..",
        "Visuals", "....#....|...###...|.#######.|...###...|.#..#..#.|###...###|.#.....#.",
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
                if (rows[r].charAt(c) == '#') glass.fill(c, r, c + 1, r + 1, color);
        g.pose().popMatrix();
    }
}
