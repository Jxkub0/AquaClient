/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.google.gson.GsonBuilder;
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

    public static final class Data {
        public String name = "";
        public boolean setupCompleted;
        public GlassStyle glassStyle = GlassStyle.LIQUID;
        public ThemeMode themeMode = ThemeMode.CLEAR;
        public Accent accent = Accent.AQUA_MIX;
        public ButtonSize buttonSize = ButtonSize.NORMAL;
        public float cornerRounding = 12, blurDepth = 5, fontSize = 16, animationSpeed = 1;

        public Set<String> favorites = new LinkedHashSet<>();
        public Map<String, String> tabOverrides = new HashMap<>();

        /** Repairs missing or out-of-range values from a hand-edited file. */
        private void sanitize() {
            if (name == null) name = "";
            if (favorites == null) favorites = new LinkedHashSet<>();
            if (tabOverrides == null) tabOverrides = new HashMap<>();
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

    /** One writer thread keeps saves in order without blocking the render thread. */
    private static final ExecutorService WRITER = Executors.newSingleThreadExecutor(
        Thread.ofPlatform().daemon().name("aqua-config").factory());

    static void save() {
        String json = new GsonBuilder().setPrettyPrinting().create().toJson(data);
        WRITER.execute(() -> write(json));
    }

    private static void write(String json) {
        try {
            Path tmp = FILE.resolveSibling("aqua_client_config.json.tmp");
            Files.writeString(tmp, json);
            Files.move(tmp, FILE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            System.err.println("[Aqua] config save failed: " + e);
        }
    }
}
