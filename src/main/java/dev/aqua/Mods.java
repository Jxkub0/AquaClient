package dev.aqua;

import java.util.ArrayList;
import java.util.List;

/** Placeholder data only. Replace with real modules when wiring up. */
final class Mods {
    static final String[] TABS = {"Favorites", "Combat", "Movement", "Render", "World", "Player", "Addons", "Settings"};

    static final class Mod {
        final String name;
        String tab, keyName = "None";
        boolean on, fav, players = true, monsters = true, walls;
        int mode, rotation;
        float range = 4.2f, aps = 14.5f;
        Mod(String name, String tab, boolean on) { this.name = name; this.tab = tab; this.on = on; }
    }

    static final List<Mod> ALL = new ArrayList<>();

    private static Mod add(String name, String tab, boolean on) {
        Mod m = new Mod(name, tab, on);
        ALL.add(m);
        return m;
    }

    static {
        Mod aura = add("KillAura", "Combat", true);
        aura.fav = true;
        aura.keyName = "R";
        add("AutoTotem", "Combat", true).fav = true;
        add("Flight", "Combat", true);
        add("Velocity", "Combat", true);
        for (String n : new String[] {"Criticals", "Speed", "Scaffold", "Jesus", "NoFall", "Esp", "AimAssist", "Offhand", "Aura"})
            add(n, "Combat", false);
        add("Sprint", "Movement", false);
        add("Fullbright", "Render", false);
        add("AutoTool", "World", false);
        add("AutoEat", "Player", false);
    }

    /** Name of the active module blocking m, or null. */
    static String lockedBy(Mod m) {
        if (!m.name.equals("Offhand") && !m.name.equals("Aura")) return null;
        return ALL.stream().anyMatch(o -> o.name.equals("KillAura") && o.on) ? "KillAura" : null;
    }
}
