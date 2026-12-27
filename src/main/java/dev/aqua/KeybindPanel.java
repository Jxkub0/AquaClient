/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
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

    private List<Module> find(String query) {
        String q = query.strip().toLowerCase(Locale.ROOT);
        return Modules.get().getAll().stream()
            .filter(m -> showAll || m.keybind.isSet())
            .filter(m -> (m.title + "\n" + m.name + "\n" + (m.keybind.isSet() ? m.keybind.toString() : ""))
                .toLowerCase(Locale.ROOT).contains(q))
            .sorted(Comparator.comparing((Module m) -> m.title, String.CASE_INSENSITIVE_ORDER))
            .toList();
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

        List<Module> shown = find(q);
        maxRow = Math.max(0, shown.size() - ROWS);
        row = Math.min(row, maxRow);
        for (int i = 0; i < ROWS && row + i < shown.size(); i++) card(s, shown.get(row + i), TOP + i * PITCH);
        if (shown.isEmpty())
            s.centered(showAll || !q.isBlank() ? "No matching modules" : "No keybinds set • switch to All Modules to add one",
                644, 500, 16, Theme.faint());
        if (maxRow > 0) s.box(1156, TOP + (ROWS * PITCH - 47) * row / maxRow, 4, 40, 2, Theme.active(), Theme.edge());
    }

    private void card(HubScreen s, Module m, float y) {
        boolean waiting = s.isBinding(m.keybind);
        s.box(142, y, 1004, 40, 12, Theme.pill(), waiting ? Theme.specular() : Theme.edge());
        s.line(m.title, 158, y + 20, 16, Theme.text(), 330);
        s.line(Bridge.tabOf(m) + " • " + Bridge.source(m), 510, y + 20, 13, Theme.dim(), 220);
        s.box(750, y + 6, 210, 28, 8, Theme.pill(), Theme.edge());
        s.fitted(m.keybind.isSet() ? m.keybind.toString() : "None", 855, y + 20, 14,
            m.keybind.isSet() ? Theme.text() : Theme.faint(), 194);
        s.button(974, y + 6, 160, 28, waiting ? "Press a key..." : "Rebind", waiting, () -> {
            confirming = false;
            s.bind(m.keybind, null);
        });
    }
}
