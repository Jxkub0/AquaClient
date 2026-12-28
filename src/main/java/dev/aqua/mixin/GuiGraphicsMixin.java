/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.aqua.MoreMods;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import org.joml.Vector2i;
import org.joml.Vector2ic;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.aqua.VanillaGlass;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Where the game's own buttons, slots and windows turn into glass. */
@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsMixin {
    @Inject(method = "blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V",
        at = @At("HEAD"), cancellable = true)
    private void aqua$sprite(RenderPipeline pipeline, Identifier sprite, int x, int y, int w, int h, int color, CallbackInfo ci) {
        if (VanillaGlass.sprite((GuiGraphicsExtractor) (Object) this, sprite, x, y, w, h, color)) ci.cancel();
    }

    @WrapOperation(method = "tooltip", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;positionTooltip(IIIIII)Lorg/joml/Vector2ic;"), require = 0)
    private Vector2ic aqua$scrolled(ClientTooltipPositioner positioner, int width, int height, int x, int y, int wide, int high, Operation<Vector2ic> original) {
        Vector2ic at = original.call(positioner, width, height, x, y, wide, high);
        int top = MoreMods.tooltip(at.y(), high, height);
        return top == at.y() ? at : new Vector2i(at.x(), top);
    }

    @WrapMethod(method = "blit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIIIII)V")
    private void aqua$window(RenderPipeline pipeline, Identifier texture, int x, int y, float u, float v, int w, int h, int srcW, int srcH,
                             int texW, int texH, int color, Operation<Void> blit) {
        if (VanillaGlass.containers()) {
            Identifier other = VanillaGlass.picture((GuiGraphicsExtractor) (Object) this, texture, x, y, u, v, w, h, texW, texH, w == srcW && h == srcH && color == -1);
            if (other == null) return;
            texture = other;
        }
        blit.call(pipeline, texture, x, y, u, v, w, h, srcW, srcH, texW, texH, color);
    }

    @ModifyVariable(method = "text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V", at = @At("HEAD"),
        argsOnly = true, ordinal = 2)
    private int aqua$ink(int color) { return VanillaGlass.ink(color); }
}
