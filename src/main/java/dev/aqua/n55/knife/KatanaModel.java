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

public final class KatanaModel extends KnifeModel {
    private static final int TEX = 512;
    private static final float MODEL_SCALE = 0.1F;
    private static final int RES = 2;
    private static final int LEN = 198;
    private static final int DEPTH = 46;
    private static final int SAYA_U = 92;
    private static final float CAP_END = 3.0F;
    private static final float HANDLE_END = 46.0F;
    private static final float COLLAR_END = 48.0F;
    private static final float GUARD_END = 51.0F;
    private static final float HABAKI_END = 55.0F;
    private static final float TIP = 190.0F;
    private static final float KISSAKI = 176.0F;
    private static final float SAYA_START = 51.0F;
    private static final float SAYA_END = 197.0F;
    private static final float SAYA_CAP = 193.0F;
    private static final float Z0 = 19.0F;
    private static final float MID = 95.0F;
    private static final float RADIUS = 600.0F;
    private static final float HANDLE_W = 4.6F;
    private static final float HANDLE_HALF = 3.6F;
    private static final float GUARD_W = 12.0F;
    private static final float GUARD_HALF = 8.5F;
    private static final float HABAKI_W = 4.4F;
    private static final float HABAKI_HALF = 2.1F;
    private static final float BLADE_HALF = 1.35F;
    private static final float EDGE_HALF = 0.15F;
    private static final float SAYA_W = 5.6F;
    private static final float SAYA_HALF = 3.0F;
    public static final float PIVOT_Y = 24.5F;
    private static final float PIVOT_Z = center(24.5F);
    private static final int IRON = 3025706;
    private static final int GOLD = 13214283;
    private static final int RAYSKIN = 15261900;
    private static final int LACQUER = 1709078;
    private final SolidPlate blade = new SolidPlate(mask(0), 2.0F, 24.5F, PIVOT_Z, KatanaModel::swordHalf, 0, 0, 512);
    private final SolidPlate hilt = new SolidPlate(mask(1), 2.0F, 24.5F, PIVOT_Z, KatanaModel::swordHalf, 0, 0, 512);
    private final SolidPlate saya = new SolidPlate(mask(2), 2.0F, 24.5F, PIVOT_Z, KatanaModel::sayaHalf, 92, 0, 512);

    public KatanaModel() {
        super("katana", 512, 512);
    }

    private static boolean[][] mask(int which) {
        boolean[][] filled = new boolean[396][92];

        for (int r = 0; r < 396; r++) {
            for (int c = 0; c < 92; c++) {
                float y = (r + 0.5F) / 2.0F;
                float z = (c + 0.5F) / 2.0F;

                filled[r][c] = switch (which) {
                    case 0 -> isBlade(y, z);
                    case 1 -> isHilt(y, z);
                    default -> isSaya(y, z);
                };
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
        collector.submitCustomGeometry(pose, type, (p, out) -> this.hilt.emit(p, out, light));
        collector.submitCustomGeometry(pose, type, (p, out) -> this.blade.emit(p, out, bladeLight));
        if (this.glows()) {
            collector.submitCustomGeometry(pose, glowType(texture), (p, out) -> this.blade.emit(p, out, 15728880, -9803158));
        }

        pose.popPose();
    }

    public void submitWorn(PoseStack pose, SubmitNodeCollector collector, int light, float size, boolean sheathed, int handleColor, int bladeColor) {
        RenderType type = RenderTypes.entityCutout(this.texture(handleColor, bladeColor));
        float scale = 0.1F * size / 16.0F;
        pose.pushPose();
        pose.scale(scale, scale, scale);
        collector.submitCustomGeometry(pose, type, (p, out) -> this.saya.emit(p, out, light));
        if (sheathed) {
            collector.submitCustomGeometry(pose, type, (p, out) -> this.hilt.emit(p, out, light));
        }

        pose.popPose();
    }

    public static float mouthFromPivot() {
        return 0.165625F;
    }

    @Override
    protected void paint(NativeImage image, int handleColor, int bladeColor) {
        for (int r = 0; r < 396; r++) {
            for (int c = 0; c < 92; c++) {
                float y = (r + 0.5F) / 2.0F;
                float z = (c + 0.5F) / 2.0F;
                if (isBlade(y, z)) {
                    this.set(image, c, r, this.finished(y * 0.1F, z * 0.1F, bladePixel(y, z, bladeColor), bladeColor));
                } else if (isHilt(y, z)) {
                    this.set(image, c, r, hiltPixel(y, z, handleColor));
                }

                if (isSaya(y, z)) {
                    this.set(image, 92 + c, r, sayaPixel(y, z, handleColor));
                }
            }
        }
    }

    private static float center(float y) {
        return 19.0F + (y - 95.0F) * (y - 95.0F) / 1200.0F;
    }

    private static float bladeW(float y) {
        return 4.4F - 0.8F * (y - 55.0F) / 135.0F;
    }

    private static float spine(float y) {
        return center(y) + bladeW(y);
    }

    private static float edge(float y) {
        if (y < 176.0F) {
            return center(y) - bladeW(y);
        }

        float t = (y - 176.0F) / 14.0F;
        return spine(y) - 2.0F * bladeW(y) * (float)Math.sqrt(Math.max(0.0F, 1.0F - t * t));
    }

    private static boolean isBlade(float y, float z) {
        return y >= 55.0F && y <= 190.0F && z >= edge(y) && z <= spine(y);
    }

    private static float hiltW(float y) {
        if (y < 3.0F) {
            return 4.95F;
        } else if (y < 46.0F) {
            return 4.6F + 0.45F * (float)Math.sin(Math.PI * (y - 3.0F) / 43.0);
        } else if (y < 48.0F) {
            return 5.1F;
        } else {
            return y < 51.0F ? 12.0F : 4.4F;
        }
    }

    private static boolean isHilt(float y, float z) {
        return y >= 0.0F && y < 55.0F && Math.abs(z - center(y)) <= hiltW(y);
    }

    private static boolean isSaya(float y, float z) {
        if (!(y < 51.0F) && !(y > 197.0F)) {
            float w = 5.6F;
            if (y > 195.0F) {
                w *= (float)Math.sqrt(Math.max(0.0, 1.0 - Math.pow((y - 195.0F) / 2.0F, 2.0)));
            }

            return Math.abs(z - (center(y) + 0.7F)) <= w;
        } else {
            return false;
        }
    }

    private static float swordHalf(float y, float z) {
        if (y < 55.0F) {
            if (y >= 48.0F && y < 51.0F) {
                return 2.125F;
            }

            if (y >= 51.0F) {
                return 2.1F;
            }

            float across = Math.min(1.0F, Math.abs(z - center(y)) / (hiltW(y) + 0.5F));
            return 3.6F * (float)Math.sqrt(Math.max(0.25F, 1.0F - across * across));
        } else {
            float across = clamp01((z - edge(y)) / Math.max(0.5F, spine(y) - edge(y)));
            float half = 0.15F + 1.2F * clamp01(across / 0.7F);
            return Math.max(0.15F, half * (1.0F - 0.35F * clamp01((y - 176.0F) / 14.0F)));
        }
    }

    private static float sayaHalf(float y, float z) {
        float across = Math.min(1.0F, Math.abs(z - (center(y) + 0.7F)) / 6.2F);
        return 3.0F * (float)Math.sqrt(Math.max(0.3F, 1.0F - across * across));
    }

    private static float clamp01(float v) {
        return Math.max(0.0F, Math.min(1.0F, v));
    }

    private static int bladePixel(float y, float z, int color) {
        float across = clamp01((z - edge(y)) / Math.max(0.5F, spine(y) - edge(y)));
        float hamon = 0.32F + 0.07F * (float)Math.sin(y * 0.35F) + 0.03F * (float)Math.sin(y * 1.3F);
        double sheen = 0.5 + 0.5 * Math.sin(y * 0.06 + across * 1.8);
        int px = mix(shade(color, 0.7F), mix(color, 16777215, 0.45F), (float)sheen);
        if (across < hamon) {
            px = mix(px, 16054010, 0.55F + 0.2F * (hamon - across) / hamon);
        } else if (across < hamon + 0.04F) {
            px = mix(px, 16777215, 0.35F);
        }

        if (across > 0.9F) {
            px = shade(px, 0.68F);
        }

        return px;
    }

    private static int hiltPixel(float y, float z, int wrapColor) {
        float c = center(y);
        float w = hiltW(y);
        float v = (z - c) / w;
        if (y < 3.0F) {
            return shade(mix(3025706, 13214283, Math.abs(v) > 0.8F ? 0.7F : 0.15F), 1.1F - 0.3F * Math.abs(v));
        }

        if (y < 46.0F) {
            float my = y - 30.0F;
            float mz = z - c;
            if (my * my / 9.0F + mz * mz / 4.5F < 1.0F) {
                return shade(13214283, 1.1F - 0.15F * Math.abs(mz));
            }

            float u = (y - 3.0F) % 6.0F / 6.0F;
            boolean diamond = Math.abs(u - 0.5F) * 2.0F + Math.abs(v) < 0.78F;
            if (diamond) {
                return shade(15261900, 1.0F - 0.15F * Math.abs(v));
            }

            boolean seam = Math.abs(Math.abs(u - 0.5F) * 2.0F + Math.abs(v) - 0.85F) < 0.08F;
            return shade(wrapColor, (seam ? 0.65F : 1.0F) * (1.05F - 0.25F * Math.abs(v)));
        } else if (y < 48.0F) {
            return shade(3025706, 1.2F);
        } else if (y < 51.0F) {
            return Math.abs(v) > 0.9F ? 13214283 : shade(3025706, 1.0F + 0.15F * (float)Math.sin(z * 2.0F));
        } else {
            return shade(13214283, 1.2F - 0.4F * Math.abs(v));
        }
    }

    private static int sayaPixel(float y, float z, int color) {
        float v = (z - (center(y) + 0.7F)) / 5.6F;
        if (y < 54.0F) {
            return shade(14208960, 1.05F - 0.2F * Math.abs(v));
        } else if (y > 193.0F) {
            return shade(3025706, 1.25F - 0.4F * Math.abs(v));
        } else if (y > 62.0F && y < 72.0F) {
            float u = (y - 62.0F) % 5.0F / 5.0F;
            return Math.abs(u - 0.5F) * 2.0F + Math.abs(v) < 0.8F ? 11019310 : 7214107;
        } else {
            int base = mix(1709078, color, 0.35F);
            float gloss = (float)Math.exp(-Math.pow((v - 0.35F) / 0.18F, 2.0));
            return mix(base, 16777215, 0.28F * gloss);
        }
    }
}
