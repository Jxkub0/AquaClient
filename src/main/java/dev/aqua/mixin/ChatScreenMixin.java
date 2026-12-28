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
import dev.aqua.GlassChat;
import dev.aqua.Tweaks;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.Minecraft;
import dev.aqua.HudClicks;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** With the chat open, the music player's buttons can be clicked. */
@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin {
    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void aqua$music(MouseButtonEvent event, boolean doubled, CallbackInfoReturnable<Boolean> cir) {
        if (GlassChat.clicked(event.x(), event.y(), event.button())) {
            cir.setReturnValue(true);
            return;
        }
        if (event.hasControlDown() && Tweaks.copy((Tweaks.Lines) Minecraft.getInstance().gui.hud.getChat(), event.x(), event.y())) {
            cir.setReturnValue(true);
            return;
        }
        if (HudClicks.clicked(event.x(), event.y())) cir.setReturnValue(true);
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"))
    private void aqua$input(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1, int color, Operation<Void> original) {
        if (!GlassChat.input(graphics, x0, y0, x1, y1)) original.call(graphics, x0, y0, x1, y1, color);
    }
}
