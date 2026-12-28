/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.network.chat.Component;

/** What we add to the game's own menus: the way into the Mod Hub, and soft lights in the background. */
final class PauseHub {
    private static final Component NAME = Component.literal("Mod Hub");

    private PauseHub() {}

    static void register() {
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (screen instanceof PauseScreen || screen instanceof TitleScreen || screen instanceof JoinMultiplayerScreen)
                ScreenEvents.afterBackground(screen).register((shown, graphics, mouseX, mouseY, delta) -> VanillaGlass.lights(graphics, shown));
            if (screen instanceof PauseScreen pause && pause.showsPauseMenu() && Config.data.pauseHubButton && !Panic.hidden()) add(pause, width, height);
        });
    }

    private static void add(PauseScreen screen, int width, int height) {
        int bottom = 0;
        for (AbstractWidget w : Screens.getWidgets(screen)) if (w instanceof Button && w.visible && w.getWidth() >= 90) bottom = Math.max(bottom, w.getY() + w.getHeight());
        Button.Builder hub = Button.builder(NAME, b -> Minecraft.getInstance().gui.setScreen(new ModHubScreen(screen)));
        // Below the game's own buttons, or in the corner where a small window leaves no room for it.
        if (bottom + 26 <= height) hub.bounds(width / 2 - 102, bottom + 4, 204, 20);
        else hub.bounds(width - 84, 4, 80, 20);
        Screens.getWidgets(screen).add(hub.build());
    }

    /** The panic key takes the button away from a menu that is open already. */
    static void show(Screen screen, boolean show) {
        if (!(screen instanceof PauseScreen)) return;
        for (AbstractWidget w : Screens.getWidgets(screen)) if (w.getMessage() == NAME) w.visible = show;
    }
}
