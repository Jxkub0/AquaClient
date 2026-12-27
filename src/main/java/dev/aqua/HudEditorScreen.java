/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;

/** Drag the HUD widgets around over the live game view. */
final class HudEditorScreen extends GlassScreen {
    private static final float GRID = 40, MARGIN = 10, REACH = 8;

    private HudOverlay.Widget held;
    private float grabX, grabY;
    /** Lines the held widget is snapped to, or NaN. */
    private float guideX = Float.NaN, guideY = Float.NaN;

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        // No blur: positions are judged against the real game view.
        if (minecraft.level == null) super.extractBackground(graphics, mouseX, mouseY, delta);
    }

    @Override
    protected void draw() {
        float w = viewWidth(), h = viewHeight();
        g.pose().pushMatrix();
        g.pose().translate(viewX(), viewY());
        box(0, 0, w, h, 0, 0x30000000, 0);
        if (Config.data.hud.snap) grid(w, h);
        for (HudOverlay.Widget widget : HudOverlay.Widget.values()) widget(widget, w, h);
        g.pose().popMatrix();
        // Out of the way while dragging, so the middle of the screen is usable too.
        if (held == null) controls();
    }

    private void grid(float w, float h) {
        int faint = Theme.alpha(Theme.WHITE, 0.08f), centre = Theme.alpha(Theme.WHITE, 0.2f);
        for (float x = GRID; x < w; x += GRID) box(x, 0, 1, h, 0, faint, 0);
        for (float y = GRID; y < h; y += GRID) box(0, y, w, 1, 0, faint, 0);
        box(w / 2, 0, 1, h, 0, centre, 0);
        box(0, h / 2, w, 1, 0, centre, 0);
        int guide = Theme.alpha(Theme.accent(), 0.8f);
        if (held != null && !Float.isNaN(guideX)) box(Math.min(guideX, w - 1), 0, 1, h, 0, guide, 0);
        if (held != null && !Float.isNaN(guideY)) box(0, Math.min(guideY, h - 1), w, 1, 0, guide, 0);
    }

    private void widget(HudOverlay.Widget widget, float w, float h) {
        HudOverlay.Layout l = HudOverlay.layout(glass, widget, w, h, true);
        Config.HudWidget at = widget.config();
        if (at.enabled) HudOverlay.draw(glass, l);
        else {
            g.nextStratum();
            box(l.x(), l.y(), l.w(), l.h(), 10, Theme.alpha(Theme.pill(), 0.35f), Theme.alpha(Theme.edge(), 0.6f));
            fitted(widget.label + " (off)", l.x() + l.w() / 2, l.y() + l.h() / 2, 13, 0xA0FFFFFF, l.w() - 12);
        }
        // Mouse input is in canvas units; the layout is in window units.
        float left = l.x() + viewX(), top = l.y() + viewY();
        if (held == widget || held == null && hovered(left, top, l.w(), l.h()))
            box(l.x() - 4, l.y() - 4, l.w() + 8, l.h() + 8, 12, Theme.alpha(Theme.WHITE, 0.05f), Theme.specular());
        drag(left, top, l.w(), l.h(), (x, y) -> move(widget, x, y), () -> at.enabled = !at.enabled);
    }

    private void move(HudOverlay.Widget widget, float mouseX, float mouseY) {
        float w = viewWidth(), h = viewHeight();
        HudOverlay.Layout l = HudOverlay.layout(glass, widget, w, h, true);
        if (held != widget) {
            held = widget;
            grabX = mouseX - l.x();
            grabY = mouseY - l.y();
            guideX = guideY = Float.NaN;
            return;
        }
        float x = Math.clamp(mouseX - grabX, 0, Math.max(0, w - l.w()));
        float y = Math.clamp(mouseY - grabY, 0, Math.max(0, h - l.h()));
        guideX = guideY = Float.NaN;
        if (Config.data.hud.snap) {
            float sx = snap(x, l.w(), w), sy = snap(y, l.h(), h);
            if (!Float.isNaN(sx)) { x = sx; guideX = guide(sx, l.w(), w); }
            if (!Float.isNaN(sy)) { y = sy; guideY = guide(sy, l.h(), h); }
        }
        widget.config().place(fraction(x, l.w(), w), fraction(y, l.h(), h));
    }

    private static float fraction(float pos, float size, float total) {
        return total > size ? Math.clamp(pos / (total - size), 0f, 1f) : 0;
    }

    /** The edge, margin, centre or grid position within reach, or NaN. Edges and centre win over the grid. */
    private static float snap(float pos, float size, float total) {
        float free = total - size, best = Float.NaN, reach = REACH;
        for (float target : new float[] {0, MARGIN, free / 2, free - MARGIN, free})
            if (target >= 0 && Math.abs(pos - target) <= reach) {
                best = target;
                reach = Math.abs(pos - target);
            }
        if (!Float.isNaN(best)) return best;
        float line = Math.round(pos / GRID) * GRID;
        return line <= free && Math.abs(pos - line) <= REACH ? line : Float.NaN;
    }

    /** Which side of the widget the guide line touches. */
    private static float guide(float pos, float size, float total) {
        float free = total - size;
        if (Math.abs(pos - free / 2) < 0.01f) return total / 2;
        return pos > free / 2 && pos >= free - MARGIN - 0.01f ? pos + size : pos;
    }

    private void controls() {
        g.nextStratum();
        orb(420, 390, 110, Theme.orbA());
        orb(868, 420, 110, Theme.orbB());
        header(268, 44, Config.data.name);
        box(364, 330, 560, 140, 18, Theme.popup(), Theme.edge());
        click(364, 330, 560, 140, () -> {});
        fitted("Drag to move • Right-click a widget to show or hide it", 644, 351, 14, Theme.dim(), 530);
        HudOverlay.Widget[] widgets = HudOverlay.Widget.values();
        for (int i = 0; i < widgets.length; i++) {
            Config.HudWidget at = widgets[i].config();
            button(382 + i * 177, 372, 170, 34, widgets[i].label + (at.enabled ? ": On" : ": Off"), at.enabled,
                () -> at.enabled = !at.enabled);
        }
        Config.Hud hud = Config.data.hud;
        button(382, 420, 170, 34, "Snapping: " + (hud.snap ? "On" : "Off"), hud.snap, () -> hud.snap = !hud.snap);
        button(559, 420, 170, 34, "Reset Positions", false, hud::resetPositions);
        button(736, 420, 170, 34, "Done", false, this::onClose);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        if (held != null) {
            held = null;
            Config.save();
        }
        return super.mouseReleased(e);
    }

    /** Closing also saves, see GlassScreen.removed. */
    @Override
    public void onClose() {
        minecraft.gui.setScreen(HubScreen.settings());
    }
}
