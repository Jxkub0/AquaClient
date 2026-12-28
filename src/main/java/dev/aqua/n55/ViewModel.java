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
import com.mojang.math.Axis;
import dev.aqua.Visuals;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Matrix4f;

public class ViewModel extends Nova {
    private static final float MOVE_STEP = 0.02F;
    public final NumberSetting rightX = this.add(new NumberSetting("Right X", "Moves the right hand's item left or right.", 0.0, -30.0, 30.0, 0.5));
    public final NumberSetting rightY = this.add(new NumberSetting("Right Y", "Moves the right hand's item down or up.", 0.0, -30.0, 30.0, 0.5));
    public final NumberSetting rightZ = this.add(new NumberSetting("Right Z", "Moves the right hand's item closer or further away.", 0.0, -30.0, 30.0, 0.5));
    public final NumberSetting leftX = this.add(new NumberSetting("Left X", "Moves the left hand's item left or right.", 0.0, -30.0, 30.0, 0.5));
    public final NumberSetting leftY = this.add(new NumberSetting("Left Y", "Moves the left hand's item down or up.", 0.0, -30.0, 30.0, 0.5));
    public final NumberSetting leftZ = this.add(new NumberSetting("Left Z", "Moves the left hand's item closer or further away.", 0.0, -30.0, 30.0, 0.5));
    public final NumberSetting scale = this.add(new NumberSetting("Scale", "How big held items are.", 100.0, 30.0, 200.0, 5.0).suffix("%"));
    public final NumberSetting tiltX = this.add(new NumberSetting("Tilt", "Tips held items forward or back.", 0.0, -180.0, 180.0, 5.0).suffix("°"));
    public final NumberSetting turnY = this.add(new NumberSetting("Turn", "Turns held items left or right.", 0.0, -180.0, 180.0, 5.0).suffix("°"));
    public final NumberSetting rollZ = this.add(new NumberSetting("Roll", "Rolls held items sideways.", 0.0, -180.0, 180.0, 5.0).suffix("°"));
    public final BooleanSetting spin = this.add(new BooleanSetting("Spin", "Keeps held items spinning round.", false));
    public final NumberSetting spinSpeed = this.add(new NumberSetting("Spin Speed", "Turns per second while spinning.", 0.5, 0.1, 3.0, 0.1));

    public ViewModel() {
        super(Visuals.Group.FIRST_PERSON, "View Model", "Move, turn, resize and spin the items in your hands.");
    }

    public static void adjust(LivingEntity entity, ItemDisplayContext context, PoseStack pose) {
        ViewModel module = Nova.get(ViewModel.class);
        if (module.isEnabled() && entity == mc.player && context.firstPerson()) {
            boolean left = context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
            double x = left ? module.leftX.get() : module.rightX.get();
            double y = left ? module.leftY.get() : module.rightY.get();
            double z = left ? module.leftZ.get() : module.rightZ.get();
            pose.translate(x * 0.02F, y * 0.02F, -z * 0.02F);
            float side = left ? -1.0F : 1.0F;
            pose.mulPose(new Matrix4f().rotation(Axis.YP.rotationDegrees(side * module.turnY.get().floatValue())));
            pose.mulPose(new Matrix4f().rotation(Axis.XP.rotationDegrees(module.tiltX.get().floatValue())));
            pose.mulPose(new Matrix4f().rotation(Axis.ZP.rotationDegrees(side * module.rollZ.get().floatValue())));
            if (module.spin.get()) {
                float degrees = (float)(System.nanoTime() / 1.0E9 * module.spinSpeed.get() * 360.0 % 360.0);
                pose.mulPose(new Matrix4f().rotation(Axis.YP.rotationDegrees(side * degrees)));
            }

            float s = module.scale.get().floatValue() / 100.0F;
            pose.scale(s, s, s);
        }
    }
}
