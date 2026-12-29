/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

/** The last few states of all settings, kept without asking: when the game starts and before anything replaces them. */
final class Backups {
    static final int KEEP = 5;
    private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("aqua_client_backups");
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS", Locale.ROOT);
    /** Settings that change by themselves are no reason for another copy. */
    private static final List<String> RESTLESS = List.of("recent", "lastProfile");
    private static final Map<String, String> WHY = Map.of("start", "When the game started", "import", "Before an import", "profile", "Before loading a profile",
        "reset", "Before a reset", "restore", "Before going back to a backup", "auto", "While you played", "hand", "Made by you");
    private static final long REST = 30 * 60 * 1_000_000_000L;

    record Backup(String file, long at, String why) {}

    static volatile List<Backup> all = List.of();
    private static long last;

    private Backups() {}

    /** Takes the state as it is now; written only if it differs from the newest one. */
    static void keep(String why) {
        last = System.nanoTime();
        JsonObject now;
        try {
            now = Share.pack(Share.Kind.BACKUP);
        } catch (RuntimeException e) {
            System.err.println("[Aqua] no backup: " + e);
            return;
        }
        String file = LocalDateTime.now().format(STAMP) + "_" + why + ".txt";
        Config.io(() -> {
            try {
                scan();
                if (!all.isEmpty() && same(all.getFirst(), now)) return;
                Config.replace(DIR.resolve(file), Share.text(Share.Kind.BACKUP, now));
                scan();
                for (Backup old : all.subList(Math.min(KEEP, all.size()), all.size())) Files.deleteIfExists(DIR.resolve(old.file));
            } catch (IOException | RuntimeException e) {
                System.err.println("[Aqua] backup not kept: " + e);
            }
            scan();
        });
    }

    /** One of our menus was closed: enough time may have gone by for another copy. */
    static void later() { if (last != 0 && System.nanoTime() - last > REST) keep("auto"); }

    private static boolean same(Backup newest, JsonObject now) {
        try {
            return calm(Share.read(Files.readString(DIR.resolve(newest.file)), "").root()).equals(calm(Share.parsed(now)));
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    private static JsonObject calm(JsonObject root) {
        if (root.get("settings") instanceof JsonObject settings) RESTLESS.forEach(settings::remove);
        return root;
    }

    static void refresh() { Config.io(Backups::scan); }

    private static void scan() {
        List<Backup> found = new ArrayList<>();
        if (Files.isDirectory(DIR))
            try (DirectoryStream<Path> dir = Files.newDirectoryStream(DIR, "*.txt")) {
                for (Path file : dir) {
                    // Only what we wrote ourselves is ours to clear away.
                    String name = file.getFileName().toString();
                    int cut = name.indexOf('_');
                    String why = cut < 0 ? null : WHY.get(name.substring(cut + 1, name.length() - 4));
                    if (why == null) continue;
                    try {
                        found.add(new Backup(name, LocalDateTime.parse(name.substring(0, cut), STAMP).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), why));
                    } catch (DateTimeParseException e) {
                        // Somebody else's file.
                    }
                }
            } catch (IOException | RuntimeException e) {
                System.err.println("[Aqua] backup list failed: " + e);
            }
        found.sort(Comparator.comparingLong(Backup::at).reversed());
        all = List.copyOf(found);
    }

    /** Everything as it was then. What is there now is kept first, and Undo Last Import brings it back, too. */
    static void restore(Backup b, String when) {
        Config.io(() -> {
            try {
                Share.Parcel parcel = Share.read(Files.readString(DIR.resolve(b.file)), "the backup of " + when);
                Minecraft.getInstance().execute(() -> {
                    keep("restore");
                    Share.apply(parcel, false);
                });
            } catch (IOException | RuntimeException e) {
                System.err.println("[Aqua] backup not restored: " + e);
                Share.tell("Could not read that backup: " + Disk.reason(e), false);
            }
        });
    }
}
