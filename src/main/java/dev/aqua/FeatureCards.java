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
import meteordevelopment.meteorclient.systems.modules.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** What a search for a feature found, as cards with a button for just that feature. The Mod Hub and the addon list share them. */
final class FeatureCards {
    static final String WARNING = "Third-party code, not reviewed by Aqua. The whole addon is downloaded, but only this feature is switched on.";
    private static final float BUTTON = 186;

    private String confirming = "", typed = "";
    private boolean compatible;
    private List<AddonStore.Addon> catalog;
    private List<Features.Feature> found = List.of();

    /** Looked for again when something else was typed, or once the catalog is here. */
    List<Features.Feature> find(String query, boolean compatibleOnly) {
        if (query.equals(typed) && compatible == compatibleOnly && catalog == AddonStore.addons) return found;
        typed = query;
        compatible = compatibleOnly;
        catalog = AddonStore.addons;
        confirming = "";
        return found = Features.find(query, compatibleOnly);
    }

    /** After something was installed or an addon got used as a whole. */
    void again() { catalog = null; }

    boolean confirming() { return !confirming.isEmpty(); }

    void leave() { confirming = ""; }

    /** back: where the settings of a module lead back to. */
    void card(GlassScreen s, Features.Feature f, float x, float y, float w, float h, Screen back) {
        Module m = f.module();
        boolean on = m != null ? m.isActive() : f.element() != null && Features.shown(f.element());
        float lit = s.eased("feature", f.key(), on ? 1 : 0), over = s.hover("mod", f.key(), x, y, w, h);
        if (lit > 0.01f) s.glow(x, y, w, h, 12, Theme.alpha(Theme.accent(), lit * 0.7f));
        s.box(x, y, w, h, 12, Theme.blend(Theme.pill(), Theme.active(), Math.max(lit * 0.6f, over * 0.4f)), Theme.blend(Theme.edge(), Theme.specular(), Math.max(lit, over * 0.5f)));
        float text = w - BUTTON - 42;
        if (m != null) s.icon("Favorites", x + 13, y + h * (h < 56 ? 0.34f : 0.27f), Config.data.favorites.contains(m.name) ? Theme.accent() : Theme.alpha(Theme.text(), 0.25f));
        float indent = m != null ? 20 : 0;
        if (h < 56) {
            // Two lines have to do.
            s.line(f.title(), x + 14 + indent, y + h * 0.31f, 15, Theme.text(), text - indent);
            s.line(status(f) + (f.about().isEmpty() ? "" : " • " + f.about()), x + 14, y + h * 0.73f, 12, Theme.blend(Theme.dim(), Theme.text(), lit), text);
        } else s.line(f.title(), x + 14 + indent, y + h * 0.24f, 16, Theme.text(), text - indent);
        if (h >= 56) s.line("from " + f.bundle() + " • " + status(f), x + 14, y + h * 0.51f, 13, Theme.blend(Theme.blend(Theme.dim(), Theme.accent(), 0.35f), Theme.text(), lit), text);
        if (h >= 56) s.line(f.about().isEmpty() ? "No description" : f.about(), x + 14, y + h * 0.78f, 12, Theme.blend(Theme.faint(), Theme.text(), lit * 0.8f), text);

        float bx = x + w - BUTTON - 14, tall = Math.min(34, h - 10), by = y + (h - tall) / 2;
        String label = label(f);
        Runnable action = action(f);
        boolean lively = action != null;
        if (m != null) {
            s.click(x, y, w, h, action, () -> Minecraft.getInstance().gui.setScreen(HubScreen.of(m, back)));
            s.click(x + 4, y + 4, 28, 28, () -> {
                if (!Config.data.favorites.remove(m.name)) Config.data.favorites.add(m.name);
                Config.save();
            });
        }
        AddonStore.Progress p = f.addon() == null ? null : AddonStore.progress.get(f.addon().key());
        s.box(bx, by, BUTTON, tall, 12, Theme.blend(Theme.pill(), Theme.active(), lively && s.hovered(bx, by, BUTTON, tall) ? 1 : 0), lively ? Theme.specular() : Theme.edge());
        if (p != null && p.stage() == AddonStore.Stage.DOWNLOADING)
            s.box(bx + 2, by + 2, (BUTTON - 4) * Math.clamp(p.fraction(), 0, 1), tall - 4, 10, Theme.alpha(Theme.accent(), 0.35f), 0);
        s.fitted(label, bx + BUTTON / 2, by + tall / 2, 13, lively ? Theme.text() : Theme.dim(), BUTTON - 14);
        if (lively) s.click(bx, by, BUTTON, tall, action);
    }

    private static String status(Features.Feature f) {
        Module m = f.module();
        if (m != null) {
            if (m.isActive()) return Features.alone(m) ? "On by itself" : "On";
            return Conflicts.blocker(m) != null ? "Locked by " + Conflicts.blocker(m).title : Features.withheld(m) ? "Not in use" : "Off";
        }
        if (f.element() != null) return Features.shown(f.element()) ? "HUD element, on" : "HUD element, off";
        String kind = f.hud() ? "HUD element, " : "";
        if (Features.waiting(f)) return kind + "ready after a restart";
        if (AddonStore.installed.containsKey(f.addon().key())) return kind + "restart needed";
        return kind + (Features.usable(f.addon()) ? "not downloaded" : "not for " + AddonStore.GAME);
    }

    private String label(Features.Feature f) {
        Module m = f.module();
        if (m != null) return m.isActive() ? "Turn Off" : "Enable This Feature Only";
        if (f.element() != null) return Features.shown(f.element()) ? "Turn Off" : "Enable This Feature Only";
        AddonStore.Addon a = f.addon();
        AddonStore.Progress p = AddonStore.progress.get(a.key());
        if (Features.waiting(f)) return "On After Restart";
        if (AddonStore.installed.containsKey(a.key())) return "Enable This Feature Only";
        if (!a.compatible()) return "Not " + AddonStore.GAME;
        if (a.url().isEmpty()) return "No release";
        if (p != null && p.stage() == AddonStore.Stage.VERIFYING) return "Verifying";
        if (p != null && p.stage() == AddonStore.Stage.DOWNLOADING)
            return p.fraction() > 0 ? Math.round(p.fraction() * 100) + "%" : String.format(Locale.ROOT, "%.1f MB", p.bytes() / 1048576f);
        return confirming.equals(f.key()) ? "Confirm Download" : p != null ? "Retry" : "Install This Feature Only";
    }

    /** Null while there is nothing to do. */
    private Runnable action(Features.Feature f) {
        Module m = f.module();
        if (m != null) return m.isActive() ? () -> Features.disable(m) : () -> {
            Features.enable(m);
            Toasts.recall(m);
        };
        if (f.element() != null) return Features.shown(f.element()) ? () -> Features.hide(f.element()) : () -> Features.show(f.element());
        AddonStore.Progress p = AddonStore.progress.get(f.addon().key());
        if (!Features.usable(f.addon()) || Features.waiting(f) || p != null && p.stage() != AddonStore.Stage.FAILED) return null;
        return () -> {
            if (!AddonStore.installed.containsKey(f.addon().key()) && !confirming.equals(f.key())) {
                confirming = f.key();
                return;
            }
            confirming = "";
            Features.install(f);
        };
    }
}
