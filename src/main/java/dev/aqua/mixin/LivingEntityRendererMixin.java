/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.aqua.Hooks;
import dev.aqua.n55.AvatarExtrasLayer;
import dev.aqua.n55.Character3D;
import dev.aqua.n55.GlassRender;
import dev.aqua.n55.Worn;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerModelType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hides the player under a 3D character and marks the part of a frame in which a glass player is drawn. */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @Unique
    private static final String aqua$SUBMIT = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;"
        + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;"
        + "Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V";

    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
    private void aqua$hideUnderCharacter(LivingEntityRenderState state, boolean visible, boolean translucent, boolean glowing,
                                         CallbackInfoReturnable<RenderType> cir) {
        if (state.getData(Worn.CHARACTER) != null) cir.setReturnValue(null);
    }

    @Inject(method = aqua$SUBMIT, at = @At("HEAD"))
    private void aqua$beginGlass(LivingEntityRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera,
                                 CallbackInfo ci) {
        GlassRender.end();
        if (state instanceof AvatarRenderState avatar && state.getDataOrDefault(Worn.GLASS, false) && !state.isInvisible)
            GlassRender.begin(avatar.skin.body().texturePath(), avatar.skin.model() == PlayerModelType.SLIM);
    }

    @Inject(method = aqua$SUBMIT, at = @At("RETURN"))
    private void aqua$endGlass(LivingEntityRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera,
                               CallbackInfo ci) {
        GlassRender.end();
    }

    @WrapOperation(method = aqua$SUBMIT, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/entity/layers/RenderLayer;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/EntityRenderState;FF)V"))
    private void aqua$hideLayers(RenderLayer<?, ?> layer, PoseStack pose, SubmitNodeCollector collector, int light, EntityRenderState state,
                                 float yRot, float xRot, Operation<Void> original) {
        if (state.getData(Worn.CHARACTER) == null || layer instanceof AvatarExtrasLayer
            || layer instanceof ItemInHandLayer && Character3D.showsHeldItems())
            original.call(layer, pose, collector, light, state, yRot, xRot);
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"), require = 0)
    private void aqua$struck(LivingEntity entity, LivingEntityRenderState state, float delta, CallbackInfo ci) { Hooks.mark(entity, state); }

    @ModifyReturnValue(method = "getOverlayCoords", at = @At("RETURN"), require = 0)
    private static int aqua$flash(int vanilla, LivingEntityRenderState state) {
        int row = Hooks.flash(state);
        return row < 0 ? vanilla : vanilla & 0xFFFF | row << 16;
    }
}
