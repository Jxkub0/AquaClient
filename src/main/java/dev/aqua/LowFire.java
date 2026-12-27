/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;

public final class LowFire extends Visual {
    private final Setting<Double> lower = number("lower-by", "How far the flames move down the screen.", 0.25, 0, 0.6);
    private final Setting<Double> opacity = number("opacity", "How solid the flames look.", 0.6, 0, 1);
    private final Setting<SettingColor> tint = color("color", "Tints the flames; white keeps them as they are.", ICE);

    LowFire() { super(Visuals.Group.FIRST_PERSON, "low-fire", "Lowers and tints the fire on your screen while you burn."); }

    private static LowFire active() {
        LowFire fire = Modules.get() == null ? null : Modules.get().get(LowFire.class);
        return fire != null && fire.isActive() && !hidden() ? fire : null;
    }

    public static float drop() {
        LowFire fire = active();
        return fire == null ? 0 : fire.lower.get().floatValue();
    }

    /** Vanilla's flame colour (ARGB) with our tint and opacity on top. */
    public static int tint(int vanilla) {
        LowFire fire = active();
        if (fire == null) return vanilla;
        SettingColor c = fire.tint.get();
        return (int) ((vanilla >>> 24) * fire.opacity.get()) << 24 | (vanilla >> 16 & 0xFF) * c.r / 255 << 16
            | (vanilla >> 8 & 0xFF) * c.g / 255 << 8 | (vanilla & 0xFF) * c.b / 255;
    }
}
