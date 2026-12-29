/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.misc.input.KeyBinds;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/**
 * The catalog of everything built in that improves the game without playing it for you. Nothing is downloaded: every
 * entry is a module that is already here, and does nothing at all until it is switched on.
 */
final class ModHubScreen extends GlassScreen {
    private static final String ALL = "All", STARRED = "Starred";
    /** Names of modules; behind a | the one that takes over with the other visual source. */
    private static final Map<String, List<String>> CATALOG = new LinkedHashMap<>();
    private static final int COLUMNS = 3, ROWS = 6;
    private static final float X = 142, Y = 130, W = 1004, H = 528;

    static {
        CATALOG.put("HUD", List.of("keystrokes", "cps-counter", "fps-display", "ping-display", "tps-display", "coords-display", "direction", "biome-display",
            "speed-display", "clock-display", "day-counter", "playtime-display", "memory-display", "server-display", "potion-effects", "armor-status",
            "item-counter", "totem-counter", "hotkeys", "keybind-cheat-sheet", "music-hud", "toggle-sprint-sneak",
            "frame-time", "low-fps-display", "fps-graph", "ping-graph", "packet-rate", "cpu-display", "software-display", "chunk-position", "portal-coords",
            "dimension-display", "date-display", "stopwatch", "countdown", "weather-display", "moon-phase", "entity-counter", "player-counter",
            "chunk-counter", "game-mode-display", "custom-text", "look-distance", "vehicle-speed", "elytra-status", "mount-stats", "health-display",
            "hunger-display", "air-display", "armor-points", "experience-display", "tool-durability", "fall-distance", "hit-counter", "broken-blocks",
            "placed-blocks", "jump-counter", "death-counter", "travel-distance", "paper-doll",
            "compass-bar", "sky-dial", "mouse-strokes", "speed-graph", "tps-graph", "resource-pack-display", "mining-rate", "experience-rate", "jump-distance", "top-speed", "break-reminder",
            "distance-tracker",
            "rendered-entities", "battery-status"));
        CATALOG.put("PvP", List.of("reach-display", "combo-counter", "hit-color", "hurt-camera", "low-shield", "crosshair-designer", "hit-sparks|hit-particles",
            "target-halo|target-esp", "health-vignette", "jump-rings|jump-circles", "light-trail|trails", "break-indicators",
            "hit-marker", "hit-sound", "damage-numbers", "hit-direction", "damage-taken", "kill-burst", "projectile-trails", "target-info", "creature-info",
            "attack-meter", "attack-speed", "use-meter", "item-cooldowns", "shield-status", "critical-indicator", "arrow-counter", "pearl-counter",
            "golden-apple-counter", "healing-counter", "crystal-counter", "bottle-counter", "health-alert", "totem-alert", "durability-alert", "effect-alert",
            "hitbox-outlines", "tnt-timer", "kill-sound", "kill-counter", "kill-streak", "dps-meter", "accuracy-display", "heartbeat", "glint-color", "ammo-alert",
            "totem-pops", "critical-particles",
            "bow-charge", "target-armor", "sprint-reset-flash", "crystal-cooldown", "cobweb-highlight",
            "shield-opacity"));
        CATALOG.put("Survival", List.of("saturation-overlay", "light-level", "light-overlay", "height-limit", "waypoints|waypoints-yart", "breadcrumbs", "item-physics",
            "block-selection|block-highlight", "better-beacons", "item-highlight", "trajectories|trajectories-yart",
            "block-info", "mining-time", "crop-growth", "redstone-info", "note-info", "sleep-timer", "last-death", "death-light", "spawn-compass", "ruler",
            "biome-title", "chunk-borders", "rocket-counter", "food-counter", "torch-counter", "block-counter", "hunger-alert", "air-alert", "inventory-alert",
            "night-alert", "storm-alert", "fishing-alert",
            "wrong-tool-alert", "dark-alert", "pet-status", "villager-info", "fill-level", "item-labels", "sound-filter", "particle-amount",
            "slime-chunks", "light-numbers", "nearby-counter", "reconnect-countdown",
            "bed-distance", "beacon-range", "spawner-range", "breeding-timer", "smelt-timer"));
        CATALOG.put("Inventory & UI", List.of("inventory-view", "hotbar-keys", "better-tooltips", "chat-tweaks", "better-chat", "better-tab", "action-bar", "boss-bar",
            "title-text", "scoreboard", "nameplates", "nametags|name-tags", "discord-presence",
            "free-slots", "pickup-log", "rarity-slots", "worn-slots", "matching-slots", "container-summary", "drop-guard", "quiet-toasts", "hotbar-glow",
            "chat-mentions", "chat-filter", "background-mute", "hotbar", "heart-bar", "hunger-bar", "armor-bar", "air-bar", "mount-bar", "experience-bar",
            "item-name", "subtitle-box",
            "scrollable-tooltips", "smooth-chat", "book-labels", "slot-durability", "potion-slots", "item-totals",
            "shulker-preview", "enchantment-descriptions", "food-values", "durability-tooltip", "effect-bars", "glass-debug", "container-search",
            "map-preview", "banner-layers", "repair-cost", "bundle-capacity", "armor-summary", "trade-comparison", "brewing-hints", "fuel-time", "slot-highlights",
            "item-identifier", "disc-info", "title-copy"));
        CATALOG.put("Camera", List.of("zoom", "free-look|free-look-yart", "fullbright|gamma", "time-changer|custom-sky", "ambience|weather", "view-bobbing", "static-fov", "custom-fov|custom-fov-yart",
            "clear-glass", "low-fire|low-fire-yart", "color-grading|color-grading-yart", "motion-blur|motion-blur-yart", "hand-view|view-model", "camera-tweaks", "no-render", "fireflies|fireflies-yart", "drift|atmosphere",
            "snap-look", "flight-view", "smooth-camera", "cinema-bars", "soft-vignette", "screen-tint", "speed-lines", "shooting-stars", "aurora", "footprints",
            "orbit-lights", "landing-wave",
            "photo-grid", "rain-lens", "frost-edge", "lens-flare", "embers", "rain-ripples",
            "bobber-opacity", "hand-groups", "perspective-easing", "fog-control", "fluid-clarity", "rain-mute",
            "horizon-glow", "pumpkin-view", "darkness-softener", "portal-wobble", "underwater-overlay", "beam-stabilizer", "rain-density", "ambient-particles",
            "star-twinkle"));
    }

    private record Entry(Module module, String about) {}

    /** Where Escape leads to; null for the game. */
    private final Screen back;
    private EditBox search;
    private String category = ALL, foundFor = null, foundIn = "";
    private List<Entry> found = List.of();
    private long foundAt = -1;
    private FeatureCards features = new FeatureCards();
    private int page, pages = 1, on;
    private boolean ready;

    ModHubScreen(Screen back) {
        this.back = back;
        animateOpen();
    }

    /** Whether the hub has an entry for the module of that name. */
    static boolean lists(String module) { return NAMES.contains(module); }

    private static final Set<String> NAMES = new HashSet<>();

    static { CATALOG.values().forEach(all -> all.forEach(entry -> NAMES.addAll(List.of(entry.split("\\|"))))); }

    @Override boolean searchable() { return true; }

    /** The same page once more, after a look at one mod's settings. */
    ModHubScreen again() {
        ModHubScreen hub = new ModHubScreen(back);
        hub.category = category;
        hub.search = search;
        hub.page = page;
        hub.features = features;
        return hub;
    }

    @Override
    protected void init() {
        AddonUpdates.lazily();
        search = search == null ? new EditBox(font, -4000, 0, 200, 20, Component.literal("Search the Mod Hub")) : search;
        search.setMaxLength(48);
        search.setResponder(s -> {
            page = 0;
            // A search is for everything there is; a category picked afterwards narrows the hub's own mods down.
            category = ALL;
        });
        addRenderableWidget(search);
    }

    /** The module of this entry, that of the visual source in use if there are two. */
    private static Module module(String entry) {
        Module first = null;
        int from = 0;
        for (int bar; from <= entry.length(); from = bar + 1) {
            bar = entry.indexOf('|', from);
            if (bar < 0) bar = entry.length();
            Module m = Modules.get().get(entry.substring(from, bar));
            if (m == null) continue;
            // One that was picked by itself goes before that of the source in use.
            if (Features.alone(m) && m.isActive()) return m;
            if (first == null || !Visuals.available(first) && Visuals.available(m)) first = m;
        }
        return first;
    }

    /** Looked up again when something was typed or picked, and otherwise once a second. */
    private void find() {
        String q = search.getValue().strip().toLowerCase(Locale.ROOT);
        if (q.equals(foundFor) && category.equals(foundIn) && HudOverlay.stamp() - foundAt < 20 && foundAt <= HudOverlay.stamp()) return;
        foundFor = q;
        foundIn = category;
        foundAt = HudOverlay.stamp();
        List<Entry> out = new ArrayList<>();
        on = 0;
        for (Map.Entry<String, List<String>> part : CATALOG.entrySet())
            for (String entry : part.getValue()) {
                Module m = module(entry);
                if (m == null) continue;
                if (m.isActive()) on++;
                if (category.equals(STARRED) ? !Config.data.favorites.contains(m.name) : !category.equals(ALL) && !category.equals(part.getKey())) continue;
                if (!q.isEmpty() && !(m.title + "\n" + m.name + "\n" + m.description + "\n" + part.getKey()).toLowerCase(Locale.ROOT).contains(q)
                    && Merges.former(m.name).stream().noneMatch(old -> old.contains(Features.plain(q)))) continue;
                out.add(new Entry(m, m.description == null ? "" : m.description));
            }
        found = out;
    }

    @Override
    protected void draw() {
        ready = true;
        find();
        orb(X + 110, Y + 90, 220, Theme.orbA());
        orb(X + W - 100, Y + H - 110, 220, Theme.orbB());
        MenuText.hub = on;
        brand(644, 68, 48, MenuText.HUB_TITLE.show(), MenuText.HUB_LINE.show());
        box(X - 16, Y - 14, W + 32, H + 28, 18, Theme.panel(), Theme.edge());

        icon("Addons", X + 2, Y + 15, Theme.text());
        line(MenuText.HUB_NAME.show(), X + 24, Y + 15, 20, Theme.text(), 200);
        float named = Math.max(98, Math.min(200, textWidth(MenuText.HUB_NAME.show(), 20)) + 16);
        line(category.equals(ALL) && !search.getValue().isBlank() ? on + " switched on • searching all bundles and addons" : MenuText.HUB_ABOUT.show(), X + 24 + named, Y + 16, 13, Theme.dim(), 428 - named);
        boolean focused = getFocused() == search;
        String q = search.getValue();
        box(X + 470, Y, 384, 30, 8, Theme.pill(), focused ? Theme.specular() : Theme.edge());
        icon("Search", X + 480, Y + 15, focused ? Theme.text() : Theme.dim());
        line(q.isEmpty() && !focused ? "Search any feature: waypoints, fullbright..." : focused && System.currentTimeMillis() / 500 % 2 == 0 ? q + "|" : q, X + 500, Y + 15, 15,
            q.isEmpty() && !focused ? Theme.faint() : Theme.text(), 340);
        click(X + 470, Y, 384, 30, () -> setFocused(search));
        button(X + 866, Y, 138, 30, back == null ? "Open Menu" : "Back", false, () -> {
            if (back == null) minecraft.gui.setScreen(new HubScreen());
            else onClose();
        });

        float x = X, y = Y + 44;
        x = pick(ALL, x, y);
        for (String c : CATALOG.keySet()) x = pick(c, x, y);
        pick(STARRED, x, y);
        boolean news = !AddonUpdates.ready.isEmpty();
        float w = news ? 152 : 96;
        button(X + W - w, y, w, 30, news ? "Addon Updates" : "Addons", false, () -> minecraft.gui.setScreen(HubScreen.addons(this)));
        if (news) AquaMenu.dot(this, X + W - 5, y + 4);

        if (!search.getValue().isBlank() && category.equals(ALL)) {
            features();
            return;
        }
        int per = COLUMNS * ROWS;
        pages = Math.max(1, (found.size() + per - 1) / per);
        page = Math.min(page, pages - 1);
        float gap = 12, wide = (W - gap * (COLUMNS - 1)) / COLUMNS, high = 58, top = Y + 90;
        for (int i = 0; i < per && page * per + i < found.size(); i++)
            card(found.get(page * per + i), X + i % COLUMNS * (wide + gap), top + i / COLUMNS * (high + 9), wide, high);
        if (found.isEmpty()) centered(category.equals(STARRED) ? "Star a mod to find it here" : "Nothing in the hub matches", 644, top + 170, 16, Theme.faint());
        foot(Config.unsaved ? "Settings can't be saved here • they last until you quit" : MenuText.HUB_FOOTER.show());
    }

    private void foot(String hint) {
        float foot = Y + H - 18;
        line(hint, X, foot, 13, Theme.dim(), 380);
        if (pages > 1) {
            button(644 - 100, foot - 14, 60, 28, "‹", false, () -> page = (page + pages - 1) % pages);
            centered((page + 1) + " / " + pages, 644, foot, 14, Theme.text());
            button(644 + 40, foot - 14, 60, 28, "›", false, () -> page = (page + 1) % pages);
        }
        button(X + W - 268, foot - 14, 130, 28, "Screenshots", false, () -> minecraft.gui.setScreen(new GalleryScreen(this, false)));
        button(X + W - 130, foot - 14, 130, 28, "Edit HUD", false, () -> minecraft.gui.setScreen(new HudEditorScreen()));
    }

    /** Every addon and bundle with the feature that was typed, each with a button for that feature alone. */
    private void features() {
        AddonStore.loadOnce();
        List<Features.Feature> all = features.find(search.getValue(), true);
        int rows = 5, per = 2 * rows;
        pages = Math.max(1, (all.size() + per - 1) / per);
        page = Math.min(page, pages - 1);
        float gap = 12, wide = (W - gap) / 2, high = 68, top = Y + 88;
        for (int i = 0; i < per && page * per + i < all.size(); i++)
            features.card(this, all.get(page * per + i), X + i % 2 * (wide + gap), top + i / 2 * (high + 8), wide, high, this);
        if (all.isEmpty()) centered(AddonStore.loading ? "Looking through the addons..." : "Nothing built in and no addon has that", 644, top + 170, 16, Theme.faint());
        if (features.confirming()) {
            // Over the page numbers: this has to be read before anything is downloaded.
            box(X, Y + H - 34, W - 142, 32, 10, Theme.popup(), Theme.specular());
            fitted(FeatureCards.WARNING, X + (W - 142) / 2, Y + H - 18, 13, Theme.text(), W - 170);
            button(X + W - 130, Y + H - 32, 130, 28, "Cancel", false, features::leave);
        } else foot(!AddonStore.notice.isEmpty() ? AddonStore.notice : all.isEmpty() ? "" : all.size() + (all.size() == 1 ? " match" : " matches") + (AddonStore.loading ? " • loading addons..." : " • also from addons you don't have"));
    }

    private float pick(String name, float x, float y) {
        float w = textWidth(name, 15) + 34;
        button(x, y, w, 30, name, name.equals(category), () -> {
            category = name;
            page = 0;
        });
        return x + w + 8;
    }

    private void card(Entry e, float x, float y, float w, float h) {
        Module m = e.module;
        boolean active = m.isActive(), fav = Config.data.favorites.contains(m.name), locked = Conflicts.blocker(m) != null;
        float f = sizeFactor(), lit = eased("mod", m.name, active ? 1 : 0), over = hover("mod", m.name, x, y, w, h), knob = 37 * f;
        if (lit > 0.01f) glow(x, y, w, h, 12, Theme.alpha(Theme.accent(), lit));
        box(x, y, w, h, 12, Theme.blend(Theme.pill(), Theme.active(), Math.max(lit * 0.8f, over * 0.6f)),
            Theme.blend(Theme.edge(), Theme.specular(), Math.max(lit, over * 0.5f)));
        icon(locked ? "Lock" : "Favorites", x + 13, y + 20, locked ? Theme.AMBER : fav ? Theme.accent() : Theme.alpha(Theme.text(), 0.25f));
        line(m.title, x + 34, y + 20, 16, Theme.text(), w - 56 - knob);
        line(e.about, x + 14, y + 41, 12, Theme.dim(), w - 34 - knob);
        toggle(m.name, x + w - 12 - knob, y + h / 2 - 10 * f, active);
        click(x, y, w, h, () -> {
            HubScreen.toggle(m);
            foundAt = -1;
        }, () -> minecraft.gui.setScreen(HubScreen.of(m, this)));
        click(x + 4, y + 6, 28, 28, () -> {
            if (!Config.data.favorites.remove(m.name)) Config.data.favorites.add(m.name);
            foundAt = -1;
            Config.save();
        });
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        page = Math.clamp(page + (vertical > 0 ? -1 : vertical < 0 ? 1 : 0), 0, pages - 1);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (closing()) return true;
        if (getFocused() == search) {
            if (e.key() == InputConstants.KEY_RETURN) {
                setFocused(null);
                return true;
            }
            return super.keyPressed(e);
        }
        if (e.key() == InputConstants.KEY_F && e.hasControlDown()) {
            setFocused(search);
            return true;
        }
        if (ready && KeyBinds.OPEN_GUI.matches(e)) {
            onClose();
            return true;
        }
        return super.keyPressed(e);
    }

    @Override
    public void onClose() {
        if (closing()) return;
        UiSounds.close();
        animateClose();
    }

    @Override protected void finishClose() { minecraft.gui.setScreen(back instanceof HubScreen ? new HubScreen() : back); }
}
