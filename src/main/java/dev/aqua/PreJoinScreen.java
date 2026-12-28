/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.TransferState;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;

/** Stops a join while AquaSec is off. Looks like the game's own menus on purpose: glass was too easy to overlook. */
public final class PreJoinScreen extends Screen {
    private static final Identifier BACK = Identifier.withDefaultNamespace("popup/background");
    private static final Identifier ICON = Identifier.withDefaultNamespace("dialog/warning_button");
    private static final int W = 320, H = 206;
    /** Set while the join that was just confirmed starts. */
    private static boolean confirmed;

    private final Screen parent;
    private final ServerAddress address;
    private final ServerData server;
    private final boolean quickPlay;
    private final List<String> missing;
    private boolean remember;

    private PreJoinScreen(Screen parent, ServerAddress address, ServerData server, boolean quickPlay, List<String> missing) {
        super(Component.literal("AquaSec is off"));
        this.parent = parent;
        this.address = address;
        this.server = server;
        this.quickPlay = quickPlay;
        this.missing = missing;
    }

    /** What a server is remembered by. */
    static String key(ServerAddress address) { return address.getHost().toLowerCase(Locale.ROOT) + ":" + address.getPort(); }

    /** True if the join has to wait for an answer. A server that hands you on to another one is not held up. */
    public static boolean ask(Screen parent, Minecraft mc, ServerAddress address, ServerData server, boolean quickPlay, TransferState transfer) {
        if (confirmed || transfer != null || Panic.hidden() || Config.data.trustedServers.contains(key(address))) return false;
        List<String> missing = AquaSec.missing();
        if (missing.isEmpty()) return false;
        mc.gui.setScreen(new PreJoinScreen(parent, address, server, quickPlay, missing));
        return true;
    }

    @Override
    protected void init() {
        int left = (width - W) / 2, top = (height - H) / 2;
        addRenderableWidget(Button.builder(Component.literal("Turn On & Join").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD), b -> turnOn())
            .bounds(left + 12, top + 128, W - 24, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Join Anyway").withStyle(ChatFormatting.YELLOW), b -> join())
            .bounds(left + 12, top + 152, W / 2 - 14, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> onClose())
            .bounds(left + W / 2 + 2, top + 152, W / 2 - 14, 20).build());
        Component ask = Component.literal("Don't ask again for this server");
        addRenderableWidget(Checkbox.builder(ask, font).pos((width - Checkbox.getBoxSize(font) - 4 - font.width(ask)) / 2, top + 179)
            .selected(remember).onValueChange((box, on) -> remember = on).build());
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractBackground(graphics, mouseX, mouseY, delta);
        graphics.fill(0, 0, width, height, 0xA0000000);
        int left = (width - W) / 2, top = (height - H) / 2;
        graphics.fill(0, top - 4, width, top - 2, 0xFFFF5555);
        graphics.fill(0, top + H + 2, width, top + H + 4, 0xFFFF5555);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, BACK, left, top, W, H);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        int left = (width - W) / 2, top = (height - H) / 2;
        Component title = Component.literal("AQUASEC IS OFF").withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
        int wide = font.width(title) * 2;
        graphics.pose().pushMatrix();
        graphics.pose().translate((width - wide) / 2f, top + 14);
        graphics.pose().scale(2, 2);
        graphics.text(font, title, 0, 0, 0xFFFFFFFF, true);
        graphics.pose().popMatrix();
        for (int side = 0; side < 2; side++) {
            graphics.pose().pushMatrix();
            graphics.pose().translate(side == 0 ? left + 12 : left + W - 40, top + 8);
            graphics.pose().scale(1.4f, 1.4f);
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ICON, 0, 0, 20, 20);
            graphics.pose().popMatrix();
        }
        // Direct Connect calls every server the same.
        String name = Config.data.safeStream ? "This server" : server == null || server.name == null || server.name.isBlank()
            || server.name.equals(I18n.get("selectServer.defaultName")) ? address.getHost() : server.name;
        MutableComponent who = Component.literal(font.plainSubstrByWidth(name, W - 150)).withStyle(ChatFormatting.YELLOW)
            .append(Component.literal(" can see that you play with mods.").withStyle(ChatFormatting.WHITE));
        graphics.centeredText(font, who, width / 2, top + 48, 0xFFFFFFFF);
        int y = top + 68;
        for (String part : AquaSec.CORE) {
            boolean off = missing.contains(part);
            graphics.centeredText(font, Component.literal(AquaSecPanel.title(part) + ": ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(off ? "OFF" : "ON").withStyle(off ? ChatFormatting.RED : ChatFormatting.GREEN, ChatFormatting.BOLD)),
                width / 2, y, 0xFFFFFFFF);
            y += 12;
        }
        graphics.centeredText(font, Component.literal("Turn it on to join looking like an unmodded game.").withStyle(ChatFormatting.GRAY),
            width / 2, top + 102, 0xFFFFFFFF);
    }

    private void turnOn() {
        for (String part : missing) AquaSec.set(part, true);
        if (!AquaSec.missing().isEmpty()) {
            Toasts.push("aquasec", "AquaSec could not be turned on", Toasts.Kind.BAD);
            return;
        }
        Toasts.push("aquasec", "AquaSec ON", Toasts.Kind.GOOD);
        join();
    }

    private void join() {
        if (remember && Config.data.trustedServers.add(key(address))) Config.save();
        confirmed = true;
        try {
            ConnectScreen.startConnecting(parent, minecraft, address, server, quickPlay, null);
        } finally {
            confirmed = false;
        }
    }

    @Override public boolean isPauseScreen() { return false; }

    /** Also what Escape does. */
    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent instanceof JoinMultiplayerScreen ? parent : new JoinMultiplayerScreen(new TitleScreen()));
    }
}
