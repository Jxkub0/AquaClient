/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.BossEvent;
import org.joml.Matrix3x2f;

/**
 * Minecraft's own interface in our glass: buttons, chests, the hotbar, tooltips, boss bars and the player list. Every
 * part can be switched off, and with the whole of it off the game draws everything itself again.
 */
public final class VanillaGlass {
    private interface Painter { void paint(float x, float y, float w, float h); }

    private static final Glass P = new Glass();
    private static final Map<Identifier, Painter> MENU = new HashMap<>(), CONTAINER = new HashMap<>(), HOTBAR = new HashMap<>();
    private static final Matrix3x2f STRAIGHT = new Matrix3x2f();
    private static final Painter NOTHING = (x, y, w, h) -> {};
    /** Text on Minecraft's light grey windows. */
    private static final int INK = 0xFF404040;
    private static final int[] BOSS = {0xFFFF8FD0, 0xFF6FB6FF, 0xFFFF7A74, 0xFF7BEA8E, 0xFFFFE070, 0xFFB594FF, 0xFFF2F7FF};

    /** What is glass in the frame being put together. */
    private static boolean menus, containers, hotbar, tooltips, bossBar, tabList, inWindow;

    private VanillaGlass() {}

    static {
        Painter button = (x, y, w, h) -> button(x, y, w, h, 0), lit = (x, y, w, h) -> button(x, y, w, h, 1), off = (x, y, w, h) -> button(x, y, w, h, -1);
        for (String kind : List.of("widget/button", "widget/realms_button")) {
            menu(kind, button);
            menu(kind + "_highlighted", lit);
            menu(kind + "_disabled", off);
        }
        menu("widget/slider", (x, y, w, h) -> {
            P.box(x, y, w, h, 6, Theme.pill(), Theme.edge());
            P.box(x + 4, y + h / 2 - 1, w - 8, 2, 1, Theme.pill(), 0);
        });
        menu("widget/slider_highlighted", (x, y, w, h) -> P.box(x, y, w, h, 6, Theme.pill(), Theme.specular()));
        menu("widget/slider_handle", (x, y, w, h) -> P.box(x, y, w, h, 4, Theme.active(), Theme.specular()));
        menu("widget/slider_handle_highlighted", (x, y, w, h) -> {
            P.glow(x, y, w, h, 4, Theme.accent(), 2);
            P.box(x, y, w, h, 4, Theme.alpha(Theme.WHITE, 0.5f), Theme.specular());
        });
        menu("widget/text_field", (x, y, w, h) -> P.box(x, y, w, h, 5, 0x50101820, Theme.edge()));
        menu("widget/text_field_highlighted", (x, y, w, h) -> P.box(x, y, w, h, 5, 0x50101820, Theme.specular()));
        menu("widget/scroller_background", (x, y, w, h) -> P.box(x + 1, y, w - 2, h, 2, Theme.pill(), 0));
        menu("widget/scroller", (x, y, w, h) -> P.box(x + 1, y, w - 2, h, 2, Theme.active(), Theme.specular()));
        menu("widget/tab", (x, y, w, h) -> P.box(x + 1, y + 2, w - 2, h - 2, 5, Theme.pill(), Theme.edge()));
        menu("widget/tab_highlighted", (x, y, w, h) -> P.box(x + 1, y + 2, w - 2, h - 2, 5, Theme.active(), Theme.edge()));
        for (String tab : List.of("widget/tab_selected", "widget/tab_selected_highlighted"))
            menu(tab, (x, y, w, h) -> P.box(x + 1, y, w - 2, h, 5, Theme.active(), Theme.specular()));
        for (boolean on : new boolean[] {false, true})
            for (boolean over : new boolean[] {false, true})
                menu("widget/checkbox" + (on ? "_selected" : "") + (over ? "_highlighted" : ""), (x, y, w, h) -> {
                    P.box(x, y, w, h, 5, over ? Theme.active() : Theme.pill(), over ? Theme.specular() : Theme.edge());
                    if (!on) return;
                    P.glow(x + w * 0.28f, y + h * 0.28f, w * 0.44f, h * 0.44f, 3, Theme.accent(), 2);
                    P.box(x + w * 0.28f, y + h * 0.28f, w * 0.44f, h * 0.44f, 3, Theme.alpha(Theme.accent(), 0.85f), 0);
                });

        window("container/slot", (x, y, w, h) -> slot(x, y, w, h));
        window("container/slot_highlight_back", (x, y, w, h) -> {
            P.glow(x + 4, y + 4, w - 8, h - 8, 4, Theme.accent(), 2);
            P.box(x + 3, y + 3, w - 6, h - 6, 4, Theme.active(), Theme.specular());
        });
        window("container/slot_highlight_front", NOTHING);
        for (String size : List.of("effect_background", "effect_background_ambient"))
            window("container/inventory/" + size, (x, y, w, h) -> P.box(x, y, w, h, 7, Theme.frost(), Theme.edge()));
        for (int i = 1; i <= 7; i++) {
            window("container/creative_inventory/tab_top_unselected_" + i, (x, y, w, h) -> P.box(x + 1, y + 3, w - 2, h - 9, 6, Theme.pill(), Theme.edge()));
            window("container/creative_inventory/tab_top_selected_" + i, (x, y, w, h) -> P.box(x + 1, y + 1, w - 2, h - 7, 6, Theme.active(), Theme.specular()));
            window("container/creative_inventory/tab_bottom_unselected_" + i, (x, y, w, h) -> P.box(x + 1, y + 6, w - 2, h - 9, 6, Theme.pill(), Theme.edge()));
            window("container/creative_inventory/tab_bottom_selected_" + i, (x, y, w, h) -> P.box(x + 1, y + 6, w - 2, h - 7, 6, Theme.active(), Theme.specular()));
        }
        for (String where : List.of("creative_inventory", "loom", "stonecutter", "villager")) {
            window("container/" + where + "/scroller", (x, y, w, h) -> P.box(x + 1, y, w - 2, h, 4, Theme.active(), Theme.specular()));
            window("container/" + where + "/scroller_disabled", (x, y, w, h) -> P.box(x + 1, y, w - 2, h, 4, Theme.pill(), Theme.edge()));
        }
        for (String part : List.of("stonecutter/recipe", "loom/pattern", "enchanting_table/enchantment_slot")) {
            window("container/" + part, (x, y, w, h) -> P.box(x, y, w, h, 4, Theme.pill(), Theme.edge()));
            window("container/" + part + "_highlighted", (x, y, w, h) -> P.box(x, y, w, h, 4, Theme.active(), Theme.specular()));
            window("container/" + part + "_selected", (x, y, w, h) -> P.box(x, y, w, h, 4, Theme.alpha(Theme.accent(), 0.3f), Theme.specular()));
            window("container/" + part + "_disabled", (x, y, w, h) -> P.box(x, y, w, h, 4, Theme.alpha(Theme.pill(), 0.5f), Theme.alpha(Theme.edge(), 0.5f)));
        }
        window("container/anvil/text_field", (x, y, w, h) -> P.box(x, y, w, h, 4, 0x50101820, Theme.specular()));
        window("container/anvil/text_field_disabled", (x, y, w, h) -> P.box(x, y, w, h, 4, 0x30101820, Theme.edge()));
        for (String state : List.of("", "_highlighted", "_selected", "_disabled"))
            window("container/beacon/button" + state, (x, y, w, h) -> button(x, y, w, h, state.isEmpty() ? 0 : state.equals("_disabled") ? -1 : 1));
        window("recipe_book/tab", (x, y, w, h) -> P.box(x + 2, y + 1, w - 6, h - 2, 5, Theme.pill(), Theme.edge()));
        window("recipe_book/tab_selected", (x, y, w, h) -> P.box(x, y + 1, w - 4, h - 2, 5, Theme.active(), Theme.specular()));
        for (String many : List.of("", "_many"))
            for (boolean can : new boolean[] {true, false})
                window("recipe_book/slot" + many + (can ? "_craftable" : "_uncraftable"),
                    (x, y, w, h) -> P.box(x + 1, y + 1, w - 2, h - 2, 4, can ? Theme.pill() : 0x38FF6058, can ? Theme.edge() : 0x66FF8A80));
        window("recipe_book/overlay_recipe", (x, y, w, h) -> P.box(x, y, w, h, 6, Theme.popup(), Theme.specular()));

        HOTBAR.put(vanilla("hud/hotbar"), VanillaGlass::hotbar);
        HOTBAR.put(vanilla("hud/hotbar_selection"), (x, y, w, h) -> {
            P.glow(x + 2, y + 2, w - 4, h - 4, 6, Theme.accent(), 3);
            P.box(x + 1, y + 1, w - 2, h - 2, 6, Theme.active(), Theme.specular());
        });
        HOTBAR.put(vanilla("hud/hotbar_offhand_left"), (x, y, w, h) -> P.box(x, y + 1, 22, 22, 6, Theme.frost(), Theme.edge()));
        HOTBAR.put(vanilla("hud/hotbar_offhand_right"), (x, y, w, h) -> P.box(x + 7, y + 1, 22, 22, 6, Theme.frost(), Theme.edge()));
    }

    private static Identifier vanilla(String path) { return Identifier.withDefaultNamespace(path); }
    private static void menu(String sprite, Painter painter) { MENU.put(vanilla(sprite), painter); }
    private static void window(String sprite, Painter painter) { CONTAINER.put(vanilla(sprite), painter); }

    /** At the start of every frame. The panic key takes all of it away. */
    public static void begin() {
        Shots.begin();
        Config.Data d = Config.data;
        Minecraft mc = Minecraft.getInstance();
        Screen screen = mc.gui.screen();
        boolean on = d.glassUi && !Panic.hidden();
        inWindow = screen instanceof AbstractContainerScreen<?>;
        // The warning before joining has to look like the game's own.
        menus = on && d.glassMenus && screen != null && !(screen instanceof PreJoinScreen);
        containers = on && d.glassContainers && inWindow;
        hotbar = on && d.glassHotbar;
        tooltips = on && d.glassTooltips && !(screen instanceof PreJoinScreen);
        bossBar = on && d.glassBossBar;
        tabList = on && d.glassTabList;
        GlassChat.begin(on && d.glassChat);
        P.band = Math.max(1, Math.round(mc.getWindow().getGuiScale() / 2f)) / (float) mc.getWindow().getGuiScale();
        P.corner = -1;
        open = false;
    }

    public static boolean containers() { return containers; }

    // ---- sprites ----
    /** True if a sprite was drawn as glass instead. */
    public static boolean sprite(GuiGraphicsExtractor g, Identifier sprite, int x, int y, int w, int h, int color) {
        if (!menus && !containers && !hotbar) return false;
        Painter painter = hotbar ? HOTBAR.get(sprite) : null;
        if (painter == null && containers) painter = CONTAINER.get(sprite);
        if (painter == null && menus) painter = MENU.get(sprite);
        if (painter == null) return false;
        P.g = g;
        P.alpha = (color >>> 24) / 255f;
        painter.paint(x, y, w, h);
        P.alpha = 1;
        return true;
    }

    private static void button(float x, float y, float w, float h, int state) {
        if (state > 0) P.glow(x + 1, y + 1, w - 2, h - 2, 6, Theme.accent(), 2);
        float strength = state < 0 ? 0.45f : 1;
        P.box(x, y, w, h, 6, Theme.alpha(state > 0 ? Theme.active() : Theme.panel(), strength), Theme.alpha(state > 0 ? Theme.specular() : Theme.edge(), strength));
    }

    private static void slot(float x, float y, float w, float h) {
        P.box(x + 0.5f, y + 0.5f, w - 1, h - 1, 3.5f, Theme.pill(), Theme.alpha(Theme.edge(), 0.6f));
    }

    private static void hotbar(float x, float y, float w, float h) {
        P.box(x, y, w, h, 7, Theme.frost(), Theme.edge());
        for (int i = 1; i < 9; i++) P.box(x + 1 + i * 20 - P.band / 2, y + 5, P.band, h - 10, 0, Theme.alpha(Theme.edge(), 0.5f), 0);
    }

    // ---- windows ----
    private static final Backdrop WINDOW = new Backdrop();
    /** Where the window of this frame is, and whether its picture can still go onto the backdrop. */
    private static float left, up, wide, high;
    private static boolean open;

    /** Under a chest or the inventory: the pane the slots are on. */
    public static void window(GuiGraphicsExtractor g, float x, float y, float w, float h) {
        P.g = g;
        WINDOW.place(g, x - 46, y - 46, x + w + 46, y + h + 46);
        P.onto = WINDOW;
        P.orb(x + 24, y + 24, 70, Theme.orbA());
        P.orb(x + w - 24, y + h - 24, 70, Theme.orbB());
        P.box(x, y, w, h, 8, pane(), Theme.specular());
        P.onto = null;
        left = x;
        up = y;
        wide = w;
        high = h;
        open = true;
    }

    private static int pane() { return Quality.blursWindows() || Quality.dropped() ? Theme.panel() : Theme.dense(Theme.panel()); }

    /**
     * The window's picture without its grey, and with our slots under it, or null if it is on the backdrop already.
     * Anything else comes back as it is.
     */
    public static Identifier picture(GuiGraphicsExtractor g, Identifier texture, int x, int y, float u, float v, int w, int h, int texW, int texH,
                                     boolean plain) {
        if (!containers) return texture;
        String path = texture.getPath();
        boolean book = path.equals("textures/gui/recipe_book.png");
        if (!book && !path.startsWith("textures/gui/container/")) return texture;
        WindowSkin skin = WindowSkin.of(texture);
        if (skin == null) return texture;
        P.g = g;
        // As wide as the window: the window itself, all of which stays the same.
        boolean flat = plain && open && !book && x == left && w >= wide - 1 && y >= up && y + h <= up + high + 1 && GlassShape.same(g.pose(), STRAIGHT);
        if (flat) P.onto = WINDOW;
        if (book) P.box(x, y, w, h, 8, pane(), Theme.specular());
        float k = (float) skin.width / texW;
        for (int[] s : skin.slots) {
            float sx = s[0] / k - u, sy = s[1] / k - v, sw = s[2] / k, sh = s[3] / k;
            if (sx >= 0 && sy >= 0 && sx + sw <= w + 1 && sy + sh <= h + 1) slot(x + sx, y + sy, sw, sh);
        }
        P.onto = null;
        if (!flat) return skin.id;
        WINDOW.add(skin.id, x, y, w, h, u / texW, v / texH, (u + w) / texW, (v + h) / texH);
        return null;
    }

    /** Dark letters were made for light grey. */
    public static int ink(int color) { 
        if (!containers) return color;
        return switch (color) {
            case INK, 0xFF685E4A -> Theme.text();
            // Enchantments that are too expensive.
            case 0xFF342F25 -> Theme.faint();
            default -> color;
        };
    }

    // ---- tooltips ----
    /** True if the card was drawn. */
    public static boolean tooltip(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        if (!tooltips) return false;
        P.g = g;
        P.glow(x - 6, y - 5, w + 12, h + 10, 7, Theme.accent(), 3);
        P.box(x - 6, y - 5, w + 12, h + 10, 7, Theme.popup(), Theme.specular());
        P.box(x - 2, y - 5 + P.band, w + 4, P.band, 0, Theme.alpha(Theme.accent(), 0.5f), 0);
        return true;
    }

    private static final Map<Style, Style> INTER = new HashMap<>();

    /** The same text in our font. Icons and anything else with a font of its own keep theirs. */
    public static FormattedCharSequence lettering(FormattedCharSequence text) {
        if (!tooltips) return text;
        return sink -> text.accept((at, style, letter) -> sink.accept(at, inter(style), letter));
    }

    private static Style inter(Style style) {
        if (style.getFont() != FontDescription.DEFAULT) return style;
        Style known = INTER.get(style);
        if (known != null) return known;
        if (INTER.size() > 256) INTER.clear();
        INTER.put(style, known = style.withFont(Glass.FONT.getFont()));
        return known;
    }

    // ---- boss bars ----
    /** True if the bar was drawn. Its name comes after, by the game. */
    public static boolean bossBar(GuiGraphicsExtractor g, int x, int y, BossEvent event) {
        if (!bossBar) return false;
        P.g = g;
        int tint = BOSS[Math.min(event.getColor().ordinal(), BOSS.length - 1)];
        float w = 182, full = Math.clamp(event.getProgress(), 0f, 1f) * (w - 2), high = 5;
        P.box(x - 6, y - 11, w + 12, high + 14, 6, Theme.alpha(Theme.frost(), 0.8f), Theme.edge());
        P.box(x, y, w, high, 2.5f, Theme.pill(), Theme.edge());
        if (full > 0.5f) {
            P.glow(x + 1, y + 1, full, high - 2, 1.5f, tint, 2);
            P.box(x + 1, y + 1, full, high - 2, 1.5f, Theme.alpha(tint, 0.85f), 0);
        }
        int notches = switch (event.getOverlay()) {
            case PROGRESS -> 0;
            case NOTCHED_6 -> 6;
            case NOTCHED_10 -> 10;
            case NOTCHED_12 -> 12;
            case NOTCHED_20 -> 20;
        };
        for (int i = 1; i < notches; i++) P.box(x + w * i / notches, y + 1, P.band, high - 2, 0, Theme.alpha(Theme.WHITE, 0.55f), 0);
        return true;
    }

    // ---- the player list ----
    /** Its three panels, and the strip behind every player. True if drawn. */
    public static boolean listed(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int color) {
        if (!tabList) return false;
        P.g = g;
        if (color == Integer.MIN_VALUE) {
            P.glow(x1 - 3, y1 - 1, x2 - x1 + 6, y2 - y1 + 1, 6, Theme.accent(), 2);
            P.box(x1 - 3, y1 - 1, x2 - x1 + 6, y2 - y1 + 1, 6, 0x70000000 | Theme.popup() & 0xFFFFFF, Theme.edge());
        } else P.box(x1, y1, x2 - x1, y2 - y1, 2.5f, Theme.alpha(Theme.pill(), 0.8f), 0);
        return true;
    }

    // ---- menus ----
    /** The theme's soft lights behind the title, pause and server screens. */
    static void lights(GuiGraphicsExtractor g, Screen screen) {
        if (!menus || !Config.data.menuOrbs) return;
        P.g = g;
        float w = screen.width, h = screen.height, r = Math.min(w, h) * 0.62f, t = 0;
        if (Config.data.animatedOrbs && !Config.data.reduceMotion && !Quality.dropped()) t = System.currentTimeMillis() % 3_600_000 / 1000f;
        P.orb(w * 0.16f + (float) Math.sin(t * 0.4f) * r * 0.08f, h * 0.24f + (float) Math.cos(t * 0.33f) * r * 0.08f, r, Theme.orbA());
        P.orb(w * 0.86f + (float) Math.cos(t * 0.37f) * r * 0.08f, h * 0.78f + (float) Math.sin(t * 0.29f) * r * 0.08f, r, Theme.orbB());
    }
}
