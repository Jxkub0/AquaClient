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

import com.mojang.blaze3d.vertex.PoseStack;
import dev.aqua.Visuals;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class TotemView extends Nova {
    private static final float MOVE_STEP = 0.02F;
    public final NumberSetting size = this.add(new NumberSetting("Size", "How big the totem in your hand is.", 100.0, 20.0, 300.0, 5.0).suffix("%"));
    public final NumberSetting moveX = this.add(
        new NumberSetting("Left/Right", "Moves the totem left (below 0) or right (above 0) in your view.", 0.0, -20.0, 20.0, 0.5)
    );
    public final NumberSetting moveY = this.add(
        new NumberSetting("Up/Down", "Moves the totem down (below 0) or up (above 0) in your view.", 0.0, -20.0, 20.0, 0.5)
    );
    public final NumberSetting moveZ = this.add(
        new NumberSetting("Forward/Back", "Moves the totem away from you (above 0) or closer (below 0).", 0.0, -20.0, 20.0, 0.5)
    );

    public TotemView() {
        super(Visuals.Group.FIRST_PERSON, "Totem View", "Makes the totem in your hand bigger or smaller and moves it around your view.");
    }

    public static void adjust(LivingEntity entity, ItemStack stack, ItemDisplayContext context, PoseStack pose) {
        TotemView module = Nova.get(TotemView.class);
        if (module.isEnabled() && entity == mc.player && context.firstPerson() && stack.is(Items.TOTEM_OF_UNDYING)) {
            pose.translate(module.moveX.get() * 0.02F, module.moveY.get() * 0.02F, -module.moveZ.get() * 0.02F);
            float scale = module.size.get().floatValue() / 100.0F;
            pose.scale(scale, scale, scale);
        }
    }
}
