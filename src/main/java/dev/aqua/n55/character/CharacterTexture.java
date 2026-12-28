/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 *
 * Ported from 55N Client with its author's permission.
 */
package dev.aqua.n55.character;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

public final class CharacterTexture {
    private static final AtomicInteger COUNTER = new AtomicInteger();
    public static final CharacterTexture WHITE = solid(-1);
    private final int width;
    private final int height;
    private int[] argb;
    private final Identifier id;
    private DynamicTexture texture;

    public CharacterTexture(int width, int height, int[] argb) {
        this.width = width;
        this.height = height;
        this.argb = argb;
        this.id = Identifier.fromNamespaceAndPath("aquaclient", "dynamic/character_" + COUNTER.incrementAndGet());
    }

    private static CharacterTexture solid(int argb) {
        int[] pixels = new int[16];
        Arrays.fill(pixels, argb);
        return new CharacterTexture(4, 4, pixels);
    }

    public Identifier id() {
        if (this.texture == null) {
            NativeImage image = new NativeImage(this.width, this.height, false);

            for (int y = 0; y < this.height; y++) {
                for (int x = 0; x < this.width; x++) {
                    image.setPixel(x, y, this.argb[y * this.width + x]);
                }
            }

            this.texture = new DynamicTexture(() -> "Aqua " + this.id.getPath(), image);
            Minecraft.getInstance().getTextureManager().register(this.id, this.texture);
            this.argb = null;
        }

        return this.id;
    }

    public void release() {
        if (this.texture != null && this != WHITE) {
            Minecraft.getInstance().getTextureManager().release(this.id);
            this.texture = null;
        }
    }
}
