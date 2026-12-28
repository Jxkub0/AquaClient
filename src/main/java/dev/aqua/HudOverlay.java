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
import java.util.List;
import java.util.Locale;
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
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** The in-game glass widgets. Coordinates are in the same units as the menus, over the whole window. */
final class HudOverlay {
    enum Widget {
        WATERMARK("Watermark"), MODULES("Active Modules"), INFO("Info Pill"),
        KEYSTROKES("Keystrokes", Keystrokes.class), INVENTORY("Inventory", InventoryView.class),
        TOTEMS("Totem Counter", TotemCounter.class), DIRECTION("Direction", Direction.class), HOTKEYS("Hotkeys", Hotkeys.class), MUSIC("Music & Lyrics", MusicHud.class);

        final String label;

        /** Set for the widgets that are visuals: those are on while their module is. */
        private final Class<? extends HudVisual> type;

        Widget(String label) { this(label, null); }

        Widget(String label, Class<? extends HudVisual> type) {
            this.label = label;
            this.type = type;
        }

        HudVisual visual() { return type == null ? null : Modules.get().get(type); }

        boolean on() { return type == null ? config().enabled : visual().isActive(); }

        void flip() {
            if (type == null) config().enabled = !config().enabled;
            else visual().toggle();
        }

        Config.HudWidget config() {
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
            };
        }
    }

    private record Piece(String text, float width) {}

    /** One frame of a widget: what it shows and where it goes. */
    record Layout(Widget widget, List<Piece> pieces, float x, float y, float w, float h) {}

    private static final float PILL = 28, ROW = 20, GAP = 3, PAD = 14, SPACE = 5, DIVIDER = 21;
    private static final Glass GLASS = new Glass();

    private HudOverlay() {}

    static void register() {
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
            Identifier.fromNamespaceAndPath("aquaclient", "hud"), HudOverlay::extract);
    }

    private static void extract(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Screen screen = mc.gui.screen();
        // Chat leaves the game visible; every other screen hides the HUD. The editor draws its own copy.
        if (screen != null && !(screen instanceof ChatScreen)) return;
        if (mc.player == null || mc.gui.hud.isHidden() || mc.debugEntries.isOverlayVisible()) return;
        drawTags(graphics);
        Toasts.draw(graphics, false);
        if (Panic.hudHidden()) return;

        float width = graphics.guiWidth(), height = graphics.guiHeight();
        float scale = Math.min(width / 1288f, height / 724f);
        GLASS.g = graphics;
        graphics.pose().pushMatrix();
        graphics.pose().scale(scale, scale);
        for (Widget w : Widget.values())
            if (w.on()) draw(GLASS, layout(GLASS, w, width / scale, height / scale, false));
        graphics.pose().popMatrix();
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
    static Layout layout(Glass p, Widget widget, float screenW, float screenH, boolean preview) {
        HudVisual visual = widget.visual();
        if (visual != null) {
            float k = visual.scale.get().floatValue(), w = visual.width(p, preview) * k, h = visual.height(preview) * k;
            Config.HudWidget at = widget.config();
            return new Layout(widget, List.of(), at.x * Math.max(0, screenW - w), at.y * Math.max(0, screenH - h), w, h);
        }
        List<Piece> pieces = switch (widget) {
            case WATERMARK -> watermark(p);
            case MODULES -> modules(p, (int) ((screenH + GAP) / (ROW + GAP)), preview);
            default -> info(p);
        };
        float w = 0, h = PILL;
        if (widget == Widget.MODULES) {
            for (Piece piece : pieces) w = Math.max(w, piece.width + 2 * PAD - 8);
            h = Math.max(0, pieces.size() * (ROW + GAP) - GAP);
        } else {
            for (Piece piece : pieces) w += piece.width;
            w += 2 * PAD;
            if (widget == Widget.INFO) w += pieces.size() / 2 * SPACE + (pieces.size() / 2 - 1) * DIVIDER;
        }
        Config.HudWidget at = widget.config();
        return new Layout(widget, pieces, at.x * Math.max(0, screenW - w), at.y * Math.max(0, screenH - h), w, h);
    }

    private static Piece piece(Glass p, String text, float px) { return new Piece(text, p.textWidth(text, px)); }

    private static List<Piece> watermark(Glass p) {
        return List.of(piece(p, "Aqua Client", 14), piece(p, " • " + Config.user() + " • " + AddonStore.GAME, 14));
    }

    private static List<Piece> modules(Glass p, int maxRows, boolean preview) {
        List<Piece> rows = new ArrayList<>();
        for (Module m : Modules.get().getActive()) if (!(m instanceof HudVisual)) rows.add(piece(p, m.title, 13));
        if (rows.isEmpty() && preview) rows.add(piece(p, "Active Modules", 13));
        rows.sort(Comparator.comparingDouble(Piece::width).reversed().thenComparing(Piece::text));
        if (rows.size() <= maxRows) return rows;
        int shown = Math.max(0, maxRows - 1);
        List<Piece> cut = new ArrayList<>(rows.subList(0, shown));
        cut.add(piece(p, "+" + (rows.size() - shown) + " more", 13));
        return cut;
    }

    /** Alternating label and value. */
    private static List<Piece> info(Glass p) {
        Minecraft mc = Minecraft.getInstance();
        String xyz = "–", ping = "–";
        if (mc.player != null) {
            xyz = String.format(Locale.ROOT, "%.1f / %.1f / %.1f", mc.player.getX(), mc.player.getY(), mc.player.getZ());
            ping = PlayerUtils.getPing() + " ms";
        }
        return List.of(piece(p, "FPS", 14), piece(p, String.valueOf(mc.getFps()), 14),
            piece(p, "Ping", 14), piece(p, ping, 14),
            piece(p, "XYZ", 14), piece(p, xyz, 14));
    }

    // ---- drawing ----
    static void draw(Glass p, Layout l) {
        HudVisual visual = l.widget.visual();
        if (visual != null) {
            if (l.h > 0) draw(p, l, visual);
            return;
        }
        if (l.pieces.isEmpty()) return;
        if (l.widget == Widget.MODULES) {
            drawModules(p, l);
            return;
        }
        p.g.nextStratum();
        float cy = l.y + l.h / 2;
        p.orb(l.x + 24, cy, 26, Theme.orbA());
        p.orb(l.x + l.w - 24, cy, 26, Theme.orbB());
        p.glow(l.x, l.y, l.w, l.h, l.h / 2, Theme.accent(), 2);
        p.box(l.x, l.y, l.w, l.h, l.h / 2, Theme.frost(), Theme.edge());
        float x = l.x + PAD;
        for (int i = 0; i < l.pieces.size(); i++) {
            Piece piece = l.pieces.get(i);
            boolean info = l.widget == Widget.INFO, label = i % 2 == 0;
            if (info && label && i > 0) {
                p.box(x + DIVIDER / 2, l.y + 7, 1, l.h - 14, 0, Theme.edge(), 0);
                x += DIVIDER;
            }
            text(p, piece.text, x, cy, 14, label == info ? Theme.alpha(Theme.text(), 0.85f) : Theme.text());
            x += piece.width + (info && label ? SPACE : 0);
        }
    }

    private static void draw(Glass p, Layout l, HudVisual visual) {
        float k = visual.scale.get().floatValue(), alpha = p.alpha;
        p.alpha = alpha * visual.opacity.get().floatValue();
        p.g.pose().pushMatrix();
        p.g.pose().translate(l.x, l.y);
        p.g.pose().scale(k, k);
        visual.draw(p, 0, 0, l.w / k, l.h / k);
        p.g.pose().popMatrix();
        p.alpha = alpha;
    }

    /** Rows hug whichever side of the screen the list sits on. */
    private static void drawModules(Glass p, Layout l) {
        float side = l.widget.config().x;
        p.g.nextStratum();
        p.orb(l.x + l.w * side, l.y + Math.min(30, l.h / 2), 44, Theme.orbA());
        p.orb(l.x + l.w * side, l.y + l.h - Math.min(30, l.h / 2), 44, Theme.orbB());
        float y = l.y;
        for (Piece row : l.pieces) {
            // A layer per row keeps the game's overlap checks short; res 1 halves the rectangles.
            p.g.nextStratum();
            float w = row.width + 2 * PAD - 8, x = l.x + (l.w - w) * side;
            p.box(x, y, w, ROW, 9, Theme.frost(), Theme.edge(), 1);
            text(p, row.text, x + PAD - 4, y + ROW / 2, 13, Theme.text());
            y += ROW + GAP;
        }
    }

    static void text(Glass p, String s, float x, float cy, float px, int color) {
        if (Theme.shadow() != 0) p.text(s, x + 0.7f, cy + 0.7f, px, Theme.shadow());
        p.text(s, x, cy, px, color);
    }
}
