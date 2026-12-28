/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

/** Keeps addresses, places, chat and people off the screen for a stream or a screenshot. Every module stays on. */
public final class SafeStream {
    private SafeStream() {}

    public static boolean on() { return Config.data.safeStream; }

    /** Frosts the game behind chests and the inventory. */
    public static boolean frosts() { return Config.data.hud.blurContainers && !Panic.clean(); }

    static void toggle() {
        Config.data.safeStream = !Config.data.safeStream;
        Toasts.push("safe-stream", "Safe Stream " + (Config.data.safeStream ? "ON" : "OFF"),
            Config.data.safeStream ? Toasts.Kind.GOOD : Toasts.Kind.INFO);
        Config.save();
    }
}
