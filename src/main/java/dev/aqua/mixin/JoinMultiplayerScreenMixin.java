/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import dev.aqua.Panic;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fake Vanilla: leaves out the account and proxy lines. The method is the one Meteor's mixin adds, so this has to come after it. */
@Mixin(value = JoinMultiplayerScreen.class, priority = 1500)
public abstract class JoinMultiplayerScreenMixin {
    @Inject(method = "extractRenderState", require = 0, cancellable = true, at = @At(value = "INVOKE", shift = At.Shift.AFTER,
        target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"))
    private void aqua$plain(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) { if (Panic.clean()) ci.cancel(); }
}
