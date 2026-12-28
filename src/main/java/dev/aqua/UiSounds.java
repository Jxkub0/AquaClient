/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** The menu's own soft sounds. Off unless switched on in the settings. */
final class UiSounds {
    private static final SoundEvent OPEN = sound("ui_open"), CLOSE = sound("ui_close"), CLICK = sound("ui_click");

    private UiSounds() {}

    private static SoundEvent sound(String name) {
        return SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("aquaclient", name));
    }

    static void open() { play(OPEN); }
    static void close() { play(CLOSE); }
    static void click() { play(CLICK); }

    private static void play(SoundEvent sound) {
        if (!Config.data.uiSounds || Config.data.uiVolume <= 0) return;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, 1, Config.data.uiVolume));
    }
}
