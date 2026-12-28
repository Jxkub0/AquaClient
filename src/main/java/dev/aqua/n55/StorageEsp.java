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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ShulkerBoxBlock;

public class StorageEsp extends EspModule {
    public StorageEsp() { super("Storage ESP", "Shows storage through walls: chests, barrels, shulkers and more.", defaults()); }

    private static Map<Block, Integer> defaults() {
        Map<Block, Integer> colors = new LinkedHashMap<>();
        colors.put(Blocks.CHEST, 0xFFA931);
        colors.put(Blocks.TRAPPED_CHEST, 0xF05A5A);
        colors.put(Blocks.ENDER_CHEST, 0xA855F7);
        colors.put(Blocks.BARREL, 0xC08A4A);
        for (Block block : BuiltInRegistries.BLOCK) if (block instanceof ShulkerBoxBlock) colors.put(block, 0xF472B6);
        return colors;
    }
}
