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


public final class StilettoModel extends FixedBladeModel {
    private static final int BLADE_LEN = 84;
    private static final int BLADE_D = 12;
    private static final float MID = 6.0F;
    private static final int HANDLE_LEN = 50;
    private static final int HANDLE_D = 20;
    private static final float AXIS = 10.0F;

    public StilettoModel() {
        super("stiletto", 84, 12, 50, 20, 24.0F, 49.5F, 6.0F, 10.0F);
    }

    private static float halfWidth(float y) {
        return y < 4.0F ? 3.2F : 4.2F * (1.0F - (float)Math.pow(clamp01(y / 84.0F), 2.2)) + 0.15F;
    }

    @Override
    protected boolean inBlade(float y, float z) {
        return Math.abs(z - 6.0F) <= halfWidth(y);
    }

    @Override
    protected float bladeHalf(float y, float z) {
        float t = clamp01(Math.abs(z - 6.0F) / halfWidth(y));
        return Math.max(0.1F, (0.1F + 1.2F * (1.0F - t)) * (1.0F - 0.4F * y / 84.0F));
    }

    @Override
    protected int bladePixel(float y, float z, int color) {
        float off = Math.abs(z - 6.0F);
        float hw = halfWidth(y);
        int px = brushed(y, z, color);
        if (off < 0.5F) {
            px = mix(px, 16777215, 0.35F);
        } else if (off > hw - 0.8F) {
            px = mix(px, 16777215, 0.45F);
        }

        if (z < 6.0F) {
            px = shade(px, 0.9F);
        }

        if (y < 4.0F) {
            px = shade(px, 0.75F);
        }

        return px;
    }

    private static float width(float y) {
        if (y < 5.0F) {
            return 3.8F;
        } else if (y < 42.0F) {
            return 3.4F;
        } else {
            return y < 47.0F ? 4.2F : 7.0F;
        }
    }

    @Override
    protected int handlePixel(float y, float z, int grip) {
        if (!(y < 0.0F) && !(y > 50.0F)) {
            float w = width(y);
            float dz = Math.abs(z - 10.0F);
            if (dz > w) {
                return -1;
            } else {
                float across = dz / w;
                if (y >= 5.0F && y < 42.0F) {
                    float stripe = 0.92F + 0.12F * (float)Math.sin(z * 2.4);
                    return shade(grip, round(across) * stripe);
                } else {
                    return steel(across);
                }
            }
        } else {
            return -1;
        }
    }

    @Override
    protected float handleHalf(float y, float z) {
        float across = Math.abs(z - 10.0F) / (width(y) + 0.3F);
        float r = (float)Math.sqrt(Math.max(0.25F, 1.0F - across * across));
        if (y >= 47.0F) {
            return 1.1F;
        } else if (y >= 42.0F) {
            return 2.6F * r;
        } else {
            return y < 5.0F ? 2.4F * r : 2.2F * r;
        }
    }
}
