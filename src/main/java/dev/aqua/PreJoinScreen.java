/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.TransferState;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.resources.language.I18n;

/** Asks before joining a server while AquaSec's Spoof as Vanilla is off. */
public final class PreJoinScreen extends GlassScreen {
    private static final float W = 520, H = 252, X = 644 - W / 2, Y = 362 - H / 2;
    /** Set while the join that was just confirmed starts. */
    private static boolean confirmed;

    private final Screen parent;
    private final ServerAddress address;
    private final ServerData server;
    private final boolean quickPlay;

    private PreJoinScreen(Screen parent, ServerAddress address, ServerData server, boolean quickPlay) {
        this.parent = parent;
        this.address = address;
        this.server = server;
        this.quickPlay = quickPlay;
        animateOpen();
    }

    /** True if the join has to wait for an answer. A server that hands you on to another one is not held up. */
    public static boolean ask(Screen parent, Minecraft mc, ServerAddress address, ServerData server, boolean quickPlay, TransferState transfer) {
        if (confirmed || transfer != null || Panic.hidden() || !AquaSec.available() || AquaSec.managedBy(AquaSec.MAIN) != null
            || AquaSec.on(AquaSec.MAIN)) return false;
        mc.gui.setScreen(new PreJoinScreen(parent, address, server, quickPlay));
        return true;
    }

    @Override
    protected void draw() {
        orb(X + 70, Y + 40, 190, Theme.orbA());
        orb(X + W - 70, Y + H - 40, 190, Theme.orbB());
        glow(X, Y, W, H, 22, Theme.accent());
        box(X, Y, W, H, 22, Theme.popup(), Theme.specular());
        box(620, Y + 22, 48, 34, 17, Theme.pill(), Theme.edge());
        icon("Lock", 637, Y + 39, Theme.text());
        centered("Spoof as Vanilla is off", 644, Y + 80, 21, Theme.text());
        // Direct Connect calls every server the same.
        String name = server == null || server.name == null || server.name.isBlank()
            || server.name.equals(I18n.get("selectServer.defaultName")) ? address.getHost() : server.name;
        fitted(name + " will be able to see that you play with mods.", 644, Y + 108, 14, Theme.dim(), W - 60);
        fitted("With it on, you join looking like an unmodded game.", 644, Y + 128, 14, Theme.dim(), W - 60);
        button(X + 30, Y + 154, 222, 40, "Turn On & Join", true, this::turnOn);
        button(X + W - 252, Y + 154, 222, 40, "Join Anyway", false, this::join);
        float lit = hover("cancel", 594, Y + 208, 100, 24);
        centered("Cancel", 644, Y + 220, 14, Theme.blend(Theme.faint(), Theme.text(), lit));
        click(594, Y + 208, 100, 24, this::onClose);
    }

    private void turnOn() {
        AquaSec.set(AquaSec.MAIN, true);
        if (!AquaSec.on(AquaSec.MAIN)) {
            Toasts.push("aquasec", "Spoof as Vanilla could not be turned on", Toasts.Kind.BAD);
            return;
        }
        Toasts.push("aquasec", "AquaSec: Spoof as Vanilla ON", Toasts.Kind.GOOD);
        join();
    }

    private void join() {
        confirmed = true;
        try {
            ConnectScreen.startConnecting(parent, minecraft, address, server, quickPlay, null);
        } finally {
            confirmed = false;
        }
    }

    /** Also what Escape does. */
    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent instanceof JoinMultiplayerScreen ? parent : new JoinMultiplayerScreen(new TitleScreen()));
    }
}
