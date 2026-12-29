/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import dev.aqua.Conflicts;
import dev.aqua.Visuals;
import meteordevelopment.meteorclient.systems.modules.Module;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every way of switching a module on ends in toggle(), so this is where a blocker clears what it locks, and a visual what does the same. */
@Mixin(value = Module.class, remap = false)
public abstract class ModuleMixin {
    @Inject(method = "toggle", at = @At("TAIL"), require = 0)
    private void aqua$makeWay(CallbackInfo ci) {
        Module self = (Module) (Object) this;
        // It may have switched itself off again while activating.
        if (!self.isActive()) return;
        Conflicts.makeWay(self);
        Visuals.makeWay(self);
    }
}
