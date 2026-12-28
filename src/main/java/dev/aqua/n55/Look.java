/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 *
 * Ported from 55N Client with its author's permission.
 */

package dev.aqua.n55;

import dev.aqua.SafeStream;
import dev.aqua.Theme;
import meteordevelopment.meteorclient.systems.config.Config;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.player.NameProtect;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.player.Player;

/** 55N's theme colors, taken from ours. */
public final class Look {
    private Look() {}

    static int accent() { return 0xFF000000 | Theme.accent(); }
    public static int lerpColor(int a, int b, float t) { return ARGB.linearLerp(Math.clamp(t, 0, 1), a, b); }

    /** The color Meteor gives this friend, or 0. */
    static int friend(Player player) {
        return player != Minecraft.getInstance().player && Friends.get().isFriend(player)
            ? 0xFF000000 | Config.get().friendColor.get().getPacked() : 0;
    }

    /** As Meteor's Name Protect wants it shown. */
    static String name(Player player) {
        if (SafeStream.on()) return "Player";
        String name = player.getName().getString();
        return player == Minecraft.getInstance().player ? Modules.get().get(NameProtect.class).getName(name) : name;
    }
}
