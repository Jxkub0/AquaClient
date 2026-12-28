/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import dev.aqua.Config.Layout;
import dev.aqua.Config.Zone;
import dev.aqua.Config.Zones;
import java.util.List;

/** The Layout page of the settings: the arrangements, their size, and the way back. */
final class LayoutPanel {
    private static final String[] ABOUT = {"Tabs on top, settings at the side", "Tabs at the side, wide module grid", "One small card, settings inline", "Your own arrangement"};
    private static String tab = "Combat";

    private LayoutPanel() {}

    static void draw(HubScreen s) {
        Layout[] all = Layout.values();
        for (int i = 0; i < all.length; i++) card(s, all[i], 142 + i * 253.5f);

        Config.Data d = Config.data;
        s.option("layout/auto", 142, 482, 495, "Compact Mode Auto-Trigger", "Small window: Compact Minimal, and back when it grows", d.autoCompact, () -> d.autoCompact = !d.autoCompact);
        s.tuner(156, 548, 467, "Below a width of", d.autoCompactWidth + " px", (d.autoCompactWidth - 480) / 2080f,
            v -> d.autoCompactWidth = Math.round((480 + v * 2080) / 20) * 20);
        if (Layouts.squeezed()) s.fitted("Active now: the window is " + net.minecraft.client.Minecraft.getInstance().getWindow().getWidth() + " px wide", 389, 572, 13, Theme.AMBER, 460);
        scale(s, 665, 498, 467);
        s.tuner(665, 526, 467, "Spacing", Math.round(d.spacing * 100) + "%", d.spacing / 2, v -> d.spacing = Math.round(v * 40) / 20f);
        s.tuner(665, 554, 467, "Corner Radius", Math.round(d.cornerRounding) + " px", d.cornerRounding / 24, v -> d.cornerRounding = Math.round(v * 24));

        s.button(142, 604, 240, 36, "Reset Layout Only", false, () -> {
            Config.resetLayout();
            Toasts.push("layout", "Layout reset • keybinds, profiles and theme kept", Toasts.Kind.GOOD);
        });
        s.dropdown(394, 604, 160, 36, 15, "Tab: " + tab, () -> List.of(Bridge.TABS).subList(1, 8), t -> tab = t);
        s.button(566, 604, 180, 36, "Reset This Tab", false, () -> {
            Config.resetTab(tab);
            Toasts.push("layout", tab + " tab reset", Toasts.Kind.GOOD);
        });
        s.button(900, 604, 246, 36, "Open Layout Designer", true, s::design);
        s.fitted("Lost the menu? Ctrl + Shift + U resets the whole interface from anywhere", 644, 654, 13, Theme.faint(), 980);
    }

    /** Takes effect once the mouse is let go, so the slider stays where it is. */
    static void scale(HubScreen s, float x, float cy, float w) {
        float now = Float.isNaN(s.pendingScale) ? Config.data.uiScale : s.pendingScale;
        s.tuner(x, cy, w, "UI Scale", Math.round(now * 100) + "%", now - 0.6f, v -> s.pendingScale = Math.round((0.6f + v) * 20) / 20f);
    }

    private static void card(HubScreen s, Layout layout, float x) {
        float w = 243.5f, y = 306;
        boolean on = Config.data.layout == layout;
        float lit = on ? 1 : s.hover("layout/" + layout, x, y, w, 160) * 0.6f;
        if (on) s.glow(x, y, w, 160, 14, Theme.accent());
        s.box(x, y, w, 160, 14, Theme.blend(Theme.pill(), Theme.active(), lit), on ? Theme.specular() : Theme.edge());
        // A small picture of where everything goes.
        s.at(0, 0, x + w / 2 - 88, y + 10, 176 / 1288f, () -> picture(s, Layouts.zones(layout)));
        s.fitted(Layouts.label(layout), x + w / 2, y + 124, 16, Theme.text(), w - 20);
        s.fitted(layout == Layout.CUSTOM && Config.data.custom == null ? "Nothing designed yet" : ABOUT[layout.ordinal()], x + w / 2, y + 144, 12, Theme.dim(), w - 20);
        s.click(x, y, w, 160, () -> {
            if (layout == Layout.CUSTOM && Config.data.custom == null) {
                s.design();
                return;
            }
            Config.data.layout = layout;
            Config.save();
        });
    }

    private static void picture(HubScreen s, Zones z) {
        int faint = Theme.alpha(Theme.text(), 0.1f), more = Theme.alpha(Theme.text(), 0.3f);
        s.box(0, 0, 1288, 724, 40, Theme.alpha(Theme.accent(), 0.08f), Theme.edge());
        for (Zone sheet : Layouts.sheets(z)) s.box(sheet.x, sheet.y, sheet.w, sheet.h, 30, faint, Theme.edge());
        s.box(z.header.x + z.header.w * 0.2f, z.header.y + 20, z.header.w * 0.6f, z.header.h - 40, 12, Theme.alpha(Theme.text(), 0.55f), 0);
        for (int i = 0; i < 9; i++)
            if (z.sidebar) s.box(z.nav.x, z.nav.y + i * z.nav.h / 9 + 8, z.nav.w, z.nav.h / 9 - 16, 16, i == 1 ? Theme.alpha(Theme.accent(), 0.7f) : more, 0);
            else s.box(z.nav.x + i * z.nav.w / 9 + 6, z.nav.y, z.nav.w / 9 - 12, z.nav.h, 16, i == 1 ? Theme.alpha(Theme.accent(), 0.7f) : more, 0);
        s.box(z.tools.x, z.tools.y, z.tools.w, z.tools.h, 14, more, 0);
        boolean dense = Layouts.dense(z);
        int rows = (int) (z.grid.h / (dense ? 48 : 80));
        float w = (z.grid.w - 16 * (z.columns - 1)) / z.columns;
        for (int r = 0; r < rows; r++)
            for (int c = 0; c < z.columns; c++) s.box(z.grid.x + c * (w + 16), z.grid.y + r * z.grid.h / rows, w, z.grid.h / rows - 18, 12, more, 0);
        if (z.drawerMode == Config.Drawer.DOCKED) s.box(z.drawer.x, z.drawer.y, z.drawer.w, z.drawer.h, 20, faint, Theme.alpha(Theme.text(), 0.4f));
        if (z.drawerMode == Config.Drawer.SLIDE) s.box(z.drawer.x, z.drawer.y, z.drawer.w, z.drawer.h, 20, Theme.popup(), Theme.alpha(Theme.text(), 0.5f));
    }
}
