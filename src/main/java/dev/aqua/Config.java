/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.fabricmc.loader.api.FabricLoader;

public final class Config {
    public enum GlassStyle { LIQUID, FLAT }
    public enum ThemeMode { LIGHT, DARK, CLEAR }
    public enum Accent { CYAN, VIOLET, AQUA_MIX, ICE_WHITE }
    public enum ButtonSize { COMPACT, NORMAL, LARGE }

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

        void resetPositions() {
            Hud fresh = new Hud();
            watermark.place(fresh.watermark.x, fresh.watermark.y);
            modules.place(fresh.modules.x, fresh.modules.y);
            info.place(fresh.info.x, fresh.info.y);
        }

        private void sanitize() {
            Hud fresh = new Hud();
            if (watermark == null) watermark = fresh.watermark;
            if (modules == null) modules = fresh.modules;
            if (info == null) info = fresh.info;
            watermark.sanitize(fresh.watermark);
            modules.sanitize(fresh.modules);
            info.sanitize(fresh.info);
        }
    }

    public static final class Data {
        public String name = "";
        public boolean setupCompleted;
        public boolean notifications = true;
        public GlassStyle glassStyle = GlassStyle.LIQUID;
        public ThemeMode themeMode = ThemeMode.CLEAR;
        public Accent accent = Accent.AQUA_MIX;
        public ButtonSize buttonSize = ButtonSize.NORMAL;
        public float cornerRounding = 12, blurDepth = 5, fontSize = 16, animationSpeed = 1;

        public Set<String> favorites = new LinkedHashSet<>();
        public Map<String, String> tabOverrides = new HashMap<>();
        public Hud hud = new Hud();

        /** Repairs missing or out-of-range values from a hand-edited file. */
        private void sanitize() {
            if (name == null) name = "";
            if (favorites == null) favorites = new LinkedHashSet<>();
            if (tabOverrides == null) tabOverrides = new HashMap<>();
            if (hud == null) hud = new Hud();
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

    public static Data data = new Data();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("aqua_client_config.json");

    static void load() {
        try {
            if (!Files.exists(FILE)) return;
            Data loaded = new GsonBuilder().create().fromJson(Files.readString(FILE), Data.class);
            if (loaded != null) {
                loaded.sanitize();
                data = loaded;
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[Aqua] config load failed: " + e);
        }
    }

    /** The live settings as JSON, for a profile. */
    static JsonElement snapshot() { return new GsonBuilder().create().toJsonTree(data); }

    /** Switches to settings from a profile. Who you are and whether setup ran are not part of a profile. */
    static void adopt(JsonElement json) {
        Data next = new GsonBuilder().create().fromJson(json, Data.class);
        if (next == null) return;
        next.sanitize();
        next.name = data.name;
        next.setupCompleted = data.setupCompleted;
        // Profiles saved before 1.0.7 have no say in this.
        if (!json.getAsJsonObject().has("notifications")) next.notifications = data.notifications;
        data = next;
        save();
    }

    /** One writer thread keeps saves in order without blocking the render thread. */
    private static final ExecutorService WRITER = Executors.newSingleThreadExecutor(
        Thread.ofPlatform().daemon().name("aqua-config").factory());

    static void save() {
        String json = new GsonBuilder().setPrettyPrinting().create().toJson(data);
        io(() -> write(json));
    }

    /** Runs file work off the render thread, in order. */
    static void io(Runnable work) { WRITER.execute(work); }

    /** Writes next to the target first, so a crash cannot leave a half-written file. */
    static void replace(Path file, String text) throws IOException {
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
