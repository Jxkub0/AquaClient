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
        for (int i = 0; i < all.length; i++) preset(s, all[i], 142 + i * (w + 12), 300, w, 34);
        sample(s, 142, 344, 1004, 60);

        Config.Data d = Config.data;
        color(s, "Primary Glow", s.hexA, true, 142, 414);
        color(s, "Secondary Glow", s.hexB, false, 650, 414);

        s.tuner(156, 498, 467, "Glass Blur", d.blurDepth == 0 ? "off" : Math.round(d.blurDepth) + " / 10", d.blurDepth / 10, v -> d.blurDepth = Math.round(v * 10));
        s.tuner(156, 528, 467, "Glass Opacity", Math.round(d.glassOpacity * 100) + "%", (d.glassOpacity - 0.3f) / 1.7f, v -> {
            d.glassOpacity = Math.round((0.3f + v * 1.7f) * 20) / 20f;
            d.themePreset = "";
        });
        s.tuner(156, 558, 467, "Edge Light", d.glassEdge == 0 ? "off" : Math.round(d.glassEdge * 100) + "%", d.glassEdge / 2, v -> d.glassEdge = Math.round(v * 40) / 20f);
        s.tuner(156, 588, 467, "Animation Speed", String.format(java.util.Locale.ROOT, "%.1fx", d.animationSpeed), (d.animationSpeed - 0.5f) / 1.5f,
            v -> d.animationSpeed = Math.round((0.5f + v * 1.5f) * 10) / 10f);
        s.label("Theme Mode", 665, 498, 14, Theme.text(), 130);
        segments(s, 498, d.themeMode.ordinal(), i -> {
            d.themeMode = Config.ThemeMode.values()[i];
            d.themePreset = "";
        }, "Light", "Dark", "Clear");
        s.label("Glass Style", 665, 528, 14, Theme.text(), 130);
        segments(s, 528, d.glassStyle.ordinal(), i -> d.glassStyle = Config.GlassStyle.values()[i], "Liquid", "Flat");
        s.label("Button Size", 665, 558, 14, Theme.text(), 130);
        segments(s, 558, d.buttonSize.ordinal(), i -> d.buttonSize = Config.ButtonSize.values()[i], "Compact", "Normal", "Large");
        s.label("Glass Quality", 665, 588, 14, Theme.text(), 130);
        segments(s, 588, d.glassQuality.ordinal(), i -> d.glassQuality = Config.GlassQuality.values()[i], "Auto", "Ultra", "Balanced", "Lite");

        w = (1004 - 3 * 12) / 4f;
        s.option("theme/orbs", 142, 612, w, "Animated Orbs", "Drift and breathe; off is faster", d.animatedOrbs, () -> d.animatedOrbs = !d.animatedOrbs);
        s.option("theme/moves", 142 + (w + 12), 612, w, "Animated Transitions", "Tabs, drawers and toggles", d.transitions, () -> d.transitions = !d.transitions);
        s.option("theme/calm", 142 + 2 * (w + 12), 612, w, "Reduce Motion", "Nothing moves unless you do", d.reduceMotion, () -> d.reduceMotion = !d.reduceMotion);
        s.option("theme/pair", 142 + 3 * (w + 12), 612, w, "Pair With Layout", "Themes recall layout and blur", d.pairLayouts, () -> d.pairLayouts = !d.pairLayouts);
    }

    private static void segments(HubScreen s, float cy, int active, java.util.function.IntConsumer pick, String... names) {
        s.segments(815, cy - 13.5f * GlassScreen.sizeFactor(), 331, active, pick, names);
    }

    // ---- the live preview ----
    /** A small piece of a world, as the colors of its columns: something with edges, so that blur can be seen. */
    private static final int[] SCENE = {0x3A5878, 0x466A8E, 0x7FA8C4, 0x466A8E, 0x2E4F45, 0x42704E, 0x6B9A68, 0x2E4F45, 0x4C4138, 0x6E5A45, 0xB39A68, 0x4C4138, 0x40395F, 0x625592, 0x9C8FC4, 0x40395F};
    private static final float COLUMN = 11;

    private static int scene(float x) { return SCENE[Math.floorMod((int) Math.floor(x / COLUMN), SCENE.length)]; }

    /** What the glass lets through there: the columns around it, mixed as far as the blur reaches. */
    private static int soft(float x, float reach) {
        if (reach < 0.5f) return 0xFF000000 | scene(x);
        int r = 0, g = 0, b = 0;
        for (int i = 0; i < 13; i++) {
            int c = scene(x + (i - 6) / 6f * reach);
            r += c >> 16 & 0xFF;
            g += c >> 8 & 0xFF;
            b += c & 0xFF;
        }
        return 0xFF000000 | r / 13 << 16 | g / 13 << 8 | b / 13;
    }

    /** The parts that glass is made of, next to each other: they show every change on this page right away. */
    private static void sample(HubScreen s, float x, float y, float w, float h) {
        s.box(x, y, w, h, 12, Theme.pill(), Theme.edge());
        s.line("Live Preview", x + 16, y + 22, 15, Theme.text(), 150);
        s.line(Theme.liquid() ? "Quality: " + switch (Quality.level()) { case ULTRA -> "Ultra"; case BALANCED -> "Balanced"; default -> "Lite"; } : "Flat: no blur", x + 16, y + 41, 12, Theme.dim(), 150);
        float from = x + 172, wide = w - 180, top = y + 6, high = h - 12;
        for (float at = 0; at < wide; at += COLUMN) s.box(from + at, top, Math.min(COLUMN, wide - at), high, 0, 0xFF000000 | scene(at), 0);
        s.box(from, top, wide, high, 0, 0, Theme.edge());
        s.glass.orb(from + 60, top + high / 2, 46, Theme.orbA());
        s.glass.orb(from + wide - 70, top + high / 2, 46, Theme.orbB());
        float mid = y + h / 2;
        pane(s, from, from + 22, mid - 15, 176, 30, 15, Theme.frost(), Theme.specular());
        s.fitted("144 FPS  •  32 ms", from + 110, mid, 14, Theme.text(), 160);
        boolean over = s.hovered(from + 222, mid - 17, 190, 34);
        s.glow(from + 222, mid - 17, 190, 34, 17, Theme.accent());
        pane(s, from, from + 222, mid - 17, 190, 34, 17, over ? Theme.active() : Theme.blend(Theme.pill(), Theme.active(), 0.5f), Theme.specular());
        s.fitted("Glass Button", from + 317, mid, 15, Theme.text(), 170);
        pane(s, from, from + 436, mid - 16, wide - 458, 32, 8, Theme.panel(), Theme.specular());
        s.line("<Alex>", from + 448, mid, 14, Theme.accent(), 60);
        s.line("This is how chat looks on glass", from + 500, mid, 14, Theme.text(), wide - 530);
    }

    /** Glass over the scene. A cheaper quality works on fewer columns, as the real one does on fewer pixels. */
    private static void pane(HubScreen s, float origin, float x, float y, float w, float h, float r, int fill, int edge) {
        if (Theme.liquid() && Config.data.blurDepth > 0) {
            float step = switch (Quality.level()) { case ULTRA -> 2; case BALANCED -> 4; default -> 8; }, reach = Config.data.blurDepth * 3.2f;
            for (float at = 0; at < w; at += step) {
                float wide = Math.min(step, w - at), side = Math.min(at + wide / 2, w - at - wide / 2), off = side >= r ? 0 : r - (float) Math.sqrt(Math.max(0, r * r - (r - side) * (r - side)));
                s.box(x + at, y + off, wide, h - 2 * off, 0, soft(x + at + wide / 2 - origin, reach), 0);
            }
        }
        s.box(x, y, w, h, r, fill, edge);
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
        s.box(x, y, 496, 64, 12, Theme.pill(), Theme.edge());
        s.box(x + 14, y + 10, 44, 44, 12, Theme.alpha(0xFF000000 | rgb, 0.85f), Theme.specular());
        s.line(title, x + 72, y + 16, 15, Theme.text(), 108);
        if (s.getFocused() != hex) {
            writing = true;
            String shown = String.format("#%06X", rgb);
            if (!hex.getValue().equals(shown)) hex.setValue(shown);
            writing = false;
        }
        s.field(hex, "#RRGGBB", x + 72, y + 30, 100, 26, 14);
        float[] hsb = Color.RGBtoHSB(rgb >> 16, rgb >> 8 & 0xFF, rgb & 0xFF, null);
        bar(s, x + 192, y + 18, 288, hsb[0], i -> Color.HSBtoRGB(i, 1, 1), v -> Theme.color(primary, Color.HSBtoRGB(Math.min(v, 0.999f), Math.max(hsb[1], 0.25f), Math.max(hsb[2], 0.6f))));
        bar(s, x + 192, y + 46, 288, hsb[1], i -> Color.HSBtoRGB(hsb[0], i, 1), v -> Theme.color(primary, Color.HSBtoRGB(hsb[0], Math.max(v, 0.01f), Math.max(hsb[2], 0.6f))));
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
