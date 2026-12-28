/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 *
 * Ported from 55N Client with its author's permission.
 */
package dev.aqua.n55;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.aqua.n55.character.CharacterModel;
import dev.aqua.n55.character.CharacterRenderer;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

public class AvatarExtrasLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    public AvatarExtrasLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
        CharacterModel character = state.getData(Worn.CHARACTER);
        if (character != null && !state.isInvisible) {
            CharacterRenderer.submit(character, this.getParentModel(), pose, collector, light, LivingEntityRenderer.getOverlayCoords(state, 0.0F));
        }

        ButterflyKnife.submitScabbard(state, this.getParentModel(), pose, collector, light);
    }
}
