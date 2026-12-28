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
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** What 55N does while your own hands are drawn. */
public final class FirstPerson {
    private FirstPerson() {}

    public static void begin() {
        GlassRender.end();
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isInvisible() || !Glass.firstPersonGlass()) return;
        PlayerSkin skin = player.getSkin();
        GlassRender.begin(skin.body().texturePath(), skin.model() == PlayerModelType.SLIM);
    }

    public static void end() { GlassRender.end(); }

    /** Moves the pose for what is held; true if something else was drawn in its place. */
    public static boolean item(ItemStack stack, InteractionHand hand, PoseStack pose, SubmitNodeCollector collector, int light) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return false;
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        ItemDisplayContext context = arm == HumanoidArm.LEFT ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND
            : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND;
        ViewModel.adjust(player, context, pose);
        if (hand == InteractionHand.MAIN_HAND && ButterflyKnife.render(player, stack, context, pose, collector, light)) return true;
        TotemView.adjust(player, stack, context, pose);
        return false;
    }
}
