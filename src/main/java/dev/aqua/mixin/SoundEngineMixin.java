/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import dev.aqua.MoreMods;
import dev.aqua.n55.NoExplosions;
import dev.aqua.n55.NoFarmLag;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SoundEngine.class)
public abstract class SoundEngineMixin {
    @Inject(method = "play", at = @At("HEAD"), cancellable = true)
    private void aqua$mute(SoundInstance sound, CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
        Identifier id = sound.getIdentifier();
        if (id != null && (NoFarmLag.mutes(id) || NoExplosions.mutes(id) || MoreMods.mutes(id))) cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
    }
}
