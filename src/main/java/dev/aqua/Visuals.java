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
    private static boolean restored, adjusting;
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
        OWN.addAll(Nova.create());
        for (Visual v : OWN) {
            // Meteor would drop its own module for ours, and whoever asks for that one crashes. Its Discord presence is meant to go.
            if (!(v instanceof DiscordPresence) && Modules.get().get(v.name) != null) System.err.println("[Aqua] two modules are called " + v.name);
            Modules.get().add(v);
        }
    }

    // ---- the tab ----
    /** The group this module is listed under, or null if it is not a visual. */
    static Group groupOf(Module m) { return m instanceof Visual v ? v.group : METEOR.get(m.name); }

    static List<String> groups() {
        List<String> names = new ArrayList<>();
        names.add("All");
        for (Group g : Group.values())
            if (Modules.get().getAll().stream().anyMatch(m -> groupOf(m) == g && available(m))) names.add(g.label);
        return names;
    }

    static String caption(Module m) {
        Group g = groupOf(m);
        return g == null ? Bridge.source(m) : m instanceof Nova ? g.label + " • Yart" : m instanceof Visual ? g.label : g.label + " • Meteor";
    }

    /** Ours first within each group. */
    static List<Module> find(String group, String query, boolean both) {
        String q = query.strip().toLowerCase(Locale.ROOT);
        return Modules.get().getAll().stream()
            // A visual moved to another tab leaves this one; a module moved here from elsewhere has no group.
            .filter(m -> Bridge.tabOf(m).equals(TAB) || !(m instanceof Visual) && METEOR.containsKey(m.name))
            .filter(m -> both || available(m))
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

    static boolean available(Module m) {
        VisualSource source = sourceOf(m);
        return source == null || source == Config.data.visualSource || Config.data.standalone.contains(m.name);
    }

    /** Switches to the set m belongs to, if it is in the other one. */
    static void reach(Module m) { if (!available(m)) use(sourceOf(m)); }

    /** What takes over from m in the other set; empty if nothing does. */
    static List<Module> counterparts(Module m) {
        if (m.name.equals("esp")) {
            List<String> before = ESP.stream().filter(Config.data.visualsPaused::contains).toList();
            return (before.isEmpty() ? ESP : before).stream().map(Modules.get()::get).toList();
        }
        if (ESP.contains(m.name)) return List.of(Modules.get().get("esp"));
        for (Map.Entry<String, String> pair : SAME.entrySet()) {
            if (pair.getKey().equals(m.name)) return List.of(Modules.get().get(pair.getValue()));
            if (pair.getValue().equals(m.name)) return List.of(Modules.get().get(pair.getKey()));
        }
        return List.of();
    }

    /** What is on goes off and its counterpart on; what has none waits until you switch back. */
    static void use(VisualSource source) {
        if (source == Config.data.visualSource) return;
        Set<Module> off = new LinkedHashSet<>(), on = new LinkedHashSet<>();
        Set<String> paused = new LinkedHashSet<>();
        for (Module m : Modules.get().getAll()) {
            // Those behind Meteor's ESP only return along with it.
            if (sourceOf(m) == source && Config.data.visualsPaused.contains(m.name) && !ESP.contains(m.name)) on.add(m);
            if (!m.isActive() || sourceOf(m) != Config.data.visualSource) continue;
            off.add(m);
            List<Module> same = counterparts(m);
            if (same.isEmpty() || ESP.contains(m.name)) paused.add(m.name);
            on.addAll(same);
        }
        Config.data.visualSource = source;
        Config.data.visualsPaused = paused;
        off.forEach(Module::disable);
        on.forEach(Module::enable);
        Toasts.rebase();
        Toasts.push("visual-source", "Visuals: " + label(source), Toasts.Kind.INFO);
        Config.save();
    }

    static String label(VisualSource source) { return source == VisualSource.YART ? "Yart" : "Meteor"; }

    /** At the start and after a profile, what belongs to the other set hands over to its counterpart instead of just going off. */
    static void adjust() { adjusting = true; }

    /** Binds, commands and Meteor's own menu can still switch on a visual of the other set. */
    private static void settle() {
        boolean swap = adjusting;
        adjusting = false;
        if (!Config.data.standalone.isEmpty()) single();
        boolean settled = true;
        for (Module m : Modules.get().getActive()) settled &= available(m);
        if (settled && !swap) return;
        for (Module m : Modules.get().getActive().toArray(Module[]::new)) {
            if (available(m)) continue;
            Toasts.expectOff(m);
            List<Module> same = swap ? counterparts(m) : List.of();
            m.disable();
            same.forEach(Module::enable);
            if (same.isEmpty())
                Toasts.push("visual-source", m.title + " needs Visual Source: " + label(sourceOf(m)), Toasts.Kind.BAD);
        }
        if (swap) Toasts.rebase();
    }

    /** One that is on by itself makes room again for the one that does the same in the set in use, and is nothing special within its own set. */
    private static void single() {
        for (String name : List.copyOf(Config.data.standalone)) {
            Module m = Modules.get().get(name);
            boolean own = m == null || sourceOf(m) == null || sourceOf(m) == Config.data.visualSource;
            if (!own && !(m.isActive() && counterparts(m).stream().anyMatch(Module::isActive))) continue;
            Config.data.standalone.remove(name);
            if (!own) {
                Toasts.expectOff(m);
                m.disable();
            }
            Config.save();
        }
    }

    // ---- saving ----
    /** Runs every client tick: restores the saved state once Meteor is up, then saves whatever changes. */
    static void tick() {
        if (Modules.get() == null) return;
        if (!restored) {
            restored = true;
            restore();
            adjust();
            return;
        }
        settle();
        Modules.get().get(MusicHud.class).tick();
        Modules.get().get(DiscordPresence.class).tick();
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
        JsonObject all = new JsonObject();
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
