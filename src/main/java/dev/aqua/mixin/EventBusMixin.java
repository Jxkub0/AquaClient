/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import dev.aqua.Panic;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.orbit.EventBus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fake Vanilla Panic: Meteor and its addons draw through these two events, so without them the screen is the game's own. */
@Mixin(value = EventBus.class, remap = false)
public abstract class EventBusMixin {
    @Inject(method = "post(Ljava/lang/Object;)Ljava/lang/Object;", at = @At("HEAD"), cancellable = true, require = 0)
    private void aqua$clean(Object event, CallbackInfoReturnable<Object> cir) {
        if (Panic.clean() && (event instanceof Render2DEvent || event instanceof Render3DEvent)) cir.setReturnValue(event);
    }
}
