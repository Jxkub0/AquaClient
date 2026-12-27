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
        drawer = approach(drawer, selected == null ? 0 : 1);

        orb(230, 260, 230, Theme.orbA());
        orb(1070, 560, 240, Theme.orbB());
        header(80, 58, Config.data.name);
        box(118, 176, 1052, 492, 18, Theme.panel(), Theme.edge());
        tabs();
        box(119, 247, 1050, 1, 0, Theme.edge(), 0);
        box(763, 248, 1, 419, 0, Theme.edge(), 0);
        if (tab.equals("Settings")) settingsTab(); else modules();

        if (drawer < 0.5f) centered("Right-click a module to configure", 966, 458, 15, Theme.faint());
        else if (selected != null) {
            g.pose().pushMatrix();
            g.pose().translate((1 - drawer) * 40, 0);
            drawerPanel(selected);
            g.pose().popMatrix();
        }
        centered("UI Size: " + pretty(Config.data.buttonSize) + "  •  Theme: " + pretty(Config.data.themeMode)
            + "  •  Accent: " + pretty(Config.data.accent) + "  •  Right-Click to Configure",
            644, 696, 15, 0xCCFFFFFF);
        if (popup != null) drawPopup(popup);
    }

    private void tabs() {
        float[] x = {142, 278, 406, 554, 676, 789, 903, 1029};
        float[] w = {124, 116, 135, 109, 100, 101, 113, 117};
        for (int i = 0; i < Mods.TABS.length; i++) {
            String t = Mods.TABS[i];
            boolean on = t.equals(tab);
            float h = 37 * sizeFactor(), y = 212 - h / 2;
            if (on) glow(x[i], y, w[i], h, h / 2, Theme.accent());
            box(x[i], y, w[i], h, h / 2, on ? Theme.active() : Theme.pill(), on ? Theme.specular() : Theme.edge());
            float px = Math.min(16, 16 * (w[i] - 36) / textWidth(t, 16));
            float start = x[i] + (w[i] - textWidth(t, px) - 21) / 2;
            icon(t, start, 212, Theme.text());
            text(t, start + 21, 212, px, Theme.text());
            click(x[i], y, w[i], h, () -> { tab = t; page = 0; selected = null; });
        }
    }

    private void modules() {
        box(142, 267, 395, 37, 8, Theme.pill(), getFocused() == search ? Theme.specular() : Theme.edge());
        String q = search.getValue();
        text(q.isEmpty() ? "Search modules..." : q, 154, 286, 16, q.isEmpty() ? Theme.faint() : Theme.text());
        click(142, 267, 395, 37, () -> setFocused(search));
        dropdown(552, 267, 190, "Addon: " + addon, List.of("All", "Glazed"), s -> addon = s);

        // Placeholder: every module counts as "Glazed", so the filter is visual for now.
        List<Mods.Mod> shown = Mods.ALL.stream()
            .filter(m -> tab.equals("Favorites") ? m.fav : tab.equals("Addons") || m.tab.equals(tab))
            .filter(m -> m.name.toLowerCase(Locale.ROOT).contains(q.toLowerCase(Locale.ROOT)))
            .toList();
        float f = sizeFactor(), pitch = 59 * f;
        int perPage = (int) ((317 + 14 * f) / pitch) * 3;
        int pages = Math.max(1, (shown.size() + perPage - 1) / perPage);
        page = Math.min(page, pages - 1);
        for (int i = 0; i < Math.min(perPage, shown.size() - page * perPage); i++)
            card(shown.get(page * perPage + i), 142 + i % 3 * 205, 323 + i / 3 * pitch);
        if (shown.isEmpty()) centered("No modules here", 442, 420, 16, Theme.faint());
        if (pages > 1) {
            centered("Page " + (page + 1) + "/" + pages + "  ›", 442, 653, 14, Theme.dim());
            click(390, 642, 104, 22, () -> page = (page + 1) % pages);
        }
    }

    private void card(Mods.Mod m, float x, float y) {
        float f = sizeFactor(), h = 45 * f, mid = y + h / 2;
        String lock = Mods.lockedBy(m);
        if (lock != null) {
            box(x, y, 190, h + 8 * f, 10, Theme.alpha(Theme.pill(), 0.35f), Theme.alpha(Theme.edge(), 0.35f));
            icon("Lock", x + 14, mid + 4 * f, Theme.faint());
            text(m.name, x + 40, y + 18 * f, 16, Theme.faint());
            text("Locked by " + lock, x + 40, y + 38 * f, 13, Theme.faint());
            return;
        }
        boolean sel = m == selected;
        if (sel) glow(x, y, 190, h, 10, Theme.accent());
        box(x, y, 190, h, 10, sel ? Theme.active() : Theme.pill(), sel ? Theme.specular() : Theme.edge());
        if (m.fav) icon("Favorites", x + 14, mid, Theme.text());
        float room = 190 - 37 * f - 56;
        text(m.name, x + 40, mid, Math.min(16, 16 * room / textWidth(m.name, 16)), Theme.text());
        toggle(m.name, x + 178 - 37 * f, mid - 10 * f, m.on);
        click(x, y, 190, h, () -> m.on = !m.on, () -> { selected = m; binding = false; });
    }

    private void drawerPanel(Mods.Mod m) {
        text(m.name + " Settings", 784, 282, 18, Theme.text());
        box(951, 270, 83, 24, 12, m.fav ? Theme.active() : Theme.pill(), Theme.edge());
        icon("Favorites", 959, 282, Theme.text());
        text("Favorite", 978, 282, 13, Theme.text());
        click(951, 270, 83, 24, () -> m.fav = !m.fav);
        box(1069, 270, 77, 24, 12, Theme.pill(), Theme.edge());
        centered("✕ Close", 1107, 282, 13, Theme.text());
        click(1069, 270, 77, 24, () -> { selected = null; binding = false; });
        box(784, 310, 362, 1, 0, Theme.edge(), 0);

        text("Move Module To Tab:", 784, 337, 16, Theme.text());
        dropdown(937, 322, 209, m.tab, List.of("Combat", "Movement", "Render", "World", "Player"), s -> m.tab = s);
        box(784, 363, 362, 1, 0, Theme.edge(), 0);

        text("Target Mode:", 784, 390, 16, Theme.text());
        segments(941, 377, 205, m.mode, i -> m.mode = i, "Switch", "Multi", "Single");
        text(String.format(Locale.ROOT, "Range: %.1f blocks", m.range), 784, 423, 16, Theme.text());
        slider(941, 423, 205, (m.range - 3) / 4f, f -> m.range = 3 + f * 4);
        text(String.format(Locale.ROOT, "APS / Speed: %.1f", m.aps), 784, 456, 16, Theme.text());
        slider(941, 456, 205, (m.aps - 1) / 19f, f -> m.aps = 1 + f * 19);
        text("Rotations:", 784, 489, 16, Theme.text());
        segments(941, 474, 205, m.rotation, i -> m.rotation = i, "Smooth", "Silent", "Instant");

        row(522, "Target Players", m.players, () -> m.players = !m.players);
        row(555, "Target Monsters", m.monsters, () -> m.monsters = !m.monsters);
        row(588, "Through Walls", m.walls, () -> m.walls = !m.walls);

        box(784, 615, 362, 32, 8, binding ? Theme.active() : Theme.pill(), Theme.edge());
        centered(binding ? "Press a key (Esc clears)" : "Keybind: " + m.keyName, 965, 631, 16, Theme.text());
        click(784, 615, 362, 32, () -> binding = true);
    }

    private void row(float cy, String label, boolean on, Runnable flip) {
        float f = sizeFactor();
        text(label, 784, cy, 16, Theme.text());
        toggle(label, 1146 - 37 * f, cy - 10 * f, on);
        click(1146 - 37 * f, cy - 10 * f, 37 * f, 20 * f, flip);
    }

    private void dropdown(float x, float y, float w, String label, List<String> options, Consumer<String> pick) {
        box(x, y, w, 31, 8, Theme.pill(), Theme.edge());
        text(label, x + 11, y + 16, 16, Theme.text());
        text("▾", x + w - 20, y + 16, 16, Theme.dim());
        click(x, y, w, 31, () -> popup = new Popup(x, y + 35, w, options, pick));
    }

    private void drawPopup(Popup p) {
        g.nextStratum();
        blockBelow();
        click(0, 0, 1288, 724, () -> popup = null);
        box(p.x, p.y, p.w, p.options.size() * 28 + 8, 8, Theme.popup(), Theme.edge());
        for (int i = 0; i < p.options.size(); i++) {
            String o = p.options.get(i);
            float y = p.y + 4 + i * 28;
            if (mx >= p.x && mx < p.x + p.w && my >= y && my < y + 28) box(p.x + 4, y, p.w - 8, 28, 6, Theme.active(), 0);
            text(o, p.x + 12, y + 14, 15, Theme.text());
            click(p.x, y, p.w, 28, () -> { p.pick.accept(o); popup = null; });
        }
    }

    private void settingsTab() {
        text("Profile: " + Config.data.name, 142, 290, 18, Theme.text());
        text("Glass style: " + pretty(Config.data.glassStyle), 142, 322, 16, Theme.dim());
        button(142, 350, 240, 38 * sizeFactor(), "Re-run Setup Wizard", false,
            () -> minecraft.gui.setScreen(new SetupScreen()));
    }

    private static String pretty(Enum<?> value) {
        String s = value.name().replace('_', ' ').toLowerCase(Locale.ROOT);
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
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
