/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.awt.Color;
import net.minecraft.client.gui.components.EditBox;

/** The Theme page of the settings: presets, colors and how the glass looks and moves. */
final class ThemePanel {
    private static boolean writing;

    private ThemePanel() {}

    static void draw(HubScreen s) {
        Theme.Preset[] all = Theme.Preset.values();
        float w = (1004 - 4 * 12) / 5f;
        for (int i = 0; i < all.length; i++) preset(s, all[i], 142 + i * (w + 12), 306, w, 92);

        Config.Data d = Config.data;
        color(s, "Primary Glow", s.hexA, true, 142, 412);
        color(s, "Secondary Glow", s.hexB, false, 650, 412);

        s.tuner(156, 508, 467, "Glass Blur", d.blurDepth == 0 ? "off" : Math.round(d.blurDepth) + " / 10", d.blurDepth / 10, v -> d.blurDepth = Math.round(v * 10));
        s.tuner(156, 534, 467, "Glass Opacity", Math.round(d.glassOpacity * 100) + "%", (d.glassOpacity - 0.3f) / 1.7f, v -> {
            d.glassOpacity = Math.round((0.3f + v * 1.7f) * 20) / 20f;
            d.themePreset = "";
        });
        s.tuner(156, 560, 467, "Animation Speed", String.format(java.util.Locale.ROOT, "%.1fx", d.animationSpeed), (d.animationSpeed - 0.5f) / 1.5f,
            v -> d.animationSpeed = Math.round((0.5f + v * 1.5f) * 10) / 10f);
        s.label("Theme Mode", 665, 508, 14, Theme.text(), 130);
        s.segments(815, 494.5f, 331, d.themeMode.ordinal(), i -> {
            d.themeMode = Config.ThemeMode.values()[i];
            d.themePreset = "";
        }, "Light", "Dark", "Clear");
        s.label("Glass Style", 665, 540, 14, Theme.text(), 130);
        s.segments(815, 526.5f, 331, d.glassStyle.ordinal(), i -> d.glassStyle = Config.GlassStyle.values()[i], "Liquid", "Flat");
        s.label("Button Size", 665, 572, 14, Theme.text(), 130);
        s.segments(815, 558.5f, 331, d.buttonSize.ordinal(), i -> d.buttonSize = Config.ButtonSize.values()[i], "Compact", "Normal", "Large");

        w = (1004 - 3 * 12) / 4f;
        s.option("theme/orbs", 142, 602, w, "Animated Orbs", "Drift and breathe; off is faster", d.animatedOrbs, () -> d.animatedOrbs = !d.animatedOrbs);
        s.option("theme/moves", 142 + (w + 12), 602, w, "Animated Transitions", "Tabs, drawers and toggles", d.transitions, () -> d.transitions = !d.transitions);
        s.option("theme/calm", 142 + 2 * (w + 12), 602, w, "Reduce Motion", "Nothing moves unless you do", d.reduceMotion, () -> d.reduceMotion = !d.reduceMotion);
        s.option("theme/pair", 142 + 3 * (w + 12), 602, w, "Pair With Layout", "Themes recall layout and blur", d.pairLayouts, () -> d.pairLayouts = !d.pairLayouts);
    }

    /** With the mouse on it, everything on the screen already wears it. */
    static void preset(GlassScreen s, Theme.Preset p, float x, float y, float w, float h) {
        boolean on = p.chosen(), over = s.hovered(x, y, w, h);
        if (over) Theme.preview = p;
        int a = 0xFF000000 | p.a, b = 0xFF000000 | p.b;
        if (on) s.glow(x, y, w, h, 14, a);
        s.box(x, y, w, h, 14, over || on ? Theme.active() : Theme.pill(), on || over ? Theme.specular() : Theme.edge());
        if (h > 60) {
            s.glass.orb(x + w * 0.35f, y + h * 0.36f, h * 0.36f, a);
            s.glass.orb(x + w * 0.65f, y + h * 0.36f, h * 0.36f, b);
            s.box(x + w * 0.24f, y + h * 0.17f, w * 0.52f, h * 0.36f, 9, Theme.alpha(Theme.WHITE, 0.14f), Theme.alpha(Theme.WHITE, 0.5f));
            s.fitted(p.label, x + w / 2, y + h * 0.78f, 14, Theme.text(), w - 14);
        } else {
            s.glass.orb(x + 14, y + h / 2, 12, a);
            s.box(x + 9, y + h / 2 - 5, 10, 10, 5, Theme.alpha(a, 0.75f), Theme.alpha(b, 0.9f));
            s.fitted(p.label, x + w / 2 + 10, y + h / 2, 13, Theme.text(), w - 34);
        }
        s.click(x, y, w, h, () -> Theme.use(p));
    }

    private static void color(HubScreen s, String title, EditBox hex, boolean primary, float x, float y) {
        int rgb = (primary ? Theme.orbA() : Theme.orbB()) & 0xFFFFFF;
        s.box(x, y, 496, 72, 12, Theme.pill(), Theme.edge());
        s.box(x + 14, y + 14, 44, 44, 12, Theme.alpha(0xFF000000 | rgb, 0.85f), Theme.specular());
        s.line(title, x + 72, y + 20, 15, Theme.text(), 108);
        if (s.getFocused() != hex) {
            writing = true;
            String shown = String.format("#%06X", rgb);
            if (!hex.getValue().equals(shown)) hex.setValue(shown);
            writing = false;
        }
        s.field(hex, "#RRGGBB", x + 72, y + 36, 100, 26, 14);
        float[] hsb = Color.RGBtoHSB(rgb >> 16, rgb >> 8 & 0xFF, rgb & 0xFF, null);
        bar(s, x + 192, y + 22, 288, hsb[0], i -> Color.HSBtoRGB(i, 1, 1), v -> Theme.color(primary, Color.HSBtoRGB(Math.min(v, 0.999f), Math.max(hsb[1], 0.25f), Math.max(hsb[2], 0.6f))));
        bar(s, x + 192, y + 50, 288, hsb[1], i -> Color.HSBtoRGB(hsb[0], i, 1), v -> Theme.color(primary, Color.HSBtoRGB(hsb[0], Math.max(v, 0.01f), Math.max(hsb[2], 0.6f))));
    }

    private interface Shade { int at(float where); }

    private static void bar(HubScreen s, float x, float cy, float w, float value, Shade shade, java.util.function.Consumer<Float> set) {
        int steps = 36;
        for (int i = 0; i < steps; i++) s.box(x + i * w / steps, cy - 4, w / steps, 8, 0, Theme.alpha(shade.at((i + 0.5f) / steps), 0.75f), 0);
        s.box(x - 1, cy - 5, w + 2, 10, 5, 0, Theme.edge());
        s.box(x + w * value - 7, cy - 7, 14, 14, 7, Theme.alpha(Theme.WHITE, 0.9f), Theme.edge());
        s.drag(x - 6, cy - 11, w + 12, 22, (px, py) -> set.accept(Math.clamp((px - x) / w, 0f, 1f)));
    }

    /** What is typed counts as soon as it is a color. */
    static void listen(EditBox hex, boolean primary) {
        hex.setResponder(typed -> {
            String s = typed.strip().replace("#", "");
            if (!writing && s.matches("[0-9a-fA-F]{6}")) Theme.color(primary, Integer.parseInt(s, 16));
        });
    }
}
