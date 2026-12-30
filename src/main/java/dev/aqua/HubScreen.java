/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.mojang.blaze3d.platform.InputConstants;
import dev.aqua.Config.Zone;
import dev.aqua.Config.Zones;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;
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
import meteordevelopment.meteorclient.systems.modules.Modules;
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
    static final String[] SECTIONS = {"Layout", "Theme", "General", "Addons", "Profiles", "Keybinds", "AquaSec", "Panic & Stream", "Share & Backup", "Glass UI"};
    private static final int LAYOUT = 0, THEME = 1, GENERAL = 2, ADDONS = 3, PROFILES = 4, KEYBINDS = 5, AQUASEC = 6, PRIVACY = 7, SHARE = 8, GLASS = 9;
    /** The settings pages are laid out for this part of the canvas and moved to wherever there is room. */
    private static final Zone PAGE = new Zone(142, 258, 1004, 406);

    /** x, y and w are on the whole canvas. */
    private record Popup(float x, float y, float w, List<String> options, Consumer<String> pick) {}
    private record Row(float height, Consumer<Float> draw) {}

    private String tab = "Combat", addon = "All", group = "All";
    private Module selected;
    private Popup popup;
    private Dialog dialog;
    private Keybind binding;
    /** Runs once a new key was picked or the old one cleared. */
    private Runnable bound;
    private StringSetting editing;
    private float drawer;
    private int page, pages = 1, scroll, maxScroll, popupScroll;
    private boolean ready, sounded;
    private EditBox search, input, addonSearch, profileName, keySearch;
    EditBox fileName, discordId, hexA, hexB, panicServers, staffNames, serverList;
    private EditBox note;
    private int section;
    /** The highlight sliding between the tab pills, NaN until first drawn. */
    private float pillX = Float.NaN, pillY, pillW;
    /** Fades the page in after a tab or section change. */
    private float fade = 1;
    /** What the drawer shows; outlives selected while it slides out. */
    private Module drawn;
    /** The arrangement this frame is drawn with, and the room the drawer's rows have. */
    private Zones z = Layouts.zones();
    private float dl, dr, dt, db;
    /** What the mouse is on, if there is more to say about it. */
    private String hint;
    /** The list as it was found last: looking through every module takes longer than drawing them. */
    private List<Module> found = List.of();
    /** What it was looked for with. */
    private String foundFor = "", foundTab = "", foundIn = "";
    private long foundAt = -1;
    private int foundHow;
    /** The rows of the drawer as they were put together last, and for what. */
    private List<Row> rows = List.of();
    private Module rowsOf;
    private long rowsAt;
    private float rowsWide;
    /** The module whose note is being typed. */
    private Module noting;
    /** The tab that asks whether everything in it shall go off. */
    private boolean allOff;
    private Screen back;
    /** Set while the UI scale slider is held: resizing the menu under the mouse would make it jump. */
    float pendingScale = Float.NaN;
    private LayoutDesigner designer;
    private final AddonBrowser browser = new AddonBrowser();
    private final ProfilePanel profiles = new ProfilePanel();
    private final KeybindPanel keybinds = new KeybindPanel();
    private final AquaSecPanel aquaSec = new AquaSecPanel();
    private final SharePanel share = new SharePanel();

    HubScreen() { animateOpen(); }

    /** Where the HUD editor returns to. */
    static HubScreen settings() {
        HubScreen hub = new HubScreen();
        hub.tab = "Settings";
        hub.section = GENERAL;
        return hub;
    }

    /** Closing leads back there. */
    HubScreen from(Screen back) {
        this.back = back;
        return this;
    }

    /** One page of the settings; closing it leads back there. */
    static HubScreen page(int section, Screen back) {
        HubScreen hub = settings().from(back);
        hub.section = section;
        return hub;
    }

    static HubScreen addons(Screen back) { return page(ADDONS, back); }

    static HubScreen addon(AddonStore.Addon a, Screen back) {
        HubScreen hub = addons(back);
        hub.browser.show(a);
        return hub;
    }

    @Override boolean searchable() { return designer == null && binding == null; }

    @Override void release() { browser.release(); }

    static HubScreen aquaSec() {
        HubScreen hub = settings();
        hub.section = AQUASEC;
        return hub;
    }

    /** The settings of one module; closing them leads back to where they were opened. */
    static HubScreen of(Module m, Screen back) {
        HubScreen hub = new HubScreen();
        hub.tab = Bridge.tabOf(m);
        if (hub.tab.equals(Visuals.TAB)) Config.data.visualSource = m instanceof dev.aqua.n55.Nova ? Config.VisualSource.YART : Config.VisualSource.METEOR;
        hub.select(m);
        hub.back = back;
        return hub;
    }

    @Override
    protected void init() {
        AddonUpdates.lazily();
        search = input(search, "Search modules", 64);
        search.setResponder(s -> page = 0);
        addonSearch = input(addonSearch, "Search addons", 64);
        profileName = input(profileName, "Profile name", ProfileStore.MAX_NAME);
        keySearch = input(keySearch, "Search keybinds", 64);
        fileName = input(fileName, "File name", ProfileStore.MAX_NAME);
        boolean first = discordId == null;
        discordId = input(discordId, "Discord application ID", 24);
        hexA = input(hexA, "Primary color", 7);
        hexB = input(hexB, "Secondary color", 7);
        panicServers = input(panicServers, "Servers", 512);
        staffNames = input(staffNames, "Staff names", 512);
        if (first) {
            discordId.setValue(Visuals.own(DiscordPresence.class).own());
            panicServers.setValue(Config.data.panicServers);
            staffNames.setValue(Config.data.staffNames);
        }
        panicServers.setResponder(s -> Config.data.panicServers = s);
        staffNames.setResponder(s -> Config.data.staffNames = s);
        serverList = input(serverList, "Servers of this profile", 512);
        note = input(note, "Note", 120);
        ThemePanel.listen(hexA, true);
        ThemePanel.listen(hexB, false);
        note.setResponder(this::noted);
        input = input(null, "Setting value", 256);
        input.setResponder(s -> { if (editing != null) editing.set(s); });
        if (!sounded) UiSounds.open();
        sounded = true;
    }

    /** As large as asked for, but never past the edges of the window. Small print grows until it can be read. */
    @Override
    protected float zoom() {
        Zones z = Layouts.zones();
        float ex = 1, ey = 1;
        for (Zone sheet : Layouts.sheets(z)) {
            ex = Math.max(ex, Math.max(644 - sheet.x, sheet.x + sheet.w - 644));
            ey = Math.max(ey, Math.max(362 - sheet.y, sheet.y + sheet.h - 362));
        }
        ex = Math.max(ex, Math.max(644 - z.tools.x, z.tools.x + z.tools.w - 644));
        ey = Math.max(ey, Math.max(362 - z.header.y, z.tools.y + z.tools.h - 362));
        float base = Math.min(width / 1288f, height / 724f), fit = Math.min(width / 2f / (ex + 6), height / 2f / (ey + 6)) / base;
        float zoom = Config.data.uiScale;
        if (Layouts.current() == Config.Layout.COMPACT) {
            float pixels = base * minecraft.getWindow().getGuiScale();
            zoom *= Math.max(1, 1.3f / pixels);
        }
        return Math.min(zoom, Math.max(1, fit));
    }

    /** Drops half-finished confirmations, so a later single click cannot complete one. */
    private void leaveSection() {
        browser.leave();
        profiles.leave();
        keybinds.leave();
        share.leave();
    }

    private void select(Module m) {
        // Another module slides in again from part way.
        if (m != null && drawn != null && m != drawn) drawer = Math.min(drawer, 0.35f);
        if (m != null) drawn = m;
        selected = m;
        scroll = 0;
        binding = null;
        editing = null;
        noting = null;
        allOff = false;
        rowsOf = null;
    }

    void ask(Dialog next) {
        dialog = next;
        popup = null;
        binding = null;
        setFocused(next.field(this));
    }

    void closeDialog() {
        dialog = null;
        setFocused(null);
    }

    void design() {
        select(null);
        setFocused(null);
        tab = "Combat";
        designer = new LayoutDesigner(this);
    }

    void designed() {
        designer = null;
        Layouts.designing = false;
        tab = "Settings";
        section = LAYOUT;
        Config.save();
    }

    @Override
    public void removed() {
        Layouts.designing = false;
        Theme.preview = null;
        if (!QuickSearch.covers(this)) release();
        super.removed();
    }

    @Override
    protected void draw() {
        ready = true;
        Theme.preview = null;
        if (designer == null) menu();
        else {
            inert(this::menu);
            designer.draw();
        }
        if (popup != null) drawPopup(popup);
        if (dialog != null) {
            g.nextStratum();
            blockBelow();
            click(viewX(), viewY(), viewWidth(), viewHeight(), () -> {});
            box(viewX(), viewY(), viewWidth(), viewHeight(), 0, 0x50000000, 0);
            dialog.draw(this);
        }
    }

    /** Beside the header, wherever that is in this layout. */
    private void hubButton(float right) {
        Zone head = z.header;
        float w = 118, h = Math.clamp(head.h * 0.42f, 24, 32), y = head.y + (head.h - h) / 2, x = right - w;
        if (!free(x, y, w, h)) x = head.x + head.w + 8;
        if (!free(x, y, w, h)) x = head.x - w - 8;
        // A custom layout may have no room around it.
        if (!free(x, y, w, h)) x = head.x + head.w - w;
        if (Edition.hub()) {
            box(x, y, w, h, h / 2, Theme.blend(Theme.panel(), Theme.active(), hover("tab", "hub", x, y, w, h)), Theme.specular());
            icon("Addons", x + 15, y + h / 2, Theme.text());
            line(MenuText.HUB_NAME.show(), x + 36, y + h / 2, 15, Theme.text(), w - 42);
            click(x, y, w, h, () -> minecraft.gui.setScreen(new ModHubScreen(this)));
        }
        float left = Edition.hub() ? x - h - 8 : x + w - h;
        if (!free(left, y, h, h)) return;
        box(left, y, h, h, h / 2, Theme.blend(Theme.panel(), Theme.active(), hover("tab", "gallery", left, y, h, h)), Theme.specular());
        icon("Gallery", left + h / 2 - 7, y + h / 2, Theme.text());
        click(left, y, h, h, () -> minecraft.gui.setScreen(new GalleryScreen(this, false)));
    }

    private boolean free(float x, float y, float w, float h) {
        return x >= viewX() + 4 && x + w <= viewX() + viewWidth() - 4 && !over(z.header, x, y, w, h) && !over(z.tools, x, y, w, h) && !over(z.nav, x, y, w, h)
            && !over(z.grid, x, y, w, h) && (z.drawerMode != Config.Drawer.DOCKED || !over(z.drawer, x, y, w, h));
    }

    private static boolean over(Zone o, float x, float y, float w, float h) { return x < o.x + o.w && o.x < x + w && y < o.y + o.h && o.y < y + h; }

    private boolean settingsOpen() { return tab.equals("Settings"); }

    private void menu() {
        z = Layouts.zones();
        hint = null;
        drawer = settingsOpen() ? 0 : approach(drawer, selected == null ? 0 : 1);
        fade = approach(fade, 1);
        float open = glass.alpha;

        List<Zone> sheets = Layouts.sheets(z);
        float left = 1288, right = 0, top = 724, bottom = 0;
        for (Zone s : sheets) {
            left = Math.min(left, s.x);
            right = Math.max(right, s.x + s.w);
            top = Math.min(top, s.y);
            bottom = Math.max(bottom, s.y + s.h);
        }
        float glow = Math.min(240, (bottom - top) * 0.47f);
        orb(left + (right - left) * 0.107f, top + (bottom - top) * 0.17f, glow, Theme.orbA());
        orb(left + (right - left) * 0.905f, top + (bottom - top) * 0.78f, glow, Theme.orbB());
        float px = Math.min(z.header.h * 0.69f, z.header.w * 0.17f);
        brand(z.header.x + z.header.w / 2, z.header.y + z.header.h * 0.48f, px, MenuText.GUI_TITLE.show(), MenuText.GUI_LINE.show());
        hubButton(right);
        for (Zone s : sheets) box(s.x, s.y, s.w, s.h, 18, Theme.panel(), Theme.edge());
        if (!z.sidebar && !Layouts.dense(z)) box(sheets.getFirst().x + 1, z.nav.y + z.nav.h + 16.5f, sheets.getFirst().w - 2, 1, 0, Theme.edge(), 0);
        tools();
        tabs();
        glass.alpha = open * fade;
        if (settingsOpen()) settingsTab();
        else modulesTab(open);
        glass.alpha = open;
        float foot = Math.max(bottom, z.tools.y + z.tools.h) + 22;
        if (foot < 716 && designer == null) fitted(MenuText.GUI_FOOTER.show(), 644, foot, 14, 0xCCFFFFFF, 1240);
    }

    static String theme() {
        for (Theme.Preset p : Theme.Preset.values()) if (p.chosen()) return p.label;
        return pretty(Config.data.themeMode) + ", " + pretty(Config.data.accent);
    }

    // ---- search, filters and switches ----
    private void tools() {
        Zone t = z.tools;
        float h = t.h, gap = 8, x = t.x + t.w, y = t.y, px = Math.min(14, h * 0.5f);
        boolean tight = t.w < 860;
        if (Edition.full() && !Config.data.hideSourceSwitch) {
            float w = tight ? 108 : 132;
            x -= w;
            strip(x, y, w, h, yart() ? 1 : 0, i -> visuals(Config.VisualSource.values()[i]), "Meteor", "Yart");
            x -= gap;
        }
        float w = tight ? 116 : 160;
        x -= w;
        String profile = Config.data.lastProfile;
        dropdown(x, y, w, h, px, profile.isEmpty() ? "Profile" : profile, () -> ProfileStore.profiles.stream().filter(p -> p.active() >= 0)
            .map(ProfileStore.Profile::name).toList(), ProfileStore::load);
        x -= gap;
        w = tight ? h + 6 : 82;
        x -= w;
        chip(x, y, w, h, "On", tight ? "" : "Active", Config.data.activeOnly, "Hide disabled modules", () -> Config.data.activeOnly = !Config.data.activeOnly);
        x -= gap;
        w = tight ? h + 6 : 92;
        x -= w;
        chip(x, y, w, h, "Favorites", tight ? "" : "Starred", Config.data.starredOnly, "Only starred modules", () -> Config.data.starredOnly = !Config.data.starredOnly);
        x -= gap;
        w = tight ? 84 : 104;
        x -= w;
        strip(x, y, w, h, Config.data.searchEverywhere ? 1 : 0, i -> {
            Config.data.searchEverywhere = i == 1;
            page = 0;
        }, "Tab", "All");
        x -= gap;
        w = Math.max(60, x - t.x);
        boolean focused = getFocused() == search;
        String q = search.getValue();
        box(t.x, y, w, h, 8, Theme.pill(), focused ? Theme.specular() : Theme.edge());
        icon("Search", t.x + 10, y + h / 2, focused ? Theme.text() : Theme.dim());
        line(q.isEmpty() && !focused ? Config.data.searchEverywhere ? "Search everything..." : "Search modules..."
            : focused && System.currentTimeMillis() / 500 % 2 == 0 ? q + "|" : q, t.x + 30, y + h / 2, px + 1, q.isEmpty() && !focused ? Theme.faint() : Theme.text(), w - 56);
        click(t.x, y, w, h, () -> {
            if (settingsOpen()) go("Combat");
            editing = null;
            setFocused(search);
        });
        if (q.isEmpty()) return;
        centered("×", t.x + w - 14, y + h / 2, 15, Theme.dim());
        click(t.x + w - 28, y, 28, h, () -> search.setValue(""));
    }

    private void strip(float x, float y, float w, float h, int active, java.util.function.IntConsumer pick, String... names) {
        float each = (w - 4) / names.length;
        float at = eased("strip", names[0], active);
        box(x, y, w, h, 8, Theme.pill(), Theme.edge());
        box(x + 2 + at * each, y + 2, each, h - 4, 6, Theme.active(), Theme.edge());
        for (int i = 0; i < names.length; i++) {
            int index = i;
            fitted(names[i], x + 2 + (i + 0.5f) * each, y + h / 2, Math.min(14, h * 0.5f), i == active ? Theme.text() : Theme.dim(), each - 8);
            click(x + 2 + i * each, y, each, h, () -> pick.accept(index));
        }
    }

    private void chip(float x, float y, float w, float h, String icon, String label, boolean on, String about, Runnable flip) {
        float lit = eased("chip", icon, on ? 1 : 0), over = hover("chip", icon, x, y, w, h);
        if (lit > 0) glow(x, y, w, h, h / 2, Theme.alpha(Theme.accent(), lit));
        box(x, y, w, h, h / 2, Theme.blend(Theme.pill(), Theme.active(), Math.max(lit, over * 0.6f)), Theme.blend(Theme.edge(), Theme.specular(), lit));
        int ink = on ? Theme.text() : Theme.dim();
        if (label.isEmpty()) icon(icon, x + w / 2 - 6.5f, y + h / 2, ink);
        else {
            icon(icon, x + 11, y + h / 2, ink);
            line(label, x + 30, y + h / 2, 14, ink, w - 36);
        }
        if (hovered(x, y, w, h)) hint = about;
        click(x, y, w, h, () -> {
            flip.run();
            page = 0;
        });
    }

    // ---- tabs ----
    private static final float[] TAB_X = {0, 121, 233, 361, 467, 577, 676, 776, 885}, TAB_W = {113, 104, 120, 98, 102, 91, 92, 101, 119};

    private void tabs() {
        Zone n = z.nav;
        int count = Bridge.TABS.length;
        float k = n.w / 1004, each = n.h / count, f = sizeFactor();
        float h = z.sidebar ? Math.min(each - 6, 46) : Math.min(n.h + 5, n.h * f);
        boolean icons = z.sidebar || k > 0.8f;
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < count; i++) {
                String t = Bridge.TABS[i];
                float x = z.sidebar ? n.x : n.x + TAB_X[i] * k, w = z.sidebar ? n.w : TAB_W[i] * k;
                float y = z.sidebar ? n.y + i * each + (each - h) / 2 : n.y + (n.h - h) / 2;
                boolean on = t.equals(tab);
                if (pass == 0) {
                    float lit = hover("tab", t, x, y, w, h);
                    box(x, y, w, h, h / 2, Theme.blend(Theme.pill(), Theme.active(), on ? 0 : lit * 0.6f), Theme.edge());
                    if (!on) continue;
                    boolean first = Float.isNaN(pillX);
                    pillX = first ? x : approach(pillX, x);
                    pillY = first ? y : approach(pillY, y);
                    pillW = first ? w : approach(pillW, w);
                    continue;
                }
                if (i == 0) {
                    glow(pillX, pillY, pillW, h, h / 2, Theme.accent());
                    box(pillX, pillY, pillW, h, h / 2, Theme.active(), Theme.specular());
                }
                float room = w - (icons ? 34 : 12), px = Math.min(Math.min(16, h * 0.56f), 16 * room / textWidth(t, 16));
                if (z.sidebar) {
                    icon(t, x + 14, y + h / 2, Theme.text());
                    text(t, x + 38, y + h / 2, Math.min(16, 16 * (w - 46) / textWidth(t, 16)), Theme.text());
                } else if (icons) {
                    float start = x + (w - textWidth(t, px) - 20) / 2;
                    icon(t, start, y + h / 2, Theme.text());
                    text(t, start + 21, y + h / 2, px, Theme.text());
                } else centered(t, x + w / 2, y + h / 2, px, Theme.text());
                click(x, y, w, h, () -> {
                    // Without the switch in the header there would be no way back.
                    if (t.equals(Visuals.TAB) && !Config.data.hideSourceSwitch && Visuals.yart()) {
                        Config.data.visualSource = Config.VisualSource.METEOR;
                        group = "All";
                        foundAt = -1;
                        Config.save();
                    }
                    go(t);
                });
            }
        }
    }

    /** Yart's menu, or back to all other visuals. Nothing goes on or off. */
    private void visuals(Config.VisualSource source) {
        boolean yart = source == Config.VisualSource.YART;
        // Meteor is what every other tab shows already.
        if (yart == yart()) return;
        if (yart) {
            search.setValue("");
            Config.data.starredOnly = Config.data.activeOnly = false;
        }
        go(Visuals.TAB);
        fade = 0;
        group = "All";
        Config.data.visualSource = source;
        foundAt = -1;
        Config.save();
    }

    /** Whether this shows Yart's visuals and nothing else. */
    private boolean yart() { return tab.equals(Visuals.TAB) && Visuals.yart(); }

    private void go(String t) {
        if (!t.equals(tab)) fade = 0;
        tab = t;
        page = 0;
        leaveSection();
        select(null);
        setFocused(null);
    }

    // ---- modules ----
    private void modulesTab(float open) {
        boolean inline = z.drawerMode == Config.Drawer.INLINE;
        float shown = drawer * drawer;
        if (!inline) modules(0);
        if (z.drawerMode == Config.Drawer.DOCKED) {
            Zone d = z.drawer;
            boolean right = d.x > z.grid.x;
            if (Math.min(d.y + d.h, z.grid.y + z.grid.h) - Math.max(d.y, z.grid.y) > 60)
                box(right ? (z.grid.x + z.grid.w + d.x) / 2 : (d.x + d.w + z.grid.x) / 2, z.grid.y - 14, 1, z.grid.h + 28, 0, Theme.edge(), 0);
            if (drawer < 1) {
                glass.alpha = open * (1 - drawer) * (1 - drawer);
                fitted("Right-click a module to configure", d.x + d.w / 2, d.y + d.h / 2, 15, Theme.faint(), d.w - 20);
            }
        }
        if (drawer <= 0 || drawn == null) {
            if (inline) modules(0);
            return;
        }
        if (inline) {
            modules(drawer);
            return;
        }
        Zone d = z.drawer;
        glass.alpha = open * drawer;
        float size = Math.clamp(d.w / 362, 0.7f, 1.35f), away = (1 - drawer) * (d.x < z.grid.x ? -40 : 40);
        if (z.drawerMode == Config.Drawer.SLIDE) {
            g.nextStratum();
            if (selected != null) click(d.x - 14, d.y - 14, d.w + 28, d.h + 28, () -> {});
            glow(d.x - 14 + away, d.y - 14, d.w + 28, d.h + 28, 18, Theme.accent());
            box(d.x - 14 + away, d.y - 14, d.w + 28, d.h + 28, 18, Theme.popup(), Theme.specular());
        }
        area(0, 0, d.w / size, d.h / size);
        at(0, 0, d.x + away, d.y, size, () -> {
            if (selected != null) drawerPanel(selected);
            else inert(() -> drawerPanel(drawn));
        });
    }

    private void area(float left, float top, float width, float height) {
        dl = left;
        dt = top;
        dr = left + width;
        db = top + height;
    }

    /** Where the list looks: what is typed goes for all tabs, if so chosen, and so do the chips. */
    private boolean everywhere() {
        return !yart() && Config.data.searchEverywhere && (!search.getValue().isBlank() || Config.data.starredOnly || Config.data.activeOnly);
    }

    private List<Module> listed() {
        String q = search.getValue();
        boolean all = everywhere(), starred = Config.data.starredOnly, active = Config.data.activeOnly;
        int how = (all ? 1 : 0) + (starred ? 2 : 0) + (active ? 4 : 0);
        String in = tab.equals(Visuals.TAB) && !all ? group : addon;
        // Looked for again after every click and key, and otherwise twice a second.
        if (HudOverlay.stamp() - foundAt < 10 && foundAt >= 0 && how == foundHow && tab.equals(foundTab) && in.equals(foundIn) && q.equals(foundFor)) return found;
        foundAt = HudOverlay.stamp();
        foundHow = how;
        foundTab = tab;
        foundIn = in;
        foundFor = q;
        // What has it in its name goes before what only talks about it.
        String asked = Features.plain(q);
        found = (all ? Bridge.find(null, addon, q) : tab.equals(Visuals.TAB) ? Visuals.find(group, q) : Bridge.find(tab, addon, q)).stream()
            .filter(m -> !starred || Config.data.favorites.contains(m.name)).filter(m -> !active || m.isActive())
            .sorted(Comparator.comparingInt(m -> asked.isEmpty() || Features.plain(m.title).contains(asked) ? 0 : 1)).toList();
        return found;
    }

    /** opening: how far the settings under the selected module are open, 0..1. */
    private void modules(float opening) {
        Zone a = z.grid;
        boolean visuals = tab.equals(Visuals.TAB) && !everywhere(), dense = Layouts.dense(z);
        float f = sizeFactor(), space = Config.data.spacing, open = glass.alpha;
        float stripH = dense ? 24 : 34, pick = Math.min(dense ? 150 : 190, a.w * 0.4f);
        float off = dense ? 58 : 76;
        recent(a.x, a.y + (dense ? 0 : 6), a.w - pick - 23 - off, stripH);
        allOffButton(a.x + a.w - pick - 8 - off, a.y + (dense ? 0 : 6), off, stripH);
        float dx = a.x + a.w - pick, dy = a.y + (dense ? 0 : 6);
        if (visuals) dropdown(dx, dy, pick, stripH, dense ? 13 : 15, group.equals("All") ? "Group: All" : group, Visuals::groups, v -> { group = v; page = 0; });
        else dropdown(dx, dy, pick, stripH, dense ? 13 : 15, "Addon: " + addon, Bridge::addons, v -> { addon = v; page = 0; });

        List<Module> shown = listed();
        int columns = Layouts.columns(z, tab);
        float gapX = (dense ? 10 : 15) * space, gapY = (dense ? 5 : 14) * space, high = (dense ? 27 : 45) * f, pitch = high + gapY;
        float top = a.y + (dense ? 34 : 61), foot = dense ? 24 : 22, wide = (a.w - gapX * (columns - 1)) / columns;
        int perPage = Math.max(1, (int) ((a.y + a.h - foot - top + gapY) / pitch)) * columns;
        // AquaSec is no Meteor module, so its card takes the first place by itself.
        boolean sec = !Config.data.starredOnly && (!Config.data.activeOnly || AquaSec.on(AquaSec.MAIN))
            && AquaSec.listed(everywhere() ? "Player" : tab, addon, search.getValue());
        int own = sec ? 1 : 0, count = shown.size() + own;
        pages = Math.max(1, (count + perPage - 1) / perPage);
        page = Math.min(page, pages - 1);
        int spot = drawn == null ? -1 : shown.indexOf(drawn), chosen = spot < 0 ? -1 : (spot + own - page * perPage) / columns;
        boolean under = opening > 0 && chosen >= 0 && spot + own >= page * perPage && spot + own < (page + 1) * perPage;
        float room = a.y + a.h - foot - top, down = under ? (room - pitch) * opening : 0, up = under ? chosen * pitch * opening : 0;
        if (under) g.enableScissor((int) (a.x - 12), (int) (top - 8), (int) (a.x + a.w + 12), (int) (a.y + a.h - foot + 4));
        for (int i = 0; i < Math.min(perPage, count - page * perPage); i++) {
            int at = page * perPage + i - own, row = i / columns;
            float x = a.x + i % columns * (wide + gapX), y = top + row * pitch - up + (under && row > chosen ? down : 0);
            if (y + high < top - 6 || y + high / 2 > a.y + a.h - foot) continue;
            if (at < 0) secCard(x, y, wide, high, dense);
            else card(shown.get(at), x, y, wide, high, dense);
        }
        if (under && down > 24) {
            float y = top + chosen * pitch - up + pitch;
            glass.alpha = open * opening;
            box(a.x, y, a.w, down - gapY, 10, Theme.alpha(Theme.pill(), 0.6f), Theme.edge());
            area(a.x + 14, y + 10, a.w - 28, down - gapY - 20);
            if (selected != null && opening > 0.6f) drawerPanel(drawn);
            else inert(() -> drawerPanel(drawn));
            glass.alpha = open;
        }
        if (under) g.disableScissor();
        if (count == 0) fitted(Config.data.starredOnly ? "No starred modules here" : Config.data.activeOnly ? "Nothing is switched on here" : "No modules here",
            a.x + a.w / 2, top + room / 2, 16, Theme.faint(), a.w - 20);
        float fy = a.y + a.h - foot / 2;
        int on = 0;
        if (visuals) for (Module m : shown) if (m.isActive()) on++;
        // What a visual does needs the room.
        if (hint != null) line(hint, a.x, fy, 13, yart() ? Theme.text() : Theme.AMBER, yart() ? a.w - 136 : a.w / 2 - 60);
        else if (visuals) label(yart() ? "Yart • " + count + " visuals, " + on + " on" : count + " visuals", a.x, fy, 13, Theme.dim(), a.w / 2 - 60);
        else if (everywhere()) label(count + (count == 1 ? " match" : " matches") + " in all tabs", a.x, fy, 13, Theme.dim(), a.w / 2 - 60);
        if (pages > 1) {
            float cx = yart() ? a.x + a.w - 60 : a.x + a.w / 2;
            centered("‹  Page " + (page + 1) + "/" + pages + "  ›", cx, fy, 14, Theme.dim());
            click(cx - 60, fy - 11, 50, 22, () -> page = (page + pages - 1) % pages);
            click(cx - 10, fy - 11, 70, 22, () -> page = (page + 1) % pages);
        }
    }

    /** Switches off whatever is on in this tab, after asking once. */
    private void allOffButton(float x, float y, float w, float h) {
        float over = hoverAt(x, y, w, h);
        String what = yart() ? "Yart" : tab;
        box(x, y, w, h, h / 2, Theme.blend(Theme.pill(), Theme.active(), allOff ? 1 : over * 0.6f), allOff ? Theme.AMBER : Theme.edge());
        fitted(allOff ? "Sure?" : "All Off", x + w / 2, y + h / 2, 13, allOff ? Theme.AMBER : Theme.text(), w - 10);
        if (over > 0.5f) hint = allOff ? "Click again to switch off all of " + what : "Switches off every module in " + what;
        click(x, y, w, h, () -> {
            allOff = !allOff;
            if (allOff) return;
            int n = 0;
            for (Module m : tab.equals(Visuals.TAB) ? Visuals.find("All", "") : Bridge.find(tab, "All", ""))
                if (m.isActive()) {
                    Toasts.expectOff(m);
                    m.toggle();
                    n++;
                }
            Toasts.push("all-off", n == 0 ? "Nothing was on in " + what : n + (n == 1 ? " module" : " modules") + " switched off in " + what, Toasts.Kind.INFO);
        });
    }

    /** The modules that were switched last. */
    private void recent(float x, float y, float w, float h) {
        List<String> names = Config.data.recent;
        int most = Math.clamp((int) (w / 92), 1, 5);
        float each = (w - 6 * (most - 1)) / most;
        int i = 0;
        for (String name : List.copyOf(names)) {
            Module m = Modules.get().get(name);
            if (m == null || i >= most) continue;
            float at = x + i++ * (each + 6);
            boolean on = m.isActive();
            float lit = eased("recent", name, on ? 1 : 0), over = hover("recent", name, at, y, each, h);
            box(at, y, each, h, h / 2, Theme.blend(Theme.pill(), Theme.active(), Math.max(lit * 0.8f, over * 0.6f)), Theme.blend(Theme.edge(), Theme.specular(), lit));
            box(at + 10, y + h / 2 - 3, 6, 6, 3, on ? Theme.accent() : Theme.alpha(Theme.text(), 0.3f), 0);
            line(m.title, at + 21, y + h / 2, 13, on ? Theme.text() : Theme.dim(), each - 28);
            click(at, y, each, h, () -> toggle(m), () -> select(m));
        }
        if (i == 0) line("Recently used modules appear here", x + 2, y + h / 2, 13, Theme.faint(), w - 4);
    }

    /** Switches it, unless another one locks it. */
    static void toggle(Module m) {
        if (!Conflicts.deny(m)) m.toggle();
    }

    private void card(Module m, float x, float y, float w, float h, boolean dense) {
        float f = sizeFactor(), mid = y + h / 2, px = dense ? 14 : 16, side = dense ? 10 : 14;
        Runnable configure = () -> {
            if (minecraft.hasShiftDown()) HudOverlay.pin(m);
            else select(selected == m && z.drawerMode == Config.Drawer.INLINE ? null : m);
        };
        Module blocker = Conflicts.blocker(m);
        if (blocker != null) {
            float more = dense ? 0 : 8 * f;
            box(x, y, w, h + more, 10, Theme.alpha(Theme.pill(), 0.35f), Theme.alpha(Theme.edge(), 0.35f));
            icon("Lock", x + side, mid + more / 2, Theme.faint());
            if (dense) line(m.title + " • locked by " + blocker.title, x + side + 22, mid, 13, Theme.faint(), w - 44);
            else {
                line(m.title, x + 40, y + 18 * f, px, Theme.faint(), w - 48);
                line("Locked by " + blocker.title, x + 40, y + 38 * f, 13, Theme.faint(), w - 48);
            }
            badge(m, x + w, dense ? mid : y, 0.5f);
            click(x, y, w, h + more, () -> Conflicts.deny(m), configure);
            return;
        }
        boolean on = m.isActive(), sel = m == selected;
        float lit = eased("card", m.name, on || sel ? 1 : 0), over = hover("card", m.name, x, y, w, h);
        if (lit > 0) glow(x, y, w, h, 10, Theme.alpha(Theme.accent(), lit));
        box(x, y, w, h, 10, Theme.blend(Theme.pill(), Theme.active(), Math.max(lit, over * 0.6f)),
            Theme.blend(Theme.edge(), Theme.specular(), Math.max(lit, over * 0.5f)));
        boolean fav = Config.data.favorites.contains(m.name);
        if (fav) icon("Favorites", x + side, mid, Theme.text());
        float left = fav ? side + 26 : side, small = dense ? 0.72f : 1, knob = 37 * f * small, room = w - 12 - knob - left - (dense ? 28 : 6);
        if (!dense && (tab.equals(Visuals.TAB) || everywhere())) {
            line(m.title, x + left, mid - 8 * f, px, Theme.text(), room);
            line(everywhere() ? Bridge.tabOf(m) + (Visuals.sourceOf(m) == null ? "" : " • " + Visuals.label(Visuals.sourceOf(m))) : yart() ? Visuals.groupOf(m).label : Visuals.caption(m),
                x + left, mid + 10 * f, 12, Theme.dim(), room);
        } else line(m.title, x + left, mid, px, Theme.text(), room);
        float kx = x + w - 12 - knob, ky = mid - 10 * f * small;
        if (dense) at(0, 0, kx, ky, small, () -> toggle(m.name, 0, 0, on));
        else toggle(m.name, kx, ky, on);
        // A flat row has its marks beside the toggle, a card on its top edge.
        float marks = dense ? kx + 4 : x + w, edge = dense ? mid : y;
        badge(m, marks, edge, 1);
        String clash = Binds.clash(m);
        if (clash != null) {
            box(marks - 50, edge - 7, 20, 15, 7.5f, Theme.alpha(Theme.popup(), 0.9f), Theme.alpha(Theme.AMBER, 0.8f));
            at(0, 0, marks - 45, edge + 0.5f, 0.75f, () -> icon("Warning", 0, 0, Theme.AMBER));
            if (hovered(x, y - 7, w, h + 7)) hint = "Key " + m.keybind + " is also on " + clash;
        }
        String says = Config.data.notes.get(m.name);
        if (says != null) {
            float nx = marks - (clash != null ? 74 : 50);
            box(nx, edge - 7, 20, 15, 7.5f, Theme.alpha(Theme.popup(), 0.9f), Theme.alpha(Theme.accent(), 0.8f));
            for (int i = 0; i < 3; i++) box(nx + 5, edge - 3.5f + i * 3, i == 2 ? 6 : 10, 1.2f, 0.6f, Theme.text(), 0);
            if (hovered(x, y - 7, w, h + 7)) hint = says;
        }
        if (hint == null && yart() && hovered(x, y, w, h)) hint = m.description;
        click(x, y, w, h, () -> toggle(m), configure);
    }

    /** M or Y on the card's top edge: Meteor or Yart. */
    private void badge(Module m, float right, float y, float strength) {
        String letter = Visuals.badge(m);
        if (letter == null) return;
        int tint = HudOverlay.clientColor(letter.charAt(0));
        box(right - 26, y - 6, 16, 13, 6.5f, Theme.alpha(Theme.popup(), 0.85f * strength), Theme.alpha(tint, 0.8f * strength));
        centered(letter, right - 18, y + 0.5f, 9, Theme.alpha(Theme.text(), 0.9f * strength));
    }

    /** Left click switches Spoof as Vanilla, right click opens all of AquaSec. */
    private void secCard(float x, float y, float w, float h, boolean dense) {
        float f = sizeFactor(), mid = y + h / 2, small = dense ? 0.72f : 1, knob = 37 * f * small;
        boolean on = AquaSec.on(AquaSec.MAIN);
        float lit = eased("card/aquasec", on ? 1 : 0), over = hover("card/aquasec", x, y, w, h);
        if (lit > 0) glow(x, y, w, h, 10, Theme.alpha(Theme.accent(), lit));
        box(x, y, w, h, 10, Theme.blend(Theme.pill(), Theme.active(), Math.max(lit, over * 0.6f)),
            Theme.blend(Theme.edge(), Theme.specular(), Math.max(lit, over * 0.5f)));
        if (dense) line("AquaSec • Spoof as Vanilla", x + 10, mid, 14, Theme.text(), w - 30 - knob);
        else {
            line("AquaSec", x + 14, mid - 8 * f, 16, Theme.text(), w - 32 - knob);
            line("Spoof as Vanilla", x + 14, mid + 10 * f, 12, Theme.dim(), w - 32 - knob);
        }
        at(0, 0, x + w - 12 - knob, mid - 10 * f * small, small, () -> toggle("aquasec", 0, 0, on));
        click(x, y, w, h, AquaSec::toggleMain, () -> {
            go("Settings");
            section = AQUASEC;
        });
    }

    // ---- the drawer ----
    private void drawerPanel(Module m) {
        float room = dr - dl;
        boolean fav = Config.data.favorites.contains(m.name), pinned = HudOverlay.pinned(m), icons = room < 480;
        float x = dr - 70;
        box(x, dt + 8, 70, 24, 12, Theme.pill(), Theme.edge());
        fitted("× Close", x + 35, dt + 20, 13, Theme.text(), 58);
        click(x, dt + 8, 70, 24, () -> select(null));
        float w = icons ? 32 : 92;
        x -= w + 6;
        pill(x, dt + 8, w, "Pin", icons ? "" : pinned ? "Unpin" : "Pin to HUD", pinned, () -> HudOverlay.pin(m));
        w = icons ? 32 : 84;
        x -= w + 6;
        pill(x, dt + 8, w, "Favorites", icons ? "" : "Favorite", fav, () -> {
            if (!Config.data.favorites.remove(m.name)) Config.data.favorites.add(m.name);
            Config.save();
        });
        line(m.title, dl, dt + 20, 18, Theme.text(), x - dl - 10);
        box(dl, dt + 40, room, 1, 0, Theme.edge(), 0);
        boolean low = db - dt < 300;
        if (!low) {
            label("Move Module To Tab:", dl, dt + 64, 15, Theme.text(), room - 216);
            dropdown(dr - 209, dt + 49, 209, Config.data.tabOverrides.getOrDefault(m.name, "Default"), Bridge.MOVABLE, v -> {
                if (v.equals("Default")) Config.data.tabOverrides.remove(m.name);
                else Config.data.tabOverrides.put(m.name, v);
                Config.save();
            });
            box(dl, dt + 88, room, 1, 0, Theme.edge(), 0);
        }
        settingRows(m, dt + (low ? 46 : 94), db - 36);
        keyButton(dl, db - 30, room, "Keybind: ", m.keybind, null);
    }

    private void pill(float x, float y, float w, String icon, String label, boolean on, Runnable act) {
        box(x, y, w, 24, 12, on ? Theme.active() : Theme.pill(), on ? Theme.specular() : Theme.edge());
        icon(icon, x + (label.isEmpty() ? w / 2 - 6 : 9), y + 12, Theme.text());
        if (!label.isEmpty()) line(label, x + 27, y + 12, 13, Theme.text(), w - 32);
        click(x, y, w, 24, act);
    }

    private void settingRows(Module m, float top, float bottom) {
        // Putting them together again every frame would cost more than drawing them.
        if (rowsOf != m || rowsAt != HudOverlay.stamp() / 4 || rowsWide != dr - dl || dragging() || editing != null || binding != null) {
            rowsOf = m;
            rowsAt = HudOverlay.stamp() / 4;
            rowsWide = dr - dl;
            rows = rows(m);
        }
        // Scroll by whole rows; stop once the last row is visible.
        float tail = 0;
        maxScroll = rows.size() - 1;
        while (maxScroll > 0 && tail + rows.get(maxScroll).height + rows.get(maxScroll - 1).height <= bottom - top)
            tail += rows.get(maxScroll--).height;
        scroll = Math.clamp(scroll, 0, maxScroll);
        float y = top;
        for (int i = scroll; i < rows.size() && y + rows.get(i).height <= bottom; i++) {
            rows.get(i).draw.accept(y + rows.get(i).height / 2);
            y += rows.get(i).height;
        }
        if (maxScroll > 0) box(dr + 6, top + (bottom - top - 40) * scroll / maxScroll, 4, 40, 2, Theme.active(), Theme.edge());
    }

    private List<Row> rows(Module m) {
        float room = dr - dl;
        List<Row> rows = new ArrayList<>();
        if (m instanceof Crosshair crosshair) rows.add(new Row(96, cy -> {
            box(dl, cy - 44, room, 88, 10, 0x66203040, Theme.edge());
            float beat = System.currentTimeMillis() % 2400 / 2400f;
            crosshair.paint(glass, dl + room / 2, cy, 1.4f, Config.data.reduceMotion ? 0 : 0.5f - 0.5f * (float) Math.cos(beat * 2 * Math.PI),
                Config.data.reduceMotion ? 0 : 1 - beat * 4);
        }));
        rows.add(new Row(26, cy -> line(text(m.description), dl, cy, 13, Theme.dim(), room)));
        rows.add(new Row(34, cy -> noteRow(m, cy)));
        if (m instanceof Crosshair crosshair) presets(rows, crosshair);
        for (SettingGroup group : m.settings) {
            List<Row> visible = new ArrayList<>();
            for (Setting<?> s : group) if (s.isVisible()) add(visible, s);
            if (visible.isEmpty()) continue;
            rows.add(new Row(28, cy -> line(text(group.name), dl, cy, 14, Theme.dim(), room)));
            rows.addAll(visible);
        }
        // What only shows on the HUD is styled there.
        if (m instanceof HudVisual || HudOverlay.pinned(m))
            rows.add(new Row(36, cy -> button(dl, cy - 15, room, 30, "Edit HUD", false, () -> minecraft.gui.setScreen(new HudEditorScreen()))));
        rows.add(new Row(36, cy -> button(dl, cy - 15, room, 30, "All settings in Meteor editor", false,
            () -> minecraft.gui.setScreen(GuiThemes.get().moduleScreen(m)))));
        return rows;
    }

    /** A line to yourself about why it is set up the way it is. */
    private void noteRow(Module m, float cy) {
        boolean typing = noting == m && getFocused() == note;
        String says = Config.data.notes.get(m.name);
        box(dl, cy - 14, dr - dl, 28, 8, Theme.pill(), typing ? Theme.specular() : Theme.edge());
        line(typing ? note.getValue() + "|" : says == null ? "Add a note to yourself..." : "Note: " + says, dl + 10, cy, 13, typing || says != null ? Theme.text() : Theme.faint(), dr - dl - 20);
        click(dl, cy - 14, dr - dl, 28, () -> {
            noting = null;
            note.setValue(says == null ? "" : says);
            noting = m;
            setFocused(note);
        });
    }

    private void noted(String says) {
        if (noting == null) return;
        if (says.isBlank()) Config.data.notes.remove(noting.name);
        else Config.data.notes.put(noting.name, says.strip());
    }

    private void presets(List<Row> rows, Crosshair crosshair) {
        List<String> own = new ArrayList<>(Config.data.crosshairs.keySet());
        rows.add(new Row(26, cy -> line("Presets", dl, cy, 14, Theme.dim(), dr - dl)));
        for (int from = 0; from < Crosshair.BUILT_IN.length + own.size(); from += 3) {
            int first = from;
            rows.add(new Row(33, cy -> {
                float w = (dr - dl - 12) / 3;
                for (int i = first; i < Math.min(first + 3, Crosshair.BUILT_IN.length + own.size()); i++) {
                    float x = dl + (i - first) * (w + 6);
                    int which = i;
                    if (i < Crosshair.BUILT_IN.length) {
                        button(x, cy - 14, w, 28, Crosshair.BUILT_IN[i], false, () -> {
                            crosshair.preset(which);
                            rowsOf = null;
                        });
                        continue;
                    }
                    String name = own.get(i - Crosshair.BUILT_IN.length);
                    button(x, cy - 14, w, 28, name, false, () -> {});
                    click(x, cy - 14, w, 28, () -> {
                        if (Config.data.crosshairs.get(name) != null) crosshair.apply(Config.data.crosshairs.get(name));
                        rowsOf = null;
                    }, () -> {
                        Config.data.crosshairs.remove(name);
                        Config.save();
                        rowsOf = null;
                    });
                }
            }));
        }
        rows.add(new Row(36, cy -> button(dl, cy - 15, dr - dl, 30, "Save as Preset...", false, () -> {
            fileName.setValue("");
            ask(new Dialog.CrosshairName(crosshair));
        })));
    }

    private void label(Setting<?> s, String value, float cy) {
        line(value == null ? s.title : s.title + ": " + value, dl, cy, 15, Theme.text(), dr - dl - 214);
    }

    /** Addon modules may leave a name or a value null. */
    private static String text(String s) { return s == null ? "" : s; }

    private void add(List<Row> rows, Setting<?> setting) {
        if (setting instanceof BoolSetting s) {
            String key = s.module.name + "/" + s.name;
            rows.add(new Row(33, cy -> {
                float f = sizeFactor();
                label(s, null, cy);
                toggle(key, dr - 37 * f, cy - 10 * f, s.get());
                click(dr - 37 * f, cy - 10 * f, 37 * f, 20 * f, () -> s.set(!s.get()));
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
                box(dr - 205, cy - 14, 205, 28, 8, Theme.pill(), editing == s ? Theme.specular() : Theme.edge());
                line(text(s.get()) + (editing == s ? "|" : ""), dr - 196, cy, 14, Theme.text(), 188);
                click(dr - 205, cy - 14, 205, 28, () -> {
                    editing = null;
                    input.setValue(text(s.get()));
                    editing = s;
                    setFocused(input);
                });
            }));
        } else if (setting instanceof KeybindSetting s) {
            rows.add(new Row(33, cy -> {
                label(s, null, cy);
                keyButton(dr - 205, cy - 14, 205, "", s.get(), s);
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
                text("Edit in Meteor ↓", dr - 205, cy, 13, Theme.faint());
            }));
        }
    }

    private Row number(Setting<?> s, String shown, double value, double min, double max, boolean noSlider,
                       Consumer<Double> set, double step) {
        return new Row(33, cy -> {
            label(s, shown, cy);
            if (noSlider || max <= min) {
                button(dr - 205, cy - 13, 60, 26, "−", false, () -> set.accept(value - step));
                button(dr - 60, cy - 13, 60, 26, "+", false, () -> set.accept(value + step));
            } else {
                float at = (float) Math.clamp((value - min) / (max - min), 0, 1);
                slider(dr - 205, cy, 205, at, f -> set.accept(min + f * (max - min)));
            }
        });
    }

    private Row choice(Setting<?> s, String value, List<String> options, Consumer<String> pick) {
        return new Row(33, cy -> {
            label(s, null, cy);
            dropdown(dr - 205, cy - 15, 205, value, options, pick);
        });
    }

    private void channel(ColorSetting s, String name, int channel, float cy) {
        SettingColor color = s.get();
        int[] values = {color.r, color.g, color.b, color.a};
        line(s.title + " " + name + ": " + values[channel], dl, cy, 14, Theme.text(), dr - dl - 214);
        slider(dr - 205, cy, 205, values[channel] / 255f, f -> {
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
        dropdown(x, y, w, 30, 15, label, () -> options, pick);
    }

    void dropdown(float x, float y, float w, float h, float px, String label, Supplier<List<String>> options, Consumer<String> pick) {
        box(x, y, w, h, 8, Theme.blend(Theme.pill(), Theme.active(), hoverAt(x, y, w, h) * 0.6f), Theme.edge());
        line(label, x + 11, y + h / 2, px, Theme.text(), w - 34);
        centered("▼", x + w - 14, y + h / 2, 10, Theme.dim());
        float rx = rootX(x), ry = rootY(y + h + 4), rw = Math.max(110, w * partScale());
        click(x, y, w, h, () -> {
            popupScroll = 0;
            List<String> given = options.get();
            popup = new Popup(rx, ry, rw, given.isEmpty() ? List.of("Nothing here yet") : given, given.isEmpty() ? o -> {} : pick);
        });
    }

    private void drawPopup(Popup p) {
        g.nextStratum();
        blockBelow();
        click(viewX(), viewY(), viewWidth(), viewHeight(), () -> popup = null);
        int count = Math.min(POPUP_ROWS, p.options.size());
        popupScroll = Math.clamp(popupScroll, 0, p.options.size() - count);
        float height = count * 28 + 8, top = Math.min(p.y, viewY() + viewHeight() - height - 8);
        box(p.x, top, p.w, height, 8, Theme.popup(), Theme.specular());
        for (int i = 0; i < count; i++) {
            String o = p.options.get(popupScroll + i);
            float y = top + 4 + i * 28;
            if (hovered(p.x, y, p.w, 28)) box(p.x + 4, y, p.w - 8, 28, 6, Theme.active(), 0);
            line(o, p.x + 12, y + 14, 15, Theme.text(), p.w - 24);
            click(p.x, y, p.w, 28, () -> {
                popup = null;
                p.pick.accept(o);
            });
        }
        if (p.options.size() > count)
            box(p.x + p.w - 6, top + 4 + (height - 48) * popupScroll / (p.options.size() - count), 3, 40, 1.5f, Theme.active(), Theme.edge());
    }

    // ---- settings ----
    private void settingsTab() {
        Zone a = z.grid;
        float left = a.x, right = a.x + a.w, top = a.y, bottom = a.y + a.h;
        if (z.drawerMode == Config.Drawer.DOCKED && z.drawer.y < bottom && z.drawer.y + z.drawer.h > top) {
            left = Math.min(left, z.drawer.x);
            right = Math.max(right, z.drawer.x + z.drawer.w);
        }
        float size = Math.min((right - left) / PAGE.w, (bottom - top) / PAGE.h);
        at(PAGE.x, PAGE.y, left + (right - left - PAGE.w * size) / 2, top, size, this::settingsPage);
    }

    private void settingsPage() {
        int[] order = MenuText.order();
        float each = PAGE.w / order.length;
        box(142, 262, PAGE.w, 28, 8, Theme.pill(), Theme.edge());
        int spot = 0;
        while (order[spot] != section) spot++;
        box(142 + eased("section", spot) * each + 2, 264, each - 4, 24, 6, Theme.active(), Theme.specular());
        for (int i = 0; i < order.length; i++) {
            int index = order[i];
            float x = 142 + i * each;
            fitted(MenuText.page(index).show(), x + each / 2, 276, 14, index == section || hovered(x, 262, each, 28) ? Theme.text() : Theme.dim(), each - 10);
            click(x, 262, each, 28, () -> {
                if (index != section) fade = 0;
                section = index;
                leaveSection();
                setFocused(null);
            });
        }
        switch (section) {
            case LAYOUT -> LayoutPanel.draw(this);
            case THEME -> ThemePanel.draw(this);
            case GENERAL -> GeneralPanel.draw(this);
            case AQUASEC -> aquaSec.draw(this);
            case PRIVACY -> PrivacyPanel.draw(this);
            case SHARE -> share.draw(this);
            case GLASS -> GlassPanel.draw(this);
            default -> {
                EditBox field = section == ADDONS ? addonSearch : section == PROFILES ? profileName : keySearch;
                boolean focused = getFocused() == field;
                if (section == ADDONS) browser.draw(this, field, focused);
                else if (section == PROFILES) profiles.draw(this, field, focused);
                else keybinds.draw(this, field, focused);
                if (section != ADDONS || !browser.looking()) click(142, 300, 600, 36, () -> setFocused(field));
            }
        }
    }

    private static String pretty(Enum<?> value) {
        String s = value.name().replace('_', ' ').toLowerCase(Locale.ROOT);
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    // ---- input ----
    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        int step = vertical > 0 ? -1 : vertical < 0 ? 1 : 0;
        Zone d = z.drawerMode == Config.Drawer.INLINE ? z.grid : z.drawer;
        if (popup != null) popupScroll += step;
        else if (dialog != null) dialog.scroll(step);
        else if (designer != null) return true;
        else if (settingsOpen()) {
            if (section == ADDONS) browser.scroll(step);
            else if (section == PROFILES) profiles.scroll(step);
            else if (section == KEYBINDS) keybinds.scroll(step);
            else if (section == SHARE) share.scroll(step);
        }
        else if (selected != null && hovered(d.x - 14, d.y - 14, d.w + 28, d.h + 28)) scroll = Math.clamp(scroll + step, 0, maxScroll);
        else page = Math.clamp(page + step, 0, pages - 1);
        return true;
    }

    /** Escape and the menu key fade the menu out before the game takes over again. */
    @Override
    public void onClose() {
        if (dialog != null) closeDialog();
        else if (settingsOpen() && section == ADDONS && popup == null && browser.back()) return;
        else if (popup != null) popup = null;
        else if (designer != null) designer.done();
        else if (!closing()) {
            UiSounds.close();
            animateClose();
        }
    }

    @Override
    protected void finishClose() {
        if (back == null) super.onClose();
        else minecraft.gui.setScreen(back instanceof ModHubScreen hub ? hub.again() : back);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
        foundAt = -1;
        // Clicking anywhere else gives up on a pending rebind or text entry; the control under the mouse
        // then starts its own.
        binding = null;
        editing = null;
        noting = null;
        rowsOf = null;
        setFocused(dialog == null ? null : dialog.field(this));
        return super.mouseClicked(e, doubled);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        if (!Float.isNaN(pendingScale)) Config.data.uiScale = pendingScale;
        pendingScale = Float.NaN;
        if (designer != null) designer.released();
        return super.mouseReleased(e);
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        foundAt = -1;
        if (closing()) return true;
        if (binding != null) {
            Keybind target = binding;
            binding = null;
            if (e.key() == InputConstants.KEY_ESCAPE) return true;
            if (e.key() == InputConstants.KEY_BACKSPACE || e.key() == InputConstants.KEY_DELETE) assign(target, Keybind.none(), bound);
            else if (target == QuickSearch.KEY) {
                // The only one of ours that takes Ctrl and the like along: those alone are not a key yet.
                if (e.key() >= InputConstants.KEY_LCONTROL && e.key() <= 231) binding = target;
                else offer(target, Keybind.fromKeys(e.key(), e.modifiers()), bound);
            } else if (target.canBindTo(true, e.key(), 0)) offer(target, Keybind.fromKey(e.key()), bound);
            return true;
        }
        if (dialog != null && (e.key() == InputConstants.KEY_RETURN || e.key() == InputConstants.KEY_NUMPADENTER)) {
            dialog.enter(this);
            return true;
        }
        if (editing != null && (e.key() == InputConstants.KEY_RETURN || e.key() == InputConstants.KEY_ESCAPE)) {
            editing = null;
            setFocused(null);
            return true;
        }
        if (designer != null && designer.key(e)) return true;
        if (getFocused() instanceof EditBox) {
            if (getFocused() == note && (e.key() == InputConstants.KEY_RETURN || e.key() == InputConstants.KEY_ESCAPE)) {
                noting = null;
                setFocused(null);
                Config.save();
                return true;
            }
            // The menu key may be a letter, and Right Shift types capitals: neither may close the menu here.
            if (getFocused() == profileName && e.key() == InputConstants.KEY_RETURN) { profiles.save(profileName); return true; }
            if (getFocused() == discordId && e.key() == InputConstants.KEY_RETURN) { GeneralPanel.saveId(this); return true; }
            return super.keyPressed(e);
        }
        if (e.key() == InputConstants.KEY_F && e.hasControlDown() && dialog == null) {
            if (settingsOpen()) go("Combat");
            setFocused(search);
            return true;
        }
        if (settingsOpen() && section == ADDONS && dialog == null && (e.key() == InputConstants.KEY_LEFT || e.key() == InputConstants.KEY_RIGHT)
            && browser.key(e.key() == InputConstants.KEY_LEFT ? -1 : 1)) return true;
        // Meteor opens us on key press and the same event then reaches this screen: wait for a frame.
        if (ready && KeyBinds.OPEN_GUI.matches(e)) { onClose(); return true; }
        return super.keyPressed(e);
    }

    private static void assign(Keybind target, Keybind key, Runnable then) {
        target.set(key);
        if (then != null) then.run();
        Binds.recheck();
    }

    /** Gives target the key, unless something else has it already: then you decide. */
    private void offer(Keybind target, Keybind wanted, Runnable then) {
        Binds.Use use = Binds.taken(target, wanted);
        if (use == null) {
            assign(target, wanted, then);
            return;
        }
        Runnable swap = use.bind() == null ? null : () -> {
            Keybind old = Keybind.none().set(target);
            assign(use.bind(), old, Binds.then(use.bind()));
            assign(target, wanted, then);
            Toasts.push("bind", "Swapped with " + use.name(), Toasts.Kind.GOOD);
        };
        ask(new Dialog.KeyTaken(use, wanted.toString(), swap, () -> bind(target, then), () -> assign(target, wanted, then)));
    }
}
