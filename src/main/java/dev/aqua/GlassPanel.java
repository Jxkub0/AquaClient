/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import meteordevelopment.meteorclient.systems.modules.Modules;

/** The Glass UI page of the Settings tab: Minecraft's own interface in glass, and what glass may cost. */
final class GlassPanel {
    private static final float X = 142, W = 326, COLUMN = 339;

    private GlassPanel() {}

    static void draw(HubScreen s) {
        Config.Data d = Config.data;
        cell(s, 0, 0, "Liquid Glass Minecraft", "Everything below at once", d.glassUi, () -> d.glassUi = !d.glassUi);
        cell(s, 1, 0, "Menu Lights", "Soft lights behind title and pause menu", d.menuOrbs, () -> d.menuOrbs = !d.menuOrbs);
        cell(s, 2, 0, "Mod Hub on Pause Menu", "A button below the game's own", d.pauseHubButton, () -> d.pauseHubButton = !d.pauseHubButton);
        float alpha = s.glass.alpha;
        if (!d.glassUi) s.glass.alpha = alpha * 0.5f;
        cell(s, 0, 1, "Chests & Inventory", "Every window with slots in it", d.glassContainers, () -> d.glassContainers = !d.glassContainers);
        cell(s, 1, 1, "Hotbar", "A frosted bar with soft slots", d.glassHotbar, () -> d.glassHotbar = !d.glassHotbar);
        cell(s, 2, 1, "Tooltips", "Glass cards in our font", d.glassTooltips, () -> d.glassTooltips = !d.glassTooltips);
        cell(s, 0, 2, "Boss Bars", "Glass tracks that fill smoothly", d.glassBossBar, () -> d.glassBossBar = !d.glassBossBar);
        cell(s, 1, 2, "Player List", "Tab in frosted panels", d.glassTabList, () -> d.glassTabList = !d.glassTabList);
        cell(s, 2, 2, "Menus & Buttons", "Pause, title, servers and options", d.glassMenus, () -> d.glassMenus = !d.glassMenus);
        s.glass.alpha = alpha;

        s.box(X, 462, 1004, 1, 0, Theme.edge(), 0);
        s.label("Glass Quality", X, 492, 15, Theme.text(), 110);
        s.segments(X + 120, 478.5f, 400, d.glassQuality.ordinal(), i -> {
            d.glassQuality = Config.GlassQuality.values()[i];
            Config.save();
        }, "Auto", "Ultra", "Balanced", "Lite");
        s.line(says(d), X + 540, 492, 13, Theme.dim(), 460);
        s.option("glass/lite", X, 518, W, "Low-End Auto-Lite", "Drops blur and moving lights when slow", d.autoLite, () -> d.autoLite = !d.autoLite);
        s.tuner(X + COLUMN, 541, W, "Below", d.autoLiteFps + " fps", (d.autoLiteFps - 15) / 105f, v -> d.autoLiteFps = 15 + Math.round(v * 21) * 5);
        s.line(!d.autoLite ? "Off" : Quality.dropped() ? "Active right now" : "Waiting, the game runs fine", X + 2 * COLUMN, 541, 13, Theme.dim(), W);

        s.box(X, 576, 1004, 1, 0, Theme.edge(), 0);
        CheatSheet sheet = Modules.get().get(CheatSheet.class);
        s.option("glass/shots", X, 590, W, "Clean Screenshots", "F2 leaves our menu and HUD out", d.cleanScreenshots, () -> d.cleanScreenshots = !d.cleanScreenshots);
        s.option("glass/sheet", X + COLUMN, 590, W, "Keybind Cheat Sheet", "Every key on one card, over the game", sheet.isActive(), sheet::toggle);
        boolean waiting = s.isBinding(sheet.keybind);
        s.button(X + 2 * COLUMN, 597, W, 32, waiting ? "Press a key..." : "Cheat Sheet Key: " + (sheet.keybind.isSet() ? sheet.keybind : "None"), waiting,
            () -> s.bind(sheet.keybind, null));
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
