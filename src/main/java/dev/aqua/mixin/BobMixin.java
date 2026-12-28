/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.aqua.Hooks;
import dev.aqua.Tweaks;
import net.minecraft.client.renderer.GameRenderer;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Hurt camera and view bobbing. */
@Mixin(GameRenderer.class)
public abstract class BobMixin {
    @ModifyExpressionValue(method = "bobHurt", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
        target = "Lnet/minecraft/client/renderer/state/OptionsRenderState;damageTiltStrength:D"))
    private double aqua$tilt(double vanilla) { return Hooks.tilt(Tweaks.tilt(vanilla)); }

    @ModifyExpressionValue(method = "renderLevel", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
        target = "Lnet/minecraft/client/renderer/state/OptionsRenderState;bobView:Z"))
    private boolean aqua$world(boolean vanilla) { return Tweaks.bobsWorld(vanilla); }

    @ModifyExpressionValue(method = "renderItemInHand", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
        target = "Lnet/minecraft/client/renderer/state/OptionsRenderState;bobView:Z"))
    private boolean aqua$hand(boolean vanilla) { return Tweaks.bobsHand(vanilla); }

    @ModifyExpressionValue(method = "bobView", require = 0, at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
        target = "Lnet/minecraft/client/renderer/state/level/CameraEntityRenderState;bob:F"))
    private float aqua$less(float vanilla) { return Hooks.bob(vanilla); }

    @ModifyExpressionValue(method = "renderLevel", require = 0, at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
        target = "Lnet/minecraft/client/renderer/state/level/PlayerRenderState;portalEffectIntensity:F"))
    private float aqua$portal(float vanilla) { return Hooks.portal(vanilla); }

    @ModifyExpressionValue(method = "renderLevel", require = 0, at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
        target = "Lnet/minecraft/client/renderer/state/level/PlayerRenderState;nauseaEffectIntensity:F"))
    private float aqua$nausea(float vanilla) { return Hooks.nausea(vanilla); }
}
