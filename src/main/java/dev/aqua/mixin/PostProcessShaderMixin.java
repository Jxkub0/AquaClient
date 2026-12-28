/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.textures.GpuTexture;
import dev.aqua.n55.EspArea;
import meteordevelopment.meteorclient.utils.render.postprocess.PostProcessShader;
import org.joml.Vector4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An outline nobody is in costs nothing: no picture cleared, no pass over the window. */
@Mixin(value = PostProcessShader.class, remap = false)
public abstract class PostProcessShaderMixin {
    @Inject(method = "clearTexture", at = @At("HEAD"), require = 0)
    private void aqua$begin(CallbackInfo ci) {
        EspArea area = EspArea.of(this);
        if (area != null) area.begin();
    }

    @WrapOperation(method = "clearTexture", require = 0, at = @At(value = "INVOKE",
        target = "Lcom/mojang/renderpearl/api/commands/CommandEncoder;clearColorTexture(Lcom/mojang/renderpearl/api/textures/GpuTexture;Lorg/joml/Vector4fc;)V"))
    private void aqua$clear(CommandEncoder encoder, GpuTexture texture, Vector4fc color, Operation<Void> clear) {
        EspArea area = EspArea.of(this);
        if (area == null || area.dirty()) clear.call(encoder, texture, color);
    }

    @WrapMethod(method = "render", require = 0)
    private void aqua$parts(Operation<Void> render) {
        EspArea area = EspArea.of(this);
        if (area != null && area.empty()) return;
        EspArea before = EspArea.draw(area);
        try {
            render.call();
        } finally {
            EspArea.draw(before);
        }
    }

    @Inject(method = "onResized", at = @At("HEAD"), require = 0)
    private void aqua$resized(int width, int height, CallbackInfo ci) {
        EspArea area = EspArea.of(this);
        if (area != null) area.soil();
    }
}
