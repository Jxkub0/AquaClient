/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 *
 * Ported from 55N Client with its author's permission.
 */
package dev.aqua.n55.knife;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public enum KnifeSkin {
    CUSTOM("Custom", 0, 0, null),
    MATCH_SWORD("Match Sword", 0, 0, null),
    WOOD("Wood", 5913890, 12096098, Items.WOODEN_SWORD),
    STONE("Stone", 4079168, 10132124, Items.STONE_SWORD),
    COPPER("Copper", 5913890, 14713934, Items.COPPER_SWORD),
    IRON("Iron", 2763825, 14212322, Items.IRON_SWORD),
    GOLD("Gold", 8016916, 16767334, Items.GOLDEN_SWORD),
    DIAMOND("Diamond", 1331535, 7336678, Items.DIAMOND_SWORD),
    NETHERITE("Netherite", 2301473, 6182240, Items.NETHERITE_SWORD);

    private final String label;
    private final int grip;
    private final int blade;
    private final Item sword;

    KnifeSkin(String label, int grip, int blade, Item sword) {
        this.label = label;
        this.grip = grip;
        this.blade = blade;
        this.sword = sword;
    }

    public String label() {
        return this.label;
    }

    public static String[] labels() {
        KnifeSkin[] all = values();
        String[] labels = new String[all.length];

        for (int i = 0; i < all.length; i++) {
            labels[i] = all[i].label;
        }

        return labels;
    }

    public static KnifeSkin byLabel(String label) {
        for (KnifeSkin skin : values()) {
            if (skin.label.equals(label)) {
                return skin;
            }
        }

        return CUSTOM;
    }

    public KnifeSkin resolve(ItemStack held) {
        if (this != MATCH_SWORD) {
            return this;
        }

        for (KnifeSkin skin : values()) {
            if (skin.sword != null && held.is(skin.sword)) {
                return skin;
            }
        }

        return CUSTOM;
    }

    public boolean hasColors() {
        return this.sword != null;
    }

    public int grip() {
        return this.grip;
    }

    public int blade() {
        return this.blade;
    }
}
