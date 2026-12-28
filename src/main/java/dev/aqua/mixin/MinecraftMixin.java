/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.aqua.SafeStream;
import dev.aqua.Shots;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Safe Stream: the F3 screen leaves out where you are. */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "showOnlyReducedInfo", at = @At("HEAD"), cancellable = true)
    private void aqua$hidePlace(CallbackInfoReturnable<Boolean> cir) {
        if (SafeStream.on()) cir.setReturnValue(true);
    }

    @WrapOperation(method = "handleGlobalKeyPress", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/Screenshot;grab(Lnet/minecraft/client/Minecraft;Z)V"))
    private void aqua$screenshot(Minecraft mc, boolean panorama, Operation<Void> original) { Shots.take(() -> original.call(mc, panorama)); }
}
