/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import dev.aqua.Panic;
import meteordevelopment.meteorclient.utils.player.TitleScreenCredits;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fake Vanilla: no credits on the title screen. */
@Mixin(value = TitleScreenCredits.class, remap = false)
public abstract class MeteorCreditsMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private static void aqua$hide(CallbackInfo ci) { if (Panic.clean()) ci.cancel(); }

    @Inject(method = "onClicked", at = @At("HEAD"), cancellable = true)
    private static void aqua$ignore(CallbackInfoReturnable<Boolean> cir) { if (Panic.clean()) cir.setReturnValue(false); }
}
