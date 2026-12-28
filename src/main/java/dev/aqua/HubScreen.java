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
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;
import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.KeybindSetting;
import meteordevelopment.meteorclient.settings.ProvidedStringSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.misc.input.KeyBinds;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

final class HubScreen extends GlassScreen {
    private static final int POPUP_ROWS = 10;
    private static final float TOP = 370, BOTTOM = 612;

    private record Popup(float x, float y, float w, List<String> options, Consumer<String> pick) {}
    private record Row(float height, Consumer<Float> draw) {}

    private String tab = "Combat", addon = "All", group = "All";
    private Module selected;
    private Popup popup;
    private Keybind binding;
    /** Runs once a new key was picked or the old one cleared. */
    private Runnable bound;
    private StringSetting editing;
    private float drawer;
    private int page, pages = 1, scroll, maxScroll, popupScroll;
    private boolean ready;
    private EditBox search, input, addonSearch, profileName, keySearch;
    /** Settings sections: addons, profiles, keybinds, AquaSec. */
    private int section;
    /** The highlight sliding between the tab pills, NaN until first drawn. */
    private float pillX = Float.NaN, pillW;
    /** Fades the page in after a tab or section change. */
    private float fade = 1;
    /** What the drawer shows; outlives selected while it slides out. */
    private Module drawn;
    private final AddonBrowser browser = new AddonBrowser();
    private final ProfilePanel profiles = new ProfilePanel();
    private final KeybindPanel keybinds = new KeybindPanel();
    private final AquaSecPanel aquaSec = new AquaSecPanel();

    HubScreen() { animateOpen(); }

    /** Where the HUD editor returns to. */
    static HubScreen settings() {
        HubScreen hub = new HubScreen();
        hub.tab = "Settings";
        return hub;
    }

    static HubScreen aquaSec() {
        HubScreen hub = settings();
        hub.section = 3;
        return hub;
    }

    @Override
    protected void init() {
        String q = search == null ? "" : search.getValue();
        search = new EditBox(font, 0, 0, 1, 1, Component.literal("Search modules"));
        search.setMaxLength(64);
        search.setValue(q);
        search.setResponder(s -> page = 0);
        addWidget(search);
        String aq = addonSearch == null ? "" : addonSearch.getValue();
        addonSearch = new EditBox(font, 0, 0, 1, 1, Component.literal("Search addons"));
        addonSearch.setMaxLength(64);
        addonSearch.setValue(aq);
        addWidget(addonSearch);
        String pn = profileName == null ? "" : profileName.getValue();
        profileName = new EditBox(font, 0, 0, 1, 1, Component.literal("Profile name"));
        profileName.setMaxLength(ProfileStore.MAX_NAME);
        profileName.setValue(pn);
        addWidget(profileName);
        String kq = keySearch == null ? "" : keySearch.getValue();
        keySearch = new EditBox(font, 0, 0, 1, 1, Component.literal("Search keybinds"));
        keySearch.setMaxLength(64);
        keySearch.setValue(kq);
        addWidget(keySearch);
        input = new EditBox(font, 0, 0, 1, 1, Component.literal("Setting value"));
        input.setMaxLength(256);
        input.setResponder(s -> { if (editing != null) editing.set(s); });
        addWidget(input);
    }

    /** Drops half-finished confirmations, so a later single click cannot complete one. */
    private void leaveSection() {
        browser.leave();
        profiles.leave();
        keybinds.leave();
    }

    private void select(Module m) {
        // Another module slides in again from part way.
        if (m != null && drawn != null && m != drawn) drawer = Math.min(drawer, 0.35f);
        if (m != null) drawn = m;
        selected = m;
        scroll = 0;
        binding = null;
        editing = null;
    }
    @Override
    protected void draw() {
        ready = true;
        drawer = tab.equals("Settings") ? 0 : approach(drawer, selected == null ? 0 : 1);
        fade = approach(fade, 1);
        float open = glass.alpha;

        orb(230, 260, 230, Theme.orbA());
        orb(1070, 560, 240, Theme.orbB());
        header(80, 58, Config.user());
        box(118, 176, 1052, 492, 18, Theme.panel(), Theme.edge());
        tabs();
        box(119, 247, 1050, 1, 0, Theme.edge(), 0);
        if (!tab.equals("Settings")) box(763, 248, 1, 419, 0, Theme.edge(), 0);
        glass.alpha = open * fade;
        if (tab.equals("Settings")) settingsTab();
        else {
            modules();
            if (drawer < 1) {
                glass.alpha = open * (1 - drawer) * (1 - drawer);
                centered("Right-click a module to configure", 966, 458, 15, Theme.faint());
            }
            if (drawer > 0 && drawn != null) {
                glass.alpha = open * drawer;
                g.pose().pushMatrix();
                g.pose().translate((1 - drawer) * 40, 0);
                if (selected != null) drawerPanel(selected);
                else inert(() -> drawerPanel(drawn));
                g.pose().popMatrix();
            }
        }
        glass.alpha = open;
        centered("UI Size: " + pretty(Config.data.buttonSize) + "  •  Theme: " + pretty(Config.data.themeMode)
            + "  •  Accent: " + pretty(Config.data.accent) + "  •  Right-Click to Configure",
            644, 696, 15, 0xCCFFFFFF);
        if (popup != null) drawPopup(popup);
    }

    private void tabs() {
        float[] x = {142, 263, 375, 503, 609, 719, 818, 918, 1027};
        float[] w = {113, 104, 120, 98, 102, 91, 92, 101, 119};
        float h = 37 * sizeFactor(), y = 212 - h / 2;
        for (int i = 0; i < Bridge.TABS.length; i++) {
            boolean on = Bridge.TABS[i].equals(tab);
            float lit = hover("tab/" + i, x[i], y, w[i], h);
            box(x[i], y, w[i], h, h / 2, Theme.blend(Theme.pill(), Theme.active(), on ? 0 : lit * 0.6f), Theme.edge());
            if (!on) continue;
            pillX = Float.isNaN(pillX) ? x[i] : approach(pillX, x[i]);
            pillW = pillW == 0 ? w[i] : approach(pillW, w[i]);
        }
        glow(pillX, y, pillW, h, h / 2, Theme.accent());
        box(pillX, y, pillW, h, h / 2, Theme.active(), Theme.specular());
        for (int i = 0; i < Bridge.TABS.length; i++) {
            String t = Bridge.TABS[i];
            float px = Math.min(16, 16 * (w[i] - 34) / textWidth(t, 16));
            float start = x[i] + (w[i] - textWidth(t, px) - 20) / 2;
            icon(t, start, 212, Theme.text());
            text(t, start + 21, 212, px, Theme.text());
            click(x[i], y, w[i], h, () -> {
                if (!t.equals(tab)) fade = 0;
                tab = t;
                page = 0;
                leaveSection();
                select(null);
                setFocused(null);
            });
        }
    }

    private void modules() {
        boolean visuals = tab.equals(Visuals.TAB);
        float room = visuals ? 235 : 395;
        box(142, 267, room, 37, 8, Theme.pill(), getFocused() == search ? Theme.specular() : Theme.edge());
        String q = search.getValue();
        line(q.isEmpty() ? "Search modules..." : q, 154, 286, 16, q.isEmpty() ? Theme.faint() : Theme.text(), room - 24);
        click(142, 267, room, 37, () -> { editing = null; setFocused(search); });
        if (visuals) {
            segments(389, 272, 148, Config.data.visualSource.ordinal(), i -> {
                select(null);
                page = 0;
                Visuals.use(Config.VisualSource.values()[i]);
                if (!Visuals.groups().contains(group)) group = "All";
            }, "Meteor", "Yart");
            label("Visual Source: " + Visuals.label(Config.data.visualSource), 142, 653, 13, Theme.dim(), 220);
        }
        if (visuals) dropdown(552, 267, 190, group.equals("All") ? "Group: All" : group, Visuals.groups(), v -> { group = v; page = 0; });
        else dropdown(552, 267, 190, "Addon: " + addon, Bridge.addons(), v -> { addon = v; page = 0; });

        List<Module> shown = visuals ? Visuals.find(group, q) : Bridge.find(tab, addon, q);
        float f = sizeFactor(), pitch = 59 * f;
        int perPage = (int) ((317 + 14 * f) / pitch) * 3;
        // AquaSec is no Meteor module, so its card takes the first place by itself.
        int own = AquaSec.listed(tab, addon, q) ? 1 : 0, count = shown.size() + own;
        pages = Math.max(1, (count + perPage - 1) / perPage);
        page = Math.min(page, pages - 1);
        for (int i = 0; i < Math.min(perPage, count - page * perPage); i++) {
            int at = page * perPage + i - own;
            float x = 142 + i % 3 * 205, y = 323 + i / 3 * pitch;
            if (at < 0) secCard(x, y);
            else card(shown.get(at), x, y);
        }
        if (count == 0) centered("No modules here", 442, 420, 16, Theme.faint());
        if (pages > 1) {
            centered("Page " + (page + 1) + "/" + pages + "  ›", 442, 653, 14, Theme.dim());
            click(390, 642, 104, 22, () -> page = (page + 1) % pages);
        }
    }

    private void card(Module m, float x, float y) {
        float f = sizeFactor(), h = 45 * f, mid = y + h / 2;
        Module blocker = Conflicts.blocker(m);
        if (blocker != null) {
            box(x, y, 190, h + 8 * f, 10, Theme.alpha(Theme.pill(), 0.35f), Theme.alpha(Theme.edge(), 0.35f));
            icon("Lock", x + 14, mid + 4 * f, Theme.faint());
            line(m.title, x + 40, y + 18 * f, 16, Theme.faint(), 142);
            line("Locked by " + blocker.title, x + 40, y + 38 * f, 13, Theme.faint(), 142);
            badge(m, x, y, 0.5f);
            click(x, y, 190, h + 8 * f, () -> Conflicts.deny(m),
                () -> select(m));
            return;
        }
        boolean on = m.isActive(), sel = m == selected;
        float lit = eased("card/" + m.name, on || sel ? 1 : 0), over = hover("card/" + m.name, x, y, 190, h);
        if (lit > 0) glow(x, y, 190, h, 10, Theme.alpha(Theme.accent(), lit));
        box(x, y, 190, h, 10, Theme.blend(Theme.pill(), Theme.active(), Math.max(lit, over * 0.6f)),
            Theme.blend(Theme.edge(), Theme.specular(), Math.max(lit, over * 0.5f)));
        boolean fav = Config.data.favorites.contains(m.name);
        if (fav) icon("Favorites", x + 14, mid, Theme.text());
        float left = fav ? 40 : 14;
        float room = 178 - 37 * f - left - 6;
        if (tab.equals(Visuals.TAB)) {
            line(m.title, x + left, mid - 8 * f, 16, Theme.text(), room);
            line(Visuals.caption(m), x + left, mid + 10 * f, 12, Theme.dim(), room);
        } else line(m.title, x + left, mid, 16, Theme.text(), room);
        toggle(m.name, x + 178 - 37 * f, mid - 10 * f, on);
        badge(m, x, y, 1);
        click(x, y, 190, h, () -> { if (!Conflicts.deny(m)) m.toggle(); }, () -> select(m));
    }

    /** M or Y on the card's top edge: Meteor or Yart. */
    private void badge(Module m, float x, float y, float strength) {
        String letter = Visuals.badge(m);
        if (letter == null) return;
        int tint = Theme.accent(letter.equals("Y") ? Config.Accent.VIOLET : Config.Accent.CYAN);
        box(x + 164, y - 6, 16, 13, 6.5f, Theme.alpha(Theme.popup(), 0.85f * strength), Theme.alpha(tint, 0.7f * strength));
        centered(letter, x + 172, y + 0.5f, 9, Theme.alpha(Theme.text(), 0.9f * strength));
    }

    /** Left click switches Spoof as Vanilla, right click opens all of AquaSec. */
    private void secCard(float x, float y) {
        float f = sizeFactor(), h = 45 * f, mid = y + h / 2;
        boolean on = AquaSec.on(AquaSec.MAIN);
        float lit = eased("card/aquasec", on ? 1 : 0), over = hover("card/aquasec", x, y, 190, h);
        if (lit > 0) glow(x, y, 190, h, 10, Theme.alpha(Theme.accent(), lit));
        box(x, y, 190, h, 10, Theme.blend(Theme.pill(), Theme.active(), Math.max(lit, over * 0.6f)),
            Theme.blend(Theme.edge(), Theme.specular(), Math.max(lit, over * 0.5f)));
        line("AquaSec", x + 14, mid - 8 * f, 16, Theme.text(), 158 - 37 * f);
        line("Spoof as Vanilla", x + 14, mid + 10 * f, 12, Theme.dim(), 158 - 37 * f);
        toggle("aquasec", x + 178 - 37 * f, mid - 10 * f, on);
        click(x, y, 190, h, AquaSec::toggleMain, () -> {
            fade = 0;
            tab = "Settings";
            section = 3;
            select(null);
            setFocused(null);
        });
    }

    private void drawerPanel(Module m) {
        line(m.title, 784, 282, 18, Theme.text(), 155);
        boolean fav = Config.data.favorites.contains(m.name);
        box(951, 270, 83, 24, 12, fav ? Theme.active() : Theme.pill(), fav ? Theme.specular() : Theme.edge());
        icon("Favorites", 959, 282, Theme.text());
        label("Favorite", 978, 282, 13, Theme.text(), 50);
        click(951, 270, 83, 24, () -> {
            if (!Config.data.favorites.remove(m.name)) Config.data.favorites.add(m.name);
            Config.save();
        });
        box(1069, 270, 77, 24, 12, Theme.pill(), Theme.edge());
        fitted("× Close", 1107, 282, 13, Theme.text(), 65);
        click(1069, 270, 77, 24, () -> select(null));
        box(784, 310, 362, 1, 0, Theme.edge(), 0);

        label("Move Module To Tab:", 784, 337, 16, Theme.text(), 146);
        dropdown(937, 322, 209, Config.data.tabOverrides.getOrDefault(m.name, "Default"), Bridge.MOVABLE, v -> {
            if (v.equals("Default")) Config.data.tabOverrides.remove(m.name);
            else Config.data.tabOverrides.put(m.name, v);
            Config.save();
        });
        box(784, 363, 362, 1, 0, Theme.edge(), 0);
        settingRows(m);
        keyButton(784, 620, 362, "Keybind: ", m.keybind, null);
    }

    private void settingRows(Module m) {
        List<Row> rows = new ArrayList<>();
        rows.add(new Row(26, cy -> line(text(m.description), 784, cy, 13, Theme.dim(), 362)));
        for (SettingGroup group : m.settings) {
            List<Row> visible = new ArrayList<>();
            for (Setting<?> s : group) if (s.isVisible()) add(visible, s);
            if (visible.isEmpty()) continue;
            rows.add(new Row(28, cy -> line(text(group.name), 784, cy, 14, Theme.dim(), 362)));
            rows.addAll(visible);
        }
        rows.add(new Row(36, cy -> button(784, cy - 15, 362, 30, "All settings in Meteor editor", false,
            () -> minecraft.gui.setScreen(GuiThemes.get().moduleScreen(m)))));

        // Scroll by whole rows; stop once the last row is visible.
        float tail = 0;
        maxScroll = rows.size() - 1;
        while (maxScroll > 0 && tail + rows.get(maxScroll).height + rows.get(maxScroll - 1).height <= BOTTOM - TOP)
            tail += rows.get(maxScroll--).height;
        scroll = Math.clamp(scroll, 0, maxScroll);
        float y = TOP;
        for (int i = scroll; i < rows.size() && y + rows.get(i).height <= BOTTOM; i++) {
            rows.get(i).draw.accept(y + rows.get(i).height / 2);
            y += rows.get(i).height;
        }
        if (maxScroll > 0) box(1155, TOP + (BOTTOM - TOP - 40) * scroll / maxScroll, 4, 40, 2, Theme.active(), Theme.edge());
    }

    private void label(Setting<?> s, String value, float cy) {
        line(value == null ? s.title : s.title + ": " + value, 784, cy, 15, Theme.text(), 148);
    }

    /** Addon modules may leave a name or a value null. */
    private static String text(String s) { return s == null ? "" : s; }

    private void add(List<Row> rows, Setting<?> setting) {
        if (setting instanceof BoolSetting s) {
            rows.add(new Row(33, cy -> {
                float f = sizeFactor();
                label(s, null, cy);
                toggle(s.module.name + "/" + s.name, 1146 - 37 * f, cy - 10 * f, s.get());
                click(1146 - 37 * f, cy - 10 * f, 37 * f, 20 * f, () -> s.set(!s.get()));
            }));
        } else if (setting instanceof IntSetting s) {
            rows.add(number(s, String.valueOf(s.get()), s.get(), s.sliderMin, s.sliderMax, s.noSlider,
                v -> { int n = (int) Math.round(v); if (n != s.get()) s.set(n); }, 1));
        } else if (setting instanceof DoubleSetting s) {
            double unit = Math.pow(10, s.decimalPlaces);
            rows.add(number(s, String.format(Locale.ROOT, "%." + Math.max(0, s.decimalPlaces) + "f", s.get()),
                s.get(), s.sliderMin, s.sliderMax, s.noSlider,
                v -> { double n = Math.round(v * unit) / unit; if (n != s.get()) s.set(n); }, 1 / unit));
        } else if (setting instanceof EnumSetting<?> s) {
            List<String> names = new ArrayList<>();
            s.getSuggestions().forEach(names::add);
            rows.add(choice(s, String.valueOf(s.get()), names, s::parse));
        } else if (setting instanceof ProvidedStringSetting s) {
            String[] names = s.supplier.get();
            rows.add(choice(s, text(s.get()), names == null ? List.of()
                : Arrays.stream(names).filter(Objects::nonNull).toList(), s::set));
        } else if (setting instanceof StringSetting s) {
            rows.add(new Row(33, cy -> {
                label(s, null, cy);
                box(941, cy - 14, 205, 28, 8, Theme.pill(), editing == s ? Theme.specular() : Theme.edge());
                line(text(s.get()) + (editing == s ? "|" : ""), 950, cy, 14, Theme.text(), 188);
                click(941, cy - 14, 205, 28, () -> {
                    editing = null;
                    input.setValue(text(s.get()));
                    editing = s;
                    setFocused(input);
                });
            }));
        } else if (setting instanceof KeybindSetting s) {
            rows.add(new Row(33, cy -> {
                label(s, null, cy);
                keyButton(941, cy - 14, 205, "", s.get(), s);
            }));
        } else if (setting instanceof ColorSetting s) {
            String[] channels = {"Red", "Green", "Blue", "Alpha"};
            for (int i = 0; i < channels.length; i++) {
                int channel = i;
                rows.add(new Row(29, cy -> channel(s, channels[channel], channel, cy)));
            }
        } else {
            // Lists, blocks, items and the like are edited in Meteor's own screen (button below).
            rows.add(new Row(29, cy -> {
                label(setting, null, cy);
                text("Edit in Meteor ↓", 941, cy, 13, Theme.faint());
            }));
        }
    }

    private Row number(Setting<?> s, String shown, double value, double min, double max, boolean noSlider,
                       Consumer<Double> set, double step) {
        return new Row(33, cy -> {
            label(s, shown, cy);
            if (noSlider || max <= min) {
                button(941, cy - 13, 60, 26, "−", false, () -> set.accept(value - step));
                button(1086, cy - 13, 60, 26, "+", false, () -> set.accept(value + step));
            } else {
                float at = (float) Math.clamp((value - min) / (max - min), 0, 1);
                slider(941, cy, 205, at, f -> set.accept(min + f * (max - min)));
            }
        });
    }

    private Row choice(Setting<?> s, String value, List<String> options, Consumer<String> pick) {
        return new Row(33, cy -> {
            label(s, null, cy);
            dropdown(941, cy - 15, 205, value, options, pick);
        });
    }

    private void channel(ColorSetting s, String name, int channel, float cy) {
        SettingColor color = s.get();
        int[] values = {color.r, color.g, color.b, color.a};
        line(s.title + " " + name + ": " + values[channel], 784, cy, 14, Theme.text(), 148);
        slider(941, cy, 205, values[channel] / 255f, f -> {
            SettingColor next = new SettingColor(s.get());
            int v = Math.round(f * 255);
            switch (channel) {
                case 0 -> next.r = v;
                case 1 -> next.g = v;
                case 2 -> next.b = v;
                default -> next.a = v;
            }
            s.set(next);
        });
    }

    private void keyButton(float x, float y, float w, String prefix, Keybind bind, Setting<?> owner) {
        boolean waiting = binding == bind;
        box(x, y, w, 28, 8, waiting ? Theme.active() : Theme.pill(), waiting ? Theme.specular() : Theme.edge());
        fitted(waiting ? "Press a key (Esc cancels, Del clears)" : prefix + (bind.isSet() ? bind.toString() : "None"),
            x + w / 2, y + 14, 14, Theme.text(), w - 12);
        click(x, y, w, 28, () -> {
            bind(bind, owner == null ? null : owner::onChanged);
        });
    }

    /** The next key press goes to this keybind; then runs, unless it is null or the user cancels. */
    void bind(Keybind bind, Runnable then) {
        editing = null;
        setFocused(null);
        binding = bind;
        bound = then;
    }

    boolean isBinding(Keybind bind) { return binding == bind; }

    @Override
    protected boolean typing() { return binding != null || super.typing(); }

    void show(Screen screen) { minecraft.gui.setScreen(screen); }

    private void dropdown(float x, float y, float w, String label, List<String> options, Consumer<String> pick) {
        box(x, y, w, 30, 8, Theme.pill(), Theme.edge());
        line(label, x + 11, y + 15, 15, Theme.text(), w - 34);
        centered("▼", x + w - 14, y + 15, 10, Theme.dim());
        click(x, y, w, 30, () -> {
            popupScroll = 0;
            popup = new Popup(x, y + 34, w, options, pick);
        });
    }

    private void drawPopup(Popup p) {
        g.nextStratum();
        blockBelow();
        click(0, 0, 1288, 724, () -> popup = null);
        int count = Math.min(POPUP_ROWS, p.options.size());
        popupScroll = Math.clamp(popupScroll, 0, p.options.size() - count);
        float height = count * 28 + 8, top = Math.min(p.y, 716 - height);
        box(p.x, top, p.w, height, 8, Theme.popup(), Theme.edge());
        for (int i = 0; i < count; i++) {
            String o = p.options.get(popupScroll + i);
            float y = top + 4 + i * 28;
            if (hovered(p.x, y, p.w, 28)) box(p.x + 4, y, p.w - 8, 28, 6, Theme.active(), 0);
            line(o, p.x + 12, y + 14, 15, Theme.text(), p.w - 24);
            click(p.x, y, p.w, 28, () -> { p.pick.accept(o); popup = null; });
        }
    }

    private void settingsTab() {
        float f = sizeFactor();
        segments(142, 272 - 13.5f * f, 452, section, i -> {
            if (i != section) fade = 0;
            section = i;
            leaveSection();
            setFocused(null);
        }, "MeteorAddons", "Config Profiles", "Keybinds", "AquaSec");
        label("Notifications", 610, 272, 15, Theme.text(), 124 - 37 * f);
        toggle("notifications", 742 - 37 * f, 272 - 10 * f, Config.data.notifications);
        click(606, 256, 136, 32, () -> {
            Config.data.notifications = !Config.data.notifications;
            if (!Config.data.notifications) Toasts.clear();
            Config.save();
        });
        button(756, 256, 156, 32, "Edit HUD", false, () -> minecraft.gui.setScreen(new HudEditorScreen()));
        button(926, 256, 220, 32, "Re-run Setup Wizard", false, () -> minecraft.gui.setScreen(new SetupScreen()));
        if (section == 3) {
            aquaSec.draw(this);
            return;
        }
        EditBox field = section == 0 ? addonSearch : section == 1 ? profileName : keySearch;
        boolean focused = getFocused() == field;
        if (section == 0) browser.draw(this, field, focused);
        else if (section == 1) profiles.draw(this, field, focused);
        else keybinds.draw(this, field, focused);
        click(142, 300, 600, 36, () -> setFocused(field));
    }

    private static String pretty(Enum<?> value) {
        String s = value.name().replace('_', ' ').toLowerCase(Locale.ROOT);
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        int step = vertical > 0 ? -1 : vertical < 0 ? 1 : 0;
        if (popup != null) popupScroll += step;
        else if (tab.equals("Settings")) {
            if (section == 0) browser.scroll(step);
            else if (section == 1) profiles.scroll(step);
            else if (section == 2) keybinds.scroll(step);
        }
        else if (mx > 763 && selected != null) scroll = Math.clamp(scroll + step, 0, maxScroll);
        else page = Math.clamp(page + step, 0, pages - 1);
        return true;
    }

    /** Escape and the menu key fade the menu out before the game takes over again. */
    @Override
    public void onClose() { animateClose(); }

    @Override
    protected void finishClose() { super.onClose(); }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
        // Clicking anywhere else gives up on a pending rebind or text entry; the control under the mouse
        // then starts its own.
        binding = null;
        editing = null;
        setFocused(null);
        return super.mouseClicked(e, doubled);
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (closing()) return true;
        if (binding != null) {
            Keybind target = binding;
            binding = null;
            if (e.key() == InputConstants.KEY_ESCAPE) return true;
            if (e.key() == InputConstants.KEY_BACKSPACE || e.key() == InputConstants.KEY_DELETE) target.reset();
            else if (target.canBindTo(true, e.key(), 0)) target.set(true, e.key(), 0);
            if (bound != null) bound.run();
            return true;
        }
        if (editing != null && (e.key() == InputConstants.KEY_RETURN || e.key() == InputConstants.KEY_ESCAPE)) {
            editing = null;
            setFocused(null);
            return true;
        }
        if (getFocused() instanceof EditBox) {
            // The menu key may be a letter, and Right Shift types capitals: neither may close the menu here.
            if (getFocused() == profileName && e.key() == InputConstants.KEY_RETURN) { profiles.save(profileName); return true; }
            return super.keyPressed(e);
        }
        // Meteor opens us on key press and the same event then reaches this screen: wait for a frame.
        if (ready && KeyBinds.OPEN_GUI.matches(e)) { onClose(); return true; }
        return super.keyPressed(e);
    }
}
