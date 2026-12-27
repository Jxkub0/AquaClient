/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;

public class AquaClient implements ClientModInitializer {
    private boolean prompted;

    @Override
    public void onInitializeClient() {
        Config.load();
        Panic.sync();
        HudOverlay.register();
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> Config.flush());
        // First launch: show the wizard once over the title screen.
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            Visuals.tick();
            Toasts.tick();
            Conflicts.tick();
            if (!prompted && !Config.data.setupCompleted && mc.gui.screen() instanceof TitleScreen) {
                prompted = true;
                mc.gui.setScreen(new SetupScreen());
            }
        });
        // Right Shift is Meteor's own bind; GuiMixin swaps its screen for ours.
    }

    public static Screen screen() {
        return Config.data.setupCompleted ? new HubScreen() : new SetupScreen();
    }
}
