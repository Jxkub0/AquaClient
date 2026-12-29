/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import meteordevelopment.meteorclient.settings.IVisible;
import meteordevelopment.meteorclient.settings.Setting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The options of a module that became part of another one live on among those of that one, see Parts. */
@Mixin(value = Setting.class, remap = false)
public interface SettingAccessor {
    @Accessor("visible") IVisible aqua$visible();
    @Mutable @Accessor("visible") void aqua$setVisible(IVisible visible);
    @Mutable @Accessor("name") void aqua$setName(String name);
}
