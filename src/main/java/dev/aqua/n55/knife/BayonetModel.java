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

public final class BayonetModel extends KnifeModel {
    private static final int TEX = 256;
    private static final float MODEL_SCALE = 0.1F;
    private static final int RES = 2;
    private static final int BLADE_LEN = 62;
    private static final int BLADE_D = 15;
    private static final float CLIP_START = 38.0F;
    private static final float BELLY_START = 44.0F;
    private static final float SAW_START = 10.0F;
    private static final float SAW_END = 34.0F;
    private static final float SAW_PITCH = 2.4F;
    private static final float SAW_DEPTH = 1.6F;
    private static final float HOLE_Y = 42.0F;
    private static final float HOLE_Z = 9.5F;
    private static final float HOLE_R = 1.0F;
    private static final float FULLER_START = 5.0F;
    private static final float FULLER_END = 34.0F;
    private static final float FULLER_LOW = 7.5F;
    private static final float FULLER_HIGH = 10.0F;
    private static final float BLADE_HALF = 1.6F;
    private static final float EDGE_HALF = 0.12F;
    private static final float GRIND = 6.0F;
    private static final int HANDLE_LEN = 52;
    private static final int HANDLE_D = 30;
    private static final float AXIS = 14.0F;
    private static final float POMMEL_END = 7.0F;
    private static final float GRIP_END = 46.0F;
    private static final float GUARD_END = 49.5F;
    private static final float RIB_PITCH = 5.5F;
    private static final float GRIP_HALF = 4.2F;
    private static final float POMMEL_HALF = 3.6F;
    private static final float GUARD_HALF = 1.4F;
    private static final float BLADE_BASE_ROW = 50.0F;
    private static final float PIVOT_ROW = 26.0F;
    private static final int STEEL_DARK = 3816774;
    private final SolidPlate blade = new SolidPlate(mask(62, 15, true), 2.0F, -24.0F, (spine(0.0F) + edge(0.0F)) / 2.0F, BayonetModel::bladeHalf, 0, 0, 256);
    private final SolidPlate handle = new SolidPlate(mask(52, 30, false), 2.0F, 26.0F, 14.0F, BayonetModel::handleHalf, 32, 0, 256);

    public BayonetModel() {
        super("bayonet", 256, 256);
    }

    private static boolean[][] mask(int len, int depth, boolean isBlade) {
        boolean[][] filled = new boolean[len * 2][depth * 2];

        for (int r = 0; r < len * 2; r++) {
            for (int c = 0; c < depth * 2; c++) {
                float y = (r + 0.5F) / 2.0F;
                float z = (c + 0.5F) / 2.0F;
                filled[r][c] = isBlade ? inBlade(y, z) : handlePixel(y, z, 0) >= 0;
            }
        }

        return filled;
    }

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
        for (int r = 0; r < 124; r++) {
            for (int c = 0; c < 30; c++) {
                float y = (r + 0.5F) / 2.0F;
                float z = (c + 0.5F) / 2.0F;
                if (inBlade(y, z)) {
                    this.set(image, c, r, this.finished(y * 0.1F, z * 0.1F, bladePixel(y, z, bladeColor), bladeColor));
                }
            }
        }

        int u = 32;

        for (int r = 0; r < 104; r++) {
            for (int c = 0; c < 60; c++) {
                int px = handlePixel((r + 0.5F) / 2.0F, (c + 0.5F) / 2.0F, handleColor);
                if (px >= 0) {
                    this.set(image, u + c, r, px);
                }
            }
        }
    }

    private static float clamp01(float v) {
        return Math.max(0.0F, Math.min(1.0F, v));
    }

    private static float spine(float y) {
        return y <= 38.0F ? 14.0F : 14.0F - 11.0F * (float)Math.pow((y - 38.0F) / 24.0F, 1.2);
    }

    private static float edge(float y) {
        return y <= 44.0F ? 1.5F : 1.5F + 1.5F * (float)Math.pow((y - 44.0F) / 18.0F, 2.2);
    }

    private static boolean inSaw(float y) {
        return y >= 10.0F && y <= 34.0F;
    }

    private static boolean inFuller(float y, float z) {
        return y >= 5.0F && y <= 34.0F && z >= 7.5F && z <= 10.0F;
    }

    private static boolean inBlade(float y, float z) {
        float top = spine(y);
        if (!(z < edge(y)) && !(z > top)) {
            if (inSaw(y) && z > top - 1.6F * ((y - 10.0F) / 2.4F % 1.0F)) {
                return false;
            }

            float dy = y - 42.0F;
            float dz = z - 9.5F;
            return dy * dy + dz * dz >= 1.0F;
        } else {
            return false;
        }
    }

    private static float bladeHalf(float y, float z) {
        float ground = Math.max(clamp01((z - edge(y)) / 6.0F), clamp01((5.0F - y) / 2.0F));
        float half = 0.12F + 1.48F * ground;
        half *= 1.0F - 0.4F * clamp01((y - 36.0F) / 26.0F);
        if (inFuller(y, z)) {
            half -= 0.35F;
        }

        half -= 0.5F * clamp01((z - (spine(y) - 2.5F)) / 2.5F) * clamp01((y - 38.0F) / 6.0F);
        return Math.max(0.12F, half);
    }

    private static int bladePixel(float y, float z, int color) {
        float top = spine(y);
        float bottom = edge(y);
        int px = shade(color, 0.84F + 0.1F * (float)Math.sin(y * 0.9 + z * 0.2));
        if (z < bottom + 1.2F) {
            px = mix(px, 16777215, 0.5F);
        } else if (z < bottom + 6.0F) {
            px = mix(px, 16777215, 0.08F);
        }

        if (inFuller(y, z)) {
            px = shade(px, 0.78F);
        }

        if (inSaw(y) && z > top - 1.6F - 0.6F) {
            px = shade(px, 0.7F);
        } else if (z > top - 0.6F) {
            px = shade(px, 0.8F);
        } else if (y > 38.0F && z > top - 2.5F) {
            px = mix(px, 16777215, 0.25F);
        }

        float dy = y - 42.0F;
        float dz = z - 9.5F;
        if (dy * dy + dz * dz < 2.5600002F) {
            px = shade(px, 0.7F);
        }

        if (y < 4.0F) {
            px = shade(px, 0.72F);
        }

        return px;
    }

    private static float width(float y) {
        if (y < 7.0F) {
            return y < 1.5F ? 3.5F + y : 5.0F;
        } else if (y < 46.0F) {
            float w = 5.0F + 0.8F * (y - 7.0F) / 39.0F;
            return (y - 7.0F) % 5.5F < 1.0F ? w - 0.6F : w;
        } else {
            return y < 49.5F ? 12.0F : 5.5F;
        }
    }

    private static boolean inLug(float y, float z) {
        return y >= 1.0F && y <= 5.0F && z > 19.0F && z <= 21.5F;
    }

    private static float handleHalf(float y, float z) {
        float across = Math.abs(z - 14.0F) / (width(y) + 0.5F);
        float round = (float)Math.sqrt(Math.max(0.25F, 1.0F - across * across));
        if (y < 7.0F) {
            return inLug(y, z) ? 1.4F : 3.6F * round;
        } else if (y < 46.0F) {
            return 4.2F * round;
        } else {
            return y < 49.5F ? 1.4F : 3.8F * round;
        }
    }

    private static int handlePixel(float y, float z, int gripColor) {
        if (!(y < 0.0F) && !(y > 52.0F)) {
            float w = width(y);
            boolean lug = inLug(y, z);
            if (Math.abs(z - 14.0F) > w && !lug) {
                return -1;
            }

            float across = Math.abs(z - 14.0F) / w;
            float round = 1.15F - 0.4F * across * across;
            if (y >= 7.0F && y < 46.0F) {
                boolean ring = (y - 7.0F) % 5.5F < 1.0F;
                return shade(gripColor, round * (ring ? 0.7F : 1.0F));
            }

            if (lug) {
                return shade(3816774, 0.8F);
            }

            int steel = mix(3816774, 10133674, 0.35F);
            return y >= 46.0F && y < 49.5F ? shade(steel, across > 0.9F ? 0.75F : 1.0F) : shade(steel, round);
        } else {
            return -1;
        }
    }
}
