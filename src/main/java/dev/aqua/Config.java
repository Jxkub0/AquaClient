/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.annotations.SerializedName;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

public final class Config {
    static final int MAX_NAME = 32;

    public enum GlassStyle { LIQUID, FLAT }
    public enum ThemeMode { LIGHT, DARK, CLEAR }
    public enum Accent { CYAN, VIOLET, AQUA_MIX, ICE_WHITE }
    public enum ButtonSize { COMPACT, NORMAL, LARGE }

    /** Yart was called 55N until 1.1.5. */
    public enum VisualSource { METEOR, @SerializedName(value = "Yart", alternate = {"YART", "yart", "55N", "55n", "N55"}) YART }

    /** x and y are 0..1 of the free space left by the widget, so it stays on screen at any resolution. */
    public static final class HudWidget {
        public boolean enabled = true;
        public float x, y;

        public HudWidget() {}
        HudWidget(float x, float y) { place(x, y); }

        void place(float x, float y) {
            this.x = x;
            this.y = y;
        }

        private void sanitize(HudWidget fallback) {
            x = Data.range(x, 0, 1, fallback.x);
            y = Data.range(y, 0, 1, fallback.y);
        }
    }

    public static final class Hud {
        public boolean snap = true;
        public HudWidget watermark = new HudWidget(0.009f, 0.014f);
        public HudWidget modules = new HudWidget(0.991f, 0.014f);
        public HudWidget info = new HudWidget(0.009f, 0.064f);
        /** Of these only the place counts: whether they show is up to their module. */
        public HudWidget keystrokes = new HudWidget(0.009f, 0.45f);
        public HudWidget inventory = new HudWidget(0.991f, 0.52f);
        public HudWidget totems = new HudWidget(0.68f, 0.986f);
        public HudWidget direction = new HudWidget(0.5f, 0.09f);
        public HudWidget hotkeys = new HudWidget(0.009f, 0.24f);

        public HudWidget music = new HudWidget(0.991f, 0.986f);

        private HudWidget[] all() {
            return new HudWidget[] {watermark, modules, info, keystrokes, inventory, totems, direction, hotkeys, music};
        }

        void resetPositions() {
            HudWidget[] now = all(), fresh = new Hud().all();
            for (int i = 0; i < now.length; i++) now[i].place(fresh[i].x, fresh[i].y);
        }

        private void sanitize() {
            Hud fresh = new Hud();
            if (watermark == null) watermark = fresh.watermark;
            if (modules == null) modules = fresh.modules;
            if (info == null) info = fresh.info;
            if (keystrokes == null) keystrokes = fresh.keystrokes;
            if (inventory == null) inventory = fresh.inventory;
            if (totems == null) totems = fresh.totems;
            if (direction == null) direction = fresh.direction;
            if (hotkeys == null) hotkeys = fresh.hotkeys;
            if (music == null) music = fresh.music;
            HudWidget[] now = all(), defaults = fresh.all();
            for (int i = 0; i < now.length; i++) now[i].sanitize(defaults[i]);
        }
    }

    public static final class Data {
        public String name = "";
        public boolean setupCompleted;
        public boolean notifications = true;
        /** The key's name, or empty for none. */
        public String panicKey = "";
        public boolean hideHudOnPanic = true;
        public GlassStyle glassStyle = GlassStyle.LIQUID;
        public ThemeMode themeMode = ThemeMode.CLEAR;
        public Accent accent = Accent.AQUA_MIX;
        public ButtonSize buttonSize = ButtonSize.NORMAL;
        public float cornerRounding = 12, blurDepth = 5, fontSize = 16, animationSpeed = 1;

        public Set<String> favorites = new LinkedHashSet<>();
        public Map<String, String> tabOverrides = new HashMap<>();
        public Hud hud = new Hud();
        /** Our visuals by module name: on or off, key and options. */
        public JsonObject visuals = new JsonObject();
        /** Which of the two sets of visuals is in use, and what waits in the other. */
        public VisualSource visualSource = VisualSource.METEOR;
        public Set<String> visualsPaused = new LinkedHashSet<>();

        /** Repairs missing or out-of-range values from a hand-edited file. */
        private void sanitize() {
            name = name == null ? "" : name.strip();
            if (name.length() > MAX_NAME) name = name.substring(0, MAX_NAME).strip();
            if (panicKey == null || Panic.parse(panicKey) == null) panicKey = "";
            if (favorites == null) favorites = new LinkedHashSet<>();
            if (tabOverrides == null) tabOverrides = new HashMap<>();
            favorites.removeIf(Objects::isNull);
            tabOverrides.values().removeIf(tab -> tab == null || !Bridge.MOVABLE.contains(tab));
            if (hud == null) hud = new Hud();
            if (visuals == null) visuals = new JsonObject();
            if (visualSource == null) visualSource = VisualSource.METEOR;
            if (visualsPaused == null) visualsPaused = new LinkedHashSet<>();
            visualsPaused.removeIf(Objects::isNull);
            hud.sanitize();
            if (glassStyle == null) glassStyle = GlassStyle.LIQUID;
            if (themeMode == null) themeMode = ThemeMode.CLEAR;
            if (accent == null) accent = Accent.AQUA_MIX;
            if (buttonSize == null) buttonSize = ButtonSize.NORMAL;
            cornerRounding = range(cornerRounding, 0, 24, 12);
            blurDepth = range(blurDepth, 0, 10, 5);
            fontSize = range(fontSize, 14, 18, 16);
            animationSpeed = range(animationSpeed, 0.5f, 2, 1);
        }

        private static float range(float v, float min, float max, float fallback) {
            return Float.isFinite(v) ? Math.clamp(v, min, max) : fallback;
        }
    }

    private static final Pattern OLD_NAMES =
        Pattern.compile("\"(hole-esp|low-fire|fireflies|custom-fov|color-grading|motion-blur)-55n\"");
    public static Data data = new Data();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("aqua_client_config.json");

    /** The chosen name, or the account name if none is saved. */
    static String user() {
        return data.name.isBlank() ? Minecraft.getInstance().getUser().getName() : data.name;
    }

    static void load() {
        if (!Files.exists(FILE)) return;
        boolean intact = false;
        try {
            JsonObject json = JsonParser.parseString(renamed(Files.readString(FILE))).getAsJsonObject();
            intact = dropUnreadable(json);
            data = parse(json);
        } catch (IOException | RuntimeException e) {
            System.err.println("[Aqua] config load failed, using defaults: " + e);
        }
        if (intact) return;
        // The next save replaces the file, so keep what could not be read.
        try {
            Files.copy(FILE, FILE.resolveSibling(FILE.getFileName() + ".bak"), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            System.err.println("[Aqua] config backup failed: " + e);
        }
    }

    /** Files from before 1.1.5 know some visuals by their old names. */
    static String renamed(String json) { return OLD_NAMES.matcher(json).replaceAll("\"$1-yart\""); }

    /** Missing fields keep their defaults, so files from older versions load as they are. */
    private static Data parse(JsonObject json) {
        Data loaded = new Gson().fromJson(json, Data.class);
        loaded.sanitize();
        return loaded;
    }

    /** Removes the fields that have the wrong type, so one bad value does not cost all the others. */
    private static boolean dropUnreadable(JsonObject json) {
        boolean intact = true;
        for (String key : List.copyOf(json.keySet())) {
            JsonObject one = new JsonObject();
            one.add(key, json.get(key));
            try {
                new Gson().fromJson(one, Data.class);
            } catch (RuntimeException e) {
                System.err.println("[Aqua] config: ignoring unreadable \"" + key + "\": " + e.getMessage());
                json.remove(key);
                intact = false;
            }
        }
        return intact;
    }

    /** The live settings as JSON, for a profile. */
    static JsonElement snapshot() {
        Visuals.capture();
        return new Gson().toJsonTree(data);
    }

    /** Switches to settings from a profile. Who you are and whether setup ran are not part of a profile. */
    static void adopt(JsonElement json) {
        JsonObject settings = json.getAsJsonObject().deepCopy();
        dropUnreadable(settings);
        Data next = parse(settings);
        next.name = data.name;
        next.setupCompleted = data.setupCompleted;
        // Profiles saved before 1.0.7 have no say in this.
        if (!settings.has("notifications")) next.notifications = data.notifications;
        // Nor those from before 1.1.2 in these.
        if (!settings.has("panicKey")) next.panicKey = data.panicKey;
        if (!settings.has("hideHudOnPanic")) next.hideHudOnPanic = data.hideHudOnPanic;
        // Nor those from before 1.1.3 in the visuals.
        Visuals.capture();
        if (!settings.has("visuals")) {
            next.visuals = data.visuals;
            next.visualSource = data.visualSource;
            next.visualsPaused = data.visualsPaused;
        }
        data = next;
        Visuals.applySettings();
        Visuals.adjust();
        Panic.sync();
        save();
    }

    /** One writer thread keeps saves in order without blocking the render thread. */
    private static final ExecutorService WRITER = Executors.newSingleThreadExecutor(
        Thread.ofPlatform().daemon().name("aqua-config").factory());

    static void save() {
        Visuals.capture();
        String json = new GsonBuilder().setPrettyPrinting().create().toJson(data);
        io(() -> write(json));
    }

    /** Saves and waits for the writer: its thread would otherwise be cut off when the game exits. */
    static void flush() {
        save();
        try {
            WRITER.submit(() -> {}).get(3, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | TimeoutException e) {
            System.err.println("[Aqua] config not saved in time: " + e);
        }
    }

    /** Runs file work off the render thread, in order. */
    public static void io(Runnable work) { WRITER.execute(work); }

    /** Writes next to the target first, so a crash cannot leave a half-written file. */
    public static void replace(Path file, String text) throws IOException {
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(tmp, text);
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
    }

    private static void write(String json) {
        try {
            replace(FILE, json);
        } catch (IOException e) {
            System.err.println("[Aqua] config save failed: " + e);
        }
    }
}
