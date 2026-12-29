/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.util.List;
import java.util.function.Function;

/** Which entries of the Mod Hub are one. */
final class Merger {
    private Merger() {}

    /** Puts one module in the place of all that are parts of it. Meteor needs a class for each, hence the braces. */
    static void merge(List<Visual> all) {
        put(all, "biome-display", n -> new Merged(all, n) {});
        put(all, "clock-display", n -> new Merged(all, n) {});
        put(all, "day-counter", n -> new Merged(all, n) {});
        put(all, "speed-display", n -> new Merged(all, n) {});
        put(all, "memory-display", n -> new Merged(all, n) {});
        put(all, "playtime-display", n -> new Merged(all, n) {});
        put(all, "software-display", n -> new Merged(all, n) {});
        put(all, "tps-display", n -> new Merged(all, n) {});
        put(all, "ping-graph", n -> new Merged(all, n) {});
        put(all, "fps-graph", n -> new Merged(all, n) {});
        put(all, "dimension-display", n -> new Merged(all, n) {});
        put(all, "direction", n -> new Direction(all));
        put(all, "chunk-position", n -> new Merged(all, n) {});
        put(all, "portal-coords", n -> new Merged(all, n) {});
        put(all, "weather-display", n -> new Merged(all, n) {});
        put(all, "experience-display", n -> new Merged(all, n) {});
        put(all, "hunger-display", n -> new Merged(all, n) {});
        put(all, "air-display", n -> new Merged(all, n) {});
        put(all, "combo-counter", n -> new Merged(all, n) {});
        put(all, "reach-display", n -> new Merged(all, n) {});
        put(all, "cps-counter", n -> new Merged(all, n) {});
        put(all, "arrow-counter", n -> new Merged(all, n) {});
        put(all, "hit-direction", n -> new MergedTweak(all, n) {});
        put(all, "attack-meter", n -> new Merged(all, n) {});
        put(all, "health-vignette", n -> new MergedTweak(all, n) {});
        put(all, "hit-color", n -> new MergedTweak(all, n) {});
        put(all, "crop-growth", n -> new Merged(all, n) {});
        put(all, "chunk-borders", n -> new MergedTweak(all, n) {});
        put(all, "height-limit", n -> new Merged(all, n) {});
        put(all, "look-distance", n -> new Merged(all, n) {});
        put(all, "villager-info", n -> new Merged(all, n) {});
        put(all, "mount-stats", n -> new Merged(all, n) {});
        put(all, "pickup-log", n -> new Merged(all, n) {});
        put(all, "item-cooldowns", n -> new Merged(all, n) {});
        put(all, "fill-level", n -> new Merged(all, n) {});
        put(all, "soft-vignette", n -> new MergedTweak(all, n) {});
        put(all, "static-fov", n -> new MergedTweak(all, n) {});
        put(all, "view-bobbing", n -> new MergedTweak(all, n) {});
        put(all, "container-summary", n -> new MergedTweak(all, n) {});
        put(all, "hurt-camera", n -> new MergedTweak(all, n) {});
        put(all, "hit-sound", n -> new MergedTweak(all, n) {});
        put(all, "durability-alert", n -> new Merged(all, n) {});
        put(all, "effect-alert", n -> new Merged(all, n) {});
        put(all, "saturation-overlay", n -> new MergedTweak(all, n) {});
    }

    private static void put(List<Visual> all, String name, Function<String, Visual> made) {
        int at = 0;
        while (!all.get(at).name.equals(name)) at++;
        Visual merged = made.apply(name);
        // Some of the parts may have stood before it.
        all.add(Math.min(at, all.size()), merged);
    }
}
