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
import dev.aqua.Conflicts;
import meteordevelopment.meteorclient.gui.screens.ModuleScreen;
import meteordevelopment.meteorclient.gui.widgets.pressable.WCheckbox;
import meteordevelopment.meteorclient.systems.modules.Module;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** The "Active" checkbox in Meteor's own module editor, which our drawer links to. */
@Mixin(value = ModuleScreen.class, remap = false)
public abstract class ModuleScreenMixin {
    @Shadow
    private WCheckbox active;

    /** The call sits in a lambda whose number may change, hence the pattern. */
    @WrapOperation(method = "name=/^lambda\\$initWidgets\\$\\d+$/", require = 0, at = @At(value = "INVOKE",
        target = "Lmeteordevelopment/meteorclient/systems/modules/Module;toggle()V"))
    private void aqua$lockCheckbox(Module module, Operation<Void> toggle) {
        if (Conflicts.deny(module)) active.checked = module.isActive();
        else toggle.call(module);
    }
}
