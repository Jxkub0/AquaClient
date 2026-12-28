/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.aqua.Hooks;
import dev.aqua.n55.CustomSky;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.level.material.FogType;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FogRenderer.class)
public abstract class FogRendererMixin {
    @Inject(method = "computeFogColor", at = @At("TAIL"))
    private void aqua$fog(Camera camera, float delta, ClientLevel level, int distance, float darken, Vector4f color, CallbackInfo ci) {
        if (camera.getFluidInCamera() != FogType.NONE) return;
        CustomSky.modifyFog(color);
        Hooks.fogColor(color);
    }

    @ModifyReturnValue(method = "setupFog", at = @At("RETURN"), require = 0)
    private FogData aqua$distance(FogData fog, Camera camera) {
        Hooks.fog(fog, camera);
        return fog;
    }
}
