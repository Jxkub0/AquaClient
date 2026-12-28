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
    private String confirming = "", lastQuery = "";

    void scroll(int step) {
        row = Math.clamp(row + step, 0, maxRow);
    }

    /** Forgets a download that was not confirmed. */
    void leave() {
        confirming = "";
        features.leave();
    }

    void draw(HubScreen s, EditBox search, boolean focused) {
        AddonStore.loadOnce();
        String q = search.getValue();
        if (!q.equals(lastQuery)) {
            lastQuery = q;
            row = 0;
        }
        s.box(142, 300, 600, 36, 8, Theme.pill(), focused ? Theme.specular() : Theme.edge());
        s.line(q.isEmpty() ? "Search addons and their features..." : q, 154, 318, 16, q.isEmpty() ? Theme.faint() : Theme.text(), 576);
        s.button(756, 300, 200, 36, compatibleOnly ? "26.3 Compatible" : "All", compatibleOnly, () -> {
            compatibleOnly = !compatibleOnly;
            row = 0;
        });
        s.button(970, 300, 176, 36, AddonStore.loading ? "Loading..." : "Refresh", false, AddonStore::refresh);

        boolean restart = AddonStore.installed.containsValue(false);
        String banner = AddonStore.notice;
        if (restart) banner = (banner.isEmpty() ? "" : banner + " • ") + "Restart Minecraft to load new addons";
        if (!confirming.isEmpty()) banner = "Third-party code, not reviewed by Aqua. Click Confirm to download.";
        if (features.confirming()) banner = FeatureCards.WARNING;
        if (!banner.isEmpty()) {
            s.box(142, 345, 1004, 26, 10, Theme.active(), Theme.specular());
            s.fitted(banner, 644, 358, 14, Theme.text(), 980);
        }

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

    private void card(GlassScreen s, AddonStore.Addon a, float x, float y) {
        s.box(x, y, 497, 84, 12, Theme.pill(), Theme.specular());
        Boolean loaded = AddonStore.installed.get(a.key());
        AddonStore.Progress p = AddonStore.progress.get(a.key());
        var chosen = loaded == null ? null : Features.chosen(a.key());
        String status = loaded == null ? "Install" : !loaded ? "Restart Required" : chosen != null ? chosen.size() == 1 ? "1 feature in use" : chosen.size() + " features in use" : "Installed";
        s.line(a.name(), x + 14, y + 18, 17, Theme.text(), 340);
        s.line(a.author() + " • " + a.version() + " • " + status + (a.verified() ? " • Verified" : ""),
            x + 14, y + 41, 13, Theme.dim(), 340);
        s.line(a.description(), x + 14, y + 64, 13, Theme.faint(), 340 * Math.min(1.25f,
            Math.max(1, s.textWidth(a.description(), 13) / 340)));

        String label = "Download";
        boolean ready = false;
        if (chosen != null) label = "Use Whole Addon";
        else if (loaded != null) label = status;
        else if (!a.compatible()) label = "Not 26.3";
        else if (a.url().isEmpty()) label = "No release";
        else if (p != null && p.stage() == AddonStore.Stage.VERIFYING) label = "Verifying";
        else if (p != null && p.stage() == AddonStore.Stage.DOWNLOADING)
            label = p.fraction() > 0 ? Math.round(p.fraction() * 100) + "%"
                : String.format(Locale.ROOT, "%.1f MB", p.bytes() / 1048576f);
        else {
            ready = true;
            if (confirming.equals(a.key())) label = "Confirm";
            else if (p != null) label = "Retry";
        }
        float bx = x + 363, by = y + 12;
        s.box(bx, by, 122, 34, 12, (ready || chosen != null) && s.hovered(bx, by, 122, 34) ? Theme.active() : Theme.pill(),
            ready || chosen != null ? Theme.specular() : Theme.edge());
        if (p != null && p.stage() == AddonStore.Stage.DOWNLOADING)
            s.box(bx + 2, by + 2, 118 * Math.clamp(p.fraction(), 0, 1), 30, 10, Theme.alpha(Theme.accent(), 0.35f), 0);
        s.fitted(label, bx + 61, by + 17, 14, ready ? Theme.text() : Theme.dim(), 112);
        if (chosen != null) s.click(bx, by, 122, 34, () -> {
            Features.whole(a.key());
            features.again();
        });
        if (ready) s.click(bx, by, 122, 34, () -> {
            if (confirming.equals(a.key())) {
                confirming = "";
                AddonStore.download(a);
            } else confirming = a.key();
        });
    }
}
