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


public enum Finish {
    STEEL("Steel"),
    GALAXY("Galaxy"),
    NEON("Neon"),
    SUNSET("Sunset"),
    CAMO("Camo"),
    EMERALD("Emerald"),
    SAPPHIRE("Sapphire"),
    RUBY("Ruby"),
    AMETHYST("Amethyst"),
    GOLD("Gold"),
    OBSIDIAN("Obsidian"),
    FADE("Fade");

    private final String label;

    Finish(String label) {
        this.label = label;
    }

    public String label() {
        return this.label;
    }

    public static String[] labels() {
        Finish[] all = values();
        String[] labels = new String[all.length];

        for (int i = 0; i < all.length; i++) {
            labels[i] = all[i].label;
        }

        return labels;
    }

    public static Finish byLabel(String label) {
        for (Finish finish : values()) {
            if (finish.label.equals(label)) {
                return finish;
            }
        }

        return STEEL;
    }

    int apply(float along, float across, int steel, int bladeColor) {
        if (this == STEEL) {
            return steel;
        }

        float light = Math.max(0.55F, Math.min(1.45F, luma(steel) / Math.max(30.0F, luma(bladeColor))));

        return switch (this) {
            case GALAXY -> galaxy(along, across, light);
            case NEON -> neon(along, across, light);
            case SUNSET -> KnifeModel.shade(sunset(along, across), light);
            case CAMO -> KnifeModel.shade(camo(along, across), light);
            case EMERALD -> gem(along, across, light, 405532, 1024858, 9240516);
            case SAPPHIRE -> gem(along, across, light, 465482, 1990624, 10275071);
            case RUBY -> gem(along, across, light, 3802128, 13701686, 16751278);
            case AMETHYST -> gem(along, across, light, 2230591, 9060313, 14861055);
            case GOLD -> gold(along, across, light);
            case OBSIDIAN -> obsidian(along, across, light);
            case FADE -> KnifeModel.shade(fade(along, across), light);
            default -> steel;
        };
    }

    private static int gem(float a, float b, float light, int dark, int mid, int bright) {
        float swirl = fbm(a * 0.35F + (float)Math.sin(b * 0.4) * 1.5F, b * 0.35F + (float)Math.sin(a * 0.25));
        int px = KnifeModel.mix(dark, mid, smooth(swirl * 1.3F - 0.1F));
        float flecks = fbm(a * 1.3F + 41.0F, b * 1.3F + 17.0F);
        if (flecks > 0.6F) {
            px = KnifeModel.mix(px, bright, Math.min(1.0F, (flecks - 0.6F) * 3.5F));
        }

        return KnifeModel.shade(px, 0.8F + 0.4F * (light - 1.0F) + 0.2F);
    }

    private static int gold(float a, float b, float light) {
        float streak = 0.5F + 0.5F * (float)Math.sin(a * 0.6 + b * 0.15);
        int px = KnifeModel.mix(12092939, 16769658, streak * 0.7F);
        if (light > 1.15F) {
            px = KnifeModel.mix(px, 16774863, 0.5F);
        }

        return KnifeModel.shade(px, 0.85F + 0.3F * (light - 1.0F));
    }

    private static int obsidian(float a, float b, float light) {
        float sheen = fbm(a * 0.5F + 7.0F, b * 0.5F + 3.0F);
        int px = KnifeModel.mix(591631, 3809126, smooth(sheen * 1.4F - 0.35F));
        if (light > 1.15F) {
            px = KnifeModel.mix(px, 12033279, 0.35F);
        }

        return px;
    }

    private static int fade(float a, float b) {
        float t = Math.max(0.0F, Math.min(1.0F, a * 0.1F + b * 0.05F - 0.2F));
        t -= (float)Math.floor(t);
        return t < 0.5F ? KnifeModel.mix(16736180, 9065983, t * 2.0F) : KnifeModel.mix(9065983, 16765535, (t - 0.5F) * 2.0F);
    }

    private static int galaxy(float a, float b, float light) {
        float clouds = fbm(a * 0.45F, b * 0.45F);
        int px = KnifeModel.mix(657956, 3873914, smooth(clouds));
        float pink = fbm(a * 0.8F + 13.0F, b * 0.8F + 7.0F);
        if (pink > 0.55F) {
            px = KnifeModel.mix(px, 13648584, Math.min(1.0F, (pink - 0.55F) * 2.5F));
        }

        float wisps = fbm(a * 1.1F + 31.0F, b * 0.6F + 3.0F);
        if (wisps > 0.62F) {
            px = KnifeModel.mix(px, 4172277, Math.min(1.0F, (wisps - 0.62F) * 3.0F));
        }

        px = KnifeModel.shade(px, 0.85F + 0.3F * (light - 1.0F));
        float star = hash((int)Math.floor(a * 6.0F), (int)Math.floor(b * 6.0F));
        if (star > 0.985F) {
            return 16777215;
        } else {
            return star > 0.965F ? 15261951 : px;
        }
    }

    private static int neon(float a, float b, float light) {
        int glow = KnifeModel.mix(61695, 16722902, 0.5F + 0.5F * (float)Math.sin(a * 0.5));
        float line = (float)Math.abs(Math.sin(a * 1.1 + b * 1.7));
        int px = line > 0.82F ? glow : KnifeModel.mix(855318, glow, 0.18F);
        if (light > 1.15F) {
            px = KnifeModel.mix(glow, 16777215, 0.3F);
        }

        return px;
    }

    private static int sunset(float a, float b) {
        float t = 0.5F + 0.5F * (float)Math.sin(a * 0.3 + b * 0.5);
        return t < 0.5F ? KnifeModel.mix(16732043, 16757575, t * 2.0F) : KnifeModel.mix(16757575, 9064447, (t - 0.5F) * 2.0F);
    }

    private static int camo(float a, float b) {
        int ca = (int)Math.floor(a / 0.8F);
        int cb = (int)Math.floor(b / 0.8F);
        float v = 0.6F * noise(ca * 0.35F, cb * 0.35F) + 0.4F * hash(ca, cb);
        if (v < 0.35F) {
            return 2769518;
        } else if (v < 0.55F) {
            return 5997237;
        } else {
            return v < 0.75F ? 10336473 : 14476784;
        }
    }

    private static float luma(int rgb) {
        return 0.299F * (rgb >> 16 & 0xFF) + 0.587F * (rgb >> 8 & 0xFF) + 0.114F * (rgb & 0xFF);
    }

    private static float smooth(float t) {
        t = Math.max(0.0F, Math.min(1.0F, t));
        return t * t * (3.0F - 2.0F * t);
    }

    private static float hash(int x, int y) {
        int h = x * 374761393 + y * 668265263;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 16777215) / 1.6777216E7F;
    }

    private static float noise(float x, float y) {
        int x0 = (int)Math.floor(x);
        int y0 = (int)Math.floor(y);
        float fx = smooth(x - x0);
        float fy = smooth(y - y0);
        float top = hash(x0, y0) + (hash(x0 + 1, y0) - hash(x0, y0)) * fx;
        float bottom = hash(x0, y0 + 1) + (hash(x0 + 1, y0 + 1) - hash(x0, y0 + 1)) * fx;
        return top + (bottom - top) * fy;
    }

    private static float fbm(float x, float y) {
        return (noise(x, y) * 4.0F + noise(x * 2.1F + 5.0F, y * 2.1F + 9.0F) * 2.0F + noise(x * 4.3F + 17.0F, y * 4.3F + 1.0F)) / 7.0F;
    }
}
