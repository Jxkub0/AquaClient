/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.n55;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;

/** What Meteor's Storage ESP goes through: the block entities around you, kept for a moment, without those out of view. */
public final class StorageScan {
    /** A new chest shows up after a quarter of a second at the latest. */
    private static final int KEPT_TICKS = 5;
    private static final List<BlockEntity> KNOWN = new ArrayList<>(), SEEN = new ArrayList<>();
    private static ClientLevel level;
    private static int at = -KEPT_TICKS;

    private StorageScan() {}

    /** everything: also what is behind you, as lines lead there. */
    public static List<BlockEntity> of(Supplier<Iterable<BlockEntity>> all, boolean everything) {
        ClientLevel here = Minecraft.getInstance().level;
        if (level != here || Seen.tick() - at >= KEPT_TICKS) {
            level = here;
            at = Seen.tick();
            KNOWN.clear();
            for (BlockEntity block : all.get()) KNOWN.add(block);
        }
        SEEN.clear();
        for (int i = 0; i < KNOWN.size(); i++) {
            BlockEntity block = KNOWN.get(i);
            BlockPos pos = block.getBlockPos();
            if (!block.isRemoved() && (everything || WorldProjection.sees(pos.getX() - 1, pos.getY() - 1, pos.getZ() - 1, pos.getX() + 2, pos.getY() + 2, pos.getZ() + 2)))
                SEEN.add(block);
        }
        return SEEN;
    }

    /** Lets go of a world that was left. */
    static void forget() {
        KNOWN.clear();
        SEEN.clear();
        level = null;
    }
}
