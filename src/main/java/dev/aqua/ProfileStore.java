/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.ListTag;

/** Named snapshots in config/aqua_client_profiles. Files are touched on Config's writer thread only. */
final class ProfileStore {
    static final int MAX_NAME = 32;
    private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("aqua_client_profiles");
    private static final Pattern NAME = Pattern.compile("[\\p{L}\\p{N}_-]([\\p{L}\\p{N} _-]*[\\p{L}\\p{N}_-])?");
    /** Device names Windows refuses as file names. */
    private static final Pattern RESERVED = Pattern.compile("(?i)con|prn|aux|nul|com\\d|lpt\\d");

    /** active is -1 if the file cannot be read. */
    record Profile(String name, int active, int addons, long saved) {}

    static volatile List<Profile> profiles = List.of();
    static volatile String notice = "";

    private ProfileStore() {}

    static boolean valid(String name) {
        return name.length() <= MAX_NAME && NAME.matcher(name).matches() && !RESERVED.matcher(name).matches();
    }

    /** The stored spelling of a name, or null. Windows and macOS treat "PvP" and "pvp" as one file. */
    static String existing(String name) {
        for (Profile p : profiles) if (p.name.equalsIgnoreCase(name)) return p.name;
        return null;
    }

    private static Path file(String name) { return DIR.resolve(name + ".json"); }

    private interface Work { String run() throws IOException; }

    /** Runs work off the render thread, then shows its message and refreshes the list. */
    private static void run(String action, Work work) {
        Config.io(() -> {
            try {
                String message = work.run();
                if (message != null) tell(message, Toasts.Kind.GOOD);
            } catch (IOException | RuntimeException e) {
                System.err.println("[Aqua] profile " + action + " failed: " + e);
                tell("Could not " + action + " the profile: " + Disk.reason(e), Toasts.Kind.BAD);
            }
            scan();
        });
    }

    private static void tell(String message, Toasts.Kind kind) {
        notice = message;
        Toasts.push("profile", (kind == Toasts.Kind.GOOD ? "Profile: " : "") + message, kind);
    }

    static void refresh() { run("list", () -> null); }

    static void save(String name) {
        JsonObject root = new JsonObject();
        root.addProperty("format", 1);
        root.add("settings", Config.snapshot());
        root.add("modules", modules());
        root.add("addons", Features.addons(false));
        String json = new GsonBuilder().setPrettyPrinting().create().toJson(root);
        run("save", () -> {
            Files.createDirectories(DIR);
            Config.replace(file(name), json);
            Minecraft.getInstance().execute(() -> Config.data.lastProfile = name);
            return "Saved \"" + name + "\"";
        });
    }

    static void load(String name) {
        run("load", () -> {
            JsonObject root = read(file(name));
            Minecraft.getInstance().execute(() -> {
                Backups.keep("profile");
                String outcome = apply(root, false);
                Config.data.lastProfile = name;
                tell("Loaded \"" + name + "\"" + outcome, Toasts.Kind.GOOD);
            });
            return null;
        });
    }

    /** Copies a profile as a share code: what is yours alone stays out of it. */
    static void share(String name) {
        run("share", () -> {
            JsonObject root = read(file(name));
            Minecraft.getInstance().execute(() -> Share.copy(root, name));
            return null;
        });
    }

    static void delete(String name) {
        run("delete", () -> {
            Files.deleteIfExists(file(name));
            return "Deleted \"" + name + "\"";
        });
    }

    static void duplicate(String name) {
        run("duplicate", () -> {
            String copy;
            int n = 1;
            do {
                String suffix = n == 1 ? " copy" : " copy " + n;
                copy = name.substring(0, Math.min(name.length(), MAX_NAME - suffix.length())).stripTrailing() + suffix;
                n++;
            } while (Files.exists(file(copy)));
            Files.copy(file(name), file(copy));
            return "Duplicated as \"" + copy + "\"";
        });
    }

    // ---- files ----
    private static JsonObject read(Path file) throws IOException {
        JsonElement root = JsonParser.parseString(Config.renamed(Files.readString(file)));
        if (!root.isJsonObject() || !(root.getAsJsonObject().get("modules") instanceof JsonObject))
            throw new IOException("Not an Aqua profile: " + file.getFileName());
        Merges.migrate(root.getAsJsonObject().get("settings") instanceof JsonObject settings ? settings : null, root.getAsJsonObject().getAsJsonObject("modules"));
        return root.getAsJsonObject();
    }

    private static void scan() {
        List<Profile> found = new ArrayList<>();
        if (Files.isDirectory(DIR))
            try (DirectoryStream<Path> dir = Files.newDirectoryStream(DIR, "*.json")) {
                for (Path file : dir) {
                    String name = file.getFileName().toString();
                    int active = 0, addons = 0;
                    try {
                        JsonObject root = read(file);
                        if (root.get("addons") instanceof JsonObject listed) addons = listed.size();
                        for (Map.Entry<String, JsonElement> m : root.getAsJsonObject("modules").entrySet())
                            if (m.getValue() instanceof JsonObject o && flag(o, "active")) active++;
                    } catch (IOException | RuntimeException e) {
                        active = -1;
                    }
                    found.add(new Profile(name.substring(0, name.length() - 5), active, addons,
                        Files.getLastModifiedTime(file).toMillis()));
                }
            } catch (IOException | RuntimeException e) {
                System.err.println("[Aqua] profile list failed: " + e);
            }
        found.sort(Comparator.comparing(Profile::name, String.CASE_INSENSITIVE_ORDER));
        profiles = List.copyOf(found);
    }

    // ---- modules (render thread) ----
    static boolean flag(JsonObject o, String key) {
        return o.get(key) instanceof JsonElement e && e.isJsonPrimitive() && e.getAsBoolean();
    }

    private static JsonObject modules() {
        JsonObject all = new JsonObject();
        Modules.get().getAll().stream().filter(m -> m.serialize).sorted().forEach(m -> all.add(m.name, state(m)));
        return all;
    }

    static JsonObject state(Module m) {
        JsonObject o = new JsonObject();
        o.addProperty("active", m.isActive());
        o.addProperty("key", m.keybind.key.getName());
        JsonArray modifiers = new JsonArray();
        ListTag held = m.keybind.toTag().getListOrEmpty("modifiers");
        for (int i = 0; i < held.size(); i++) modifiers.add(held.getStringOr(i, ""));
        o.add("modifiers", modifiers);
        o.addProperty("toggleOnRelease", m.toggleOnBindRelease);
        return o;
    }

    static void bind(Module m, JsonObject o) {
        if (!(o.get("key") instanceof JsonElement key) || !key.isJsonPrimitive()) return;
        List<Keybind.Modifier> modifiers = new ArrayList<>();
        if (o.get("modifiers") instanceof JsonArray names)
            for (JsonElement n : names) modifiers.add(Keybind.Modifier.valueOf(n.getAsString()));
        m.keybind.set(InputConstants.getKey(key.getAsString()), modifiers);
        m.toggleOnBindRelease = flag(o, "toggleOnRelease");
    }

    /** What a share code does not mention goes back to its default; what it must not mention stays as it is. */
    private static void options(Module m, JsonObject options, boolean own) {
        for (SettingGroup group : m.settings)
            for (Setting<?> s : group) {
                if (!own && !Share.shareable(m, s)) continue;
                JsonElement value = options.get(s.name);
                try {
                    if (value != null) Visuals.value(s, value);
                    else if (s.wasChanged()) s.reset();
                } catch (RuntimeException e) {
                    System.err.println("[Aqua] setting " + m.name + "/" + s.name + " skipped: " + e);
                }
            }
    }

    /**
     * Modules the profile does not know (say, from an addon installed later) keep their state. own: a backup, which
     * brings back even what is yours alone. Returns what there is to say about it, or nothing.
     */
    static String apply(JsonObject root, boolean own) {
        JsonObject stored = root.getAsJsonObject("modules");
        List<Module> off = new ArrayList<>(), on = new ArrayList<>();
        // Decided up front, so the outcome does not depend on the order in which modules are switched.
        List<Module> wanted = new ArrayList<>(), staying = new ArrayList<>();
        for (Module m : Modules.get().getAll()) {
            if (m.serialize && stored.get(m.name) instanceof JsonObject o) {
                if (flag(o, "active")) wanted.add(m);
            } else if (m.isActive()) staying.add(m);
        }
        Map<Module, Module> locked = Conflicts.refused(wanted, staying);
        int failed = 0;
        for (Module m : Modules.get().getAll()) {
            if (!m.serialize || !(stored.get(m.name) instanceof JsonObject o)) continue;
            try {
                bind(m, o);
                if (o.get("settings") instanceof JsonObject options) options(m, options, own);
            } catch (RuntimeException e) {
                System.err.println("[Aqua] profile bind for " + m.name + " skipped: " + e);
                failed++;
            }
            boolean active = flag(o, "active") && !locked.containsKey(m);
            if (active != m.isActive()) (active ? on : off).add(m);
        }
        // Everything off first, so modules that exclude each other never overlap.
        off.addAll(on);
        for (Module m : off) {
            try {
                m.toggle();
            } catch (RuntimeException e) {
                System.err.println("[Aqua] profile toggle for " + m.name + " failed: " + e);
                failed++;
            }
        }
        try {
            if (root.has("settings")) Config.adopt(root.getAsJsonObject("settings"), own);
        } catch (RuntimeException e) {
            System.err.println("[Aqua] profile settings skipped: " + e);
            failed++;
        }
        int missing = root.get("addons") instanceof JsonObject addons ? Features.apply(addons) : 0;
        Toasts.rebase();
        Conflicts.tellSkipped(locked);
        return (missing == 0 ? "" : missing == 1 ? " • 1 addon is not installed" : " • " + missing + " addons are not installed")
            + (locked.isEmpty() ? "" : " • " + locked.size() + " locked left off")
            + (failed == 0 ? "" : " • " + failed + " item(s) skipped, see log");
    }
}
