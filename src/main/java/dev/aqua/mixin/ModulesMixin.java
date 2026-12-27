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
import com.llamalad7.mixinextras.sugar.Local;
import dev.aqua.Conflicts;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Applies the conflict locks to keybinds and to Meteor's own profiles. For binds only the key press handler is
 * hooked, not Module.toggle itself: loading a config or a module switching itself off must keep working.
 * require = 0: a Meteor update that renames this private method must not stop the game from starting.
 */
@Mixin(value = Modules.class, remap = false)
public abstract class ModulesMixin {
    @Unique
    private boolean aqua$denied;

    @WrapOperation(method = "onAction", require = 0, at = @At(value = "INVOKE",
        target = "Lmeteordevelopment/meteorclient/systems/modules/Module;toggle()V"))
    private void aqua$lockKeybind(Module module, Operation<Void> toggle,
                                  @Local(argsOnly = true, ordinal = 1) boolean isPress) {
        // Letting go of a hold-to-use key only ever switches off, so it is never blocked.
        aqua$denied = isPress && Conflicts.deny(module);
        if (!aqua$denied) toggle.call(module);
    }

    /** Nothing was toggled, so Meteor must not say so in chat. */
    @WrapOperation(method = "onAction", require = 0, at = @At(value = "INVOKE",
        target = "Lmeteordevelopment/meteorclient/systems/modules/Module;sendToggledMsg()V"))
    private void aqua$muteDenied(Module module, Operation<Void> send) {
        if (!aqua$denied) send.call(module);
        aqua$denied = false;
    }

    /** Also runs when the game starts, which Conflicts tells apart. */
    @Inject(method = "fromTag(Lnet/minecraft/nbt/CompoundTag;)Lmeteordevelopment/meteorclient/systems/modules/Modules;",
        at = @At("HEAD"), require = 0)
    private void aqua$lockProfile(CompoundTag tag, CallbackInfoReturnable<Modules> cir) {
        Conflicts.lockProfile(tag);
    }
}
