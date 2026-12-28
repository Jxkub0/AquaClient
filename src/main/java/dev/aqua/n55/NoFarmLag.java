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
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;

public class NoFarmLag extends Nova {
    private static NoFarmLag instance;
    public final BooleanSetting items = this.add(new BooleanSetting("Items", "Hides dropped items.", true));
    public final BooleanSetting xpOrbs = this.add(new BooleanSetting("XP Orbs", "Hides experience orbs.", true));
    public final BooleanSetting fallingBlocks = this.add(new BooleanSetting("Falling Blocks", "Hides falling sand, gravel and anvils.", true));
    public final BooleanSetting tnt = this.add(new BooleanSetting("TNT", "Hides lit TNT.", false));
    public final BooleanSetting pistons = this.add(new BooleanSetting("Piston Sounds", "Mutes pistons.", true));
    public final BooleanSetting noteBlocks = this.add(new BooleanSetting("Note Blocks", "Mutes note blocks.", false));
    public final BooleanSetting dispensers = this.add(new BooleanSetting("Dispenser Sounds", "Mutes dispensers, droppers and crafters.", true));

    public NoFarmLag() {
        super(Visuals.Group.WORLD, "No Farm Lag", "Hides items, XP and falling blocks and mutes farm noise.");
        instance = this;
    }

    public static boolean hides(Entity entity) {
        return instance != null && instance.isEnabled()
            ? instance.items.get() && entity instanceof ItemEntity
                || instance.xpOrbs.get() && entity instanceof ExperienceOrb
                || instance.fallingBlocks.get() && entity instanceof FallingBlockEntity
                || instance.tnt.get() && entity instanceof PrimedTnt
            : false;
    }

    public static boolean mutes(Identifier sound) {
        if (instance != null && instance.isEnabled()) {
            String path = sound.getPath();
            return instance.pistons.get() && path.startsWith("block.piston")
                || instance.noteBlocks.get() && path.startsWith("block.note_block")
                || instance.dispensers.get() && (path.startsWith("block.dispenser") || path.startsWith("block.crafter"));
        } else {
            return false;
        }
    }
}
