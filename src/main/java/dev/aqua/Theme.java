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
    static final int WHITE = 0xFFFFFFFF, CHECK = 0xFF5BE37D, WARN = 0xFFFF8A80;

    static boolean liquid() { return Config.data.glassStyle == Config.GlassStyle.LIQUID; }
    private static boolean light() { return Config.data.themeMode == Config.ThemeMode.LIGHT; }

    private static int pick(int light, int dark, int clear) {
        return switch (Config.data.themeMode) {
            case LIGHT -> light;
            case DARK -> dark;
            case CLEAR -> clear;
        };
    }

    static int text() { return light() ? 0xFF14202B : WHITE; }
    static int dim() { return alpha(text(), 0.72f); }
    static int faint() { return alpha(text(), 0.45f); }
    static int panel() { return pick(0x8CF4F8FC, 0x80101620, 0x30DDE6F0); }
    static int pill() { return pick(0x45FFFFFF, 0x28485868, 0x1FFFFFFF); }
    static int active() { return pick(0x80FFFFFF, 0x507A8A9C, 0x40FFFFFF); }
    static int popup() { return pick(0xC8F4F8FC, 0xC8141C26, 0xB8323C48); }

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
        };
    }
    /** Drop shadow that keeps white text readable over a bright world. */
    static int shadow() { return light() ? 0 : 0x70000000; }

    public static int accent() { return accent(Config.data.accent); }
    static int orbA() { return Config.data.accent == Config.Accent.AQUA_MIX ? accent(Config.Accent.CYAN) : accent(); }
    static int orbB() { return Config.data.accent == Config.Accent.AQUA_MIX ? accent(Config.Accent.VIOLET) : accent(); }

    /** 1px border, tinted by the accent. */
    static int edge() { return 0x55000000 | (mix(accent(), WHITE) & 0xFFFFFF); }
    static int specular() { return liquid() ? 0xA0000000 | (mix(accent(), WHITE) & 0xFFFFFF) : edge(); }

    private static int mix(int a, int b) {
        return 0xFF000000 | (((a & 0xFEFEFE) >>> 1) + ((b & 0xFEFEFE) >>> 1));
    }

    /** From a (t = 0) to b (t = 1), channel by channel. */
    static int blend(int a, int b, float t) {
        int out = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int from = a >>> shift & 0xFF, to = b >>> shift & 0xFF;
            out |= Math.round(from + (to - from) * Math.clamp(t, 0f, 1f)) << shift;
        }
        return out;
    }

    static int alpha(int color, float a) {
        return (Math.round((color >>> 24) * Math.clamp(a, 0f, 1f)) << 24) | (color & 0xFFFFFF);
    }
}
