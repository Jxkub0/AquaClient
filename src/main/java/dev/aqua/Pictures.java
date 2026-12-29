/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/**
 * Pictures from files for as long as a screen shows them. They are read on a thread of their own, only when they come
 * into view, no larger than they are shown, and given back once they were out of view for a while or the screen closes.
 */
final class Pictures {
    /** It ends by itself when there was nothing to read for some seconds. */
    static final ThreadPoolExecutor READER = new ThreadPoolExecutor(1, 1, 4, TimeUnit.SECONDS, new LinkedBlockingDeque<>(), Thread.ofPlatform().daemon().name("aqua-pictures").factory());
    private static final int KEEP = 24;
    private static int made;

    static { READER.allowCoreThreadTimeOut(true); }

    static final class Picture {
        /** Null until it can be drawn. */
        private Identifier id;
        /** Of the file, and of what was made of it. */
        int width, height;
        private int w, h;
        private volatile NativeImage read;
        volatile String problem;
        private volatile long seen;
        private volatile boolean gone;
        private float shown;

        boolean ready() { return id != null; }
    }

    private static final class Smooth extends DynamicTexture {
        Smooth(Identifier id, NativeImage image) {
            super(id::toString, image);
            sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        }
    }

    /** Where a picture comes from that is not a file; it says how large it was there in p. */
    interface Source { NativeImage read(Picture p) throws IOException, InterruptedException; }

    private final Map<Object, Picture> all = new HashMap<>();
    private final int mostW, mostH;
    private volatile long frame;

    Pictures(int mostW, int mostH) {
        this.mostW = mostW;
        this.mostH = mostH;
    }

    /** Once before any of them are drawn. */
    void begin() {
        frame++;
        for (Picture p : all.values()) {
            if (p.read == null) continue;
            NativeImage image = p.read;
            p.read = null;
            p.id = Identifier.fromNamespaceAndPath("aquaclient", "picture/" + made++);
            p.w = image.getWidth();
            p.h = image.getHeight();
            Minecraft.getInstance().getTextureManager().register(p.id, new Smooth(p.id, image));
            // One a frame: handing them to the graphics card takes time.
            break;
        }
        if (all.size() <= KEEP) return;
        for (Iterator<Picture> i = all.values().iterator(); i.hasNext(); ) {
            Picture p = i.next();
            if (frame - p.seen < 90) continue;
            drop(p);
            i.remove();
        }
    }

    Picture of(Path file) {
        Picture p = all.get(file);
        if (p == null) {
            Picture fresh = p = new Picture();
            all.put(file, p);
            p.seen = frame;
            READER.execute(() -> read(file, fresh));
        }
        p.seen = frame;
        return p;
    }

    /** One from the network, known by its link. Each waits on a thread of its own. */
    Picture of(String link, int kind, Source source) {
        Object key = kind == 0 ? link : List.of(link, kind);
        Picture p = all.get(key);
        if (p == null) {
            Picture fresh = p = new Picture();
            all.put(key, p);
            p.seen = frame;
            AddonStore.run(() -> {
                try {
                    if (!fresh.gone) hand(fresh, source.read(fresh));
                } catch (IOException | RuntimeException e) {
                    fresh.problem = Disk.reason(e);
                } catch (InterruptedException e) {
                    fresh.problem = "stopped";
                }
            });
        }
        p.seen = frame;
        return p;
    }

    private void read(Path file, Picture p) {
        // Somebody who leafs through quickly does not wait for the pages in between.
        if (p.gone) return;
        try (InputStream in = Files.newInputStream(file)) {
            NativeImage image = NativeImage.read(in);
            p.width = image.getWidth();
            p.height = image.getHeight();
            float k = Math.min(1, Math.min((float) mostW / p.width, (float) mostH / p.height));
            if (k < 1) {
                try (NativeImage large = image) {
                    image = new NativeImage(Math.max(1, Math.round(p.width * k)), Math.max(1, Math.round(p.height * k)), false);
                    shrink(large, image);
                }
            }
            hand(p, image);
        } catch (IOException | RuntimeException e) {
            p.problem = Disk.reason(e);
        }
    }

    private static void hand(Picture p, NativeImage image) {
        synchronized (p) {
            if (p.gone) image.close();
            else p.read = image;
        }
    }

    /** Every new pixel is the average of those it stands for: the game's own way leaves out most of them. */
    static void shrink(NativeImage from, NativeImage to) {
        int w = to.getWidth(), h = to.getHeight(), fw = from.getWidth(), fh = from.getHeight();
        for (int y = 0; y < h; y++) {
            int y0 = (int) ((long) y * fh / h), y1 = Math.max(y0 + 1, (int) ((long) (y + 1) * fh / h)), sy = Math.max(1, (y1 - y0) / 4);
            for (int x = 0; x < w; x++) {
                int x0 = (int) ((long) x * fw / w), x1 = Math.max(x0 + 1, (int) ((long) (x + 1) * fw / w)), sx = Math.max(1, (x1 - x0) / 4), r = 0, g = 0, b = 0, n = 0;
                for (int py = y0; py < y1; py += sy)
                    for (int px = x0; px < x1; px += sx) {
                        int c = from.getPixel(px, py);
                        r += c >> 16 & 0xFF;
                        g += c >> 8 & 0xFF;
                        b += c & 0xFF;
                        n++;
                    }
                to.setPixel(x, y, 0xFF000000 | r / n << 16 | g / n << 8 | b / n);
            }
        }
    }

    /** Fits it into the box, in the middle, and fades it in. True once it is there. */
    boolean draw(Glass p, Path file, float x, float y, float w, float h, float ms) {
        return draw(p, of(file), x, y, w, h, ms);
    }

    boolean draw(Glass p, Picture pic, float x, float y, float w, float h, float ms) {
        if (pic.id == null) return false;
        pic.shown = Glass.ease(pic.shown, 1, ms * 1.5f);
        float k = Math.min(w / pic.w, h / pic.h);
        GuiGraphicsExtractor g = p.g;
        g.pose().pushMatrix();
        g.pose().translate(x + (w - pic.w * k) / 2, y + (h - pic.h * k) / 2);
        g.pose().scale(k, k);
        g.blit(RenderPipelines.GUI_TEXTURED, pic.id, 0, 0, 0, 0, pic.w, pic.h, pic.w, pic.h, Theme.alpha(Theme.WHITE | 0xFF000000, p.alpha * pic.shown));
        g.pose().popMatrix();
        return true;
    }

    /** The file has changed or is gone. */
    void forget(Path file) {
        Picture p = all.remove(file);
        if (p != null) drop(p);
    }

    private static void drop(Picture p) {
        synchronized (p) {
            p.gone = true;
            if (p.read != null) p.read.close();
            p.read = null;
        }
        if (p.id != null) Minecraft.getInstance().getTextureManager().release(p.id);
        p.id = null;
    }

    /** How many there are right now. */
    int size() { return all.size(); }

    void close() {
        all.values().forEach(Pictures::drop);
        all.clear();
    }
}
