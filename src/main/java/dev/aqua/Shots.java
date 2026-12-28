/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

/** Clean screenshots: F2 waits for one frame that has none of our menus and widgets on it. */
public final class Shots {
    private static Runnable waiting;
    /** Whether the frame being drawn right now was put together without them. */
    private static boolean clean;
    private static int patience;

    private Shots() {}

    /** True while nothing of ours may be drawn. */
    public static boolean hiding() { return waiting != null; }

    /** Takes the picture now or, if so chosen, a frame later. */
    public static void take(Runnable grab) {
        if (!Config.data.cleanScreenshots) {
            grab.run();
            return;
        }
        waiting = grab;
        clean = false;
        patience = 10;
    }

    static void begin() { clean = waiting != null; }

    /** The frame is finished. */
    public static void drawn() {
        if (waiting == null || !clean) return;
        Runnable grab = waiting;
        waiting = null;
        clean = false;
        grab.run();
    }

    /** A minimised window draws nothing: then there is nothing to hide either. */
    static void tick() {
        if (waiting == null || --patience > 0) return;
        clean = true;
        drawn();
    }
}
