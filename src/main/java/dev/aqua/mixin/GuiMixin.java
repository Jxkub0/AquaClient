/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import dev.aqua.AquaClient;
import dev.aqua.Keys;
import dev.aqua.Panic;
import dev.aqua.VanillaGlass;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class GuiMixin {
    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void aqua$replaceMeteor(Screen screen, CallbackInfo ci) {
        // Matched by name: no compile dependency on Meteor.
        if (screen != null && screen.getClass().getName().equals("meteordevelopment.meteorclient.gui.screens.ModulesScreen")) {
            ci.cancel();
            // The panic key keeps the menu closed until it is pressed again.
            if (Panic.hidden()) return;
            ((Gui) (Object) this).setScreen(AquaClient.screen());
            return;
        }
        Keys.screen(screen);
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void aqua$begin(DeltaTracker delta, boolean level, boolean loaded, CallbackInfo ci) { VanillaGlass.begin(); }
}
