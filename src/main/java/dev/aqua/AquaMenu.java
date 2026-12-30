/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.mojang.blaze3d.platform.InputConstants;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.misc.input.KeyBinds;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** The Aqua Menu: its key, and how it is laid out and drawn, for the menu itself and for its editor. */
public final class AquaMenu {
    static final Keybind KEY = Keybind.none();
    /** Stands in the config until another key was picked. */
    static final String DEFAULT = "default";
    private static final String FIRST = "key.keyboard.right.control";

    /** The parts of the menu; the three buttons lie between them in the order they were put in. */
    static final int TITLE = 0, TAGLINE = 1, BUTTONS = 2, STATUS = 5, HINT = 6, PENCIL = 7, PARTS = 8;
    static final String[] NAMES = {"Title", "Tagline", "", "", "", "Status", "Hint", "Pencil"};
    private static final float PAD = 22, GAP = 16, CX = 644, CY = 362;

    /** Left, top, width and height of every part, and where they would be if they had not been moved. */
    static final float[][] AT = new float[PARTS][4], HOME = new float[PARTS][2];
    /** The pane behind the buttons. */
    static final float[] PANEL = new float[4];

    private AquaMenu() {}

    // ---- the key ----
    static void sync() {
        String name = Config.data.aquaMenuKey;
        InputConstants.Key key = Panic.parse(name.equals(DEFAULT) ? FIRST : name);
        if (key == null) KEY.reset();
        else KEY.set(key);
    }

    /** Called once a new key was picked. */
    static void rebound() {
        if (KEY.isSet() && KEY.key.getName().equals(KeyBinds.OPEN_GUI.saveString())) {
            sync();
            Toasts.push("aqua-menu", "That key already opens the menu", Toasts.Kind.BAD);
            return;
        }
        Config.data.aquaMenuKey = KEY.isSet() ? KEY.key.getName() : "";
        MenuText.forget();
        Config.save();
    }

    /** Who already had the key that we only suggest, or null. That one keeps it until you pick ours yourself. */
    static String yields() {
        if (!Config.data.aquaMenuKey.equals(DEFAULT) || !KEY.isSet()) return null;
        Binds.Use use = Binds.taken(KEY, KEY);
        if (use != null) return use.name();
        for (KeyMapping mapping : Minecraft.getInstance().options.keyMappings)
            if (!mapping.isUnbound() && mapping.saveString().equals(FIRST)) return Component.translatable(mapping.getName()).getString();
        return null;
    }

    /** Every key press comes by here; true if it was ours. A key that is held down does not come by again. */
    public static boolean pressed(KeyEvent e) {
        if (!KEY.isSet() || !KEY.key.equals(InputConstants.getKey(e)) || Panic.hidden()) return false;
        Minecraft mc = Minecraft.getInstance();
        Screen open = mc.gui.screen();
        if (open instanceof AquaMenuScreen menu) {
            menu.onClose();
            return true;
        }
        if (mc.gui.overlay() != null || open != null && !(open instanceof TitleScreen) && !(open instanceof PauseScreen) || yields() != null) return false;
        mc.gui.setScreen(Config.data.setupCompleted ? new AquaMenuScreen(open) : new SetupScreen());
        return true;
    }

    // ---- where everything is ----
    static Config.Slot slot(int part) {
        Config.Launcher m = Config.data.aquaMenu;
        return switch (part) {
            case TITLE -> m.title;
            case TAGLINE -> m.tagline;
            case STATUS -> m.status;
            case HINT -> m.hint;
            default -> null;
        };
    }

    static Config.Launch button(int part) { return part >= BUTTONS && part < STATUS ? Config.data.aquaMenu.buttons.get(part - BUTTONS) : null; }

    static String name(Config.Launch b) { return b.label.isBlank() ? given(b.opens) : b.label; }

    static String given(Config.Opens opens) {
        return switch (opens) {
            case MOD_HUB -> Edition.hub() ? "Mod Hub" : "HUD Editor";
            case MODULE_SELECTOR -> "Module Selector";
            case SETTINGS -> "Settings";
        };
    }

    private static void put(int part, float x, float y, float w, float h, float dx, float dy) {
        HOME[part][0] = x;
        HOME[part][1] = y;
        AT[part][0] = Math.clamp(x + dx, 4, Math.max(4, 1284 - w));
        AT[part][1] = Math.clamp(y + dy, 4, Math.max(4, 720 - h));
        AT[part][2] = w;
        AT[part][3] = h;
    }

    static void measure(GlassScreen s) {
        Config.Launcher m = Config.data.aquaMenu;
        int n = m.buttons.size();
        float w = m.width, h = m.height, all = m.row ? n * w + (n - 1) * m.spacing : n * h + (n - 1) * m.spacing;
        float left = Float.MAX_VALUE, top = left, right = -left, bottom = -left;
        for (int i = 0; i < n; i++) {
            Config.Launch b = m.buttons.get(i);
            put(BUTTONS + i, CX + (m.row ? i * (w + m.spacing) - all / 2 : -w / 2), CY + (m.row ? -h / 2 : i * (h + m.spacing) - all / 2), w, h, b.x, b.y);
            float[] at = AT[BUTTONS + i];
            left = Math.min(left, at[0]);
            top = Math.min(top, at[1]);
            right = Math.max(right, at[0] + w);
            bottom = Math.max(bottom, at[1] + h);
        }
        PANEL[0] = left - PAD;
        PANEL[1] = top - PAD;
        PANEL[2] = right - left + 2 * PAD;
        PANEL[3] = bottom - top + 2 * PAD;
        float inner = m.pane ? GAP + 10 : GAP;
        float up = PANEL[1] - inner - (m.tagline.show ? high(m.tagline) : 0);
        line(s, TAGLINE, up);
        line(s, TITLE, up - high(m.title));
        float down = PANEL[1] + PANEL[3] + inner;
        line(s, STATUS, down);
        line(s, HINT, down + (m.status.show ? high(m.status) : 0));
        float size = m.pencilSize, px, py;
        if (m.pencilCorner < 0) {
            px = CX + m.pencilX;
            py = CY + m.pencilY;
        } else {
            px = PANEL[0] + (m.pencilCorner % 2 == 0 ? 0 : PANEL[2]);
            py = PANEL[1] + (m.pencilCorner < 2 ? 0 : PANEL[3]);
        }
        // Not only on the canvas but anywhere in the window.
        AT[PENCIL][0] = Math.clamp(px - size / 2, s.viewX() + 4, s.viewX() + s.viewWidth() - size - 4);
        AT[PENCIL][1] = Math.clamp(py - size / 2, s.viewY() + 4, s.viewY() + s.viewHeight() - size - 4);
        AT[PENCIL][2] = AT[PENCIL][3] = size;
    }

    private static float high(Config.Slot slot) { return slot.size * 1.35f; }

    private static void line(GlassScreen s, int part, float y) {
        Config.Slot slot = slot(part);
        float w = Math.clamp(s.textWidth(MenuText.fill(slot.text), slot.size), 40, 1240), h = high(slot);
        float x = switch (slot.align) {
            case LEFT -> PANEL[0] + PAD;
            case RIGHT -> PANEL[0] + PANEL[2] - PAD - w;
            default -> PANEL[0] + (PANEL[2] - w) / 2;
        };
        put(part, x, y, w, h, slot.x, slot.y);
    }

    /** Puts the pencil there; near a corner of the pane it stays with that corner. */
    static void pencil(float cx, float cy) {
        Config.Launcher m = Config.data.aquaMenu;
        m.pencilCorner = -1;
        for (int i = 0; i < 4; i++)
            if (Math.abs(cx - PANEL[0] - (i % 2 == 0 ? 0 : PANEL[2])) < 18 && Math.abs(cy - PANEL[1] - (i < 2 ? 0 : PANEL[3])) < 18) m.pencilCorner = i;
        m.pencilX = cx - CX;
        m.pencilY = cy - CY;
    }

    // ---- drawing ----
    static void draw(GlassScreen s) {
        Config.Launcher m = Config.data.aquaMenu;
        measure(s);
        float x = PANEL[0], y = PANEL[1], w = PANEL[2], h = PANEL[3], light = Math.clamp(Math.max(w, h) * 0.62f, 120, 260);
        s.orb(x + w * 0.12f, y + h * 0.1f, light, Theme.alpha(Theme.orbA(), 0.9f));
        s.orb(x + w * 0.88f, y + h * 0.9f, light, Theme.alpha(Theme.orbB(), 0.9f));
        if (m.panel) s.box(x, y, w, h, 22, Theme.alpha(Theme.panel(), m.opacity), Theme.edge());
        if (m.pane) {
            pane(s, TITLE, TAGLINE, m.opacity);
            pane(s, STATUS, HINT, m.opacity);
        }
        words(s, TITLE);
        words(s, TAGLINE);
        words(s, STATUS);
        words(s, HINT);
        for (int i = 0; i < m.buttons.size(); i++) button(s, m.buttons.get(i), AT[BUTTONS + i], m.opacity);
        float[] p = AT[PENCIL];
        float over = s.hover("tab", "pencil", p[0], p[1], p[2], p[3]), old = s.glass.alpha, r = p[2] / 2;
        s.glass.alpha = old * Math.max(m.pencilOpacity, over);
        s.g.nextStratum();
        if (over > 0) s.glow(p[0], p[1], p[2], p[3], r, Theme.alpha(Theme.accent(), over));
        s.box(p[0], p[1], p[2], p[3], r, Theme.blend(Theme.popup(), Theme.active(), over * 0.5f), Theme.specular());
        float k = p[2] / 38;
        s.at(0, 0, p[0] + r - 6.75f * k, p[1] + r, k, () -> s.icon("Pencil", 0, 0, Theme.text()));
        s.glass.alpha = old;
    }

    /** One pane behind both lines, as far as they are there. */
    private static void pane(GlassScreen s, int a, int b, float opacity) {
        boolean first = shown(a), second = shown(b);
        if (!first && !second) return;
        float[] p = AT[first ? a : b], q = AT[second ? b : a];
        float x = Math.min(p[0], q[0]) - PAD, y = Math.min(p[1], q[1]) - 10, r = Math.max(p[0] + p[2], q[0] + q[2]) + PAD, u = Math.max(p[1] + p[3], q[1] + q[3]) + 10;
        s.box(x, y, r - x, u - y, Math.min(18, (u - y) / 2), Theme.alpha(Theme.panel(), opacity), Theme.edge());
    }

    static boolean shown(int part) {
        Config.Slot slot = slot(part);
        return slot == null || slot.show && !slot.text.isBlank();
    }

    private static void words(GlassScreen s, int part) {
        if (!shown(part)) return;
        Config.Slot slot = slot(part);
        float[] at = AT[part];
        String says = MenuText.fill(slot.text);
        float full = s.textWidth(says, slot.size), px = full > at[2] ? slot.size * at[2] / full : slot.size;
        float x = at[0] + (at[2] - Math.min(full, at[2])) / 2, cy = at[1] + at[3] / 2;
        int tint = slot.tint < 0 ? Theme.accent() : 0xFF000000 | slot.tint;
        if (slot.glow && Theme.liquid()) {
            float far = Math.max(0.5f, slot.size / 28);
            for (int d = 1; d <= 3; d++)
                for (int i = 0; i < 8; i++)
                    s.text(says, x + (float) Math.cos(i * Math.PI / 4) * d * far, cy + (float) Math.sin(i * Math.PI / 4) * d * far, px, Theme.alpha(tint, 0.06f));
        }
        int ink = slot.tint < 0 ? Config.data.aquaMenu.pane ? Theme.text() : Theme.WHITE : tint;
        s.text(says, x, cy, px, slot.size < 20 ? Theme.alpha(ink, 0.85f) : ink);
    }

    private static void button(GlassScreen s, Config.Launch b, float[] at, float opacity) {
        float x = at[0], y = at[1], w = at[2], h = at[3], over = s.hover("tab", b.opens.name(), x, y, w, h), r = Math.min(18, h / 2);
        if (over > 0) s.glow(x, y, w, h, r, Theme.alpha(Theme.accent(), over));
        s.box(x, y, w, h, r, Theme.alpha(Theme.blend(Theme.pill(), Theme.active(), over), opacity), Theme.blend(Theme.edge(), Theme.specular(), 0.5f + over / 2));
        String name = name(b), icon = switch (b.opens) {
            case MOD_HUB -> Edition.hub() ? "Addons" : "Player";
            case MODULE_SELECTOR -> "Visuals";
            case SETTINGS -> "Settings";
        };
        float px = Math.min(20, h * 0.36f), wide = Math.min(s.textWidth(name, px), w - 74), left = x + (w - wide - 28) / 2;
        s.at(0, 0, left, y + h / 2, 1.25f, () -> s.icon(icon, 0, 0, Theme.text()));
        s.label(name, left + 28, y + h / 2, px, Theme.text(), w - 74);
        if (b.opens == Config.Opens.MOD_HUB && Edition.hub() && !AddonUpdates.ready.isEmpty()) dot(s, x + w - r * 0.55f, y + r * 0.55f);
    }

    /** There is something new behind this button. */
    static void dot(GlassScreen s, float cx, float cy) {
        float breath = Glass.still() ? 1 : 0.8f + 0.2f * (float) Math.sin(System.currentTimeMillis() % 100_000 / 420.0);
        int cyan = Theme.accent(Config.Accent.CYAN);
        s.glass.orb(cx, cy, 13 * breath, cyan);
        s.glow(cx - 4, cy - 4, 8, 8, 4, cyan);
        s.box(cx - 4, cy - 4, 8, 8, 4, Theme.alpha(cyan, 0.95f), Theme.alpha(Theme.WHITE, 0.8f));
    }
}
