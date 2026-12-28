/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.aqua.n55.GlassRender;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The one place every model and item goes through, where players and items turn to glass. */
@Mixin(SubmitNodeCollection.class)
public abstract class SubmitNodeCollectionMixin {
    @Inject(method = "submitModel", at = @At("HEAD"), cancellable = true)
    private <S> void aqua$glassModel(Model<? super S> model, S state, PoseStack pose, RenderType type, int light, int overlay, int color,
                                     UvMapping mapping, int outline, CallbackInfo ci) {
        if (!GlassRender.active()) return;
        GlassRender.Swap swap = GlassRender.model(model, type, color, mapping != null);
        if (swap == GlassRender.PASS) return;
        ci.cancel();
        if (swap == null) return;
        GlassRender.busy(true);
        try {
            ((SubmitNodeCollection) (Object) this).submitModel(model, state, pose, swap.type(), light, overlay, swap.color(),
                swap.keepSprite() ? mapping : null, outline);
        } finally {
            GlassRender.busy(false);
        }
    }

    @Inject(method = "submitItem", at = @At("HEAD"), cancellable = true)
    private void aqua$glassItem(PoseStack pose, ItemDisplayContext context, int light, int overlay, int outline, int[] tints, ItemQuads quads,
                                ItemStackRenderState.FoilType foil, CallbackInfo ci) {
        if (GlassRender.busy()) return;
        ItemQuads glass = GlassRender.quads(quads, context);
        if (glass == null) return;
        ci.cancel();
        GlassRender.busy(true);
        try {
            ((SubmitNodeCollection) (Object) this).submitItem(pose, context, light, overlay, outline, tints, glass,
                ItemStackRenderState.FoilType.NONE);
        } finally {
            GlassRender.busy(false);
        }
    }
}
