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


public final class BowieModel extends FixedBladeModel {
    private static final int BLADE_LEN = 72;
    private static final int BLADE_D = 18;
    private static final float CLIP_START = 44.0F;
    private static final float BELLY_START = 38.0F;
    private static final int HANDLE_LEN = 54;
    private static final int HANDLE_D = 32;
    private static final float AXIS = 15.0F;
    private static final float POMMEL_END = 6.0F;
    private static final float GRIP_END = 46.0F;
    private static final float GUARD_END = 50.0F;

    public BowieModel() {
        super("bowie", 72, 18, 54, 32, 26.0F, 53.0F, (spine(0.0F) + edge(0.0F)) / 2.0F, 15.0F);
    }

    private static float spine(float y) {
        return y <= 44.0F ? 17.0F : 17.0F - 10.0F * (float)Math.pow((y - 44.0F) / 28.0F, 0.7);
    }

    private static float edge(float y) {
        return y <= 38.0F ? 1.5F : 1.5F + 5.5F * (float)Math.pow((y - 38.0F) / 34.0F, 2.2);
    }

    private static boolean inFuller(float y, float z) {
        return y > 6.0F && y < 34.0F && z > 10.0F && z < 12.0F;
    }

    @Override
    protected boolean inBlade(float y, float z) {
        return z >= edge(y) && z <= spine(y);
    }

    @Override
    protected float bladeHalf(float y, float z) {
        float ground = Math.max(clamp01((z - edge(y)) / 7.0F), clamp01((4.0F - y) / 2.0F));
        float half = 0.12F + 1.58F * ground;
        half -= 0.6F * clamp01((z - (spine(y) - 3.0F)) / 3.0F) * clamp01((y - 44.0F) / 6.0F);
        half *= 1.0F - 0.35F * clamp01((y - 40.0F) / 32.0F);
        if (inFuller(y, z)) {
            half -= 0.35F;
        }

        return Math.max(0.12F, half);
    }

    @Override
    protected int bladePixel(float y, float z, int color) {
        float top = spine(y);
        float bottom = edge(y);
        int px = brushed(y, z, color);
        if (z < bottom + 1.2F) {
            px = mix(px, 16777215, 0.5F);
        } else if (z < bottom + 7.0F) {
            px = mix(px, 16777215, 0.08F);
        }

        if (inFuller(y, z)) {
            px = shade(px, 0.78F);
        }

        if (z > top - 0.6F) {
            px = shade(px, 0.8F);
        } else if (y > 44.0F && z > top - 3.0F) {
            px = mix(px, 16777215, 0.25F);
        }

        if (y < 4.0F) {
            px = shade(px, 0.72F);
        }

        return px;
    }

    private static float width(float y) {
        if (y < 6.0F) {
            return y < 1.5F ? 4.5F + y : 6.0F;
        } else if (y < 46.0F) {
            return 5.4F + 0.5F * (float)Math.sin(Math.PI * (y - 6.0F) / 40.0);
        } else {
            return y < 50.0F ? 14.0F : 5.2F;
        }
    }

    @Override
    protected int handlePixel(float y, float z, int grip) {
        if (!(y < 0.0F) && !(y > 54.0F)) {
            float w = width(y);
            float dz = Math.abs(z - 15.0F);
            if (dz > w) {
                return -1;
            } else {
                float across = dz / w;
                if (y >= 6.0F && y < 46.0F) {
                    float ring = (y - 6.0F) % 2.5F;
                    return shade(grip, round(across) * (ring < 0.35F ? 0.7F : (ring < 1.4F ? 1.0F : 0.9F)));
                } else {
                    return y >= 46.0F && y < 50.0F ? shade(steel(0.0F), across > 0.92F ? 0.75F : 1.0F) : steel(across);
                }
            }
        } else {
            return -1;
        }
    }

    @Override
    protected float handleHalf(float y, float z) {
        float across = Math.abs(z - 15.0F) / (width(y) + 0.5F);
        float r = (float)Math.sqrt(Math.max(0.25F, 1.0F - across * across));
        if (y < 6.0F) {
            return 4.2F * r;
        } else if (y < 46.0F) {
            return 4.4F * r;
        } else {
            return y < 50.0F ? 1.5F : 3.8F * r;
        }
    }
}
