/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;

/** Moves, resizes and restyles everything on the HUD over the live game view. */
final class HudEditorScreen extends GlassScreen {
    private static final float GRID = 40, MARGIN = 10, REACH = 8;
    private static final int[] SWATCHES = {0x913DE2, 0xA08CFF, 0x78C8FF, 0x5FE3F5, 0x6FE8B0, 0xFFD65A, 0xFFB648, 0xFF9EC4, 0xFF6B6B, 0xE8F6FF};

    private HudOverlay.Item held, picked;
    private boolean sizing;
    private float grabX, grabY;
    /** Lines the held widget is snapped to, or NaN. */
    private float guideX = Float.NaN, guideY = Float.NaN;
    private float panelX = 334, panelY = 220;
    private boolean folded, screens;
    private int first;

    private final Screen back;
    /** Ours and, below them, those of the game. */
    private List<HudOverlay.Item> all = List.of(), of;

    HudEditorScreen() { this(null, null); }

    /** back: where Done leads to, null for the settings. picked: what to start with, or null. */
    HudEditorScreen(Screen back, HudOverlay.Item picked) {
        this.back = back;
        this.picked = picked;
        if (picked != null) first = Math.max(0, everything().indexOf(picked)) / 12 * 12;
    }

    private List<HudOverlay.Item> everything() {
        List<HudOverlay.Item> ours = HudOverlay.items();
        if (of == ours) return all;
        of = ours;
        all = new ArrayList<>(ours);
        all.addAll(GameHud.all());
        return all;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        // No blur: positions are judged against the real game view.
        if (minecraft.level == null) super.extractBackground(graphics, mouseX, mouseY, delta);
    }

    @Override
    protected void draw() {
        Theme.preview = null;
        float w = viewWidth(), h = viewHeight();
        List<HudOverlay.Item> items = everything();
        if (picked != null && !items.contains(picked)) picked = null;
        at(0, 0, viewX(), viewY(), 1, () -> {
            box(0, 0, w, h, 0, 0x30000000, 0);
            if (Config.data.hud.snap) grid(w, h);
            // The game's own parts lie below, so they never cover one of ours.
            for (int i = HudOverlay.items().size(); i < items.size(); i++) if (items.get(i) != picked) widget(items.get(i), w, h);
            for (int i = 0; i < HudOverlay.items().size(); i++) if (items.get(i) != picked) widget(items.get(i), w, h);
            // Whatever lies over it, the picked one can be reached.
            if (picked != null) widget(picked, w, h);
        });
        bar();
        // Out of the way while dragging, so the middle of the screen is usable too.
        if (held == null) panel(items);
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

    private void widget(HudOverlay.Item item, float w, float h) {
        HudOverlay.Layout l = HudOverlay.layout(glass, item, w, h, true);
        if (item instanceof GameHud part) game(part, l);
        else if (item.on()) HudOverlay.draw(glass, l);
        else {
            // Those that are off only show up once picked or under the mouse, or the screen would be full of them.
            boolean seen = item == picked || hovered(l.x(), l.y(), l.w(), l.h());
            g.nextStratum();
            box(l.x(), l.y(), l.w(), l.h(), 10, seen ? Theme.alpha(Theme.popup(), 0.85f) : Theme.alpha(Theme.pill(), 0.4f), seen ? Theme.edge() : 0);
            if (seen) fitted(item.label() + " (off)", l.x() + l.w() / 2, l.y() + l.h() / 2, 13, Theme.text(), l.w() - 12);
        }
        boolean chosen = item == picked;
        if (held == item || chosen || held == null && hovered(l.x(), l.y(), l.w(), l.h()))
            box(l.x() - 4, l.y() - 4, l.w() + 8, l.h() + 8, 12, Theme.alpha(Theme.WHITE, 0.05f), chosen ? Theme.accent() : Theme.specular());
        drag(l.x(), l.y(), l.w(), l.h(), (x, y) -> move(item, x, y, w, h, false), item::flip);
        if (!chosen) return;
        // At the corner that faces the middle, so it cannot be off the screen.
        boolean left = item.config().x > 0.5f, top = item.config().y > 0.5f;
        float cx = left ? l.x() - 4 : l.x() + l.w() + 4, cy = top ? l.y() - 4 : l.y() + l.h() + 4;
        box(cx - 8, cy - 8, 16, 16, 8, Theme.popup(), Theme.accent());
        box(cx - 3, cy - 3, 6, 6, 3, Theme.WHITE, 0);
        drag(cx - 12, cy - 12, 24, 24, (x, y) -> move(item, x, y, w, h, true));
    }

    /** The game draws it itself, if there is anything to draw right now; otherwise its place is marked. */
    private void game(GameHud part, HudOverlay.Layout l) {
        if (part.there()) return;
        boolean seen = part == picked || hovered(l.x(), l.y(), l.w(), l.h()), board = part == GameHud.scoreboard();
        if (!seen && !(board && part.on())) return;
        g.nextStratum();
        box(l.x(), l.y(), l.w(), l.h(), Math.min(10, l.h() / 3), Theme.alpha(Theme.popup(), 0.75f), Theme.edge());
        String says = part.on() ? part.label() : part.label() + " (hidden)";
        if (!board || !part.on()) {
            fitted(says, l.x() + l.w() / 2, l.y() + l.h() / 2, Math.min(13, l.h() * 0.7f), Theme.text(), l.w() - 10);
            return;
        }
        // There is none on this server: an example to move around.
        float row = l.h() / 6;
        fitted(says, l.x() + l.w() / 2, l.y() + row / 2, row * 0.7f, Theme.text(), l.w() - 10);
        for (int i = 1; i < 6; i++) {
            line(EXAMPLE[i - 1], l.x() + 8, l.y() + row * (i + 0.5f), row * 0.6f, Theme.dim(), l.w() * 0.7f);
            text(DIGITS[i - 1], l.x() + l.w() - 8 - textWidth(DIGITS[i - 1], row * 0.6f), l.y() + row * (i + 0.5f), row * 0.6f, Theme.WARN);
        }
    }

    private static final String[] EXAMPLE = {"Kills", "Deaths", "Coins", "Online", "Level"}, DIGITS = {"12", "3", "480", "27", "9"};

    private void move(HudOverlay.Item item, float mouseX, float mouseY, float w, float h, boolean size) {
        HudOverlay.Layout l = HudOverlay.layout(glass, item, w, h, true);
        if (held != item) {
            held = picked = item;
            sizing = size;
            grabX = mouseX - l.x();
            grabY = mouseY - l.y();
            guideX = guideY = Float.NaN;
            return;
        }
        guideX = guideY = Float.NaN;
        Config.HudWidget at = item.config();
        if (sizing) {
            // The far corner stays where it is.
            float fx = at.x > 0.5f ? l.x() + l.w() : l.x(), fy = at.y > 0.5f ? l.y() + l.h() : l.y();
            float wide = Math.abs(mouseX - fx) / l.w(), high = Math.abs(mouseY - fy) / l.h();
            item.scale(item.scale() * (l.w() > l.h() ? wide : high));
            HudOverlay.Layout now = HudOverlay.layout(glass, item, w, h, true);
            item.moveTo(at.x > 0.5f ? fx - now.w() : fx, at.y > 0.5f ? fy - now.h() : fy, now, w, h);
            return;
        }
        float x = Math.clamp(mouseX - grabX, 0, Math.max(0, w - l.w()));
        float y = Math.clamp(mouseY - grabY, 0, Math.max(0, h - l.h()));
        if (Config.data.hud.snap) {
            float sx = snap(x, l.w(), w), sy = snap(y, l.h(), h);
            if (!Float.isNaN(sx)) { x = sx; guideX = guide(sx, l.w(), w); }
            if (!Float.isNaN(sy)) { y = sy; guideY = guide(sy, l.h(), h); }
        }
        item.moveTo(x, y, l, w, h);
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

    // ---- the controls ----
    private void bar() {
        Config.Hud hud = Config.data.hud;
        float x = 374, y = 8;
        g.nextStratum();
        box(x, y, 540, 44, 22, Theme.popup(), Theme.specular());
        click(x, y, 540, 44, () -> {});
        button(x + 7, y + 7, 168, 30, "Snap to Grid: " + (hud.snap ? "On" : "Off"), hud.snap, () -> hud.snap = !hud.snap);
        button(x + 183, y + 7, 168, 30, "Reset Positions", false, HudEditorScreen::reset);
        button(x + 359, y + 7, 174, 30, "Done", true, this::onClose);
    }

    /** Everything back to where it came, the game's own parts too. */
    static void reset() {
        Config.data.hud.resetPositions();
        for (GameHud part : GameHud.all()) part.resetStyle();
        Config.save();
    }

    private void panel(List<HudOverlay.Item> items) {
        float w = 620, h = folded ? 36 : 334, x = panelX, y = panelY;
        g.nextStratum();
        orb(x + 50, y + 40, 90, Theme.orbA());
        orb(x + w - 50, y + h - 30, 90, Theme.orbB());
        box(x, y, w, h, 18, Theme.popup(), Theme.edge());
        click(x, y, w, h, () -> {});
        fitted(MenuText.HUD_EDITOR.show(), x + w / 2, y + 18, 13, Theme.dim(), w - 90);
        float[] from = {panelX, panelY, Float.NaN, 0};
        drag(x, y, w - 40, 36, (mx, my) -> {
            if (Float.isNaN(from[2])) {
                from[2] = mx;
                from[3] = my;
            }
            panelX = Math.clamp(from[0] + mx - from[2], 0, 1288 - w);
            panelY = Math.clamp(from[1] + my - from[3], 0, 684);
        });
        centered(folded ? "+" : "–", x + w - 20, y + 18, 18, Theme.text());
        click(x + w - 40, y, 40, 36, () -> {
            folded = !folded;
            if (!folded) panelY = Math.min(panelY, 724 - 344);
        });
        if (folded) return;

        // Every widget, twelve at a time.
        first = Math.min(first, (items.size() - 1) / 12 * 12);
        for (int i = first; i < Math.min(items.size(), first + 12); i++) {
            HudOverlay.Item item = items.get(i);
            float bx = x + 16 + (i - first) % 4 * 148, by = y + 40 + (i - first) / 4 * 32;
            boolean on = item.on(), chosen = item == picked;
            box(bx, by, 142, 27, 9, chosen ? Theme.active() : Theme.pill(), chosen ? Theme.accent() : Theme.edge());
            box(bx + 9, by + 9, 9, 9, 4.5f, on ? Theme.accent() : Theme.alpha(Theme.text(), 0.25f), Theme.edge());
            line(item.label(), bx + 25, by + 13.5f, 13, on ? Theme.text() : Theme.dim(), 112);
            click(bx + 22, by, 120, 27, () -> picked = item, item::flip);
            click(bx, by, 22, 27, item::flip);
        }
        float py = y + 140;
        if (items.size() > 12) {
            button(x + w - 116, py + 148, 100, 28, "More " + (first / 12 + 1) + "/" + ((items.size() + 11) / 12), false, () -> first = first + 12 < items.size() ? first + 12 : 0);
        }
        box(x + 16, py, w - 32, 1, 0, Theme.edge(), 0);
        if (picked == null || screens) screens(x, py);
        else style(picked, x, py);
        button(x + 16, py + 148, 150, 28, picked == null ? "Pick a widget to style it" : screens ? "Back to Widget" : "Screens & Colors", false, () -> screens = !screens);
        Theme.Preset[] themes = Theme.Preset.values();
        float room = items.size() > 12 ? 326 : 438, each = room / themes.length;
        for (int i = 0; i < themes.length; i++) ThemePanel.preset(this, themes[i], x + 172 + i * each, py + 148, each - 4, 28);
    }

    private void style(HudOverlay.Item item, float x, float y) {
        Config.HudWidget c = item.config();
        float l = x + 16, r = x + 318, w = 286;
        line(item.label(), l, y + 18, 16, Theme.text(), 180);
        button(l + 196, y + 6, 90, 24, item.on() ? "On" : "Off", item.on(), item::flip);
        tuner(l, y + 46, w, "Size", Math.round(item.scale() * 100) + "%", (item.scale() - 0.5f) / 1.5f, v -> item.scale(Math.round((0.5f + v * 1.5f) * 20) / 20f));
        if (item instanceof GameHud) {
            line("Drawn by Minecraft. Moving it switches on", l, y + 80, 12, Theme.faint(), w);
            line("\"" + item.label() + (Edition.hub() ? "\" in the Mod Hub." : "\" in Visuals."), l, y + 98, 12, Theme.faint(), w);
            button(r + 150, y + 6, 136, 24, "Reset", false, item::resetStyle);
            return;
        }
        tuner(l, y + 72, w, "Opacity", Math.round(item.opacity() * 100) + "%", (item.opacity() - 0.1f) / 0.9f, v -> item.opacity(0.1f + v * 0.9f));
        tuner(l, y + 98, w, "Corner Radius", c.corner < 0 ? "theme" : Math.round(c.corner) + " px", (c.corner + 1) / 25, v -> c.corner = Math.round(v * 25) - 1);
        label("Border", l, y + 126, 14, Theme.text(), 90);
        toggle("hud/border", l + 120, y + 126 - 10 * sizeFactor(), c.border);
        click(l + 110, y + 114, 60, 24, () -> c.border = !c.border);
        button(r + 150, y + 6, 136, 24, "Reset Style", false, item::resetStyle);
        label("Alignment", r, y + 46, 14, Theme.text(), 80);
        segments(r + 86, y + 32.5f, 200, c.align.ordinal(), i -> {
            c.align = Config.Align.values()[i];
            // What has no rows to line up goes to that side itself.
            if (!item.rows() && i > 0) c.x = (i - 1) / 2f;
        }, "Auto", "Left", "Mid", "Right");
        if (item == HudOverlay.Widget.TOASTS) {
            String[] corners = {"↖", "↗", "↙", "↘"};
            label("Corner", r, y + 80, 14, Theme.text(), 80);
            for (int i = 0; i < 4; i++) {
                float cx = i % 2 == 0 ? 0.009f : 0.991f, cy = i < 2 ? 0.014f : 0.986f;
                button(r + 86 + i * 51, y + 67, 46, 27, corners[i], Math.abs(c.x - cx) < 0.02f && Math.abs(c.y - cy) < 0.02f, () -> c.place(cx, cy));
            }
            int most = Config.data.hud.toastLimit;
            tuner(r, y + 112, w, "At Most", most + (most == 1 ? " toast" : " toasts"), (most - 1) / 9f, v -> Config.data.hud.toastLimit = 1 + Math.round(v * 9));
        } else if (item == HudOverlay.Widget.MODULES) marks(r, y + 66);
        else if (item instanceof HudOverlay.Pin pin) button(r + 86, y + 68, 200, 27, "Unpin", false, () -> {
            HudOverlay.pin(pin.module());
            picked = null;
        });
        else if (item.visual() != null) line("More options: right-click its module in Visuals", r, y + 82, 12, Theme.faint(), w);
    }

    /** Which client a module in the list belongs to. */
    private void marks(float x, float y) {
        Config.Hud hud = Config.data.hud;
        label("Client Mark", x, y + 13, 14, Theme.text(), 80);
        segments(x + 86, y, 200, hud.clientMark.ordinal(), i -> hud.clientMark = Config.Mark.values()[i], "Bar", "Badge", "Text", "Off");
        String[] names = {"Meteor", "Yart", "Aqua"};
        char[] clients = {'M', 'Y', 'A'};
        for (int i = 0; i < 3; i++) {
            if (i == 1 && !Edition.full() || i == 2 && !Edition.hub()) continue;
            int which = i;
            float cy = y + 38 + i * 16;
            line(names[i], x, cy, 12, HudOverlay.clientColor(clients[i]), 60);
            for (int s = 0; s < SWATCHES.length; s++) {
                int color = SWATCHES[s];
                float sx = x + 64 + s * 22;
                boolean on = (HudOverlay.clientColor(clients[i]) & 0xFFFFFF) == color;
                box(sx, cy - 6, 18, 12, 5, Theme.alpha(0xFF000000 | color, 0.8f), on ? Theme.WHITE : Theme.alpha(Theme.WHITE, 0.25f));
                click(sx, cy - 8, 22, 16, () -> {
                    if (which == 0) hud.meteorColor = color;
                    else if (which == 1) hud.yartColor = color;
                    else hud.aquaColor = color;
                });
            }
        }
    }

    /** What the HUD does while something else is open. */
    private void screens(float x, float y) {
        Config.Hud hud = Config.data.hud;
        float l = x + 16, r = x + 318;
        line("While these are open, the HUD...", l, y + 18, 14, Theme.dim(), 290);
        String[] names = {"Show", "Dim", "Hide"};
        label("Chat", l, y + 48, 14, Theme.text(), 90);
        segments(l + 96, y + 34.5f, 190, hud.withChat.ordinal(), i -> hud.withChat = Config.Aware.values()[i], names);
        label("Chests & Bags", l, y + 80, 14, Theme.text(), 90);
        segments(l + 96, y + 66.5f, 190, hud.withContainers.ordinal(), i -> hud.withContainers = Config.Aware.values()[i], names);
        label("F3 Screen", l, y + 112, 14, Theme.text(), 90);
        segments(l + 96, y + 98.5f, 190, hud.withDebug.ordinal(), i -> hud.withDebug = Config.Aware.values()[i], names);
        option("hud/blur", r, y + 10, 286, "Frosted Inventories", "Soft blur behind chests and bags", hud.blurContainers, () -> hud.blurContainers = !hud.blurContainers);
        marks(r, y + 66);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        if (held != null) {
            held = null;
            Config.save();
        }
        return super.mouseReleased(e);
    }

    @Override
    public void removed() {
        Theme.preview = null;
        super.removed();
    }

    /** Closing also saves, see GlassScreen.removed. */
    @Override
    public void onClose() {
        minecraft.gui.setScreen(back == null ? HubScreen.settings() : back);
    }
}
