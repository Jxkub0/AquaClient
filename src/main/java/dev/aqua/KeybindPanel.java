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
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import net.minecraft.client.gui.components.EditBox;

/** The keybind list drawn inside the Settings tab. */
final class KeybindPanel {
    private static final int ROWS = 6;
    private static final float TOP = 380, PITCH = 47;

    private boolean showAll, confirming;
    private int row, maxRow;
    private String lastQuery = "";

    void scroll(int step) { row = Math.clamp(row + step, 0, maxRow); }

    /** Forgets a half-finished reset. */
    void leave() { confirming = false; }

    private static void resetAll() {
        for (Module m : Modules.get().getAll()) m.keybind.reset();
    }

    /** A key that can be changed here. then: what to tell once it was, or null. */
    private record Entry(String title, String where, Keybind bind, Runnable then) {}

    /** The keys of the client itself come first, whatever is picked. */
    private List<Entry> find(String query) {
        String q = query.strip().toLowerCase(Locale.ROOT);
        List<Entry> out = new ArrayList<>();
        String yields = AquaMenu.yields();
        ours(out, q, "Aqua Menu", yields == null ? "Aqua Client • opens and closes it" : "Off: " + yields + " has this key", AquaMenu.KEY);
        ours(out, q, "Quick Search", "Aqua Client • in every menu of ours", QuickSearch.KEY);
        ours(out, q, "Panic Key", "Aqua Client • hides everything", Panic.KEY);
        Modules.get().getAll().stream()
            .filter(m -> showAll || m.keybind.isSet())
            .filter(m -> matches(m.title + "\n" + m.name, m.keybind, q))
            .sorted(Comparator.comparing((Module m) -> m.title, String.CASE_INSENSITIVE_ORDER))
            .forEach(m -> out.add(new Entry(m.title, Bridge.tabOf(m) + " • " + Bridge.source(m), m.keybind, null)));
        return out;
    }

    private static void ours(List<Entry> out, String q, String title, String where, Keybind bind) {
        if (matches(title, bind, q)) out.add(new Entry(title, where, bind, Binds.then(bind)));
    }

    private static boolean matches(String names, Keybind bind, String q) {
        return (names + "\n" + (bind.isSet() ? bind.toString() : "")).toLowerCase(Locale.ROOT).contains(q);
    }

    void draw(HubScreen s, EditBox search, boolean focused) {
        String q = search.getValue();
        if (!q.equals(lastQuery)) {
            lastQuery = q;
            row = 0;
        }
        s.box(142, 300, 600, 36, 8, Theme.pill(), focused ? Theme.specular() : Theme.edge());
        s.line(q.isEmpty() && !focused ? "Search modules or keys..." : q + (focused ? "|" : ""), 154, 318, 16,
            q.isEmpty() && !focused ? Theme.faint() : Theme.text(), 576);
        s.button(756, 300, 180, 36, showAll ? "All Modules" : "Bound Only", showAll, () -> {
            showAll = !showAll;
            confirming = false;
            row = 0;
        });
        s.button(950, 300, 196, 36, confirming ? "Confirm Reset" : "Reset All Keybinds", confirming, () -> {
            if (confirming) resetAll();
            confirming = !confirming;
        });
        s.fitted(confirming ? "This clears the keybind of every module. Click Confirm Reset to go ahead."
            : "Rebind, then press any key • Esc cancels • Backspace or Delete clears", 644, 358, 14, Theme.dim(), 980);

        List<Entry> shown = find(q);
        maxRow = Math.max(0, shown.size() - ROWS);
        row = Math.min(row, maxRow);
        for (int i = 0; i < ROWS && row + i < shown.size(); i++) card(s, shown.get(row + i), TOP + i * PITCH);
        if (shown.isEmpty())
            s.centered("No matching keybinds",
                644, 500, 16, Theme.faint());
        if (maxRow > 0) s.box(1156, TOP + (ROWS * PITCH - 47) * row / maxRow, 4, 40, 2, Theme.active(), Theme.edge());
    }

    private void card(HubScreen s, Entry m, float y) {
        boolean waiting = s.isBinding(m.bind);
        s.box(142, y, 1004, 40, 12, Theme.pill(), waiting ? Theme.specular() : Theme.edge());
        s.line(m.title, 158, y + 20, 16, Theme.text(), 330);
        s.line(m.where, 510, y + 20, 13, Theme.dim(), 220);
        s.box(750, y + 6, 210, 28, 8, Theme.pill(), Theme.edge());
        s.fitted(m.bind.isSet() ? m.bind.toString() : "None", 855, y + 20, 14,
            m.bind.isSet() ? Theme.text() : Theme.faint(), 194);
        s.button(974, y + 6, 160, 28, waiting ? "Press a key..." : "Rebind", waiting, () -> {
            confirming = false;
            s.bind(m.bind, m.then);
        });
    }
}
