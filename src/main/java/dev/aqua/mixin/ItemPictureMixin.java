/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.aqua.Hooks;
import java.util.Optional;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemStack.class)
public abstract class ItemPictureMixin {
    @ModifyReturnValue(method = "getTooltipImage", at = @At("RETURN"), require = 0)
    private Optional<TooltipComponent> aqua$picture(Optional<TooltipComponent> vanilla) {
        if (vanilla.isPresent()) return vanilla;
        TooltipComponent own = Hooks.picture((ItemStack) (Object) this);
        return own == null ? vanilla : Optional.of(own);
    }
}
