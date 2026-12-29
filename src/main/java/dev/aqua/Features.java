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
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.hud.HudElement;
import meteordevelopment.meteorclient.systems.hud.HudElementInfo;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.fabricmc.loader.api.metadata.ModOrigin;

/**
 * Single features, whichever bundle they are in: our own, Yart, Meteor, an addon that is here or one from the catalog.
 * Each can be switched on by itself. From Yart that means without changing the visual source; an addon has to be
 * downloaded whole, as its author offers it, but then everything else in it stays off and out of the menu.
 */
final class Features {
    /** Exactly one of module, element (of Meteor's HUD) and addon (not here yet) is set. */
    record Feature(String title, String bundle, String about, Module module, HudElementInfo<?> element, AddonStore.Addon addon, boolean hud, int rank) {
        /** What a row or an animation remembers it by. */
        String key() { return module != null ? module.name : element != null ? "hud/" + element.name : addon.key() + "/" + title; }
    }

    private static final int MOST = 200;
    /** Of the addons asked for one feature: whose modules are whose. Empty for as long as there are none. */
    private static final Map<MeteorAddon, String> PARTIAL = new HashMap<>();
    /** Their modules that were not asked for. */
    private static final Set<Module> WITHHELD = new HashSet<>();
    private static boolean started;

    private Features() {}

    // ---- search ----
    /** Letters and digits only, so that "armor status", "Armor-Status" and "armorstatus" are the same. */
    static String plain(String s) {
        StringBuilder out = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = Character.toLowerCase(s.charAt(i));
            if (Character.isLetterOrDigit(c)) out.append(c);
        }
        return out.toString();
    }

    /** What was typed, ready to compare: "waypoints" also finds a "Waypoint HUD". */
    private record Query(String whole, String single, List<String> words) {
        static Query of(String typed) {
            List<String> words = new ArrayList<>();
            for (String word : typed.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+")) if (!word.isEmpty()) words.add(one(plain(word)));
            String whole = plain(typed);
            return new Query(whole, one(whole), words);
        }

        private static String one(String word) { return word.length() > 3 && word.endsWith("s") && !word.endsWith("ss") ? word.substring(0, word.length() - 1) : word; }

        /** 0 for the very name, more the further off it is, or -1. */
        int rank(String title, String about) {
            if (title.equals(whole) || title.equals(single) || title.length() == single.length() + 1 && title.startsWith(single) && title.endsWith("s")) return 0;
            if (title.startsWith(single)) return 1;
            if (title.contains(single)) return 2;
            boolean named = true, all = true;
            for (String word : words) {
                boolean in = title.contains(word);
                named &= in;
                all &= in || about.contains(word);
            }
            return words.isEmpty() ? -1 : named ? 3 : all ? 5 : -1;
        }
    }

    /** How well something fits what was typed, 0 is best; -1 if it does not. */
    static int rank(String typed, String title, String about) { return Query.of(typed).rank(plain(title), plain(about)); }

    /** The best matches first. */
    static List<Feature> find(String typed, boolean compatibleOnly) {
        Query q = Query.of(typed);
        List<Feature> found = new ArrayList<>();
        if (q.whole.isEmpty()) return found;
        Map<Module, Integer> ranks = new HashMap<>();
        for (Module m : Modules.get().getAll()) {
            int rank = q.rank(plain(m.title), plain(String.valueOf(m.description)));
            int name = q.rank(plain(m.name), "");
            if (name >= 0 && (rank < 0 || name < rank)) rank = name;
            // Whoever knows it by the name it had before it became a part of this one.
            for (String old : Merges.former(m.name)) {
                int former = q.rank(old, "");
                if (former >= 0 && (rank < 0 || former < rank)) rank = former;
            }
            if (rank >= 0) ranks.put(m, rank);
        }
        // Yart's Gamma is what Meteor calls Fullbright.
        for (Module m : List.copyOf(ranks.keySet()))
            if (ranks.get(m) <= 2) for (Module same : Visuals.counterparts(m)) ranks.merge(same, 4, Math::min);
        ranks.forEach((m, rank) -> found.add(new Feature(m.title, bundle(m), m.description == null ? "" : m.description, m, null, null, false, rank)));
        for (HudElementInfo<?> info : Hud.get().infos.values()) {
            int rank = q.rank(plain(info.title), plain(String.valueOf(info.description)));
            if (rank >= 0) found.add(new Feature(info.title, info.group == Hud.GROUP ? "Meteor Client" : info.group.title(), info.description == null ? "" : info.description, null, info, null, true, rank));
        }
        for (AddonStore.Addon a : AddonStore.addons) {
            // What is loaded is in the list of modules already.
            if (compatibleOnly && !usable(a) || Boolean.TRUE.equals(AddonStore.installed.get(a.key()))) continue;
            for (AddonStore.Part p : a.parts()) {
                int rank = q.rank(p.plain(), p.words());
                if (rank >= 0) found.add(new Feature(p.name(), a.name(), p.about(), null, null, a, p.hud(), rank));
            }
        }
        found.sort(Comparator.comparingInt(Feature::rank).thenComparing(f -> f.addon != null)
            .thenComparing(f -> f.addon != null && !usable(f.addon)).thenComparing(f -> f.addon == null ? 0 : -f.addon.stars())
            .thenComparing(Feature::title, String.CASE_INSENSITIVE_ORDER));
        return found.size() > MOST ? List.copyOf(found.subList(0, MOST)) : found;
    }

    static boolean usable(AddonStore.Addon a) { return a.compatible() && !a.url().isEmpty() || AddonStore.installed.containsKey(a.key()); }

    static String bundle(Module m) {
        if (Visuals.sourceOf(m) == Config.VisualSource.YART) return "Yart";
        if (m instanceof Visual) return "Aqua Client";
        return m.addon == MeteorClient.ADDON ? "Meteor Client" : Bridge.source(m);
    }

    // ---- one alone ----
    /** Whether this one is on without the rest of its bundle. */
    static boolean alone(Module m) { return Config.data.standalone.contains(m.name); }

    /** Switches one feature on, and nothing else of its bundle. */
    static void enable(Module m) {
        if (m.isActive() || Conflicts.deny(m)) return;
        String addon = PARTIAL.get(m.addon);
        if (addon != null) Config.data.addonFeatures.computeIfAbsent(addon, k -> new LinkedHashSet<>()).add(plain(m.name));
        if (addon != null) sort();
        if (!Visuals.available(m)) {
            // Two that do the same would only be in each other's way.
            for (Module same : Visuals.counterparts(m)) if (same.isActive()) {
                Toasts.expectOff(same);
                same.disable();
            }
            Config.data.standalone.add(m.name);
        }
        m.enable();
        Config.save();
    }

    /** Off, and back in its bundle. */
    static void disable(Module m) {
        if (m.isActive()) m.disable();
        Config.data.standalone.remove(m.name);
        Config.save();
    }

    // ---- Meteor's HUD ----
    static boolean shown(HudElementInfo<?> info) {
        if (!Hud.get().active) return false;
        for (HudElement e : Hud.get()) if (e.info == info && e.isActive()) return true;
        return false;
    }

    static void show(HudElementInfo<?> info) {
        Hud hud = Hud.get();
        HudElement there = null;
        for (HudElement e : hud) {
            if (e.info == info) there = e;
            // The HUD was off, and all of it is not what was asked for.
            else if (!hud.active && e.isActive()) e.toggle();
        }
        hud.active = true;
        if (there == null) hud.add(info, 8, 60);
        else if (!there.isActive()) there.toggle();
    }

    static void hide(HudElementInfo<?> info) { for (HudElement e : Hud.get()) if (e.info == info && e.isActive()) e.toggle(); }

    // ---- one out of an addon ----
    /** Downloads the addon for the sake of this feature; it is switched on after the restart. */
    static void install(Feature f) {
        AddonStore.Addon a = f.addon;
        if (AddonStore.installed.containsKey(a.key())) wanted(a.key(), f.title);
        else AddonStore.download(a, () -> {
            Config.data.addonFeatures.put(a.key(), new LinkedHashSet<>());
            wanted(a.key(), f.title);
        });
    }

    private static void wanted(String addon, String title) {
        Set<String> only = Config.data.addonFeatures.get(addon);
        if (only != null) only.add(plain(title));
        Config.data.featuresWaiting.add(addon + "/" + plain(title));
        Config.save();
    }

    static boolean waiting(Feature f) { return f.addon != null && Config.data.featuresWaiting.contains(f.addon.key() + "/" + plain(f.title)); }

    /** Everything in the addon from now on. */
    static void whole(String addon) { use(addon, null); }

    /** Only these of its features, none for an empty set, all for null. What is not in use goes off right away. */
    static void use(String key, Set<String> only) {
        MeteorAddon addon = here().get(key);
        if (only == null) {
            Config.data.addonFeatures.remove(key);
            PARTIAL.values().remove(key);
        } else {
            Config.data.addonFeatures.put(key, new LinkedHashSet<>(only));
            if (addon != null) PARTIAL.put(addon, key);
        }
        settle();
        Config.save();
    }

    private static void settle() {
        sort();
        for (Module m : List.copyOf(WITHHELD)) if (m.isActive()) {
            Toasts.expectOff(m);
            m.disable();
        }
    }

    /** After other settings were loaded. */
    static void sync() {
        if (!started || Modules.get() == null) return;
        PARTIAL.clear();
        Map<String, MeteorAddon> here = here();
        for (String key : Config.data.addonFeatures.keySet()) if (here.containsKey(key)) PARTIAL.put(here.get(key), key);
        settle();
    }

    // ---- all addons ----
    private static Map<String, MeteorAddon> here;
    private static final Pattern LISTED = Pattern.compile("[a-z0-9_.-]+/[a-z0-9_.-]+");

    /** Every addon that is loaded: by its place in the catalog if we downloaded it, otherwise by its mod id. */
    static Map<String, MeteorAddon> here() {
        if (here != null) return here;
        Map<String, MeteorAddon> found = new LinkedHashMap<>();
        for (EntrypointContainer<MeteorAddon> container : FabricLoader.getInstance().getEntrypointContainers("meteor", MeteorAddon.class)) {
            String id = container.getProvider().getMetadata().getId();
            if (id.equals("aquaclient") || id.equals("meteor-client")) continue;
            String key = "mod:" + id;
            ModOrigin origin = container.getProvider().getOrigin();
            if (origin.getKind() == ModOrigin.Kind.PATH) for (Path path : origin.getPaths()) {
                String listed = AddonStore.keyOf(path.getFileName().toString());
                if (listed != null) key = listed;
            }
            found.put(key, container.getEntrypoint());
        }
        return here = found;
    }

    /** What we know an addon of the catalog by if it is loaded, however it got here; otherwise its place in the catalog. */
    static String key(AddonStore.Addon a) {
        if (here().containsKey(a.key())) return a.key();
        for (Map.Entry<String, MeteorAddon> e : here().entrySet()) if (a.name().equalsIgnoreCase(e.getValue().name)) return e.getKey();
        return a.key();
    }

    static MeteorAddon loaded(AddonStore.Addon a) { return here().get(key(a)); }

    /** Whether others could get it, too. */
    static boolean listed(String key) { return LISTED.matcher(key).matches(); }

    /** For profiles and codes: which addons there are and how much of each is in use. */
    static JsonObject addons(boolean shared) {
        JsonObject out = new JsonObject();
        here().forEach((key, addon) -> {
            if (shared && !listed(key)) return;
            JsonObject o = new JsonObject();
            o.addProperty("name", addon.name);
            Set<String> only = chosen(key);
            o.addProperty("enabled", only == null || !only.isEmpty());
            if (only != null && !only.isEmpty()) {
                JsonArray names = new JsonArray();
                only.forEach(names::add);
                o.add("features", names);
            }
            out.add(key, o);
        });
        return out;
    }

    /** One that a profile or a code has and this computer has not. only: see use. */
    record Missing(String key, String name, Set<String> only) {}

    static volatile List<Missing> missing = List.of();

    /** Null for the whole addon. Files can be edited by hand and codes come from others: nothing here is taken as it is. */
    private static Set<String> only(JsonObject o) {
        if (!(o.get("enabled") instanceof JsonPrimitive on) || on.getAsBoolean()) {
            if (!(o.get("features") instanceof JsonArray names)) return null;
            Set<String> only = new LinkedHashSet<>();
            for (JsonElement e : names) if (e.isJsonPrimitive() && only.size() < 500) only.add(plain(e.getAsString()));
            only.remove("");
            return only.isEmpty() ? null : only;
        }
        return Set.of();
    }

    /** Puts the addons to use as they were; those that came later stay as they are. Says how many are not here. */
    static int apply(JsonObject addons) {
        List<Missing> not = new ArrayList<>();
        for (Map.Entry<String, JsonElement> e : addons.entrySet()) {
            if (!(e.getValue() instanceof JsonObject o)) continue;
            Set<String> only = only(o);
            if (here().containsKey(e.getKey())) {
                if (!Objects.equals(only, chosen(e.getKey()))) use(e.getKey(), only);
            } else if (listed(e.getKey()) && (only == null || !only.isEmpty()) && !AddonStore.installed.containsKey(e.getKey()))
                not.add(new Missing(e.getKey(), o.get("name") instanceof JsonPrimitive name ? AddonStore.plain(name.getAsString()) : e.getKey(), only));
        }
        missing = List.copyOf(not);
        return not.size();
    }

    /** Gets one that is missing, and then only for what it was used for. */
    static void fetch(Missing m, AddonStore.Addon a) {
        AddonStore.download(a, () -> use(a.key(), m.only));
    }

    static void compare(JsonObject addons, List<Share.Change> out) {
        for (Map.Entry<String, JsonElement> e : addons.entrySet()) {
            if (!(e.getValue() instanceof JsonObject o)) continue;
            Set<String> next = only(o);
            MeteorAddon addon = here().get(e.getKey());
            String name = "Addon • " + (addon != null ? addon.name : o.get("name") instanceof JsonPrimitive n ? AddonStore.plain(n.getAsString()) : e.getKey());
            if (addon == null) {
                if (listed(e.getKey())) out.add(new Share.Change(name, "not installed", says(next)));
            } else if (!Objects.equals(next, chosen(e.getKey()))) out.add(new Share.Change(name, says(chosen(e.getKey())), says(next)));
        }
    }

    static String says(Set<String> only) { return only == null ? "all of it" : only.isEmpty() ? "off" : only.size() == 1 ? "1 feature" : only.size() + " features"; }

    /** The features that were chosen from this addon, or null if it is used as a whole. */
    static Set<String> chosen(String addon) { return Config.data.addonFeatures.get(addon); }

    /** Part of an addon that was only wanted for something else in it. */
    static boolean withheld(Module m) { return WITHHELD.contains(m); }

    private static void sort() {
        WITHHELD.clear();
        if (PARTIAL.isEmpty()) return;
        for (Module m : Modules.get().getAll()) {
            String addon = PARTIAL.get(m.addon);
            Set<String> only = addon == null ? null : Config.data.addonFeatures.get(addon);
            if (only != null && only.stream().noneMatch(wanted -> is(m, wanted))) WITHHELD.add(m);
        }
    }

    /** The catalog reads the code, so it calls a module by the name of its class: "Ui Utils Module" for what the menu calls "UI Utils". */
    private static boolean is(Module m, String wanted) { return same(m.name, wanted) || same(m.title, wanted) || same(m.getClass().getSimpleName(), wanted); }

    private static boolean same(String name, String wanted) {
        String plain = plain(name);
        return plain.equals(wanted) || !plain.isEmpty() && bare(plain).equals(bare(wanted));
    }

    private static String bare(String plain) {
        String end = plain.endsWith("module") ? "module" : plain.endsWith("hud") ? "hud" : "";
        return plain.length() > end.length() ? plain.substring(0, plain.length() - end.length()) : plain;
    }

    /** Every client tick; the first one finds out which addons are only here for a part of them. */
    static void tick() {
        if (Modules.get() == null) return;
        if (!started) {
            started = true;
            start();
        }
        if (WITHHELD.isEmpty()) return;
        for (Module m : Modules.get().getActive().toArray(Module[]::new)) {
            if (!withheld(m)) continue;
            Toasts.expectOff(m);
            m.disable();
            Toasts.push("feature/" + m.name, m.title + " is off: only part of " + Bridge.source(m) + " is in use", Toasts.Kind.BAD);
        }
    }

    private static void start() {
        Config.Data d = Config.data;
        if (d.addonFeatures.isEmpty() && d.featuresWaiting.isEmpty()) return;
        Map<String, MeteorAddon> here = here();
        d.addonFeatures.keySet().forEach(key -> { if (here.containsKey(key)) PARTIAL.put(here.get(key), key); });
        sort();
        boolean changed = false;
        for (String wish : List.copyOf(d.featuresWaiting)) {
            int cut = wish.lastIndexOf('/');
            MeteorAddon addon = here.get(wish.substring(0, Math.max(0, cut)));
            // Not loaded yet, say because the download was put somewhere else for now.
            if (addon == null) continue;
            d.featuresWaiting.remove(wish);
            changed = true;
            start(addon, wish.substring(cut + 1));
        }
        if (changed) Config.save();
    }

    private static void start(MeteorAddon addon, String name) {
        for (Module m : Modules.get().getAll())
            if (m.addon == addon && is(m, name)) {
                if (!m.isActive() && !Conflicts.deny(m)) m.enable();
                Toasts.push("feature/" + m.name, m.title + " from " + addon.name + " is ready", Toasts.Kind.GOOD);
                return;
            }
        for (HudElementInfo<?> info : Hud.get().infos.values())
            if (same(info.name, name) || same(info.title, name)) {
                show(info);
                Toasts.push("feature/" + info.name, info.title + " from " + addon.name + " is ready", Toasts.Kind.GOOD);
                return;
            }
        Toasts.push("feature/" + name, addon.name + " calls that feature something else; look in the Addons tab", Toasts.Kind.BAD);
        // Better all of it than none.
        String key = PARTIAL.get(addon);
        if (key != null && Config.data.addonFeatures.get(key).size() <= 1) whole(key);
    }
}
