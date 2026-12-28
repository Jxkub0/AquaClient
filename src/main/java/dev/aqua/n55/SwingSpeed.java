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
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;

public class SwingSpeed extends Nova {
    public final NumberSetting speed = this.add(
        new NumberSetting("Speed", "How fast your hand swings. Under 100% is slower, over 100% is faster.", 100.0, 20.0, 300.0, 5.0).suffix("%")
    );
    public final BooleanSetting pickaxesOnly = this.add(new BooleanSetting("Pickaxes Only", "Only changes the swing while you hold a pickaxe.", true));

    public SwingSpeed() {
        super(Visuals.Group.FIRST_PERSON, "Swing Speed", "Changes how fast or slow your hand swings.");
    }

    public static int swingTicks(LivingEntity entity, int ticks) {
        SwingSpeed swing = Nova.get(SwingSpeed.class);
        if (swing.isEnabled() && entity == mc.player) {
            return swing.pickaxesOnly.get() && !entity.getMainHandItem().is(ItemTags.PICKAXES)
                ? ticks
                : Math.max(1, Math.round(ticks * 100.0F / swing.speed.get().floatValue()));
        } else {
            return ticks;
        }
    }
}
