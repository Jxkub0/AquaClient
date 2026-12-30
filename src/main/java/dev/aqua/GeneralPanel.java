/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.client.Minecraft;

/** The General page of the settings. */
final class GeneralPanel {
    private static final String[] STEPS = {
        "1.  Open discord.com/developers/applications and sign in",
        "2.  Press New Application and name it Aqua Client: Discord shows that name",
        "3.  On General Information, copy the Application ID",
        "4.  Paste it into the box above and press Save. No token or password is ever needed",
    };
    private static boolean guide;

    private GeneralPanel() {}

    static void draw(HubScreen s) {
        Config.Data d = Config.data;
        float w = 326, c = 339;
        s.option("notifications", 142, 306, w, "Notifications", "Glass toasts in the corner you pick", d.notifications, () -> {
            d.notifications = !d.notifications;
            if (!d.notifications) Toasts.clear();
        });
        if (Edition.full()) s.option("general/source", 142 + c, 306, w, "Hide Yart Switch", "Visuals keeps showing " + Visuals.label(d.visualSource), d.hideSourceSwitch,
            () -> d.hideSourceSwitch = !d.hideSourceSwitch);
        // It moves up where there is no switch to hide.
        s.option("general/blur", Edition.full() ? 142 + 2 * c : 142 + c, 306, w, "Frosted Inventories", "Soft blur behind chests and bags", d.hud.blurContainers,
            () -> d.hud.blurContainers = !d.hud.blurContainers);
        s.option("general/sounds", 142, 362, w, "Menu Sounds", "Soft glass clicks and whooshes", d.uiSounds, () -> {
            d.uiSounds = !d.uiSounds;
            UiSounds.open();
        });
        s.box(142 + c, 362, w + c, 46, 12, Theme.pill(), Theme.edge());
        s.tuner(156 + c, 385, 400, "Sound Volume", Math.round(d.uiVolume * 100) + "%", d.uiVolume, v -> d.uiVolume = Math.round(v * 20) / 20f);
        s.button(142 + 2 * c + 200, 370, 116, 30, "Try It", false, () -> {
            boolean on = d.uiSounds;
            d.uiSounds = true;
            UiSounds.open();
            d.uiSounds = on;
        });

        if (Edition.hub()) discord(s);
        float y = Edition.hub() ? 626 : 436;
        s.button(142, y, 240, 36, "Edit HUD", true, () -> s.show(new HudEditorScreen()));
        s.button(394, y, 240, 36, "Re-run Setup Wizard", false, () -> s.show(new SetupScreen()));
        s.button(646, y, 248, 36, "Edit Menus & Texts", false, () -> s.show(new AquaMenuEditor(HubScreen.settings())));
        s.button(906, y, 240, 36, "Safe Mode: Reset UI", false, GeneralPanel::recover);
    }

    private static void discord(HubScreen s) {
        s.box(142, 420, 1004, guide ? 190 : 96, 12, Theme.pill(), Theme.edge());
        s.line("Custom Discord Application ID", 156, 438, 15, Theme.text(), 300);
        DiscordPresence discord = Visuals.own(DiscordPresence.class);
        String own = discord.own();
        s.line(own.isEmpty() ? "Using the built-in one" : "Discord shows your own application", 420, 438, 13, Theme.dim(), 400);
        s.button(1000, 426, 134, 26, guide ? "?  Hide Guide" : "?  How to Set Up", guide, () -> guide = !guide);
        s.field(s.discordId, "Paste your Application ID...", 156, 462, 560, 38, 16);
        s.button(728, 463, 110, 36, "Paste", false, () -> {
            s.discordId.setValue(Minecraft.getInstance().keyboardHandler.getClipboard().replaceAll("\\D", ""));
            saveId(s);
        });
        s.button(846, 463, 110, 36, "Save", true, () -> saveId(s));
        s.button(964, 463, 170, 36, "Presence: " + (discord.isActive() ? "On" : "Off"), discord.isActive(), discord::toggle);
        if (guide) for (int i = 0; i < STEPS.length; i++) s.line(STEPS[i], 160, 524 + i * 21, 14, Theme.dim(), 960);
    }

    static void saveId(HubScreen s) {
        String id = s.discordId.getValue().strip();
        boolean fine = Visuals.own(DiscordPresence.class).own(id);
        Toasts.push("discord-id", !fine ? "An Application ID has 17 to 20 digits" : id.isEmpty() ? "Back to the built-in application" : "Discord application saved",
            fine ? Toasts.Kind.GOOD : Toasts.Kind.BAD);
        if (fine) Config.save();
    }

    static void recover() {
        Config.resetInterface();
        Toasts.push("safe-mode", "Interface reset • profiles and keybinds kept", Toasts.Kind.GOOD);
    }
}
