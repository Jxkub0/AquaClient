/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.aqua.Conflicts;
import java.util.Collection;
import meteordevelopment.meteorclient.commands.commands.SwarmCommand;
import meteordevelopment.meteorclient.commands.commands.ToggleCommand;
import meteordevelopment.meteorclient.systems.modules.Module;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Applies the conflict locks to Meteor's .toggle and .swarm toggle commands. Switching a module off is always
 * allowed. The calls sit in lambdas whose numbers may change, hence the pattern. A swarm worker runs its host's
 * commands on the connection thread.
 */
@Mixin(value = {ToggleCommand.class, SwarmCommand.class}, remap = false)
public abstract class CommandLockMixin {
    @Unique
    private static boolean aqua$denied;

    /** .toggle module, .swarm toggle module */
    @WrapOperation(method = "name=/^lambda\\$build\\$\\d+$/", require = 0, at = @At(value = "INVOKE",
        target = "Lmeteordevelopment/meteorclient/systems/modules/Module;toggle()V"))
    private static void aqua$lockToggle(Module module, Operation<Void> toggle) {
        aqua$denied = Conflicts.denyCommand(module);
        if (!aqua$denied) toggle.call(module);
    }

    /** Nothing was toggled, so Meteor must not say so in chat. */
    @WrapOperation(method = "name=/^lambda\\$build\\$\\d+$/", require = 0, at = @At(value = "INVOKE",
        target = "Lmeteordevelopment/meteorclient/systems/modules/Module;sendToggledMsg()V"))
    private static void aqua$muteDenied(Module module, Operation<Void> send) {
        if (!aqua$denied) send.call(module);
        aqua$denied = false;
    }

    /** .toggle module on, .swarm toggle module on */
    @WrapOperation(method = "name=/^lambda\\$build\\$\\d+$/", require = 0, at = @At(value = "INVOKE",
        target = "Lmeteordevelopment/meteorclient/systems/modules/Module;enable()V"))
    private static void aqua$lockEnable(Module module, Operation<Void> enable) {
        if (!Conflicts.denyCommand(module)) enable.call(module);
    }

    /** .toggle all on: the only place in the command that asks for every module. */
    @ModifyExpressionValue(method = "name=/^lambda\\$build\\$\\d+$/", require = 0, at = @At(value = "INVOKE",
        target = "Lmeteordevelopment/meteorclient/systems/modules/Modules;getAll()Ljava/util/Collection;"))
    private static Collection<Module> aqua$lockAll(Collection<Module> all) {
        return Conflicts.admit(all);
    }
}
