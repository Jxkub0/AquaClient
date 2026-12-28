/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

/** The AquaSec page of the Settings tab: the panic key, and OpSec's own settings. */
final class AquaSecPanel {
    private record Option(String key, String title, String hint) {}

    private static final Option[] OPTIONS = {
        new Option("spoofAsVanilla", "Spoof as Vanilla", "Vanilla brand, every mod channel blocked"),
        new Option("translationProtection", "Key Resolution Spoofing", "Answers key probes like vanilla"),
        new Option("fakeDefaultKeybinds", "Fake Default Keybinds", "Probes see default keys, not yours"),
        new Option("isolatePackCache", "Isolate Pack Cache", "Server packs are stored per account"),
        new Option("blockLocalPackUrls", "Block Local URLs", "Refuses packs that probe your network"),
        new Option("stripModShaders", "Strip Mod Shaders", "Drops pack shaders aimed at your mods"),
        new Option("disableTelemetry", "Disable Telemetry", "Sends no telemetry to Mojang"),
        new Option("showAlerts", "Chat Alerts", "Tells you in chat about tracking"),
        new Option("showToasts", "Toast Popups", "Pops up a note about tracking"),
        new Option("logDetections", "Log Events", "Writes detections to the game log"),
        new Option("debugAlerts", "Debug Alerts", "Reports every probed key"),
        new Option("debugCommand", "Debug Command", "Adds the /opsec chat command"),
    };

    static String title(String key) {
        for (Option o : OPTIONS) if (o.key.equals(key)) return o.title;
        return key;
    }

    private static final float W = 326, H = 42, X = 142, COLUMN = 339, TOP = 406, PITCH = 47;

    void draw(HubScreen s) {
        panicRow(s);
        if (!AquaSec.available()) {
            s.centered("OpSec's settings are not available here", 644, 470, 18, Theme.text());
            s.fitted("Another OpSec jar in your mods folder replaced the bundled one. Remove it and restart to use AquaSec.",
                644, 498, 14, Theme.dim(), 980);
            return;
        }
        s.fitted("Powered by OpSec " + AquaSec.version() + " by Aurick (GPL-3.0) • Rejoin the server after changing anything",
            644, 393, 13, Theme.dim(), 980);
        for (int i = 0; i < OPTIONS.length; i++) {
            Option o = OPTIONS[i];
            String manager = AquaSec.managedBy(o.key);
            boolean on = AquaSec.on(o.key);
            card(s, o.key, X + i % 3 * COLUMN, TOP + i / 3 * PITCH, o.title,
                manager == null ? o.hint : "Managed by " + manager, on,
                manager == null ? () -> AquaSec.set(o.key, !on) : null);
        }
        float y = TOP + 4 * PITCH + 3;
        modes(s, X, y, "Server Packs", "packStripMode", new String[] {"MANUAL", "ASK", "ALWAYS_ON"}, "Manual", "Ask", "Strip");
        modes(s, X + COLUMN, y, "Chat Signing", "signingMode", new String[] {"SIGN", "OFF"}, "Sign", "Off");
        if (AquaSec.on(AquaSec.MAIN)) fixed(s, X + 2 * COLUMN, y, "Visible Mods", "None while spoofing");
        else modes(s, X + 2 * COLUMN, y, "Visible Mods", "whitelistMode", new String[] {"AUTO", "CUSTOM"}, "Auto", "Custom");
    }

    private static final String[] GUARD = {"Fires at once, on a single press", "The key does nothing until you unlock it", "Two quick taps, so one by accident does nothing",
        "Hold it for a second, a bar shows how long"};

    /** Against pressing it by accident. */
    private void guardRow(HubScreen s) {
        Config.PanicGuard guard = Config.data.panicGuard;
        boolean locked = guard != Config.PanicGuard.OFF;
        if (locked) s.glow(X, 347, 1004, 36, 12, Theme.accent());
        s.box(X, 347, 1004, 36, 12, Theme.pill(), locked ? Theme.specular() : Theme.edge());
        s.icon("Lock", X + 14, 365, locked ? Theme.accent() : Theme.faint());
        s.line("Panic Lock", X + 36, 365, 15, Theme.text(), 90);
        s.line(GUARD[guard.ordinal()] + (locked ? " • once hidden, one press brings all back" : ""), X + 126, 365, 12, Theme.dim(), 456);
        s.segments(X + 596, 365 - 13.5f * GlassScreen.sizeFactor(), 396, guard.ordinal(), i -> {
            Config.data.panicGuard = Config.PanicGuard.values()[i];
            Config.save();
        }, "Off", "Ignore Key", "Double-Tap", "Hold 1 s");
    }

    private void panicRow(HubScreen s) {
        guardRow(s);
        boolean waiting = s.isBinding(Panic.KEY);
        s.box(X, 300, W, H, 12, Theme.pill(), waiting ? Theme.specular() : Theme.edge());
        s.line("Panic / Hide Key", X + 14, 314, 15, Theme.text(), 150);
        s.line("Hides Aqua, again restores", X + 14, 331, 12, Theme.dim(), 156);
        s.button(X + 176, 306, 138, 30, waiting ? "Press a key..." : Panic.KEY.toString(), waiting,
            () -> s.bind(Panic.KEY, Panic::rebound));
        card(s, "sec/panicHud", X + COLUMN, 300, "Hide HUD on Panic", "Also hides the HUD widgets",
            Config.data.hideHudOnPanic, () -> {
                Config.data.hideHudOnPanic = !Config.data.hideHudOnPanic;
                Config.save();
            });
        if (AquaSec.available())
            s.button(X + 2 * COLUMN, 303, W, 36, "Accounts & Mod List", false, () -> s.show(AquaSec.screen(s)));
    }

    /** A setting that is on or off. Without an action it is only shown. */
    private void card(HubScreen s, String key, float x, float y, String title, String hint, boolean on, Runnable action) {
        float f = GlassScreen.sizeFactor(), over = action == null ? 0 : s.hover(key, x, y, W, H);
        s.box(x, y, W, H, 12, Theme.blend(Theme.pill(), Theme.active(), over * 0.6f),
            Theme.blend(Theme.edge(), Theme.specular(), over * 0.5f));
        float room = W - 40 - 37 * f;
        s.line(title, x + 14, y + 14, 15, action == null ? Theme.dim() : Theme.text(), room);
        s.line(hint, x + 14, y + 31, 12, Theme.dim(), room);
        s.toggle(key, x + W - 14 - 37 * f, y + H / 2 - 10 * f, on);
        if (action != null) s.click(x, y, W, H, action);
    }

    private void modes(HubScreen s, float x, float y, String title, String key, String[] values, String... names) {
        String manager = AquaSec.managedBy(key);
        if (manager != null) {
            fixed(s, x, y, title, "Managed by " + manager);
            return;
        }
        s.box(x, y, W, H, 12, Theme.pill(), Theme.edge());
        s.line(title, x + 14, y + H / 2, 15, Theme.text(), 100);
        String current = AquaSec.mode(key);
        int active = -1;
        for (int i = 0; i < values.length; i++) if (values[i].equals(current)) active = i;
        s.segments(x + 122, y + H / 2 - 13.5f * GlassScreen.sizeFactor(), W - 134, active,
            i -> AquaSec.set(key, values[i]), names);
    }

    private void fixed(HubScreen s, float x, float y, String title, String value) {
        s.box(x, y, W, H, 12, Theme.pill(), Theme.edge());
        s.line(title, x + 14, y + H / 2, 15, Theme.dim(), 100);
        s.fitted(value, x + 122 + (W - 134) / 2, y + H / 2, 14, Theme.dim(), W - 134);
    }
}
