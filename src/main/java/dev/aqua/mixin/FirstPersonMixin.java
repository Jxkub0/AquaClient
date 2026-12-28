/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import dev.aqua.Hooks;
import dev.aqua.Tweaks;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.aqua.n55.FirstPerson;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Knives, glass hands and moving what you hold. */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class FirstPersonMixin {
    @Inject(method = "submitHandsWithItems", at = @At("HEAD"))
    private void aqua$begin(float delta, PoseStack pose, SubmitNodeCollector collector, PlayerRenderState player,
                            FirstPersonHandsAndItemsRenderState state, CallbackInfo ci) {
        FirstPerson.begin();
        Hooks.hands(true);
    }

    @Inject(method = "submitHandsWithItems", at = @At("RETURN"))
    private void aqua$end(float delta, PoseStack pose, SubmitNodeCollector collector, PlayerRenderState player,
                          FirstPersonHandsAndItemsRenderState state, CallbackInfo ci) {
        FirstPerson.end();
        Hooks.hands(false);
    }

    @WrapOperation(method = "submitArmWithItem", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
    private void aqua$item(ItemStackRenderState item, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, int outline,
                           Operation<Void> original, @Local(argsOnly = true) ItemStack stack, @Local(argsOnly = true) InteractionHand hand) {
        Tweaks.hold(stack, pose);
        Hooks.hold(stack, pose);
        if (!FirstPerson.item(stack, hand, pose, collector, light)) original.call(item, pose, collector, light, overlay, outline);
    }

    @WrapOperation(method = "submitArmWithItem", require = 0, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer;renderPlayerArm(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;IFFLnet/minecraft/world/entity/HumanoidArm;Lnet/minecraft/client/renderer/state/level/PlayerRenderState;)V"))
    private void aqua$arm(FirstPersonHandsAndItemsRenderer self, PoseStack pose, SubmitNodeCollector collector, int light, float height, float attack, HumanoidArm arm, PlayerRenderState player,
                          Operation<Void> original) {
        pose.pushPose();
        Hooks.hold(ItemStack.EMPTY, pose);
        original.call(self, pose, collector, light, height, attack, arm, player);
        pose.popPose();
    }
}
