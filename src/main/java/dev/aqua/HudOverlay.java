/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import dev.aqua.n55.Nova;
import dev.aqua.n55.WorldOverlay;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** The in-game glass widgets. Coordinates are in the same units as the menus, over the whole window. */
final class HudOverlay {
    /** Anything the HUD editor can move and restyle. */
    interface Item {
        String label();
        Config.HudWidget config();
        boolean on();
        void flip();

        /** Set for the widgets that are visuals: those are on while their module is. */
        default HudVisual visual() { return null; }

        default float scale() { return visual() == null ? config().scale : visual().scale.get().floatValue(); }
        default float opacity() { return visual() == null ? config().opacity : visual().opacity.get().floatValue(); }

        default void scale(float k) {
            k = Math.clamp(Math.round(k * 100) / 100f, 0.5f, 2);
            if (visual() == null) config().scale = k;
            else visual().scale.set((double) k);
        }

        default void opacity(float a) {
            a = Math.clamp(Math.round(a * 100) / 100f, 0.1f, 1);
            if (visual() == null) config().opacity = a;
            else visual().opacity.set((double) a);
        }

        /** Puts its upper left corner there; l is where it is now, and w and h are the size of the window. */
        default void moveTo(float x, float y, Layout l, float w, float h) {
            config().place(w > l.w() ? Math.clamp(x / (w - l.w()), 0f, 1f) : 0, h > l.h() ? Math.clamp(y / (h - l.h()), 0f, 1f) : 0);
        }

        default void resetStyle() {
            config().resetStyle();
            scale(1);
            opacity(1);
        }

        /** Whether its rows can be lined up on a side; anything else is moved to that side instead. */
        default boolean rows() { return this == Widget.MODULES || this == Widget.TOASTS; }
    }

    enum Widget implements Item {
        WATERMARK("Watermark"), MODULES("Active Modules"), INFO("Info Pill"),
        KEYSTROKES("Keystrokes", Keystrokes.class), INVENTORY("Inventory", InventoryView.class),
        TOTEMS("Totem Counter", TotemCounter.class), DIRECTION("Direction", Direction.class), HOTKEYS("Hotkeys", Hotkeys.class),
        MUSIC("Music & Lyrics", MusicHud.class), TOASTS("Notifications"), COORDINATES("Coordinates");

        private final String label;
        private final Class<? extends HudVisual> type;

        Widget(String label) { this(label, null); }

        Widget(String label, Class<? extends HudVisual> type) {
            this.label = label;
            this.type = type;
        }

        @Override public String label() { return label; }
        @Override public HudVisual visual() { return type == null ? null : Visuals.own(type); }

        @Override public boolean on() {
            return this == TOASTS ? Config.data.notifications : type == null ? config().enabled : visual().isActive();
        }

        @Override public void flip() {
            if (this == TOASTS) {
                Config.data.notifications = !Config.data.notifications;
                if (!Config.data.notifications) Toasts.clear();
            } else if (type == null) config().enabled = !config().enabled;
            else visual().toggle();
        }

        @Override public Config.HudWidget config() {
            return switch (this) {
                case WATERMARK -> Config.data.hud.watermark;
                case MODULES -> Config.data.hud.modules;
                case INFO -> Config.data.hud.info;
                case KEYSTROKES -> Config.data.hud.keystrokes;
                case INVENTORY -> Config.data.hud.inventory;
                case TOTEMS -> Config.data.hud.totems;
                case DIRECTION -> Config.data.hud.direction;
                case HOTKEYS -> Config.data.hud.hotkeys;
                case MUSIC -> Config.data.hud.music;
                case TOASTS -> Config.data.hud.toasts;
                case COORDINATES -> Config.data.hud.coordinates;
            };
        }
    }

    /** The pill of one module, see Config.Hud.pins. */
    record Pin(Module module) implements Item {
        @Override public String label() { return module.title; }
        @Override public Config.HudWidget config() { return Config.data.hud.pins.getOrDefault(module.name, GONE); }
        @Override public boolean on() { return config().enabled; }
        @Override public void flip() { config().enabled = !config().enabled; }
    }

    /** Any other visual that lives on the HUD. */
    record Own(HudVisual visual) implements Item {
        @Override public String label() { return visual.title; }
        @Override public Config.HudWidget config() { return visual.place(); }
        @Override public boolean on() { return visual.isActive() && visual.shows(); }
        @Override public void flip() {
            if (!visual.shows()) visual.appear();
            else {
                visual.toggle();
                return;
            }
            if (!visual.isActive()) visual.toggle();
        }
    }

    private static final Config.HudWidget GONE = new Config.HudWidget(0, 0, false);

    /** tint: the color of the client a module belongs to, or 0. */
    private record Piece(String text, float width, int tint, String letter) {}

    /** One frame of a widget: what it shows and where it goes. */
    record Layout(Item widget, List<Piece> pieces, float x, float y, float w, float h) {}

    /** What a widget says changes with the game's ticks, so it is only put together that often. */
    private static final class Saying {
        long at = -1;
        float font;
        boolean preview;
        List<Piece> pieces;
    }

    private static final float PILL = 28, ROW = 20, GAP = 3, PAD = 14, SPACE = 5, DIVIDER = 21, LINE = 17;
    private static final Glass GLASS = new Glass();
    private static final Map<Item, Saying> SAYINGS = new HashMap<>();
    private static List<Item> items = List.of(Widget.values());
    /** Those that are on: nothing else is looked at while drawing. */
    private static Item[] live = {};
    /** Null until the list was put together once. */
    private static Set<String> pinned;
    private static long stamp;
    private static float shown = 1;
    private static long last = System.nanoTime();

    private HudOverlay() {}

    static void register() {
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
            Identifier.fromNamespaceAndPath("aquaclient", "hud"), HudOverlay::extract);
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS,
            Identifier.fromNamespaceAndPath("aquaclient", "vignette"), (graphics, delta) -> {
                ScreenMod.draw(graphics);
                Vignette.draw(graphics);
            });
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR,
            vanilla -> (graphics, delta) -> { if (!Crosshair.replaced(graphics)) vanilla.extractRenderState(graphics, delta); });
        HudElementRegistry.attachElementAfter(VanillaHudElements.FOOD_BAR, Identifier.fromNamespaceAndPath("aquaclient", "food"), (graphics, delta) -> {
            if (Tweaks.food == null && Hooks.hunger == null) return;
            HudTweak.along(HudTweak.FOOD, graphics, () -> {
                FoodDetails.draw(graphics);
                if (Hooks.hunger != null) Hooks.hunger.draw(graphics);
            });
        });
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, Identifier.fromNamespaceAndPath("aquaclient", "hotbar_keys"), (graphics, delta) -> {
            if (Tweaks.hotbarKeys == null && HandyMods.glow == null) return;
            HudTweak.along(HudTweak.HOTBAR, graphics, () -> {
                HotbarGlow.draw(graphics);
                HotbarKeys.draw(graphics);
            });
        });
        HudElementRegistry.replaceElement(VanillaHudElements.MOB_EFFECTS, vanilla -> (graphics, delta) -> {
            if (!EffectList.replaces || Panic.hudHidden()) vanilla.extractRenderState(graphics, delta);
        });
        tweakable(VanillaHudElements.OVERLAY_MESSAGE, 0);
        tweakable(VanillaHudElements.BOSS_BAR, 1);
        tweakable(VanillaHudElements.TITLE_AND_SUBTITLE, 2);
        tweakable(VanillaHudElements.SCOREBOARD, 3);
        tweakable(VanillaHudElements.HOTBAR, HudTweak.HOTBAR);
        tweakable(VanillaHudElements.HEALTH_BAR, HudTweak.HEARTS);
        tweakable(VanillaHudElements.FOOD_BAR, HudTweak.FOOD);
        tweakable(VanillaHudElements.ARMOR_BAR, HudTweak.ARMOR);
        tweakable(VanillaHudElements.AIR_BAR, HudTweak.AIR);
        tweakable(VanillaHudElements.MOUNT_HEALTH, HudTweak.MOUNT);
        tweakable(VanillaHudElements.INFO_BAR, HudTweak.XP);
        tweakable(VanillaHudElements.EXPERIENCE_LEVEL, HudTweak.XP);
        tweakable(VanillaHudElements.INFO_BAR_FOREGROUND, HudTweak.XP);
        tweakable(VanillaHudElements.HELD_ITEM_TOOLTIP, HudTweak.ITEM_NAME);
        tweakable(VanillaHudElements.SUBTITLES, HudTweak.SUBTITLES);
        for (Identifier element : List.of(VanillaHudElements.CHAT, VanillaHudElements.SCOREBOARD))
            HudElementRegistry.replaceElement(element,
                vanilla -> (graphics, delta) -> { if (!Config.data.safeStream) vanilla.extractRenderState(graphics, delta); });
    }

    /** Hands a part of the game's HUD to the tweak that is on for it, if any. */
    private static void tweakable(Identifier element, int slot) {
        HudElementRegistry.replaceElement(element, vanilla -> (graphics, delta) -> {
            HudTweak tweak = HudTweak.ON[slot];
            if (tweak == null || Panic.hidden()) vanilla.extractRenderState(graphics, delta);
            else tweak.draw(graphics, () -> vanilla.extractRenderState(graphics, delta));
        });
    }

    static long stamp() { return stamp; }

    static void tick() {
        stamp++;
        if (Modules.get() == null) return;
        if (!Config.data.hud.pins.keySet().equals(pinned)) collect();
        int on = 0;
        boolean same = true;
        for (Item item : items)
            if (item != Widget.TOASTS && item.on()) {
                same &= on < live.length && live[on] == item;
                on++;
            }
        if (!same || on != live.length) live = items.stream().filter(item -> item != Widget.TOASTS && item.on()).toArray(Item[]::new);
    }

    private static void collect() {
        pinned = new HashSet<>(Config.data.hud.pins.keySet());
        List<Item> all = new ArrayList<>(List.of(Widget.values()));
        all.removeIf(item -> item.visual() != null && !Edition.has(item.visual()));
        Set<HudVisual> named = new HashSet<>();
        for (Widget w : Widget.values()) if (w.visual() != null) named.add(w.visual());
        for (Module m : Modules.get().getAll()) if (m instanceof HudVisual v && !named.contains(v)) all.add(new Own(v));
        // A pinned module may belong to an addon that is not installed right now.
        for (String name : Config.data.hud.pins.keySet()) if (Modules.get().get(name) != null) all.add(new Pin(Modules.get().get(name)));
        SAYINGS.keySet().retainAll(all);
        items = all;
    }

    static List<Item> items() { return items; }

    static boolean pinned(Module m) { return Config.data.hud.pins.containsKey(m.name); }

    static void pin(Module m) {
        boolean gone = Config.data.hud.pins.remove(m.name) != null;
        if (!gone) Config.data.hud.pin(m.name);
        Toasts.push("pin", m.title + (gone ? " unpinned" : " pinned to the HUD"), Toasts.Kind.INFO);
        Config.save();
    }

    private static float visible(Config.Aware aware) {
        return switch (aware) {
            case SHOW -> 1;
            case DIM -> 0.35f;
            case HIDE -> 0;
        };
    }

    private static void extract(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Screen screen = mc.gui.screen();
        if (mc.player == null || mc.gui.hud.isHidden() || Shots.hiding()) return;
        // Chat and chests leave the game visible; every other screen hides the HUD. The editor draws its own copy.
        boolean container = screen instanceof AbstractContainerScreen<?>, chat = screen instanceof ChatScreen;
        if (screen != null && !chat && !container) {
            shown = 0;
            return;
        }
        Config.Hud hud = Config.data.hud;
        boolean debug = mc.debugEntries.isOverlayVisible();
        float wanted = Math.min(debug ? visible(hud.withDebug) : 1, chat ? visible(hud.withChat) : container ? visible(hud.withContainers) : 1);
        long now = System.nanoTime();
        shown = Glass.ease(shown, wanted, Math.min(100, (now - last) / 1e6f));
        last = now;
        if (!debug && !container) drawTags(graphics);
        if (!debug) Toasts.draw(graphics, false);
        if (Panic.hudHidden() || shown <= 0.01f) return;

        float width = graphics.guiWidth(), height = graphics.guiHeight();
        float scale = Math.min(width / 1288f, height / 724f);
        GLASS.g = graphics;
        GLASS.alpha = shown;
        graphics.pose().pushMatrix();
        graphics.pose().scale(scale, scale);
        for (Item item : live)
            draw(GLASS, layout(GLASS, item, width / scale, height / scale, false));
        graphics.pose().popMatrix();
        GLASS.alpha = 1;
    }

    /** Names of things in the world, over the point they belong to. */
    private static void drawTags(GuiGraphicsExtractor graphics) {
        List<WorldOverlay.Label> tags = Nova.tags();
        if (tags.isEmpty()) return;
        float width = graphics.guiWidth(), height = graphics.guiHeight(), scale = Math.min(width / 1288f, height / 724f);
        GLASS.g = graphics;
        graphics.pose().pushMatrix();
        graphics.pose().scale(scale, scale);
        for (WorldOverlay.Label tag : tags) {
            graphics.pose().pushMatrix();
            graphics.pose().translate(tag.x() * width / scale, tag.y() * height / scale);
            graphics.pose().scale(tag.scale(), tag.scale());
            drawTag(tag);
            graphics.pose().popMatrix();
        }
        graphics.pose().popMatrix();
    }

    /** Its lower edge sits just above 0, 0. */
    private static void drawTag(WorldOverlay.Label tag) {
        boolean bar = tag.bar() >= 0;
        float dot = tag.dot() == 0 ? 0 : 10, h = bar ? 25 : 20, w = GLASS.textWidth(tag.text(), 12) + dot + 18;
        for (WorldOverlay.Part part : tag.parts()) w += GLASS.textWidth(part.text(), 11) + 6;
        float x = -w / 2, y = -2 - h, at = x + 9 + dot;
        GLASS.box(x, y, w, h, 10, Theme.popup(), Theme.specular());
        if (dot > 0) GLASS.box(x + 9, y + 7.5f, 5, 5, 2.5f, tag.dot(), 0);
        GLASS.text(tag.text(), at, y + 10, 12, tag.textColor() == 0 ? Theme.text() : tag.textColor());
        at += GLASS.textWidth(tag.text(), 12) + 6;
        for (WorldOverlay.Part part : tag.parts()) {
            GLASS.text(part.text(), at, y + 10, 11, part.color() == 0 ? Theme.dim() : part.color());
            at += GLASS.textWidth(part.text(), 11) + 6;
        }
        if (bar) {
            GLASS.box(x + 9, y + 18.5f, w - 18, 3, 1.5f, Theme.pill(), 0);
            GLASS.box(x + 9, y + 18.5f, (w - 18) * tag.bar(), 3, 1.5f, Theme.alpha(tag.barColor(), 0.8f), 0);
        }
        float left = -tag.gear().size() * 9f;
        for (ItemStack stack : tag.gear()) {
            HudVisual.item(GLASS, stack, left + 1, y - 19, 16, true);
            left += 18;
        }
    }

    // ---- layout ----
    /** preview: the editor needs something to grab even when no module is active. */
    static Layout layout(Glass p, Item widget, float screenW, float screenH, boolean preview) {
        if (widget instanceof GameHud part) return part.layout();
        HudVisual visual = widget.visual();
        float k = widget.scale();
        Config.HudWidget at = widget.config();
        if (visual != null) {
            float w = visual.width(p, preview) * k, h = visual.height(preview) * k;
            return new Layout(widget, List.of(), at.x * Math.max(0, screenW - w), at.y * Math.max(0, screenH - h), w, h);
        }
        if (widget == Widget.TOASTS) {
            float w = Toasts.WIDTH * k, h = Toasts.SAMPLE * k;
            return new Layout(widget, List.of(), at.x * (screenW - w), at.y * (screenH - h), w, h);
        }
        List<Piece> pieces = pieces(p, widget, (int) ((screenH / k + GAP) / (ROW + GAP)), preview);
        float w = 0, h = PILL;
        if (widget == Widget.MODULES) {
            for (Piece piece : pieces) w = Math.max(w, piece.width + 2 * PAD - 8);
            h = Math.max(0, pieces.size() * (ROW + GAP) - GAP);
        } else if (widget == Widget.COORDINATES) {
            for (Piece piece : pieces) w = Math.max(w, piece.width);
            w += 2 * PAD;
            h = pieces.size() * LINE + 12;
        } else {
            for (Piece piece : pieces) w += piece.width;
            w += 2 * PAD;
            if (widget == Widget.INFO) w += pieces.size() / 2 * SPACE + (pieces.size() / 2 - 1) * DIVIDER;
            if (widget instanceof Pin) w += 20;
        }
        w *= k;
        h *= k;
        return new Layout(widget, pieces, at.x * Math.max(0, screenW - w), at.y * Math.max(0, screenH - h), w, h);
    }

    private static List<Piece> pieces(Glass p, Item widget, int maxRows, boolean preview) {
        Saying saying = SAYINGS.computeIfAbsent(widget, k -> new Saying());
        if (saying.at == stamp && saying.font == Config.data.fontSize && saying.preview == preview) return saying.pieces;
        saying.at = stamp;
        saying.font = Config.data.fontSize;
        saying.preview = preview;
        return saying.pieces = widget instanceof Pin pin ? List.of(piece(p, pin.module.title, 13), piece(p, pin.module.isActive() ? "  ON" : "  OFF", 11))
            : switch ((Widget) widget) {
                case WATERMARK -> watermark(p);
                case MODULES -> modules(p, maxRows, preview);
                case COORDINATES -> coordinates(p);
                default -> info(p);
            };
    }

    private static Piece piece(Glass p, String text, float px) { return new Piece(text, p.textWidth(text, px), 0, null); }

    private static List<Piece> watermark(Glass p) {
        String brand = MenuText.HUD_BRAND.show(), line = MenuText.HUD_LINE.show();
        if (brand.isBlank() && line.isBlank()) return List.of();
        return List.of(piece(p, brand, 14), piece(p, brand.isBlank() || line.isBlank() ? line : " • " + line, 14));
    }

    private static List<Piece> modules(Glass p, int maxRows, boolean preview) {
        List<Piece> rows = new ArrayList<>();
        for (Module m : Modules.get().getActive()) if (!(m instanceof HudVisual)) rows.add(row(p, m.title, clientOf(m)));
        if (rows.isEmpty() && preview) {
            rows.add(row(p, "Meteor Module", 'M'));
            if (Edition.full()) rows.add(row(p, "Yart Visual", 'Y'));
            if (Edition.hub()) rows.add(row(p, "Aqua Visual", 'A'));
        }
        rows.sort(Comparator.comparingDouble(Piece::width).reversed().thenComparing(Piece::text));
        if (rows.size() <= maxRows) return rows;
        int shown = Math.max(0, maxRows - 1);
        List<Piece> cut = new ArrayList<>(rows.subList(0, shown));
        cut.add(piece(p, "+" + (rows.size() - shown) + " more", 13));
        return cut;
    }

    /** M, Y or A: Meteor (and its addons), Yart or our own. */
    static char clientOf(Module m) { return m instanceof Nova ? 'Y' : m instanceof Visual ? 'A' : 'M'; }

    static int clientColor(char client) {
        Config.Hud hud = Config.data.hud;
        return 0xFF000000 | (client == 'Y' ? hud.yartColor : client == 'A' ? hud.aquaColor : hud.meteorColor);
    }

    private static Piece row(Glass p, String title, char client) {
        float extra = switch (Config.data.hud.clientMark) {
            case BAR -> 6;
            case BADGE -> 19;
            default -> 0;
        };
        return new Piece(title, p.textWidth(title, 13) + extra, clientColor(client), String.valueOf(client));
    }

    /** Alternating label and value. */
    private static List<Piece> info(Glass p) {
        Minecraft mc = Minecraft.getInstance();
        String xyz = "–", ping = "–";
        if (mc.player != null) {
            xyz = Config.data.safeStream ? "hidden"
                : String.format(Locale.ROOT, "%.1f / %.1f / %.1f", mc.player.getX(), mc.player.getY(), mc.player.getZ());
            ping = PlayerUtils.getPing() + " ms";
        }
        return List.of(piece(p, "FPS", 14), piece(p, String.valueOf(mc.getFps()), 14),
            piece(p, "Ping", 14), piece(p, ping, 14),
            piece(p, "XYZ", 14), piece(p, xyz, 14));
    }

    /** Where you are and where that is on the other side of a portal. */
    private static List<Piece> coordinates(Glass p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return List.of(piece(p, "XYZ  –", 14), piece(p, "Nether  –", 12));
        BlockPos at = mc.player.blockPosition();
        var facing = mc.player.getDirection();
        String name = facing.getName(), ahead = Character.toUpperCase(name.charAt(0)) + name.substring(1) + " ("
            + (facing.getAxisDirection().getStep() > 0 ? "+" : "-") + (facing.getAxis() == net.minecraft.core.Direction.Axis.X ? "X)" : "Z)");
        String biome = mc.level.getBiome(at).unwrapKey()
            .map(key -> I18n.get("biome." + key.identifier().getNamespace() + "." + key.identifier().getPath())).orElse("Unknown");
        if (Config.data.safeStream) return List.of(piece(p, "XYZ  hidden", 14), piece(p, biome, 12));
        boolean nether = mc.level.dimension() == Level.NETHER;
        String here = at.getX() + " / " + at.getY() + " / " + at.getZ(), there = "";
        if (nether) there = "Overworld  " + at.getX() * 8 + " / " + at.getZ() * 8 + "  •  ";
        else if (mc.level.dimension() == Level.OVERWORLD)
            there = "Nether  " + Math.floorDiv(at.getX(), 8) + " / " + Math.floorDiv(at.getZ(), 8) + "  •  ";
        return List.of(piece(p, "XYZ  " + here + "  •  " + ahead, 14), piece(p, there + biome, 12));
    }

    // ---- drawing ----
    static void draw(Glass p, Layout l) {
        if (l.h <= 0 || l.widget.visual() == null && l.widget != Widget.TOASTS && l.pieces.isEmpty()) return;
        Config.HudWidget style = l.widget.config();
        float k = l.widget.scale(), alpha = p.alpha;
        p.alpha = alpha * l.widget.opacity();
        p.corner = style.corner;
        p.border = style.border;
        p.g.pose().pushMatrix();
        p.g.pose().translate(l.x, l.y);
        p.g.pose().scale(k, k);
        float w = l.w / k, h = l.h / k;
        if (l.widget.visual() != null) l.widget.visual().draw(p, 0, 0, w, h);
        else if (l.widget == Widget.TOASTS) Toasts.sample(p, w);
        else if (l.widget == Widget.MODULES) drawModules(p, l.pieces, w, h, side(style));
        else drawPill(p, l.widget, l.pieces, w, h);
        p.g.pose().popMatrix();
        p.alpha = alpha;
        p.corner = -1;
        p.border = true;
    }

    /** Which side of their box rows hug, 0..1: by default that of the screen the box is on. */
    static float side(Config.HudWidget style) {
        return switch (style.align) {
            case AUTO -> style.x;
            case LEFT -> 0;
            case CENTER -> 0.5f;
            case RIGHT -> 1;
        };
    }

    private static void drawPill(Glass p, Item widget, List<Piece> pieces, float w, float h) {
        p.g.nextStratum();
        float cy = h / 2, x = PAD;
        boolean pin = widget instanceof Pin, on = pin && ((Pin) widget).module.isActive(), rows = widget == Widget.COORDINATES;
        p.orb(24, cy, 26, Theme.orbA());
        p.orb(w - 24, cy, 26, Theme.orbB());
        p.glow(0, 0, w, h, rows ? 12 : h / 2, Theme.accent(), 2);
        p.box(0, 0, w, h, rows ? 12 : h / 2, Theme.frost(), Theme.edge());
        if (rows) {
            for (int i = 0; i < pieces.size(); i++)
                text(p, pieces.get(i).text, x, 6 + LINE * (i + 0.5f), i == 0 ? 14 : 12, i == 0 ? Theme.text() : Theme.alpha(Theme.text(), 0.8f));
            return;
        }
        if (pin) {
            if (on) p.glow(x, cy - 4, 8, 8, 4, Theme.accent(), 2);
            p.box(x, cy - 4, 8, 8, 4, on ? Theme.accent() : Theme.alpha(Theme.text(), 0.3f), 0);
            text(p, pieces.get(0).text, x + 20, cy, 13, on ? Theme.text() : Theme.dim());
            text(p, pieces.get(1).text, x + 20 + pieces.get(0).width, cy, 11, on ? Theme.accent() : Theme.faint());
            return;
        }
        for (int i = 0; i < pieces.size(); i++) {
            Piece piece = pieces.get(i);
            boolean info = widget == Widget.INFO, label = i % 2 == 0;
            if (info && label && i > 0) {
                p.box(x + DIVIDER / 2, 7, 1, h - 14, 0, Theme.edge(), 0);
                x += DIVIDER;
            }
            text(p, piece.text, x, cy, 14, label == info ? Theme.alpha(Theme.text(), 0.85f) : Theme.text());
            x += piece.width + (info && label ? SPACE : 0);
        }
    }

    private static void drawModules(Glass p, List<Piece> rows, float wide, float high, float side) {
        p.g.nextStratum();
        p.orb(wide * side, Math.min(30, high / 2), 44, Theme.orbA());
        p.orb(wide * side, high - Math.min(30, high / 2), 44, Theme.orbB());
        Config.Mark mark = Config.data.hud.clientMark;
        float y = 0;
        // Glass, then marks, then words: three layers for the whole list instead of some for every row.
        for (Piece row : rows) {
            float w = row.width + 2 * PAD - 8, x = (wide - w) * side;
            p.box(x, y, w, ROW, 9, Theme.frost(), Theme.edge());
            y += ROW + GAP;
        }
        y = 0;
        for (Piece row : rows) {
            float w = row.width + 2 * PAD - 8, x = (wide - w) * side, at = x + PAD - 4;
            int ink = Theme.text();
            if (row.tint != 0)
                switch (mark) {
                    case BAR -> {
                        // On the outer side, where the rows line up.
                        float bar = side > 0.5f ? x + w - 8 : x + 5;
                        p.box(bar, y + 4, 3, ROW - 8, 1.5f, Theme.alpha(row.tint, 0.95f), 0);
                        if (side <= 0.5f) at += 6;
                    }
                    case BADGE -> {
                        p.box(at, y + 4, 14, 12, 6, Theme.alpha(row.tint, 0.28f), Theme.alpha(row.tint, 0.85f));
                        p.centered(row.letter, at + 7, y + ROW / 2, 9, Theme.WHITE);
                        at += 19;
                    }
                    case TEXT -> ink = Theme.blend(row.tint, Theme.WHITE, 0.25f);
                    case OFF -> {}
                }
            text(p, row.text, at, y + ROW / 2, 13, ink);
            y += ROW + GAP;
        }
    }

    static void text(Glass p, String s, float x, float cy, float px, int color) {
        if (Theme.shadow() != 0) p.text(s, x + 0.7f, cy + 0.7f, px, Theme.shadow());
        p.text(s, x, cy, px, color);
    }
}
