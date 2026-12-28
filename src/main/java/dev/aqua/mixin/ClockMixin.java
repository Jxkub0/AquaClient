/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import dev.aqua.n55.CustomSky;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Custom Sky's time of day. The real time keeps running underneath. */
@Mixin(targets = "net.minecraft.client.ClientClockManager$ClientClockInstance")
public abstract class ClockMixin {
    @Inject(method = "totalTicks", at = @At("RETURN"), cancellable = true)
    private void aqua$time(CallbackInfoReturnable<Long> cir) { cir.setReturnValue(CustomSky.shownTime(cir.getReturnValueJ())); }
}
