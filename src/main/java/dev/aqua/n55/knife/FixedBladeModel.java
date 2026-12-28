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
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

abstract class FixedBladeModel extends KnifeModel {
    protected static final int TEX = 256;
    protected static final float MODEL_SCALE = 0.1F;
    protected static final int RES = 2;
    protected static final int STEEL_DARK = 3816774;
    private final SolidPlate blade;
    private final SolidPlate handle;
    private final int bladeLen;
    private final int bladeDepth;
    private final int handleLen;
    private final int handleDepth;

    protected FixedBladeModel(
        String name, int bladeLen, int bladeDepth, int handleLen, int handleDepth, float pivotRow, float bladeBaseRow, float bladeCenter, float handleAxis
    ) {
        super(name, 256, 256);
        this.bladeLen = bladeLen;
        this.bladeDepth = bladeDepth;
        this.handleLen = handleLen;
        this.handleDepth = handleDepth;
        this.blade = new SolidPlate(this.mask(bladeLen, bladeDepth, true), 2.0F, pivotRow - bladeBaseRow, bladeCenter, this::bladeHalf, 0, 0, 256);
        this.handle = new SolidPlate(this.mask(handleLen, handleDepth, false), 2.0F, pivotRow, handleAxis, this::handleHalf, bladeDepth * 2 + 2, 0, 256);
    }

    private boolean[][] mask(int len, int depth, boolean isBlade) {
        boolean[][] filled = new boolean[len * 2][depth * 2];

        for (int r = 0; r < len * 2; r++) {
            for (int c = 0; c < depth * 2; c++) {
                float y = (r + 0.5F) / 2.0F;
                float z = (c + 0.5F) / 2.0F;
                filled[r][c] = isBlade ? this.inBlade(y, z) : this.handlePixel(y, z, 0) >= 0;
            }
        }

        return filled;
    }

    protected abstract boolean inBlade(float f, float g);

    protected abstract float bladeHalf(float f, float g);

    protected abstract int bladePixel(float f, float g, int i);

    protected abstract int handlePixel(float f, float g, int i);

    protected abstract float handleHalf(float f, float g);

    @Override
    public float gripToPivot() {
        return 0.0F;
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, float size, float bite, float safe, int handleColor, int bladeColor) {
        Identifier texture = this.texture(handleColor, bladeColor);
        RenderType type = RenderTypes.entityCutout(texture);
        float scale = 0.1F * size / 16.0F;
        int bladeLight = this.bladeLight(light);
        pose.pushPose();
        pose.scale(scale, scale, scale);
        collector.submitCustomGeometry(pose, type, (p, out) -> this.handle.emit(p, out, light));
        collector.submitCustomGeometry(pose, type, (p, out) -> this.blade.emit(p, out, bladeLight));
        if (this.glows()) {
            collector.submitCustomGeometry(pose, glowType(texture), (p, out) -> this.blade.emit(p, out, 15728880, -9803158));
        }

        pose.popPose();
    }

    @Override
    protected void paint(NativeImage image, int handleColor, int bladeColor) {
        for (int r = 0; r < this.bladeLen * 2; r++) {
            for (int c = 0; c < this.bladeDepth * 2; c++) {
                float y = (r + 0.5F) / 2.0F;
                float z = (c + 0.5F) / 2.0F;
                if (this.inBlade(y, z)) {
                    this.set(image, c, r, this.finished(y * 0.1F, z * 0.1F, this.bladePixel(y, z, bladeColor), bladeColor));
                }
            }
        }

        int u = this.bladeDepth * 2 + 2;

        for (int r = 0; r < this.handleLen * 2; r++) {
            for (int c = 0; c < this.handleDepth * 2; c++) {
                int px = this.handlePixel((r + 0.5F) / 2.0F, (c + 0.5F) / 2.0F, handleColor);
                if (px >= 0) {
                    this.set(image, u + c, r, px);
                }
            }
        }
    }

    protected static float clamp01(float v) {
        return Math.max(0.0F, Math.min(1.0F, v));
    }

    protected static int brushed(float y, float z, int color) {
        return shade(color, 0.84F + 0.1F * (float)Math.sin(y * 0.9 + z * 0.2));
    }

    protected static float round(float across) {
        return 1.15F - 0.4F * across * across;
    }

    protected static int steel(float across) {
        return shade(mix(3816774, 10133674, 0.35F), round(across));
    }
}
