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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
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
    /** CUSTOM: the two colors in accentA and accentB. */
    public enum Accent { CYAN, VIOLET, AQUA_MIX, ICE_WHITE, CUSTOM }
    public enum ButtonSize { COMPACT, NORMAL, LARGE }
    public enum Layout { CLASSIC, SIDEBAR, COMPACT, CUSTOM }
    /** DOCKED keeps its place free, SLIDE comes in over the grid, INLINE opens under the module. */
    public enum Drawer { DOCKED, SLIDE, INLINE }
    public enum Align { AUTO, LEFT, CENTER, RIGHT }
    /** What the HUD does while something else is open. */
    public enum Aware { SHOW, DIM, HIDE }
    /** How the module list shows which client a module belongs to. */
    public enum Mark { BAR, BADGE, TEXT, OFF }
    /** How much the glass may cost. AUTO goes by the graphics chip, see Quality. */
    public enum GlassQuality { AUTO, ULTRA, BALANCED, LITE }
    /** What it takes to panic: IGNORE switches the key off altogether. */
    public enum PanicGuard { OFF, IGNORE, DOUBLE_TAP, HOLD }

    /** A part of the menu, in canvas units. */
    public static final class Zone {
        public float x, y, w, h;

        public Zone() {}
        Zone(float x, float y, float w, float h) { set(x, y, w, h); }

        void set(float x, float y, float w, float h) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
        }

        private static Zone sane(Zone zone, Zone fallback) {
            if (zone == null || !Float.isFinite(zone.x + zone.y + zone.w + zone.h)) return fallback;
            zone.w = Math.clamp(zone.w, 24, 1288);
            zone.h = Math.clamp(zone.h, 20, 724);
            zone.x = Math.clamp(zone.x, 0, 1288 - zone.w);
            zone.y = Math.clamp(zone.y, 0, 724 - zone.h);
            return zone;
        }
    }

    /** Where everything in the menu goes. */
    public static final class Zones {
        public Zone header, nav, tools, grid, drawer;
        /** Tabs from top to bottom instead of from left to right. */
        public boolean sidebar;
        public int columns = 3;
        public Drawer drawerMode = Drawer.DOCKED;

        private void sanitize() {
            Zones fallback = Layouts.classic();
            header = Zone.sane(header, fallback.header);
            nav = Zone.sane(nav, fallback.nav);
            tools = Zone.sane(tools, fallback.tools);
            grid = Zone.sane(grid, fallback.grid);
            drawer = Zone.sane(drawer, fallback.drawer);
            columns = Math.clamp(columns, 1, 6);
            if (drawerMode == null) drawerMode = Drawer.DOCKED;
        }
    }

    /** What a theme brings back when themes and layouts go together. */
    public static final class Pairing {
        public Layout layout = Layout.CLASSIC;
        public float blur = 5;
    }

    // ---- the Aqua Menu, see AquaMenu ----
    /** What a button of it opens. */
    public enum Opens { MOD_HUB, MODULE_SELECTOR, SETTINGS }

    /** A line of text. x and y are how far it was moved; tint is a color, or below 0 for that of the theme. */
    public static final class Slot {
        public String text = "";
        public boolean show = true, glow;
        public float size = 16, x, y;
        public Align align = Align.CENTER;
        public int tint = -1;

        public Slot() {}
        Slot(String text, float size, boolean glow) {
            this.text = text;
            this.size = size;
            this.glow = glow;
        }

        private static Slot sane(Slot slot, Slot fallback) {
            if (slot == null) return fallback;
            slot.text = slot.text == null ? fallback.text : words(slot.text);
            slot.size = Data.range(slot.size, 10, 72, fallback.size);
            slot.x = Data.range(slot.x, -1288, 1288, 0);
            slot.y = Data.range(slot.y, -724, 724, 0);
            if (slot.align == null) slot.align = Align.CENTER;
            if (slot.tint >= 0) slot.tint &= 0xFFFFFF;
            return slot;
        }
    }

    public static final class Launch {
        public Opens opens;
        /** Empty for the usual name. */
        public String label = "";
        public float x, y;

        public Launch() {}
        Launch(Opens opens) { this.opens = opens; }
    }

    public static final class Launcher {
        public Slot title = new Slot("Aqua Client", 42, true), tagline = new Slot("{name} • {version}", 16, false);
        public Slot status = new Slot("{fps} FPS  •  {time}  •  {mods} modules on", 15, false);
        public Slot hint = new Slot("Click the pencil to edit all of this, or drag it anywhere  •  Esc closes", 13, false);
        /** From top to bottom, or from left to right. */
        public List<Launch> buttons = new ArrayList<>(List.of(new Launch(Opens.MOD_HUB), new Launch(Opens.MODULE_SELECTOR), new Launch(Opens.SETTINGS)));
        public boolean row, panel = true, pane = true;
        public float width = 340, height = 58, spacing = 14, opacity = 1;
        /** The corner of the pane it sits on, from the upper left to the lower right, or below 0 for anywhere: then it is this far from the middle. */
        public int pencilCorner = 1;
        public float pencilX, pencilY, pencilSize = 38, pencilOpacity = 1;

        private void sanitize() {
            Launcher fresh = new Launcher();
            title = Slot.sane(title, fresh.title);
            tagline = Slot.sane(tagline, fresh.tagline);
            status = Slot.sane(status, fresh.status);
            hint = Slot.sane(hint, fresh.hint);
            if (buttons == null) buttons = new ArrayList<>();
            Set<Opens> there = java.util.EnumSet.noneOf(Opens.class);
            buttons.removeIf(b -> b == null || b.opens == null || !there.add(b.opens));
            for (Launch b : fresh.buttons) if (!there.contains(b.opens)) buttons.add(b);
            for (Launch b : buttons) {
                b.label = b.label == null ? "" : words(b.label);
                b.x = Data.range(b.x, -1288, 1288, 0);
                b.y = Data.range(b.y, -724, 724, 0);
            }
            width = Data.range(width, 120, 400, 340);
            height = Data.range(height, 32, 90, 58);
            spacing = Data.range(spacing, 0, 60, 14);
            opacity = Data.range(opacity, 0.2f, 1, 1);
            pencilCorner = Math.clamp(pencilCorner, -1, 3);
            pencilX = Data.range(pencilX, -3000, 3000, 0);
            pencilY = Data.range(pencilY, -3000, 3000, 0);
            pencilSize = Data.range(pencilSize, 24, 64, 38);
            pencilOpacity = Data.range(pencilOpacity, 0.2f, 1, 1);
        }
    }

    static final int MAX_WORDS = 140;

    /** One line that is not too long. */
    private static String words(String s) {
        s = s.replaceAll("\\p{Cntrl}", " ");
        return s.length() > MAX_WORDS ? s.substring(0, MAX_WORDS) : s;
    }

    /** Yart was called 55N until 1.1.5. */
    public enum VisualSource { METEOR, @SerializedName(value = "Yart", alternate = {"YART", "yart", "55N", "55n", "N55"}) YART }

    /** x and y are 0..1 of the free space left by the widget, so it stays on screen at any resolution. */
    public static final class HudWidget {
        public boolean enabled = true;
        public float x, y;
        /** Of the widgets that are modules, size and opacity are settings of the module instead. */
        public float scale = 1, opacity = 1;
        /** Corner rounding in px, or below 0 for that of the menu. */
        public float corner = -1;
        public boolean border = true;
        public Align align = Align.AUTO;

        public HudWidget() {}
        HudWidget(float x, float y) { place(x, y); }
        HudWidget(float x, float y, boolean enabled) {
            this(x, y);
            this.enabled = enabled;
        }

        void resetStyle() {
            scale = opacity = 1;
            corner = -1;
            border = true;
            align = Align.AUTO;
        }

        void place(float x, float y) {
            this.x = x;
            this.y = y;
        }

        private void sanitize(HudWidget fallback) {
            x = Data.range(x, 0, 1, fallback.x);
            y = Data.range(y, 0, 1, fallback.y);
            scale = Data.range(scale, 0.5f, 2, 1);
            opacity = Data.range(opacity, 0.1f, 1, 1);
            corner = Data.range(corner, -1, 24, -1);
            if (align == null) align = Align.AUTO;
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
        public HudWidget toasts = new HudWidget(0.991f, 0.986f);
        public HudWidget coordinates = new HudWidget(0.009f, 0.114f, false);
        /** Modules with a pill of their own, by name. */
        public Map<String, HudWidget> pins = new LinkedHashMap<>();
        /** Where the Mod Hub's widgets are, by module name; those never moved are not listed. */
        public Map<String, HudWidget> widgets = new LinkedHashMap<>();
        public int toastLimit = 5;
        public Mark clientMark = Mark.BAR;
        public int meteorColor = 0x913DE2, yartColor = 0xFFB648, aquaColor = 0x5FE3F5;
        public Aware withChat = Aware.DIM, withContainers = Aware.HIDE, withDebug = Aware.HIDE;
        public boolean blurContainers;

        private HudWidget[] all() {
            return new HudWidget[] {watermark, modules, info, keystrokes, inventory, totems, direction, hotkeys, music, toasts, coordinates};
        }

        HudWidget pin(String module) {
            HudWidget at = new HudWidget(0.5f, Math.max(0, 0.8f - pins.size() % 12 * 0.05f));
            pins.put(module, at);
            return at;
        }

        void resetPositions() {
            HudWidget[] now = all(), fresh = new Hud().all();
            for (int i = 0; i < now.length; i++) {
                now[i].place(fresh[i].x, fresh[i].y);
                now[i].resetStyle();
            }
            widgets.clear();
            int row = 0;
            for (HudWidget pin : pins.values()) {
                pin.place(0.5f, Math.max(0, 0.8f - row++ % 12 * 0.05f));
                pin.resetStyle();
            }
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
            if (toasts == null) toasts = fresh.toasts;
            if (coordinates == null) coordinates = fresh.coordinates;
            if (pins == null) pins = new LinkedHashMap<>();
            pins.values().removeIf(Objects::isNull);
            for (HudWidget pin : pins.values()) pin.sanitize(new HudWidget(0.5f, 0.8f));
            if (widgets == null) widgets = new LinkedHashMap<>();
            widgets.values().removeIf(Objects::isNull);
            for (HudWidget widget : widgets.values()) widget.sanitize(new HudWidget(0.5f, 0.5f));
            toastLimit = Math.clamp(toastLimit, 1, 10);
            if (clientMark == null) clientMark = Mark.BAR;
            if (withChat == null) withChat = Aware.DIM;
            if (withContainers == null) withContainers = Aware.HIDE;
            if (withDebug == null) withDebug = Aware.HIDE;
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
        /** The key's name, empty for none, or that of AquaMenu.DEFAULT. */
        public String aquaMenuKey = AquaMenu.DEFAULT;
        /** Opens the quick search inside our menus: the modifiers and the key, empty for none. */
        public String searchKey = QuickSearch.DEFAULT;
        public Launcher aquaMenu = new Launcher();
        /** Other texts of our menus that were changed or hidden, by the names in MenuText. */
        public Map<String, String> menuText = new HashMap<>();
        public Set<String> menuHidden = new LinkedHashSet<>();
        /** The pages of the settings from left to right, or empty for the usual order. */
        public List<String> settingsOrder = new ArrayList<>();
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
        /** Visuals of the other set that were switched on by themselves. */
        public Set<String> standalone = new LinkedHashSet<>();
        /** Addons that are only here for some of their features, and which; the others stay off. */
        public Map<String, Set<String>> addonFeatures = new LinkedHashMap<>();
        /** What is switched on once its addon is loaded: the addon and the feature. */
        public Set<String> featuresWaiting = new LinkedHashSet<>();
        /** Where the addons that we downloaded came from, to see whether there is a newer one. */
        public Map<String, String> addonReleases = new LinkedHashMap<>();

        // ---- the menu ----
        public Layout layout = Layout.CLASSIC;
        /** Null until the layout designer was used. */
        public Zones custom;
        /** Size of the menu on top of the window's, whatever Minecraft's GUI scale is. */
        public float uiScale = 1;
        /** Room between things, 1 is the usual. */
        public float spacing = 1;
        /** Tabs with a number of columns of their own. */
        public Map<String, Integer> tabColumns = new HashMap<>();
        public boolean layoutSnap = true;
        public boolean autoCompact = true;
        /** In window pixels. */
        public int autoCompactWidth = 900;
        public boolean searchEverywhere, starredOnly, activeOnly, hideSourceSwitch;
        /** Last toggled first. */
        public List<String> recent = new ArrayList<>();
        public String lastProfile = "";

        // ---- the look ----
        /** The name of a preset from Theme, or empty. */
        public String themePreset = "";
        public int accentA = 0x5FE3F5, accentB = 0xA08CFF;
        public float glassOpacity = 1;
        /** How strong the bright edges of glass are, 1 is the usual. */
        public float glassEdge = 1;
        public boolean animatedOrbs = true, transitions = true, reduceMotion;
        public boolean pairLayouts;
        public Map<String, Pairing> themeLayouts = new HashMap<>();
        public boolean uiSounds;
        public float uiVolume = 0.5f;

        // ---- glass over Minecraft's own interface ----
        public boolean glassUi = true, glassContainers = true, glassHotbar = true, glassTooltips = true, glassBossBar = true,
            glassTabList = true, glassMenus = true, glassChat = true, menuOrbs = true, pauseHubButton = true;
        public GlassQuality glassQuality = GlassQuality.AUTO;
        /** Without blur and moving lights for as long as the game runs slower than this. */
        public boolean autoLite;
        public int autoLiteFps = 45;
        public boolean cleanScreenshots;
        /** The folder of the panorama behind the title screen, or empty for the game's own. */
        public String panorama = "";
        /** Your own looks from the Crosshair Designer, by name. */
        public Map<String, JsonObject> crosshairs = new LinkedHashMap<>();
        /** A line about a module, by its name. */
        public Map<String, String> notes = new HashMap<>();
        /** Which profile is loaded where, by server address. */
        public Map<String, String> serverProfiles = new LinkedHashMap<>();
        public PanicGuard panicGuard = PanicGuard.OFF;

        // ---- privacy ----
        /** Servers that are joined without a warning, see PreJoinScreen. */
        public Set<String> trustedServers = new LinkedHashSet<>();
        public boolean safeStream, fakeVanillaPanic, panicOnJoin, panicOnKick, panicOnStaff;
        /** Separated by commas. */
        public String panicServers = "", staffNames = "";

        /** Repairs missing or out-of-range values from a hand-edited file. */
        private void sanitize() {
            name = name == null ? "" : name.strip();
            if (name.length() > MAX_NAME) name = name.substring(0, MAX_NAME).strip();
            if (panicKey == null || Panic.parse(panicKey) == null) panicKey = "";
            if (aquaMenuKey == null || !aquaMenuKey.equals(AquaMenu.DEFAULT) && Panic.parse(aquaMenuKey) == null) aquaMenuKey = "";
            if (searchKey == null || !searchKey.equals(QuickSearch.DEFAULT) && !searchKey.isEmpty() && QuickSearch.parse(searchKey) == null) searchKey = QuickSearch.DEFAULT;
            if (aquaMenu == null) aquaMenu = new Launcher();
            aquaMenu.sanitize();
            if (menuText == null) menuText = new HashMap<>();
            menuText.values().removeIf(Objects::isNull);
            menuText.replaceAll((name, text) -> words(text));
            if (menuHidden == null) menuHidden = new LinkedHashSet<>();
            menuHidden.removeIf(Objects::isNull);
            if (settingsOrder == null) settingsOrder = new ArrayList<>();
            settingsOrder.removeIf(Objects::isNull);
            if (favorites == null) favorites = new LinkedHashSet<>();
            if (tabOverrides == null) tabOverrides = new HashMap<>();
            favorites.removeIf(Objects::isNull);
            tabOverrides.values().removeIf(tab -> tab == null || !Bridge.MOVABLE.contains(tab));
            if (hud == null) hud = new Hud();
            if (visuals == null) visuals = new JsonObject();
            if (visualSource == null) visualSource = VisualSource.METEOR;
            if (visualsPaused == null) visualsPaused = new LinkedHashSet<>();
            visualsPaused.removeIf(Objects::isNull);
            if (standalone == null) standalone = new LinkedHashSet<>();
            standalone.removeIf(Objects::isNull);
            if (addonFeatures == null) addonFeatures = new LinkedHashMap<>();
            addonFeatures.values().removeIf(Objects::isNull);
            if (featuresWaiting == null) featuresWaiting = new LinkedHashSet<>();
            featuresWaiting.removeIf(f -> f == null || f.indexOf('/') < 0);
            if (addonReleases == null) addonReleases = new LinkedHashMap<>();
            addonReleases.values().removeIf(Objects::isNull);
            hud.sanitize();
            if (glassStyle == null) glassStyle = GlassStyle.LIQUID;
            if (themeMode == null) themeMode = ThemeMode.CLEAR;
            if (accent == null) accent = Accent.AQUA_MIX;
            if (buttonSize == null) buttonSize = ButtonSize.NORMAL;
            cornerRounding = range(cornerRounding, 0, 24, 12);
            blurDepth = range(blurDepth, 0, 10, 5);
            fontSize = range(fontSize, 14, 18, 16);
            animationSpeed = range(animationSpeed, 0.5f, 2, 1);
            if (layout == null) layout = Layout.CLASSIC;
            if (custom != null) custom.sanitize();
            uiScale = range(uiScale, 0.6f, 1.6f, 1);
            spacing = range(spacing, 0, 2, 1);
            if (tabColumns == null) tabColumns = new HashMap<>();
            tabColumns.values().removeIf(n -> n == null || n < 1 || n > 6);
            autoCompactWidth = Math.clamp(autoCompactWidth, 480, 2560);
            if (recent == null) recent = new ArrayList<>();
            recent.removeIf(Objects::isNull);
            if (lastProfile == null) lastProfile = "";
            if (themePreset == null) themePreset = "";
            accentA &= 0xFFFFFF;
            accentB &= 0xFFFFFF;
            glassOpacity = range(glassOpacity, 0.3f, 2, 1);
            glassEdge = range(glassEdge, 0, 2, 1);
            if (themeLayouts == null) themeLayouts = new HashMap<>();
            themeLayouts.values().removeIf(p -> p == null || p.layout == null);
            themeLayouts.values().forEach(p -> p.blur = range(p.blur, 0, 10, 5));
            uiVolume = range(uiVolume, 0, 1, 0.5f);
            if (trustedServers == null) trustedServers = new LinkedHashSet<>();
            trustedServers.removeIf(Objects::isNull);
            if (panorama == null || !panorama.matches("[\\w .-]{1,100}") || panorama.contains("..")) panorama = "";
            if (glassQuality == null) glassQuality = GlassQuality.AUTO;
            autoLiteFps = Math.clamp(autoLiteFps, 15, 120);
            if (crosshairs == null) crosshairs = new LinkedHashMap<>();
            crosshairs.values().removeIf(Objects::isNull);
            if (notes == null) notes = new HashMap<>();
            notes.values().removeIf(note -> note == null || note.isBlank());
            if (serverProfiles == null) serverProfiles = new LinkedHashMap<>();
            serverProfiles.values().removeIf(Objects::isNull);
            if (panicGuard == null) panicGuard = PanicGuard.OFF;
            panicServers = text(panicServers);
            staffNames = text(staffNames);
        }

        private static String text(String s) { return s == null ? "" : s.length() > 512 ? s.substring(0, 512) : s; }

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
        if (data.safeStream) return "Player";
        return data.name.isBlank() ? Minecraft.getInstance().getUser().getName() : data.name;
    }

    /** The file still has names of an older version and is written anew once the modules are there. */
    static boolean outdated;

    static void load() {
        if (!Files.exists(FILE)) return;
        boolean intact = false;
        try {
            String text = Files.readString(FILE), current = renamed(text);
            outdated = !current.equals(text);
            JsonObject json = JsonParser.parseString(current).getAsJsonObject();
            // Entries of the Mod Hub that are one now. The file from before stays beside the new one.
            if (Merges.migrate(json, null)) {
                outdated = true;
                keep(".old");
            }
            intact = dropUnreadable(json);
            data = parse(json);
        } catch (IOException | RuntimeException e) {
            System.err.println("[Aqua] config load failed, using defaults: " + e);
        }
        if (intact) return;
        // The next save replaces the file, so keep what could not be read.
        keep(".bak");
    }

    private static void keep(String as) {
        try {
            Files.copy(FILE, FILE.resolveSibling(FILE.getFileName() + as), StandardCopyOption.REPLACE_EXISTING);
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

    /** Who you are and what keeps you safe is nobody's business: profiles, backups of others and share codes never change it. */
    static final Set<String> PRIVATE = Set.of("name", "setupCompleted", "trustedServers", "safeStream", "panicOnJoin", "panicOnKick",
        "panicOnStaff", "panicServers", "staffNames", "recent", "lastProfile", "notes", "serverProfiles", "panicGuard", "glassQuality",
        "autoLite", "autoLiteFps", "panorama", "addonFeatures", "featuresWaiting", "addonReleases");

    /** The live settings as JSON, for a profile. */
    static JsonObject snapshot() {
        JsonObject all = everything();
        all.keySet().removeAll(PRIVATE);
        return all;
    }

    /** The live settings as they are written to the file. */
    static JsonObject everything() {
        Visuals.capture();
        return new Gson().toJsonTree(data).getAsJsonObject();
    }

    /** The live settings with these on top: what they do not mention, say because they are older, stays as it is. */
    static JsonObject merged(JsonObject over, boolean own) {
        JsonObject settings = over.deepCopy(), all = everything();
        dropUnreadable(settings);
        if (!own) settings.keySet().removeAll(PRIVATE);
        for (String key : settings.keySet()) {
            if (key.equals("hud") && settings.get(key) instanceof JsonObject hud && all.get(key) instanceof JsonObject now)
                for (String part : hud.keySet()) {
                    // Of a widget, only what is mentioned. Pins are taken as a whole.
                    if (!part.equals("pins") && hud.get(part) instanceof JsonObject style && now.get(part) instanceof JsonObject old)
                        style.entrySet().forEach(e -> old.add(e.getKey(), e.getValue()));
                    else now.add(part, hud.get(part));
                }
            else all.add(key, settings.get(key));
        }
        // An absent custom layout is one, too.
        if (settings.has("layout") && !settings.has("custom")) all.remove("custom");
        return all;
    }

    /** Switches to settings from a profile. Who you are and whether setup ran are not part of a profile. */
    static void adopt(JsonElement json) { adopt(json.getAsJsonObject(), false); }

    /** own: from a backup, which has everything. */
    static void adopt(JsonObject settings, boolean own) {
        data = parse(merged(settings, own));
        Visuals.applySettings();
        Visuals.adjust();
        Panic.sync();
        AquaMenu.sync();
        QuickSearch.sync();
        MenuText.forget();
        Features.sync();
        save();
    }

    /** The way back to a usable menu: layout and looks as in a new installation, everything else as it is. */
    static void resetInterface() {
        resetLayout();
        Backups.keep("reset");
        Data fresh = new Data();
        data.glassEdge = fresh.glassEdge;
        data.glassStyle = fresh.glassStyle;
        data.themeMode = fresh.themeMode;
        data.accent = fresh.accent;
        data.themePreset = fresh.themePreset;
        data.accentA = fresh.accentA;
        data.accentB = fresh.accentB;
        data.glassOpacity = fresh.glassOpacity;
        data.buttonSize = fresh.buttonSize;
        data.fontSize = fresh.fontSize;
        data.animationSpeed = fresh.animationSpeed;
        data.animatedOrbs = fresh.animatedOrbs;
        data.transitions = fresh.transitions;
        data.reduceMotion = fresh.reduceMotion;
        data.glassUi = data.glassContainers = data.glassHotbar = data.glassTooltips = data.glassBossBar = data.glassTabList = data.glassMenus = data.glassChat
            = data.menuOrbs = true;
        data.starredOnly = data.activeOnly = data.searchEverywhere = data.hideSourceSwitch = false;
        data.hud.resetPositions();
        resetMenus();
        save();
    }

    /** The Aqua Menu and all texts as they came; its key stays. */
    static void resetMenus() {
        data.aquaMenu = new Launcher();
        data.menuText = new HashMap<>();
        data.menuHidden = new LinkedHashSet<>();
        data.settingsOrder = new ArrayList<>();
        MenuText.forget();
    }

    /** Keybinds, profiles and the theme stay as they are. */
    static void resetLayout() {
        Data fresh = new Data();
        data.layout = fresh.layout;
        data.custom = null;
        data.uiScale = fresh.uiScale;
        data.spacing = fresh.spacing;
        data.cornerRounding = fresh.cornerRounding;
        data.blurDepth = fresh.blurDepth;
        data.tabColumns.clear();
        save();
    }

    /** One tab as it came: its columns, and the modules moved into it or away from it. */
    static void resetTab(String tab) {
        data.tabColumns.remove(tab);
        data.tabOverrides.entrySet().removeIf(moved -> moved.getValue().equals(tab) || tab.equals(Bridge.homeOf(moved.getKey())));
        save();
    }

    /** Whether the last save failed, as when the launcher keeps the folder locked. */
    static volatile boolean unsaved;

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
        Files.createDirectories(file.toAbsolutePath().getParent());
        Files.writeString(tmp, text);
        Disk.move(tmp, file);
    }

    private static void write(String json) {
        try {
            replace(FILE, json);
            unsaved = false;
        } catch (IOException e) {
            // Said once, not with every change.
            if (!unsaved) {
                System.err.println("[Aqua] config save failed: " + e);
                Toasts.push("config", "Settings can't be saved: " + Disk.reason(e), Toasts.Kind.BAD);
            }
            unsaved = true;
        }
    }
}
