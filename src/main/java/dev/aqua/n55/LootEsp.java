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
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.ShulkerBoxBlock;

public class LootEsp extends Nova {
    private static final int GOLD = 0xFFFFC23D;
    private static final Comparator<Loot> FARTHEST = Comparator.comparingDouble(l -> -l.distance);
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

    /** An item and what its tag says, worked out once a tick. */
    private record Loot(ItemEntity item, String name, String detail, int color, double distance) {}

    private final List<Loot> loot = new ArrayList<>();
    private int made = -1;

    /** Farthest first, so the nearest ends up on top. */
    private List<Loot> loot() {
        if (this.made == Seen.tick()) return this.loot;
        this.made = Seen.tick();
        this.loot.clear();
        double max = this.range.get() * this.range.get();
        List<ItemEntity> all = Seen.items();
        for (int i = 0; i < all.size(); i++) {
            ItemEntity item = all.get(i);
            ItemStack stack = item.getItem();
            double distance = item.distanceToSqr(mc.player);
            if (distance > max || this.onlyValuable.get() && !valuable(stack)) continue;
            String name = !this.names.get() ? "" : stack.getHoverName().getString() + (stack.getCount() > 1 ? " x" + stack.getCount() : "");
            this.loot.add(new Loot(item, name, name.isEmpty() ? "" : Math.round(Math.sqrt(distance)) + "m", this.colorOf(stack), distance));
        }
        this.loot.sort(FARTHEST);
        return this.loot;
    }

    @Override
    void onSettingChanged(Option<?> option) { this.made = -1; }

    @Override
    void onDisable() {
        this.loot.clear();
        this.made = -1;
    }

    @Override
    void render(WorldOverlay.Frame frame) {
        if (!this.boxes.get() && !this.tracers.get()) return;
        List<Loot> items = this.loot();
        for (int i = 0; i < items.size(); i++) {
            Loot loot = items.get(i);
            if (loot.item.isRemoved()) continue;
            frame.take(loot.item, 0.08);
            if (this.boxes.get() && frame.sees()) {
                frame.fill(loot.color, 0.18F);
                frame.edges(1.25F, WorldOverlay.alpha(loot.color, 0.9F));
            }
            if (this.tracers.get()) frame.tracer(1.0F, WorldOverlay.alpha(loot.color, 0.7F));
        }
    }

    @Override
    void labels(WorldOverlay.Frame frame) {
        if (!this.names.get()) return;
        List<Loot> items = this.loot();
        for (int i = Math.max(0, items.size() - MAX_NAMES); i < items.size(); i++) {
            Loot loot = items.get(i);
            if (loot.item.isRemoved()) continue;
            frame.take(loot.item, 0.08);
            if (!frame.project((frame.x0 + frame.x1) / 2.0, frame.y1 + 0.1, (frame.z0 + frame.z1) / 2.0) || !frame.onScreen(0.0F)) continue;
            frame.label(loot.name, loot.detail, frame.sx, frame.sy, loot.color);
        }
    }
}
