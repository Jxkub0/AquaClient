/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.google.gson.JsonObject;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.events.entity.player.AttackEntityEvent;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** A crosshair of your own in place of the game's. */
final class Crosshair extends Visual {
    enum Shape { Cross, T, Diagonal, Circle, Square, Chevron, None }

    private static final long HIT_NANOS = 350_000_000L;
    private static final Glass GLASS = new Glass();

    private final Setting<Shape> shape = choice("shape", "What it looks like.", Shape.Cross);
    private final Setting<Double> size = number("size", "How long the arms are, or how large the ring.", 7, 1, 30);
    private final Setting<Double> thickness = number("thickness", "How thick the lines are.", 2, 0.5, 8);
    private final Setting<Double> gap = number("gap", "Room left in the middle.", 4, 0, 20);
    private final Setting<Boolean> dot = flag("center-dot", "A dot in the middle.", true);
    private final Setting<Boolean> outline = flag("outline", "A thin dark line around it, for bright places.", true);
    private final Setting<SettingColor> color = color("color", "Color of the crosshair.", ICE);
    private final Setting<Boolean> spread = flag("dynamic-spread", "Opens up while you move or your attack recharges.", true);
    private final Setting<Double> spreadSize = number("spread-size", "How far it opens.", 6, 1, 20);
    private final Setting<Boolean> hits = flag("hit-marker", "Flashes when you hit something.", true);
    private final Setting<SettingColor> hitColor = color("hit-color", "Color of the flash.", CYAN);
    private long hitAt = System.nanoTime() - HIT_NANOS, last = System.nanoTime();
    private float open;

    Crosshair() { super(Visuals.Group.FIRST_PERSON, "crosshair-designer", "Design your own crosshair: shape, size, gap, dot, spread and hit marker."); }

    @EventHandler
    private void onHit(AttackEntityEvent event) { hitAt = System.nanoTime(); }

    /** True if ours was drawn. */
    static boolean replaced(GuiGraphicsExtractor graphics) {
        Crosshair own = Modules.get() == null ? null : Modules.get().get(Crosshair.class);
        return own != null && own.isActive() && !hidden() && own.shown(graphics);
    }

    private boolean shown(GuiGraphicsExtractor graphics) {
        if (mc.player == null || !mc.options.getCameraType().isFirstPerson() || mc.player.isSpectator()
            || mc.debugEntries.isOverlayVisible()) return false;
        draw(graphics);
        return true;
    }

    private void draw(GuiGraphicsExtractor graphics) {
        int scale = mc.getWindow().getGuiScale();
        float width = mc.getWindow().getWidth(), height = mc.getWindow().getHeight(), unit = Math.min(width / 1288, height / 724);
        long now = System.nanoTime();
        var speed = mc.player.getDeltaMovement();
        float charge = mc.player.getAttackStrengthScale(0), wanted = !spread.get() ? 0
            : Math.min(1, (float) Math.hypot(speed.x, speed.z) * 3.2f + (mc.player.onGround() ? 0 : 0.35f) + (1 - charge) * 0.6f);
        open = Glass.ease(open, wanted, Math.min(100, (now - last) / 1e6f) * 1.6f);
        last = now;
        GLASS.g = graphics;
        graphics.pose().pushMatrix();
        // In pixels of the window, so nothing gets blurry.
        graphics.pose().scale(1f / scale, 1f / scale);
        paint(GLASS, Math.round(width / 2), Math.round(height / 2), unit, open, 1 - (now - hitAt) / (float) HIT_NANOS);
        if (charge < 1 && mc.options.attackIndicator().get() == AttackIndicatorStatus.CROSSHAIR) {
            float w = 26 * unit, x = Math.round(width / 2 - w / 2), y = Math.round(height / 2 + 24 * unit), h = Math.max(1, 2 * unit);
            GLASS.box(x, y, w, h, 0, 0x60000000, 0);
            GLASS.box(x, y, w * charge, h, 0, color.get().getPacked(), 0);
        }
        graphics.pose().popMatrix();
    }

    /** Also for the picture in the settings. */
    void paint(Glass p, float cx, float cy, float unit, float open, float hit) {
        float t = Math.max(1, Math.round(thickness.get().floatValue() * unit)), s = size.get().floatValue() * unit,
            free = (gap.get().floatValue() + open * spreadSize.get().floatValue()) * unit;
        if (outline.get()) lines(p, cx, cy, t, s, free, Math.max(1, unit * 0.7f), Theme.alpha(0xFF000000, 0.6f * color.get().a / 255f));
        lines(p, cx, cy, t, s, free, 0, color.get().getPacked());
        if (!hits.get() || hit <= 0) return;
        int flash = Theme.alpha(hitColor.get().getPacked(), hit);
        float from = free + s * 0.6f + (1 - hit) * 3 * unit, to = from + 7 * unit;
        for (int i = 0; i < 4; i++) {
            float dx = (i & 1) == 0 ? 0.707f : -0.707f, dy = i < 2 ? 0.707f : -0.707f;
            p.stroke(cx + dx * from, cy + dy * from, cx + dx * to, cy + dy * to, Math.max(1.5f, 2 * unit), flash);
        }
    }

    /** more: how much wider everything is drawn, for the dark line behind it. */
    private void lines(Glass p, float cx, float cy, float t, float s, float free, float more, int color) {
        float half = (float) Math.floor(t / 2);
        switch (shape.get()) {
            case Cross, T -> {
                block(p, cx - free - s, cy - half, s, t, more, color);
                block(p, cx + free + t % 2, cy - half, s, t, more, color);
                block(p, cx - half, cy + free + t % 2, t, s, more, color);
                if (shape.get() == Shape.Cross) block(p, cx - half, cy - free - s, t, s, more, color);
            }
            case Diagonal -> {
                for (int i = 0; i < 4; i++) {
                    float dx = (i & 1) == 0 ? 0.707f : -0.707f, dy = i < 2 ? 0.707f : -0.707f, a = free - more, b = free + s + more;
                    p.stroke(cx + dx * a, cy + dy * a, cx + dx * b, cy + dy * b, t + 2 * more, color);
                }
            }
            case Circle -> p.ring(cx, cy, free + s + t / 2 + more, t + 2 * more, color);
            case Square -> {
                float r = free + s;
                block(p, cx - r, cy - r, 2 * r, t, more, color);
                block(p, cx - r, cy + r - t, 2 * r, t, more, color);
                block(p, cx - r, cy - r + t + more, t, 2 * (r - t - more), more, 0, color);
                block(p, cx + r - t, cy - r + t + more, t, 2 * (r - t - more), more, 0, color);
            }
            case Chevron -> {
                float r = s + free;
                p.stroke(cx - r - more, cy + r + more, cx + t / 4, cy, t + 2 * more, color);
                p.stroke(cx + r + more, cy + r + more, cx - t / 4, cy, t + 2 * more, color);
            }
            case None -> {}
        }
        if (dot.get()) block(p, cx - half, cy - half, t, t, more, color);
    }

    private static void block(Glass p, float x, float y, float w, float h, float more, int color) { block(p, x, y, w, h, more, more, color); }

    private static void block(Glass p, float x, float y, float w, float h, float moreX, float moreY, int color) {
        p.box(x - moreX, y - moreY, w + 2 * moreX, h + 2 * moreY, 0, color, 0);
    }

    // ---- presets ----
    static final String[] BUILT_IN = {"PvP Dot", "Wide Bow", "Minimal Plus"};

    void preset(int which) {
        for (SettingGroup group : settings) for (Setting<?> s : group) s.reset();
        switch (which) {
            case 0 -> look(Shape.None, 4, 3.5, 0, true, false, Theme.WHITE);
            case 1 -> look(Shape.Circle, 16, 1.5, 6, true, true, 0xFF8FF0C8);
            default -> look(Shape.Cross, 5, 1.5, 1.5, false, false, 0xFFE8F6FF);
        }
    }

    private void look(Shape shape, double size, double thickness, double gap, boolean dot, boolean spread, int color) {
        this.shape.set(shape);
        this.size.set(size);
        this.thickness.set(thickness);
        this.gap.set(gap);
        this.dot.set(dot);
        this.spread.set(spread);
        this.color.set(new SettingColor(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF));
    }

    /** All of its options, for a preset of your own. */
    JsonObject snapshot() {
        JsonObject o = new JsonObject();
        for (SettingGroup group : settings) for (Setting<?> s : group) if (Visuals.value(s) != null) o.add(s.name, Visuals.value(s));
        return o;
    }

    void apply(JsonObject saved) {
        for (SettingGroup group : settings)
            for (Setting<?> s : group) {
                s.reset();
                if (saved.get(s.name) == null) continue;
                try {
                    Visuals.value(s, saved.get(s.name));
                } catch (RuntimeException e) {
                    System.err.println("[Aqua] crosshair preset: " + s.name + " left out: " + e);
                }
            }
    }
}
