/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** How much of Aqua Client this jar has: all of it, the UI with the Mod Hub, or the UI alone. The build puts the name into the smaller ones. */
enum Edition {
    UI, HUB, FULL;

    static final Edition THIS = read();

    private static Edition read() {
        try (InputStream in = Edition.class.getResourceAsStream("/aqua-edition.txt")) {
            return in == null ? FULL : valueOf(new String(in.readAllBytes(), StandardCharsets.UTF_8).strip());
        } catch (IOException | IllegalArgumentException e) {
            return FULL;
        }
    }

    static boolean full() { return THIS == FULL; }
    static boolean hub() { return THIS != UI; }

    /** Without the hub there still is what the pages of the UI itself switch: Minecraft's own HUD parts, the cheat sheet and the gallery key. */
    static boolean has(Visual v) { return hub() || v instanceof HudTweak || v instanceof CheatSheet || v instanceof GalleryKey; }
}
