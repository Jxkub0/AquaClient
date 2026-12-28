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
import net.minecraft.world.level.biome.Biome.Precipitation;

public class Weather extends Nova {
    private static final float NO_FOG = 1000000.0F;
    public final ModeSetting weather = this.add(
        new ModeSetting("Weather", "What the sky does on your screen. Server shows the real weather.", "Clear", "Server", "Clear", "Rain", "Thunder", "Snow")
    );
    public final BooleanSetting removeFog = this.add(
        new BooleanSetting("Remove Fog", "Clears the haze in the distance, including the thick fog that comes with rain.", true)
    );

    public Weather() { super(Visuals.Group.ATMOSPHERE, "Weather", "Clear skies or the weather you want, and no fog."); }

    /** The weather to show, or "Server". */
    private static String shown() {
        Weather module = Nova.get(Weather.class);
        return module == null || !module.isEnabled() ? "Server" : module.weather.get();
    }

    /** 0..1, or -1 for the real one. */
    public static float rainLevel() {
        return switch (shown()) {
            case "Server" -> -1.0F;
            case "Clear" -> 0.0F;
            default -> 1.0F;
        };
    }

    public static float thunderLevel() {
        return switch (shown()) {
            case "Server" -> -1.0F;
            case "Thunder" -> 1.0F;
            default -> 0.0F;
        };
    }

    public static Precipitation precipitation() {
        return switch (shown()) {
            case "Rain", "Thunder" -> Precipitation.RAIN;
            case "Snow" -> Precipitation.SNOW;
            default -> null;
        };
    }

    public static void clearFog(FogData fog) {
        Weather module = Nova.get(Weather.class);
        if (module == null || !module.isEnabled() || !module.removeFog.get()) return;
        fog.environmentalStart = NO_FOG;
        fog.environmentalEnd = NO_FOG;
    }
}
