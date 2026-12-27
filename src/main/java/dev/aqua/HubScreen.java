package dev.aqua;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

final class HubScreen extends GlassScreen {
    private record Popup(float x, float y, float w, List<String> options, Consumer<String> pick) {}

    private String tab = "Combat", addon = "All";
    private Mods.Mod selected;
    private Popup popup;
    private boolean binding;
    private float drawer;
    private int page;
    private long last = System.currentTimeMillis();
    private EditBox search;

    @Override
    protected void init() {
        String q = search == null ? "" : search.getValue();
        search = new EditBox(font, 0, 0, 1, 1, Component.literal("Search modules"));
        search.setValue(q);
        search.setResponder(s -> page = 0);
        addWidget(search);
    }

    @Override
    protected void draw() {
        long now = System.currentTimeMillis();
        drawer += ((selected == null ? 0 : 1) - drawer) * Math.min(1, (now - last) / 80f);
        last = now;

        title(80, 58, Config.data.name + " • 26.3");
        glow(130, 190, 340, 260, 20, Theme.VIOLET);
        glow(820, 380, 330, 270, 20, Theme.CYAN);
        box(118, 176, 1052, 492, 18, Theme.PANEL, Theme.EDGE);
        tabs();
        box(119, 247, 1050, 1, 0, Theme.EDGE, 0);
        box(763, 248, 1, 419, 0, Theme.EDGE, 0);
        if (tab.equals("Settings")) settingsTab(); else modules();

        if (drawer < 0.5f) centered("Right-click a module to configure", 966, 458, 15, Theme.FAINT);
        else if (selected != null) {
            g.pose().pushMatrix();
            g.pose().translate((1 - drawer) * 40, 0);
            drawerPanel(selected);
            g.pose().popMatrix();
        }
        centered("UI Size: Medium  •  Theme: Pure Clear  •  Accents: Cyan & Violet  •  Right-Click to Configure",
            644, 696, 15, Theme.DIM);
        if (popup != null) drawPopup(popup);
    }

    private void tabs() {
        float[] x = {142, 278, 406, 554, 676, 789, 903, 1029};
        float[] w = {124, 116, 135, 109, 100, 101, 113, 117};
        for (int i = 0; i < Mods.TABS.length; i++) {
            String t = Mods.TABS[i];
            boolean on = t.equals(tab);
            if (on) glow(x[i], 193, w[i], 37, 18, Theme.CYAN);
            box(x[i], 193, w[i], 37, 18, on ? Theme.ACTIVE : Theme.PILL, on ? Theme.CYAN : Theme.EDGE);
            float start = x[i] + (w[i] - textWidth(t, 16) - 21) / 2;
            icon(t, start, 212, Theme.TEXT);
            text(t, start + 21, 212, 16, Theme.TEXT);
            click(x[i], 193, w[i], 37, () -> { tab = t; page = 0; selected = null; });
        }
    }

    private void modules() {
        box(142, 267, 395, 37, 8, Theme.PILL, getFocused() == search ? Theme.SPECULAR : Theme.EDGE);
        String q = search.getValue();
        text(q.isEmpty() ? "Search modules..." : q, 154, 286, 16, q.isEmpty() ? Theme.FAINT : Theme.TEXT);
        click(142, 267, 395, 37, () -> setFocused(search));
        dropdown(552, 267, 190, "Addon: " + addon, List.of("All", "Glazed"), s -> addon = s);

        // Placeholder: every module counts as "Glazed", so the filter is visual for now.
        List<Mods.Mod> shown = Mods.ALL.stream()
            .filter(m -> tab.equals("Favorites") ? m.fav : tab.equals("Addons") || m.tab.equals(tab))
            .filter(m -> m.name.toLowerCase(Locale.ROOT).contains(q.toLowerCase(Locale.ROOT)))
            .toList();
        int pages = Math.max(1, (shown.size() + 14) / 15);
        page = Math.min(page, pages - 1);
        for (int i = 0; i < Math.min(15, shown.size() - page * 15); i++)
            card(shown.get(page * 15 + i), 142 + i % 3 * 205, 323 + i / 3 * 59);
        if (shown.isEmpty()) centered("No modules here", 442, 420, 16, Theme.FAINT);
        if (pages > 1) {
            centered("Page " + (page + 1) + "/" + pages + "  ›", 442, 649, 14, Theme.DIM);
            click(390, 638, 104, 22, () -> page = (page + 1) % pages);
        }
    }

    private void card(Mods.Mod m, float x, float y) {
        String lock = Mods.lockedBy(m);
        if (lock != null) {
            box(x, y, 190, 53, 10, Theme.alpha(Theme.PILL, 0.35f), Theme.alpha(Theme.EDGE, 0.35f));
            icon("Lock", x + 14, y + 27, Theme.FAINT);
            text(m.name, x + 40, y + 18, 16, Theme.FAINT);
            text("Locked by " + lock, x + 40, y + 37, 13, Theme.FAINT);
            return;
        }
        boolean sel = m == selected;
        if (sel) glow(x, y, 190, 45, 10, Theme.CYAN);
        box(x, y, 190, 45, 10, sel ? Theme.ACTIVE : Theme.PILL, sel ? Theme.CYAN : Theme.EDGE);
        if (m.fav) icon("Favorites", x + 14, y + 23, Theme.TEXT);
        text(m.name, x + 40, y + 23, 16, Theme.TEXT);
        toggle(x + 141, y + 13, m.on);
        click(x, y, 190, 45, () -> m.on = !m.on, () -> { selected = m; binding = false; });
    }

    private void toggle(float x, float y, boolean on) {
        box(x, y, 37, 20, 10, on ? Theme.alpha(Theme.CYAN, 0.85f) : Theme.PILL, on ? 0 : Theme.EDGE);
        box(x + (on ? 20 : 3), y + 3, 14, 14, 7, Theme.TEXT, 0);
    }

    private void drawerPanel(Mods.Mod m) {
        text(m.name + " Settings", 784, 282, 18, Theme.TEXT);
        box(951, 270, 83, 24, 12, m.fav ? Theme.ACTIVE : Theme.PILL, Theme.EDGE);
        icon("Favorites", 959, 282, Theme.TEXT);
        text("Favorite", 978, 282, 13, Theme.TEXT);
        click(951, 270, 83, 24, () -> m.fav = !m.fav);
        box(1069, 270, 77, 24, 12, Theme.PILL, Theme.EDGE);
        centered("✕ Close", 1107, 282, 13, Theme.TEXT);
        click(1069, 270, 77, 24, () -> { selected = null; binding = false; });
        box(784, 310, 362, 1, 0, Theme.EDGE, 0);

        text("Move Module To Tab:", 784, 337, 16, Theme.TEXT);
        dropdown(937, 322, 209, m.tab, List.of("Combat", "Movement", "Render", "World", "Player"), s -> m.tab = s);
        box(784, 363, 362, 1, 0, Theme.EDGE, 0);

        text("Target Mode:", 784, 390, 16, Theme.TEXT);
        segments(377, m.mode, i -> m.mode = i, "Switch", "Multi", "Single");
        text(String.format(Locale.ROOT, "Range: %.1f blocks", m.range), 784, 423, 16, Theme.TEXT);
        slider(423, (m.range - 3) / 4f, f -> m.range = 3 + f * 4);
        text(String.format(Locale.ROOT, "APS / Speed: %.1f", m.aps), 784, 456, 16, Theme.TEXT);
        slider(456, (m.aps - 1) / 19f, f -> m.aps = 1 + f * 19);
        text("Rotations:", 784, 489, 16, Theme.TEXT);
        segments(476, m.rotation, i -> m.rotation = i, "Smooth", "Silent", "Instant");

        row(522, "Target Players", m.players, () -> m.players = !m.players);
        row(555, "Target Monsters", m.monsters, () -> m.monsters = !m.monsters);
        row(588, "Through Walls", m.walls, () -> m.walls = !m.walls);

        box(784, 615, 362, 32, 8, binding ? Theme.ACTIVE : Theme.PILL, Theme.EDGE);
        centered(binding ? "Press a key (Esc clears)" : "Keybind: " + m.keyName, 965, 631, 16, Theme.TEXT);
        click(784, 615, 362, 32, () -> binding = true);
    }

    private void row(float cy, String label, boolean on, Runnable flip) {
        text(label, 784, cy, 16, Theme.TEXT);
        toggle(1109, cy - 10, on);
        click(1109, cy - 10, 37, 20, flip);
    }

    private void segments(float y, int active, Consumer<Integer> pick, String... names) {
        box(941, y, 205, 27, 8, Theme.PILL, Theme.EDGE);
        for (int i = 0; i < names.length; i++) {
            int index = i;
            float x = 943 + i * 67;
            if (i == active) box(x, y + 2, 67, 23, 6, Theme.ACTIVE, 0);
            centered(names[i], x + 33.5f, y + 14, 14, i == active ? Theme.TEXT : Theme.DIM);
            click(x, y, 67, 27, () -> pick.accept(index));
        }
    }

    private void slider(float cy, float f, Consumer<Float> set) {
        box(941, cy - 3, 205, 6, 3, Theme.PILL, Theme.EDGE);
        box(941, cy - 3, 205 * f, 6, 3, Theme.SPECULAR, 0);
        box(933 + 205 * f, cy - 8, 16, 16, 8, Theme.TEXT, 0);
        drag(933, cy - 10, 221, 20, x -> set.accept(Math.clamp((x - 941) / 205f, 0f, 1f)));
    }

    private void dropdown(float x, float y, float w, String label, List<String> options, Consumer<String> pick) {
        box(x, y, w, 31, 8, Theme.PILL, Theme.EDGE);
        text(label, x + 11, y + 16, 16, Theme.TEXT);
        text("▾", x + w - 20, y + 16, 16, Theme.DIM);
        click(x, y, w, 31, () -> popup = new Popup(x, y + 35, w, options, pick));
    }

    private void drawPopup(Popup p) {
        g.nextStratum();
        blockBelow();
        click(0, 0, 1288, 724, () -> popup = null);
        box(p.x, p.y, p.w, p.options.size() * 28 + 8, 8, Theme.POPUP, Theme.EDGE);
        for (int i = 0; i < p.options.size(); i++) {
            String o = p.options.get(i);
            float y = p.y + 4 + i * 28;
            if (mx >= p.x && mx < p.x + p.w && my >= y && my < y + 28) box(p.x + 4, y, p.w - 8, 28, 6, Theme.ACTIVE, 0);
            text(o, p.x + 12, y + 14, 15, Theme.TEXT);
            click(p.x, y, p.w, 28, () -> { p.pick.accept(o); popup = null; });
        }
    }

    private void settingsTab() {
        text("Profile: " + Config.data.name, 142, 290, 18, Theme.TEXT);
        box(142, 320, 220, 38, 19, Theme.PILL, Theme.EDGE);
        centered("Run setup again", 252, 339, 16, Theme.TEXT);
        click(142, 320, 220, 38, () -> minecraft.gui.setScreen(new SetupScreen()));
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (binding && selected != null) {
            selected.keyName = e.key() == InputConstants.KEY_ESCAPE ? "None"
                : InputConstants.getKey(e).getDisplayName().getString();
            binding = false;
            return true;
        }
        if (e.key() == InputConstants.KEY_RSHIFT) { onClose(); return true; }
        return super.keyPressed(e);
    }
}
