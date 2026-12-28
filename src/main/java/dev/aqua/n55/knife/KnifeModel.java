/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 *
 * Ported from 55N Client with its author's permission.
 */
package dev.aqua.n55.knife;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;

public abstract class KnifeModel {
    protected static final int GLOW_TINT = -9803158;
    private final Identifier textureId;
    private final int texW;
    private final int texH;
    private DynamicTexture texture;
    private int paintedHandle = -1;
    private int paintedBlade = -1;
    private Finish finish = Finish.STEEL;
    private Finish paintedFinish;
    private boolean glow;

    protected KnifeModel(String name, int texW, int texH) {
        this.textureId = Identifier.fromNamespaceAndPath("aquaclient", "dynamic/" + name);
        this.texW = texW;
        this.texH = texH;
    }

    public abstract void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int i, float f, float g, float h, int j, int k);

    public abstract float gripToPivot();

    protected abstract void paint(NativeImage nativeImage, int i, int j);

    public void setLook(Finish finish, boolean glow) {
        this.finish = finish;
        this.glow = glow;
    }

    /** Null if the knife's texture is there, else what went wrong with it. */
    public final RuntimeException problem(int handleColor, int bladeColor) {
        try {
            this.texture(handleColor, bladeColor);
            return null;
        } catch (RuntimeException e) {
            // Painted from the start the next time it is tried.
            this.texture = null;
            this.paintedFinish = null;
            return e;
        }
    }

    protected Identifier texture(int handleColor, int bladeColor) {
        if (this.texture == null) {
            DynamicTexture made = new DynamicTexture(() -> "Aqua " + this.textureId.getPath(), new NativeImage(this.texW, this.texH, true));
            Minecraft.getInstance().getTextureManager().register(this.textureId, made);
            this.texture = made;
        }

        if (handleColor != this.paintedHandle || bladeColor != this.paintedBlade || this.finish != this.paintedFinish) {
            NativeImage image = this.texture.getPixels();
            image.fillRect(0, 0, this.texW, this.texH, 0);
            this.paint(image, handleColor & 16777215, bladeColor & 16777215);
            this.texture.upload();
            this.paintedHandle = handleColor;
            this.paintedBlade = bladeColor;
            this.paintedFinish = this.finish;
        }

        return this.textureId;
    }

    protected int finished(float along, float across, int steel, int bladeColor) {
        return this.finish.apply(along, across, steel, bladeColor);
    }

    protected boolean glows() {
        return this.glow;
    }

    protected int bladeLight(int light) {
        return this.glow ? 15728880 : light;
    }

    protected static RenderType glowType(Identifier texture) {
        return RenderTypes.eyes(texture);
    }

    public static void rotate(PoseStack pose, float pitch, float yaw, float roll) {
        pose.mulPose(new Matrix4f().rotation(Axis.YP.rotationDegrees(yaw)));
        pose.mulPose(new Matrix4f().rotation(Axis.XP.rotationDegrees(pitch)));
        pose.mulPose(new Matrix4f().rotation(Axis.ZP.rotationDegrees(roll)));
    }

    protected void fill(NativeImage image, int x, int y, int w, int h, int rgb) {
        for (int j = 0; j < h; j++) {
            for (int i = 0; i < w; i++) {
                this.set(image, x + i, y + j, rgb);
            }
        }
    }

    protected void set(NativeImage image, int x, int y, int rgb) {
        if (x >= 0 && y >= 0 && x < this.texW && y < this.texH) {
            image.setPixel(x, y, 0xFF000000 | rgb);
        }
    }

    protected static int shade(int rgb, float f) {
        int r = Math.max(0, Math.min(255, Math.round((rgb >> 16 & 0xFF) * f)));
        int g = Math.max(0, Math.min(255, Math.round((rgb >> 8 & 0xFF) * f)));
        int b = Math.max(0, Math.min(255, Math.round((rgb & 0xFF) * f)));
        return r << 16 | g << 8 | b;
    }

    protected static int mix(int a, int b, float t) {
        int r = Math.round((a >> 16 & 0xFF) * (1.0F - t) + (b >> 16 & 0xFF) * t);
        int g = Math.round((a >> 8 & 0xFF) * (1.0F - t) + (b >> 8 & 0xFF) * t);
        return r << 16 | g << 8 | Math.round((a & 0xFF) * (1.0F - t) + (b & 0xFF) * t);
    }
}
