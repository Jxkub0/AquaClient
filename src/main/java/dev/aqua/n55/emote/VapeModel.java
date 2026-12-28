/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 *
 * Ported from 55N Client with its author's permission.
 */
package dev.aqua.n55.emote;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.aqua.n55.Fallback;
import dev.aqua.n55.Look;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class VapeModel {
    private static final float PX = 0.0625F;
    private static final int MOUTHPIECE = -14935006;
    private static final Quaternionf AIM = new Quaternionf().rotationTo(new Vector3f(0.0F, 0.0F, -1.0F), new Vector3f(0.579F, -0.769F, -0.271F).normalize());
    private static final float LIPS_GAP = 0.2F;
    private static final Identifier WHITE = Identifier.fromNamespaceAndPath("aquaclient", "dynamic/vape_white");
    private final Fallback.Gate gate = new Fallback.Gate();
    private boolean registered;

    void submit(PoseStack pose, SubmitNodeCollector collector, int light, float scale, int bodyColor, float glow) {
        if (!this.registered) {
            if (this.gate.shut()) return;
            try {
                this.register();
            } catch (RuntimeException e) {
                this.gate.shut("The vape didn't load", "leaving it out", e);
                return;
            }
        }

        int body = 0xFF000000 | bodyColor;
        int band = Look.lerpColor(Look.lerpColor(body, -16777216, 0.35F), -1, 0.25F + 0.75F * glow);
        int bandLight = glow > 0.05F ? 15728880 : light;
        pose.pushPose();
        pose.translate(-0.0625F, 0.65625F, -0.0625F);
        pose.mulPose(new Matrix4f().rotation(AIM));
        pose.translate(0.0F, 0.0F, 0.0125F);
        pose.scale(scale, scale, scale);
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(WHITE), (p, out) -> {
            box(out, p, -0.95F, -0.5F, -3.4F, 0.95F, 0.5F, 1.2F, body, light);
            box(out, p, -0.6F, -0.32F, -4.6F, 0.6F, 0.32F, -3.4F, -14935006, light);
            box(out, p, -1.0F, -0.55F, -3.0F, 1.0F, 0.55F, -2.6F, band, bandLight);
        });
        pose.popPose();
    }

    private static void box(VertexConsumer out, Pose p, float x0, float y0, float z0, float x1, float y1, float z1, int color, int light) {
        x0 *= 0.0625F;
        y0 *= 0.0625F;
        z0 *= 0.0625F;
        x1 *= 0.0625F;
        y1 *= 0.0625F;
        z1 *= 0.0625F;
        quad(out, p, color, light, 0.0F, 0.0F, -1.0F, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0);
        quad(out, p, color, light, 0.0F, 0.0F, 1.0F, x0, y0, z1, x0, y1, z1, x1, y1, z1, x1, y0, z1);
        quad(out, p, color, light, -1.0F, 0.0F, 0.0F, x0, y0, z0, x0, y1, z0, x0, y1, z1, x0, y0, z1);
        quad(out, p, color, light, 1.0F, 0.0F, 0.0F, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0);
        quad(out, p, color, light, 0.0F, -1.0F, 0.0F, x0, y0, z0, x0, y0, z1, x1, y0, z1, x1, y0, z0);
        quad(out, p, color, light, 0.0F, 1.0F, 0.0F, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1);
    }

    private static void quad(VertexConsumer out, Pose p, int color, int light, float nx, float ny, float nz, float... corners) {
        for (int i = 0; i < 12; i += 3) {
            out.addVertex(p, corners[i], corners[i + 1], corners[i + 2])
                .setColor(color)
                .setUv(0.5F, 0.5F)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(p, nx, ny, nz);
        }
    }

    private void register() {
        NativeImage image = new NativeImage(1, 1, true);
        image.setPixel(0, 0, -1);
        Minecraft.getInstance().getTextureManager().register(WHITE, new DynamicTexture(() -> "Aqua vape", image));
        this.registered = true;
    }
}
