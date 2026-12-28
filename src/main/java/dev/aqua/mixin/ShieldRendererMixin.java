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
import com.mojang.blaze3d.vertex.PoseStack;
import dev.aqua.Hooks;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.ShieldSpecialRenderer;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.client.resources.model.sprite.SpriteId;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A shield to see through, only in your own hand. */
@Mixin(ShieldSpecialRenderer.class)
public abstract class ShieldRendererMixin {
    @WrapOperation(method = "submit(Lnet/minecraft/core/component/DataComponentMap;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;IIZI)V",
        require = 0, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;IIILnet/minecraft/client/resources/model/sprite/SpriteId;Lnet/minecraft/client/resources/model/sprite/SpriteGetter;I)V"))
    private <S> void aqua$through(SubmitNodeCollector collector, Model<? super S> model, S state, PoseStack pose, int light, int overlay, int color, SpriteId sprite,
                                  SpriteGetter sprites, int outline, Operation<Void> original) {
        float solid = Hooks.shield();
        if (solid >= 1) original.call(collector, model, state, pose, light, overlay, color, sprite, sprites, outline);
        else collector.submitModel(model, state, pose, RenderTypes.entityTranslucent(sprite.atlasLocation()), light, overlay, Math.round(solid * 255) << 24 | color & 0xFFFFFF, sprites.get(sprite), outline);
    }

    /** One that shines loses its shine while it can be seen through. */
    @WrapOperation(method = "submit(Lnet/minecraft/core/component/DataComponentMap;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;IIZI)V",
        require = 0, at = @At(value = "INVOKE", ordinal = 0,
        target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IIILnet/minecraft/client/renderer/texture/UvMapping;I)V"))
    private <S> void aqua$shining(SubmitNodeCollector collector, Model<? super S> model, S state, PoseStack pose, RenderType type, int light, int overlay, int color, UvMapping mapping,
                                  int outline, Operation<Void> original, @com.llamalad7.mixinextras.sugar.Local(name = "base") SpriteId base) {
        float solid = Hooks.shield();
        if (solid >= 1) original.call(collector, model, state, pose, type, light, overlay, color, mapping, outline);
        else collector.submitModel(model, state, pose, RenderTypes.entityTranslucent(base.atlasLocation()), light, overlay, Math.round(solid * 255) << 24 | color & 0xFFFFFF, mapping, outline);
    }
}
