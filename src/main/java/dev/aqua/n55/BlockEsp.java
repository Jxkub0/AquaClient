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

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public class BlockEsp extends EspModule {
    public BlockEsp() { super("Block ESP", "Shows any blocks you pick through walls: ores, spawners and more.", defaults()); }

    private static Map<Block, Integer> defaults() {
        Map<Block, Integer> colors = new LinkedHashMap<>();
        colors.put(Blocks.DIAMOND_ORE, 0x4DE8E0);
        colors.put(Blocks.DEEPSLATE_DIAMOND_ORE, 0x4DE8E0);
        colors.put(Blocks.ANCIENT_DEBRIS, 0xC2703D);
        colors.put(Blocks.EMERALD_ORE, 0x34D399);
        colors.put(Blocks.DEEPSLATE_EMERALD_ORE, 0x34D399);
        colors.put(Blocks.SPAWNER, 0xF05A5A);
        return colors;
    }
}
