/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.aqua.Hooks;
import dev.aqua.LowFire;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The Low Fire visual. */
@Mixin(ScreenEffectRenderer.class)
public abstract class ScreenEffectRendererMixin {
    /** Yart draws both flames itself. */
    @Inject(method = "submitFire", at = @At("HEAD"), cancellable = true)
    private static void aqua$lowFire(PoseStack pose, SubmitNodeCollector collector, TextureAtlasSprite sprite, CallbackInfo ci) {
        if (dev.aqua.n55.LowFire.draw(pose, collector, sprite) || dev.aqua.n55.LowFire.absent(sprite)) ci.cancel();
    }

    /** The matrix is the caller's scratch copy, set anew for each of the two flames. */
    @Inject(method = "buildFireQuad", at = @At("HEAD"))
    private static void aqua$lowerFire(TextureAtlasSprite sprite, VertexConsumer out, Matrix4f pose, CallbackInfo ci) {
        float drop = LowFire.drop();
        if (drop > 0) pose.translate(0, -drop, 0);
    }

    @ModifyArg(method = "buildFireQuad", index = 8, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/ScreenEffectRenderer;buildSpriteQuad(Lcom/mojang/blaze3d/vertex/VertexConsumer;Lorg/joml/Matrix4f;Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;FFFFFI)V"))
    private static int aqua$tintFire(int color) { return LowFire.tint(color); }

    @ModifyVariable(method = "submitWater", at = @At("HEAD"), argsOnly = true, require = 0)
    private static PlayerRenderState.WaterOverlay aqua$clearer(PlayerRenderState.WaterOverlay water) {
        int color = Hooks.water(water.color());
        return color == water.color() ? water : new PlayerRenderState.WaterOverlay(color, water.uOffset(), water.vOffset());
    }
}
