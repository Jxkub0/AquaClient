/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.Screen;

/**
 * Aqua's side of the bundled OpSec mod. OpSec is a mod of its own (see opsec/) and keeps its settings in
 * config/opsec.json; the two only meet in Fabric Loader's object share.
 */
final class AquaSec {
    /** The setting behind the card in the module list. */
    static final String MAIN = "spoofAsVanilla";

    private AquaSec() {}

    @SuppressWarnings("unchecked")
    private static <T> T shared(String name) {
        return (T) FabricLoader.getInstance().getObjectShare().get("opsec:" + name);
    }

    /** False if a separately installed OpSec took the place of the bundled one. */
    static boolean available() { return shared("get") != null; }

    static String version() {
        return FabricLoader.getInstance().getModContainer("opsec")
            .map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse("");
    }

    private static Object get(String setting) { return AquaSec.<Function<String, Object>>shared("get").apply(setting); }

    static boolean on(String setting) { return Boolean.TRUE.equals(get(setting)); }

    static String mode(String setting) { return String.valueOf(get(setting)); }

    static void set(String setting, Object value) {
        AquaSec.<BiConsumer<String, Object>>shared("set").accept(setting, value);
    }

    /** The other mod that does this job, or null. */
    static String managedBy(String setting) {
        return AquaSec.<Function<String, String>>shared("managed_by").apply(setting);
    }

    static void toggleMain() {
        if (managedBy(MAIN) != null) return;
        set(MAIN, !on(MAIN));
        Toasts.push("aquasec", "AquaSec: Spoof as Vanilla " + (on(MAIN) ? "ON" : "OFF"),
            on(MAIN) ? Toasts.Kind.GOOD : Toasts.Kind.INFO);
    }

    /** OpSec's own screen: accounts and the list of mods a server may see. */
    static Screen screen(Screen parent) { return AquaSec.<Function<Screen, Screen>>shared("screen").apply(parent); }

    static boolean owns(Screen screen) { return screen.getClass().getName().startsWith("aurick.opsec."); }

    static void muteToasts(boolean muted) {
        Consumer<Boolean> mute = shared("mute_toasts");
        if (mute != null) mute.accept(muted);
    }

    static void muteAlerts(boolean muted) {
        Consumer<Boolean> mute = shared("mute_alerts");
        if (mute != null) mute.accept(muted);
    }

    /** What a server can tell a modded game by; on, unless you changed that. */
    static final String[] CORE = {MAIN, "translationProtection"};

    /** Which parts of that are off, and Aqua can switch on. */
    static List<String> missing() {
        List<String> off = new ArrayList<>();
        if (available()) for (String part : CORE) if (managedBy(part) == null && !on(part)) off.add(part);
        return off;
    }

    /** Whether the module list shows the AquaSec card. */
    static boolean listed(String tab, String addon, String query) {
        return tab.equals("Player") && addon.equals("All") && available()
            && "aquasec opsec privacy security spoof as vanilla brand".contains(query.strip().toLowerCase(Locale.ROOT));
    }
}
