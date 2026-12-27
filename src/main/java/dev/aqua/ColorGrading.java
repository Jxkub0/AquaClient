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
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;

final class ColorGrading extends Visual {
    final Setting<Double> brightness = number("brightness", "Lighter or darker; 0 changes nothing.", 0, -0.5, 0.5);
    final Setting<Double> contrast = number("contrast", "Distance between light and dark; 1 changes nothing.", 1.05, 0.5, 2);
    final Setting<Double> saturation = number("saturation", "Strength of the colors; 0 is black and white.", 1.2, 0, 2.5);
    final Setting<Double> warmth = number("warmth", "Cooler below 0, warmer above.", -0.1, -1, 1);
    final Setting<Double> vignette = number("vignette", "Darkens the corners.", 0.25, 0, 1);
    final Setting<SettingColor> tint = color("tint", "Color laid over the world.", CYAN);
    final Setting<Double> strength = number("tint-strength", "How much of the tint shows.", 0.06, 0, 1);

    ColorGrading() { super(Visuals.Group.ATMOSPHERE, "color-grading", "Changes the colors of the world like a photo filter."); }

    @EventHandler
    private void onWorldDrawn(RenderAfterWorldEvent event) { ScreenFx.draw(); }
}
