/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

/** Share codes, HUD layouts and backups: all three are a line of text that can be pasted or kept in a .txt file. */
final class Share {
    enum Kind {
        CONFIG("CFG", "config code"), HUD("HUD", "HUD layout"), BACKUP("BAK", "backup");

        final String mark, label;

        Kind(String mark, String label) {
            this.mark = mark;
            this.label = label;
        }
    }

    /** Something read but not applied yet. */
    record Parcel(Kind kind, JsonObject root, String from, List<Change> changes) {}
    record Change(String what, String before, String after) {}
    record Saved(String name, long at) {}

    static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("aqua_client_exports");
    private static final int MOST = 8 << 20;
    private static final Pattern CODE = Pattern.compile("AQUA(CFG|HUD|BAK)1:([A-Za-z0-9_\\-=\\s]+)");
    /** The only settings of ours that go into a share code. Nothing about you, your servers or your keys. */
    private static final Set<String> SHARED = Set.of("glassStyle", "themeMode", "accent", "accentA", "accentB", "themePreset", "glassOpacity", "glassEdge",
        "buttonSize", "cornerRounding", "blurDepth", "fontSize", "animationSpeed", "animatedOrbs", "transitions", "reduceMotion",
        "layout", "custom", "uiScale", "spacing", "tabColumns", "hud", "favorites", "tabOverrides", "visualSource", "standalone", "hideSourceSwitch",
        "pairLayouts", "themeLayouts", "glassUi", "glassContainers", "glassHotbar", "glassTooltips", "glassBossBar", "glassTabList", "glassChat",
        "glassMenus", "menuOrbs", "pauseHubButton");

    static volatile List<Saved> files = List.of();
    static volatile String notice = "";
    /** How everything was before the last import. */
    private static JsonObject before;

    private Share() {}

    // ---- what goes in ----
    /**
     * By type, as only those are certain to hold no more than a choice or a number. Text can be anything: a password for
     * a login module, an address, a name. Positions can give a base away.
     */
    static boolean shareable(Module m, Setting<?> s) {
        return s instanceof BoolSetting || s instanceof IntSetting || s instanceof DoubleSetting || s instanceof EnumSetting<?>
            || s instanceof ColorSetting || s instanceof BlockSetting || s instanceof BlockListSetting || s instanceof ItemSetting
            || s instanceof ItemListSetting || s instanceof EntityTypeListSetting || s instanceof EnchantmentListSetting
            || s instanceof ParticleTypeListSetting || s instanceof StatusEffectListSetting || s instanceof StorageBlockListSetting
            || s instanceof SoundEventListSetting || m instanceof Visual && s instanceof ProvidedStringSetting;
    }

    static JsonObject pack(Kind kind) {
        JsonObject root = new JsonObject();
        root.addProperty("format", 1);
        if (kind == Kind.HUD) {
            root.add("hud", hud());
            return root;
        }
        JsonObject settings = Config.everything();
        if (kind == Kind.CONFIG) settings.keySet().retainAll(SHARED);
        else settings.remove("setupCompleted");
        root.add("settings", settings);
        JsonObject modules = new JsonObject();
        for (Module m : Modules.get().getAll()) {
            if (!m.serialize) continue;
            JsonObject options = new JsonObject(), o = kind == Kind.BACKUP ? ProfileStore.state(m) : new JsonObject();
            for (SettingGroup group : m.settings)
                for (Setting<?> s : group) {
                    if (!s.wasChanged() || kind == Kind.CONFIG && !shareable(m, s)) continue;
                    try {
                        JsonElement value = Visuals.value(s);
                        if (value != null) options.add(s.name, value);
                    } catch (RuntimeException e) {
                        System.err.println("[Aqua] " + m.name + "/" + s.name + " left out: " + e);
                    }
                }
            // A code only names what differs from a fresh installation; the rest is off and as it came.
            if (kind == Kind.CONFIG && !m.isActive() && options.isEmpty()) continue;
            if (kind == Kind.CONFIG) o.addProperty("active", m.isActive());
            o.add("settings", options);
            modules.add(m.name, o);
        }
        root.add("modules", modules);
        root.add("addons", Features.addons(kind == Kind.CONFIG));
        return root;
    }

    /** What of a saved profile may be shared: no keys, no texts, nothing of the settings beyond those that a code may hold. */
    static JsonObject shared(JsonObject profile) {
        JsonObject root = new JsonObject(), modules = new JsonObject(), from = profile.getAsJsonObject("modules");
        root.addProperty("format", 1);
        JsonObject settings = profile.get("settings") instanceof JsonObject s ? s.deepCopy() : new JsonObject(), visuals = settings.get("visuals") instanceof JsonObject v ? v : new JsonObject();
        settings.keySet().retainAll(SHARED);
        root.add("settings", settings);
        for (Module m : Modules.get().getAll()) {
            if (!m.serialize || !(from.get(m.name) instanceof JsonObject was)) continue;
            JsonObject o = new JsonObject(), options = new JsonObject();
            // A profile only has the options of our own modules.
            if (visuals.get(m.name) instanceof JsonObject all && all.get("settings") instanceof JsonObject given)
                for (SettingGroup group : m.settings)
                    for (Setting<?> s : group) if (given.has(s.name) && shareable(m, s)) options.add(s.name, given.get(s.name));
            boolean active = ProfileStore.flag(was, "active");
            if (!active && options.isEmpty()) continue;
            o.addProperty("active", active);
            o.add("settings", options);
            modules.add(m.name, o);
        }
        root.add("modules", modules);
        JsonObject addons = new JsonObject();
        if (profile.get("addons") instanceof JsonObject all) all.entrySet().forEach(e -> { if (Features.listed(e.getKey())) addons.add(e.getKey(), e.getValue()); });
        root.add("addons", addons);
        return root;
    }

    /** Places and looks of the widgets, but not which of them are on. */
    private static JsonObject hud() {
        JsonObject all = new Gson().toJsonTree(Config.data.hud).getAsJsonObject(), out = new JsonObject(), sizes = new JsonObject();
        for (Map.Entry<String, JsonElement> e : all.entrySet())
            if (e.getValue() instanceof JsonObject widget && widget.has("x")) {
                widget.remove("enabled");
                out.add(e.getKey(), widget);
            }
        for (HudOverlay.Widget w : HudOverlay.Widget.values()) {
            if (w.visual() == null) continue;
            JsonArray size = new JsonArray();
            size.add(w.scale());
            size.add(w.opacity());
            sizes.add(w.name(), size);
        }
        out.add("sizes", sizes);
        return out;
    }

    // ---- codes ----
    static String code(Kind kind) { return code(kind, pack(kind)); }

    private static String code(Kind kind, JsonObject root) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (DeflaterOutputStream deflate = new DeflaterOutputStream(out)) {
            deflate.write(root.toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        return "AQUA" + kind.mark + "1:" + Base64.getUrlEncoder().withoutPadding().encodeToString(out.toByteArray());
    }

    /** Finds the code in any text around it. */
    static Parcel read(String text, String from) throws IOException {
        Matcher code = CODE.matcher(text);
        if (!code.find()) throw new IOException("There is no Aqua code in it");
        Kind kind = Kind.CONFIG;
        for (Kind k : Kind.values()) if (k.mark.equals(code.group(1))) kind = k;
        try (InflaterInputStream in = new InflaterInputStream(new ByteArrayInputStream(
            Base64.getUrlDecoder().decode(code.group(2).replaceAll("\\s", ""))))) {
            byte[] json = in.readNBytes(MOST + 1);
            if (json.length > MOST) throw new IOException("The code is too large");
            JsonObject root = JsonParser.parseString(Config.renamed(new String(json, StandardCharsets.UTF_8))).getAsJsonObject();
            if (kind != Kind.HUD) Merges.migrate(root.get("settings") instanceof JsonObject settings ? settings : null, root.get("modules") instanceof JsonObject modules ? modules : null);
            // Whatever it claims: a code from somebody else only gets to touch what a code may hold.
            if (kind == Kind.CONFIG && root.get("settings") instanceof JsonObject settings) settings.keySet().retainAll(SHARED);
            return new Parcel(kind, root, from, List.of());
        } catch (RuntimeException | java.util.zip.ZipException | java.io.EOFException e) {
            throw new IOException("The code is damaged or incomplete", e);
        }
    }

    /** As it would be read back. */
    static JsonObject parsed(JsonObject root) { return JsonParser.parseString(root.toString()).getAsJsonObject(); }

    // ---- what would change ----
    private static Parcel compared(Parcel p) {
        List<Change> out = new ArrayList<>();
        if (p.kind == Kind.HUD) {
            JsonObject now = hud();
            for (Map.Entry<String, JsonElement> e : p.root.getAsJsonObject("hud").entrySet())
                if (!e.getKey().equals("sizes") || !e.getValue().equals(now.get("sizes"))) compare("HUD • " + words(e.getKey()), now.get(e.getKey()), e.getValue(), out);
            return new Parcel(p.kind, p.root, p.from, out);
        }
        if (p.root.get("settings") instanceof JsonObject settings) {
            JsonObject now = Config.everything(), next = Config.merged(settings, p.kind == Kind.BACKUP);
            now.remove("visuals");
            for (String key : next.keySet())
                if (!key.equals("visuals") && !key.equals("recent") && settings.has(key)) compare(words(key), now.get(key), next.get(key), out);
        }
        if (p.root.get("modules") instanceof JsonObject modules)
            for (Module m : Modules.get().getAll()) {
                if (!(modules.get(m.name) instanceof JsonObject o)) {
                    if (p.kind == Kind.CONFIG && m.serialize && m.isActive()) out.add(new Change(m.title, "on", "off"));
                    continue;
                }
                boolean active = ProfileStore.flag(o, "active");
                if (active != m.isActive()) out.add(new Change(m.title, m.isActive() ? "on" : "off", active ? "on" : "off"));
                if (o.get("key") instanceof JsonElement key && !key.getAsString().equals(m.keybind.key.getName()))
                    out.add(new Change(m.title + " • keybind", m.keybind.key.getName(), key.getAsString()));
                JsonObject options = o.get("settings") instanceof JsonObject given ? given : new JsonObject();
                for (SettingGroup group : m.settings)
                    for (Setting<?> s : group) {
                        if (p.kind == Kind.CONFIG && !shareable(m, s)) continue;
                        JsonElement next = options.get(s.name);
                        if (next == null && !s.wasChanged()) continue;
                        JsonElement now = Visuals.value(s);
                        if (next == null) out.add(new Change(m.title + " • " + s.title, brief(now), "default"));
                        else compare(m.title + " • " + s.title, now, next, out);
                    }
            }
        if (p.root.get("addons") instanceof JsonObject addons) Features.compare(addons, out);
        out.sort(Comparator.comparing(Change::what, String.CASE_INSENSITIVE_ORDER));
        return new Parcel(p.kind, p.root, p.from, out);
    }

    private static void compare(String what, JsonElement now, JsonElement next, List<Change> out) {
        if (next instanceof JsonObject o) {
            JsonObject old = now instanceof JsonObject n ? n : new JsonObject();
            for (String key : o.keySet()) compare(what + " • " + words(key), old.get(key), o.get(key), out);
            return;
        }
        if (next == null || next.equals(now) || next.isJsonNull() && now == null) return;
        // Numbers may have been written with more digits than they are kept with.
        if (number(now) && number(next) && Math.abs(now.getAsDouble() - next.getAsDouble()) < 1e-4) return;
        boolean color = what.endsWith("Accent A") || what.endsWith("Accent B") || what.endsWith(" Color");
        out.add(new Change(what, color && number(now) ? hex(now) : brief(now), color && number(next) ? hex(next) : brief(next)));
    }

    private static String hex(JsonElement e) { return String.format(Locale.ROOT, "#%06X", e.getAsInt() & 0xFFFFFF); }

    private static boolean number(JsonElement e) { return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber(); }

    private static String brief(JsonElement e) {
        if (e == null || e.isJsonNull()) return "–";
        if (e instanceof JsonArray list) return list.size() + (list.size() == 1 ? " entry" : " entries");
        if (number(e)) return e.getAsDouble() == Math.rint(e.getAsDouble()) ? String.valueOf(Math.round(e.getAsDouble()))
            : String.format(Locale.ROOT, "%.2f", e.getAsDouble());
        String s = e.isJsonPrimitive() ? e.getAsString() : e.toString();
        return s.isEmpty() ? "empty" : s.length() > 40 ? s.substring(0, 39) + "…" : s;
    }

    /** cornerRounding: Corner Rounding. */
    private static String words(String key) {
        String s = key.replaceAll("([a-z])([A-Z])", "$1 $2").replace('_', ' ').replace('-', ' ');
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    // ---- applying ----
    static void apply(Parcel p) { apply(p, true); }

    /** keep: another backup first. */
    static void apply(Parcel p, boolean keep) {
        if (keep) Backups.keep("import");
        JsonObject old = pack(Kind.BACKUP);
        String outcome;
        if (p.kind == Kind.HUD) {
            JsonObject hud = p.root.getAsJsonObject("hud").deepCopy(), settings = new JsonObject();
            JsonElement sizes = hud.remove("sizes");
            settings.add("hud", hud);
            Config.adopt(settings, false);
            if (sizes instanceof JsonObject each)
                for (HudOverlay.Widget w : HudOverlay.Widget.values())
                    if (w.visual() != null && each.get(w.name()) instanceof JsonArray size && size.size() == 2) {
                        w.scale(size.get(0).getAsFloat());
                        w.opacity(size.get(1).getAsFloat());
                    }
            outcome = "";
        } else {
            JsonObject root = p.root.deepCopy();
            if (p.kind == Kind.CONFIG && root.get("modules") instanceof JsonObject named)
                // What the code leaves out was off where it comes from. Keys are never part of it.
                for (Module m : Modules.get().getAll()) {
                    if (!m.serialize) continue;
                    if (named.get(m.name) instanceof JsonObject o) o.remove("key");
                    else if (m.isActive()) m.toggle();
                }
            outcome = ProfileStore.apply(root, p.kind == Kind.BACKUP);
        }
        before = old;
        tell((p.kind == Kind.BACKUP ? "Restored " : "Imported ") + p.from + outcome, true);
    }

    static boolean undoable() { return before != null; }

    static void undo() {
        if (before == null) return;
        JsonObject root = before;
        before = null;
        ProfileStore.apply(root, true);
        tell("Everything is as it was before the import", true);
    }

    // ---- files ----
    static void tell(String message, boolean good) {
        notice = message;
        Toasts.push("share", message, good ? Toasts.Kind.GOOD : Toasts.Kind.BAD);
    }

    static void refresh() { Config.io(Share::scan); }

    private static void scan() {
        List<Saved> found = new ArrayList<>();
        if (Files.isDirectory(DIR))
            try (DirectoryStream<Path> dir = Files.newDirectoryStream(DIR, "*.txt")) {
                for (Path file : dir) {
                    String name = file.getFileName().toString();
                    found.add(new Saved(name.substring(0, name.length() - 4), Files.getLastModifiedTime(file).toMillis()));
                }
            } catch (IOException | RuntimeException e) {
                System.err.println("[Aqua] export list failed: " + e);
            }
        found.sort(Comparator.comparingLong(Saved::at).reversed());
        files = List.copyOf(found);
    }

    /** The file that would be replaced, or null. Looked for on the disk: it may have been put there a moment ago. */
    static Saved taken(String name) {
        for (Saved f : files) if (f.name.equalsIgnoreCase(name) && Files.exists(DIR.resolve(f.name + ".txt"))) return f;
        Path file = DIR.resolve(name + ".txt");
        try {
            return Files.exists(file) ? new Saved(name, Files.getLastModifiedTime(file).toMillis()) : null;
        } catch (IOException e) {
            return new Saved(name, 0);
        }
    }

    static String text(Kind kind, JsonObject root) {
        return "Aqua Client " + version() + " • " + kind.label + "\n"
            + (kind == Kind.BACKUP ? "This is a full backup, with your servers and names in it. Keep it to yourself.\n" : "")
            + "To use it: Settings > Share & Backup > Import, or put this file into config/aqua_client_exports.\n\n" + code(kind, root) + "\n";
    }

    /** replace: somebody was asked and said yes; nothing is written over otherwise. */
    static void save(String name, Kind kind, boolean replace) {
        String text = text(kind, pack(kind));
        Config.io(() -> {
            try {
                Files.createDirectories(DIR);
                if (!replace && taken(name) != null) throw new IOException("there already is a file with that name");
                Config.replace(DIR.resolve(name + ".txt"), text);
                tell("Saved as " + name + ".txt", true);
            } catch (IOException e) {
                System.err.println("[Aqua] export failed: " + e);
                tell("Could not save the file: " + Disk.reason(e), false);
            }
            scan();
        });
    }

    /** Reads a file, then hands over what it would change, on the render thread. */
    static void open(String name, Consumer<Parcel> then) {
        Config.io(() -> {
            try {
                Path file = DIR.resolve(name + ".txt");
                if (Files.size(file) > MOST) throw new IOException("The file is too large");
                Parcel parcel = read(Files.readString(file), name + ".txt");
                Minecraft.getInstance().execute(() -> show(parcel, then));
            } catch (IOException | RuntimeException e) {
                System.err.println("[Aqua] import failed: " + e);
                tell("Could not read " + name + ".txt: " + Disk.reason(e), false);
            }
        });
    }

    static void paste(Consumer<Parcel> then) {
        try {
            show(read(Minecraft.getInstance().keyboardHandler.getClipboard(), "the pasted code"), then);
        } catch (IOException e) {
            tell("Nothing to import: " + e.getMessage(), false);
        }
    }

    private static void show(Parcel parcel, Consumer<Parcel> then) {
        try {
            then.accept(compared(parcel));
        } catch (RuntimeException e) {
            System.err.println("[Aqua] import failed: " + e);
            tell("Nothing to import: the code is damaged", false);
        }
    }

    /** A profile from its file. */
    static void copy(JsonObject profile, String name) {
        try {
            Minecraft.getInstance().keyboardHandler.setClipboard(code(Kind.CONFIG, shared(profile)));
            tell("Copied \"" + name + "\" as a share code", true);
        } catch (RuntimeException e) {
            System.err.println("[Aqua] profile not shared: " + e);
            tell("That profile can't be shared", false);
        }
    }

    static void copy(Kind kind) {
        Minecraft.getInstance().keyboardHandler.setClipboard(code(kind));
        tell("Copied the " + kind.label, true);
    }

    static void delete(String name) {
        Config.io(() -> {
            try {
                Files.deleteIfExists(DIR.resolve(name + ".txt"));
                tell("Deleted " + name + ".txt", true);
            } catch (IOException e) {
                tell("Could not delete " + name + ".txt", false);
            }
            scan();
        });
    }

    private static String version() {
        return FabricLoader.getInstance().getModContainer("aquaclient").map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("");
    }
}
