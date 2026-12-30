/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.misc.Keybind;

/** The Glass UI page of the Settings tab: Minecraft's own interface in glass, and what glass may cost. */
final class GlassPanel {
    private static final float X = 142, W = 242, COLUMN = 254;

    private GlassPanel() {}

    static void draw(HubScreen s) {
        Config.Data d = Config.data;
        cell(s, 0, 0, "Glass Minecraft", "Everything here at once", d.glassUi, () -> d.glassUi = !d.glassUi);
        cell(s, 1, 0, "Menu Lights", "Behind title and pause menu", d.menuOrbs, () -> d.menuOrbs = !d.menuOrbs);
        cell(s, 2, 0, "Pause Menu Buttons", Edition.hub() ? "Mod Hub and screenshots" : "Aqua Client and screenshots", d.pauseHubButton, () -> d.pauseHubButton = !d.pauseHubButton);
        float alpha = s.glass.alpha;
        if (!d.glassUi) s.glass.alpha = alpha * 0.5f;
        cell(s, 3, 0, "Chat", "Glass, light and Copy button", d.glassChat, () -> d.glassChat = !d.glassChat);
        cell(s, 0, 1, "Inventories", "Every window with slots", d.glassContainers, () -> d.glassContainers = !d.glassContainers);
        cell(s, 1, 1, "Hotbar", "A frosted bar with soft slots", d.glassHotbar, () -> d.glassHotbar = !d.glassHotbar);
        cell(s, 2, 1, "Tooltips", "Glass cards in our font", d.glassTooltips, () -> d.glassTooltips = !d.glassTooltips);
        cell(s, 3, 1, "Boss Bars", "Tracks that fill smoothly", d.glassBossBar, () -> d.glassBossBar = !d.glassBossBar);
        cell(s, 0, 2, "Player List", "Tab in frosted panels", d.glassTabList, () -> d.glassTabList = !d.glassTabList);
        cell(s, 1, 2, "Menus & Buttons", "Pause, title and options", d.glassMenus, () -> d.glassMenus = !d.glassMenus);
        s.glass.alpha = alpha;
        CheatSheet sheet = Visuals.own(CheatSheet.class);
        cell(s, 2, 2, "Clean Screenshots", "F2 leaves menu and HUD out", d.cleanScreenshots, () -> d.cleanScreenshots = !d.cleanScreenshots);
        cell(s, 3, 2, "Keybind Cheat Sheet", "Every key on one card", sheet.isActive(), sheet::toggle);

        s.box(X, 462, 1004, 1, 0, Theme.edge(), 0);
        s.label("Glass Quality", X, 492, 15, Theme.text(), 110);
        s.segments(X + 120, 478.5f, 400, d.glassQuality.ordinal(), i -> {
            d.glassQuality = Config.GlassQuality.values()[i];
            Config.save();
        }, "Auto", "Ultra", "Balanced", "Lite");
        s.line(says(d), X + 540, 492, 13, Theme.dim(), 460);
        s.option("glass/lite", X, 518, 326, "Low-End Auto-Lite", "Drops blur and moving lights when slow", d.autoLite, () -> d.autoLite = !d.autoLite);
        s.tuner(X + 339, 541, 326, "Below", d.autoLiteFps + " fps", (d.autoLiteFps - 15) / 105f, v -> d.autoLiteFps = 15 + Math.round(v * 21) * 5);
        s.line(!d.autoLite ? "Off" : Quality.dropped() ? "Active right now" : "Waiting, the game runs fine", X + 678, 541, 13, Theme.dim(), 326);

        s.box(X, 576, 1004, 1, 0, Theme.edge(), 0);
        s.button(X, 592, W, 38, "Screenshot Gallery", false, () -> GalleryScreen.show(false));
        s.button(X + COLUMN, 592, W, 38, "Title Screen Panoramas", false, () -> GalleryScreen.show(true));
        key(s, 2, "Gallery Key", Visuals.own(GalleryKey.class).keybind);
        key(s, 3, "Cheat Sheet Key", sheet.keybind);
    }

    private static void key(HubScreen s, int column, String name, Keybind bind) {
        boolean waiting = s.isBinding(bind);
        s.button(X + column * COLUMN, 592, W, 38, waiting ? "Press a key..." : name + ": " + (bind.isSet() ? bind : "None"), waiting, () -> s.bind(bind, null));
    }

    private static void cell(HubScreen s, int column, int row, String title, String hint, boolean on, Runnable flip) {
        s.option(title, X + column * COLUMN, 300 + row * 52, W, title, hint, on, flip);
    }

    private static String says(Config.Data d) {
        String what = switch (Quality.level()) {
            case ULTRA -> "full resolution blur";
            case BALANCED -> "half resolution blur";
            default -> "quarter resolution blur, none behind chests";
        };
        return d.glassQuality == Config.GlassQuality.AUTO ? "Picked for this computer: " + what : Character.toUpperCase(what.charAt(0)) + what.substring(1);
    }
}
