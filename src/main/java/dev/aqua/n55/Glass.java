/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 *
 * Ported from 55N Client with its author's permission.
 */
package dev.aqua.n55;

import dev.aqua.Visuals;
import dev.aqua.mixin.GameRendererAccessor;
import dev.aqua.mixin.GuiRendererAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.world.entity.Avatar;

public class Glass extends Nova {
    public final BooleanSetting self = this.add(new BooleanSetting("Self", "Turns you into glass.", true));
    public final BooleanSetting others = this.add(new BooleanSetting("Other Players", "Turns other players into glass.", true));
    public final BooleanSetting armor = this.add(new BooleanSetting("Armor", "Glass players' armor, cape and elytra turn to glass too.", true));
    public final BooleanSetting items = this.add(new BooleanSetting("Items", "Items in hands, on the ground and in frames turn to glass.", true));
    public final BooleanSetting inventory = this.add(new BooleanSetting("Inventory", "Items in your hotbar and inventory turn to glass.", false));
    public final ColorSetting color = this.add(new ColorSetting("Glass Color", "Color of the glass.", 14872063));

    public Glass() {
        super(Visuals.Group.MODELS, "Glass", "Players, their armor and all items made of clear glass with glowing edges. Only you can see it.");
    }

    public static Glass get() {
        return Nova.get(Glass.class);
    }

    @Override
    public boolean isEnabled() { return super.isEnabled() && GlassRender.usable(); }

    @Override
    void onEnable() {
        super.onEnable();
        refreshInventory();
    }

    @Override
    void onDisable() {
        super.onDisable();
        refreshInventory();
    }

    @Override
    void onSettingChanged(Option<?> setting) {
        super.onSettingChanged(setting);
        if (setting == this.inventory || setting == this.color || setting == this.items) {
            refreshInventory();
        }
    }

    private static void refreshInventory() {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (mc.gameRenderer == null) return;
            GuiRendererAccessor gui = (GuiRendererAccessor) ((GameRendererAccessor) mc.gameRenderer).aqua$guiRenderer();
            gui.aqua$invalidateItemAtlas();
            gui.aqua$oversizedItemRenderers().values().forEach(PictureInPictureRenderer::close);
            gui.aqua$oversizedItemRenderers().clear();
        });
    }

    public static boolean appliesTo(Avatar avatar) {
        Glass glass = get();
        return !glass.isEnabled() ? false : avatar == Minecraft.getInstance().player ? glass.self.get() : glass.others.get();
    }

    public static boolean firstPersonGlass() {
        Glass glass = get();
        return glass.isEnabled() && glass.self.get();
    }

    public static int tint() {
        return get().color.get() | 0xFF000000;
    }
}
