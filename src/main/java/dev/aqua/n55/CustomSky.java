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
import net.minecraft.client.renderer.state.level.SkyRenderState;
import org.joml.Vector3f;
import org.joml.Vector4f;

public class CustomSky extends Nova {
    private static final String SERVER = "Server";
    private static final String DAY = "Day";
    private static final String NOON = "Noon";
    private static final String SUNSET = "Sunset";
    private static final String NIGHT = "Night";
    private static final String MIDNIGHT = "Midnight";
    private static final String SUNRISE = "Sunrise";
    private static final String CUSTOM_TIME = "Custom";
    private static final String OFF = "Off";
    private static CustomSky instance;
    public final ModeSetting skyMode = this.add(
        new ModeSetting("Sky", "Off keeps the normal sky; the others paint it.", "Custom", "Off", "Theme Color", "Custom", "Rainbow")
    );
    public final ColorSetting skyColor = this.add(new ColorSetting("Sky Color", "Color of the sky with the Custom sky.", 8014808));
    public final BooleanSetting fog = this.add(
        new BooleanSetting("Color Fog", "Tints the haze on the horizon to match, so the sky blends into the world.", true)
    );
    public final BooleanSetting stars = this.add(new BooleanSetting("Always Stars", "Shows the stars even in daytime.", false));
    public final BooleanSetting noClouds = this.add(new BooleanSetting("No Clouds", "Removes the clouds.", false));
    public final ModeSetting time = this.add(
        new ModeSetting(
            "Time", "The time of day you see. Server keeps the real time.", "Server", "Server", "Sunrise", "Day", "Noon", "Sunset", "Night", "Midnight", "Custom"
        )
    );
    public final NumberSetting customTime = this.add(
        new NumberSetting("Custom Time", "Time of day with the Custom time, in ticks (0 is sunrise, 6000 noon, 18000 midnight).", 13000.0, 0.0, 23999.0, 100.0)
    );

    public CustomSky() {
        super(Visuals.Group.ATMOSPHERE, "Custom Sky", "Any sky color, stars all day and the time of day you want.");
        instance = this;
    }


    private static boolean active() {
        return instance != null && instance.isEnabled();
    }

    private int skyArgb() {
        return WorldOverlay.color(this.skyMode, this.skyColor, 0.0F);
    }

    public static void modifySky(SkyRenderState state) {
        if (active()) {
            if (!instance.skyMode.is("Off")) {
                int c = instance.skyArgb();
                state.skyColor = new Vector3f((c >> 16 & 0xFF) / 255.0F, (c >> 8 & 0xFF) / 255.0F, (c & 0xFF) / 255.0F);
            }

            if (instance.stars.get()) {
                state.starBrightness = Math.max(state.starBrightness, 0.85F);
            }
        }
    }

    public static boolean hidesClouds() {
        return active() && instance.noClouds.get();
    }

    /** The game's clock with the chosen time of day in it; the day itself, and so the moon, stays. */
    public static long shownTime(long real) {
        if (!active() || instance.time.is("Server")) return real;
        long t = switch (instance.time.get()) {
            case "Sunrise" -> 23500L;
            case "Day" -> 1000L;
            case "Noon" -> 6000L;
            case "Sunset" -> 12300L;
            case "Night" -> 14000L;
            case "Midnight" -> 18000L;
            default -> instance.customTime.get().longValue();
        };
        return Math.floorDiv(real, 24000L) * 24000L + t;
    }

    public static void modifyFog(Vector4f color) {
        if (active() && !instance.skyMode.is("Off") && instance.fog.get()) {
            int c = instance.skyArgb();
            color.set((c >> 16 & 0xFF) / 255.0F, (c >> 8 & 0xFF) / 255.0F, (c & 0xFF) / 255.0F, color.w);
        }
    }

}
