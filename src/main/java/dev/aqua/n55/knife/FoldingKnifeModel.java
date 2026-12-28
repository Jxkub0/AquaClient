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
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;

public final class FoldingKnifeModel extends KnifeModel {
    private static final int TEX = 128;
    private static final float MODEL_SCALE = 0.1F;
    private static final int RES = 2;
    private static final int BLADE_LEN = 48;
    private static final int BLADE_D = 15;
    private static final float BLADE_PIVOT_Y = 2.5F;
    private static final float BLADE_PIVOT_Z = 7.5F;
    private static final float BLADE_HALF = 1.7F;
    private static final float EDGE_HALF = 0.12F;
    private static final float GRIND = 7.0F;
    private static final int HANDLE_LEN = 54;
    private static final int HANDLE_D = 18;
    private static final float PIVOT_ROW = 48.5F;
    private static final float PIVOT_Z = (handleTop(48.5F) + handleBottom(48.5F)) / 2.0F;
    private static final float HANDLE_HALF = 3.4F;
    private static final int BLADE_U = 0;
    private static final int HANDLE_U = 32;
    private static final int STEEL = 11844292;
    private final SolidPlate blade = new SolidPlate(mask(48, 15, true), 2.0F, 2.5F, 7.5F, FoldingKnifeModel::bladeHalf, 0, 0, 128);
    private final SolidPlate handle = new SolidPlate(mask(54, 18, false), 2.0F, 48.5F, PIVOT_Z, FoldingKnifeModel::handleHalf, 32, 0, 128);

    public FoldingKnifeModel() {
        super("folding_knife", 128, 128);
    }

    private static boolean[][] mask(int len, int depth, boolean isBlade) {
        boolean[][] filled = new boolean[len * 2][depth * 2];

        for (int r = 0; r < len * 2; r++) {
            for (int c = 0; c < depth * 2; c++) {
                float y = (r + 0.5F) / 2.0F;
                float z = (c + 0.5F) / 2.0F;
                filled[r][c] = (isBlade ? bladePixel(y, z, 0) : handlePixel(y, z, 0)) >= 0;
            }
        }

        return filled;
    }

    @Override
    public float gripToPivot() {
        return 0.134375F;
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, float size, float bite, float safe, int handleColor, int bladeColor) {
        Identifier texture = this.texture(handleColor, bladeColor);
        RenderType type = RenderTypes.entityCutout(texture);
        float scale = 0.1F * size / 16.0F;
        pose.pushPose();
        pose.scale(scale, scale, scale);
        collector.submitCustomGeometry(pose, type, (p, out) -> this.handle.emit(p, out, light));
        pose.mulPose(new Matrix4f().rotation(Axis.XP.rotationDegrees(-bite)));
        int bladeLight = this.bladeLight(light);
        collector.submitCustomGeometry(pose, type, (p, out) -> this.blade.emit(p, out, bladeLight));
        if (this.glows()) {
            collector.submitCustomGeometry(pose, glowType(texture), (p, out) -> this.blade.emit(p, out, 15728880, -9803158));
        }

        pose.popPose();
    }

    @Override
    protected void paint(NativeImage image, int handleColor, int bladeColor) {
        for (int r = 0; r < 96; r++) {
            for (int c = 0; c < 30; c++) {
                float y = (r + 0.5F) / 2.0F;
                float z = (c + 0.5F) / 2.0F;
                int px = bladePixel(y, z, bladeColor);
                if (px >= 0) {
                    this.set(image, 0 + c, r, this.finished(y * 0.1F, z * 0.1F, px, bladeColor));
                }
            }
        }

        for (int r = 0; r < 108; r++) {
            for (int c = 0; c < 36; c++) {
                int px = handlePixel((r + 0.5F) / 2.0F, (c + 0.5F) / 2.0F, handleColor);
                if (px >= 0) {
                    this.set(image, 32 + c, r, px);
                }
            }
        }
    }

    private static float clamp01(float v) {
        return Math.max(0.0F, Math.min(1.0F, v));
    }

    private static float spine(float y) {
        return y <= 30.0F ? 14.0F : 14.0F - 9.0F * (float)Math.pow((y - 30.0F) / 17.0F, 1.6);
    }

    private static float edge(float y) {
        if (y < 6.0F) {
            return 1.0F + (6.0F - y) * 0.35F;
        } else {
            return y <= 28.0F ? 1.0F : 1.0F + 4.0F * (float)Math.pow((y - 28.0F) / 19.0F, 2.2);
        }
    }

    private static float bladeHalf(float y, float z) {
        float ground = clamp01((z - edge(y)) / 7.0F);
        ground = Math.max(ground, clamp01((7.0F - y) / 2.0F));
        float half = 0.12F + 1.58F * ground;
        half *= 1.0F - 0.4F * clamp01((y - 26.0F) / 22.0F);
        half -= 0.5F * clamp01((z - (spine(y) - 2.5F)) / 2.5F) * clamp01((y - 30.0F) / 6.0F);
        return Math.max(0.12F, half);
    }

    private static int bladePixel(float y, float z, int color) {
        float top = spine(y);
        float bottom = edge(y);
        if (!(z < bottom) && !(z > top)) {
            if (!(y < 4.0F) || !(z > top - (4.0F - y) * 0.8F) && !(z < bottom + (4.0F - y) * 0.5F)) {
                if (y >= 8.0F && y < 17.0F) {
                    float s = (y - 8.0F) % 3.0F / 3.0F;
                    if (z < bottom + 1.6F * (float)Math.sin(Math.PI * s)) {
                        return -1;
                    }
                }

                if (y < 6.0F) {
                    return shade(color, 0.72F);
                }

                double n = Math.sin(y * 0.42 + z * 0.7 + 2.2 * Math.sin(y * 0.15 - z * 0.31) + 1.3 * Math.sin(z * 0.5 + y * 0.07));
                int px = mix(shade(color, 0.5F), mix(color, 16777215, 0.25F), (float)(0.5 + 0.5 * n));
                if (z < bottom + 1.2F) {
                    px = mix(px, 16777215, 0.5F);
                } else if (z < bottom + 7.0F) {
                    px = mix(px, 16777215, 0.08F);
                }

                if (z > top - 0.6F) {
                    px = shade(px, 0.8F);
                } else if (y > 30.0F && z > top - 2.5F) {
                    px = mix(px, 16777215, 0.3F);
                }

                if (y > 6.0F && y < 11.0F && z > top - 1.0F && (int)(y * 2.0F) % 2 == 0) {
                    px = shade(px, 0.55F);
                }

                return px;
            } else {
                return -1;
            }
        } else {
            return -1;
        }
    }

    private static float handleTop(float row) {
        float t = 1.0F - row / 53.0F;
        float top = 16.0F - 2.5F * t * t;
        if (row < 5.0F) {
            top -= (5.0F - row) * 0.8F;
        }

        if (row > 50.0F) {
            top -= (row - 50.0F) * 1.2F;
        }

        return top;
    }

    private static float handleBottom(float row) {
        float t = 1.0F - row / 53.0F;
        float bottom = 1.5F + 2.5F * (float)Math.pow(t, 1.5);
        bottom -= 1.5F * (float)Math.exp(-Math.pow((row - 47.0F) / 3.0, 2.0));
        bottom += 1.5F * (float)Math.exp(-Math.pow((row - 40.0F) / 3.0, 2.0));
        if (row < 5.0F) {
            bottom += (5.0F - row) * 0.6F;
        }

        return Math.max(0.0F, bottom);
    }

    private static boolean inGrip(float row, float z) {
        return row >= 7.0F && row <= 37.0F && z >= handleBottom(row) + 2.0F && z <= handleTop(row) - 2.0F;
    }

    private static float handleHalf(float row, float z) {
        float top = handleTop(row);
        float bottom = handleBottom(row);
        float across = Math.abs(z - (top + bottom) / 2.0F) / ((top - bottom) / 2.0F + 0.5F);
        float edges = across < 0.55F ? 1.0F : (float)Math.sqrt(Math.max(0.0, 1.0 - Math.pow((across - 0.55F) / 0.45F, 2.0)));
        float fromEnd = Math.min(row, 54.0F - row);
        float ends = fromEnd > 3.0F ? 1.0F : (float)Math.sqrt(Math.max(0.0, 1.0 - Math.pow((3.0F - fromEnd) / 3.5F, 2.0)));
        float half = 3.4F * Math.max(0.4F, Math.min(edges, ends));
        if (inGrip(row, z)) {
            half += 0.25F;
        }

        float dr = row - 48.5F;
        float dz = z - PIVOT_Z;
        float screw = (float)Math.sqrt(dr * dr + dz * dz);
        if (screw < 2.6F) {
            half += 0.45F * (1.0F - screw / 2.6F * (screw / 2.6F));
        }

        return half;
    }

    private static int handlePixel(float row, float z, int gripColor) {
        float top = handleTop(row);
        float bottom = handleBottom(row);
        if (!(z < bottom) && !(z > top)) {
            float lr = row - 3.5F;
            float lz = z - (top + bottom) / 2.0F;
            if (lr * lr + lz * lz < 1.3F) {
                return -1;
            }

            boolean outline = z < bottom + 1.0F || z > top - 1.0F || row < 1.0F;
            if (row >= 40.0F) {
                float dr = row - 48.5F;
                float dz = z - PIVOT_Z;
                float screw = (float)Math.sqrt(dr * dr + dz * dz);
                if (screw < 0.8F) {
                    return 3817029;
                }

                if (screw < 1.6F) {
                    return 15133424;
                }

                if (screw < 2.4F) {
                    return 10133674;
                }

                if (screw < 2.9F) {
                    return 5133148;
                }

                int px = shade(11844292, 0.8F + 0.3F * (z - bottom) / Math.max(1.0F, top - bottom));
                return outline ? shade(px, 0.7F) : px;
            } else if (!inGrip(row, z)) {
                int px = shade(11844292, 0.75F + 0.2F * (z - bottom) / Math.max(1.0F, top - bottom));
                if (lr * lr + lz * lz < 3.2F) {
                    px = shade(px, 0.7F);
                }

                return outline ? shade(px, 0.65F) : px;
            } else {
                boolean ridge = (int)Math.floor(row + z) % 2 == 0 ^ (int)Math.floor(row - z + 60.0F) % 2 == 0;
                return shade(gripColor, ridge ? 1.3F : 0.9F);
            }
        } else {
            return -1;
        }
    }
}
