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
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.misc.input.KeyBinds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;

/** One search for everything, on top of the menu that is open: modules, mods, addons and their features, pages, HUD elements. */
public final class QuickSearch extends GlassScreen {
    static final Keybind KEY = Keybind.none();
    static final String DEFAULT = "default";
    private static final int ROWS = 8, MOST = 80;
    private static final float X = 364, Y = 150, W = 560, LINE = 46;

    /** What there is to say about every page of the settings, for the search only. */
    private static final String[] PAGES = {"Presets, columns, UI scale, spacing, designer", "Accent color, glow, blur, glass opacity, edge light, animations, live preview", "Notifications, sounds, Discord, setup wizard",
        "Browse and install Meteor addons, updates", "Save and load setups, servers, share code", "Every key, rebind, reset", "Privacy, OpSec, trusted servers", "Panic key, streamer mode, staff",
        "Export, import, config backup history", "Glass quality, chat, inventories, hotbar, tooltips, Auto-Lite"};

    private record Hit(String title, String kind, String about, int rank, Module module, Runnable open) {}

    private final GlassScreen back;
    private EditBox field;
    private List<Hit> hits = List.of();
    private List<AddonStore.Addon> catalog;
    private int at, top;
    private float shown;
    /** Whether the menu below is only covered and comes back. */
    private boolean returning;

    private QuickSearch(GlassScreen back) { this.back = back; }

    // ---- the key ----
    static void sync() {
        String name = Config.data.searchKey;
        Keybind key = name.isEmpty() ? null : parse(name.equals(DEFAULT) ? "control+key.keyboard.k" : name);
        if (key == null) KEY.reset();
        else KEY.set(key);
    }

    /** "control+key.keyboard.k", or null. */
    static Keybind parse(String name) {
        List<Keybind.Modifier> mods = new ArrayList<>();
        for (int plus; (plus = name.indexOf('+')) > 0; name = name.substring(plus + 1))
            try {
                mods.add(Keybind.Modifier.valueOf(name.substring(0, plus).toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException e) {
                return null;
            }
        InputConstants.Key key = Panic.parse(name);
        return key == null ? null : Keybind.fromKeys(key, mods);
    }

    /** Meteor only tells whether a set of them is the right one, and takes any if the key has none. */
    private static List<Keybind.Modifier> mods() {
        Keybind.Modifier[] all = Keybind.Modifier.values();
        for (int set = 1; KEY.hasMods() && set < 1 << all.length; set++) {
            List<Keybind.Modifier> some = new ArrayList<>();
            int mask = 0;
            for (int i = 0; i < all.length; i++) if ((set >> i & 1) != 0) {
                some.add(all[i]);
                mask |= all[i].mask;
            }
            if (KEY.matches(KEY.isKey(), KEY.getValue(), mask)) return some;
        }
        return List.of();
    }

    static void rebound() {
        StringBuilder name = new StringBuilder();
        if (KEY.isSet()) {
            for (Keybind.Modifier mod : mods()) name.append(mod.name().toLowerCase(Locale.ROOT)).append('+');
            name.append(KEY.key.getName());
        }
        Config.data.searchKey = name.toString();
        Config.save();
    }

    /** Every key press comes by here, before the screen gets it; true if it was ours. */
    public static boolean pressed(KeyEvent e) {
        if (!KEY.isSet() || !(Minecraft.getInstance().gui.screen() instanceof GlassScreen open) || !KEY.matches(e)) return false;
        if (open instanceof QuickSearch search) {
            search.onClose();
            return true;
        }
        if (open.closing() || !open.searchable() || !KEY.hasMods() && open.typing()) return false;
        Minecraft.getInstance().gui.setScreen(new QuickSearch(open));
        return true;
    }

    /** Whether this menu is still there below the search. */
    static boolean covers(GlassScreen menu) { return Minecraft.getInstance().gui.screen() instanceof QuickSearch search && search.back == menu; }

    // ---- what is found ----
    private void find() {
        String typed = field.getValue().strip();
        catalog = AddonStore.addons;
        List<Hit> out = new ArrayList<>();
        if (typed.isEmpty()) {
            for (String name : Config.data.recent) {
                Module m = Modules.get().get(name);
                if (m != null && out.size() < 4) out.add(module(m, m.title, 0));
            }
            pages(out, "");
        } else {
            pages(out, typed);
            for (Features.Feature f : Features.find(typed, true)) {
                if (f.module() != null) out.add(module(f.module(), f.title(), f.rank()));
                else if (f.element() != null) out.add(new Hit(f.title(), "Meteor HUD", f.about(), f.rank(), null, () -> to(new meteordevelopment.meteorclient.systems.hud.screens.HudEditorScreen(GuiThemes.get()))));
                else out.add(new Hit(f.title(), f.addon().name(), f.about(), f.rank() + 1, null, () -> to(HubScreen.addon(f.addon(), back))));
            }
            for (AddonStore.Addon a : AddonStore.addons) {
                int rank = Features.rank(typed, a.name(), a.description());
                if (rank >= 0 && Features.usable(a)) out.add(new Hit(a.name(), "Addon", a.description(), rank, null, () -> to(HubScreen.addon(a, back))));
            }
            List<HudOverlay.Item> items = new ArrayList<>(HudOverlay.items());
            items.addAll(GameHud.all());
            for (HudOverlay.Item item : items) {
                int rank = Features.rank(typed, item.label(), "hud");
                if (rank >= 0) out.add(new Hit(item.label(), "HUD Element", "Place and look in the HUD editor", rank, null, () -> to(new HudEditorScreen(back, item))));
            }
            out.sort(Comparator.comparingInt(Hit::rank));
        }
        hits = out.size() > MOST ? out.subList(0, MOST) : out;
        at = top = 0;
    }

    private Hit module(Module m, String title, int rank) {
        String kind = Edition.hub() && ModHubScreen.lists(m.name) ? "Mod Hub" : Features.bundle(m).equals("Meteor Client") ? "Module" : Features.bundle(m);
        return new Hit(title, kind, m.description == null ? "" : m.description, rank, m, () -> to(HubScreen.of(m, back)));
    }

    private void pages(List<Hit> out, String typed) {
        for (int i : MenuText.order()) {
            int page = i;
            place(out, typed, MenuText.page(i).show(), "Settings", PAGES[i], () -> to(HubScreen.page(page, back)));
        }
        if (Edition.hub()) place(out, typed, MenuText.HUB_NAME.show(), "Menu", "Everything built in", () -> to(back instanceof ModHubScreen ? back : new ModHubScreen(back)));
        place(out, typed, "Module Selector", "Menu", "The ClickGUI with every module", () -> to(new HubScreen().from(back)));
        place(out, typed, "HUD Editor", "Menu", "Move and size everything on the screen", () -> to(new HudEditorScreen(back, null)));
        place(out, typed, "Screenshot Gallery", "Menu", "Pictures and panoramas", () -> to(new GalleryScreen(back, false)));
        place(out, typed, "Edit Menus & Texts", "Menu", "Aqua Menu, headers and names", () -> to(new AquaMenuEditor(back)));
    }

    private static void place(List<Hit> out, String typed, String title, String kind, String about, Runnable open) {
        int rank = typed.isEmpty() ? 9 : Features.rank(typed, title, about);
        if (rank >= 0) out.add(new Hit(title, kind, about, rank, null, open));
    }

    private void to(Screen next) {
        returning = next == back;
        minecraft.gui.setScreen(next);
    }

    // ---- drawing ----
    @Override
    protected void init() {
        // The menu below was laid out for the window as it was.
        if (back.width != width || back.height != height) back.resize(width, height);
        field = input(field, "Search everything", 48);
        field.setResponder(s -> find());
        setFocused(field);
        AddonStore.loadOnce();
        find();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        if (Shots.hiding()) return;
        back.behind(graphics);
        graphics.nextStratum();
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    @Override
    protected void draw() {
        if (catalog != AddonStore.addons) find();
        shown = approach(shown, 1);
        glass.alpha = shown;
        box(viewX(), viewY(), viewWidth(), viewHeight(), 0, 0x60000000, 0);
        click(viewX(), viewY(), viewWidth(), viewHeight(), this::onClose);
        int n = Math.min(ROWS, hits.size());
        float h = 74 + Math.max(1, n) * LINE + 22, y = Y - (1 - shown) * 10;
        orb(X + 40, y + 20, 130, Theme.orbA());
        orb(X + W - 40, y + h - 20, 130, Theme.orbB());
        glow(X, y, W, h, 20, Theme.accent());
        box(X, y, W, h, 20, Theme.popup(), Theme.specular());
        click(X, y, W, h, () -> setFocused(field));
        String typed = field.getValue();
        icon("Search", X + 22, y + 32, Theme.text());
        boolean blink = System.currentTimeMillis() / 500 % 2 == 0;
        line(typed.isEmpty() ? "Search modules, mods, addons, settings, HUD..." : typed, X + 48, y + 32, 19, typed.isEmpty() ? Theme.faint() : Theme.text(), W - 130);
        if (blink) box(X + 48 + (typed.isEmpty() ? -3 : Math.min(W - 130, textWidth(typed, 19)) + 1), y + 22, 1.5f, 20, 0, Theme.text(), 0);
        String key = KEY.isSet() ? KEY.toString() : "Esc";
        float kw = textWidth(key, 11) + 14;
        box(X + W - 18 - kw, y + 22, kw, 20, 6, Theme.pill(), Theme.edge());
        centered(key, X + W - 18 - kw / 2, y + 32, 11, Theme.dim());
        box(X + 1, y + 62, W - 2, 1, 0, Theme.edge(), 0);
        if (hits.isEmpty()) centered(AddonStore.loading ? "Looking through the addons..." : "Nothing goes by that name", X + W / 2, y + 68 + LINE / 2, 15, Theme.dim());
        for (int i = 0; i < n; i++) row(hits.get(top + i), top + i, y + 68 + i * LINE);
        if (hits.size() > n) box(X + W - 7, y + 70 + (n * LINE - 44) * top / (hits.size() - n), 3, 40, 1.5f, Theme.active(), Theme.edge());
        centered("↑ ↓ to choose  •  Enter to open  •  Shift + Enter to switch  •  Esc to close", X + W / 2, y + h - 13, 11, Theme.dim());
        glass.alpha = 1;
    }

    private void row(Hit hit, int i, float y) {
        float x = X + 10, w = W - 20, h = LINE - 4;
        if (i == at) box(x, y, w, h, 11, Theme.active(), Theme.specular());
        else if (hovered(x, y, w, h)) box(x, y, w, h, 11, Theme.pill(), Theme.edge());
        boolean on = hit.module != null && hit.module.isActive();
        float f = sizeFactor(), right = x + w - 12;
        if (hit.module != null) {
            right -= 37 * f;
            toggle(hit.module.name, right, y + h / 2 - 10 * f, on);
            right -= 10;
        }
        float tag = Math.min(150, textWidth(hit.kind, 11) + 16);
        box(right - tag, y + h / 2 - 10, tag, 20, 10, Theme.pill(), Theme.edge());
        fitted(hit.kind, right - tag / 2, y + h / 2, 11, Theme.dim(), tag - 10);
        float room = right - tag - x - 24;
        line(hit.title, x + 14, y + 14, 15, Theme.text(), room);
        line(hit.about.isEmpty() ? "No description" : hit.about, x + 14, y + 30, 11, Theme.dim(), room);
        click(x, y, w, h, hit.open, () -> flip(hit));
        if (hit.module != null) click(x + w - 18 - 37 * f, y, 37 * f + 18, h, () -> flip(hit));
    }

    private static void flip(Hit hit) { if (hit.module != null) HubScreen.toggle(hit.module); }

    // ---- input ----
    private void move(int by) {
        if (hits.isEmpty()) return;
        at = Math.floorMod(at + by, hits.size());
        top = Math.clamp(top, Math.max(0, at - ROWS + 1), at);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        top = Math.clamp(top + (vertical > 0 ? -1 : vertical < 0 ? 1 : 0), 0, Math.max(0, hits.size() - ROWS));
        at = Math.clamp(at, top, Math.max(top, Math.min(hits.size(), top + ROWS) - 1));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        switch (e.key()) {
            case InputConstants.KEY_UP -> move(-1);
            case InputConstants.KEY_DOWN, InputConstants.KEY_TAB -> move(1);
            case InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER -> {
                if (hits.isEmpty()) return true;
                UiSounds.click();
                if (e.hasShiftDown() && hits.get(at).module != null) flip(hits.get(at));
                else hits.get(at).open.run();
            }
            case InputConstants.KEY_ESCAPE -> onClose();
            default -> { return super.keyPressed(e); }
        }
        return true;
    }

    @Override public void onClose() { to(back); }

    @Override
    public void removed() {
        super.removed();
        // Somewhere else from here: what the menu below still held goes, too.
        if (!returning) back.release();
    }
}
