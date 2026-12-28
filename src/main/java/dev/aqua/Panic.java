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
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.client.input.KeyEvent;

/**
 * The panic key: hides Aqua's menu, toasts and (by choice) HUD widgets, and brings them back when pressed again.
 * Never saved, so a restart always starts out visible.
 */
public final class Panic {
    static final Keybind KEY = Keybind.none();
    private static boolean hidden;
    /** The Fake Vanilla preset: nothing of Meteor or OpSec stays on the screen either. */
    private static boolean clean;
    private static Screen reopen;

    private Panic() {}

    /** True while the menu must stay closed. */
    public static boolean hidden() { return hidden; }

    static boolean hudHidden() { return hidden && (clean || Config.data.hideHudOnPanic); }

    /** True while the screen must look like that of an unmodded game. */
    public static boolean clean() { return clean; }

    /** Presses the panic key by itself. False without a key, as there would be no way back. */
    static boolean engage() {
        if (hidden) return true;
        if (!KEY.isSet()) return false;
        hide(Minecraft.getInstance(), true);
        return true;
    }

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
        long now = System.nanoTime();
        if (hidden) {
            // The second tap of somebody who is used to tapping twice must not undo it.
            if (Config.data.panicGuard == Config.PanicGuard.OFF || now - engaged > 600_000_000L) restore(mc);
            return true;
        }
        switch (Config.data.panicGuard) {
            case OFF -> hide(mc, Config.data.fakeVanillaPanic);
            case IGNORE -> Toasts.alert("panic", "Panic is locked", 1200);
            case DOUBLE_TAP -> {
                if (tapped != 0 && now - tapped < 450_000_000L) {
                    tapped = 0;
                    hide(mc, Config.data.fakeVanillaPanic);
                } else {
                    tapped = now;
                    Toasts.alert("panic", "Panic is locked • tap twice", 900);
                }
            }
            case HOLD -> down = now;
        }
        return true;
    }

    private static final long HOLD_NANOS = 1_000_000_000L;
    /** When the key went down and is still held, when it was tapped, and when panic began; 0 for never. */
    private static long down, tapped, engaged;

    /** Every key that is let go comes by here. */
    public static void released(KeyEvent e) {
        if (down != 0 && KEY.key.equals(InputConstants.getKey(e))) down = 0;
    }

    /** How much of the second it has to be held is over, 0..1; 0 while it is not. */
    static float holding() { return down == 0 || hidden ? 0 : Math.min(1, (System.nanoTime() - down) / (float) HOLD_NANOS); }

    static void tick(Minecraft mc) {
        if (down == 0) return;
        // Letting go elsewhere is never told to us, and neither is typing that began meanwhile.
        if (!mc.isWindowActive() || typing(mc.gui.screen()) || Config.data.panicGuard != Config.PanicGuard.HOLD) down = 0;
        else if (System.nanoTime() - down >= HOLD_NANOS) {
            down = 0;
            hide(mc, Config.data.fakeVanillaPanic);
        }
    }

    /** For the cheat sheet. */
    static String guarded() {
        return switch (Config.data.panicGuard) {
            case OFF -> "";
            case IGNORE -> " (locked)";
            case DOUBLE_TAP -> " (tap twice)";
            case HOLD -> " (hold)";
        };
    }

    private static void hide(Minecraft mc, boolean vanilla) {
        hidden = true;
        clean = vanilla;
        engaged = System.nanoTime();
        PauseHub.show(mc.gui.screen(), false);
        if (vanilla && mc.gui.screen() != null) tidy(mc.gui.screen(), false);
        Toasts.clear();
        AquaSec.muteToasts(true);
        AquaSec.muteAlerts(vanilla);
        Nova.panic(true);
        Screen open = mc.gui.screen();
        reopen = open;
        if (open instanceof PreJoinScreen warning) {
            warning.onClose();
            return;
        }
        // Screens opened from our menu lead back to it.
        if (open instanceof WidgetScreen meteor) reopen = meteor.parent instanceof GlassScreen ? meteor.parent : null;
        else if (open != null && AquaSec.owns(open)) reopen = HubScreen.aquaSec();
        else if (!(open instanceof GlassScreen)) return;
        mc.gui.setScreen(null);
    }

    private static void restore(Minecraft mc) {
        if (clean && mc.gui.screen() != null) tidy(mc.gui.screen(), true);
        hidden = clean = false;
        PauseHub.show(mc.gui.screen(), true);
        AquaSec.muteToasts(false);
        AquaSec.muteAlerts(false);
        Nova.panic(false);
        Screen open = mc.gui.screen();
        if (reopen instanceof GlassScreen glass && !glass.closing() && (open == null || open instanceof TitleScreen))
            mc.gui.setScreen(reopen);
        reopen = null;
    }

    /** The buttons Meteor and OpSec add to the game's own screens. Those screens keep them, just out of sight. */
    public static void tidy(Screen screen, boolean show) {
        if (!(screen instanceof JoinMultiplayerScreen) && !(screen instanceof DisconnectedScreen)) return;
        for (GuiEventListener child : screen.children())
            if (child instanceof Button button) {
                String label = button.getMessage().getString();
                if (label.equals("Accounts") || label.equals("Proxies") || label.equals("OpSec") || label.startsWith("Reconnect")
                    || label.equals("Toggle Auto Reconnect")) button.visible = show;
            }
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
