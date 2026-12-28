/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import dev.aqua.Hooks;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.blockentity.state.BeaconRenderState;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BeaconRenderer.class)
public abstract class BeaconRendererMixin {
    @Inject(method = "extract", at = @At("TAIL"), require = 0)
    private static void aqua$steady(BlockEntity beacon, BeaconRenderState state, float delta, Vec3 camera, CallbackInfo ci) {
        double far = camera.subtract(Vec3.atCenterOf(state.blockPos)).horizontalDistance();
        if (!Hooks.steadyBeam(far)) return;
        state.animationTime = 0;
        // Wide enough for its pixels not to come and go.
        state.beamRadiusScale = Math.max(state.beamRadiusScale, (float) (far / 60));
    }
}
