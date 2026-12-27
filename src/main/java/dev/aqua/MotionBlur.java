/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import meteordevelopment.meteorclient.events.render.RenderAfterWorldEvent;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.orbit.EventHandler;

final class MotionBlur extends Visual {
    final Setting<Double> strength = number("strength", "How long earlier frames stay visible.", 0.5, 0.05, 0.95);

    MotionBlur() { super(Visuals.Group.ATMOSPHERE, "motion-blur", "Smooths movement by blending in the frames before."); }

    @Override
    public void onActivate() { ScreenFx.forget(); }

    /** Color Grading draws both in one go if it is on as well. */
    @EventHandler
    private void onWorldDrawn(RenderAfterWorldEvent event) {
        if (!Modules.get().isActive(ColorGrading.class)) ScreenFx.draw();
    }
}
