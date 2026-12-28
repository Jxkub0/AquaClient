/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import dev.aqua.Panic;
import dev.aqua.SafeStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The frosted glass behind chests, if wanted, and Fake Vanilla: no buttons that only a modded game has. */
@Mixin(Screen.class)
public abstract class ScreenMixin {
    @Inject(method = "extractTransparentBackground", at = @At("HEAD"))
    private void aqua$frost(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if ((Object) this instanceof AbstractContainerScreen<?> && SafeStream.frosts()
            && Minecraft.getInstance().options.getMenuBackgroundBlurriness() >= 1) graphics.blurBeforeThisStratum();
    }

    @Inject(method = {"init(II)V", "resize"}, at = @At("TAIL"))
    private void aqua$tidy(CallbackInfo ci) { if (Panic.clean()) Panic.tidy((Screen) (Object) this, false); }
}
