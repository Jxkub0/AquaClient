/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import dev.aqua.Panic;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fake Vanilla Panic: Meteor writes nothing in chat. */
@Mixin(value = ChatUtils.class, remap = false)
public abstract class ChatUtilsMixin {
    @Inject(method = "sendMsg(ILjava/lang/String;Lnet/minecraft/ChatFormatting;Lnet/minecraft/network/chat/Component;)V", at = @At("HEAD"),
        cancellable = true, require = 0)
    private static void aqua$silence(int id, String title, ChatFormatting color, Component message, CallbackInfo ci) {
        if (Panic.clean()) ci.cancel();
    }
}
