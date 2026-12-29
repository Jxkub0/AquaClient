/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2FloatOpenHashMap;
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
    /** Where the part of the menu being drawn really is, see at(). */
    private float partX, partY, partScale = 1;
    protected final Glass glass = new Glass();
    protected GuiGraphicsExtractor g;
    protected float mx, my;
    private long last = System.nanoTime();
    private float frameMs;
    private Integer vanillaBlur;
    /** Animated values by kind and name, and those of buttons by where they are: no key is put together while drawing. */
    private final Map<String, Object2FloatOpenHashMap<String>> knobs = new HashMap<>();
    private final Long2FloatOpenHashMap spots = new Long2FloatOpenHashMap();
    /** Open/close progress 0..1. Screens that do not animate start fully open. */
    private float opened = 1;
    private boolean closing;
    private int closingTicks;

    GlassScreen() { super(Component.literal("Aqua Client")); }

    protected abstract void draw();

    /** Makes the canvas larger or smaller than the window. */
    protected float zoom() { return 1; }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        // A clean screenshot is being taken; what was there stays clickable.
        if (Shots.hiding()) return;
        g = graphics;
        glass.g = graphics;
        long now = System.nanoTime();
        // Capped, so a hitch does not skip an animation.
        frameMs = Math.min(100, (now - last) / 1e6f);
        last = now;
        opened = Glass.still() ? closing ? 0 : 1
            : Math.clamp(opened + (closing ? -1 : 1) * frameMs * Config.data.animationSpeed / 180f, 0f, 1f);
        float left = 1 - opened, open = 1 - left * left * left;
        glass.alpha = open;
        // Growing the canvas itself keeps the mouse lined up with what is on screen.
        scale = Math.min(width / 1288f, height / 724f) * zoom() * (0.92f + 0.08f * open);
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

    /** Once more as it was, below a screen that covers it: nothing in it reacts to the mouse. */
    void behind(GuiGraphicsExtractor graphics) {
        g = graphics;
        glass.g = graphics;
        last = System.nanoTime();
        frameMs = 0;
        opened = 1;
        glass.alpha = 1;
        scale = Math.min(width / 1288f, height / 724f) * zoom();
        ox = (width - 1288 * scale) / 2;
        oy = (height - 724 * scale) / 2;
        mx = my = -100_000;
        hits.clear();
        g.pose().pushMatrix();
        g.pose().translate(ox, oy);
        g.pose().scale(scale, scale);
        draw();
        g.pose().popMatrix();
    }

    /** Whether the quick search may open on top of this one right now. */
    boolean searchable() { return false; }

    /** Gives back what is only needed while this screen can be seen. */
    void release() {}

    /** Draws something laid out for another place: its x, y becomes toX, toY, and it grows by size. Clicks follow. */
    protected void at(float x, float y, float toX, float toY, float size, Runnable drawing) {
        float oldX = partX, oldY = partY, oldScale = partScale, oldMx = mx, oldMy = my;
        float moveX = toX - x * size, moveY = toY - y * size;
        partX += moveX * partScale;
        partY += moveY * partScale;
        partScale *= size;
        mx = (mx - moveX) / size;
        my = (my - moveY) / size;
        g.pose().pushMatrix();
        g.pose().translate(moveX, moveY);
        g.pose().scale(size, size);
        drawing.run();
        g.pose().popMatrix();
        partX = oldX;
        partY = oldY;
        partScale = oldScale;
        mx = oldMx;
        my = oldMy;
    }

    private void hit(float x, float y, float w, float h, Runnable left, Runnable right, Drag d) {
        Drag to = d;
        if (d != null && (partScale != 1 || partX != 0 || partY != 0)) {
            float px = partX, py = partY, size = partScale;
            to = (dx, dy) -> d.to((dx - px) / size, (dy - py) / size);
        }
        hits.add(new Hit(partX + x * partScale, partY + y * partScale, w * partScale, h * partScale, left, right, to));
    }

    /** Where a point of the part being drawn is on the whole canvas. */
    protected float rootX(float x) { return partX + x * partScale; }
    protected float rootY(float y) { return partY + y * partScale; }
    protected float partScale() { return partScale; }

    protected float frameMs() { return frameMs; }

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
        Backups.later();
        super.removed();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        if (Shots.hiding() && minecraft.level != null) return;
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
    protected float eased(String key, float target) { return eased("", key, target); }

    protected float eased(String kind, String key, float target) {
        Object2FloatOpenHashMap<String> known = knobs.get(kind);
        if (known == null) knobs.put(kind, known = new Object2FloatOpenHashMap<>());
        float value = approach(known.getOrDefault(key, target), target);
        known.put(key, value);
        return value;
    }

    protected float hover(String key, float x, float y, float w, float h) { return hover("", key, x, y, w, h); }

    protected float hover(String kind, String key, float x, float y, float w, float h) {
        return eased(kind.isEmpty() ? "hover" : kind.equals("card") ? "hover/card" : kind.equals("mod") ? "hover/mod" : kind.equals("chip") ? "hover/chip"
            : kind.equals("recent") ? "hover/recent" : kind.equals("toggle") ? "hover/toggle" : "hover/tab", key, hovered(x, y, w, h) ? 1 : 0);
    }

    /** For what has no name but always is in the same place. */
    protected float hoverAt(float x, float y, float w, float h) {
        long at = (long) Float.floatToIntBits(x) << 32 | Float.floatToIntBits(y) & 0xFFFFFFFFL;
        float target = hovered(x, y, w, h) ? 1 : 0, value = approach(spots.getOrDefault(at, target), target);
        spots.put(at, value);
        return value;
    }

    /** Whether something is being dragged. */
    protected boolean dragging() { return dragging != null; }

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
    protected void click(float x, float y, float w, float h, Runnable left) { hit(x, y, w, h, left, null, null); }
    protected void click(float x, float y, float w, float h, Runnable left, Runnable right) { hit(x, y, w, h, left, right, null); }
    protected void drag(float x, float y, float w, float h, Drag d) { drag(x, y, w, h, d, null); }
    protected void drag(float x, float y, float w, float h, Drag d, Runnable right) { hit(x, y, w, h, null, right, d); }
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
                if (r != null) {
                    UiSounds.click();
                    r.run();
                }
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
    /** Drifts and breathes a little, unless told to keep still. */
    protected void orb(float cx, float cy, float radius, int color) {
        if (Config.data.animatedOrbs && !Config.data.reduceMotion && !Quality.dropped()) {
            double t = System.currentTimeMillis() % 3_600_000 / 1000.0 + cx;
            cx += (float) Math.sin(t * 0.45) * radius * 0.09f;
            cy += (float) Math.cos(t * 0.36) * radius * 0.09f;
            radius *= 1 + 0.05f * (float) Math.sin(t * 0.8);
        }
        glass.orb(cx, cy, radius, color);
    }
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
        float lit = selected ? 1 : hoverAt(x, y, w, h);
        if (selected) glow(x, y, w, h, h / 2, Theme.accent());
        box(x, y, w, h, h / 2, Theme.blend(Theme.pill(), Theme.active(), lit),
            selected ? Theme.specular() : Theme.edge());
        fitted(label, x + w / 2, y + h / 2, 15, Theme.text(), w - 16);
        click(x, y, w, h, action);
    }

    protected void toggle(String key, float x, float y, boolean on) {
        float f = sizeFactor(), k = eased(key, on ? 1 : 0);
        float lit = hover("toggle", key, x, y, 37 * f, 20 * f);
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

    /** A setting that is on or off, with a line about it. */
    protected void option(String key, float x, float y, float w, String title, String hint, boolean on, Runnable flip) {
        float f = sizeFactor(), h = 46, over = hover(key, x, y, w, h), room = w - 40 - 37 * f;
        box(x, y, w, h, 12, Theme.blend(Theme.pill(), Theme.active(), over * 0.6f), Theme.blend(Theme.edge(), Theme.specular(), over * 0.5f));
        line(title, x + 14, y + 15, 15, Theme.text(), room);
        line(hint, x + 14, y + 33, 12, Theme.dim(), room);
        toggle(key, x + w - 14 - 37 * f, y + h / 2 - 10 * f, on);
        click(x, y, w, h, () -> {
            flip.run();
            Config.save();
        });
    }

    /** A labelled slider on one line; shown is what it stands at. */
    protected void tuner(float x, float cy, float w, String title, String shown, float value, Consumer<Float> set) {
        float named = Math.min(150, w * 0.42f), says = 50;
        label(title, x, cy, 14, Theme.text(), named - 10);
        slider(x + named, cy, w - named - says - 14, Math.clamp(value, 0, 1), set);
        line(shown, x + w - says, cy, 13, Theme.dim(), says);
    }

    /** Branding sits on the world, so it stays white in every theme. */
    protected void header(float y, float px, String name) { header(644, y, px, name); }

    protected void header(float cx, float y, float px, String name) {
        brand(cx, y, px, "Aqua Client", name + " • " + AddonStore.GAME);
    }

    /** The two lines at the top of a menu. */
    protected void brand(float cx, float y, float px, String title, String under) {
        float size = px * 16 / Config.data.fontSize;
        float full = textWidth(title, size);
        // Words of your own may be longer than ours.
        if (full > 1180) size *= 1180 / full;
        float x = cx - textWidth(title, size) / 2;
        if (Theme.liquid())
            for (int d = 1; d <= 3; d++)
                for (int i = 0; i < 8; i++)
                    text(title, x + (float) Math.cos(i * Math.PI / 4) * d * 1.5f,
                        y + (float) Math.sin(i * Math.PI / 4) * d * 1.5f, size, Theme.alpha(Theme.accent(), 0.05f));
        for (float b = 0; b <= 1.5f; b += 0.75f) text(title, x + b * px / 58, y, size, Theme.WHITE);
        fitted(under, cx, y + px * 0.75f, Math.max(13, Math.min(20, px * 0.35f)), 0xCCFFFFFF, 1180);
    }

    private static final Map<String, byte[]> ICONS = new HashMap<>();

    /** Rows of a picture, joined into as few rectangles as it takes. */
    private static void drawn(String name, String picture) {
        String[] rows = picture.split("\\|");
        var cells = new java.io.ByteArrayOutputStream();
        for (int r = 0; r < rows.length; r++)
            for (int c = 0; c < rows[r].length(); c++) {
                if (rows[r].charAt(c) != '#') continue;
                int end = c;
                while (end < rows[r].length() && rows[r].charAt(end) == '#') end++;
                cells.writeBytes(new byte[] {(byte) c, (byte) r, (byte) end, (byte) (r + 1)});
                c = end;
            }
        ICONS.put(name, cells.toByteArray());
    }

    static {
        drawn("Favorites", "....#....|...###...|#########|.#######.|..#####..|..##.##..|.##...##.");
        drawn("Combat", ".......##|......###|.....###.|#...###..|.#.###...|..###....|..##.....|.#..#....|#....#...");
        drawn("Movement", "..###....|..###....|..###....|..####...|..#######|.########|.########");
        drawn("Render", "..#####..|.##...##.|##..#..##|#..###..#|##..#..##|.##...##.|..#####..");
        drawn("Visuals", "....#....|...###...|.#######.|...###...|.#..#..#.|###...###|.#.....#.");
        drawn("World", "..#####..|.#.###.#.|#..##...#|##.......|###..##.#|#....####|.#....##.|..#####..");
        drawn("Player", "...###...|..#####..|..#####..|...###...|.........|.#######.|#########|#########");
        drawn("Gallery", "#########|#.......#|#.#...#.#|#....###.|#.#.#####|#########|#########");
        drawn("Addons", "....#....|..#####..|#########|####.####|####.####|.###.###.|...#.#...");
        drawn("Settings", "...###...|.#.###.#.|..#####..|###...###|###...###|..#####..|.#.###.#.|...###...");
        drawn("Pencil", "......##.|.....#.##|....###.#|...#.###.|..#...#..|.#...#...|##.#....|###.....|##.......");
        drawn("Lock", "..#####..|.##...##.|.#.....#.|#########|####.####|####.####|#########");
        drawn("Search", ".####....|#....#...|#....#...|#....#...|.####....|.....##..|......##.");
        drawn("Pin", "..####...|...##....|...##....|.######..|...##....|...##....|...#.....");
        drawn("Warning", "....#....|...###...|...#.#...|..##.##..|..##.##..|.#######.|.###.###.|#########");
        drawn("On", "....#....|..#.#.#..|.#..#..#.|#...#...#|#.......#|.#.....#.|..#####..");
    }

    protected void icon(String name, float x, float cy, int color) {
        byte[] cells = ICONS.get(name);
        if (cells != null) glass.cells(x, cy - cells[cells.length - 1] * 0.75f, 1.5f, cells, color);
    }

    /** A text field of ours: the widget only takes the typing. */
    protected void field(EditBox box, String hint, float x, float y, float w, float h, float px) {
        boolean focused = getFocused() == box;
        String typed = box.getValue();
        box(x, y, w, h, Math.min(8, h / 3), Theme.pill(), focused ? Theme.specular() : Theme.edge());
        line(typed.isEmpty() && !focused ? hint : focused && System.currentTimeMillis() / 500 % 2 == 0 ? typed + "|" : typed,
            x + 11, y + h / 2, px, typed.isEmpty() && !focused ? Theme.faint() : Theme.text(), w - 22);
        click(x, y, w, h, () -> setFocused(box));
    }

    protected EditBox input(EditBox before, String label, int max) {
        String value = before == null ? "" : before.getValue();
        EditBox box = new EditBox(font, 0, 0, 1, 1, Component.literal(label));
        box.setMaxLength(max);
        box.setValue(value);
        addWidget(box);
        return box;
    }
}
