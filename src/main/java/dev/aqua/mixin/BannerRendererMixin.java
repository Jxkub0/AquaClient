/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.aqua.Hooks;
import net.minecraft.client.renderer.blockentity.BannerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BannerRenderer.class)
public abstract class BannerRendererMixin {
    /** The patterns of a shield fade with it. */
    @ModifyExpressionValue(method = "submitPatternLayer", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/DyeColor;getTextureDiffuseColor()I"))
    private static int aqua$fade(int color) {
        float solid = Hooks.shield();
        return solid >= 1 ? color : Math.round(solid * 255) << 24 | color & 0xFFFFFF;
    }
}
