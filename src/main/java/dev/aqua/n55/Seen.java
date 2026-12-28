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
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;

/**
 * The entities the ESPs choose from, looked for once a tick instead of once a frame by each of them, and only while
 * one of them asks. Entities can be gone by the time they are drawn, so ask isRemoved.
 */
final class Seen {
    private static final List<LivingEntity> LIVING = new ArrayList<>();
    private static final List<ItemEntity> ITEMS = new ArrayList<>();
    private static ClientLevel level;
    private static int now, seen = -1;

    private Seen() {}

    /** The tick this is; what was worked out in an earlier one is old. */
    static int tick() { return now; }

    static void ticked() {
        now++;
        if (seen >= now - 1 || LIVING.isEmpty() && ITEMS.isEmpty()) return;
        // Nobody asks any more.
        LIVING.clear();
        ITEMS.clear();
        level = null;
    }

    private static void look() {
        ClientLevel here = Minecraft.getInstance().level;
        if (seen == now && level == here) return;
        seen = now;
        level = here;
        LIVING.clear();
        ITEMS.clear();
        if (here == null) return;
        for (Entity entity : here.entitiesForRendering())
            if (entity instanceof LivingEntity living) {
                if (!(entity instanceof ArmorStand)) LIVING.add(living);
            } else if (entity instanceof ItemEntity item) ITEMS.add(item);
    }

    /** Players and mobs, without armor stands. */
    static List<LivingEntity> living() {
        look();
        return LIVING;
    }

    static List<ItemEntity> items() {
        look();
        return ITEMS;
    }
}
