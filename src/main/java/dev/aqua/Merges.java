/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Entries of the Mod Hub that did nearly the same and are one now. What used to be a module of its own is a style of the
 * other one, or an option that can be on along with it. Files, profiles and codes from before are read as if they had
 * been written that way. Knows names only: configs are read long before there are modules.
 */
final class Merges {
    /** names[0] is the one that stays. together: any of them can be on at once; otherwise labels are the styles to pick from. */
    record Merge(boolean together, String about, String[] names, String[] labels) {
        String into() { return names[0]; }
    }

    static final Map<String, Merge> ALL = new LinkedHashMap<>();
    /** What a module of an older version is called now. */
    static final Map<String, String> OLD = new HashMap<>();

    static {
        styles("The biome you are in, as text or with a picture and its weather.", "biome-display", "Text", "biome-pill", "Picture");
        styles("The time where you are, as text or with a picture.", "clock-display", "Text", "local-time", "Picture");
        styles("The world's day and its time, as text or with the sun and the moon.", "day-counter", "Text", "world-clock", "Sun and Moon");
        styles("How fast you move, as text or with a bar up to your best.", "speed-display", "Text", "speedometer", "Bar");
        styles("How much of its memory the game uses, as text or with a bar.", "memory-display", "Text", "heap-usage", "Bar");
        styles("How long you have been in this world or on this server.", "playtime-display", "Text", "session-timer", "Picture");
        styles("What the server runs on: Paper, Fabric, Velocity and so on.", "software-display", "Text", "server-brand", "Picture");
        styles("How fast the server runs, 20 is full speed: smoothed, or straight from its clock.", "tps-display", "Smoothed", "tps-estimator", "From Its Clock");
        styles("Your ping over the last minutes, as a graph or a small line.", "ping-graph", "Graph", "ping-history", "Small Line");
        styles("Your frame rate as a graph, or the time of each frame as a small line.", "fps-graph", "Graph", "frame-sparkline", "Small Line");
        styles("The dimension you are in, as text or with a picture in its color.", "dimension-display", "Text", "dimension-badge", "Picture");
        styles("Where you are looking: the way, the axis and the angles.", "direction", "Way and Angles", "facing-display", "Picture", "angle-display", "Exact Angles");
        styles("Where you stand within your chunk, and the region file it is saved in.", "chunk-position", "Chunk", "region-position", "Chunk and Region");
        styles("Where a portal from here leads to, by itself or side by side with where you are.", "portal-coords", "Other Side", "nether-converter", "Side by Side");
        styles("The weather where you are, and how long it has been like that.", "weather-display", "Now", "weather-forecast", "Forecast");
        styles("Your level and how much is missing to the next one, or all of it in points.", "experience-display", "Level", "level-progress", "Points");
        styles("Hunger and saturation, in numbers or as bars.", "hunger-display", "Numbers", "saturation-bar", "Bars");
        styles("How long you can hold your breath. Only shown under water.", "air-display", "Text", "oxygen-bar", "Bar");
        styles("Hits you landed in a row without being hit, with your best if you like.", "combo-counter", "Text", "combo-streak", "With Your Best");
        styles("How far away your last hit was.", "reach-display", "Text", "last-reach", "Exact");
        styles("Your clicks per second: now, or with the most and the average.", "cps-counter", "Now", "cps-statistics", "Statistics");
        styles("How many arrows you carry, all together or by kind.", "arrow-counter", "All Together", "arrow-supply", "By Kind");
        styles("Shows from which side you were hit.", "hit-direction", "Wide", "damage-arc", "Slim Arc");
        styles("How far your next hit has charged up, as a bar or as a ring around the crosshair.", "attack-meter", "Bar", "attack-ring", "Ring");
        styles("A pulsing glow at the screen's edges on low health or a totem pop.", "health-vignette", "Glow", "low-health-pulse", "Crimson Pulse");
        styles("The color over players and mobs when they are hit, by anybody or only by you.", "hit-color", "Whoever Hits", "hit-flash-color", "Only My Hits");
        styles("How ripe the plant you look at is, on the HUD or right above it.", "crop-growth", "On the HUD", "crop-progress", "Above the Plant");
        styles("The borders of chunks, as thin lines of light or as translucent panes.", "chunk-borders", "Lines", "chunk-grid", "Panes");
        styles("How far it is to the highest block you can place, with a tint in the air there if you like.", "height-limit", "Text", "build-limit", "Tint in the Air");
        styles("How far away the block or creature you look at is.", "look-distance", "Text", "target-distance", "Exact");
        styles("Job and level of the villager you look at, and whether it restocks now.", "villager-info", "Card", "villager-badge", "Badge");
        styles("Health, speed and jump height of what you ride, or of the horse you look at.", "mount-stats", "What I Ride", "horse-stats", "Horses I See, Too");
        styles("Lists what you just picked up, or says it in lines that fade away.", "pickup-log", "List", "pickup-notifier", "Fading Lines");
        styles("Ender pearls, shields and everything else that has to wait before its next use.", "item-cooldowns", "Everything", "pearl-cooldown", "Ender Pearl", "shield-cooldown", "Shield");
        styles("How full the hive, composter, cauldron or respawn anchor you look at is.", "fill-level", "Everything", "beehive-info", "Hives With Bees");
        styles("Softly darkens the edges of the screen, like a lens.", "soft-vignette", "Steady", "focus-vignette", "Closes In");
        styles("Speed, sprinting and flying change your field of view less, or not at all.", "static-fov", "Not at All", "fov-scaler", "By Percent");
        styles("Bobbing for the camera and the hand: each by itself, or less of both by percent.", "view-bobbing", "Camera and Hand", "bob-scaler", "By Percent");
        styles("How full the open chest is, in words above it or as a small badge.", "container-summary", "Above Chests", "slot-counter", "Small Badge");
        together("Less or no shaking when you are hurt, and calmer explosions, lightning and dragons.", "hurt-camera", "when-hurt", "shake-scaler", "explosions");
        together("A sound of your choice when you hit something, and the pitch of the game's own. Only you hear it.", "hit-sound", "own-sound", "hit-sound-tuner", "game-sounds");
        together("Tells you before a tool or a piece of armor breaks, with a message or a banner.", "durability-alert", "message", "tool-break-warning", "banner");
        together("Tells you when a potion effect is about to end, and of poison, wither, slowness and weakness.", "effect-alert", "running-out", "debuff-warning", "harmful-effects");
        together("Shows saturation and what your food restores on the hunger bar, and frames as much of it as you have.", "saturation-overlay", "line-and-preview", "hunger-outline", "frame");
        // Its own way, see bar().
        OLD.put("action-bar-style", "action-bar");
    }

    private Merges() {}

    private static void styles(String about, String... pairs) { add(false, about, pairs); }
    private static void together(String about, String... pairs) { add(true, about, pairs); }

    private static void add(boolean together, String about, String... pairs) {
        String[] names = new String[pairs.length / 2], labels = new String[names.length];
        for (int i = 0; i < names.length; i++) {
            names[i] = pairs[2 * i];
            labels[i] = pairs[2 * i + 1];
            if (i > 0) OLD.put(names[i], names[0]);
        }
        ALL.put(names[0], new Merge(together, about, names, labels));
    }

    private static final Map<String, List<String>> FORMER = new HashMap<>();

    static { OLD.forEach((old, now) -> FORMER.merge(now, List.of(Features.plain(old)), (a, b) -> java.util.stream.Stream.concat(a.stream(), b.stream()).toList())); }

    /** What else a module was called, as letters only. */
    static List<String> former(String name) { return FORMER.getOrDefault(name, List.of()); }

    /** The option a setting of a former module has become. */
    static String option(String old, String setting) { return old + "-" + setting; }

    // ---- files from before ----
    /** settings: our config as JSON; modules: those of a profile or a code. Either may be missing. Says whether anything was old. */
    static boolean migrate(JsonObject settings, JsonObject modules) {
        JsonObject visuals = settings != null && settings.get("visuals") instanceof JsonObject v ? v : null;
        JsonObject hud = settings != null && settings.get("hud") instanceof JsonObject h ? h : null;
        JsonObject widgets = hud != null && hud.get("widgets") instanceof JsonObject w ? w : null;
        // Which of the former ones an entry looks like from now on.
        Map<String, String> took = new HashMap<>();
        boolean changed = false;
        for (Merge m : ALL.values())
            for (JsonObject all : new JsonObject[] {visuals, modules}) if (all != null) changed |= fold(all, m, took);
        for (JsonObject all : new JsonObject[] {visuals, modules})
            if (all != null) changed |= bar(all, widgets != null && widgets.get("action-bar-style") instanceof JsonObject at ? at : null);
        if (settings == null) return changed;

        if (widgets != null)
            for (Map.Entry<String, String> e : OLD.entrySet()) {
                JsonElement place = widgets.remove(e.getKey());
                if (place == null) continue;
                changed = true;
                if (!e.getKey().equals(took.get(e.getValue()))) continue;
                if (e.getValue().equals("direction")) hud.add("direction", place);
                else widgets.add(e.getValue(), place);
            }
        for (String list : List.of("favorites", "standalone", "recent", "visualsPaused"))
            if (settings.get(list) instanceof JsonArray names) changed |= rename(names);
        if (settings.get("tabOverrides") instanceof JsonObject tabs) changed |= rename(tabs, false);
        if (settings.get("notes") instanceof JsonObject notes) changed |= rename(notes, true);
        if (hud != null && hud.get("pins") instanceof JsonObject pins) changed |= rename(pins, false);
        return changed;
    }

    private static boolean on(JsonObject o) { return o != null && ProfileStore.flag(o, "active"); }

    private static boolean bound(JsonObject o) {
        return o != null && o.get("key") instanceof JsonPrimitive key && !key.getAsString().endsWith(".unknown") && !key.getAsString().isEmpty();
    }

    private static JsonObject options(JsonObject module) {
        if (module.get("settings") instanceof JsonObject options) return options;
        JsonObject options = new JsonObject();
        module.add("settings", options);
        return options;
    }

    private static final List<String> LOOK = List.of("scale", "opacity");

    /** What is on the HUD has both; an opacity by itself is an option like any other. */
    private static boolean hud(JsonObject options) { return LOOK.stream().allMatch(options::has); }

    private static boolean fold(JsonObject all, Merge m, Map<String, String> took) {
        JsonObject[] old = new JsonObject[m.names.length];
        int found = 0, on = 0, first = 0, keyed = 0;
        for (int i = 1; i < old.length; i++) {
            if (!(all.remove(m.names[i]) instanceof JsonObject o)) continue;
            old[i] = o;
            found++;
            if (on(o) && on++ == 0) first = i;
            if (bound(o) && keyed == 0) keyed = i;
        }
        if (found == 0) return false;
        JsonObject into = all.get(m.into()) instanceof JsonObject there ? there : new JsonObject(), options = options(into);
        boolean was = on(into);
        all.add(m.into(), into);
        if (!into.has("active")) into.addProperty("active", false);
        for (int i = 1; i < old.length; i++) {
            if (old[i] == null || !(old[i].get("settings") instanceof JsonObject given)) continue;
            for (Map.Entry<String, JsonElement> e : given.entrySet()) options.add(option(m.names[i], e.getKey()), e.getValue());
        }
        // The one that was on goes on; with none on, the one that somebody gave a key.
        int next = was ? 0 : on > 0 ? first : bound(into) ? 0 : keyed;
        if (m.together) {
            for (int i = 1; i < old.length; i++) if (on(old[i]) || i == next) options.addProperty(m.labels[i], true);
            if (next > 0) options.addProperty(m.labels[0], false);
        // Two of them on at once are only shown together by what shows everything.
        } else if (next > 0) options.addProperty("style", m.labels[on > 1 ? 0 : next]);
        if (next > 0) {
            into.addProperty("active", on > 0);
            JsonObject given = options(old[next]);
            if (hud(given) && (hud(options) || LOOK.stream().noneMatch(options::has))) for (String look : LOOK) options.add(look, given.get(look));
            took.put(m.into(), m.names[next]);
        }
        // The key moves along, unless there is one already.
        int from = next > 0 && bound(old[next]) ? next : keyed;
        if (from > 0 && !bound(into))
            for (String part : List.of("key", "modifiers", "toggleOnRelease")) if (old[from].has(part)) into.add(part, old[from].get(part));
        return true;
    }

    /** The styled action bar had a place of its own on the HUD; now it is moved like the rest of the game's HUD. */
    private static boolean bar(JsonObject all, JsonObject place) {
        if (!(all.remove("action-bar-style") instanceof JsonObject old)) return false;
        JsonObject into = all.get("action-bar") instanceof JsonObject there ? there : new JsonObject(), options = options(into);
        all.add("action-bar", into);
        if (old.get("settings") instanceof JsonObject given) {
            if (given.has("glass")) options.add("pane", given.get("glass"));
            if (given.has("shadow")) options.add("shadow", given.get("shadow"));
            if (on(old) && given.has("scale")) options.add("size", given.get("scale"));
        }
        if (on(old)) {
            options.addProperty("glass-style", true);
            options.addProperty("hide", false);
            into.addProperty("active", true);
            // Fractions of the screen before, pixels from its usual place now; meant for a window of the usual size.
            if (place != null && place.get("x") instanceof JsonPrimitive x && place.get("y") instanceof JsonPrimitive y) {
                options.addProperty("move-right", Math.clamp(Math.round((x.getAsFloat() - 0.5f) * 380), -300, 300));
                options.addProperty("move-down", Math.clamp(Math.round(y.getAsFloat() * 253 + 8.5f - 202), -200, 60));
            }
        } else if (!into.has("active")) into.addProperty("active", false);
        if (bound(old) && !bound(into))
            for (String part : List.of("key", "modifiers", "toggleOnRelease")) if (old.has(part)) into.add(part, old.get(part));
        return true;
    }

    private static boolean rename(JsonArray names) {
        JsonArray out = new JsonArray();
        boolean changed = false;
        for (JsonElement e : names) {
            String now = e.isJsonPrimitive() ? OLD.get(e.getAsString()) : null;
            changed |= now != null;
            JsonElement name = now == null ? e : new JsonPrimitive(now);
            if (!out.contains(name)) out.add(name);
        }
        if (!changed) return false;
        while (!names.isEmpty()) names.remove(names.size() - 1);
        names.addAll(out);
        return true;
    }

    private static boolean rename(JsonObject map, boolean join) {
        boolean changed = false;
        for (String key : List.copyOf(map.keySet())) {
            String now = OLD.get(key);
            if (now == null) continue;
            JsonElement value = map.remove(key);
            changed = true;
            if (!map.has(now)) map.add(now, value);
            else if (join && value.isJsonPrimitive() && map.get(now).isJsonPrimitive()) map.addProperty(now, map.get(now).getAsString() + " • " + value.getAsString());
        }
        return changed;
    }
}
