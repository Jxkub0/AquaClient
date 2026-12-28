/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import dev.aqua.Tweaks;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import dev.aqua.SafeStream;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Safe Stream: no messages, not even with the chat open. */
@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin implements Tweaks.Lines {
    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IIILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V",
        at = @At("HEAD"), cancellable = true)
    private void aqua$hideChat(GuiGraphicsExtractor graphics, Font font, int tick, int x, int y, ChatComponent.DisplayMode mode, boolean flag, CallbackInfo ci) {
        if (SafeStream.on()) ci.cancel();
    }

    // ---- Chat Tweaks ----
    @Shadow @Final private Minecraft minecraft;
    @Shadow @Final private List<GuiMessage> allMessages;
    @Shadow @Final private List<GuiMessage.Line> trimmedMessages;
    @Shadow private int chatScrollbarPos;

    @Shadow private void refreshTrimmedMessages() {}
    @Shadow private double getScale() { return 1; }
    @Shadow private int getWidth() { return 0; }
    @Shadow public abstract int getLinesPerPage();

    @ModifyVariable(method = "addMessage", at = @At("HEAD"), argsOnly = true)
    private Component aqua$arrived(Component message) {
        Component better = Tweaks.chat(message, this);
        return better == null ? message : better;
    }

    @Override public List<GuiMessage> aqua$messages() { return allMessages; }

    @Override public void aqua$dropLast() {
        allMessages.removeFirst();
        refreshTrimmedMessages();
    }

    /** The same sums as the chat's own drawing. */
    @Override public GuiMessage aqua$at(double x, double y) {
        double scale = getScale();
        int bottom = Mth.floor((minecraft.getWindow().getGuiScaledHeight() - 40) / scale), high = (int) (9 * (minecraft.options.chatLineSpacing().get() + 1));
        if (x < 0 || x > getWidth() + 12 * scale || y / scale >= bottom) return null;
        int line = (int) ((bottom - y / scale) / high);
        if (line >= getLinesPerPage() || line + chatScrollbarPos >= trimmedMessages.size()) return null;
        return trimmedMessages.get(line + chatScrollbarPos).parent();
    }
}
