/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.util.ArrayList;
import java.util.List;
import meteordevelopment.meteorclient.settings.Setting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** What you wear and hold, and how much of it is left. */
final class ArmorStatus extends HudVisual {
    enum Show { Percent, Bar, Both }

    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
        EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};
    private static final String[] PERCENT = new String[101];
    private static final int CRIMSON = 0xFFFF4D5E;

    static { for (int i = 0; i <= 100; i++) PERCENT[i] = i + "%"; }

    private final Setting<Show> show = choice("show", "Percentages, bars or both.", Show.Both);
    private final Setting<Boolean> vertical = flag("vertical", "One below the other instead of side by side.", false);
    private final Setting<Boolean> hands = flag("hands", "Main hand and off hand, too.", true);
    private final Setting<Boolean> unbroken = flag("hide-undamaged", "Leave out what is as good as new.", false);
    private final Setting<Integer> warn = count("low", "Crimson from this many percent down.", 15, 1, 50);

    private final ItemStack[] stacks = new ItemStack[SLOTS.length];
    private int count;
    private long at = -1;
    private List<ItemStack> samples;

    ArmorStatus() {
        super("armor-status", "Your armor and what you hold, with the durability that is left.");
        home(0.17f, 0.986f);
    }

    private void look(boolean preview) {
        if (at == HudOverlay.stamp() && !preview) return;
        at = HudOverlay.stamp();
        count = 0;
        for (EquipmentSlot slot : SLOTS) {
            if (mc.player == null || !hands.get() && !slot.isArmor()) continue;
            ItemStack stack = mc.player.getItemBySlot(slot);
            // A block in the hand has no durability to speak of.
            if (stack.isEmpty() || !stack.isDamageableItem() && !slot.isArmor() || unbroken.get() && !stack.isDamaged()) continue;
            stacks[count++] = stack;
        }
        if (count > 0 || !preview) return;
        if (samples == null) samples = List.of(new ItemStack(Items.DIAMOND_HELMET), new ItemStack(Items.DIAMOND_CHESTPLATE), new ItemStack(Items.DIAMOND_SWORD));
        for (ItemStack s : samples) stacks[count++] = s;
    }

    private static float left(ItemStack s) { return s.isDamageableItem() ? 1 - (float) s.getDamageValue() / s.getMaxDamage() : 1; }

    /** Cyan while it is fine, amber at a third, crimson when it is about to break. */
    private int color(float left) {
        float low = warn.get() / 100f, middle = Math.max(0.35f, low + 0.1f);
        if (left <= low) return CRIMSON;
        return left < middle ? Theme.blend(CRIMSON, Theme.AMBER, (left - low) / (middle - low) + 0.25f) : Theme.blend(Theme.AMBER, 0xFF5FE3F5, (left - middle) / 0.3f);
    }

    private float cell() { return show.get() == Show.Bar ? 28 : vertical.get() ? 66 : 38; }
    private float row() { return vertical.get() ? 22 : show.get() == Show.Percent ? 34 : show.get() == Show.Bar ? 26 : 39; }

    @Override float width(Glass p, boolean preview) {
        look(preview);
        return (vertical.get() ? show.get() == Show.Bar ? 62 : cell() : count * cell()) + 14;
    }

    @Override float height(boolean preview) {
        look(preview);
        return count == 0 ? 0 : (vertical.get() ? count * row() : row()) + 8;
    }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        panel(p, x, y, w, h, 12);
        boolean words = show.get() != Show.Bar, bars = show.get() != Show.Percent;
        for (int i = 0; i < count; i++) {
            float left = left(stacks[i]);
            int tint = color(left);
            String says = PERCENT[Math.round(left * 100)];
            if (vertical.get()) {
                float cy = y + 4 + (i + 0.5f) * row();
                item(p, stacks[i], x + 8, cy - 8, 16, false);
                if (words) HudOverlay.text(p, says, x + 30, cy - (bars ? 3 : 0), 12, left > 0.35f ? Theme.text() : tint);
                if (bars) bar(p, x + 30, cy + (words ? 5 : -1), w - 38, left, tint);
            } else {
                float cx = x + 7 + (i + 0.5f) * cell(), top = y + 5;
                item(p, stacks[i], cx - 8, top, 16, false);
                if (words) {
                    float half = p.textWidth(says, 11) / 2;
                    HudOverlay.text(p, says, cx - half, top + 23, 11, left > 0.35f ? Theme.text() : tint);
                }
                if (bars) bar(p, cx - cell() / 2 + 5, top + (words ? 31 : 19), cell() - 10, left, tint);
            }
        }
    }

    private static void bar(Glass p, float x, float y, float w, float left, int tint) {
        p.box(x, y, w, 3, 1.5f, Theme.pill(), 0);
        if (left > 0.01f) p.box(x, y, w * left, 3, 1.5f, Theme.alpha(tint, 0.9f), 0);
    }
}

/** Your potion effects with their time, instead of the icons in the corner. */
final class EffectList extends HudVisual {
    private static final float ROW = 24;
    private static final String[] LEVEL = {"", " II", " III", " IV", " V", " VI", " VII", " VIII", " IX", " X"};
    /** Set while the game's own icons are replaced. */
    static boolean replaces;

    private record Line(String name, String time, Identifier icon, boolean bad, boolean ending, float left, int color) {}

    private final Setting<Boolean> replace = flag("replace-icons", "Take the game's own icons in the corner away.", true);
    private final Setting<Boolean> icons = flag("icons", "Show the picture of each effect.", true);
    private List<Line> lines = List.of();
    private long at = -20;

    EffectList() {
        super("potion-effects", "Lists your potion effects and how long they last.");
        home(0.991f, 0.3f);
    }

    @Override public void onDeactivate() { replaces = false; }

    private List<Line> lines() {
        replaces = replace.get();
        if (HudOverlay.stamp() - at < 5) return lines;
        at = HudOverlay.stamp();
        if (mc.player == null || mc.player.getActiveEffects().isEmpty()) return lines = List.of();
        List<Line> out = new ArrayList<>();
        for (MobEffectInstance e : mc.player.getActiveEffects()) {
            int level = e.getAmplifier();
            out.add(new Line(e.getEffect().value().getDisplayName().getString() + (level < LEVEL.length ? LEVEL[Math.max(0, level)] : " " + (level + 1)),
                MobEffectUtil.formatDuration(e, 1, mc.level.tickRateManager().tickrate()).getString(), Hud.getMobEffectSprite(e.getEffect()),
                e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL, !e.isInfiniteDuration() && e.getDuration() < 200,
                Hooks.effectBars == null || !Hooks.effectBars.hud.get() ? -1 : Hooks.effectBars.left(e), EffectBars.color(e)));
        }
        out.sort(java.util.Comparator.comparing(Line::bad).thenComparing(Line::name));
        return lines = out;
    }

    @Override float width(Glass p, boolean preview) {
        float w = preview && lines().isEmpty() ? 150 : 90;
        for (Line l : lines()) w = Math.max(w, p.textWidth(l.name, 13) + p.textWidth(l.time, 12) + (icons.get() ? 60 : 38));
        return w;
    }

    @Override float height(boolean preview) {
        int n = lines().size();
        return n == 0 && !preview ? 0 : Math.max(1, n) * ROW + 8;
    }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        panel(p, x, y, w, h, 12);
        List<Line> lines = lines();
        if (lines.isEmpty()) HudOverlay.text(p, "Potion Effects", x + 12, y + h / 2, 13, Theme.dim());
        float cy = y + 4 + ROW / 2;
        for (Line l : lines) {
            float left = x + 12;
            if (icons.get()) {
                p.g.pose().pushMatrix();
                p.g.pose().translate(x + 9, cy - 8);
                p.g.pose().scale(16 / 18f, 16 / 18f);
                p.g.blitSprite(RenderPipelines.GUI_TEXTURED, l.icon, 0, 0, 18, 18, Math.round(p.alpha * 255) << 24 | 0xFFFFFF);
                p.g.pose().popMatrix();
                left += 20;
            }
            HudOverlay.text(p, l.name, left, cy, 13, l.bad ? Theme.WARN : Theme.text());
            HudOverlay.text(p, l.time, x + w - 12 - p.textWidth(l.time, 12), cy, 12, l.ending ? Theme.AMBER : Theme.dim());
            if (l.left >= 0) Widgets.bar(p, left, cy + 9, x + w - 12 - left, 2, l.left, l.color);
            cy += ROW;
        }
    }
}

/** Sprint and sneak by pressing the key once, with a pill that says so. */
final class ToggleMove extends HudVisual {
    private static ToggleMove live;

    private final Setting<Boolean> sprint = flag("toggle-sprint", "Press the sprint key once to keep sprinting.", true);
    private final Setting<Boolean> sneak = flag("toggle-sneak", "Press the sneak key once to stay sneaking.", false);
    private final Setting<Boolean> pill = flag("show-state", "Show on the HUD what is switched on.", true);

    ToggleMove() {
        super("toggle-sprint-sneak", "Sprint or sneak without holding the key down.");
        home(0.009f, 0.92f);
    }

    @Override public void onActivate() { live = this; }

    @Override public void onDeactivate() {
        live = null;
        if (!mc.options.toggleSprint().get()) mc.options.keySprint.setDown(false);
        if (!mc.options.toggleCrouch().get()) mc.options.keyShift.setDown(false);
    }

    /** Whether this key is one that works like a switch now. */
    static boolean toggles(KeyMapping key) {
        ToggleMove on = live;
        return on != null && Minecraft.getInstance().options != null && (key == Minecraft.getInstance().options.keySprint && on.sprint.get() || key == Minecraft.getInstance().options.keyShift && on.sneak.get());
    }

    private String said() {
        if (mc.player == null) return "";
        if (mc.options.keyShift.isDown()) return sneak.get() ? "Sneaking (Toggled)" : "Sneaking (Held)";
        if (mc.options.keySprint.isDown()) return sprint.get() ? "Sprinting (Toggled)" : "Sprinting (Held)";
        return mc.player.isSprinting() ? "Sprinting" : "";
    }

    @Override float width(Glass p, boolean preview) {
        String s = said();
        return p.textWidth(s.isEmpty() ? "Sprinting (Toggled)" : s, 13) + 26;
    }

    @Override float height(boolean preview) { return preview || pill.get() && !said().isEmpty() ? Pill.H : 0; }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        panel(p, x, y, w, h, h / 2);
        String s = said();
        HudOverlay.text(p, s.isEmpty() ? "Sprinting (Toggled)" : s, x + 13, y + h / 2, 13, Theme.text());
    }
}

/** Every key at a glance. */
final class CheatSheet extends HudVisual {
    private static final float ROW = 19, HEAD = 30, WIDE = 236;
    private static final int TALL = 14, MOST = 42;

    private record Bind(String what, String key, boolean on) {}

    private List<Bind> binds = List.of();
    private long at = -20;

    CheatSheet() {
        super("keybind-cheat-sheet", "A card with every key that is in use. Give it a keybind to open and close it.");
        home(0.5f, 0.42f);
    }

    private List<Bind> binds() {
        if (HudOverlay.stamp() - at < 20) return binds;
        at = HudOverlay.stamp();
        List<Bind> out = new ArrayList<>();
        Binds.each((what, key, on) -> out.add(new Bind(what, key, on)));
        return binds = out.size() > MOST ? List.copyOf(out.subList(0, MOST)) : out;
    }

    private int columns() { return Math.max(1, (binds().size() + TALL - 1) / TALL); }

    @Override float width(Glass p, boolean preview) { return columns() * WIDE + 16; }
    @Override float height(boolean preview) { return HEAD + Math.min(TALL, Math.max(1, binds().size())) * ROW + 10; }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        p.g.nextStratum();
        p.orb(x + 60, y + 40, 110, Theme.orbA());
        p.orb(x + w - 60, y + h - 40, 110, Theme.orbB());
        p.glow(x, y, w, h, 16, Theme.accent(), 3);
        p.box(x, y, w, h, 16, Theme.popup(), Theme.specular());
        HudOverlay.text(p, MenuText.HUD_KEYBINDS.show(), x + 16, y + 16, 15, Theme.text());
        p.box(x + 1, y + HEAD - 1, w - 2, 1, 0, Theme.edge(), 0);
        for (int i = 0; i < binds.size(); i++) {
            Bind b = binds.get(i);
            float left = x + 8 + i / TALL * WIDE, cy = y + HEAD + 5 + (i % TALL + 0.5f) * ROW, key = Math.min(96, p.textWidth(b.key, 11) + 14);
            p.line(b.what, left + 8, cy, 13, b.on ? Theme.text() : Theme.dim(), WIDE - key - 24);
            p.box(left + WIDE - 8 - key, cy - 7.5f, key, 15, 5, Theme.pill(), Theme.edge());
            p.fitted(b.key, left + WIDE - 8 - key / 2, cy, 11, Theme.text(), key - 6);
        }
    }
}
