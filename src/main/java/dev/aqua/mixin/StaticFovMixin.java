/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import dev.aqua.Hooks;
import dev.aqua.Tweaks;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
public abstract class StaticFovMixin {
    @Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
    private void aqua$steady(boolean firstPerson, float scale, CallbackInfoReturnable<Float> cir) {
        float vanilla = cir.getReturnValueF(), wanted = Hooks.fov((AbstractClientPlayer) (Object) this, Tweaks.fov((AbstractClientPlayer) (Object) this, vanilla));
        if (wanted != vanilla) cir.setReturnValue(wanted);
    }
}
