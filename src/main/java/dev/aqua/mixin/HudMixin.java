/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import dev.aqua.PanoramaShot;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public abstract class HudMixin {
    /** While a panorama is taken there is a veil instead of the HUD; whether that is hidden stays the game's to know. */
    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void aqua$cover(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) { if (PanoramaShot.cover(graphics)) ci.cancel(); }
}
