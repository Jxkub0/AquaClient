/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

/**
 * Takes the six pictures of a panorama. Only the camera turns: the player looks where they looked all the time, so the
 * server is told nothing and there is nothing to put back there. Whatever happens to the player ends it, and then the
 * view, the field of view and the HUD are as before with the next frame.
 */
public final class PanoramaShot {
    /** Yaw from where the player looks, and pitch, in the order of the files. */
    private static final float[][] TURNS = {{0, 0}, {90, 0}, {180, 0}, {-90, 0}, {0, -90}, {0, 90}};
    private static final int MOST = 1024;
    private static final long MS = 1_000_000L;
    private static final Glass P = new Glass();

    private static boolean active;
    private static int side, frames, arrived, size;
    private static float yaw, health;
    private static Vec3 place;
    private static ClientLevel level;
    private static CameraType before;
    private static NativeImage[] taken;
    /** When this side came into view, when chunks were last being built for it, and when it all began. */
    private static long turned, busy, began;
    private static boolean built;
    private static Consumer<NativeImage[]> then;

    private PanoramaShot() {}

    public static boolean active() { return active; }

    /** Why it can't be done right now, or null. */
    static String problem() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return "Join a world or a server first";
        if (mc.player.isDeadOrDying()) return "You are dead";
        if (mc.player.isSleeping()) return "Get up first";
        if (mc.player.hurtTime > 0) return "You are being hurt";
        if (mc.getCameraEntity() != mc.player) return "You look through somebody else's eyes";
        if (Math.hypot(mc.player.getX() - mc.player.xo, mc.player.getZ() - mc.player.zo) > 0.02 || Math.abs(mc.player.getY() - mc.player.yo) > 0.02) return "Stand still first";
        return null;
    }

    /** then gets the six pictures, and has to close them. */
    static void start(Consumer<NativeImage[]> then) {
        Minecraft mc = Minecraft.getInstance();
        if (active || problem() != null) return;
        PanoramaShot.then = then;
        active = true;
        side = frames = arrived = 0;
        yaw = mc.player.getYRot();
        health = mc.player.getHealth();
        place = mc.player.position();
        level = mc.level;
        taken = new NativeImage[6];
        size = Math.min(mc.getWindow().getWidth(), mc.getWindow().getHeight());
        before = mc.options.getCameraType();
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        mc.gameRenderer.mainCamera().enablePanoramicMode();
        mc.gameRenderer.setRenderBlockOutline(false);
        turned = began = busy = System.nanoTime();
        built = false;
    }

    private static void restore() {
        if (!active) return;
        active = false;
        Minecraft mc = Minecraft.getInstance();
        mc.options.setCameraType(before);
        mc.gameRenderer.mainCamera().disablePanoramicMode();
        mc.gameRenderer.setRenderBlockOutline(true);
        level = null;
        place = null;
    }

    /** Ends it without a panorama. */
    static void stop(String why) {
        if (!active) return;
        restore();
        NativeImage[] made = taken;
        taken = null;
        for (NativeImage image : made) if (image != null) image.close();
        if (why != null) Toasts.alert("panorama", "Panorama stopped: " + why, 3500);
    }

    /** Before every tick is over: is everything still as it was? */
    static void tick(Minecraft mc) {
        if (!active) return;
        if (mc.player == null || mc.level != level) stop("you left");
        else if (Panic.hidden()) stop(null);
        else if (mc.player.isDeadOrDying() || mc.player.hurtTime > 0 || mc.player.getHealth() < health - 0.01f) stop("you were hurt");
        else if (mc.player.position().distanceToSqr(place) > 0.0225) stop("you moved");
        else if (mc.gui.screen() != null) stop("a window opened");
        else if (System.nanoTime() - began > 45_000 * MS) stop("it took too long");
    }

    // ---- the camera ----
    public static float yaw() { return yaw + TURNS[side][0]; }
    public static float pitch() { return TURNS[side][1]; }

    /** The angle from top to bottom at which the square in the middle of the window sees 90 degrees. */
    public static float fov() {
        Minecraft mc = Minecraft.getInstance();
        float w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight();
        return w >= h ? 90 : (float) Math.toDegrees(2 * Math.atan(h / w));
    }

    /** The world is drawn and nothing over it yet. */
    public static void world() {
        if (!active) return;
        Minecraft mc = Minecraft.getInstance();
        long now = System.nanoTime();
        frames++;
        if (!mc.levelRenderer.hasRenderedAllSections()) {
            busy = now;
            built = true;
        }
        // Chunks that were not in view before are built first, and then fade in.
        long fade = built ? (long) (mc.options.chunkSectionFadeInTime().get() * 1000) + 150 : 150;
        boolean ready = frames >= 5 && now - turned > 300 * MS && now - busy > fade * MS || now - turned > 6000 * MS;
        if (!ready) return;
        RenderTarget target = mc.gameRenderer.mainRenderTarget();
        if (Math.min(target.width, target.height) != size) {
            stop("the window changed its size");
            return;
        }
        int at = side;
        NativeImage[] into = taken;
        Screenshot.takeScreenshot(target, image -> keep(into, at, image));
        if (side == 5) restore();
        else {
            side++;
            frames = 0;
            turned = busy = now;
            built = false;
        }
    }

    /** The square in the middle, no larger than it needs to be. */
    private static void keep(NativeImage[] into, int at, NativeImage image) {
        try (image) {
            if (into != taken) return;
            int s = Math.min(image.getWidth(), image.getHeight()), out = Math.min(MOST, s);
            NativeImage square = new NativeImage(s, s, false);
            image.copyRect(square, (image.getWidth() - s) / 2, (image.getHeight() - s) / 2, 0, 0, s, s, false, false);
            if (out < s) try (NativeImage large = square) {
                square = new NativeImage(out, out, false);
                Pictures.shrink(large, square);
            }
            into[at] = square;
        }
        if (++arrived < 6) return;
        taken = null;
        then.accept(into);
    }

    // ---- what the player sees meanwhile ----
    /** Instead of the HUD: it veils the turning view and says how far it is. */
    public static boolean cover(GuiGraphicsExtractor g) {
        if (!active) return false;
        float scale = Math.min(g.guiWidth() / 1288f, g.guiHeight() / 724f), w = g.guiWidth() / scale, h = g.guiHeight() / scale, x = w / 2 - 170, y = h / 2 - 48;
        P.g = g;
        g.pose().pushMatrix();
        g.pose().scale(scale, scale);
        P.fill(0, 0, (int) Math.ceil(w), (int) Math.ceil(h), 0xB0101820);
        P.orb(x + 50, y + 30, 90, Theme.orbA());
        P.orb(x + 290, y + 70, 90, Theme.orbB());
        P.glow(x, y, 340, 96, 18, Theme.accent(), 4);
        P.box(x, y, 340, 96, 18, Theme.popup(), Theme.specular());
        P.centered("Taking your panorama", w / 2, y + 26, 18, Theme.text());
        for (int i = 0; i < 6; i++) {
            if (i == side) P.glow(w / 2 - 69 + i * 24, y + 45, 18, 8, 4, Theme.accent(), 2);
            P.box(w / 2 - 69 + i * 24, y + 45, 18, 8, 4, i < side ? Theme.alpha(Theme.accent(), 0.7f) : i == side ? Theme.active() : Theme.pill(), Theme.edge());
        }
        P.centered("Stand still • only your camera turns • Esc cancels", w / 2, y + 74, 13, Theme.dim());
        g.pose().popMatrix();
        return true;
    }
}
