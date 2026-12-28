/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import dev.aqua.SafeStream;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.DirectJoinServerScreen;
import net.minecraft.client.gui.screens.ManageServerScreen;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Safe Stream: a server's address is shown as dots where it can be typed. */
@Mixin(value = {DirectJoinServerScreen.class, ManageServerScreen.class}, remap = false)
public abstract class AddressBoxMixin {
    @Shadow(remap = false) private EditBox ipEdit;

    @Inject(method = "init", at = @At("TAIL"))
    private void aqua$hideAddress(CallbackInfo ci) {
        ipEdit.addFormatter((text, from) -> SafeStream.on() ? FormattedCharSequence.forward("•".repeat(text.length()), Style.EMPTY) : null);
    }
}
