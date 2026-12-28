/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.aqua.Tweaks;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.ToggleKeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Toggle Sprint and Toggle Sneak. */
@Mixin(ToggleKeyMapping.class)
public abstract class ToggleKeyMixin {
    @ModifyExpressionValue(method = {"shouldSetOnIngameFocus", "setDown", "release", "shouldRestoreStateOnScreenClosed"},
        at = @At(value = "INVOKE", target = "Ljava/util/function/BooleanSupplier;getAsBoolean()Z"))
    private boolean aqua$toggles(boolean vanilla) { return vanilla || Tweaks.toggles((KeyMapping) (Object) this); }
}
