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

public class MotionBlur extends Nova {
    public static final int MAX_STRENGTH = 10;
    private final PostEffect effect = new PostEffect("motion_blur", "Motion Blur", "MotionBlurConfig", 16, "InSampler", "PrevSampler");
    public final NumberSetting strength = this.add(new NumberSetting("Strength", "How long the trail is. Higher blurs more.", 5.0, 1.0, 10.0, 1.0));
    private boolean restart = true;

    public MotionBlur() {
        super(Visuals.Group.ATMOSPHERE, "Motion Blur", "Blurs the world when you move or turn.");
    }

    @Override
    void onEnable() {
        this.restart = true;
    }

    @Override
    void onSettingChanged(Option<?> setting) {
        if (setting == this.strength) {
            this.restart = true;
        }
    }

    public static void apply() {
        MotionBlur blur = Nova.get(MotionBlur.class);
        if (!blur.isEnabled()) {
            blur.restart = true;
            return;
        }
        RenderTarget screen = mc.gameRenderer.mainRenderTarget();
        boolean fresh = blur.effect.resized(screen.getColorTexture()) || blur.restart;
        blur.restart = false;
        // 55N's own amounts: 0.09 a step.
        float amount = fresh ? 0 : blur.strength.get().floatValue() * 0.09F;
        blur.effect.draw(screen.getColorTexture(), screen.getColorTextureView(), b -> b.putVec4(amount, 0, 0, 0),
            blur.effect.copy(screen.getColorTexture()), blur.effect.kept());
        blur.effect.keep(screen.getColorTexture());
    }
}
