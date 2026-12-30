/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

/** Behind the pencil: changes the Aqua Menu in place, the texts of all other menus, and leads to everything on the HUD. */
final class AquaMenuEditor extends GlassScreen {
    private static final int MENU = 0, TEXTS = 1, HUD = 2;
    private static final int[] TINTS = {-1, 0x5FE3F5, 0x78C8FF, 0xA08CFF, 0x913DE2, 0x6FE8B0, 0xFFD65A, 0xFFB648, 0xFF9EC4, 0xFF6B6B, 0xFFFFFF};
    private static final String[] GROUPS = Edition.hub() ? new String[]{"ClickGUI", "Mod Hub", "Gallery", "HUD Panels", MenuText.SETTINGS}
        : new String[]{"ClickGUI", "Gallery", "HUD Panels", MenuText.SETTINGS};
    /** What else can be picked beside the parts of the menu. */
    private static final int LAYOUT = AquaMenu.PARTS;
    private static final float WIDE = 396;

    /** Where Done leads to. */
    private final Screen back;
    private int tab, picked = AquaMenu.TITLE, page;
    private String group = GROUPS[0];
    /** The panel of the first tab. */
    private float panelX = 880, panelY = 66;
    private boolean folded;

    /** The part that is being dragged, or -1, and where it was taken. */
    private int held = -1;
    private float grabX, grabY;
    /** Whether it snapped back into its column or its row. */
    private boolean inX, inY;

    /** The one text field, and what gets the typing. */
    private EditBox typed;
    private String target = "";
    private Consumer<String> setter;
    /** How the menus were before the last reset, as long as nothing was changed since. */
    private JsonObject before;

    AquaMenuEditor(Screen back) {
        this.back = back;
        animateOpen();
    }

    @Override
    protected void init() {
        typed = input(typed, "Text", Config.MAX_WORDS);
        typed.setResponder(s -> { if (setter != null) setter.accept(s); });
    }

    @Override
    protected void draw() {
        Theme.preview = null;
        switch (tab) {
            case MENU -> menu();
            case TEXTS -> texts();
            default -> hud();
        }
        bar();
    }

    // ---- the bar ----
    private void bar() {
        float x = 244, y = 8;
        g.nextStratum();
        box(x, y, 800, 44, 22, Theme.popup(), Theme.specular());
        click(x, y, 800, 44, () -> {});
        String[] names = {"Aqua Menu", "All Other Menus", "HUD & Scoreboard"};
        for (int i = 0; i < 3; i++) {
            int which = i;
            button(x + 7 + i * 154, y + 7, 148, 30, names[i], i == tab, () -> {
                leave();
                tab = which;
                before = null;
            });
        }
        if (before == null) button(x + 497, y + 7, 160, 30, "Reset to Default", false, this::reset);
        else button(x + 497, y + 7, 160, 30, "Undo Reset", true, this::undo);
        button(x + 663, y + 7, 130, 30, "Done", false, this::onClose);
    }

    private void reset() {
        leave();
        Config.Data d = Config.data;
        if (tab == HUD) {
            HudEditorScreen.reset();
            Toasts.push("menu-editor", "Every HUD element is back in its place", Toasts.Kind.GOOD);
            return;
        }
        JsonObject all = new Gson().toJsonTree(d).getAsJsonObject();
        all.keySet().retainAll(List.of("aquaMenu", "menuText", "menuHidden", "settingsOrder"));
        if (tab == MENU) d.aquaMenu = new Config.Launcher();
        else {
            Config.Launcher menu = d.aquaMenu;
            Config.resetMenus();
            d.aquaMenu = menu;
        }
        before = all;
        Config.save();
    }

    private void undo() {
        Config.Data old = new Gson().fromJson(before, Config.Data.class), d = Config.data;
        d.aquaMenu = old.aquaMenu;
        d.menuText = old.menuText;
        d.menuHidden = old.menuHidden;
        d.settingsOrder = old.settingsOrder;
        before = null;
        Config.save();
    }

    /** Gives up the text field. */
    private void leave() {
        setter = null;
        target = "";
        setFocused(null);
    }

    // ---- the Aqua Menu itself ----
    private void menu() {
        AquaMenu.draw(this);
        if (held >= 0) {
            float[] at = AquaMenu.AT[held];
            int guide = Theme.alpha(Theme.accent(), 0.8f);
            if (inX) box(at[0] + at[2] / 2, viewY(), 1, viewHeight(), 0, guide, 0);
            if (inY) box(viewX(), at[1] + at[3] / 2, viewWidth(), 1, 0, guide, 0);
        }
        for (int i = 0; i < AquaMenu.PARTS; i++) {
            if (!AquaMenu.shown(i)) continue;
            int part = i;
            float[] at = AquaMenu.AT[i];
            boolean on = i == picked;
            if (on || held < 0 && hovered(at[0], at[1], at[2], at[3]))
                box(at[0] - 4, at[1] - 4, at[2] + 8, at[3] + 8, 14, Theme.alpha(Theme.WHITE, 0.05f), on ? Theme.accent() : Theme.specular());
            drag(at[0], at[1], at[2], at[3], (x, y) -> move(part, x, y), () -> hide(part));
        }
        // Out of the way of what is being dragged.
        if (held < 0) panel();
    }

    private void hide(int part) {
        Config.Slot slot = AquaMenu.slot(part);
        if (slot == null) return;
        picked = part;
        slot.show = false;
        before = null;
    }

    private void move(int part, float x, float y) {
        float[] at = AquaMenu.AT[part], home = AquaMenu.HOME[part];
        if (held != part) {
            held = picked = part;
            grabX = x - at[0];
            grabY = y - at[1];
            inX = inY = false;
            return;
        }
        float left = x - grabX, top = y - grabY;
        if (Math.abs(left - at[0]) + Math.abs(top - at[1]) < 0.01f) return;
        before = null;
        if (part == AquaMenu.PENCIL) {
            AquaMenu.pencil(left + at[2] / 2, top + at[3] / 2);
            return;
        }
        float dx = left - home[0], dy = top - home[1];
        inX = Math.abs(dx) < 8;
        inY = Math.abs(dy) < 8;
        if (inX) dx = 0;
        if (inY) dy = 0;
        Config.Slot slot = AquaMenu.slot(part);
        Config.Launch button = AquaMenu.button(part);
        if (slot != null) {
            slot.x = dx;
            slot.y = dy;
        } else {
            button.x = dx;
            button.y = dy;
        }
    }

    private void panel() {
        float x = panelX, y = panelY, h = folded ? 36 : 470;
        g.nextStratum();
        orb(x + 50, y + 40, 90, Theme.orbA());
        if (!folded) orb(x + WIDE - 50, y + h - 40, 90, Theme.orbB());
        box(x, y, WIDE, h, 18, Theme.popup(), Theme.edge());
        click(x, y, WIDE, h, () -> {});
        fitted("Drag anything to move it  •  right-click hides a text", x + (WIDE - 30) / 2, y + 18, 13, Theme.dim(), WIDE - 60);
        float[] from = {panelX, panelY, Float.NaN, 0};
        drag(x, y, WIDE - 40, 36, (mx, my) -> {
            if (Float.isNaN(from[2])) {
                from[2] = mx;
                from[3] = my;
            }
            panelX = Math.clamp(from[0] + mx - from[2], 0, 1288 - WIDE);
            panelY = Math.clamp(from[1] + my - from[3], 56, folded ? 684 : 250);
        });
        centered(folded ? "+" : "–", x + WIDE - 20, y + 18, 18, Theme.text());
        click(x + WIDE - 40, y, 40, 36, () -> {
            folded = !folded;
            if (!folded) panelY = Math.min(panelY, 250);
        });
        if (folded) return;

        float l = x + 16, w = WIDE - 32, each = (w - 12) / 3;
        int[] parts = {AquaMenu.TITLE, AquaMenu.TAGLINE, AquaMenu.PENCIL, AquaMenu.BUTTONS, AquaMenu.BUTTONS + 1, AquaMenu.BUTTONS + 2, AquaMenu.STATUS, AquaMenu.HINT, LAYOUT};
        for (int i = 0; i < parts.length; i++) {
            int part = parts[i];
            float bx = l + i % 3 * (each + 6), by = y + 40 + i / 3 * 32;
            Config.Launch b = AquaMenu.button(part);
            boolean on = part == picked, there = part == LAYOUT || AquaMenu.shown(part);
            box(bx, by, each, 27, 9, on ? Theme.active() : Theme.pill(), on ? Theme.accent() : Theme.edge());
            fitted(part == LAYOUT ? "Layout" : b != null ? AquaMenu.name(b) : AquaMenu.NAMES[part], bx + each / 2, by + 13.5f, 13, there ? Theme.text() : Theme.faint(), each - 12);
            click(bx, by, each, 27, () -> {
                leave();
                picked = part;
            });
        }
        box(l, y + 142, w, 1, 0, Theme.edge(), 0);
        float top = y + 154;
        if (picked == LAYOUT) layout(l, top, w);
        else if (picked == AquaMenu.PENCIL) pencil(l, top, w);
        else if (AquaMenu.button(picked) != null) button(AquaMenu.button(picked), l, top, w);
        else slot(AquaMenu.slot(picked), l, top, w);
    }

    private void slot(Config.Slot slot, float x, float y, float w) {
        entry("slot" + picked, slot.text, "Empty: nothing to show", x, y, w, s -> slot.text = s);
        option("menu/show", x, y + 40, w / 2 - 4, "Show", "Hides only this line", slot.show, () -> slot.show = !slot.show);
        option("menu/glow", x + w / 2 + 4, y + 40, w / 2 - 4, "Glow", "Soft light around it", slot.glow, () -> slot.glow = !slot.glow);
        tuner(x, y + 108, w, "Size", Math.round(slot.size) + " px", (slot.size - 10) / 62, v -> slot.size = 10 + Math.round(v * 62));
        label("Alignment", x, y + 140, 14, Theme.text(), 90);
        segments(x + 100, y + 126.5f, w - 100, Math.max(0, slot.align.ordinal() - 1), i -> {
            slot.align = Config.Align.values()[i + 1];
            slot.x = 0;
        }, "Left", "Center", "Right");
        label("Color", x, y + 176, 14, Theme.text(), 90);
        float each = (w - 100) / TINTS.length;
        for (int i = 0; i < TINTS.length; i++) {
            int tint = TINTS[i];
            float sx = x + 100 + i * each;
            boolean on = slot.tint == tint;
            int color = 0xFF000000 | (tint < 0 ? Theme.accent() : tint);
            if (on) glow(sx, y + 167, each - 5, 18, 6, color);
            box(sx, y + 167, each - 5, 18, 6, Theme.alpha(color, tint < 0 ? 0.3f : 0.8f), on ? Theme.WHITE : Theme.alpha(Theme.WHITE, 0.25f));
            if (tint < 0) centered("A", sx + (each - 5) / 2, y + 176.5f, 11, Theme.WHITE);
            click(sx, y + 164, each, 24, () -> slot.tint = tint);
        }
        line("A follows your theme", x + 100, y + 196, 11, Theme.faint(), w - 100);
        line("These are filled in for you:", x, y + 218, 12, Theme.dim(), w);
        line("{name} {version} {fps} {time} {server} {mods} {key}", x, y + 235, 12, Theme.faint(), w);
        button(x, y + 258, w / 2 - 4, 30, "Back in Place", false, () -> slot.x = slot.y = 0);
        button(x + w / 2 + 4, y + 258, w / 2 - 4, 30, "Reset This Line", false, () -> {
            Config.Launcher fresh = new Config.Launcher(), m = Config.data.aquaMenu;
            switch (picked) {
                case AquaMenu.TITLE -> m.title = fresh.title;
                case AquaMenu.TAGLINE -> m.tagline = fresh.tagline;
                case AquaMenu.STATUS -> m.status = fresh.status;
                default -> m.hint = fresh.hint;
            }
        });
    }

    private void button(Config.Launch b, float x, float y, float w) {
        List<Config.Launch> all = Config.data.aquaMenu.buttons;
        int at = all.indexOf(b);
        entry("button" + b.opens.ordinal(), b.label, AquaMenu.given(b.opens), x, y, w, s -> b.label = s);
        line("Opens the " + AquaMenu.given(b.opens) + ", whatever you call it", x, y + 46, 12, Theme.faint(), w);
        label("Order", x, y + 78, 14, Theme.text(), 90);
        boolean row = Config.data.aquaMenu.row;
        button(x + 100, y + 63, (w - 108) / 2, 30, row ? "← Earlier" : "↑ Up", false, () -> swap(all, at, at - 1));
        button(x + 108 + (w - 108) / 2, y + 63, (w - 108) / 2, 30, row ? "Later →" : "Down ↓", false, () -> swap(all, at, at + 1));
        button(x, y + 258, w / 2 - 4, 30, "Back in Place", false, () -> b.x = b.y = 0);
        button(x + w / 2 + 4, y + 258, w / 2 - 4, 30, "Usual Name", false, () -> b.label = "");
    }

    private void swap(List<Config.Launch> all, int a, int b) {
        if (b < 0 || b >= all.size()) return;
        java.util.Collections.swap(all, a, b);
        picked = AquaMenu.BUTTONS + b;
    }

    private void pencil(float x, float y, float w) {
        Config.Launcher m = Config.data.aquaMenu;
        label("Corner", x, y + 14, 14, Theme.text(), 90);
        String[] corners = {"↖", "↗", "↙", "↘"};
        float each = (w - 100) / 4;
        for (int i = 0; i < 4; i++) {
            int corner = i;
            button(x + 100 + i * each, y, each - 6, 28, corners[i], m.pencilCorner == i, () -> m.pencilCorner = corner);
        }
        line("Or drag it anywhere in the window, here or in the menu itself", x, y + 46, 12, Theme.faint(), w);
        tuner(x, y + 76, w, "Size", Math.round(m.pencilSize) + " px", (m.pencilSize - 24) / 40, v -> m.pencilSize = 24 + Math.round(v * 40));
        tuner(x, y + 106, w, "Opacity", Math.round(m.pencilOpacity * 100) + "%", (m.pencilOpacity - 0.2f) / 0.8f, v -> m.pencilOpacity = 0.2f + v * 0.8f);
    }

    private void layout(float x, float y, float w) {
        Config.Launcher m = Config.data.aquaMenu;
        label("Buttons", x, y + 14, 14, Theme.text(), 90);
        segments(x + 100, y, w - 100, m.row ? 1 : 0, i -> {
            m.row = i == 1;
            // Three wide ones do not fit beside each other.
            if (m.row && m.width > 260) m.width = 220;
            else if (!m.row && m.width == 220) m.width = 340;
        }, "Column", "Row");
        tuner(x, y + 50, w, "Spacing", Math.round(m.spacing) + " px", m.spacing / 60, v -> m.spacing = Math.round(v * 60));
        tuner(x, y + 78, w, "Button Width", Math.round(m.width) + " px", (m.width - 120) / 280, v -> m.width = 120 + Math.round(v * 280));
        tuner(x, y + 106, w, "Button Height", Math.round(m.height) + " px", (m.height - 32) / 58, v -> m.height = 32 + Math.round(v * 58));
        tuner(x, y + 134, w, "Glass Opacity", Math.round(m.opacity * 100) + "%", (m.opacity - 0.2f) / 0.8f, v -> m.opacity = 0.2f + v * 0.8f);
        option("menu/panel", x, y + 158, w / 2 - 4, "Pane", "Behind the buttons", m.panel, () -> m.panel = !m.panel);
        option("menu/pane", x + w / 2 + 4, y + 158, w / 2 - 4, "Frosted Texts", "Panes at top and bottom", m.pane, () -> m.pane = !m.pane);
        button(x, y + 258, w, 30, "Move Everything Back in Place", false, () -> {
            for (Config.Launch b : m.buttons) b.x = b.y = 0;
            for (int i = 0; i < AquaMenu.PARTS; i++) if (AquaMenu.slot(i) != null) AquaMenu.slot(i).x = AquaMenu.slot(i).y = 0;
            m.pencilCorner = 1;
        });
    }

    // ---- all other menus ----
    private void texts() {
        float x = 264, y = 66, w = 760, h = 640;
        orb(x + 80, y + 70, 200, Theme.orbA());
        orb(x + w - 80, y + h - 90, 200, Theme.orbB());
        box(x, y, w, h, 18, Theme.panel(), Theme.edge());
        float each = (w - 32) / GROUPS.length;
        for (int i = 0; i < GROUPS.length; i++) {
            String to = GROUPS[i];
            button(x + 16 + i * each, y + 14, each - 6, 30, to, to.equals(group), () -> {
                leave();
                group = to;
            });
        }
        preview(x + 16, y + 56, w - 32, 170);
        if (group.equals(MenuText.SETTINGS)) pages(x + 16, y + 240, w - 32);
        else {
            int row = 0;
            for (MenuText word : WORDS) if (word.group.equals(group)) row(word, x + 16, y + 240 + row++ * 46, w - 32);
        }
        line("Filled in for you: " + MenuText.TOKENS, x + 16, y + h - 62, 12, Theme.faint(), w - 32);
        boolean gui = group.equals(GROUPS[0]), settings = group.equals(MenuText.SETTINGS), hud = group.equals("HUD Panels");
        float third = (w - 48) / 3;
        button(x + 16, y + h - 44, third, 30, "Reset " + group, false, () -> {
            leave();
            for (MenuText word : WORDS) if (word.group.equals(group)) word.reset();
            if (settings) Config.data.settingsOrder = new ArrayList<>();
        });
        if (gui || settings) button(x + 24 + third, y + h - 44, third, 30, "Layout Designer", false, () -> {
            HubScreen hub = new HubScreen().from(this);
            minecraft.gui.setScreen(hub);
            hub.design();
        });
        button(x + 32 + 2 * third, y + h - 44, third, 30, hud ? "Edit HUD" : "Open " + group, false, () -> minecraft.gui.setScreen(
            gui ? new HubScreen().from(this) : settings ? HubScreen.settings().from(this) : hud ? new HudEditorScreen(this, null)
                : group.equals("Gallery") ? new GalleryScreen(this, false) : new ModHubScreen(this)));
    }

    private static final MenuText[] WORDS = MenuText.values();

    /** A small picture of the menu with these words in it. */
    private void preview(float x, float y, float w, float h) {
        box(x, y, w, h, 14, Theme.alpha(Theme.pill(), 0.6f), Theme.edge());
        float cx = x + w / 2;
        switch (group) {
            case "ClickGUI" -> {
                brand(cx, y + 34, 40, MenuText.GUI_TITLE.show(), MenuText.GUI_LINE.show());
                box(x + 60, y + 84, w - 120, 46, 12, Theme.panel(), Theme.edge());
                for (int i = 0; i < 6; i++) box(x + 72 + i * 82, y + 96, 74, 22, 11, i == 0 ? Theme.active() : Theme.pill(), i == 0 ? Theme.specular() : Theme.edge());
                fitted(MenuText.GUI_FOOTER.show(), cx, y + 150, 13, 0xCCFFFFFF, w - 40);
            }
            case "Mod Hub" -> {
                brand(cx, y + 30, 34, MenuText.HUB_TITLE.show(), MenuText.HUB_LINE.show());
                box(x + 40, y + 72, w - 80, 88, 12, Theme.panel(), Theme.edge());
                String name = MenuText.HUB_NAME.show();
                icon("Addons", x + 56, y + 90, Theme.text());
                line(name, x + 78, y + 90, 18, Theme.text(), 200);
                line(MenuText.HUB_ABOUT.show(), x + 96 + Math.min(200, textWidth(name, 18)), y + 91, 12, Theme.dim(), 360);
                for (int i = 0; i < 3; i++) box(x + 56 + i * 208, y + 106, 200, 28, 8, Theme.pill(), Theme.edge());
                line(MenuText.HUB_FOOTER.show(), x + 56, y + 147, 12, Theme.dim(), w - 120);
            }
            case "Gallery" -> {
                brand(cx, y + 34, 40, MenuText.GALLERY_TITLE.show(), MenuText.GALLERY_LINE.show());
                for (int i = 0; i < 4; i++) box(x + 70 + i * 150, y + 84, 140, 74, 10, Theme.panel(), Theme.edge());
            }
            case "HUD Panels" -> {
                String brand = MenuText.HUD_BRAND.show(), under = MenuText.HUD_LINE.show(), both = brand.isBlank() || under.isBlank() ? brand + under : brand + " • " + under;
                float wide = Math.min(w - 60, textWidth(both, 14) + 28);
                if (!both.isBlank()) box(x + 20, y + 18, wide, 28, 14, Theme.frost(), Theme.edge());
                line(both, x + 34, y + 32, 14, Theme.text(), wide - 24);
                box(x + 20, y + 58, 210, 92, 12, Theme.frost(), Theme.edge());
                line(MenuText.HUD_HOTKEYS.show(), x + 32, y + 73, 14, Theme.text(), 186);
                box(x + 246, y + 58, 210, 92, 12, Theme.frost(), Theme.edge());
                line(MenuText.HUD_KEYBINDS.show(), x + 258, y + 73, 14, Theme.text(), 186);
                box(x + 472, y + 58, 236, 92, 12, Theme.popup(), Theme.edge());
                fitted(MenuText.HUD_EDITOR.show(), x + 590, y + 73, 12, Theme.dim(), 216);
            }
            default -> {
                brand(cx, y + 34, 40, MenuText.GUI_TITLE.show(), MenuText.GUI_LINE.show());
                int[] order = MenuText.order();
                float each = (w - 24) / order.length;
                box(x + 12, y + 88, w - 24, 28, 8, Theme.pill(), Theme.edge());
                box(x + 14, y + 90, each - 4, 24, 6, Theme.active(), Theme.specular());
                for (int i = 0; i < order.length; i++) fitted(MenuText.page(order[i]).show(), x + 12 + (i + 0.5f) * each, y + 102, 13, i == 0 ? Theme.text() : Theme.dim(), each - 8);
                line("The pages of the settings, in this order", x + 14, y + 134, 12, Theme.faint(), w - 28);
            }
        }
    }

    private void row(MenuText word, float x, float y, float w) {
        label(word.what, x, y + 17, 15, word.hidden() ? Theme.faint() : Theme.text(), 120);
        entry(word.name(), word.raw(), word.given, x + 130, y, w - 330, word::set);
        button(x + w - 192, y + 3, 92, 28, word.hidden() ? "Hidden" : "Shown", !word.hidden(), word::flip);
        button(x + w - 94, y + 3, 94, 28, word.changed() ? "Reset" : "Default", false, () -> {
            leave();
            word.reset();
        });
    }

    /** The pages of the settings: their names and their order. */
    private void pages(float x, float y, float w) {
        int[] order = MenuText.order();
        float half = (w - 16) / 2;
        for (int i = 0; i < order.length; i++) {
            int at = i, down = (order.length + 1) / 2;
            MenuText word = MenuText.page(order[i]);
            float rx = x + i / down * (half + 16), ry = y + i % down * 46;
            line(String.valueOf(i + 1), rx, ry + 17, 13, Theme.faint(), 22);
            entry(word.name(), word.raw(), word.given, rx + 22, ry, half - 98, word::set);
            button(rx + half - 70, ry + 3, 33, 28, "↑", false, () -> MenuText.swap(at, at - 1));
            button(rx + half - 33, ry + 3, 33, 28, "↓", false, () -> MenuText.swap(at, at + 1));
        }
    }

    // ---- the HUD ----
    private static final int PER = 36;

    private void hud() {
        List<HudOverlay.Item> items = items();
        float x = 264, y = 66, w = 760, h = 560;
        orb(x + 80, y + 70, 200, Theme.orbA());
        orb(x + w - 80, y + h - 90, 200, Theme.orbB());
        box(x, y, w, h, 18, Theme.panel(), Theme.edge());
        line("Scoreboard, hotbar, pills and widgets", x + 18, y + 28, 18, Theme.text(), 380);
        line("Click a name to move and resize it on the screen, or its dot to show or hide it", x + 18, y + 50, 12, Theme.dim(), 470);
        button(x + w - 236, y + 18, 220, 34, "Edit on the Screen", true, () -> minecraft.gui.setScreen(new HudEditorScreen(this, null)));
        int pages = (items.size() + PER - 1) / PER;
        page = Math.min(page, pages - 1);
        float each = (w - 32) / 4;
        for (int i = 0; i < PER && page * PER + i < items.size(); i++) {
            HudOverlay.Item item = items.get(page * PER + i);
            float bx = x + 16 + i % 4 * each, by = y + 74 + i / 4 * 48;
            boolean on = item.on();
            float over = hoverAt(bx, by, each - 8, 38);
            box(bx, by, each - 8, 38, 11, Theme.blend(Theme.pill(), Theme.active(), over * 0.7f), Theme.blend(Theme.edge(), Theme.specular(), over));
            box(bx + 13, by + 14, 10, 10, 5, on ? Theme.accent() : Theme.alpha(Theme.text(), 0.25f), Theme.edge());
            line(item.label(), bx + 34, by + 19, 14, on ? Theme.text() : Theme.dim(), each - 50);
            click(bx + 30, by, each - 38, 38, () -> minecraft.gui.setScreen(new HudEditorScreen(this, item)), item::flip);
            click(bx, by, 30, 38, item::flip);
        }
        float foot = y + h - 26;
        line("Moving one of Minecraft's own parts switches on its mod" + (Edition.hub() ? " in the Mod Hub" : " in Visuals"), x + 18, foot, 12, Theme.faint(), 440);
        if (pages < 2) return;
        button(x + w - 186, foot - 14, 50, 28, "‹", false, () -> page = (page + pages - 1) % pages);
        centered((page + 1) + " / " + pages, x + w - 101, foot, 13, Theme.text());
        button(x + w - 66, foot - 14, 50, 28, "›", false, () -> page = (page + 1) % pages);
    }

    private List<HudOverlay.Item> items = List.of(), itemsOf;

    /** The game's own parts first. */
    private List<HudOverlay.Item> items() {
        if (itemsOf == HudOverlay.items()) return items;
        itemsOf = HudOverlay.items();
        items = new ArrayList<>(GameHud.all());
        items.addAll(itemsOf);
        return items;
    }

    // ---- typing ----
    /** A text field; usual is what stands there while it is empty. */
    private void entry(String key, String value, String usual, float x, float y, float w, Consumer<String> set) {
        boolean on = key.equals(target) && getFocused() == typed;
        box(x, y, w, 34, 9, Theme.pill(), on ? Theme.specular() : Theme.edge());
        if (on) {
            String now = typed.getValue();
            int cursor = Math.clamp(typed.getCursorPosition(), 0, now.length());
            String seen = now.substring(0, cursor) + (System.currentTimeMillis() / 500 % 2 == 0 ? "|" : " ") + now.substring(cursor);
            // The place that is typed at stays in sight.
            int from = 0;
            while (from < cursor && textWidth(seen.substring(from, Math.min(seen.length(), cursor + 2)), 15) > w - 26) from++;
            line(seen.substring(from), x + 12, y + 17, 15, Theme.text(), w - 22);
        } else line(value.isEmpty() ? usual : value, x + 12, y + 17, 15, value.isEmpty() ? Theme.faint() : Theme.text(), w - 22);
        click(x, y, w, 34, () -> {
            setter = null;
            typed.setValue(value);
            typed.moveCursorToEnd(false);
            target = key;
            setter = s -> {
                before = null;
                set.accept(s);
            };
            setFocused(typed);
        });
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
        leave();
        return super.mouseClicked(e, doubled);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        held = -1;
        Config.save();
        return super.mouseReleased(e);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (tab == HUD) page = Math.clamp(page + (vertical > 0 ? -1 : vertical < 0 ? 1 : 0), 0, (items().size() - 1) / PER);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (closing()) return true;
        if (typing() && (e.key() == InputConstants.KEY_RETURN || e.key() == InputConstants.KEY_NUMPADENTER || e.key() == InputConstants.KEY_ESCAPE)) {
            leave();
            Config.save();
            return true;
        }
        return super.keyPressed(e);
    }

    @Override
    public void onClose() {
        if (closing()) return;
        leave();
        animateClose();
    }

    @Override protected void finishClose() { minecraft.gui.setScreen(back); }
}
