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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class LootEsp extends Nova {
    private static final int GOLD = 0xFFFFC23D;
    /** More names than this at once could not be read anyway. */
    private static final int MAX_NAMES = 40;
    private static final Set<Item> VALUABLE = Set.of(
        Items.DIAMOND, Items.DIAMOND_BLOCK, Items.NETHERITE_INGOT, Items.NETHERITE_SCRAP, Items.NETHERITE_BLOCK,
        Items.ANCIENT_DEBRIS, Items.TOTEM_OF_UNDYING, Items.ELYTRA, Items.ENCHANTED_GOLDEN_APPLE, Items.GOLDEN_APPLE,
        Items.END_CRYSTAL, Items.RESPAWN_ANCHOR, Items.NETHER_STAR, Items.BEACON, Items.HEAVY_CORE, Items.MACE, Items.TRIDENT,
        Items.SPAWNER, Items.EMERALD_BLOCK, Items.GOLD_BLOCK, Items.NETHERITE_SWORD, Items.NETHERITE_PICKAXE,
        Items.NETHERITE_AXE, Items.NETHERITE_SHOVEL, Items.NETHERITE_HOE, Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE,
        Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS, Items.DIAMOND_SWORD, Items.DIAMOND_PICKAXE, Items.DIAMOND_AXE,
        Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS, Items.ENCHANTED_BOOK,
        Items.EXPERIENCE_BOTTLE);
    public final BooleanSetting onlyValuable = this.add(new BooleanSetting("Only Valuable", "Only diamonds, netherite, totems, gear and the like.", false));
    public final ColorSetting color = this.add(new ColorSetting("Item Color", "Color of ordinary items; valuable ones are gold.", 0xD8DCE6));
    public final BooleanSetting boxes = this.add(new BooleanSetting("Boxes", "Draws a box round each item.", true));
    public final BooleanSetting names = this.add(new BooleanSetting("Names", "Shows each item's name, count and distance.", true));
    public final BooleanSetting tracers = this.add(new BooleanSetting("Tracers", "Draws a line from your crosshair to each item.", false));
    public final NumberSetting range = this.add(new NumberSetting("Range", "How far away items are shown.", 48.0, 8.0, 128.0, 4.0).suffix(" blocks"));

    public LootEsp() {
        super(Visuals.Group.WORLD, "Loot ESP", "Shows dropped items through walls, with valuable ones in gold.");
    }

    private static boolean valuable(ItemStack stack) {
        return VALUABLE.contains(stack.getItem())
            || stack.isEnchanted()
            || stack.getItem() instanceof BlockItem block && block.getBlock() instanceof ShulkerBoxBlock;
    }

    private int colorOf(ItemStack stack) { return valuable(stack) ? GOLD : this.color.get(); }

    private List<ItemEntity> items() {
        double max = this.range.get() * this.range.get();
        List<ItemEntity> found = new ArrayList<>();
        for (Entity entity : mc.level.entitiesForRendering())
            if (entity instanceof ItemEntity item && entity.distanceToSqr(mc.player) <= max
                && (!this.onlyValuable.get() || valuable(item.getItem()))) found.add(item);
        return found;
    }

    private static AABB box(ItemEntity item, float partialTick) { return WorldOverlay.lerpedBox(item, partialTick).inflate(0.08); }

    @Override
    void render(WorldOverlay.Frame frame) {
        if (!this.boxes.get() && !this.tracers.get()) return;
        for (ItemEntity item : this.items()) {
            int c = this.colorOf(item.getItem());
            AABB box = box(item, frame.partialTick);
            if (this.boxes.get()) {
                frame.fill(box, c, 0.18F);
                frame.edges(box, 1.25F, WorldOverlay.alpha(c, 0.9F));
            }
            if (this.tracers.get()) frame.tracer(box.getCenter(), 1.0F, WorldOverlay.alpha(c, 0.7F));
        }
    }

    @Override
    void labels(WorldOverlay.Frame frame) {
        if (!this.names.get()) return;
        List<ItemEntity> items = this.items();
        items.sort(Comparator.comparingDouble(item -> item.distanceToSqr(mc.player)));
        // The nearest last, so on top.
        for (ItemEntity item : items.subList(0, Math.min(MAX_NAMES, items.size())).reversed()) {
            AABB box = box(item, frame.partialTick);
            Vec3 center = box.getCenter();
            if (!frame.project(center.x, box.maxY + 0.1, center.z) || !frame.onScreen(0.0F)) continue;
            ItemStack stack = item.getItem();
            String name = stack.getHoverName().getString() + (stack.getCount() > 1 ? " x" + stack.getCount() : "");
            frame.label(name, Math.round(item.distanceTo(mc.player)) + "m", frame.sx, frame.sy, this.colorOf(stack));
        }
    }
}
