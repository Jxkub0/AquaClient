/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 *
 * Ported from 55N Client with its author's permission.
 */
package dev.aqua.n55;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

public final class GlassTextures {
    private static final int SCALE = 8;
    public static final Identifier WIDE = Identifier.fromNamespaceAndPath("aquaclient", "dynamic/glass_wide");
    public static final Identifier SLIM = Identifier.fromNamespaceAndPath("aquaclient", "dynamic/glass_slim");
    private static boolean registered;

    private GlassTextures() {
    }

    public static Identifier body(boolean slim) {
        if (!registered) {
            register(WIDE, 4);
            register(SLIM, 3);
            registered = true;
        }

        return slim ? SLIM : WIDE;
    }

    private static void register(Identifier id, int arm) {
        NativeImage image = new NativeImage(512, 512, true);
        image.fillRect(0, 0, image.getWidth(), image.getHeight(), 0);
        box(image, 0, 0, 8, 8, 8);
        box(image, 16, 16, 8, 12, 4);
        box(image, 40, 16, arm, 12, 4);
        box(image, 32, 48, arm, 12, 4);
        box(image, 0, 16, 4, 12, 4);
        box(image, 16, 48, 4, 12, 4);
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "Aqua " + id.getPath(), image));
    }

    private static void box(NativeImage image, int u, int v, int w, int h, int d) {
        face(image, u + d, v, w, d);
        face(image, u + d + w, v, w, d);
        face(image, u, v + d, d, h);
        face(image, u + d, v + d, w, h);
        face(image, u + d + w, v + d, d, h);
        face(image, u + d * 2 + w, v + d, w, h);
    }

    private static void face(NativeImage image, int u, int v, int w, int h) {
        int x0 = u * 8;
        int y0 = v * 8;
        int pw = w * 8;
        int ph = h * 8;

        for (int y = 0; y < ph; y++) {
            for (int x = 0; x < pw; x++) {
                double border = Math.min(Math.min(x + 0.5, pw - x - 0.5), Math.min(y + 0.5, ph - y - 0.5)) / 8.0;
                double glow = Math.exp(-border / 0.09) + 0.22 * Math.exp(-border / 0.7);
                int red = (int)Math.round(Math.min(1.0, glow) * 255.0);
                image.setPixel(x0 + x, y0 + y, 0xFF000000 | red << 16 | 65535);
            }
        }
    }
}
