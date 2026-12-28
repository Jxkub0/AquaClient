/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import dev.aqua.mixin.FishingHookAccessor;
import java.util.List;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Says something once when it becomes so, and again only after it was not so for a while. */
abstract class Alert extends Tweak {
    private final Setting<Boolean> sound = flag("sound", "With a soft chime.", true);
    private boolean told;
    private int ticks;
    private final int every;

    Alert(String name, String description) { this(name, description, 10); }

    Alert(String name, String description, int every) {
        super(Visuals.Group.INTERFACE, name, description);
        this.every = every;
    }

    /** What to say now, or null if all is well. */
    abstract String now();

    @Override public void onActivate() { told = false; }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (++ticks % every != 0 || mc.player == null || mc.level == null || mc.player.isDeadOrDying() || Panic.hidden()) return;
        String says = now();
        if (says != null && !told) {
            Toasts.alert(name, says, 3500);
            if (sound.get()) chime(1.2f);
        }
        told = says != null;
    }

    static void chime(float pitch) {
        net.minecraft.client.Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME.value(), pitch, 0.6f));
    }

    static List<Visual> all() {
        return List.of(
            new Alert("health-alert", "Tells you when your health is low.", 2) {
                private final Setting<Double> below = number("below-hearts", "From how many hearts down.", 3, 0.5, 10);
                @Override String now() { return mc.player.getHealth() <= below.get() * 2 ? "Low health" : null; }
            },
            new Alert("hunger-alert", "Tells you when you should eat.") {
                private final Setting<Integer> below = count("below", "From this much food down, 20 is full.", 7, 1, 19);
                @Override String now() { return mc.player.getFoodData().getFoodLevel() <= below.get() ? "You are hungry" : null; }
            },
            new Alert("air-alert", "Tells you when you run out of air.", 4) {
                private final Setting<Integer> below = count("below-seconds", "From how many seconds down.", 5, 1, 14);
                @Override String now() { return mc.player.getAirSupply() < below.get() * 20 ? "Running out of air" : null; }
            },
            new Alert("durability-alert", "Tells you before a tool or a piece of armor breaks.") {
                private final Setting<Integer> below = count("below-percent", "From how many percent down.", 8, 1, 50);
                @Override String now() {
                    for (EquipmentSlot slot : EquipmentSlot.VALUES) {
                        ItemStack worn = mc.player.getItemBySlot(slot);
                        if (worn.isDamageableItem() && Readouts.left(worn) * 100 < below.get()) return worn.getItemName().getString() + " is about to break";
                    }
                    return null;
                }
            },
            new Alert("totem-alert", "Tells you when your off hand has no totem, while you still carry one.") {
                @Override String now() {
                    if (mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING) || mc.player.getMainHandItem().is(Items.TOTEM_OF_UNDYING)) return null;
                    for (int i = 0; i < 36; i++) if (mc.player.getInventory().getItem(i).is(Items.TOTEM_OF_UNDYING)) return "No totem in your hand";
                    return null;
                }
            },
            new Alert("effect-alert", "Tells you when a potion effect is about to end.") {
                private final Setting<Integer> below = count("below-seconds", "From how many seconds down.", 10, 2, 60);
                @Override String now() {
                    for (MobEffectInstance e : mc.player.getActiveEffects())
                        if (e.getEffect().value().isBeneficial() && !e.isAmbient() && !e.isInfiniteDuration() && e.getDuration() < below.get() * 20) return e.getEffect().value().getDisplayName().getString() + " is running out";
                    return null;
                }
            },
            new Alert("inventory-alert", "Tells you when your inventory is full.") {
                @Override String now() { return mc.player.getInventory().getFreeSlot() < 0 ? "Your inventory is full" : null; }
            },
            new Alert("night-alert", "Tells you when it gets dark and you can sleep.", 20) {
                @Override String now() {
                    long of = Math.floorMod(mc.level.getOverworldClockTime(), 24000L);
                    return mc.level.dimension() == net.minecraft.world.level.Level.OVERWORLD && of >= 12542 && of < 23460 ? "Night falls • you can sleep" : null;
                }
            },
            new Alert("storm-alert", "Tells you when a thunderstorm comes up.", 20) {
                @Override String now() { return mc.level.isThundering() ? "A thunderstorm comes up" : null; }
            },
            new Alert("fishing-alert", "Tells you when a fish bites.", 1) {
                @Override String now() { return mc.player.fishing != null && ((FishingHookAccessor) mc.player.fishing).aqua$biting() ? "A fish bites" : null; }
            });
    }
}
