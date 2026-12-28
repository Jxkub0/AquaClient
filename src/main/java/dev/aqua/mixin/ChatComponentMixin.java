/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.aqua.GlassChat;
import dev.aqua.HandyMods;
import dev.aqua.Tweaks;
import java.util.function.Consumer;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix3x2f;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Coerce;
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
        else GlassChat.start(graphics, x, y, mode.foreground);
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IIILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V", at = @At("RETURN"))
    private void aqua$drawn(CallbackInfo ci) { GlassChat.end(); }

    // ---- glass ----
    @Unique private static final String AQUA$DRAW = "extractRenderState(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;)V";
    @Unique private static final Consumer<Matrix3x2f> AQUA$INSET = pose -> pose.translate(GlassChat.INSET, 0), AQUA$SLIDE = pose -> pose.translate(0, HandyMods.chatSlide());

    @Shadow private int getLineHeight() { return 9; }

    @WrapOperation(method = AQUA$DRAW, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;updatePose(Ljava/util/function/Consumer;)V"))
    private void aqua$inset(ChatComponent.ChatGraphicsAccess access, Consumer<Matrix3x2f> pose, Operation<Void> original) {
        original.call(access, pose);
        if (GlassChat.on()) access.updatePose(AQUA$INSET);
        if (HandyMods.chatSlide() != 0) access.updatePose(AQUA$SLIDE);
    }

    @WrapOperation(method = AQUA$DRAW, at = @At(value = "INVOKE", ordinal = 0,
        target = "Lnet/minecraft/client/gui/components/ChatComponent;forEachLine(Lnet/minecraft/client/gui/components/ChatComponent$AlphaCalculator;Lnet/minecraft/client/gui/components/ChatComponent$LineConsumer;)I"))
    private int aqua$pane(ChatComponent self, @Coerce Object alpha, @Coerce Object strips, Operation<Integer> original, @Local(argsOnly = true, ordinal = 0) int screen,
                          @Local(argsOnly = true, ordinal = 1) int ticks, @Local(argsOnly = true) ChatComponent.DisplayMode mode) {
        float scale = (float) getScale();
        int count = GlassChat.pane(trimmedMessages, chatScrollbarPos, getLinesPerPage(), ticks, Mth.ceil(getWidth() / scale), Mth.floor((screen - 40) / scale), getLineHeight(), scale,
            HandyMods.chatSlide(), minecraft.gui.chatListener().queueSize() > 0, mode.showRestrictedPrompt);
        return count >= 0 ? count : original.call(self, alpha, strips);
    }

    @WrapOperation(method = AQUA$DRAW, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;fill(IIIII)V"))
    private void aqua$fill(ChatComponent.ChatGraphicsAccess access, int x0, int y0, int x1, int y1, int color, Operation<Void> original) {
        if (!GlassChat.fill(x0, y0, x1, y1)) original.call(access, x0, y0, x1, y1, color);
    }

    @Inject(method = AQUA$DRAW, at = @At("RETURN"))
    private void aqua$button(ChatComponent.ChatGraphicsAccess access, int screen, int ticks, ChatComponent.DisplayMode mode, CallbackInfo ci) {
        if (!GlassChat.on()) return;
        float scale = (float) getScale();
        GlassChat.button(Mth.ceil(getWidth() / scale), Mth.floor((screen - 40) / scale), getLineHeight(), scale);
    }

    @WrapOperation(method = "addMessageToDisplayQueue", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/chat/GuiMessage;splitLines(Lnet/minecraft/client/gui/Font;I)Ljava/util/List;"))
    private List<FormattedCharSequence> aqua$letters(GuiMessage message, Font font, int width, Operation<List<FormattedCharSequence>> original) {
        return original.call(GlassChat.lettered(message), font, width);
    }

    @Inject(method = "addMessage", at = @At("TAIL"))
    private void aqua$slide(CallbackInfo ci) { if (chatScrollbarPos == 0) HandyMods.chatGrew(getLineHeight()); }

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
        if (GlassChat.on()) x -= GlassChat.INSET * scale;
        if (x < 0 || x > getWidth() + 12 * scale || y / scale >= bottom) return null;
        int line = (int) ((bottom - y / scale) / high);
        if (line >= getLinesPerPage() || line + chatScrollbarPos >= trimmedMessages.size()) return null;
        return trimmedMessages.get(line + chatScrollbarPos).parent();
    }
}
