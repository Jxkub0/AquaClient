/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;

/** The Visuals tab: our own effects, plus the Meteor modules that already do a job a visual could do. */
final class Visuals {
    enum Group {
        HUD("HUD Widgets"), WORLD("World & Combat"), FIRST_PERSON("First Person"), ATMOSPHERE("Atmosphere");

        final String label;

        Group(String label) { this.label = label; }
    }

    static final String TAB = "Visuals";
    /** Changes are looked for this often, in ticks. */
    private static final int WATCH = 20;

    /** Meteor modules shown here as well; they also stay in their own tab. */
    private static final Map<String, Group> METEOR = new LinkedHashMap<>();
    private static final List<Visual> OWN = new ArrayList<>();
    private static boolean restored;
    private static int ticks;

    static {
        for (String name : List.of("block-selection", "esp", "storage-esp", "hole-esp", "nametags", "trajectories", "waypoints"))
            METEOR.put(name, Group.WORLD);
        for (String name : List.of("hand-view", "free-look", "zoom")) METEOR.put(name, Group.FIRST_PERSON);
        for (String name : List.of("ambience", "fullbright", "time-changer", "weather-changer", "no-render"))
            METEOR.put(name, Group.ATMOSPHERE);
    }

    private Visuals() {}

    static void register() {
        OWN.addAll(List.of(new Keystrokes(), new InventoryView(), new TotemCounter(), new Direction(), new Hotkeys(),
            new JumpRings(), new TargetHalo(), new LightTrail(), new HitSparks(),
            new CustomFov(), new LowFire(),
            new Fireflies(), new Drift(), new ColorGrading(), new MotionBlur()));
        for (Visual v : OWN) Modules.get().add(v);
    }

    // ---- the tab ----
    /** The group this module is listed under, or null if it is not a visual. */
    static Group groupOf(Module m) { return m instanceof Visual v ? v.group : METEOR.get(m.name); }

    static List<String> groups() {
        List<String> names = new ArrayList<>();
        names.add("All");
        for (Group g : Group.values()) names.add(g.label);
        return names;
    }

    static String caption(Module m) {
        Group g = groupOf(m);
        return g == null ? Bridge.source(m) : m instanceof Visual ? g.label : g.label + " • Meteor";
    }

    /** Ours first within each group. */
    static List<Module> find(String group, String query) {
        String q = query.strip().toLowerCase(Locale.ROOT);
        return Modules.get().getAll().stream()
            // A visual moved to another tab leaves this one; a module moved here from elsewhere has no group.
            .filter(m -> Bridge.tabOf(m).equals(TAB) || !(m instanceof Visual) && METEOR.containsKey(m.name))
            .filter(m -> group.equals("All") || groupOf(m) != null && groupOf(m).label.equals(group))
            .filter(m -> (m.title + "\n" + m.name + "\n" + m.description + "\n" + caption(m)).toLowerCase(Locale.ROOT).contains(q))
            .sorted(Comparator.comparingInt((Module m) -> groupOf(m) == null ? 99 : groupOf(m).ordinal())
                .thenComparing(m -> !(m instanceof Visual)).thenComparing(m -> m.title))
            .toList();
    }

    // ---- saving ----
    /** Runs every client tick: restores the saved state once Meteor is up, then saves whatever changes. */
    static void tick() {
        if (Modules.get() == null) return;
        if (!restored) {
            restored = true;
            restore();
        } else if (++ticks % WATCH == 0 && !snapshot().equals(Config.data.visuals)) Config.save();
    }

    /** Puts the live state into the config, just before that is written. */
    static void capture() { if (restored) Config.data.visuals = snapshot(); }

    private static JsonObject snapshot() {
        JsonObject all = new JsonObject();
        for (Visual v : OWN) {
            JsonObject o = ProfileStore.state(v);
            JsonObject options = new JsonObject();
            for (SettingGroup group : v.settings)
                for (Setting<?> s : group) {
                    Tag value = s.toTag().get("value");
                    if (value != null) options.add(s.name, NbtOps.INSTANCE.convertTo(JsonOps.INSTANCE, value));
                }
            o.add("settings", options);
            all.add(v.name, o);
        }
        return all;
    }

    private static void restore() {
        JsonObject saved = Config.data.visuals;
        applySettings();
        for (Visual v : OWN) {
            if (!(saved.get(v.name) instanceof JsonObject o)) continue;
            try {
                ProfileStore.bind(v, o);
                if (ProfileStore.flag(o, "active")) v.enable();
            } catch (RuntimeException e) {
                System.err.println("[Aqua] visual " + v.name + " not restored: " + e);
            }
        }
    }

    /** Takes the options, but not what is switched on, over from the config. */
    static void applySettings() {
        for (Visual v : OWN) {
            if (!(Config.data.visuals.get(v.name) instanceof JsonObject o) || !(o.get("settings") instanceof JsonObject options))
                continue;
            for (SettingGroup group : v.settings)
                for (Setting<?> s : group) {
                    JsonElement value = options.get(s.name);
                    if (value == null || value.isJsonNull()) continue;
                    try {
                        CompoundTag tag = new CompoundTag();
                        tag.put("value", JsonOps.INSTANCE.convertTo(NbtOps.INSTANCE, value));
                        s.fromTag(tag);
                    } catch (RuntimeException e) {
                        System.err.println("[Aqua] visual setting " + v.name + "/" + s.name + " skipped: " + e);
                    }
                }
        }
    }
}
