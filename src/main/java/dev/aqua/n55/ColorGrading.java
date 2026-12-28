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

import com.mojang.blaze3d.pipeline.RenderTarget;
import dev.aqua.Visuals;
import java.util.List;

public class ColorGrading extends Nova {
    private static final String CUSTOM = "Custom";
    public final ModeSetting preset = this.add(
        new ModeSetting(
            "Preset",
            "A ready-made look; picking one sets all the sliders below. Changing a slider switches back to Custom.",
            Preset.VIVID.label,
            Preset.labels()
        )
    );
    public final NumberSetting brightness = this.add(
        new NumberSetting("Brightness", "Lightens (above 0) or darkens (below 0) everything.", 0.0, -50.0, 50.0, 1.0).suffix("%")
    );
    public final NumberSetting contrast = this.add(
        new NumberSetting("Contrast", "Makes darks darker and lights lighter. 100% is unchanged.", 112.0, 50.0, 200.0, 1.0).suffix("%")
    );
    public final NumberSetting saturation = this.add(
        new NumberSetting("Saturation", "How colorful everything is. 0% is black and white, 100% unchanged.", 125.0, 0.0, 200.0, 1.0).suffix("%")
    );
    public final NumberSetting vibrance = this.add(
        new NumberSetting("Vibrance", "Boosts dull colors more than strong ones, for richer color without glaring.", 30.0, -100.0, 100.0, 1.0).suffix("%")
    );
    public final NumberSetting warmth = this.add(
        new NumberSetting("Warmth", "Shifts colors towards orange (above 0) or blue (below 0).", 0.0, -100.0, 100.0, 1.0).suffix("%")
    );
    public final NumberSetting tint = this.add(
        new NumberSetting("Tint", "Shifts colors towards magenta (above 0) or green (below 0).", 0.0, -100.0, 100.0, 1.0).suffix("%")
    );
    public final NumberSetting vignette = this.add(new NumberSetting("Vignette", "Darkens the edges of the screen.", 20.0, 0.0, 100.0, 1.0).suffix("%"));
    public final BooleanSetting reset = this.add(
        new BooleanSetting("Reset", "Puts the preset and every slider back to how they started.", false)
    );
    private final PostEffect effect = new PostEffect("color_grading", "Color Grading", "ColorGradingConfig", 32, "InSampler");
    private boolean applyingPreset;

    public ColorGrading() {
        super(Visuals.Group.ATMOSPHERE, "Color Grading", "Adds color, contrast and a vignette to the world.");
    }

    @Override
    void onSettingChanged(Option<?> setting) {
        if (setting == this.preset) {
            Preset look = Preset.byLabel(this.preset.get());
            if (look == null) {
                return;
            }

            this.applyingPreset = true;
            this.brightness.set(look.brightness);
            this.contrast.set(look.contrast);
            this.saturation.set(look.saturation);
            this.vibrance.set(look.vibrance);
            this.warmth.set(look.warmth);
            this.tint.set(look.tint);
            this.vignette.set(look.vignette);
            this.applyingPreset = false;
        } else if (setting == this.reset) {
            if (this.reset.get()) {
                this.reset.set(false);
                this.resetAll();
            }
        } else if (!this.applyingPreset && !this.matchesPreset()) {
            this.preset.set("Custom");
        }
    }

    private void resetAll() {
        this.applyingPreset = true;

        for (Option<?> setting : List.of(this.preset, this.brightness, this.contrast, this.saturation, this.vibrance, this.warmth, this.tint, this.vignette)) {
            setting.reset();
        }

        this.applyingPreset = false;
    }

    public static void apply() {
        ColorGrading grading = Nova.get(ColorGrading.class);
        if (!grading.isEnabled()) return;
        RenderTarget screen = mc.gameRenderer.mainRenderTarget();
        grading.effect.draw(screen.getColorTexture(), screen.getColorTextureView(),
            b -> b.putVec4(share(grading.brightness) / 2, share(grading.contrast), share(grading.saturation), share(grading.warmth))
                .putVec4(share(grading.vibrance), share(grading.tint), share(grading.vignette), 0),
            grading.effect.copy(screen.getColorTexture()));
    }

    private static float share(NumberSetting percent) { return percent.get().floatValue() / 100; }

    /** Loading a saved config sets the sliders one by one; that is no reason to leave the preset. */
    private boolean matchesPreset() {
        Preset look = Preset.byLabel(this.preset.get());
        return look != null && this.brightness.get() == look.brightness && this.contrast.get() == look.contrast
            && this.saturation.get() == look.saturation && this.vibrance.get() == look.vibrance
            && this.warmth.get() == look.warmth && this.tint.get() == look.tint && this.vignette.get() == look.vignette;
    }

    private enum Preset {
        VIVID("Vivid", 0.0, 112.0, 125.0, 30.0, 0.0, 0.0, 20.0),
        CINEMATIC("Cinematic", -4.0, 118.0, 85.0, 10.0, 12.0, 0.0, 45.0),
        WARM("Warm", 2.0, 105.0, 110.0, 15.0, 45.0, 5.0, 25.0),
        COLD("Cold", 0.0, 108.0, 95.0, 10.0, -45.0, -5.0, 25.0),
        DREAMY("Dreamy", 6.0, 88.0, 115.0, 25.0, 10.0, 20.0, 15.0),
        NOIR("Noir", -2.0, 135.0, 0.0, 0.0, 0.0, 0.0, 55.0);

        final String label;
        final double brightness;
        final double contrast;
        final double saturation;
        final double vibrance;
        final double warmth;
        final double tint;
        final double vignette;

        Preset(String label, double brightness, double contrast, double saturation, double vibrance, double warmth, double tint, double vignette) {
            this.label = label;
            this.brightness = brightness;
            this.contrast = contrast;
            this.saturation = saturation;
            this.vibrance = vibrance;
            this.warmth = warmth;
            this.tint = tint;
            this.vignette = vignette;
        }

        static String[] labels() {
            Preset[] all = values();
            String[] labels = new String[all.length + 1];
            labels[0] = "Custom";

            for (int i = 0; i < all.length; i++) {
                labels[i + 1] = all[i].label;
            }

            return labels;
        }

        static Preset byLabel(String label) {
            for (Preset look : values()) {
                if (look.label.equals(label)) {
                    return look;
                }
            }

            return null;
        }
    }
}
