/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import dev.aqua.AquaMenu;
import dev.aqua.Panic;
import dev.aqua.QuickSearch;
import dev.aqua.SafeMode;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Applied before Meteor's mixin of the same method, so the panic key is handled before Meteor's binds. */
@Mixin(value = KeyboardHandler.class, priority = 500)
public abstract class KeyboardHandlerMixin {
    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void aqua$panicKey(long window, int action, KeyEvent event, CallbackInfo ci) {
        if (action == InputConstants.RELEASE) Panic.released(event);
        if (action == InputConstants.PRESS && (Panic.pressed(event) || SafeMode.pressed(event) || AquaMenu.pressed(event) || QuickSearch.pressed(event))) ci.cancel();
    }
}
