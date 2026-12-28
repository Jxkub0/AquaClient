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
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;
import org.lwjgl.PointerBuffer;
import org.lwjgl.sdl.SDLClipboard;
import org.lwjgl.sdl.SDL_ClipboardCleanupCallback;
import org.lwjgl.sdl.SDL_ClipboardDataCallback;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/** Puts a picture on the clipboard with the library that Minecraft's window comes from, the same way on every system. */
final class ClipImage {
    private static final String PNG = "image/png", BMP = "image/bmp";
    private record Held(ByteBuffer png, ByteBuffer bmp) {}

    /** What the clipboard still may ask for, by number. The system gives it back when something else is copied. */
    private static final Map<Long, Held> HELD = new HashMap<>();
    private static long next;
    private static SDL_ClipboardDataCallback data;
    private static SDL_ClipboardCleanupCallback done;

    private ClipImage() {}

    /** Tells null, or what went wrong, on the render thread. */
    static void put(Path file, Consumer<String> told) {
        Pictures.READER.execute(() -> {
            Held held = null;
            String problem = null;
            try {
                byte[] png = Files.readAllBytes(file);
                // Programs on Windows expect the system's own kind of picture; everywhere else a PNG is one.
                held = new Held(copy(png), Util.getPlatform() == Util.OS.WINDOWS ? bitmap(png) : null);
            } catch (IOException | RuntimeException e) {
                problem = Disk.reason(e);
            }
            Held ready = held;
            String failed = problem;
            Minecraft.getInstance().execute(() -> told.accept(ready == null ? failed : offer(ready) ? null : "the system refused it"));
        });
    }

    private static ByteBuffer copy(byte[] bytes) { return MemoryUtil.memAlloc(bytes.length).put(bytes).flip(); }

    private static boolean offer(Held held) {
        if (data == null) {
            data = SDL_ClipboardDataCallback.create((user, type, size) -> {
                Held asked = HELD.get(user);
                ByteBuffer out = asked == null || type == MemoryUtil.NULL ? null : MemoryUtil.memASCII(type).equals(BMP) ? asked.bmp : asked.png;
                MemoryUtil.memPutAddress(size, out == null ? 0 : out.remaining());
                return out == null ? MemoryUtil.NULL : MemoryUtil.memAddress(out);
            });
            done = SDL_ClipboardCleanupCallback.create(user -> free(HELD.remove(user)));
        }
        long number = ++next;
        HELD.put(number, held);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            PointerBuffer types = held.bmp == null ? stack.pointers(stack.ASCII(PNG)) : stack.pointers(stack.ASCII(BMP), stack.ASCII(PNG));
            if (SDLClipboard.SDL_SetClipboardData(data, done, number, types)) return true;
        }
        free(HELD.remove(number));
        return false;
    }

    private static void free(Held held) {
        if (held == null) return;
        MemoryUtil.memFree(held.png);
        if (held.bmp != null) MemoryUtil.memFree(held.bmp);
    }

    /** 24 bits a pixel, from the last row to the first. */
    static ByteBuffer bitmap(byte[] png) throws IOException {
        try (NativeImage image = NativeImage.read(png)) {
            int w = image.getWidth(), h = image.getHeight(), row = (w * 3 + 3) / 4 * 4, size = row * h;
            ByteBuffer out = MemoryUtil.memAlloc(54 + size).order(ByteOrder.LITTLE_ENDIAN);
            out.put((byte) 'B').put((byte) 'M').putInt(54 + size).putInt(0).putInt(54);
            out.putInt(40).putInt(w).putInt(h).putShort((short) 1).putShort((short) 24).putInt(0).putInt(size).putInt(2835).putInt(2835).putInt(0).putInt(0);
            int[] pixels = image.getPixels();
            for (int y = h - 1; y >= 0; y--) {
                for (int x = 0; x < w; x++) {
                    int c = pixels[y * w + x];
                    out.put((byte) c).put((byte) (c >> 8)).put((byte) (c >> 16));
                }
                for (int i = w * 3; i < row; i++) out.put((byte) 0);
            }
            return out.flip();
        }
    }
}
