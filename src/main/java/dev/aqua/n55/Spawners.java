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

import dev.aqua.mixin.BaseSpawnerAccessor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.SpawnData;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;

public final class Spawners {
    private Spawners() {
    }

    public static String mobName(ClientLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof SpawnerBlockEntity spawner) {
            SpawnData data = ((BaseSpawnerAccessor)spawner.getSpawner()).aqua$getNextSpawnData();
            return data == null ? null : data.entityToSpawn().getString("id").map(Spawners::readable).filter(s -> !s.isEmpty()).orElse(null);
        } else {
            return null;
        }
    }

    private static String readable(String id) {
        String path = id.substring(id.indexOf(58) + 1);
        StringBuilder out = new StringBuilder();

        for (String word : path.split("_")) {
            if (!word.isEmpty()) {
                if (!out.isEmpty()) {
                    out.append(' ');
                }

                out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
            }
        }

        return out.toString();
    }
}
