/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import dev.aqua.SlotMods;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Nice to have: another mod that rewrites the slots only costs us their colors. */
@Mixin(AbstractContainerScreen.class)
public abstract class ContainerScreenMixin {
    @Shadow protected Slot hoveredSlot;
    @Shadow @Final protected int imageWidth;
    @Shadow @Final protected int imageHeight;
    @Shadow @Final protected AbstractContainerMenu menu;

    @Inject(method = "extractSlot", at = @At("HEAD"), require = 0)
    private void aqua$behind(GuiGraphicsExtractor graphics, Slot slot, int mouseX, int mouseY, CallbackInfo ci) { SlotMods.behind(graphics, slot, hoveredSlot); }

    @Inject(method = "extractSlot", at = @At("TAIL"), require = 0)
    private void aqua$over(GuiGraphicsExtractor graphics, Slot slot, int mouseX, int mouseY, CallbackInfo ci) { SlotMods.over(graphics, slot); }

    @Inject(method = "extractSlots", at = @At("TAIL"), require = 0)
    private void aqua$above(GuiGraphicsExtractor graphics, int mouseX, int mouseY, CallbackInfo ci) { SlotMods.above(graphics, menu, hoveredSlot, imageWidth, imageHeight); }
}
