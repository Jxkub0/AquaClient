/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.components.EditBox;

/** The addon list drawn inside the Settings tab. */
final class AddonBrowser {
    private boolean compatibleOnly = true;
    private int row, maxRow;
    private String shownFor = "";
    private boolean shownAll;
    private List<AddonStore.Addon> shownOf, shown = List.of();
    private final FeatureCards features = new FeatureCards();
    private final AddonSheet sheet = new AddonSheet();
    private String lastQuery = "";
    /** Getting the addons of a profile waits for a second click. */
    private boolean fetching;

    void show(AddonStore.Addon a) { sheet.show(a); }

    /** Whether the sheet of one addon covers the list. */
    boolean looking() { return sheet.open(); }

    /** From the sheet to the list; false if there was none. */
    boolean back() {
        if (!sheet.open()) return false;
        sheet.close();
        return true;
    }

    boolean key(int by) { return sheet.open() && sheet.key(by); }

    void release() { sheet.release(); }

    void scroll(int step) {
        if (sheet.open()) sheet.scroll(step);
        else row = Math.clamp(row + step, 0, maxRow);
    }

    /** Closes the sheet and forgets a download that was not confirmed. */
    void leave() {
        sheet.close();
        fetching = false;
        features.leave();
    }

    void draw(HubScreen s, EditBox search, boolean focused) {
        AddonStore.loadOnce();
        if (sheet.open()) {
            sheet.draw(s);
            return;
        }
        String q = search.getValue();
        if (!q.equals(lastQuery)) {
            lastQuery = q;
            row = 0;
        }
        s.box(142, 300, 600, 36, 8, Theme.pill(), focused ? Theme.specular() : Theme.edge());
        s.line(q.isEmpty() ? "Search addons and their features..." : q, 154, 318, 16, q.isEmpty() ? Theme.faint() : Theme.text(), 576);
        int updates = AddonUpdates.ready.isEmpty() ? 0 : AddonUpdates.ours().size();
        s.button(756, 300, updates > 0 ? 146 : 200, 36, compatibleOnly ? "26.3 Compatible" : "All", compatibleOnly, () -> {
            compatibleOnly = !compatibleOnly;
            row = 0;
        });
        if (updates > 0) s.button(912, 300, 130, 36, "Update All (" + updates + ")", true, AddonUpdates::all);
        s.button(updates > 0 ? 1052 : 970, 300, updates > 0 ? 94 : 176, 36, AddonStore.loading ? "Loading..." : "Refresh", false, AddonStore::refresh);

        boolean restart = AddonStore.installed.containsValue(false);
        String banner = AddonStore.notice;
        if (restart) banner = (banner.isEmpty() ? "" : banner + " • ") + "Restart Minecraft to load new addons";
        if (features.confirming()) banner = FeatureCards.WARNING;
        if (!banner.isEmpty()) {
            s.box(142, 345, 1004, 26, 10, Theme.active(), Theme.specular());
            s.fitted(banner, 644, 358, 14, Theme.text(), 980);
        } else if (!Features.missing.isEmpty()) missing(s);

        find(q);
        // Addons by that name first, then every single feature that fits.
        List<Features.Feature> parts = q.isBlank() ? List.of() : features.find(q, compatibleOnly);
        int addons = shown.size(), all = addons + parts.size();
        maxRow = Math.max(0, (all + 1) / 2 - 3);
        row = Math.min(row, maxRow);
        for (int i = 0; i < 6 && row * 2 + i < all; i++) {
            int at = row * 2 + i;
            float x = 142 + i % 2 * 507, y = 380 + i / 2 * 92;
            if (at < addons) card(s, shown.get(at), x, y);
            else features.card(s, parts.get(at - addons), x, y, 497, 84, s);
        }
        if (all == 0)
            s.centered(AddonStore.loading ? "Fetching addons..." : "No addon or feature found", 644, 500, 16, Theme.faint());
        if (maxRow > 0) s.box(1156, 380 + 228f * row / maxRow, 4, 40, 2, Theme.active(), Theme.edge());
    }

    /** Looked for again when something else was typed or the catalog is new. */
    private void find(String q) {
        if (q.equals(shownFor) && shownOf == AddonStore.addons && shownAll != compatibleOnly) return;
        shownFor = q;
        shownOf = AddonStore.addons;
        shownAll = !compatibleOnly;
        String needle = q.strip().toLowerCase(Locale.ROOT);
        shown = shownOf.stream().filter(a -> !compatibleOnly || a.compatible())
            .filter(a -> (a.name() + "\n" + a.author() + "\n" + a.description()).toLowerCase(Locale.ROOT).contains(needle)).toList();
    }

    /** The addons that the setup loaded last was made with and that are not here. */
    private void missing(HubScreen s) {
        List<Features.Missing> not = Features.missing;
        s.box(142, 345, 1004, 26, 10, Theme.active(), Theme.specular());
        s.line(fetching ? "Third-party code, not reviewed by Aqua. Click Confirm to download."
            : "This setup also uses " + not.getFirst().name() + (not.size() == 1 ? "" : " and " + (not.size() - 1) + " more") + ", not installed here", 158, 358, 14, Theme.text(), 700);
        s.button(890, 347, 140, 22, fetching ? "Confirm" : "Download Them", fetching, () -> {
            if (fetching) {
                for (Features.Missing m : not)
                    AddonStore.addons.stream().filter(a -> a.key().equals(m.key()) && Features.usable(a)).findFirst().ifPresent(a -> Features.fetch(m, a));
                Features.missing = List.of();
            }
            fetching = !fetching;
        });
        s.button(1040, 347, 96, 22, "Not Now", false, () -> {
            fetching = false;
            Features.missing = List.of();
        });
    }

    /** The whole card opens the sheet; installing is done there, with everything about the addon in view. */
    private void card(HubScreen s, AddonStore.Addon a, float x, float y) {
        float over = s.hover("card", a.key(), x, y, 497, 84);
        if (over > 0.01f) s.glow(x, y, 497, 84, 12, Theme.alpha(Theme.accent(), over * 0.6f));
        s.box(x, y, 497, 84, 12, Theme.blend(Theme.pill(), Theme.active(), over * 0.6f), Theme.blend(Theme.edge(), Theme.specular(), 0.5f + over / 2));
        Boolean loaded = AddonStore.installed.get(a.key());
        AddonStore.Progress p = AddonStore.progress.get(a.key());
        var chosen = loaded == null ? null : Features.chosen(a.key());
        boolean update = AddonUpdates.of(a) != null;
        String status = p != null && p.stage() == AddonStore.Stage.VERIFYING ? "Verifying" : p != null && p.stage() == AddonStore.Stage.DOWNLOADING ? Math.round(p.fraction() * 100) + "%"
            : update ? "Update Ready" : loaded == null ? !a.compatible() ? "Not " + AddonStore.GAME : a.url().isEmpty() ? "No release" : "Preview" : !loaded ? "Restart Required"
            : chosen == null ? "Installed" : chosen.isEmpty() ? "Turned Off" : chosen.size() == 1 ? "1 in use" : chosen.size() + " in use";
        s.line(a.name(), x + 14, y + 18, 17, Theme.text(), 340);
        s.line("by " + a.author() + " • " + a.version() + " • " + a.parts().size() + (a.parts().size() == 1 ? " feature" : " features") + (a.verified() ? " • Verified" : ""),
            x + 14, y + 41, 13, Theme.dim(), 340);
        s.line(a.description().isBlank() ? "No description" : a.description(), x + 14, y + 64, 13, Theme.faint(), 465);
        float w = 122, bx = x + 363, by = y + 10;
        s.box(bx, by, w, 28, 14, Theme.blend(Theme.pill(), Theme.active(), over), update ? Theme.specular() : Theme.edge());
        if (p != null && p.stage() == AddonStore.Stage.DOWNLOADING) s.box(bx + 2, by + 2, Math.max(24, 118 * Math.clamp(p.fraction(), 0, 1)), 24, 12, Theme.alpha(Theme.accent(), 0.35f), 0);
        s.fitted(status.equals("Preview") ? "Preview  ›" : status, bx + w / 2, by + 14, 13, a.compatible() ? Theme.text() : Theme.dim(), w - 14);
        if (update) AquaMenu.dot(s, bx + w - 5, by + 4);
        s.click(x, y, 497, 84, () -> show(a));
    }
}
