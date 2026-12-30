/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.time.LocalTime;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

/** What our menus say, where that can be changed: see AquaMenuEditor. Only what was changed is in the config. */
enum MenuText {
    GUI_TITLE("ClickGUI", "Header", "Aqua Client"),
    GUI_LINE("ClickGUI", "Below It", "{name} • {version}"),
    GUI_FOOTER("ClickGUI", "Footer", "{layout}  •  Theme: {theme}  •  Right-Click to Configure  •  Shift + Right-Click to Pin to HUD  •  {search} to Search"),
    HUB_TITLE("Mod Hub", "Header", "Aqua Client"),
    HUB_LINE("Mod Hub", "Below It", "{name} • {version}"),
    HUB_NAME("Mod Hub", "Name", "Mod Hub"),
    HUB_ABOUT("Mod Hub", "Beside It", "{hub} switched on • everything built in, nothing to download"),
    HUB_FOOTER("Mod Hub", "Footer", "Click to switch • Right-click for its settings"),
    GALLERY_TITLE("Gallery", "Header", "Aqua Client"),
    GALLERY_LINE("Gallery", "Below It", "{name} • {version}"),
    HUD_BRAND("HUD Panels", "Watermark", "Aqua Client"),
    HUD_LINE("HUD Panels", "Beside It", "{name} • {version}"),
    HUD_HOTKEYS("HUD Panels", "Hotkeys", "Hotkeys"),
    HUD_KEYBINDS("HUD Panels", "Cheat Sheet", "Keybinds"),
    HUD_EDITOR("HUD Panels", "HUD Editor", "Edit HUD  •  drag to move, corner to resize, right-click to show or hide"),
    // One for each page of the settings, in the order of HubScreen.SECTIONS.
    PAGE_LAYOUT("Settings", "Layout", "Layout"),
    PAGE_THEME("Settings", "Theme", "Theme"),
    PAGE_GENERAL("Settings", "General", "General"),
    PAGE_ADDONS("Settings", "Addons", "Addons"),
    PAGE_PROFILES("Settings", "Profiles", "Profiles"),
    PAGE_KEYBINDS("Settings", "Keybinds", "Keybinds"),
    PAGE_AQUASEC("Settings", "AquaSec", "AquaSec"),
    PAGE_PRIVACY("Settings", "Panic & Stream", "Panic & Stream"),
    PAGE_SHARE("Settings", "Share & Backup", "Share & Backup"),
    PAGE_GLASS("Settings", "Glass UI", "Glass UI");

    static final String SETTINGS = "Settings";
    static final int PAGES = 10;
    static final String TOKENS = "{name} {version} {fps} {time} {server} {mods} {key} {theme} {layout} {search}";
    private static final MenuText[] ALL = values();

    final String group, what, given;

    MenuText(String group, String what, String given) {
        this.group = group;
        this.what = what;
        this.given = given;
    }

    static MenuText page(int section) { return ALL[PAGE_LAYOUT.ordinal() + section]; }

    /** As it was typed. */
    String raw() {
        String own = Config.data.menuText.get(name());
        return own == null ? given : own;
    }

    boolean hidden() { return Config.data.menuHidden.contains(name()); }
    boolean changed() { return hidden() || Config.data.menuText.containsKey(name()); }

    /** What to draw; empty while it is hidden. A page of the settings always has a name. */
    String show() {
        if (hidden()) return "";
        String said = fill(raw());
        return said.isBlank() && group.equals(SETTINGS) ? given : said;
    }

    void set(String text) {
        if (text.equals(given)) Config.data.menuText.remove(name());
        else Config.data.menuText.put(name(), text);
    }

    void flip() { if (!Config.data.menuHidden.remove(name())) Config.data.menuHidden.add(name()); }

    void reset() {
        Config.data.menuText.remove(name());
        Config.data.menuHidden.remove(name());
    }

    // ---- the pages of the settings ----
    private static int[] order;
    private static List<String> orderOf;

    /** The pages from left to right. */
    static int[] order() {
        List<String> wanted = Config.data.settingsOrder;
        if (order != null && orderOf == wanted) return order;
        List<Integer> out = new ArrayList<>();
        for (String page : wanted)
            for (int i = 0; i < PAGES; i++) if (page(i).name().equals(page) && !out.contains(i)) out.add(i);
        // One that is new in this version goes last.
        for (int i = 0; i < PAGES; i++) if (!out.contains(i)) out.add(i);
        if (!Edition.full() && !AquaSec.available()) out.remove((Integer) (PAGE_AQUASEC.ordinal() - PAGE_LAYOUT.ordinal()));
        orderOf = wanted;
        return order = out.stream().mapToInt(i -> i).toArray();
    }

    static void swap(int a, int b) {
        int[] now = order().clone();
        if (a < 0 || b < 0 || a >= now.length || b >= now.length) return;
        int page = now[a];
        now[a] = now[b];
        now[b] = page;
        List<String> names = new ArrayList<>();
        for (int i : now) names.add(page(i).name());
        Config.data.settingsOrder = names;
    }

    // ---- what stands in curly brackets ----
    private static final class Filled {
        long at = Long.MIN_VALUE;
        String text;
    }

    private static final Map<String, Filled> FILLED = new HashMap<>();
    /** Mods of the hub that are on, as it counted last. */
    static int hub;

    /** Puts in what the words in brackets stand for, twice a second at most. */
    static String fill(String raw) {
        if (raw.indexOf('{') < 0) return raw;
        Filled known = FILLED.get(raw);
        if (known == null) {
            // Every letter that is typed makes another one.
            if (FILLED.size() > 60) FILLED.clear();
            FILLED.put(raw, known = new Filled());
        }
        long now = HudOverlay.stamp() / 10;
        if (known.at != now) {
            known.at = now;
            known.text = filled(raw);
        }
        return known.text;
    }

    /** After a change of the settings. */
    static void forget() { FILLED.clear(); }

    private static String filled(String raw) {
        StringBuilder out = new StringBuilder();
        int from = 0;
        for (int open; (open = raw.indexOf('{', from)) >= 0; ) {
            int close = raw.indexOf('}', open);
            if (close < 0) break;
            String value = value(raw.substring(open + 1, close));
            out.append(raw, from, open).append(value == null ? raw.substring(open, close + 1) : value);
            from = close + 1;
        }
        return out.append(raw, from, raw.length()).toString();
    }

    private static String value(String token) {
        Minecraft mc = Minecraft.getInstance();
        return switch (token) {
            case "name" -> Config.user();
            case "version" -> AddonStore.GAME;
            case "fps" -> String.valueOf(mc.getFps());
            case "time" -> { LocalTime t = LocalTime.now(); yield (t.getHour() < 10 ? "0" : "") + t.getHour() + (t.getMinute() < 10 ? ":0" : ":") + t.getMinute(); }
            case "server" -> {
                ServerData server = mc.getCurrentServer();
                yield mc.level == null ? "Main Menu" : server == null ? "Singleplayer" : Config.data.safeStream ? "hidden" : server.ip;
            }
            case "mods" -> String.valueOf(Modules.get() == null ? 0 : Modules.get().getActive().size());
            case "hub" -> String.valueOf(hub);
            case "key" -> AquaMenu.KEY.isSet() ? AquaMenu.KEY.toString() : "None";
            case "search" -> QuickSearch.KEY.isSet() ? QuickSearch.KEY.toString() : "No Key";
            case "theme" -> HubScreen.theme();
            case "layout" -> Layouts.label(Layouts.current());
            default -> null;
        };
    }
}
