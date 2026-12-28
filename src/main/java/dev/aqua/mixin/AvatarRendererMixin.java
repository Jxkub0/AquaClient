/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import dev.aqua.Tweaks;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.aqua.n55.AvatarExtrasLayer;
import dev.aqua.n55.Character3D;
import dev.aqua.n55.Emotes;
import dev.aqua.n55.Glass;
import dev.aqua.n55.Worn;
import dev.aqua.n55.character.BodyPart;
import dev.aqua.n55.character.CharacterModel;
import dev.aqua.n55.character.CharacterRenderer;
import dev.aqua.n55.emote.EmoteLayer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 3D characters, the katana's scabbard, emote props and glass players. */
@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin extends LivingEntityRenderer<Avatar, AvatarRenderState, PlayerModel> {
    private AvatarRendererMixin(EntityRendererProvider.Context context, PlayerModel model, float shadow) { super(context, model, shadow); }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void aqua$addLayers(EntityRendererProvider.Context context, boolean slim, CallbackInfo ci) {
        addLayer(new AvatarExtrasLayer(this));
        addLayer(new EmoteLayer(this));
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
        at = @At("TAIL"))
    private void aqua$dress(Avatar avatar, AvatarRenderState state, float delta, CallbackInfo ci) {
        Emotes.hideHeldItem(state);
        state.setData(Worn.CHARACTER, Character3D.worn(avatar));
        state.setData(Worn.GLASS, Glass.appliesTo(avatar));
    }

    @Inject(method = "renderHand", at = @At("HEAD"), cancellable = true)
    private void aqua$characterArm(PoseStack pose, SubmitNodeCollector collector, int light, Identifier skin, ModelPart arm,
                                   boolean sleeve, CallbackInfo ci) {
        CharacterModel character = Character3D.firstPerson();
        if (character == null) return;
        BodyPart part = arm == getModel().leftArm ? BodyPart.LEFT_ARM : BodyPart.RIGHT_ARM;
        if (character.piece(part) == null) return;
        CharacterRenderer.submitArm(character, part, arm, pose, collector, light);
        ci.cancel();
    }

    @Inject(method = "shouldShowName(Lnet/minecraft/world/entity/Avatar;D)Z", at = @At("RETURN"), cancellable = true)
    private void aqua$ownName(Avatar avatar, double distance, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && Tweaks.ownName(avatar)) cir.setReturnValue(true);
    }
}
