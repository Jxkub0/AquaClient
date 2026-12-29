/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

/** ARGB tokens, derived live from the config. */
public final class Theme {
    static final int WHITE = 0xFFFFFFFF, CHECK = 0xFF5BE37D, WARN = 0xFFFF8A80, AMBER = 0xFFFFC46B;

    /** A look for one click: the two glows, and how milky the glass is. */
    enum Preset {
        AQUA_CYAN("Aqua Cyan", 0x5FE3F5, 0x78C8FF, Config.ThemeMode.CLEAR, 1),
        MIDNIGHT_VIOLET("Midnight Violet", 0xA08CFF, 0x5B6CFF, Config.ThemeMode.DARK, 1.15f),
        ARCTIC_CLEAR("Arctic Clear", 0xE8F6FF, 0xB9E4FF, Config.ThemeMode.CLEAR, 0.8f),
        ROSE_QUARTZ("Rose Quartz", 0xFF9EC4, 0xD7A6FF, Config.ThemeMode.CLEAR, 1.1f),
        EMERALD_MIST("Emerald Mist", 0x6FE8B0, 0x5FD8E0, Config.ThemeMode.DARK, 0.95f);

        final String label;
        final int a, b;
        final Config.ThemeMode mode;
        final float opacity;

        Preset(String label, int a, int b, Config.ThemeMode mode, float opacity) {
            this.label = label;
            this.a = a;
            this.b = b;
            this.mode = mode;
            this.opacity = opacity;
        }

        boolean chosen() { return Config.data.themePreset.equals(name()); }
    }

    /** Shown instead of the saved look while the mouse is on a preset. */
    static Preset preview;

    private Theme() {}

    static void use(Preset preset) {
        Config.Data d = Config.data;
        if (d.pairLayouts) {
            Config.Pairing now = new Config.Pairing();
            now.layout = d.layout;
            now.blur = d.blurDepth;
            d.themeLayouts.put(d.themePreset, now);
        }
        d.themePreset = preset.name();
        d.accent = Config.Accent.CUSTOM;
        d.accentA = preset.a;
        d.accentB = preset.b;
        d.themeMode = preset.mode;
        d.glassOpacity = preset.opacity;
        Config.Pairing own = d.pairLayouts ? d.themeLayouts.get(preset.name()) : null;
        if (own != null) {
            d.layout = own.layout;
            d.blurDepth = own.blur;
        }
        Config.save();
    }

    /** One of the two glow colors; the theme is no longer a preset then. */
    static void color(boolean primary, int rgb) {
        Config.Data d = Config.data;
        if (d.accent != Config.Accent.CUSTOM) {
            d.accentA = orbA() & 0xFFFFFF;
            d.accentB = orbB() & 0xFFFFFF;
            d.accent = Config.Accent.CUSTOM;
        }
        d.themePreset = "";
        if (primary) d.accentA = rgb & 0xFFFFFF;
        else d.accentB = rgb & 0xFFFFFF;
    }

    private static Config.ThemeMode mode() { return preview != null ? preview.mode : Config.data.themeMode; }
    static boolean liquid() { return Config.data.glassStyle == Config.GlassStyle.LIQUID; }
    private static boolean light() { return mode() == Config.ThemeMode.LIGHT; }

    private static int pick(int light, int dark, int clear) {
        return switch (mode()) {
            case LIGHT -> light;
            case DARK -> dark;
            case CLEAR -> clear;
        };
    }

    /** The opacity slider; popups stay readable whatever it says. */
    private static int glass(int color, int most) {
        float k = preview != null ? preview.opacity : Config.data.glassOpacity;
        return Math.min(most, Math.round((color >>> 24) * k)) << 24 | color & 0xFFFFFF;
    }

    static int text() { return light() ? 0xFF14202B : WHITE; }
    static int dim() { return alpha(text(), 0.72f); }
    static int faint() { return alpha(text(), 0.45f); }
    /** Denser while there is no blur behind it that would keep words readable. */
    static int panel() {
        int glass = glass(pick(0x8CF4F8FC, 0x80101620, 0x30DDE6F0), 0xE0);
        return Quality.dropped() ? dense(glass) : glass;
    }

    static int dense(int glass) { return Math.min(0xE0, (glass >>> 24) * 3 / 2 + 0x18) << 24 | glass & 0xFFFFFF; }
    static int pill() { return glass(pick(0x45FFFFFF, 0x28485868, 0x1FFFFFFF), 0x90); }
    static int active() { return glass(pick(0x80FFFFFF, 0x507A8A9C, 0x40FFFFFF), 0xB0); }
    static int popup() { return pick(0xD8F4F8FC, 0xD8141C26, 0xCC2A343F); }

    /**
     * Glass for the in-game HUD. Vanilla can only blur the whole screen, not the world behind one pill,
     * so there the blur depth sets how milky the glass is (flat style: no frost, like the menus).
     */
    static int frost() {
        int glass = panel();
        if (!liquid()) return glass;
        int a = Math.min(0xD0, Math.round((glass >>> 24) * (0.6f + 0.08f * Config.data.blurDepth)));
        return (a << 24) | (glass & 0xFFFFFF);
    }

    public static int accent(Config.Accent a) {
        return switch (a) {
            case CYAN -> 0xFF5FE3F5;
            case VIOLET -> 0xFFA08CFF;
            case AQUA_MIX -> 0xFF78C8FF;
            case ICE_WHITE -> 0xFFE8F6FF;
            case CUSTOM -> 0xFF000000 | Config.data.accentA;
        };
    }
    /** Drop shadow that keeps white text readable over a bright world. */
    static int shadow() { return light() ? 0 : 0x70000000; }

    public static int accent() { return preview != null ? 0xFF000000 | preview.a : accent(Config.data.accent); }
    static int orbA() { return preview == null && Config.data.accent == Config.Accent.AQUA_MIX ? accent(Config.Accent.CYAN) : accent(); }
    static int orbB() {
        if (preview != null) return 0xFF000000 | preview.b;
        return switch (Config.data.accent) {
            case AQUA_MIX -> accent(Config.Accent.VIOLET);
            case CUSTOM -> 0xFF000000 | Config.data.accentB;
            default -> accent();
        };
    }

    /** 1px border, tinted by the accent. */
    static int edge() { return lit(0x55); }
    static int specular() { return liquid() ? lit(0xA0) : edge(); }
    private static int lit(int alpha) { return Math.min(0xFF, Math.round(alpha * Config.data.glassEdge)) << 24 | mix(accent(), WHITE) & 0xFFFFFF; }

    private static int mix(int a, int b) {
        return 0xFF000000 | (((a & 0xFEFEFE) >>> 1) + ((b & 0xFEFEFE) >>> 1));
    }

    /** From a (t = 0) to b (t = 1), channel by channel. */
    static int blend(int a, int b, float t) {
        if (t <= 0) return a;
        if (t >= 1) return b;
        int out = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int from = a >>> shift & 0xFF, to = b >>> shift & 0xFF;
            out |= Math.round(from + (to - from) * t) << shift;
        }
        return out;
    }

    static int alpha(int color, float a) {
        return (Math.round((color >>> 24) * Math.clamp(a, 0f, 1f)) << 24) | (color & 0xFFFFFF);
    }
}
