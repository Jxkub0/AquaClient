/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.fabricmc.loader.api.metadata.ModOrigin;

/**
 * Looks for newer releases of the addons that are here. It asks when one of our menus opens, at most every few hours and
 * never without any addon: nothing of it runs while you play. Without a connection it just tries again later.
 */
final class AddonUpdates {
    /** ours: downloaded by us, so that we may also replace it. */
    record Update(AddonStore.Addon addon, String from, boolean ours) {}

    /** By place in the catalog. */
    static volatile Map<String, Update> ready = Map.of();
    private static final long HOURS = 6 * 3_600_000L, RETRY = 15 * 60_000L;
    private static final Pattern NUMBER = Pattern.compile("\\d+");
    private static volatile long next;
    private static volatile boolean busy;

    private AddonUpdates() {}

    /** On the game's thread, whenever one of our menus opens. */
    static void lazily() {
        if (busy || System.currentTimeMillis() < next || Features.here().isEmpty()) return;
        busy = true;
        Map<String, String> releases = Map.copyOf(Config.data.addonReleases);
        AddonStore.run(() -> {
            try {
                if (next == 0) AddonStore.tidy(releases);
                compare(AddonStore.parse(AddonStore.catalog(HOURS)), releases);
                next = System.currentTimeMillis() + HOURS;
            } catch (IOException | RuntimeException e) {
                System.err.println("[Aqua] addon updates not looked for: " + e);
                next = System.currentTimeMillis() + RETRY;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                busy = false;
            }
        });
    }

    static void compare(List<AddonStore.Addon> catalog) { compare(catalog, Map.copyOf(Config.data.addonReleases)); }

    private static void compare(List<AddonStore.Addon> catalog, Map<String, String> releases) {
        Map<String, Update> found = new LinkedHashMap<>();
        for (EntrypointContainer<MeteorAddon> container : FabricLoader.getInstance().getEntrypointContainers("meteor", MeteorAddon.class)) {
            ModContainer mod = container.getProvider();
            String id = mod.getMetadata().getId(), name = mod.getMetadata().getName();
            if (id.equals("aquaclient") || id.equals("meteor-client") || mod.getOrigin().getKind() != ModOrigin.Kind.PATH) continue;
            Path path = mod.getOrigin().getPaths().getFirst();
            String file = path.getFileName().toString(), own = mod.getMetadata().getVersion().getFriendlyString();
            AddonStore.Addon ours = null, named = null;
            for (AddonStore.Addon a : catalog) {
                if (AddonStore.isJarOf(a.key(), file)) ours = a;
                else if (a.name().equalsIgnoreCase(name) && (named == null || a.compatible() && !named.compatible())) named = a;
            }
            AddonStore.Addon a = ours != null ? ours : named;
            // Replaced already; that shows after a restart.
            if (a == null || !a.compatible() || a.url().isEmpty() || Boolean.FALSE.equals(AddonStore.installed.get(a.key()))) continue;
            String from = AddonStore.versionOf(file);
            if (from.equals("?")) from = own.contains("${") ? "?" : "v" + own;
            if (newer(a, from, ours != null ? releases.get(a.key()) : null, ours == null ? null : file)) found.put(a.key(), new Update(a, from, ours != null));
        }
        ready = Map.copyOf(found);
    }

    /** release: the link it was downloaded from, file: its name in the mods folder; either null if not known. */
    private static boolean newer(AddonStore.Addon a, String from, String release, String file) {
        if (a.url().equals(release)) return false;
        int order = a.version().equals("?") || from.equals("?") ? 0 : order(a.version(), from);
        if (order != 0) return order > 0;
        // The same number, or none at all: only another release is news, and only if we know which one this is.
        return release != null && file != null;
    }

    /** 1.10 is after 1.9. */
    static int order(String a, String b) {
        Matcher x = NUMBER.matcher(a), y = NUMBER.matcher(b);
        while (true) {
            boolean more = x.find(), other = y.find();
            if (!more && !other) return 0;
            int by = new java.math.BigInteger(more ? x.group() : "0").compareTo(new java.math.BigInteger(other ? y.group() : "0"));
            if (by != 0) return by;
        }
    }

    static Update of(AddonStore.Addon a) { return ready.get(a.key()); }

    static void done(String key) {
        Map<String, Update> left = new LinkedHashMap<>(ready);
        left.remove(key);
        ready = Map.copyOf(left);
    }

    /** Those that we may replace. */
    static List<Update> ours() { return ready.values().stream().filter(Update::ours).toList(); }

    static void all() { for (Update u : ours()) AddonStore.update(u.addon); }
}
