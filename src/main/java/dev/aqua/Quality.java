/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.device.DeviceInfo;
import com.mojang.renderpearl.api.device.DeviceType;
import java.util.Locale;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.Identifier;

/** What the glass may cost: how fine the blur is, and whether there is one at all while the game runs slowly. */
public final class Quality {
    private static final Pattern SLOW = Pattern.compile("llvmpipe|softpipe|swiftshader|basic render"),
        SHARED = Pattern.compile("intel(?!.*\\barc\\b)|radeon(\\(tm\\))? graphics|vega \\d+ graphics|mali|adreno|videocore");
    /** How high the small copies are that the cheaper blurs work on, see assets/aquaclient/post_effect. */
    private static final int[] HEIGHTS = {135, 180, 270, 360, 540};
    private static final Identifier[] BLURS = new Identifier[HEIGHTS.length];
    /** Auto-Lite waits this many seconds of low frame rates to step in, and at least so many to step out again. */
    private static final int SLOW_FOR = 2, FAST_FOR = 5, REST = 10, LONGEST_REST = 160;

    private static Config.GlassQuality fitting;
    private static boolean dropped;
    private static int ticks, slow, fast, since, rest = REST;

    static { for (int i = 0; i < HEIGHTS.length; i++) BLURS[i] = Identifier.fromNamespaceAndPath("aquaclient", "glass_" + HEIGHTS[i]); }

    private Quality() {}

    /** The level in use, never AUTO. */
    static Config.GlassQuality level() {
        Config.GlassQuality chosen = Config.data.glassQuality;
        return chosen == Config.GlassQuality.AUTO ? fitting() : chosen;
    }

    /** What suits this computer. */
    static Config.GlassQuality fitting() {
        if (fitting != null) return fitting;
        try {
            fitting = fitting(RenderSystem.getDevice().getDeviceInfo(), Runtime.getRuntime());
        } catch (RuntimeException e) {
            fitting = Config.GlassQuality.BALANCED;
        }
        return fitting;
    }

    private static Config.GlassQuality fitting(DeviceInfo device, Runtime machine) {
        String name = (device.name() + " " + device.vendorName()).toLowerCase(Locale.ROOT);
        if (device.type() == DeviceType.CPU || SLOW.matcher(name).find()) return Config.GlassQuality.LITE;
        boolean shared = (device.type() == DeviceType.INTEGRATED || SHARED.matcher(name).find()) && !name.contains("apple");
        boolean small = machine.availableProcessors() <= 4 || machine.maxMemory() < 1500L << 20;
        if (shared) return small ? Config.GlassQuality.LITE : Config.GlassQuality.BALANCED;
        return small ? Config.GlassQuality.BALANCED : Config.GlassQuality.ULTRA;
    }

    /** True while Auto-Lite has taken blur and moving lights away. */
    public static boolean dropped() { return dropped; }

    /** Behind chests the game itself has no blur, so weak graphics chips are not given one either, unless asked for. */
    public static boolean blursWindows() { return !dropped && (level() != Config.GlassQuality.LITE || SafeStream.frosts()); }

    /** The game's own blur, or a cheaper one that works on a smaller copy of the picture. */
    public static PostChain blur(PostChain vanilla) {
        // Fake Vanilla looks like the game itself, down to its blur.
        if (vanilla == null || Panic.clean()) return vanilla;
        Minecraft mc = Minecraft.getInstance();
        Identifier own = switch (level()) {
            case BALANCED -> copy(mc.getWindow().getHeight() / 2, 540);
            case LITE -> copy(mc.getWindow().getHeight() / 4, 270);
            default -> null;
        };
        if (own == null) return vanilla;
        PostChain chain = mc.getShaderManager().getPostChain(own, LevelTargetBundle.MAIN_TARGETS);
        return chain == null ? vanilla : chain;
    }

    /** The blur whose copy is about this high, and no higher than most. */
    private static Identifier copy(int height, int most) {
        int i = 0;
        while (i < HEIGHTS.length - 1 && HEIGHTS[i] < most && HEIGHTS[i] < height * 0.85f) i++;
        return BLURS[i];
    }

    static void tick(Minecraft mc) {
        if (++ticks % 20 != 0) return;
        if (!Config.data.autoLite || mc.level == null) {
            if (dropped) restore();
            slow = 0;
            return;
        }
        // A limit below the threshold, say of a window in the background, does not mean the computer is slow.
        int limit = mc.getFramerateLimitTracker().getFramerateLimit();
        if (!mc.isWindowActive() || limit < Config.data.autoLiteFps) return;
        int fps = mc.getFps();
        since++;
        if (!dropped) {
            slow = fps < Config.data.autoLiteFps ? slow + 1 : 0;
            if (since > 60) rest = REST;
            if (slow < SLOW_FOR) return;
            dropped = true;
            // Back so soon: the blur was what made it slow, so leave it off for longer.
            rest = since <= 60 ? Math.min(LONGEST_REST, rest * 2) : REST;
            since = fast = 0;
            Toasts.push("auto-lite", "Auto-Lite: simpler glass until the game runs faster", Toasts.Kind.INFO);
            return;
        }
        fast = fps >= Config.data.autoLiteFps + 10 ? fast + 1 : 0;
        if (fast >= FAST_FOR && since >= rest) restore();
    }

    private static void restore() {
        dropped = false;
        since = slow = 0;
    }
}
