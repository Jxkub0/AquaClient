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
import com.mojang.blaze3d.vertex.PoseStack;
import dev.aqua.Hooks;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.FishingHookRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(FishingHookRenderer.class)
public abstract class FishingHookRendererMixin {
    @Unique
    private static final String aqua$SUBMIT = "submit(Lnet/minecraft/client/renderer/entity/state/FishingHookRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;"
        + "Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V";

    @Shadow @Final private static Identifier TEXTURE_LOCATION;

    @ModifyExpressionValue(method = aqua$SUBMIT, require = 0, at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC,
        target = "Lnet/minecraft/client/renderer/entity/FishingHookRenderer;RENDER_TYPE:Lnet/minecraft/client/renderer/rendertype/RenderType;"))
    private RenderType aqua$fades(RenderType type) { return Hooks.bobber() >= 1 ? type : RenderTypes.entityTranslucentCull(TEXTURE_LOCATION); }

    @ModifyExpressionValue(method = aqua$SUBMIT, require = 0, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;lines()Lnet/minecraft/client/renderer/rendertype/RenderType;"))
    private RenderType aqua$lineFades(RenderType type) { return Hooks.line() >= 1 ? type : RenderTypes.linesTranslucent(); }

    /** Something invisible must not cover what is behind it. */
    @WrapOperation(method = aqua$SUBMIT, require = 0, at = @At(value = "INVOKE", ordinal = 0,
        target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitCustomGeometry(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;Lnet/minecraft/client/renderer/SubmitNodeCollector$CustomGeometryRenderer;)V"))
    private void aqua$gone(SubmitNodeCollector collector, PoseStack pose, RenderType type, SubmitNodeCollector.CustomGeometryRenderer drawing, Operation<Void> original) {
        if (Hooks.bobber() > 0) original.call(collector, pose, type, drawing);
    }

    @ModifyArg(method = "vertex", require = 0, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;setColor(I)Lcom/mojang/blaze3d/vertex/VertexConsumer;"))
    private static int aqua$solid(int color) { return aqua$alpha(color, Hooks.bobber()); }

    @ModifyArg(method = "stringVertex", require = 0, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;setColor(I)Lcom/mojang/blaze3d/vertex/VertexConsumer;"))
    private static int aqua$solidLine(int color) { return aqua$alpha(color, Hooks.line()); }

    @Unique
    private static int aqua$alpha(int color, float solid) { return solid >= 1 ? color : Math.round(solid * 255) << 24 | color & 0xFFFFFF; }
}
