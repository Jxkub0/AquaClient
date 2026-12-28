/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.mojang.blaze3d.platform.InputConstants;
import dev.aqua.n55.Nova;
import java.util.Set;
import meteordevelopment.meteorclient.gui.GuiKeyEvents;
import meteordevelopment.meteorclient.gui.WidgetScreen;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.misc.input.KeyBinds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.client.input.KeyEvent;

/**
 * The panic key: hides Aqua's menu, toasts and (by choice) HUD widgets, and brings them back when pressed again.
 * Never saved, so a restart always starts out visible.
 */
public final class Panic {
    static final Keybind KEY = Keybind.none();
    private static boolean hidden;
    private static Screen reopen;

    private Panic() {}

    /** True while the menu must stay closed. */
    public static boolean hidden() { return hidden; }

    static boolean hudHidden() { return hidden && Config.data.hideHudOnPanic; }

    /** The key stored under this name, or null if it is not a keyboard key that can be bound. */
    static InputConstants.Key parse(String name) {
        try {
            InputConstants.Key key = InputConstants.getKey(name);
            return key.getType() != InputConstants.Type.MOUSE && KEY.canBindTo(key, Set.of()) ? key : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Takes the key over from the settings. */
    static void sync() {
        InputConstants.Key key = parse(Config.data.panicKey);
        if (key == null) KEY.reset();
        else KEY.set(key);
    }

    /** Called once a new key was picked. */
    static void rebound() {
        if (KEY.isSet() && KEY.key.getName().equals(KeyBinds.OPEN_GUI.saveString())) {
            sync();
            Toasts.push("panic", "That key already opens the menu", Toasts.Kind.BAD);
            return;
        }
        Config.data.panicKey = KEY.isSet() ? KEY.key.getName() : "";
        Config.save();
    }

    /** Every key press comes by here first; true if it was the panic key. */
    public static boolean pressed(KeyEvent e) {
        if (!KEY.isSet() || !KEY.key.equals(InputConstants.getKey(e))) return false;
        Minecraft mc = Minecraft.getInstance();
        // The menu key stays the menu key, even if it was moved onto this one later.
        if (typing(mc.gui.screen()) || !hidden && KeyBinds.OPEN_GUI.matches(e)) return false;
        if (hidden) restore(mc);
        else hide(mc);
        return true;
    }

    private static void hide(Minecraft mc) {
        hidden = true;
        Toasts.clear();
        AquaSec.muteToasts(true);
        Nova.panic(true);
        Screen open = mc.gui.screen();
        reopen = open;
        // Screens opened from our menu lead back to it.
        if (open instanceof WidgetScreen meteor) reopen = meteor.parent instanceof GlassScreen ? meteor.parent : null;
        else if (open != null && AquaSec.owns(open)) reopen = HubScreen.aquaSec();
        else if (!(open instanceof GlassScreen)) return;
        mc.gui.setScreen(null);
    }

    private static void restore(Minecraft mc) {
        hidden = false;
        AquaSec.muteToasts(false);
        Nova.panic(false);
        Screen open = mc.gui.screen();
        if (reopen instanceof GlassScreen glass && !glass.closing() && (open == null || open instanceof TitleScreen))
            mc.gui.setScreen(reopen);
        reopen = null;
    }

    /** Whether a key press belongs to a text field or to a key being bound. */
    private static boolean typing(Screen screen) {
        if (screen == null) return false;
        if (screen instanceof GlassScreen glass) return glass.typing();
        if (screen instanceof ChatScreen || screen instanceof AbstractSignEditScreen || screen instanceof BookEditScreen
            || screen instanceof KeyBindsScreen || !GuiKeyEvents.canUseKeys) return true;
        GuiEventListener focus = screen.getFocused();
        while (focus instanceof ContainerEventHandler group && group.getFocused() != null) focus = group.getFocused();
        return focus instanceof EditBox || focus instanceof MultiLineEditBox;
    }
}
