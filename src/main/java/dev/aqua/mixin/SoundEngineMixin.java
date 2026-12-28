/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.aqua.Hooks;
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
        if (id != null && (NoFarmLag.mutes(id) || NoExplosions.mutes(id) || MoreMods.mutes(id) || Hooks.mutes(id))) cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
    }

    @ModifyExpressionValue(method = {"play", "calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F"}, require = 0, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/resources/sounds/SoundInstance;getVolume()F"))
    private float aqua$volume(float vanilla, @Local(argsOnly = true) SoundInstance sound) { return Hooks.volume(sound.getIdentifier(), vanilla); }

    @ModifyExpressionValue(method = "calculatePitch", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/resources/sounds/SoundInstance;getPitch()F"))
    private float aqua$pitch(float vanilla, @Local(argsOnly = true) SoundInstance sound) { return Hooks.pitch(sound.getIdentifier(), vanilla); }
}
