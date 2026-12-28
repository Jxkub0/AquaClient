/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import dev.aqua.Hooks;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Shadow;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.aqua.PanoramaShot;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.aqua.n55.FreeLook;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @WrapOperation(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewYRot(F)F"))
    private float aqua$yaw(Entity entity, float delta, Operation<Float> original) {
        FreeLook look = FreeLook.active();
        return look != null ? look.cameraYaw() : original.call(entity, delta);
    }

    @WrapOperation(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewXRot(F)F"))
    private float aqua$pitch(Entity entity, float delta, Operation<Float> original) {
        FreeLook look = FreeLook.active();
        return look != null ? look.cameraPitch() : original.call(entity, delta);
    }

    @Shadow protected abstract void setRotation(float yaw, float pitch);

    /** Last of all, over free look and everybody else who turns the camera. */
    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void aqua$panorama(float delta, CallbackInfo ci) { if (PanoramaShot.active()) setRotation(PanoramaShot.yaw(), PanoramaShot.pitch()); }

    @ModifyExpressionValue(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;calculateFov(F)F"))
    private float aqua$square(float fov) { return PanoramaShot.active() ? PanoramaShot.fov() : fov; }

    @ModifyArg(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"))
    private float aqua$distance(float distance) {
        FreeLook look = FreeLook.active();
        return look != null ? look.cameraDistance(distance) : Hooks.distance(distance);
    }

    @Inject(method = "getMaxZoom", at = @At("HEAD"), cancellable = true)
    private void aqua$throughWalls(float distance, CallbackInfoReturnable<Float> cir) {
        FreeLook look = FreeLook.active();
        if (look != null && look.throughWalls()) cir.setReturnValue(distance);
    }
}
