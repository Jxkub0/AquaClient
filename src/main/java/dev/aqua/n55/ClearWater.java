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
import net.minecraft.client.renderer.fog.FogData;

public class ClearWater extends Nova {
    private static ClearWater instance;
    public final NumberSetting clarity = this.add(
        new NumberSetting("Clarity", "How far you can see under water. 0% is vanilla.", 70.0, 0.0, 100.0, 5.0).suffix("%")
    );

    public ClearWater() {
        super(Visuals.Group.ATMOSPHERE, "Clear Water", "See much further under water.");
        instance = this;
    }

    public static void apply(FogData fog, float renderDistance) {
        if (instance != null && instance.isEnabled()) {
            float t = instance.clarity.get().floatValue() / 100.0F;
            float far = Math.max(fog.environmentalEnd, renderDistance);
            fog.environmentalStart = fog.environmentalStart + (far * 0.5F - fog.environmentalStart) * t;
            fog.environmentalEnd = fog.environmentalEnd + (far - fog.environmentalEnd) * t;
            fog.skyEnd = fog.cloudEnd = fog.environmentalEnd;
        }
    }
}
