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
import java.io.File;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.profiles.Profile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Marks the module load of Meteor's own profiles, however they are loaded; ModulesMixin then applies the locks. */
@Mixin(value = Profile.class, remap = false)
public abstract class ProfileMixin {
    @WrapOperation(method = "load", require = 0, at = @At(value = "INVOKE",
        target = "Lmeteordevelopment/meteorclient/systems/modules/Modules;load(Ljava/io/File;)V"))
    private void aqua$lockProfile(Modules modules, File folder, Operation<Void> load) {
        Conflicts.loadProfile(() -> load.call(modules, folder));
    }
}
