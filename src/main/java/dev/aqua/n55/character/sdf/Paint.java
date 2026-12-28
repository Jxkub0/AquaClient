/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 *
 * Ported from 55N Client with its author's permission.
 */
package dev.aqua.n55.character.sdf;


@FunctionalInterface
public interface Paint {
    int at(float f, float g, float h);

    static Paint verticalFade(int bottom, int top, float from, float to) {
        return (x, y, z) -> 0xFF000000 | mix(bottom, top, (y - from) / (to - from));
    }

    static Paint stripes(int a, int b, float width) {
        return (x, y, z) -> 0xFF000000 | ((int)Math.floor(y / width) % 2 == 0 ? a : b);
    }

    static Paint speckled(int rgb, float amount) {
        return (x, y, z) -> 0xFF000000 | shade(rgb, 1.0F + amount * (hash(Math.round(x * 2.0F), Math.round(y * 2.0F), Math.round(z * 2.0F)) - 0.5F));
    }

    static int mix(int a, int b, float t) {
        t = Math.max(0.0F, Math.min(1.0F, t));
        int r = Math.round((a >> 16 & 0xFF) * (1.0F - t) + (b >> 16 & 0xFF) * t);
        int g = Math.round((a >> 8 & 0xFF) * (1.0F - t) + (b >> 8 & 0xFF) * t);
        int bl = Math.round((a & 0xFF) * (1.0F - t) + (b & 0xFF) * t);
        return r << 16 | g << 8 | bl;
    }

    static int shade(int rgb, float f) {
        int r = Math.max(0, Math.min(255, Math.round((rgb >> 16 & 0xFF) * f)));
        int g = Math.max(0, Math.min(255, Math.round((rgb >> 8 & 0xFF) * f)));
        int b = Math.max(0, Math.min(255, Math.round((rgb & 0xFF) * f)));
        return r << 16 | g << 8 | b;
    }

    static float hash(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * Integer.MAX_VALUE;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 65535) / 65535.0F;
    }
}
