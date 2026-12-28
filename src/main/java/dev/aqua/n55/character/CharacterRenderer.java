/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 *
 * Ported from 55N Client with its author's permission.
 */
package dev.aqua.n55.character;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.aqua.n55.character.sdf.Shape;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public final class CharacterRenderer {
    private CharacterRenderer() {
    }

    public static void submit(CharacterModel model, PlayerModel vanilla, PoseStack pose, SubmitNodeCollector collector, int light, int overlay) {
        PoseStack own = copy(pose);
        try {
            body(model, vanilla, own, collector, light, overlay);
        } catch (RuntimeException e) {
            CharacterLibrary.fail(model, e);
        }
    }

    /** If something goes wrong half way, the game's own stack is still in order. */
    private static PoseStack copy(PoseStack pose) {
        PoseStack own = new PoseStack();
        own.last().set(pose.last());
        return own;
    }

    private static void body(CharacterModel model, PlayerModel vanilla, PoseStack pose, SubmitNodeCollector collector, int light, int overlay) {
        pose.pushPose();
        vanilla.root().translateAndRotate(pose);

        for (BodyPart part : BodyPart.values()) {
            CharacterModel.Piece piece = model.piece(part);
            ModelPart vanillaPart = part.of(vanilla);
            if (piece != null && vanillaPart.visible) {
                pose.pushPose();
                follow(pose, vanillaPart, piece);
                emit(piece, pose, collector, light, overlay);
                pose.popPose();
            }
        }

        pose.popPose();
    }

    public static void submitArm(CharacterModel model, BodyPart arm, ModelPart vanillaArm, PoseStack pose, SubmitNodeCollector collector, int light) {
        CharacterModel.Piece piece = model.piece(arm);
        if (piece != null) {
            vanillaArm.resetPose();
            PoseStack own = copy(pose);
            try {
                follow(own, vanillaArm, piece);
                emit(piece, own, collector, light, OverlayTexture.NO_OVERLAY);
            } catch (RuntimeException e) {
                CharacterLibrary.fail(model, e);
            }
        }
    }

    private static void follow(PoseStack pose, ModelPart part, CharacterModel.Piece piece) {
        PartPose rest = part.getInitialPose();
        pose.translate((piece.pivotX() + part.x - rest.x()) / 16.0F, (piece.pivotY() + part.y - rest.y()) / 16.0F, (piece.pivotZ() + part.z - rest.z()) / 16.0F);
        if (part.xRot != 0.0F || part.yRot != 0.0F || part.zRot != 0.0F) {
            pose.mulPose(new Matrix4f().rotation(new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot)));
        }

        if (part.xScale != 1.0F || part.yScale != 1.0F || part.zScale != 1.0F) {
            pose.scale(part.xScale, part.yScale, part.zScale);
        }
    }

    private static void emit(CharacterModel.Piece piece, PoseStack pose, SubmitNodeCollector collector, int light, int overlay) {
        for (CharacterModel.Group group : piece.groups()) {
            collector.submitCustomGeometry(
                pose,
                RenderTypes.entityCutout(group.texture().id()),
                (p, out) -> {
                    float[] pos = group.positions();
                    float[] normal = group.normals();
                    float[] uv = group.uvs();
                    int[] color = group.colors();

                    for (int i = 0; i < group.vertices(); i++) {
                        int c = color[i];
                        out.addVertex(p, pos[i * 3] / 16.0F, pos[i * 3 + 1] / 16.0F, pos[i * 3 + 2] / 16.0F)
                            .setColor(c | 0xFF000000)
                            .setUv(uv[i * 2], uv[i * 2 + 1])
                            .setOverlay(overlay)
                            .setLight(Shape.glows(c) ? 15728880 : light)
                            .setNormal(p, normal[i * 3], normal[i * 3 + 1], normal[i * 3 + 2]);
                    }
                }
            );
        }
    }
}
