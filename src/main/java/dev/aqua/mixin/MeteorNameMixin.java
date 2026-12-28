/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import dev.aqua.SafeStream;
import meteordevelopment.meteorclient.systems.modules.player.NameProtect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Safe Stream: wherever Meteor writes your name. */
@Mixin(value = NameProtect.class, remap = false)
public abstract class MeteorNameMixin {
    @Inject(method = "getName", at = @At("HEAD"), cancellable = true)
    private void aqua$hideName(CallbackInfoReturnable<String> cir) { if (SafeStream.on()) cir.setReturnValue("Player"); }
}
