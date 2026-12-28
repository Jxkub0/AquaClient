/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Glass notification pills in the bottom-right corner. Any thread may push; everything else runs on the
 * render thread. They take no input, so they never get in the way of a click.
 */
public final class Toasts {
    enum Kind { GOOD, INFO, BAD }

    private static final class Toast {
        final String key, text;
        final Kind kind;
        /** Entry progress 0..1, and how long it has been fully readable. */
        float shown, heldMs, stayMs = HOLD_MS;
        /** Distance from its resting place at the bottom, eased as the stack moves. */
        float lift = Float.NaN;
        boolean leaving;

        Toast(String key, String text, Kind kind) {
            this.key = key;
            this.text = text;
            this.kind = kind;
        }
    }

    private static final int MAX = 5;
    /** More module changes than this in one tick are summed up in a single toast. */
    private static final int BURST = 3;
    private static final float H = 32, GAP = 7, MARGIN = 14, MAX_TEXT = 380, HOLD_MS = 2600, MOVE_MS = 220;

    private static final Glass GLASS = new Glass();
    private static final Queue<Toast> INBOX = new ConcurrentLinkedQueue<>();
    /** Newest first. */
    private static final List<Toast> LIVE = new ArrayList<>();
    private static long last = System.nanoTime();
    /** Modules that were on at the previous tick, or null to take a new baseline without telling. */
    private static Set<Module> active;

    /** Modules whose going off is told elsewhere. */
    private static final Set<Module> EXPECTED_OFF = ConcurrentHashMap.newKeySet();

    private Toasts() {}

    /** Call before switching a module off to leave out its usual OFF toast. */
    static void expectOff(Module module) { EXPECTED_OFF.add(module); }

    /** A toast with the key of one still on screen takes its place instead of stacking. */
    static void push(String key, String text, Kind kind) {
        if (Config.data.notifications && !Panic.hidden()) INBOX.add(new Toast(key, text, kind));
    }

    public static void info(String key, String text) { push(key, text, Kind.INFO); }

    /** For a visual whose whole purpose is to tell something: shown even with notifications off. */
    public static void alert(String key, String text, float ms) {
        if (Panic.hidden()) return;
        Toast toast = new Toast(key, text, Kind.INFO);
        toast.stayMs = ms;
        INBOX.add(toast);
    }

    static void clear() {
        INBOX.clear();
        LIVE.clear();
    }

    // ---- module watch ----
    /** Compares states once per tick, so toggles from binds, commands and the menu all show up. */
    static void tick() {
        Modules modules = Modules.get();
        if (modules == null) return;
        Set<Module> now = new HashSet<>(modules.getActive());
        Set<Module> before = active;
        active = now;
        if (before == null || before.equals(now)) return;
        List<Module> changed = new ArrayList<>();
        for (Module m : now) {
            if (before.contains(m)) continue;
            EXPECTED_OFF.remove(m);
            changed.add(m);
        }
        for (Module m : before) if (!now.contains(m) && !EXPECTED_OFF.remove(m)) changed.add(m);
        if (changed.size() > BURST) {
            push("modules", changed.size() + " modules toggled", Kind.INFO);
            return;
        }
        for (Module m : changed) {
            boolean on = now.contains(m);
            push("module/" + m.name, m.title + (on ? " ON" : " OFF"), on ? Kind.GOOD : Kind.INFO);
        }
    }

    /** Skips the changes made since the last tick (a profile load has its own toast). */
    static void rebase() { active = null; }

    // ---- drawing ----
    /** Same scale as the menus, anchored to the window corner. overMenu: use denser glass. */
    static void draw(GuiGraphicsExtractor graphics, boolean overMenu) {
        long now = System.nanoTime();
        // Capped, so toasts raised while nothing could draw them still get their full time.
        float ms = Math.min(100, (now - last) / 1e6f);
        last = now;
        receive();
        if (LIVE.isEmpty()) return;

        float scale = Math.min(graphics.guiWidth() / 1288f, graphics.guiHeight() / 724f);
        float right = graphics.guiWidth() / scale - MARGIN, bottom = graphics.guiHeight() / scale - MARGIN - H;
        float step = ms * Config.data.animationSpeed / MOVE_MS;
        GLASS.g = graphics;
        graphics.nextStratum();
        graphics.pose().pushMatrix();
        graphics.pose().scale(scale, scale);
        float slot = 0;
        for (int i = 0; i < LIVE.size(); i++) {
            Toast t = LIVE.get(i);
            if (i >= MAX) t.leaving = true;
            t.shown = Math.clamp(t.shown + (t.leaving ? -step : step), 0f, 1f);
            if (t.shown >= 1) t.heldMs += ms;
            if (t.heldMs >= t.stayMs) t.leaving = true;
            t.lift = Float.isNaN(t.lift) ? slot : Glass.ease(t.lift, slot, ms);
            pill(t, right, bottom - t.lift, overMenu);
            // A leaving toast keeps its place until it is gone, so none slides over another.
            slot += H + GAP;
        }
        graphics.pose().popMatrix();
        GLASS.alpha = 1;
        LIVE.removeIf(t -> t.leaving && t.shown <= 0);
    }

    private static void receive() {
        for (Toast next; (next = INBOX.poll()) != null; ) {
            int same = -1;
            for (int i = 0; i < LIVE.size(); i++)
                if (!LIVE.get(i).leaving && LIVE.get(i).key.equals(next.key)) same = i;
            if (same < 0) LIVE.addFirst(next);
            else {
                next.shown = LIVE.get(same).shown;
                next.lift = LIVE.get(same).lift;
                LIVE.set(same, next);
            }
        }
        while (LIVE.size() > MAX * 2) LIVE.removeLast();
    }

    private static void pill(Toast t, float right, float y, boolean overMenu) {
        float out = 1 - t.shown, k = 1 - out * out * out;
        float w = Math.min(MAX_TEXT, GLASS.textWidth(t.text, 14)) + 44;
        float x = right - w + (1 - k) * 60, cy = y + H / 2;
        GLASS.alpha = k;
        GLASS.orb(x + 22, cy, 24, Theme.orbA());
        GLASS.orb(right - 22, cy, 24, Theme.orbB());
        GLASS.glow(x, y, w, H, H / 2, Theme.accent(), 2);
        GLASS.box(x, y, w, H, H / 2, overMenu ? Theme.popup() : Theme.frost(), Theme.specular());
        int mark = switch (t.kind) {
            case GOOD -> Theme.CHECK;
            case INFO -> Theme.accent();
            case BAD -> Theme.WARN;
        };
        GLASS.box(x + 14, cy - 4, 8, 8, 4, Theme.alpha(mark, 0.9f), 0);
        if (!overMenu && Theme.shadow() != 0) GLASS.line(t.text, x + 30.7f, cy + 0.7f, 14, Theme.shadow(), MAX_TEXT);
        GLASS.line(t.text, x + 30, cy, 14, Theme.text(), MAX_TEXT);
    }
}
