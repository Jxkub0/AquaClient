/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.aqua.VanillaGlass;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTextTooltip;
import net.minecraft.util.FormattedCharSequence;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClientTextTooltip.class)
public abstract class TooltipTextMixin {
    @ModifyExpressionValue(method = {"getWidth", "extractText"}, at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
        target = "Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTextTooltip;text:Lnet/minecraft/util/FormattedCharSequence;"))
    private FormattedCharSequence aqua$lettering(FormattedCharSequence text) { return VanillaGlass.lettering(text); }
}
