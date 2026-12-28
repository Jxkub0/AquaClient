/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Where a chest or any other window is. */
@Mixin(AbstractContainerScreen.class)
public interface WindowAccessor {
    @Accessor("leftPos") int aqua$left();
    @Accessor("topPos") int aqua$top();
    @Accessor("imageWidth") int aqua$width();
    @Accessor("imageHeight") int aqua$height();
    @Accessor("titleLabelX") int aqua$title();
}
