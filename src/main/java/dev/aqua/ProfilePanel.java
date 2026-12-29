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
import net.minecraft.client.gui.components.EditBox;

/** The profile list drawn inside the Settings tab. */
final class ProfilePanel {
    private static final int ROWS = 5;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ROOT)
        .withZone(ZoneId.systemDefault());

    private int row, maxRow;
    private boolean started;
    /** The action waiting for a second click. */
    private String confirming = "";

    void scroll(int step) {
        row = Math.clamp(row + step, 0, maxRow);
    }

    /** Forgets an overwrite or delete that was not confirmed. */
    void leave() { confirming = ""; }

    /** First click asks, second click acts. */
    private boolean confirmed(String action) {
        boolean yes = confirming.equals(action);
        confirming = yes ? "" : action;
        return yes;
    }

    void save(EditBox field) {
        String name = field.getValue().strip();
        if (!ProfileStore.valid(name)) {
            confirming = "";
            ProfileStore.notice = name.isEmpty() ? "Type a profile name first"
                : "Use letters, numbers, spaces, - and _ in profile names";
            return;
        }
        String old = ProfileStore.existing(name);
        if (old != null && !confirmed("save:" + old)) return;
        confirming = "";
        ProfileStore.save(old == null ? name : old);
    }

    void draw(HubScreen s, EditBox field, boolean focused) {
        if (!started) {
            started = true;
            ProfileStore.notice = "";
            ProfileStore.refresh();
        }
        String typed = field.getValue();
        s.box(142, 300, 600, 36, 8, Theme.pill(), focused ? Theme.specular() : Theme.edge());
        s.line(typed.isEmpty() && !focused ? "New profile name..." : typed + (focused ? "|" : ""), 154, 318, 16,
            typed.isEmpty() && !focused ? Theme.faint() : Theme.text(), 576);
        boolean overwrite = confirming.startsWith("save:");
        s.button(756, 300, 190, 36, overwrite ? "Confirm Overwrite" : "Save Current", overwrite, () -> save(field));
        s.button(956, 300, 190, 36, "Import Share Code", false, () -> {
            confirming = "";
            Share.paste(Dialog.preview(s));
        });

        String banner = ProfileStore.notice;
        if (overwrite) banner = "\"" + confirming.substring(5) + "\" already exists. Click again to replace it.";
        else if (!confirming.isEmpty()) banner = "This cannot be undone. Click Confirm to delete \"" + confirming.substring(7) + "\".";
        if (banner.isEmpty()) banner = "Saves modules, keybinds, Mod Hub mods, addons and single features, favorites, UI and HUD • Share copies it as a code without private data";
        s.fitted(banner, 644, 358, 14, Theme.dim(), 980);

        List<ProfileStore.Profile> all = ProfileStore.profiles;
        maxRow = Math.max(0, all.size() - ROWS);
        row = Math.min(row, maxRow);
        for (int i = 0; i < ROWS && row + i < all.size(); i++) card(s, field, all.get(row + i), 380 + i * 56);
        if (all.isEmpty()) s.centered("No profiles yet", 644, 500, 16, Theme.faint());
        if (maxRow > 0) s.box(1156, 380 + 232f * row / maxRow, 4, 40, 2, Theme.active(), Theme.edge());
    }

    private void card(HubScreen s, EditBox field, ProfileStore.Profile p, float y) {
        boolean readable = p.active() >= 0;
        s.box(142, y, 1004, 48, 12, Theme.pill(), Theme.specular());
        s.line(p.name(), 158, y + 16, 17, readable ? Theme.text() : Theme.faint(), 460);
        s.line((readable ? p.active() + (p.active() == 1 ? " module on" : " modules on") + (p.addons() == 0 ? "" : " • " + p.addons() + (p.addons() == 1 ? " addon" : " addons")) : "Unreadable file")
            + " • " + DATE.format(Instant.ofEpochMilli(p.saved())), 158, y + 35, 13, Theme.dim(), 460);
        // Picking a profile puts its name in the box, ready to save over.
        s.click(142, y, 490, 48, () -> field.setValue(p.name()));
        if (readable) {
            int servers = 0;
            for (String on : Config.data.serverProfiles.values()) if (on.equalsIgnoreCase(p.name())) servers++;
            s.button(640, y + 9, 112, 30, servers == 0 ? "Auto-Load..." : servers == 1 ? "On 1 server" : "On " + servers + " servers", servers > 0, () -> {
                confirming = "";
                s.serverList.setValue(String.join(", ", Dialog.Servers.of(p.name())));
                s.ask(new Dialog.Servers(p.name()));
            });
            s.button(760, y + 9, 80, 30, "Load", false, () -> {
                confirming = "";
                ProfileStore.load(p.name());
            });
            s.button(848, y + 9, 80, 30, "Share", false, () -> {
                confirming = "";
                ProfileStore.share(p.name());
            });
            s.button(936, y + 9, 100, 30, "Duplicate", false, () -> {
                confirming = "";
                ProfileStore.duplicate(p.name());
            });
        }
        boolean asking = confirming.equals("delete:" + p.name());
        s.button(1044, y + 9, 90, 30, asking ? "Confirm" : "Delete", asking, () -> {
            if (confirmed("delete:" + p.name())) {
                ProfileStore.delete(p.name());
                Config.data.serverProfiles.values().removeIf(p.name()::equalsIgnoreCase);
            }
        });
    }
}
