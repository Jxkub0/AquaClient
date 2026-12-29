/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import dev.aqua.mixin.SettingAccessor;
import java.util.ArrayList;
import java.util.List;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IVisible;
import meteordevelopment.meteorclient.settings.ProvidedStringSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;

/** What one entry of the Mod Hub is made of, see Merges. Only the part that is wanted runs; the others hold nothing. */
final class Parts {
    final List<Visual> all = new ArrayList<>();
    private final Merges.Merge merge;
    /** One of the two is null. */
    private final Setting<String> style;
    private final List<Setting<Boolean>> with;
    private final boolean[] running;
    private boolean on;

    /** Takes the parts out of the list and their options into those of the host. */
    @SuppressWarnings("unchecked")
    Parts(Visual host, Merges.Merge merge, List<Visual> from) {
        this.merge = merge;
        String[] labels = merge.labels();
        running = new boolean[labels.length];
        for (String name : merge.names()) {
            Visual part = from.stream().filter(v -> v.name.equals(name)).findFirst().orElseThrow(() -> new IllegalStateException("No module " + name));
            from.remove(part);
            part.owner = this;
            all.add(part);
        }
        if (merge.together()) {
            style = null;
            with = new ArrayList<>();
            for (int i = 0; i < labels.length; i++)
                with.add(host.options().add(new BoolSetting.Builder().name(labels[i]).description(all.get(i).description).defaultValue(i == 0).onChanged(v -> sync()).build()));
        } else {
            with = null;
            style = host.options().add(new ProvidedStringSetting.Builder().name("style").description("How it is shown.").defaultValue(labels[0]).supplier(() -> labels)
                .onChanged(v -> sync()).build());
        }
        for (int i = 0; i < labels.length; i++) {
            int which = i;
            for (SettingGroup group : all.get(i).settings)
                for (Setting<?> s : group) {
                    if (all.get(i) instanceof HudVisual own && (s == own.scale || s == own.opacity)) continue;
                    SettingAccessor access = (SettingAccessor) s;
                    IVisible before = access.aqua$visible();
                    access.aqua$setVisible(() -> wanted(which) && (before == null || before.isVisible()));
                    if (i > 0) access.aqua$setName(Merges.option(merge.names()[i], s.name));
                    host.options().add(s);
                }
        }
    }

    private boolean wanted(int i) {
        if (with != null) return with.get(i).get();
        String[] labels = merge.labels();
        for (int k = 1; k < labels.length; k++) if (labels[k].equals(style.get())) return k == i;
        return i == 0;
    }

    boolean running(Visual part) { return running[all.indexOf(part)]; }

    void run(boolean run) {
        on = run;
        sync();
    }

    private void sync() {
        // Nothing to do while the options are still being put together.
        if (all.size() < running.length || with != null && with.size() < running.length) return;
        for (int i = 0; i < running.length; i++) if (running[i] && !(on && wanted(i))) {
            Visual part = all.get(i);
            MeteorClient.EVENT_BUS.unsubscribe(part);
            part.onDeactivate();
            running[i] = false;
        }
        for (int i = 0; i < running.length; i++) if (!running[i] && on && wanted(i)) {
            Visual part = all.get(i);
            running[i] = true;
            MeteorClient.EVENT_BUS.subscribe(part);
            part.onActivate();
        }
    }

    /** The part that is on the HUD right now, or null. */
    HudVisual shown() {
        for (int i = 0; i < running.length; i++) if (wanted(i) && all.get(i) instanceof HudVisual hud) return hud;
        return null;
    }

    HudVisual anyHud() {
        for (Visual part : all) if (part instanceof HudVisual hud) return hud;
        return null;
    }

    /** Picks the one that is on the HUD. */
    void appear() {
        for (int i = 0; i < running.length; i++) if (all.get(i) instanceof HudVisual) {
            if (with != null) with.get(i).set(true);
            else style.set(merge.labels()[i]);
            return;
        }
    }
}

/** For the HUD. Meteor keeps modules by their class, so each entry is a class of its own. */
abstract class Merged extends HudVisual {
    final Parts parts;

    Merged(List<Visual> from, String name) {
        super(name, Merges.ALL.get(name).about());
        parts = new Parts(this, Merges.ALL.get(name), from);
        home(parts.anyHud());
    }

    @Override public void onActivate() { parts.run(true); }
    @Override public void onDeactivate() { parts.run(false); }
    @Override boolean shows() { return parts.shown() != null; }
    @Override void appear() { parts.appear(); }

    @Override float width(Glass p, boolean preview) {
        HudVisual part = parts.shown();
        return part == null ? 0 : part.width(p, preview);
    }

    @Override float height(boolean preview) {
        HudVisual part = parts.shown();
        return part == null ? 0 : part.height(preview);
    }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        HudVisual part = parts.shown();
        if (part != null) part.draw(p, x, y, w, h);
    }
}

/** For what is not on the HUD in any of its styles. */
abstract class MergedTweak extends Tweak {
    private final Parts parts;

    MergedTweak(List<Visual> from, String name) {
        super(from.stream().filter(v -> v.name.equals(name)).findFirst().orElseThrow().group, name, Merges.ALL.get(name).about());
        parts = new Parts(this, Merges.ALL.get(name), from);
    }

    @Override public void onActivate() { parts.run(true); }
    @Override public void onDeactivate() { parts.run(false); }
}
