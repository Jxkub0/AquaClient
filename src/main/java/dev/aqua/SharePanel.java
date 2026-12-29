/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** The Share & Backup page of the settings. */
final class SharePanel {
    private static final int ROWS = 3;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ROOT).withZone(ZoneId.systemDefault());
    private boolean started;
    private int row, maxRow;
    private String confirming = "";

    static String when(long at) { return DATE.format(Instant.ofEpochMilli(at)); }

    void scroll(int step) { row = Math.clamp(row + step, 0, maxRow); }

    void leave() { confirming = ""; }

    void draw(HubScreen s) {
        if (!started) {
            started = true;
            Share.notice = "";
            Share.refresh();
        }
        kind(s, 142, Share.Kind.CONFIG, "Shareable Config Code", "Layout, theme and module settings.", "Never your name, servers, keys or texts.", true);
        kind(s, 481, Share.Kind.HUD, "HUD Layout", "Only where widgets are and how they look.", "Module toggles and theme stay as they are.", true);
        kind(s, 820, Share.Kind.BACKUP, "Safe Config Backup", "Everything, keybinds and names included.", "For you alone: do not post it.", false);

        s.button(142, 432, 326, 36, "Import Code From Clipboard", true, () -> Share.paste(Dialog.preview(s)));
        s.button(481, 432, 326, 36, "Undo Last Import", false, Share::undo);
        s.button(820, 432, 200, 36, "Backup History", false, () -> s.ask(new Dialog.History()));
        s.button(1030, 432, 116, 36, "Refresh", false, Share::refresh);
        s.fitted(!confirming.isEmpty() ? "Click Confirm to delete " + confirming + ".txt" : !Share.notice.isEmpty() ? Share.notice
            : Share.undoable() ? "Undo Last Import brings back what you had before it" : "Every import first shows what it would change", 644, 486, 13, Theme.dim(), 980);

        List<Share.Saved> files = Share.files;
        maxRow = Math.max(0, files.size() - ROWS);
        row = Math.min(row, maxRow);
        for (int i = 0; i < ROWS && row + i < files.size(); i++) {
            Share.Saved f = files.get(row + i);
            float y = 502 + i * 50;
            s.box(142, y, 1004, 43, 12, Theme.pill(), Theme.edge());
            s.line(f.name() + ".txt", 158, y + 21, 16, Theme.text(), 420);
            s.line(DATE.format(Instant.ofEpochMilli(f.at())), 600, y + 21, 13, Theme.dim(), 200);
            s.button(816, y + 7, 200, 29, "Preview & Import", false, () -> {
                confirming = "";
                Share.open(f.name(), Dialog.preview(s));
            });
            boolean asking = confirming.equals(f.name());
            s.button(1028, y + 7, 106, 29, asking ? "Confirm" : "Delete", asking, () -> {
                if (asking) Share.delete(f.name());
                confirming = asking ? "" : f.name();
            });
        }
        if (files.isEmpty()) s.fitted("Your saved .txt files appear here (config/aqua_client_exports)", 644, 570, 15, Theme.faint(), 980);
        if (maxRow > 0) s.box(1156, 502 + 103f * row / maxRow, 4, 40, 2, Theme.active(), Theme.edge());
    }

    private void kind(HubScreen s, float x, Share.Kind kind, String title, String first, String second, boolean copy) {
        s.box(x, 306, 326, 114, 14, Theme.pill(), Theme.edge());
        s.line(title, x + 14, 324, 16, Theme.text(), 298);
        s.line(first, x + 14, 345, 12, Theme.dim(), 298);
        s.line(second, x + 14, 361, 12, Theme.dim(), 298);
        float w = copy ? 145 : 298;
        s.button(x + 14, 378, w, 32, "Save as .txt", false, () -> {
            s.fileName.setValue("");
            s.ask(new Dialog.FileName(kind));
        });
        if (copy) s.button(x + 167, 378, 145, 32, "Copy Code", false, () -> Share.copy(kind));
    }
}
