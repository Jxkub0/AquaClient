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
import dev.aqua.Panic;
import dev.aqua.Quality;
import dev.aqua.SafeStream;
import dev.aqua.VanillaGlass;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The frosted glass behind chests, if wanted, and Fake Vanilla: no buttons that only a modded game has. */
@Mixin(Screen.class)
public abstract class ScreenMixin {
    @Inject(method = "extractTransparentBackground", at = @At("HEAD"), cancellable = true)
    private void aqua$frost(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (!((Object) this instanceof WindowAccessor window)) return;
        boolean glass = VanillaGlass.containers();
        if ((glass && Quality.blursWindows() || SafeStream.frosts()) && !Quality.dropped() && Minecraft.getInstance().options.getMenuBackgroundBlurriness() >= 1)
            graphics.blurBeforeThisStratum();
        if (!glass) return;
        Screen screen = (Screen) (Object) this;
        graphics.fillGradient(0, 0, screen.width, screen.height, 0x50101820, 0x68101820);
        VanillaGlass.window(graphics, window.aqua$left(), window.aqua$top(), window.aqua$width(), window.aqua$height());
        ci.cancel();
    }

    @Inject(method = "extractBlurredBackground", at = @At("HEAD"), cancellable = true)
    private void aqua$noBlur(GuiGraphicsExtractor graphics, CallbackInfo ci) { if (Quality.dropped()) ci.cancel(); }

    @Inject(method = {"init(II)V", "resize"}, at = @At("TAIL"))
    private void aqua$tidy(CallbackInfo ci) {
        if (Panic.clean()) Panic.tidy((Screen) (Object) this, false);
        EditBox field = Hooks.searchField((Screen) (Object) this);
        if (field != null) addRenderableWidget(field);
    }

    @Shadow protected abstract <T extends GuiEventListener & Renderable & NarratableEntry> T addRenderableWidget(T widget);

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("TAIL"), require = 0)
    private void aqua$over(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) { Hooks.over(graphics, (Screen) (Object) this); }

    @ModifyReturnValue(method = "getTooltipFromItem", at = @At("RETURN"), require = 0)
    private static List<Component> aqua$tips(List<Component> lines, Minecraft mc, ItemStack stack) { return Hooks.tooltip(stack, lines); }
}
