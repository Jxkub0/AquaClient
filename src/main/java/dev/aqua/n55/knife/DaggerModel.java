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


public final class DaggerModel extends FixedBladeModel {
    private static final int BLADE_LEN = 66;
    private static final int BLADE_D = 16;
    private static final float MID = 8.0F;
    private static final int HANDLE_LEN = 50;
    private static final int HANDLE_D = 30;
    private static final float AXIS = 15.0F;
    private static final float BALL_Y = 4.5F;
    private static final float BALL_R = 4.5F;
    private static final float GRIP_START = 8.0F;
    private static final float GUARD_START = 44.0F;

    public DaggerModel() {
        super("dagger", 66, 16, 50, 30, 26.0F, 48.5F, 8.0F, 15.0F);
    }

    private static float halfWidth(float y) {
        float t = clamp01(y / 66.0F);
        return 5.6F * (1.0F - (float)Math.pow(t, 1.7)) + 2.0F * t * (1.0F - t) + 0.1F;
    }

    private static boolean inFuller(float y, float z) {
        return y > 3.0F && y < 40.0F && Math.abs(z - 8.0F) < 0.9F;
    }

    @Override
    protected boolean inBlade(float y, float z) {
        return Math.abs(z - 8.0F) <= halfWidth(y);
    }

    @Override
    protected float bladeHalf(float y, float z) {
        float t = clamp01(Math.abs(z - 8.0F) / halfWidth(y));
        float half = (0.1F + 1.25F * (1.0F - t)) * (1.0F - 0.35F * y / 66.0F);
        if (inFuller(y, z)) {
            half -= 0.35F;
        }

        return Math.max(0.1F, half);
    }

    @Override
    protected int bladePixel(float y, float z, int color) {
        float off = Math.abs(z - 8.0F);
        float hw = halfWidth(y);
        int px = brushed(y, z, color);
        if (off > hw - 1.1F) {
            px = mix(px, 16777215, 0.45F);
        }

        if (inFuller(y, z)) {
            px = shade(px, 0.72F);
        }

        if (z < 8.0F) {
            px = shade(px, 0.92F);
        }

        if (y < 3.0F) {
            px = shade(px, 0.75F);
        }

        return px;
    }

    @Override
    protected int handlePixel(float y, float z, int grip) {
        if (!(y < 0.0F) && !(y > 50.0F)) {
            float dz = Math.abs(z - 15.0F);
            float by = y - 4.5F;
            if (y < 9.0F && by * by + dz * dz <= 20.25F) {
                return steel((float)Math.sqrt(by * by + dz * dz) / 4.5F);
            }

            if (y < 8.0F) {
                return -1;
            }

            if (!(y < 44.0F)) {
                float guardW = 14.0F - 2.0F * Math.abs(y - 46.5F) / 2.5F;
                return dz <= guardW ? steel(dz / 14.0F) : -1;
            }

            if (dz > 4.0F) {
                return -1;
            }

            float wrap = ((y * 0.9F + (z - 15.0F) * 0.6F) % 3.0F + 3.0F) % 3.0F;
            return shade(grip, round(dz / 4.0F) * (wrap < 1.4F ? 1.0F : 0.8F));
        } else {
            return -1;
        }
    }

    @Override
    protected float handleHalf(float y, float z) {
        float dz = Math.abs(z - 15.0F);
        if (y < 9.0F) {
            float by = y - 4.5F;
            return Math.max(0.6F, (float)Math.sqrt(Math.max(0.0F, 20.25F - by * by - dz * dz)));
        } else {
            return y < 44.0F ? 3.0F * (float)Math.sqrt(Math.max(0.25F, 1.0F - dz / 4.5F * (dz / 4.5F))) : 1.4F;
        }
    }
}
