/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import dev.aqua.MoreMods;
import dev.aqua.PanoramaShot;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.aqua.n55.FreeLook;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    @WrapOperation(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private void aqua$look(LocalPlayer player, double yaw, double pitch, Operation<Void> original) {
        if (PanoramaShot.active()) return;
        FreeLook look = FreeLook.active();
        if (look != null) look.turn(yaw, pitch);
        else original.call(player, yaw, pitch);
    }

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void aqua$zoom(long window, double x, double y, CallbackInfo ci) {
        if (y != 0 && (FreeLook.scroll(y) || MoreMods.scroll(y))) ci.cancel();
    }
}
