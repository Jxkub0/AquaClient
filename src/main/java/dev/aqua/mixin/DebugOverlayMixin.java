/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import dev.aqua.Hooks;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DebugScreenOverlay.class)
public abstract class DebugOverlayMixin {
    @Inject(method = "extractLines", at = @At("HEAD"), cancellable = true, require = 0)
    private void aqua$glass(GuiGraphicsExtractor graphics, List<String> lines, boolean left, int width, CallbackInfo ci) {
        if (!Hooks.debug()) return;
        Hooks.debug(graphics, left);
        ci.cancel();
    }
}
