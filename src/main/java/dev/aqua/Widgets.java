/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import meteordevelopment.meteorclient.events.entity.player.AttackEntityEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The new widgets that are more than one value on a pill. */
final class Widgets {
    private Widgets() {}

    static List<Visual> all() {
        return List.of(new FpsGraph(), new PingGraph(), new LowFps(), new Stopwatch(), new Countdown(), new BlockCard(), new CreatureCard(), new DamagePill(), new PaperDoll(),
            new AttackMeter(), new UseMeter(), new Cooldowns(), new TargetCard(), new PickupLog(), new BiomeTitle(), new Ruler());
    }

    /** A bar of glass with light in it. */
    static void bar(Glass p, float x, float y, float w, float h, float full, int color) {
        p.box(x, y, w, h, h / 2, Theme.pill(), 0);
        if (full > 0.01f) p.box(x, y, Math.max(h, w * Math.min(1, full)), h, h / 2, Theme.alpha(color, 0.8f), 0);
    }

    static int health(float left) { return left < 0.25f ? Theme.WARN : left < 0.55f ? Theme.AMBER : Theme.CHECK; }
}

/** The last while of a value as a row of bars. */
abstract class Graph extends HudVisual {
    private static final int MOST = 60;
    private final float[] values = new float[MOST];
    private int next, filled;
    private final String label;
    private String said = "";
    private float top = 1;

    Graph(String name, String label, String description, float y) {
        super(name, description);
        this.label = label;
        home(0.3f, y);
    }

    void add(float value, String says) {
        values[next] = value;
        next = (next + 1) % MOST;
        filled = Math.min(MOST, filled + 1);
        said = says;
        float most = 1;
        for (float v : values) most = Math.max(most, v);
        top = most;
    }

    abstract int color(float value);

    @Override public void onActivate() { next = filled = 0; }
    @Override float width(Glass p, boolean preview) { return MOST * 2.5f + 20; }
    @Override float height(boolean preview) { return 58; }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        panel(p, x, y, w, h, 12);
        HudOverlay.text(p, label, x + 10, y + 13, 12, Theme.dim());
        HudOverlay.text(p, said, x + w - 10 - p.textWidth(said, 12), y + 13, 12, Theme.text());
        for (int i = 0; i < filled; i++) {
            float v = values[Math.floorMod(next - filled + i, MOST)], tall = Math.max(1, v / top * 28);
            p.box(x + 10 + (MOST - filled + i) * 2.5f, y + h - 8 - tall, 1.8f, tall, 0.9f, Theme.alpha(color(v), 0.75f), 0);
        }
    }
}

final class FpsGraph extends Graph {
    FpsGraph() { super("fps-graph", "FPS", "Your frame rate over the last half minute.", 0.66f); }

    @EventHandler
    private void onTick(TickEvent.Post event) { if (HudOverlay.stamp() % 10 == 0) add(mc.getFps(), String.valueOf(mc.getFps())); }

    @Override int color(float value) { return value < 30 ? Theme.WARN : value < 60 ? Theme.AMBER : Theme.accent(); }
}

final class PingGraph extends Graph {
    PingGraph() { super("ping-graph", "Ping", "Your ping over the last minute.", 0.77f); }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || HudOverlay.stamp() % 20 != 0) return;
        int ping = PlayerUtils.getPing();
        add(ping, ping + " ms");
    }

    @Override int color(float value) { return value > 250 ? Theme.WARN : value > 120 ? Theme.AMBER : Theme.accent(); }
}

/** The slowest frames tell more about stutter than the average does. */
final class LowFps extends Pill {
    private final long[] frames = new long[600], sorted = new long[600];
    private int next, filled;
    private long last;

    LowFps() { super("low-fps-display", "1% low", 20, "The frame rate of your slowest frames: how much the game stutters."); }

    @Override public void onActivate() {
        next = filled = 0;
        last = 0;
    }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        long now = System.nanoTime();
        // A pause, as behind a menu, is no slow frame.
        if (last != 0 && now - last < 1_000_000_000L) {
            frames[next] = now - last;
            next = (next + 1) % frames.length;
            filled = Math.min(frames.length, filled + 1);
        }
        last = now;
        super.draw(p, x, y, w, h);
    }

    @Override String now() {
        if (filled < 100) return "…";
        System.arraycopy(frames, 0, sorted, 0, filled);
        java.util.Arrays.sort(sorted, 0, filled);
        int worst = filled / 100;
        long sum = 0;
        for (int i = filled - worst; i < filled; i++) sum += sorted[i];
        long fps = Math.round(1e9 * worst / sum);
        tint = fps < 20 ? Theme.WARN : fps < 45 ? Theme.AMBER : 0;
        return String.valueOf(fps);
    }
}

final class Stopwatch extends Pill {
    private final Setting<Keybind> go = key("start-stop", "Starts and stops it.");
    private final Setting<Keybind> back = key("reset", "Sets it back to zero.");
    private boolean runs, held, heldBack;
    private long ran, since;

    Stopwatch() { super("stopwatch", "Stopwatch", 1, "A stopwatch. It starts when you switch it on, or with its key."); }

    @Override public void onActivate() {
        ran = 0;
        since = System.nanoTime();
        runs = true;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        boolean free = mc.gui.screen() == null, a = free && go.get().isPressed(), b = free && back.get().isPressed();
        if (a && !held) {
            if (runs) ran += System.nanoTime() - since;
            since = System.nanoTime();
            runs = !runs;
        }
        if (b && !heldBack) {
            ran = 0;
            since = System.nanoTime();
        }
        held = a;
        heldBack = b;
    }

    @Override String now() {
        long tenths = (ran + (runs ? System.nanoTime() - since : 0)) / 100_000_000L;
        tint = runs ? 0 : Theme.dim();
        return Readouts.say("%d:%02d.%d", tenths / 600, tenths / 10 % 60, tenths % 10);
    }
}

final class Countdown extends Pill {
    private final Setting<Integer> minutes = count("minutes", "How long it runs.", 10, 0, 180);
    private final Setting<Integer> seconds = count("seconds", "And this many seconds.", 0, 0, 59);
    private long since;
    private boolean told;

    Countdown() { super("countdown", "Timer", 2, "Counts down from when you switch it on, and tells you when time is up."); }

    @Override public void onActivate() {
        since = System.nanoTime();
        told = false;
    }

    private long left() { return minutes.get() * 60L + seconds.get() - (System.nanoTime() - since) / 1_000_000_000L; }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (told || left() > 0) return;
        told = true;
        Toasts.alert(name, "Time is up", 5000);
        Alert.chime(1);
    }

    @Override String now() {
        long left = left();
        tint = left <= 0 ? Theme.WARN : left <= 10 ? Theme.AMBER : 0;
        return left <= 0 ? "time is up" : Readouts.time(left * 20);
    }
}

/** A picture with two lines next to it. */
abstract class Card extends HudVisual {
    ItemStack icon = ItemStack.EMPTY;
    String title = "", line = "";
    /** 0..1 for a bar below, or less than 0 for none. */
    float bar = -1;
    int barColor;
    private boolean any;
    private long at = -1;

    Card(String name, String description, float x, float y) {
        super(name, description);
        home(x, y);
    }

    /** Fills in the fields; false for nothing to show. */
    abstract boolean look();
    abstract void sample();

    private void update(boolean preview) {
        if (at != HudOverlay.stamp()) {
            at = HudOverlay.stamp();
            bar = -1;
            any = mc.player != null && mc.level != null && look();
        }
        if (preview && !any) sample();
    }

    @Override float width(Glass p, boolean preview) {
        update(preview);
        return Math.max(110, Math.max(p.textWidth(title, 14), p.textWidth(line, 12)) + (icon.isEmpty() ? 24 : 54));
    }

    @Override float height(boolean preview) {
        update(preview);
        return any || preview ? bar >= 0 ? 48 : 40 : 0;
    }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        panel(p, x, y, w, h, 12);
        float tx = x + 12;
        if (!icon.isEmpty()) {
            item(p, icon, x + 10, y + 8, 24, false);
            tx = x + 42;
        }
        HudOverlay.text(p, title, tx, y + 13, 14, Theme.text());
        HudOverlay.text(p, line, tx, y + 28, 12, Theme.dim());
        if (bar >= 0) Widgets.bar(p, x + 12, y + h - 9, w - 24, 4, bar, barColor);
    }
}

final class BlockCard extends Card {
    private final Setting<Boolean> from = flag("mod", "Say which mod the block is from.", true);
    private final Setting<Boolean> tool = flag("tool", "Say whether you hold the right tool.", true);
    private BlockState last;

    BlockCard() { super("block-info", "Name, picture and origin of the block you look at.", 0.5f, 0.02f); }

    @Override boolean look() {
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return false;
        BlockState state = mc.level.getBlockState(hit.getBlockPos());
        if (state.isAir()) return false;
        if (state != last) {
            last = state;
            icon = new ItemStack(state.getBlock());
            title = state.getBlock().getName().getString();
        }
        String mod = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace();
        String fits = !state.requiresCorrectToolForDrops() ? "breaks by hand" : mc.player.getMainHandItem().isCorrectToolForDrops(state) ? "right tool" : "needs a better tool";
        line = !from.get() ? tool.get() ? fits : "" : tool.get() ? mod + " • " + fits : mod;
        return true;
    }

    @Override void sample() {
        last = null;
        icon = new ItemStack(Items.GRASS_BLOCK);
        title = I18n.get("block.minecraft.grass_block");
        line = "minecraft • breaks by hand";
    }
}

final class CreatureCard extends Card {
    CreatureCard() { super("creature-info", "Name and health of the creature you look at.", 0.5f, 0.1f); }

    @Override boolean look() {
        if (!(mc.hitResult instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity seen) || seen.isInvisibleTo(mc.player)) return false;
        title = seen instanceof Player && Config.data.safeStream ? "Player" : seen.getDisplayName().getString();
        line = Readouts.say("%.1f / %.0f", seen.getHealth(), seen.getMaxHealth());
        bar = Readouts.health(seen);
        barColor = Widgets.health(bar);
        return true;
    }

    @Override void sample() {
        title = I18n.get("entity.minecraft.wolf");
        line = "15.0 / 20";
        bar = 0.75f;
        barColor = Theme.CHECK;
    }
}

/** Whoever you hit last, for as long as the fight goes on. */
final class TargetCard extends Card {
    private final Setting<Integer> hold = count("hold", "Seconds it stays after your last hit.", 5, 1, 30);
    private final Setting<Boolean> gear = flag("armor", "Say how much armor they wear.", true);
    private LivingEntity target;
    private long hitAt;

    TargetCard() { super("target-info", "Name, health and distance of whoever you are fighting.", 0.62f, 0.62f); }

    @Override public void onDeactivate() { target = null; }

    @EventHandler
    private void onHit(AttackEntityEvent event) {
        if (!(event.entity instanceof LivingEntity hit)) return;
        target = hit;
        hitAt = HudOverlay.stamp();
    }

    @Override boolean look() {
        if (target == null || target.isRemoved() || target.level() != mc.level || HudOverlay.stamp() - hitAt > hold.get() * 20L) {
            target = null;
            return false;
        }
        title = target instanceof Player && Config.data.safeStream ? "Player" : target.getDisplayName().getString();
        line = Readouts.say(gear.get() ? "%.1f hp • %.1f m • %d armor" : "%.1f hp • %.1f m", target.getHealth(), target.distanceTo(mc.player), target.getArmorValue());
        bar = Readouts.health(target);
        barColor = Widgets.health(bar);
        return true;
    }

    @Override void sample() {
        title = "Target";
        line = "12.0 hp • 2.8 m • 15 armor";
        bar = 0.6f;
        barColor = Theme.CHECK;
    }
}

final class DamagePill extends Pill {
    private final Setting<Integer> hold = count("hold", "How many seconds it stays.", 4, 1, 20);
    private float before = -1, lost;
    private long at = -1000;

    DamagePill() { super("damage-taken", "Damage", 1, "How much the last hit cost you."); }

    @Override public void onActivate() {
        before = -1;
        at = -1000;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null) return;
        float now = mc.player.getHealth() + mc.player.getAbsorptionAmount();
        if (before >= 0 && now < before - 0.01f) {
            lost = before - now;
            at = HudOverlay.stamp();
        }
        before = now;
    }

    @Override String now() {
        if (HudOverlay.stamp() - at > hold.get() * 20L) return "";
        tint = Theme.WARN;
        return Readouts.say("-%.1f hearts", lost / 2);
    }
}

/** You, small, the way others see you. */
final class PaperDoll extends HudVisual {
    private final Setting<Boolean> glass = flag("glass", "A pane of glass behind it.", true);
    private final Setting<Boolean> busy = flag("only-when-moving-specially", "Only while you sneak, sprint, swim, glide or ride.", false);

    PaperDoll() {
        super("paper-doll", "Shows yourself, small, the way others see you.");
        home(0.3f, 0.97f);
    }

    @Override float width(Glass p, boolean preview) { return 62; }

    @Override float height(boolean preview) {
        return preview || !busy.get() || mc.player != null && (mc.player.isCrouching() || mc.player.isSprinting() || mc.player.isSwimming() || mc.player.isFallFlying() || mc.player.isPassenger()) ? 96 : 0;
    }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        if (glass.get()) panel(p, x, y, w, h, 12);
        if (mc.player == null) return;
        // The game takes whole pixels of the screen here and knows nothing of our scale.
        var pose = p.g.pose();
        float k = pose.m00();
        int left = Math.round(pose.m20() + x * k), top = Math.round(pose.m21() + y * k), right = Math.round(pose.m20() + (x + w) * k), bottom = Math.round(pose.m21() + (y + h) * k);
        InventoryScreen.extractEntityInInventoryFollowsMouse(p.g, left, top, right, bottom, Math.max(1, Math.round(38 * k)), 0.0625f, (left + right) / 2f - 14, (top + bottom) / 2f - 4, mc.player);
    }
}

/** Something that fills up. */
abstract class Meter extends HudVisual {
    private final Setting<Boolean> glass = flag("glass", "A pane of glass behind it.", true);

    Meter(String name, String description, float x, float y) {
        super(name, description);
        home(x, y);
    }

    /** 0..1, or less than 0 for nothing to show. */
    abstract float full();

    int color(float full) { return Theme.accent(); }

    @Override float width(Glass p, boolean preview) { return 96; }
    @Override float height(boolean preview) { return preview || mc.player != null && full() >= 0 ? 14 : 0; }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        if (glass.get()) panel(p, x, y, w, h, h / 2);
        float full = mc.player == null ? 0.7f : full();
        if (full < 0) full = 0.7f;
        Widgets.bar(p, x + 6, y + 4.5f, w - 12, 5, full, color(full));
    }
}

final class AttackMeter extends Meter {
    private final Setting<Boolean> hide = flag("hide-when-ready", "Leave it out once you can strike at full strength.", true);

    AttackMeter() { super("attack-meter", "How far your next hit has charged up.", 0.5f, 0.56f); }

    @Override float full() {
        float now = mc.player.getAttackStrengthScale(mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        return hide.get() && now >= 1 ? -1 : now;
    }

    @Override int color(float full) { return full >= 0.99f ? Theme.CHECK : full > 0.85f ? Theme.AMBER : Theme.accent(); }
}

final class UseMeter extends Meter {
    UseMeter() { super("use-meter", "How far you have drawn your bow, eaten your food or loaded your crossbow.", 0.5f, 0.6f); }

    @Override float full() {
        if (!mc.player.isUsingItem()) return -1;
        ItemStack used = mc.player.getUseItem();
        float ticks = mc.player.getTicksUsingItem(mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        int whole = used.getUseDuration(mc.player);
        // Bows, tridents and shields can be held for as long as you like.
        if (whole > 1000) {
            if (used.is(Items.BOW)) {
                float s = ticks / 20;
                return Math.min(1, (s * s + s * 2) / 3);
            }
            return used.is(Items.TRIDENT) ? Math.min(1, ticks / 10) : -1;
        }
        return whole <= 0 ? -1 : Math.min(1, ticks / whole);
    }

    @Override int color(float full) { return full >= 1 ? Theme.CHECK : Theme.accent(); }
}

/** What you carry and can't use again yet. */
final class Cooldowns extends HudVisual {
    private static final float CELL = 30;
    private final List<ItemStack> waiting = new ArrayList<>();
    private long at = -1;

    Cooldowns() {
        super("item-cooldowns", "Ender pearls, shields and everything else that has to wait before its next use.");
        home(0.5f, 0.78f);
    }

    private void look() {
        if (at == HudOverlay.stamp()) return;
        at = HudOverlay.stamp();
        waiting.clear();
        if (mc.player == null) return;
        var inventory = mc.player.getInventory();
        for (int i = 0; i < inventory.getContainerSize() && waiting.size() < 8; i++) {
            ItemStack s = inventory.getItem(i);
            if (!s.isEmpty() && mc.player.getCooldowns().isOnCooldown(s) && waiting.stream().noneMatch(w -> w.is(s.getItem()))) waiting.add(s);
        }
    }

    @Override float width(Glass p, boolean preview) {
        look();
        return Math.max(1, waiting.size()) * CELL + 8;
    }

    @Override float height(boolean preview) {
        look();
        return preview || !waiting.isEmpty() ? 38 : 0;
    }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        panel(p, x, y, w, h, 12);
        for (int i = 0; i < Math.max(1, waiting.size()); i++) {
            ItemStack s = waiting.isEmpty() ? new ItemStack(Items.ENDER_PEARL) : waiting.get(i);
            float left = waiting.isEmpty() ? 0.5f : mc.player.getCooldowns().getCooldownPercent(s, mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
            item(p, s, x + 4 + i * CELL + 6, y + 6, 18, false);
            Widgets.bar(p, x + 4 + i * CELL + 4, y + 28, CELL - 8, 4, 1 - left, Theme.accent());
        }
    }
}

/** What just went into your inventory. */
final class PickupLog extends HudVisual {
    private static final class Line {
        final ItemStack stack;
        int count;
        long at;
        String text = "";

        Line(ItemStack stack) { this.stack = stack; }
    }

    private static final float ROW = 24;
    private final Setting<Integer> hold = count("hold", "How many seconds a line stays.", 4, 1, 20);
    private final Setting<Integer> most = count("lines", "How many lines at most.", 5, 1, 10);
    private final List<Line> lines = new ArrayList<>();
    private Map<Item, Integer> before;

    PickupLog() {
        super("pickup-log", "Lists what you just picked up.");
        home(0.78f, 0.75f);
    }

    @Override public void onActivate() {
        before = null;
        lines.clear();
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        long now = HudOverlay.stamp();
        lines.removeIf(l -> now - l.at > hold.get() * 20L);
        if (mc.player == null) {
            before = null;
            return;
        }
        // Things moved about by hand are not picked up.
        if (mc.player.containerMenu != mc.player.inventoryMenu || mc.gui.screen() != null) {
            before = null;
            return;
        }
        Map<Item, Integer> have = new HashMap<>();
        var inventory = mc.player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack s = inventory.getItem(i);
            if (!s.isEmpty()) have.merge(s.getItem(), s.getCount(), Integer::sum);
        }
        if (before != null)
            for (Map.Entry<Item, Integer> e : have.entrySet()) {
                int more = e.getValue() - before.getOrDefault(e.getKey(), 0);
                if (more <= 0) continue;
                Line line = lines.stream().filter(l -> l.stack.is(e.getKey())).findFirst().orElse(null);
                if (line == null) lines.add(line = new Line(new ItemStack(e.getKey())));
                line.count += more;
                line.at = now;
                line.text = "+" + line.count + "  " + line.stack.getItemName().getString();
            }
        before = have;
        while (lines.size() > most.get()) lines.removeFirst();
    }

    @Override float width(Glass p, boolean preview) {
        float w = preview ? 120 : 60;
        for (Line l : lines) w = Math.max(w, p.textWidth(l.text, 13) + 44);
        return w;
    }

    @Override float height(boolean preview) { return lines.isEmpty() ? preview ? ROW + 6 : 0 : lines.size() * ROW + 6; }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        panel(p, x, y, w, h, 12);
        if (lines.isEmpty()) HudOverlay.text(p, "+3  Pickups", x + 12, y + h / 2, 13, Theme.text());
        for (int i = 0; i < lines.size(); i++) {
            Line l = lines.get(i);
            item(p, l.stack, x + 10, y + 7 + i * ROW, 16, false);
            HudOverlay.text(p, l.text, x + 32, y + 15 + i * ROW, 13, Theme.text());
        }
    }
}

/** The name of a biome when you enter it. */
final class BiomeTitle extends HudVisual {
    private final Setting<Double> hold = number("hold", "How many seconds it stays.", 3, 1, 10);
    private String name = "", last = "";
    private long since;

    BiomeTitle() {
        super("biome-title", "Shows the name of a biome in large letters when you enter it.");
        home(0.5f, 0.2f);
    }

    @Override public void onActivate() { last = ""; }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || mc.level == null || HudOverlay.stamp() % 10 != 0) return;
        String now = mc.level.getBiome(mc.player.blockPosition()).unwrapKey().map(k -> "biome." + k.identifier().getNamespace() + "." + k.identifier().getPath()).orElse("");
        if (now.equals(last)) return;
        last = now;
        if (now.isEmpty()) return;
        name = I18n.get(now);
        since = System.nanoTime();
    }

    private float shown() {
        float t = (System.nanoTime() - since) / 1e9f, whole = hold.get().floatValue();
        return since == 0 || name.isEmpty() ? 0 : Math.clamp(Math.min(t * 2.5f, (whole - t) * 1.5f), 0, 1);
    }

    @Override float width(Glass p, boolean preview) { return p.textWidth(name.isEmpty() ? "Biome" : name, 30) + 30; }
    @Override float height(boolean preview) { return preview || shown() > 0 ? 46 : 0; }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        float a = shown() > 0 ? shown() : 1, was = p.alpha;
        p.alpha *= a;
        p.orb(x + w / 2, y + h / 2, Math.min(w / 2, 110), Theme.orbA());
        HudOverlay.text(p, name.isEmpty() ? "Biome" : name, x + 15, y + h / 2 - 3, 30, Theme.text());
        p.box(x + w / 2 - 28, y + h - 7, 56, 1.5f, 0.75f, Theme.alpha(Theme.accent(), 0.8f), 0);
        p.alpha = was;
    }
}

/** Measures from a marked block to the one you look at. */
final class Ruler extends Pill {
    private final Setting<Keybind> mark = key("mark", "Marks the block you look at, or takes the mark away.");
    private final Setting<SettingColor> color = color("color", "Color of the box.", CYAN);
    private BlockPos from, to;
    private boolean held;

    Ruler() { super("ruler", "Ruler", 2, "Measures from a block you mark to the one you look at. Set its key first."); }

    @Override public void onDeactivate() { from = to = null; }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        BlockPos seen = mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK ? hit.getBlockPos() : null;
        boolean now = mc.gui.screen() == null && mark.get().isPressed();
        if (now && !held) from = from != null && Objects.equals(from, seen) ? null : seen;
        held = now;
        to = seen;
    }

    @Override String now() {
        if (!mark.get().isSet()) return "set its key";
        if (from == null) return "mark a block";
        if (to == null) return "look at a block";
        int x = Math.abs(from.getX() - to.getX()) + 1, y = Math.abs(from.getY() - to.getY()) + 1, z = Math.abs(from.getZ() - to.getZ()) + 1;
        return x + " × " + y + " × " + z + " • " + (long) x * y * z + " blocks";
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (from == null || hidden()) return;
        AABB box = new AABB(from);
        if (to != null) box = box.minmax(new AABB(to));
        event.renderer.boxLines(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, color.get(), 0);
        event.renderer.boxSides(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, Light.fade(color.get(), 0.12), 0);
    }
}
