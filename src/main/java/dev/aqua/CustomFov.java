/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import meteordevelopment.meteorclient.events.render.GetFovEvent;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.orbit.EventHandler;
import meteordevelopment.orbit.EventPriority;

final class CustomFov extends Visual {
    private final Setting<Double> fov = number("fov", "Field of view, also beyond what the game allows.", 100, 20, 150);
    private final Setting<Boolean> dynamic = flag("keep-speed-effects", "Still widen it when you sprint or fly.", true);

    CustomFov() { super(Visuals.Group.FIRST_PERSON, "custom-fov", "Sets your own field of view."); }

    /** Runs before Zoom, which then narrows what we chose. */
    @EventHandler(priority = EventPriority.HIGHEST)
    private void onFov(GetFovEvent event) {
        if (hidden()) return;
        double chosen = fov.get();
        event.fov = (float) (dynamic.get() ? Math.clamp(event.fov * chosen / mc.options.fov().get(), 5, 170) : chosen);
    }
}
