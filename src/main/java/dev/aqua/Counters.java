/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.util.List;
import meteordevelopment.meteorclient.events.entity.player.AttackEntityEvent;
import meteordevelopment.meteorclient.events.entity.player.BreakBlockEvent;
import meteordevelopment.meteorclient.events.entity.player.PlaceBlockEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** How many of one kind of thing you carry, next to its picture. */
abstract class Supply extends HudVisual {
    private final Setting<Boolean> hide = flag("hide-at-none", "Leave it out while you have none.", false);
    private final Setting<Integer> low = count("warn-below", "Turns amber below this many.", 8, 0, 256);
    private final Item picture;
    private ItemStack icon;
    private String said = "0";
    private int count;
    private long at = -20;

    Supply(String name, String what, Item picture) {
        super(name, "How many " + what + " you carry.");
        this.picture = picture;
        Pill.spot(this);
    }

    abstract boolean counts(ItemStack stack);

    private void look() {
        long now = HudOverlay.stamp();
        if (now - at < 4 && now >= at) return;
        at = now;
        int n = 0;
        if (mc.player != null) {
            var inventory = mc.player.getInventory();
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                ItemStack s = inventory.getItem(i);
                if (!s.isEmpty() && counts(s)) n += s.getCount();
            }
        }
        if (n != count) said = String.valueOf(count = n);
    }

    @Override float width(Glass p, boolean preview) {
        look();
        return 44 + p.textWidth(said, 14);
    }

    @Override float height(boolean preview) { return !preview && hide.get() && count == 0 ? 0 : Pill.H; }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        if (icon == null) icon = new ItemStack(picture);
        panel(p, x, y, w, h, h / 2);
        item(p, icon, x + 10, y + 5, 16, false);
        HudOverlay.text(p, said, x + 32, y + h / 2, 14, count == 0 ? Theme.WARN : count < low.get() ? Theme.AMBER : Theme.text());
    }

    private static boolean heals(ItemStack stack) {
        var potion = stack.get(DataComponents.POTION_CONTENTS);
        if (potion == null) return false;
        for (var effect : potion.getAllEffects()) if (effect.is(MobEffects.INSTANT_HEALTH) || effect.is(MobEffects.REGENERATION)) return true;
        return false;
    }

    static List<Visual> all() {
        return List.of(
            new Supply("arrow-counter", "arrows", Items.ARROW) {
                @Override boolean counts(ItemStack s) { return s.is(Items.ARROW) || s.is(Items.SPECTRAL_ARROW) || s.is(Items.TIPPED_ARROW); }
            },
            new Supply("pearl-counter", "ender pearls", Items.ENDER_PEARL) {
                @Override boolean counts(ItemStack s) { return s.is(Items.ENDER_PEARL); }
            },
            new Supply("golden-apple-counter", "golden apples", Items.GOLDEN_APPLE) {
                @Override boolean counts(ItemStack s) { return s.is(Items.GOLDEN_APPLE) || s.is(Items.ENCHANTED_GOLDEN_APPLE); }
            },
            new Supply("healing-counter", "healing potions", Items.SPLASH_POTION) {
                @Override boolean counts(ItemStack s) { return heals(s); }
            },
            new Supply("crystal-counter", "end crystals", Items.END_CRYSTAL) {
                @Override boolean counts(ItemStack s) { return s.is(Items.END_CRYSTAL); }
            },
            new Supply("bottle-counter", "bottles o' enchanting", Items.EXPERIENCE_BOTTLE) {
                @Override boolean counts(ItemStack s) { return s.is(Items.EXPERIENCE_BOTTLE); }
            },
            new Supply("rocket-counter", "firework rockets", Items.FIREWORK_ROCKET) {
                @Override boolean counts(ItemStack s) { return s.is(Items.FIREWORK_ROCKET); }
            },
            new Supply("food-counter", "pieces of food", Items.COOKED_BEEF) {
                @Override boolean counts(ItemStack s) { return s.has(DataComponents.FOOD); }
            },
            new Supply("torch-counter", "torches", Items.TORCH) {
                @Override boolean counts(ItemStack s) { return s.is(Items.TORCH); }
            },
            new Supply("block-counter", "building blocks", Items.STONE_BRICKS) {
                @Override boolean counts(ItemStack s) { return s.getItem() instanceof BlockItem block && block.getBlock().defaultBlockState().canOcclude(); }
            });
    }
}

/** Counts something while it is on, and starts over when it is switched on again. */
abstract class Tally extends Pill {
    int count;

    Tally(String name, String label, String description) { super(name, label, 2, description + " Starts over when switched on."); }

    @Override public void onActivate() { count = 0; }

    @Override String now() { return String.valueOf(count); }

    static List<Visual> tallies() { return List.of(new HitTally(), new BreakTally(), new PlaceTally(), new JumpTally(), new DeathTally(), new WayTally()); }
}

final class HitTally extends Tally {
    HitTally() { super("hit-counter", "Hits", "How often you have hit something."); }

    @EventHandler
    private void onHit(AttackEntityEvent event) { count++; }
}

final class BreakTally extends Tally {
    BreakTally() { super("broken-blocks", "Broken", "How many blocks you have broken."); }

    @EventHandler
    private void onBreak(BreakBlockEvent event) { count++; }
}

final class PlaceTally extends Tally {
    PlaceTally() { super("placed-blocks", "Placed", "How many blocks you have placed."); }

    @EventHandler
    private void onPlace(PlaceBlockEvent event) { count++; }
}

final class JumpTally extends Tally {
    private boolean stood;

    JumpTally() { super("jump-counter", "Jumps", "How often you have jumped."); }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null) return;
        if (stood && !mc.player.onGround() && mc.player.getDeltaMovement().y > 0.2 && mc.options.keyJump.isDown()) count++;
        stood = mc.player.onGround();
    }
}

final class DeathTally extends Tally {
    private boolean dead;

    DeathTally() { super("death-counter", "Deaths", "How often you have died."); }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        boolean now = mc.player != null && mc.player.isDeadOrDying();
        if (now && !dead) count++;
        dead = now;
    }
}

final class WayTally extends Tally {
    private Vec3 before;
    private double way;

    WayTally() { super("travel-distance", "Travelled", "How far you have come."); }

    @Override public void onActivate() {
        way = 0;
        before = null;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null) return;
        Vec3 here = mc.player.position();
        double step = before == null ? 0 : Math.hypot(here.x - before.x, here.z - before.z);
        // A teleport is no way travelled.
        if (step < 20) way += step;
        before = here;
    }

    @Override String now() { return way < 1000 ? Math.round(way) + " m" : Readouts.say("%.2f km", way / 1000); }
}
