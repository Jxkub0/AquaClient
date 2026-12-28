/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.util.ArrayList;
import java.util.List;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.gui.WidgetScreen;
import meteordevelopment.meteorclient.settings.KeybindSetting;
import net.minecraft.client.gui.screens.Screen;

/** Meteor's key settings listen to every key from the start. Ours only do while a window is open in which they can be changed; the mods ask for the key itself. */
public final class Keys {
    private static final List<KeybindSetting> ALL = new ArrayList<>();
    private static boolean listening;

    private Keys() {}

    public static KeybindSetting quiet(KeybindSetting setting) {
        ALL.add(setting);
        if (!listening) MeteorClient.EVENT_BUS.unsubscribe(setting);
        return setting;
    }

    /** Called for each screen that opens, and with null when none is left. */
    public static void screen(Screen screen) {
        boolean wanted = screen instanceof WidgetScreen;
        if (wanted == listening) return;
        listening = wanted;
        for (KeybindSetting setting : ALL) {
            if (wanted) MeteorClient.EVENT_BUS.subscribe(setting);
            else MeteorClient.EVENT_BUS.unsubscribe(setting);
        }
    }
}
