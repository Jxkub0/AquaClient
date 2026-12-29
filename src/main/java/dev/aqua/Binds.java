/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import meteordevelopment.meteorclient.settings.KeybindSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.misc.input.KeyBinds;

/** Who else is on the same key. */
final class Binds {
    /** bind: null for a key that is not ours to change here. */
    record Use(String name, Keybind bind) {}

    private static final int EVERY = 10;
    private static Map<Module, String> clashes = Map.of();
    private static long checked = -EVERY;

    private Binds() {}

    /** The names of what shares m's key, or null. */
    static String clash(Module m) {
        if (HudOverlay.stamp() - checked >= EVERY) {
            checked = HudOverlay.stamp();
            clashes = find();
        }
        return clashes.get(m);
    }

    static void recheck() { checked = -EVERY; }

    private static Map<Module, String> find() {
        Map<String, List<Module>> keys = new HashMap<>();
        for (Module m : Modules.get().getAll())
            // Of Meteor's and Yart's version of a visual only one is ever in use.
            if (m.keybind.isSet() && Visuals.available(m)) keys.computeIfAbsent(m.keybind.toString(), k -> new ArrayList<>()).add(m);
        Map<Module, String> out = new HashMap<>();
        for (List<Module> same : keys.values())
            for (Module m : same) {
                List<String> others = new ArrayList<>();
                for (Module other : same) if (other != m) others.add(other.title);
                if (Panic.KEY.isSet() && !m.keybind.hasMods() && Panic.KEY.key.equals(m.keybind.key)) others.add("Panic Key");
                if (AquaMenu.KEY.isSet() && !m.keybind.hasMods() && AquaMenu.KEY.key.equals(m.keybind.key) && AquaMenu.yields() == null) others.add("Aqua Menu");
                if (!m.keybind.hasMods() && m.keybind.key.getName().equals(KeyBinds.OPEN_GUI.saveString())) others.add("Open Menu");
                if (!others.isEmpty()) out.put(m, others.size() > 2 ? others.getFirst() + " +" + (others.size() - 1) : String.join(", ", others));
            }
        return out;
    }

    /** What else already is on the key that target would get, or null. */
    static Use taken(Keybind target, Keybind wanted) {
        if (!wanted.hasMods() && wanted.key.getName().equals(KeyBinds.OPEN_GUI.saveString())) return new Use("Open Menu", null);
        if (target != Panic.KEY && Panic.KEY.isSet() && !wanted.hasMods() && Panic.KEY.key.equals(wanted.key)) return new Use("Panic Key", Panic.KEY);
        if (target != AquaMenu.KEY && AquaMenu.KEY.isSet() && !wanted.hasMods() && AquaMenu.KEY.key.equals(wanted.key)) return new Use("Aqua Menu", AquaMenu.KEY);
        // It only works in our menus, where no module listens.
        if (target == QuickSearch.KEY) return null;
        for (Module m : Modules.get().getAll())
            if (m.keybind != target && m.keybind.isSet() && Visuals.available(m) && m.keybind.toString().equals(wanted.toString()))
                return new Use(m.title, m.keybind);
        return null;
    }

    /** What has to be told once a key of ours has changed; null for that of a module. */
    static Runnable then(Keybind bind) { return bind == Panic.KEY ? Panic::rebound : bind == AquaMenu.KEY ? AquaMenu::rebound : bind == QuickSearch.KEY ? QuickSearch::rebound : null; }

    interface Told { void bind(String what, String key, boolean on); }

    /** Every key in use: ours, those of modules, and those that modules that are on have among their options. */
    static void each(Told to) {
        to.bind("Open Menu", KeyBinds.OPEN_GUI.getTranslatedKeyMessage().getString(), true);
        if (AquaMenu.KEY.isSet() && AquaMenu.yields() == null) to.bind("Aqua Menu", AquaMenu.KEY.toString(), true);
        if (QuickSearch.KEY.isSet()) to.bind("Quick Search", QuickSearch.KEY.toString(), true);
        if (Panic.KEY.isSet()) to.bind("Panic" + Panic.guarded(), Panic.KEY.toString(), true);
        List<Module> all = new ArrayList<>(Modules.get().getAll());
        all.sort(java.util.Comparator.comparing(m -> m.title));
        for (Module m : all) {
            if (!Visuals.available(m)) continue;
            if (m.keybind.isSet()) to.bind(m.title, m.keybind.toString(), m.isActive());
            if (!m.isActive()) continue;
            for (SettingGroup group : m.settings)
                for (Setting<?> s : group)
                    if (s instanceof KeybindSetting key && key.get().isSet() && key.isVisible()) to.bind(m.title + ": " + s.title, key.get().toString(), true);
        }
    }
}
