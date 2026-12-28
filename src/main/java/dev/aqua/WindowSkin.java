/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/**
 * The picture of a chest, furnace or any other window, seen through: its grey and its raised edges are gone, its slots
 * are found so that ours can take their place, and whatever has a color stays. Made from the resource pack's own
 * picture the first time a window is opened, so packs and other mods' windows work as well.
 */
final class WindowSkin {
    private static final Map<Identifier, WindowSkin> MADE = new HashMap<>();
    /** Parts, in 256ths of the picture, that the game always draws something of its own over. */
    private static final Map<String, int[]> COVERED = Map.of("textures/gui/container/anvil.png", new int[] {59, 20, 110, 16},
        "textures/gui/container/enchanting_table.png", new int[] {59, 13, 110, 59});
    private static final WindowSkin NONE = new WindowSkin(null, 0, List.of());

    final Identifier id;
    final int width;
    /** x, y, width and height in pixels of the picture. */
    final List<int[]> slots;

    private WindowSkin(Identifier id, int width, List<int[]> slots) {
        this.id = id;
        this.width = width;
        this.slots = slots;
    }

    /** Null if there is no such picture, or none that could be read. */
    static WindowSkin of(Identifier texture) {
        WindowSkin skin = MADE.get(texture);
        if (skin == null) MADE.put(texture, skin = make(texture));
        return skin == NONE ? null : skin;
    }

    /** Another resource pack has other windows. */
    static void forget() {
        for (WindowSkin skin : MADE.values()) if (skin.id != null) Minecraft.getInstance().getTextureManager().release(skin.id);
        MADE.clear();
    }

    private static WindowSkin make(Identifier texture) {
        try (InputStream in = Minecraft.getInstance().getResourceManager().getResourceOrThrow(texture).open()) {
            NativeImage image = NativeImage.read(in);
            List<int[]> slots = clear(image);
            int[] covered = COVERED.get(texture.getPath());
            int k = image.getWidth() / 256;
            if (covered != null && k > 0) image.fillRect(covered[0] * k, covered[1] * k, covered[2] * k, covered[3] * k, 0);
            Identifier id = Identifier.fromNamespaceAndPath("aquaclient", "glass_window/" + texture.getNamespace() + "/" + texture.getPath());
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, image));
            return new WindowSkin(id, image.getWidth(), slots);
        } catch (IOException | RuntimeException e) {
            System.err.println("[Aqua] " + texture + " stays as it is: " + e);
            return NONE;
        }
    }

    private static int light(int c) { return ((c >> 16 & 0xFF) * 3 + (c >> 8 & 0xFF) * 6 + (c & 0xFF)) / 10; }

    private static boolean grey(int c) {
        int r = c >> 16 & 0xFF, g = c >> 8 & 0xFF, b = c & 0xFF;
        return Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) <= 14;
    }

    private static List<int[]> clear(NativeImage image) {
        int w = image.getWidth(), h = image.getHeight(), unit = Math.max(1, w / 256);
        int[] pixels = image.getPixels();
        int paper = paper(pixels);
        List<int[]> slots = slots(pixels, w, h, unit);
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) image.setPixel(x, y, seen(pixels, w, h, x, y, paper));
        for (int[] s : slots) image.fillRect(s[0], s[1], s[2], s[3], 0);
        return slots;
    }

    /** How light the window itself is: the most common grey. */
    private static int paper(int[] pixels) {
        int[] count = new int[256];
        for (int c : pixels) if (c >>> 24 > 200 && grey(c)) count[light(c)]++;
        int best = 0xC6;
        for (int i = 0; i < 256; i++) if (count[i] > count[best]) best = i;
        return best;
    }

    private static int seen(int[] pixels, int w, int h, int x, int y, int paper) {
        int c = pixels[y * w + x];
        if (c >>> 24 == 0 || !grey(c)) return c;
        int light = light(c), off = Math.abs(light - paper);
        if (off <= 12) return 0;
        // Black in one piece is a picture's background, black lines are the window's outline.
        if (light < 12) return broad(pixels, w, h, x, y) ? 0x70000000 : 0;
        // Raised edges: white above, dark grey below.
        if (light > 244 || Math.abs(light - 0x55) <= 6 || Math.abs(light - 0x37) <= 6) return 0;
        // A large area of another grey is a panel in the window, anything smaller a drawing.
        if (plain(pixels, w, h, x, y)) return light > paper ? 0x12FFFFFF : 0x24000000;
        return Math.min(0x70, 0x20 + off * 3 / 4) << 24 | 0xFFFFFF;
    }

    private static boolean plain(int[] pixels, int w, int h, int x, int y) {
        int c = pixels[y * w + x], same = 0;
        for (int dy = -3; dy <= 3; dy++)
            for (int dx = -3; dx <= 3; dx++) {
                int px = x + dx, py = y + dy;
                if (px >= 0 && py >= 0 && px < w && py < h && pixels[py * w + px] == c) same++;
            }
        return same >= 28;
    }

    private static boolean broad(int[] pixels, int w, int h, int x, int y) {
        int same = 0;
        for (int dy = -2; dy <= 2; dy++)
            for (int dx = -2; dx <= 2; dx++) {
                int px = x + dx, py = y + dy;
                if (px < 0 || py < 0 || px >= w || py >= h) continue;
                int c = pixels[py * w + px];
                if (c >>> 24 > 200 && light(c) < 12) same++;
            }
        return same >= 14;
    }

    /** A slot has a dark line above and to the left, both as long as it is wide and high, at 16 pixels or a little more. */
    private static List<int[]> slots(int[] pixels, int w, int h, int unit) {
        List<int[]> found = new ArrayList<>();
        int least = 16 * unit, most = 27 * unit;
        for (int y = 0; y < h - least; y++)
            for (int x = 0; x < w - least; x++) {
                int line = pixels[y * w + x];
                if (line >>> 24 < 200 || !grey(line) || light(line) > 0x70 || light(line) < 12) continue;
                if (x > 0 && pixels[y * w + x - 1] == line || y > 0 && pixels[(y - 1) * w + x] == line) continue;
                int right = 0, down = 0;
                while (x + right < w && pixels[y * w + x + right] == line && right <= most) right++;
                while (y + down < h && pixels[(y + down) * w + x] == line && down <= most) down++;
                if (right < least || down < least || Math.abs(right - down) > unit || right > most) continue;
                int inside = pixels[(y + 2 * unit) * w + x + 2 * unit];
                if (!grey(inside) || light(inside) <= light(line)) continue;
                int side = Math.min(w - x, Math.max(right, down) + unit);
                found.add(new int[] {x, y, side, Math.min(h - y, side)});
            }
        return found;
    }
}
