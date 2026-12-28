/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import dev.aqua.Tweaks;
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
        if (event.hasControlDown() && Tweaks.copy((Tweaks.Lines) Minecraft.getInstance().gui.hud.getChat(), event.x(), event.y())) {
            cir.setReturnValue(true);
            return;
        }
        if (HudClicks.clicked(event.x(), event.y())) cir.setReturnValue(true);
    }
}
