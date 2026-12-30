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
import dev.aqua.Config.VisualSource;
import dev.aqua.n55.Nova;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;

/** The Visuals tab: our own effects, plus the Meteor modules that already do a job a visual could do. */
public final class Visuals {
    public enum Group {
        HUD("HUD Widgets"), MODELS("Models"), WORLD("World & Combat"), FIRST_PERSON("First Person"), ATMOSPHERE("Atmosphere"), INTERFACE("Interface"), SOCIAL("Discord");

        final String label;

        Group(String label) { this.label = label; }
    }

    static final String TAB = "Visuals";
    /** Meteor modules shown here as well; they also stay in their own tab. */
    private static final Map<String, Group> METEOR = new LinkedHashMap<>();
    /** The visuals that both sets have: ours or Meteor's, then Yart's. */
    private static final Map<String, String> SAME = Map.ofEntries(
        Map.entry("jump-rings", "jump-circles"), Map.entry("target-halo", "target-esp"), Map.entry("light-trail", "trails"),
        Map.entry("hit-sparks", "hit-particles"), Map.entry("custom-fov", "custom-fov-yart"), Map.entry("low-fire", "low-fire-yart"),
        Map.entry("fireflies", "fireflies-yart"), Map.entry("drift", "atmosphere"), Map.entry("color-grading", "color-grading-yart"),
        Map.entry("motion-blur", "motion-blur-yart"), Map.entry("block-selection", "block-highlight"), Map.entry("hole-esp", "hole-esp-yart"),
        Map.entry("hand-view", "view-model"), Map.entry("time-changer", "custom-sky"),
        Map.entry("waypoints", "waypoints-yart"), Map.entry("storage-esp", "storage-esp-yart"), Map.entry("block-esp", "block-esp-yart"),
        Map.entry("nametags", "name-tags"), Map.entry("trajectories", "trajectories-yart"), Map.entry("free-look", "free-look-yart"),
        Map.entry("fullbright", "gamma"), Map.entry("weather-changer", "weather"));
    /** Together these do the job of Meteor's ESP. */
    private static final List<String> ESP = List.of("player-esp", "mob-esp", "loot-esp", "heat-esp");
    private static final List<Visual> OWN = new ArrayList<>();
    /** Every one of ours, also those that this edition leaves out: they stay off and are in no list. */
    private static final Map<Class<?>, Visual> MADE = new java.util.IdentityHashMap<>();
    private static boolean restored;
    private static int ticks;

    static {
        for (String name : List.of("block-selection", "esp", "storage-esp", "block-esp", "hole-esp", "nametags", "trajectories", "waypoints"))
            METEOR.put(name, Group.WORLD);
        for (String name : List.of("hand-view", "free-look", "zoom")) METEOR.put(name, Group.FIRST_PERSON);
        for (String name : List.of("ambience", "fullbright", "time-changer", "weather-changer", "no-render"))
            METEOR.put(name, Group.ATMOSPHERE);
    }

    private Visuals() {}

    static void register() {
        OWN.addAll(List.of(new Keystrokes(), new InventoryView(), new TotemCounter(), new Heading(), new Hotkeys(),
            new JumpRings(), new TargetHalo(), new LightTrail(), new HitSparks(),
            new CustomFov(), new LowFire(), new Crosshair(), new Vignette(),
            new Fireflies(), new Drift(), new ColorGrading(), new MotionBlur(), new MusicHud(), new DiscordPresence()));
        OWN.addAll(Pill.all());
        OWN.addAll(List.of(new ClickRate(), new ReachPill(), new ComboPill(), new ItemCounter(), new ArmorStatus(), new EffectList(), new ToggleMove(),
            new CheatSheet()));
        OWN.addAll(Tweaks.all());
        OWN.addAll(Readouts.all());
        OWN.addAll(Tally.tallies());
        OWN.addAll(Supply.all());
        OWN.addAll(Widgets.all());
        OWN.addAll(Alert.all());
        OWN.addAll(ScreenMod.all());
        OWN.addAll(WorldMods.all());
        OWN.addAll(SlotMods.all());
        OWN.addAll(HandyMods.all());
        // After all others, so that those keep the places they have on the HUD.
        OWN.addAll(MoreHud.all());
        OWN.addAll(MoreMods.all());
        OWN.addAll(HudSet.all());
        OWN.addAll(CombatSet.all());
        OWN.addAll(WorldSet.all());
        OWN.addAll(InventorySet.all());
        OWN.addAll(CameraSet.all());
        Merger.merge(OWN);
        for (Visual v : OWN) MADE.put(v.getClass(), v);
        OWN.removeIf(v -> !Edition.has(v));
        // The game asks these about every player it draws, so they have to be there even where they are left out.
        List<Nova> yart = Nova.create();
        if (Edition.full()) OWN.addAll(yart);
        for (Visual v : OWN) {
            // Meteor would drop its own module for ours, and whoever asks for that one crashes. Its Discord presence is meant to go.
            if (!(v instanceof DiscordPresence) && Modules.get().get(v.name) != null) System.err.println("[Aqua] two modules are called " + v.name);
            Modules.get().add(v);
        }
    }

    /** One of ours, null before they are there. */
    static <T extends Visual> T own(Class<T> type) { return type.cast(MADE.get(type)); }

    // ---- the tab ----
    /** The group this module is listed under, or null if it is not a visual. */
    static Group groupOf(Module m) { return m instanceof Visual v ? v.group : METEOR.get(m.name); }

    static List<String> groups() {
        List<String> names = new ArrayList<>();
        names.add("All");
        for (Group g : Group.values())
            if (Modules.get().getAll().stream().anyMatch(m -> groupOf(m) == g && listed(m))) names.add(g.label);
        return names;
    }

    static String caption(Module m) {
        Group g = groupOf(m);
        return g == null ? Bridge.source(m) : m instanceof Nova ? g.label + " • Yart" : m instanceof Visual ? g.label : g.label + " • Meteor";
    }

    /** Ours first within each group; for Yart all of its own and nothing else. */
    static List<Module> find(String group, String query) {
        String q = query.strip().toLowerCase(Locale.ROOT);
        return Modules.get().getAll().stream()
            // A visual moved to another tab leaves this one, but not Yart's menu; a module moved here from elsewhere has no group.
            .filter(m -> yart() ? m instanceof Nova : listed(m) && (Bridge.tabOf(m).equals(TAB) || !(m instanceof Visual) && METEOR.containsKey(m.name)))
            .filter(m -> group.equals("All") || groupOf(m) != null && groupOf(m).label.equals(group))
            .filter(m -> (m.title + "\n" + m.name + "\n" + m.description + "\n" + caption(m)).toLowerCase(Locale.ROOT).contains(q))
            .sorted(Comparator.comparingInt((Module m) -> groupOf(m) == null ? 99 : groupOf(m).ordinal())
                .thenComparing(m -> !(m instanceof Visual)).thenComparing(m -> m.title))
            .toList();
    }

    // ---- Meteor or Yart ----

    /** Null for what belongs to both: the HUD, Discord and those Meteor modules that Yart has no version of. */
    static VisualSource sourceOf(Module m) {
        if (m instanceof Nova) return VisualSource.YART;
        if (m instanceof Visual own && own.common() || m instanceof DiscordPresence || m instanceof Crosshair) return null;
        return m instanceof Visual || SAME.containsKey(m.name) || m.name.equals("esp") ? VisualSource.METEOR : null;
    }

    /** The letter on the module's card: what it runs on, or null if that is neither Meteor nor Yart. */
    static String badge(Module m) {
        if (sourceOf(m) != null) return sourceOf(m) == VisualSource.YART ? "Y" : "M";
        return !(m instanceof Visual) && m.addon == MeteorClient.ADDON ? "M" : null;
    }

    /** Whether the Visuals tab shows Yart's menu. That is only a view: what is on stays on. */
    static boolean yart() { return Edition.full() && Config.data.visualSource == VisualSource.YART; }

    /** Whether m is in the menu that the Visuals tab shows now. */
    private static boolean listed(Module m) { return m instanceof Nova == yart(); }

    /** What does the same as m in the other set; empty if nothing does. */
    static List<Module> counterparts(Module m) {
        if (m.name.equals("esp")) return there(ESP);
        if (ESP.contains(m.name)) return there(List.of("esp"));
        for (Map.Entry<String, String> pair : SAME.entrySet()) {
            if (pair.getKey().equals(m.name)) return there(List.of(pair.getValue()));
            if (pair.getValue().equals(m.name)) return there(List.of(pair.getKey()));
        }
        return List.of();
    }

    /** Not every edition has both sets. */
    private static List<Module> there(List<String> names) {
        return names.stream().map(name -> (Module) Modules.get().get(name)).filter(java.util.Objects::nonNull).toList();
    }

    /** Called whenever a module has been switched on: its counterpart goes off, as two that do the same are only in each other's way. */
    public static void makeWay(Module m) {
        // Meteor switches its own on before ours are there.
        if (OWN.isEmpty()) return;
        for (Module same : counterparts(m)) {
            if (same == m || !same.isActive()) continue;
            Toasts.expectOff(same);
            same.disable();
            Conflicts.replaced(same, m);
        }
    }

    static String label(VisualSource source) { return source == VisualSource.YART ? "Yart" : "Meteor"; }

    // ---- saving ----
    /** Runs every client tick: restores the saved state once Meteor is up, then saves whatever changes. */
    static void tick() {
        if (Modules.get() == null) return;
        if (!restored) {
            restored = true;
            restore();
            return;
        }
        own(MusicHud.class).tick();
        own(DiscordPresence.class).tick();
        // A few at a time, and only by their sum: writing one down to compare it took longer than drawing a frame.
        if (OWN.isEmpty()) return;
        if (sums == null) {
            sums = new int[OWN.size()];
            if (Config.outdated) Config.save();
            Backups.keep("start");
        }
        for (int i = 0; i < 7; i++) {
            int next = ++ticks % OWN.size(), sum = sum(OWN.get(next));
            if (sum == sums[next]) continue;
            boolean known = sums[next] != 0;
            sums[next] = sum;
            if (known) Config.save();
        }
    }

    private static int[] sums;

    /** Differs as soon as anything about it does; never 0. */
    private static int sum(Visual v) {
        int sum = v.isActive() ? 7 : 3;
        sum = 31 * sum + v.keybind.hashCode();
        sum = 31 * sum + (v.toggleOnBindRelease ? 1 : 0) + (v.chatFeedback ? 2 : 0) + (v.favorite ? 4 : 0);
        for (SettingGroup group : v.settings)
            for (Setting<?> s : group) {
                Object value = s.get();
                sum = 31 * sum + (value instanceof SettingColor c ? c.getPacked() * 2 + (c.rainbow ? 1 : 0) : value == null ? 0 : value.hashCode());
            }
        return sum == 0 ? 1 : sum;
    }

    /** Puts the live state into the config, just before that is written. */
    static void capture() { if (restored) Config.data.visuals = snapshot(); }

    private static JsonObject snapshot() {
        // What this edition does not have is kept for one that does.
        JsonObject all = Edition.full() ? new JsonObject() : Config.data.visuals.deepCopy();
        for (Visual v : OWN) all.add(v.name, state(v));
        return all;
    }

    private static JsonObject state(Visual v) {
        JsonObject o = ProfileStore.state(v);
        JsonObject options = new JsonObject();
        for (SettingGroup group : v.settings)
            for (Setting<?> s : group) {
                JsonElement value = value(s);
                if (value != null) options.add(s.name, value);
            }
        o.add("settings", options);
        return o;
    }

    /** Null if there is nothing to write down. */
    static JsonElement value(Setting<?> s) {
        Tag value = s.toTag().get("value");
        return value == null ? null : NbtOps.INSTANCE.convertTo(JsonOps.INSTANCE, value);
    }

    static void value(Setting<?> s, JsonElement value) {
        CompoundTag tag = new CompoundTag();
        tag.put("value", JsonOps.INSTANCE.convertTo(NbtOps.INSTANCE, value));
        s.fromTag(tag);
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
                        value(s, value);
                    } catch (RuntimeException e) {
                        System.err.println("[Aqua] visual setting " + v.name + "/" + s.name + " skipped: " + e);
                    }
                }
        }
    }
}
