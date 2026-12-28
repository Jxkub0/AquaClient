/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import dev.aqua.PanoramaShot;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.aqua.n55.HandAura;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;render()V"))
    private void aqua$world(CallbackInfo ci) { PanoramaShot.world(); }

    @Inject(method = "renderItemInHand", at = @At("RETURN"))
    private void aqua$aura(CameraRenderState camera, PlayerRenderState player, GpuTextureView depth, CallbackInfo ci) { HandAura.apply(depth); }
}
