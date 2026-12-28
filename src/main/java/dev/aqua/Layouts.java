/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import dev.aqua.Config.Drawer;
import dev.aqua.Config.Layout;
import dev.aqua.Config.Zone;
import dev.aqua.Config.Zones;
import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;

/** The built-in arrangements of the menu, and which one is in use. */
final class Layouts {
    private static final Zones CLASSIC = classic(), SIDEBAR = sidebar(), COMPACT = compact();

    /** The designer works on the custom layout, however small the window is. */
    static boolean designing;

    private Layouts() {}

    /** Header on top, tabs across, settings in a drawer at the side. */
    static Zones classic() {
        Zones z = new Zones();
        z.header = new Zone(364, 28, 560, 84);
        z.tools = new Zone(142, 132, 1004, 30);
        z.nav = new Zone(142, 193.5f, 1004, 37);
        z.grid = new Zone(142, 262, 600, 392);
        z.drawer = new Zone(784, 262, 362, 390);
        return z;
    }

    /** Tabs down the left, a wide grid, search and the source switch along the bottom. */
    static Zones sidebar() {
        Zones z = new Zones();
        z.sidebar = true;
        z.columns = 4;
        z.drawerMode = Drawer.SLIDE;
        z.header = new Zone(484, 22, 500, 74);
        z.nav = new Zone(64, 124, 168, 546);
        z.grid = new Zone(264, 124, 960, 474);
        z.tools = new Zone(264, 640, 960, 30);
        z.drawer = new Zone(862, 124, 362, 474);
        return z;
    }

    /** One small card, everything in it. */
    static Zones compact() {
        Zones z = new Zones();
        z.columns = 2;
        z.drawerMode = Drawer.INLINE;
        z.header = new Zone(494, 128, 300, 44);
        z.nav = new Zone(316, 182, 656, 25);
        z.tools = new Zone(316, 215, 656, 26);
        z.grid = new Zone(316, 250, 656, 336);
        z.drawer = new Zone(316, 250, 656, 336);
        return z;
    }

    /** While the window is too small for anything else. */
    static boolean squeezed() {
        return !designing && Config.data.autoCompact && Config.data.layout != Layout.COMPACT
            && Minecraft.getInstance().getWindow().getWidth() < Config.data.autoCompactWidth;
    }

    static Layout current() { return squeezed() ? Layout.COMPACT : Config.data.layout; }

    static Zones zones() { return zones(current()); }

    static Zones zones(Layout layout) {
        return switch (layout) {
            case CLASSIC -> CLASSIC;
            case SIDEBAR -> SIDEBAR;
            case COMPACT -> COMPACT;
            case CUSTOM -> Config.data.custom == null ? CLASSIC : Config.data.custom;
        };
    }

    static Zones copy(Zones z) {
        Gson gson = new Gson();
        return gson.fromJson(gson.toJson(z), Zones.class);
    }

    /** The sheets of glass behind it all: parts that nearly touch share one. */
    static List<Zone> sheets(Zones z) {
        List<Zone> out = new ArrayList<>();
        out.add(padded(z, z.nav));
        Zone body = padded(z, z.grid);
        if (z.drawerMode == Drawer.DOCKED) join(body, padded(z, z.drawer));
        out.add(body);
        if (z.sidebar || dense(z)) out.add(padded(z, z.tools));
        if (dense(z)) out.add(padded(z, z.header));
        for (int i = 0; i < out.size(); i++)
            for (int j = i + 1; j < out.size(); j++) {
                Zone a = out.get(i), b = out.get(j);
                if (a.x >= b.x + b.w || b.x >= a.x + a.w || a.y >= b.y + b.h || b.y >= a.y + a.h) continue;
                join(a, b);
                out.remove(j);
                // It may reach further now.
                i = -1;
                break;
            }
        return out;
    }

    private static Zone padded(Zones z, Zone zone) {
        float side = z.sidebar || dense(z) ? 15 : 24, up = zone == z.header ? 6 : dense(z) ? 12 : 17.5f;
        return new Zone(zone.x - side, zone.y - up, zone.w + 2 * side, zone.h + 2 * up);
    }

    private static void join(Zone a, Zone b) {
        float right = Math.max(a.x + a.w, b.x + b.w), bottom = Math.max(a.y + a.h, b.y + b.h);
        a.x = Math.min(a.x, b.x);
        a.y = Math.min(a.y, b.y);
        a.w = right - a.x;
        a.h = bottom - a.y;
    }

    static int columns(Zones z, String tab) { return Config.data.tabColumns.getOrDefault(tab, z.columns); }

    /** Small print: the card packs its modules closer. */
    static boolean dense(Zones z) { return z == COMPACT || z.drawerMode == Drawer.INLINE; }

    static String label(Layout layout) {
        return switch (layout) {
            case CLASSIC -> "Classic Dock";
            case SIDEBAR -> "Sidebar Glass";
            case COMPACT -> "Compact Minimal";
            case CUSTOM -> "Custom";
        };
    }
}
