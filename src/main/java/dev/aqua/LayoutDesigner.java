/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.google.gson.Gson;
import com.mojang.blaze3d.platform.InputConstants;
import dev.aqua.Config.Zone;
import dev.aqua.Config.Zones;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.input.KeyEvent;

/** Moves the parts of the menu around, on top of the menu itself. */
final class LayoutDesigner {
    private static final float GRID = 20, REACH = 9;
    private static final Gson GSON = new Gson();

    /** Everything that undo brings back. */
    private static final class Step {
        Zones zones;
        float uiScale, spacing, corner, blur;
        Map<String, Integer> columns;

        static String now() {
            Step s = new Step();
            s.zones = Config.data.custom;
            s.uiScale = Config.data.uiScale;
            s.spacing = Config.data.spacing;
            s.corner = Config.data.cornerRounding;
            s.blur = Config.data.blurDepth;
            s.columns = Config.data.tabColumns;
            return GSON.toJson(s);
        }

        static void back(String json) {
            Step s = GSON.fromJson(json, Step.class);
            Config.data.custom = s.zones;
            Config.data.uiScale = s.uiScale;
            Config.data.spacing = s.spacing;
            Config.data.cornerRounding = s.corner;
            Config.data.blurDepth = s.blur;
            Config.data.tabColumns = new java.util.HashMap<>(s.columns);
        }
    }

    private final HubScreen s;
    private final Deque<String> undo = new ArrayDeque<>(), redo = new ArrayDeque<>();
    /** How things were when the mouse went down on something. */
    private String before;
    private Zone held;
    private boolean sizing;
    private float grabX, grabY, guideX = Float.NaN, guideY = Float.NaN;
    /** Where the tool panel is, and whether it is only its title. */
    private float panelX = 364, panelY = 380;
    private boolean folded;
    private String tab = "All Tabs";

    LayoutDesigner(HubScreen s) {
        this.s = s;
        Zones shown = Layouts.zones(Config.data.layout);
        if (Config.data.layout != Config.Layout.CUSTOM || Config.data.custom == null) Config.data.custom = Layouts.copy(shown);
        Config.data.layout = Config.Layout.CUSTOM;
        Layouts.designing = true;
    }

    void done() { s.designed(); }

    /** For buttons: one step of its own. */
    private void change(Runnable act) {
        String was = Step.now();
        act.run();
        remember(was);
    }

    private void remember(String was) {
        if (was == null || was.equals(Step.now())) return;
        undo.push(was);
        while (undo.size() > 100) undo.removeLast();
        redo.clear();
    }

    private void step(Deque<String> from, Deque<String> to) {
        if (from.isEmpty()) return;
        to.push(Step.now());
        Step.back(from.pop());
    }

    /** The whole drag was one step. */
    void released() {
        held = null;
        guideX = guideY = Float.NaN;
        remember(before);
        before = null;
    }

    boolean key(KeyEvent e) {
        if (!e.hasControlDown() || e.key() != InputConstants.KEY_Z && e.key() != InputConstants.KEY_Y) return false;
        if (e.key() == InputConstants.KEY_Y || e.hasShiftDown()) step(redo, undo);
        else step(undo, redo);
        return true;
    }

    // ---- the parts ----
    void draw() {
        Zones z = Config.data.custom;
        s.g.nextStratum();
        s.box(s.viewX(), s.viewY(), s.viewWidth(), s.viewHeight(), 0, 0x30000000, 0);
        if (Config.data.layoutSnap) grid();
        zone(z, z.grid, "Modules", 240, 180);
        if (z.drawerMode != Config.Drawer.INLINE) zone(z, z.drawer, "Settings Drawer", 260, 240);
        zone(z, z.nav, "Tabs", z.sidebar ? 100 : 480, z.sidebar ? 240 : 24);
        zone(z, z.tools, "Search & Filters", 520, 24);
        zone(z, z.header, "Header", 160, 40);
        // The controls keep their size, whatever the UI scale is.
        float size = Math.min(s.width / 1288f, s.height / 724f) / (s.width / s.viewWidth());
        s.at(644, 362, 644, 362, size, () -> {
            bar();
            if (held == null) panel(z);
        });
    }

    private void grid() {
        int faint = Theme.alpha(Theme.WHITE, 0.05f), centre = Theme.alpha(Theme.WHITE, 0.25f), guide = Theme.alpha(Theme.accent(), 0.9f);
        for (float x = 4; x < 1288; x += GRID * 2) s.box(x, 0, 1, 724, 0, faint, 0);
        for (float y = 2; y < 724; y += GRID * 2) s.box(0, y, 1288, 1, 0, faint, 0);
        s.box(644, 0, 1, 724, 0, centre, 0);
        s.box(0, 362, 1288, 1, 0, centre, 0);
        if (!Float.isNaN(guideX)) s.box(guideX, 0, 1, 724, 0, guide, 0);
        if (!Float.isNaN(guideY)) s.box(0, guideY, 1288, 1, 0, guide, 0);
    }

    private void zone(Zones z, Zone a, String name, float minW, float minH) {
        boolean on = held == a || held == null && s.hovered(a.x, a.y, a.w, a.h);
        s.box(a.x, a.y, a.w, a.h, 10, Theme.alpha(Theme.accent(), on ? 0.16f : 0.05f), on ? Theme.specular() : Theme.alpha(Theme.WHITE, 0.45f));
        float w = s.textWidth(name, 12) + 18, ly = a.h > 60 ? a.y + 6 : a.y - 8;
        s.box(a.x + 8, ly, w, 18, 9, Theme.popup(), Theme.edge());
        s.centered(name, a.x + 8 + w / 2, ly + 9, 12, Theme.text());
        s.drag(a.x, a.y, a.w, a.h, (x, y) -> move(z, a, x, y, false, minW, minH));
        s.box(a.x + a.w - 13, a.y + a.h - 13, 18, 18, 6, Theme.popup(), Theme.specular());
        for (int i = 0; i < 2; i++) s.glass.stroke(a.x + a.w - 8 + i * 4, a.y + a.h + 1, a.x + a.w + 1, a.y + a.h - 8 + i * 4, 1.5f, Theme.text());
        s.drag(a.x + a.w - 16, a.y + a.h - 16, 24, 24, (x, y) -> move(z, a, x, y, true, minW, minH));
    }

    private void move(Zones z, Zone a, float x, float y, boolean size, float minW, float minH) {
        if (held != a) {
            held = a;
            sizing = size;
            before = Step.now();
            grabX = x - (size ? a.x + a.w : a.x);
            grabY = y - (size ? a.y + a.h : a.y);
            return;
        }
        guideX = guideY = Float.NaN;
        boolean snap = Config.data.layoutSnap;
        if (sizing) {
            float right = x - grabX, bottom = y - grabY;
            if (snap) {
                guideX = nearest(right, lines(z, a, true));
                guideY = nearest(bottom, lines(z, a, false));
                right = Float.isNaN(guideX) ? Math.round((right - 4) / GRID) * GRID + 4 : guideX;
                bottom = Float.isNaN(guideY) ? Math.round((bottom - 2) / GRID) * GRID + 2 : guideY;
            }
            a.w = Math.clamp(right - a.x, minW, Math.max(minW, 1288 - a.x));
            a.h = Math.clamp(bottom - a.y, minH, Math.max(minH, 724 - a.y));
            a.x = Math.min(a.x, 1288 - a.w);
            a.y = Math.min(a.y, 724 - a.h);
            return;
        }
        float left = x - grabX, top = y - grabY;
        if (snap) {
            left = snapped(left, a.w, lines(z, a, true), true);
            top = snapped(top, a.h, lines(z, a, false), false);
        }
        a.x = Math.clamp(left, 0, 1288 - a.w);
        a.y = Math.clamp(top, 0, 724 - a.h);
    }

    /** The middle of the screen, and the edges of everything else. */
    private static float[] lines(Zones z, Zone not, boolean across) {
        List<Zone> others = List.of(z.header, z.nav, z.tools, z.grid, z.drawer);
        float[] out = new float[9];
        out[0] = across ? 644 : 362;
        int n = 1;
        for (Zone o : others) {
            if (o == not) continue;
            out[n++] = across ? o.x : o.y;
            out[n++] = across ? o.x + o.w : o.y + o.h;
        }
        return out;
    }

    private static float nearest(float at, float[] lines) {
        float best = Float.NaN, reach = REACH;
        for (float line : lines)
            if (Math.abs(line - at) < reach) {
                reach = Math.abs(line - at);
                best = line;
            }
        return best;
    }

    /** By its middle, then either edge, then the grid. */
    private float snapped(float at, float size, float[] lines, boolean across) {
        float middle = across ? 644 : 362, line = middle, out;
        if (Math.abs(at + size / 2 - middle) < REACH) out = middle - size / 2;
        else if (!Float.isNaN(line = nearest(at, lines))) out = line;
        else if (!Float.isNaN(line = nearest(at + size, lines))) out = line - size;
        else {
            float from = across ? 4 : 2;
            return Math.round((at - from) / GRID) * GRID + from;
        }
        if (across) guideX = line;
        else guideY = line;
        return out;
    }

    // ---- the controls ----
    private void bar() {
        float x = 354, y = 8;
        s.g.nextStratum();
        s.box(x, y, 580, 44, 22, Theme.popup(), Theme.specular());
        s.click(x, y, 580, 44, () -> {});
        s.button(x + 7, y + 7, 150, 30, "Snap to Grid: " + (Config.data.layoutSnap ? "On" : "Off"), Config.data.layoutSnap, () -> Config.data.layoutSnap = !Config.data.layoutSnap);
        s.button(x + 165, y + 7, 110, 30, "Undo" + (undo.isEmpty() ? "" : " (" + undo.size() + ")"), false, () -> step(undo, redo));
        s.button(x + 283, y + 7, 110, 30, "Redo" + (redo.isEmpty() ? "" : " (" + redo.size() + ")"), false, () -> step(redo, undo));
        s.button(x + 401, y + 7, 172, 30, "Done", true, this::done);
    }

    private void panel(Zones z) {
        float w = 560, h = folded ? 36 : 292, x = panelX, y = panelY;
        s.g.nextStratum();
        s.box(x, y, w, h, 16, Theme.popup(), Theme.specular());
        s.click(x, y, w, h, () -> {});
        s.centered("Layout Designer  •  drag parts to move, corners to resize", x + w / 2, y + 18, 13, Theme.dim());
        float[] from = {panelX, panelY, Float.NaN, 0};
        s.drag(x, y, w - 40, 36, (mx, my) -> {
            if (Float.isNaN(from[2])) {
                from[2] = mx;
                from[3] = my;
            }
            panelX = Math.clamp(from[0] + mx - from[2], 0, 1288 - w);
            panelY = Math.clamp(from[1] + my - from[3], 56, 684);
        });
        s.centered(folded ? "+" : "–", x + w - 20, y + 18, 18, Theme.text());
        s.click(x + w - 40, y, 40, 36, () -> {
            folded = !folded;
            if (!folded) panelY = Math.min(panelY, 724 - 300);
        });
        if (folded) return;
        float l = x + 18, c = x + 288, right = 254;
        s.label("Tabs", l, y + 56, 14, Theme.text(), 80);
        s.segments(l + 90, y + 42.5f, right - 90, z.sidebar ? 1 : 0, i -> change(() -> side(z, i == 1)), "Top", "Side");
        s.label("Settings", l, y + 90, 14, Theme.text(), 80);
        s.segments(l + 90, y + 76.5f, right - 90, z.drawerMode.ordinal(), i -> change(() -> z.drawerMode = Config.Drawer.values()[i]), "Dock", "Slide", "Inline");
        s.label("Drawer Side", l, y + 124, 14, Theme.text(), 84);
        s.segments(l + 90, y + 110.5f, right - 90, z.drawer.x < z.grid.x + z.grid.w / 2 - z.drawer.w / 2 ? 0 : 1, i -> change(() -> drawerSide(z, i == 0)), "Left", "Right");
        int columns = tab.equals("All Tabs") ? z.columns : Layouts.columns(z, tab);
        s.dropdown(l, y + 143, 146, 28, 14, tab, () -> {
            List<String> tabs = new java.util.ArrayList<>(List.of(Bridge.TABS).subList(0, 8));
            tabs.addFirst("All Tabs");
            return tabs;
        }, t -> tab = t);
        s.button(l + 154, y + 143, 28, 28, "−", false, () -> change(() -> columns(z, columns - 1)));
        s.centered(columns + "", l + 199, y + 157, 16, Theme.text());
        s.button(l + 216, y + 143, 28, 28, "+", false, () -> change(() -> columns(z, columns + 1)));
        s.label("Columns", l, y + 184, 12, Theme.faint(), 100);

        Config.Data d = Config.data;
        tuner(c, y + 56, "Corner Radius", Math.round(d.cornerRounding) + " px", d.cornerRounding / 24, v -> d.cornerRounding = Math.round(v * 24));
        tuner(c, y + 86, "Spacing", Math.round(d.spacing * 100) + "%", d.spacing / 2, v -> d.spacing = Math.round(v * 40) / 20f);
        tuner(c, y + 116, "Blur Intensity", String.valueOf(Math.round(d.blurDepth)), d.blurDepth / 10, v -> d.blurDepth = Math.round(v * 10));
        float now = Float.isNaN(s.pendingScale) ? d.uiScale : s.pendingScale;
        tuner(c, y + 146, "UI Scale", Math.round(now * 100) + "%", now - 0.6f, v -> s.pendingScale = Math.round((0.6f + v) * 20) / 20f);

        s.label("Start From", l, y + 212, 14, Theme.text(), 80);
        for (int i = 0; i < 3; i++) {
            Config.Layout layout = Config.Layout.values()[i];
            s.button(l + 90 + i * 146, y + 198, 140, 28, Layouts.label(layout), false, () -> change(() -> Config.data.custom = Layouts.copy(Layouts.zones(layout))));
        }
        s.button(l, y + 242, 256, 32, "Reset Layout Only", false, () -> change(() -> {
            Config.Data fresh = new Config.Data();
            d.custom = Layouts.classic();
            d.uiScale = fresh.uiScale;
            d.spacing = fresh.spacing;
            d.cornerRounding = fresh.cornerRounding;
            d.blurDepth = fresh.blurDepth;
            d.tabColumns.clear();
        }));
        boolean one = !tab.equals("All Tabs");
        s.button(c - 2, y + 242, 256, 32, one ? "Reset " + tab + " Tab" : "Pick a Tab to Reset It", false, () -> { if (one) change(() -> Config.resetTab(tab)); });
    }

    private void tuner(float x, float cy, String title, String shown, float value, Consumer<Float> set) {
        s.tuner(x, cy, 256, title, shown, value, v -> {
            if (before == null) before = Step.now();
            set.accept(v);
        });
    }

    private void columns(Zones z, int n) {
        n = Math.clamp(n, 1, 6);
        if (tab.equals("All Tabs")) z.columns = n;
        else Config.data.tabColumns.put(tab, n);
    }

    /** Tabs at the other place need everything else to make room. */
    private static void side(Zones z, boolean sidebar) {
        if (z.sidebar == sidebar) return;
        Zones from = sidebar ? Layouts.sidebar() : Layouts.classic();
        z.sidebar = sidebar;
        z.header = from.header;
        z.nav = from.nav;
        z.tools = from.tools;
        z.grid = from.grid;
        z.drawer = from.drawer;
        z.drawerMode = from.drawerMode;
    }

    private static void drawerSide(Zones z, boolean left) {
        Zone g = z.grid, d = z.drawer;
        if (z.drawerMode == Config.Drawer.SLIDE || d.x < g.x + g.w && g.x < d.x + d.w) {
            d.x = left ? g.x : g.x + g.w - d.w;
            return;
        }
        float from = Math.min(g.x, d.x), to = Math.max(g.x + g.w, d.x + d.w);
        d.x = left ? from : to - d.w;
        g.x = left ? to - g.w : from;
    }
}
