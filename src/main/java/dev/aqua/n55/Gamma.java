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

public class Gamma extends Nova {
    private static final double FULLBRIGHT = 14.0;
    public final NumberSetting brightness = this.add(
        new NumberSetting("Brightness", "Makes the world brighter or darker. 0 leaves it as it is, 40 is full brightness.", 40.0, -40.0, 40.0, 1.0)
    );
    public final ColorSetting tintColor = this.add(new ColorSetting("Tint Color", "Color the world is tinted with.", 0x4F8BFF));
    public final NumberSetting tintStrength = this.add(new NumberSetting("Tint Strength", "How strongly the world is tinted.", 0.0, 0.0, 0.7, 0.01));

    public Gamma() { super(Visuals.Group.ATMOSPHERE, "Gamma", "Brightness past vanilla's limits, plus a color tint."); }

    public static float gamma(float vanilla) {
        Gamma gamma = Nova.get(Gamma.class);
        if (gamma == null || !gamma.isEnabled()) return vanilla;
        double b = gamma.brightness.get() / 40.0;
        return (float) (b >= 0.0 ? vanilla + b * FULLBRIGHT : vanilla * (1.0 + b));
    }

    /** Over the finished world, under the HUD. */
    static void tint() {
        Gamma gamma = Nova.get(Gamma.class);
        if (!gamma.isEnabled()) return;
        float tint = gamma.tintStrength.get().floatValue(), dark = (float) Math.max(0.0, -gamma.brightness.get() / 40.0) * 0.5F;
        if (tint <= 0.0F && dark <= 0.0F) return;
        float w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight();
        float[] xs = {0, w, w, 0}, ys = {0, 0, h, h};
        Canvas.begin();
        try {
            Canvas.fillConvex(xs, ys, 4, WorldOverlay.alpha(gamma.tintColor.get(), tint));
            Canvas.fillConvex(xs, ys, 4, WorldOverlay.alpha(0, dark));
        } finally {
            Canvas.end();
        }
    }
}
