/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;

/** Presses the panic key for you: on servers you picked, after a kick, and when staff shows up. */
final class AutoPanic {
    private static final int EVERY = 20;
    /** On a server right now; still set when its goodbye is shown. */
    private static boolean playing;
    /** Staff that was seen since joining: they are told about once. */
    private static final Set<UUID> SEEN = new HashSet<>();
    private static int ticks;

    private AutoPanic() {}

    static void register() {
        ClientPlayConnectionEvents.JOIN.register((listener, sender, mc) -> {
            playing = !mc.isLocalServer();
            SEEN.clear();
            ServerData server = mc.getCurrentServer();
            String profile = playing && server != null && !Panic.hidden() ? profileFor(server.ip) : null;
            if (profile != null) ProfileStore.load(profile);
            if (playing && Config.data.panicOnJoin && server != null && listed(server.ip, words(Config.data.panicServers))) go("this server is on your list");
        });
    }

    /** The profile that belongs to this server, or null. Its own address comes before that of a whole domain. */
    static String profileFor(String address) {
        String found = null;
        int best = -1;
        for (var entry : Config.data.serverProfiles.entrySet()) {
            if (entry.getKey().length() <= best || !listed(address, List.of(entry.getKey())) || ProfileStore.existing(entry.getValue()) == null) continue;
            best = entry.getKey().length();
            found = ProfileStore.existing(entry.getValue());
        }
        return found;
    }

    static List<String> words(String list) {
        return Stream.of(list.split(",")).map(s -> s.strip().toLowerCase(Locale.ROOT)).filter(s -> !s.isEmpty()).toList();
    }

    /** By name, by the domain it belongs to, or * for every server. */
    static boolean listed(String address, List<String> servers) {
        String full = address.strip().toLowerCase(Locale.ROOT), host = full.replaceFirst(":\\d+$", "");
        return servers.stream().anyMatch(s -> s.equals("*") || s.equals(full) || s.equals(host) || host.endsWith("." + s));
    }

    static void tick(Minecraft mc) {
        if (playing && mc.gui.screen() instanceof DisconnectedScreen) {
            playing = false;
            if (Config.data.panicOnKick) go("you were disconnected");
        }
        if (mc.level == null && mc.gui.screen() != null && !(mc.gui.screen() instanceof DisconnectedScreen)) playing = false;
        if (!Config.data.panicOnStaff || ++ticks % EVERY != 0 || !playing || mc.getConnection() == null) return;
        List<String> staff = words(Config.data.staffNames);
        if (staff.isEmpty()) return;
        for (PlayerInfo player : mc.getConnection().getOnlinePlayers()) {
            if (mc.player != null && player.getProfile().id().equals(mc.player.getUUID()) || SEEN.contains(player.getProfile().id())) continue;
            String name = player.getProfile().name().toLowerCase(Locale.ROOT);
            String shown = mc.gui.hud.getTabList().getNameForDisplay(player).getString().toLowerCase(Locale.ROOT);
            // A rank such as [Admin] is part of what the player list shows.
            if (staff.stream().noneMatch(s -> name.equals(s) || !s.matches("\\w+") && shown.contains(s) || shown.matches(".*\\b" + java.util.regex.Pattern.quote(s) + "\\b.*")))
                continue;
            SEEN.add(player.getProfile().id());
            go("staff is online");
        }
    }

    private static void go(String why) {
        if (Panic.engage()) return;
        Toasts.push("auto-panic", "Set a Panic Key for Auto-Panic to work • " + why, Toasts.Kind.BAD);
    }
}
