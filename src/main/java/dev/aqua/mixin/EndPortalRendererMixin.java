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
import java.util.Collection;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.TheEndPortalRenderer;
import net.minecraft.client.renderer.blockentity.state.EndPortalRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TheEndPortalRenderer.class)
public abstract class EndPortalRendererMixin {
    @Unique private static final Identifier aqua$WHITE = Identifier.withDefaultNamespace("textures/block/white_concrete.png");

    @WrapOperation(method = "submit(Lnet/minecraft/client/renderer/blockentity/state/EndPortalRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
        require = 0, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/blockentity/TheEndPortalRenderer;submitCube(Ljava/util/Collection;Lnet/minecraft/client/renderer/rendertype/RenderType;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;)V"))
    private void aqua$calm(Collection<Direction> faces, RenderType type, PoseStack pose, SubmitNodeCollector collector, Operation<Void> original,
                           EndPortalRenderState state, PoseStack same, SubmitNodeCollector also, CameraRenderState camera) {
        if (!Hooks.calmPortal(camera.pos.distanceTo(Vec3.atCenterOf(state.blockPos)))) {
            original.call(faces, type, pose, collector);
            return;
        }
        // An even night blue on the top and the bottom, each seen from its side, and lost in the fog like all else.
        collector.submitCustomGeometry(pose, RenderTypes.entityCutoutCull(aqua$WHITE), (at, out) -> {
            for (int y = 0; y <= 1; y++)
                for (int i = 0; i < 4; i++)
                    out.addVertex(at, i >> 1, y, (i == 1 || i == 2) == (y == 1) ? 1 : 0).setColor(0xFF113040).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(at, 0, y == 1 ? 1 : -1, 0);
        });
    }
}
