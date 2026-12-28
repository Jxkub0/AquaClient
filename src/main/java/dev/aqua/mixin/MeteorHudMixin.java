/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import dev.aqua.SafeStream;
import dev.aqua.Shots;
import meteordevelopment.meteorclient.systems.hud.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Safe Stream: Meteor's HUD can show the server, your name and where you are. */
@Mixin(value = Hud.class, remap = false)
public abstract class MeteorHudMixin {
    @Inject(method = "onRender", at = @At("HEAD"), cancellable = true, require = 0)
    private void aqua$hideHud(CallbackInfo ci) { if (SafeStream.on() || Shots.hiding()) ci.cancel(); }
}
