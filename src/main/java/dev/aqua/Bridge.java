/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.addons.AddonManager;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;

/** Maps Meteor's modules and addons onto the Aqua tabs. */
final class Bridge {
    static final String[] TABS = {"Favorites", "Combat", "Movement", "Render", "Visuals", "World", "Player", "Addons", "Settings"};
    static final List<String> MOVABLE = List.of("Default", "Combat", "Movement", "Render", "Visuals", "World", "Player", "Addons");

    private Bridge() {}

    static String tabOf(Module m) {
        String moved = Config.data.tabOverrides.get(m.name);
        if (moved != null && MOVABLE.contains(moved) && !moved.equals("Default")) return moved;
        return home(m);
    }

    /** The tab a module of this name is in by default, or null if there is none. */
    static String homeOf(String name) {
        Module m = Modules.get().get(name);
        return m == null ? null : home(m);
    }

    private static String home(Module m) {
        if (m instanceof Visual) return Visuals.TAB;
        if (m.addon != null && m.addon != MeteorClient.ADDON) return "Addons";
        if (m.category == Categories.Combat) return "Combat";
        if (m.category == Categories.Movement) return "Movement";
        if (m.category == Categories.Render) return "Render";
        if (m.category == Categories.World) return "World";
        if (m.category == Categories.Player || m.category == Categories.Misc) return "Player";
        return "Addons";
    }

    static String source(Module m) {
        return m.addon == null || m.addon.name == null ? "Unknown" : m.addon.name;
    }

    static List<String> addons() {
        List<String> names = new ArrayList<>();
        names.add("All");
        for (MeteorAddon addon : AddonManager.ADDONS)
            if (addon.name != null && !(addon instanceof VisualsAddon)) names.add(addon.name);
        return names;
    }

    /** tab: null for all of them. both: also what belongs to the visual source that is not in use. */
    static List<Module> find(String tab, String addon, String query, boolean both) {
        String q = query.strip().toLowerCase(Locale.ROOT);
        return Modules.get().getAll().stream()
            .filter(m -> tab == null || (tab.equals("Favorites") ? Config.data.favorites.contains(m.name) : tabOf(m).equals(tab)))
            .filter(m -> !Features.withheld(m))
            .filter(m -> both || Visuals.available(m))
            .filter(m -> addon.equals("All") || source(m).equals(addon))
            .filter(m -> (m.title + "\n" + m.name + "\n" + m.description + "\n" + source(m))
                .toLowerCase(Locale.ROOT).contains(q))
            .sorted(Comparator.comparing((Module m) -> m.title, String.CASE_INSENSITIVE_ORDER))
            .toList();
    }
}
