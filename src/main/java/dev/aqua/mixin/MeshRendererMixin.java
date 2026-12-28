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
import com.mojang.renderpearl.api.commands.RenderPass;
import dev.aqua.n55.EspArea;
import meteordevelopment.meteorclient.renderer.MeshRenderer;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Meteor's outlines are only looked for where there can be any. */
@Mixin(value = MeshRenderer.class, remap = false)
public abstract class MeshRendererMixin {
    @WrapOperation(method = "end", require = 0,
        at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/commands/RenderPass;drawIndexed(IIIII)V"))
    private void aqua$parts(RenderPass pass, int count, int instances, int first, int vertex, int instance, Operation<Void> draw) {
        EspArea area = EspArea.drawing();
        if (area == null) {
            draw.call(pass, count, instances, first, vertex, instance);
            return;
        }
        var target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        int parts = area.split(target.width, target.height);
        for (int i = 0; i < parts; i++) {
            pass.enableScissor(area.part(i, 0), area.part(i, 1), area.part(i, 2), area.part(i, 3));
            draw.call(pass, count, instances, first, vertex, instance);
        }
        pass.disableScissor();
    }
}
