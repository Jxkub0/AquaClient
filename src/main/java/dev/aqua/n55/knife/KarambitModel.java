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


public final class KarambitModel extends FixedBladeModel {
    private static final int BLADE_LEN = 48;
    private static final int BLADE_D = 26;
    private static final int HANDLE_LEN = 46;
    private static final int HANDLE_D = 30;
    private static final float AXIS = 15.0F;
    private static final float RING_Y = 7.0F;
    private static final float RING_OUT = 7.0F;
    private static final float RING_IN = 4.3F;
    private static final float GRIP_START = 11.0F;
    private static final float GUARD_START = 43.0F;

    public KarambitModel() {
        super("karambit", 48, 26, 46, 30, 27.0F, 45.0F, center(0.0F), 15.0F);
    }

    private static float center(float y) {
        float t = y / 48.0F;
        return 18.0F - 13.0F * t * t;
    }

    private static float width(float y) {
        return 8.5F * (1.0F - (float)Math.pow(clamp01(y / 48.0F), 1.4)) + 0.6F;
    }

    private static float edge(float y) {
        return center(y) - width(y) / 2.0F;
    }

    private static float spine(float y) {
        return center(y) + width(y) / 2.0F;
    }

    @Override
    protected boolean inBlade(float y, float z) {
        return z >= edge(y) && z <= spine(y);
    }

    @Override
    protected float bladeHalf(float y, float z) {
        float ground = clamp01((z - edge(y)) / (width(y) * 0.55F));
        float half = (0.12F + 1.3F * ground) * (1.0F - 0.5F * clamp01((y - 30.0F) / 18.0F));
        return Math.max(0.12F, half);
    }

    @Override
    protected int bladePixel(float y, float z, int color) {
        float e = edge(y);
        float s = spine(y);
        float w = width(y);
        int px = brushed(y, z, color);
        if (z < e + 1.0F) {
            px = mix(px, 16777215, 0.5F);
        } else if (z < e + w * 0.55F) {
            px = mix(px, 16777215, 0.08F);
        }

        if (z > s - 0.7F) {
            px = shade(px, 0.78F);
        }

        if (y > 2.0F && y < 12.0F && z > s - 1.2F && y % 2.0F < 1.0F) {
            px = shade(px, 0.65F);
        }

        if (y < 3.0F) {
            px = shade(px, 0.72F);
        }

        return px;
    }

    private static float ringDistance(float y, float z) {
        float dy = y - 7.0F;
        float dz = z - 15.0F;
        return (float)Math.sqrt(dy * dy + dz * dz);
    }

    private static float gripLow(float y) {
        return 4.6F - 0.9F * (float)Math.max(0.0, Math.sin((y - 11.0F) * 0.6));
    }

    @Override
    protected int handlePixel(float y, float z, int grip) {
        if (!(y < 0.0F) && !(y > 46.0F)) {
            float d = ringDistance(y, z);
            float dz = z - 15.0F;
            if (d <= 7.0F && d >= 4.3F) {
                return steel(Math.abs(d - 5.65F) / 1.3499999F);
            }

            if (y < 11.0F) {
                return -1;
            }

            if (!(y < 43.0F)) {
                return Math.abs(dz) <= 5.6F ? steel(Math.abs(dz) / 5.6F) : -1;
            }

            if (!(dz < -gripLow(y)) && !(dz > 4.8F)) {
                float across = Math.abs(dz) / 4.8F;
                int px = shade(grip, round(across));
                if ((y + z) % 3.0F < 0.6F) {
                    px = shade(px, 0.85F);
                }

                return px;
            } else {
                return -1;
            }
        } else {
            return -1;
        }
    }

    @Override
    protected float handleHalf(float y, float z) {
        float d = ringDistance(y, z);
        if (d <= 7.0F && d >= 4.3F && y < 14.0F) {
            return 1.3F;
        }

        if (y >= 43.0F) {
            return 1.6F;
        }

        float across = Math.abs(z - 15.0F) / 5.2F;
        return 3.4F * (float)Math.sqrt(Math.max(0.25F, 1.0F - across * across));
    }
}
