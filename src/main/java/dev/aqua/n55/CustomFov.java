/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 *
 * Ported from 55N Client with its author's permission.
 */
package dev.aqua.n55;

import dev.aqua.Visuals;

public class CustomFov extends Nova {
    public final NumberSetting fov = this.add(
        new NumberSetting("FOV", "Your field of view in degrees. Vanilla allows 30 to 110.", 100.0, 10.0, 170.0, 1.0).suffix("°")
    );
    public final BooleanSetting dynamic = this.add(new BooleanSetting("Dynamic FOV", "Keeps the zoom from sprinting, speed and bows on top of your FOV.", true));

    public CustomFov() {
        super(Visuals.Group.FIRST_PERSON, "Custom FOV", "Pick your own field of view, wider or narrower than vanilla allows.");
    }

    public static float fov(float vanilla, int setting) {
        CustomFov custom = Nova.get(CustomFov.class);
        if (!custom.isEnabled()) {
            return vanilla;
        }

        float wanted = custom.fov.get().floatValue();
        return custom.dynamic.get() ? Math.clamp(vanilla * wanted / setting, 5, 175) : wanted;
    }
}
