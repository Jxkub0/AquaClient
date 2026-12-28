/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.aqua.Quality;
import dev.aqua.Shots;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.PostChain;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Glass Quality: a blur that costs less. And the end of a frame, for clean screenshots. */
@Mixin(GameRenderer.class)
public abstract class BlurMixin {
    @ModifyExpressionValue(method = "processBlurEffect", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/ShaderManager;getPostChain(Lnet/minecraft/resources/Identifier;Ljava/util/Set;)Lnet/minecraft/client/renderer/PostChain;"))
    private PostChain aqua$quality(PostChain vanilla) { return Quality.blur(vanilla); }

    @Inject(method = "render", at = @At("RETURN"))
    private void aqua$drawn(CallbackInfo ci) { Shots.drawn(); }
}
