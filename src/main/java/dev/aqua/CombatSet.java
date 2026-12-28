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
import java.util.Locale;
import java.util.UUID;
import meteordevelopment.meteorclient.events.entity.player.AttackEntityEvent;
import meteordevelopment.meteorclient.events.entity.player.InteractBlockEvent;
import meteordevelopment.meteorclient.events.meteor.MouseClickEvent;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.meteorclient.utils.misc.input.KeyAction;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.UseCooldown;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** A pill that hears of every hit the server confirms: yours on others, and theirs on you. */
abstract class Duel extends Chip {
    Duel(String name, int every, String description, float x, float y) { super(name, every, description, x, y); }
    Duel(String name, int every, String description) { super(name, every, description); }

    /** On the network thread. */
    @EventHandler
    private void onDamage(PacketEvent.Receive event) {
        if (event.packet instanceof ClientboundDamageEventPacket packet) mc.execute(() -> {
            if (!isActive() || mc.player == null || mc.level == null) return;
            int me = mc.player.getId();
            if (packet.entityId() == me) taken();
            else if (packet.sourceCauseId() == me || packet.sourceDirectId() == me) landed(mc.level.getEntity(packet.entityId()), packet.sourceDirectId() == me);
        });
    }

    /** near: by hand and not by an arrow. */
    void landed(Entity on, boolean near) {}
    void taken() {}
}

/** The twenty combat mods of 1.2.5. All of them only show things. */
final class CombatSet {
    private CombatSet() {}

    /** A part of a circle; angles in turns, 0 is up and they go clockwise. */
    static void arc(Glass p, float cx, float cy, float r, float from, float to, float width, int color) {
        int steps = Math.max(2, Math.round((to - from) * 48));
        float x = cx + (float) Math.sin(from * Math.PI * 2) * r, y = cy - (float) Math.cos(from * Math.PI * 2) * r;
        for (int i = 1; i <= steps; i++) {
            double a = (from + (to - from) * i / steps) * Math.PI * 2;
            float nx = cx + (float) Math.sin(a) * r, ny = cy - (float) Math.cos(a) * r;
            p.stroke(x, y, nx, ny, width, color);
            x = nx;
            y = ny;
        }
    }

    static List<Visual> all() {
        return List.of(
            new Duel("combo-streak", 2, "How many hits you land in a row without being hit, with your best.") {
                private final Setting<Integer> patience = count("timeout", "Seconds without a hit until it starts over.", 4, 1, 15);
                private final Setting<Boolean> top = flag("best", "Add your best of this session.", true);
                private int row, best;
                private long last;

                @Override public void onActivate() { row = best = 0; }
                @Override void landed(Entity on, boolean near) {
                    if (!near) return;
                    row++;
                    best = Math.max(best, row);
                    last = System.nanoTime();
                }
                @Override void taken() { row = 0; }

                @Override void look() {
                    if (System.nanoTime() - last > patience.get() * 1_000_000_000L) row = 0;
                    if (row == 0) return;
                    text = row + "× combo" + (top.get() ? " • best " + best : "");
                    tint = row >= 10 ? 0xFFFFB36B : row >= 5 ? Theme.AMBER : 0;
                }
                @Override String sample() { return "3× combo • best 7"; }
            },
            new LastReach(), new ClickStatistics(), new TotemPops(), new CriticalParticles(), new LowHealthPulse(), new ArrowSupply(),
            new Cooling("pearl-cooldown", "How long until you can throw the next ender pearl.", Items.ENDER_PEARL, 0.44f) {
                @Override ItemStack cooling() { return icon; }
            },
            new Cooling("shield-cooldown", "How long until a shield that an axe knocked out of the way is back.", Items.SHIELD, 0.56f) {
                @Override ItemStack cooling() {
                    ItemStack off = mc.player.getOffhandItem(), main = mc.player.getMainHandItem();
                    return off.has(DataComponents.BLOCKS_ATTACKS) ? off : main.has(DataComponents.BLOCKS_ATTACKS) ? main : icon;
                }
            },
            new DamageArc(), new AttackRing(), new BowCharge(), new TargetArmor(), new SprintResetFlash(), new CrystalCooldown(), new DebuffWarning(),
            new CobwebHighlight(), new HitSoundTuner(), new ShieldOpacity(), new StruckColor());
    }
}

final class LastReach extends Duel {
    private final Setting<Boolean> average = flag("average", "Add the average of your last ten hits.", false);
    private final Setting<Integer> stay = count("duration", "Seconds it stays after a hit.", 5, 1, 30);
    private final double[] ten = new double[10];
    private int n;
    private double tried, last;
    private long at = Long.MIN_VALUE;

    LastReach() { super("last-reach", 2, "How far away the thing was that you hit last, to the hundredth of a block."); }

    @Override public void onActivate() {
        n = 0;
        at = Long.MIN_VALUE;
    }

    @EventHandler
    private void onAttack(AttackEntityEvent event) { tried = Math.sqrt(event.entity.getBoundingBox().distanceToSqr(mc.player.getEyePosition())); }

    @Override void landed(Entity on, boolean near) {
        if (!near) return;
        last = tried;
        ten[n++ % 10] = tried;
        at = System.nanoTime();
    }

    @Override void look() {
        if (n == 0 || System.nanoTime() - at > stay.get() * 1_000_000_000L) return;
        text = String.format(Locale.ROOT, "%.2f blocks", last);
        if (!average.get()) return;
        double sum = 0;
        int of = Math.min(10, n);
        for (int i = 0; i < of; i++) sum += ten[i];
        text += String.format(Locale.ROOT, " • avg %.2f", sum / of);
    }

    @Override String sample() { return "2.84 blocks"; }
}

final class ClickStatistics extends Chip {
    private final Setting<Boolean> right = flag("right-button", "Count the right button instead of the left.", false);
    private final Setting<Boolean> peak = flag("peak", "Add the most you reached.", true);
    private final Setting<Boolean> average = flag("average", "Add the average of the last five seconds.", true);
    /** When the last clicks were; more than anybody makes in five seconds. */
    private final long[] clicks = new long[256];
    private int next, best;

    ClickStatistics() { super("cps-statistics", 2, "Your clicks per second: now, the most, and over five seconds."); }

    @Override public void onActivate() {
        java.util.Arrays.fill(clicks, 0);
        best = 0;
    }

    @EventHandler
    private void onClick(MouseClickEvent event) {
        if (event.action != KeyAction.Press || mc.gui.screen() != null) return;
        int wanted = (right.get() ? mc.options.keyUse : mc.options.keyAttack).getDefaultKey().getValue();
        if (event.button() != wanted) return;
        clicks[next] = System.nanoTime();
        next = (next + 1) % clicks.length;
    }

    @Override void look() {
        long now = System.nanoTime();
        int second = 0, five = 0;
        for (long at : clicks) {
            if (at == 0 || now - at > 5_000_000_000L) continue;
            five++;
            if (now - at <= 1_000_000_000L) second++;
        }
        best = Math.max(best, second);
        text = second + " CPS" + (peak.get() ? " • peak " + best : "") + (average.get() ? String.format(Locale.ROOT, " • avg %.1f", five / 5f) : "");
    }
}

/** Counts totems by the packet the server sends when one saves somebody. */
final class TotemPops extends HudVisual {
    private static final class Row {
        final UUID who;
        final String name;
        final boolean me;
        int count;
        long at;

        Row(UUID who, String name, boolean me) {
            this.who = who;
            this.name = name;
            this.me = me;
        }
    }

    private static final float ROW = 22;
    private final Setting<Integer> stay = count("timeout", "Seconds without a pop until a fight is over.", 45, 5, 300);
    private final Setting<Integer> most = count("lines", "How many players at most.", 5, 1, 10);
    private final Setting<Boolean> mine = flag("yourself", "Count your own, too.", true);
    private final List<Row> rows = new ArrayList<>();
    private ItemStack totem;

    TotemPops() {
        super("totem-pops", "Who used up how many totems in this fight, you and those around you.");
        home(0.991f, 0.45f);
    }

    @Override public void onDeactivate() { rows.clear(); }

    /** On the network thread. */
    @EventHandler
    private void onPacket(PacketEvent.Receive event) {
        if (event.packet instanceof ClientboundEntityEventPacket packet && packet.getEventId() == EntityEvent.PROTECTED_FROM_DEATH) mc.execute(() -> popped(packet));
    }

    private void popped(ClientboundEntityEventPacket packet) {
        if (!isActive() || mc.level == null || !(packet.getEntity(mc.level) instanceof Player player) || player == mc.player && !mine.get()) return;
        Row row = rows.stream().filter(r -> r.who.equals(player.getUUID())).findFirst().orElse(null);
        if (row == null) {
            rows.add(row = new Row(player.getUUID(), player.getName().getString(), player == mc.player));
            if (rows.size() > most.get()) rows.removeFirst();
        }
        row.count++;
        row.at = HudOverlay.stamp();
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (rows.isEmpty()) return;
        long now = HudOverlay.stamp();
        // Whoever dies starts over.
        rows.removeIf(r -> {
            if (mc.level == null || now - r.at > stay.get() * 20L) return true;
            Player player = mc.level.getPlayerInAnyDimension(r.who);
            return player != null && player.isDeadOrDying();
        });
    }

    private String name(Row r, int i) { return r.me ? "You" : Config.data.safeStream ? "Player " + (i + 1) : r.name; }

    @Override float width(Glass p, boolean preview) {
        float w = rows.isEmpty() ? 110 : 80;
        for (int i = 0; i < rows.size(); i++) w = Math.max(w, p.textWidth(name(rows.get(i), i), 13) + 72);
        return w;
    }

    @Override float height(boolean preview) { return rows.isEmpty() ? preview ? ROW + 8 : 0 : rows.size() * ROW + 8; }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        if (totem == null) totem = new ItemStack(Items.TOTEM_OF_UNDYING);
        panel(p, x, y, w, h, 12);
        float cy = y + 4 + ROW / 2;
        for (int i = 0; i < Math.max(1, rows.size()); i++) {
            Row r = rows.isEmpty() ? null : rows.get(i);
            item(p, totem, x + 9, cy - 8, 16, false);
            HudOverlay.text(p, r == null ? "Totem pops" : name(r, i), x + 29, cy, 13, r != null && r.me ? Theme.WARN : Theme.text());
            if (r != null) {
                String n = r.count > 99 ? "99+" : "×" + r.count;
                HudOverlay.text(p, n, x + w - 12 - p.textWidth(n, 13), cy, 13, Theme.AMBER);
            }
            cy += ROW;
        }
    }
}

final class CriticalParticles extends Tweak {
    final Setting<Double> amount = number("amount", "How many there are. 1 is the usual, 0 is none.", 1.5, 0, 4);
    final Setting<Boolean> tinted = flag("tinted", "Give them a color.", true);
    final Setting<SettingColor> color = color("color", "That color.", CYAN);
    final Setting<Boolean> magic = flag("enchanted-hits", "The sparks of enchanted weapons, too.", true);

    CriticalParticles() { super(Visuals.Group.WORLD, "critical-particles", "More, fewer or colored sparks on critical hits."); }

    @Override public void onActivate() { Hooks.crits = this; }
    @Override public void onDeactivate() { Hooks.crits = null; }
}

final class LowHealthPulse extends ScreenMod {
    private final Setting<Double> below = number("below-hearts", "From how many hearts down.", 4, 0.5, 10);
    private final Setting<Double> strength = number("strength", "How strong it gets.", 0.55, 0.05, 1);
    private final Setting<Boolean> calm = flag("steady", "Glow without pulsing.", false);
    private float shown;
    private long before;

    LowHealthPulse() { super(Visuals.Group.FIRST_PERSON, "low-health-pulse", "The edges of the screen pulse in a soft crimson while your health is low."); }

    @Override void paint(Glass p, float w, float h) {
        long now = System.nanoTime();
        float ms = Math.min(100, (now - before) / 1e6f), hearts = mc.player.getHealth() / 2, least = below.get().floatValue();
        before = now;
        shown = Glass.ease(shown, mc.player.isDeadOrDying() || hearts > least ? 0 : 0.45f + 0.55f * (1 - hearts / least), ms);
        if (shown < 0.01f) return;
        // Faster, the closer it gets.
        float beat = calm.get() || Glass.still() ? 1 : 0.7f + 0.3f * (float) Math.sin(now / 1e9 * (3 + shown * 4));
        float a = shown * beat * strength.get().floatValue();
        p.vignette(w, h, h * 0.3f, Theme.alpha(0xFFD81E3C, a * 0.75f));
        // The bright rim of the pane.
        p.box(2, 2, w - 4, h - 4, 16, 0, Theme.alpha(0xFFFF8A9A, a * 0.8f));
    }
}

final class ArrowSupply extends HudVisual {
    private final Setting<Boolean> hide = flag("hide-at-none", "Leave it out while you have none.", false);
    private final Setting<Boolean> kinds = flag("kinds", "Count spectral and tipped arrows on their own.", true);
    private final Setting<Integer> low = count("warn-below", "Turns amber below this many.", 16, 0, 256);
    private final ItemStack[] pictures = new ItemStack[3];
    private final int[] counts = new int[3];
    private final String[] said = {"0", "0", "0"};
    private int all;
    private long at = -20;

    ArrowSupply() {
        super("arrow-supply", "How many arrows you carry, with the spectral and tipped ones.");
        Pill.spot(this);
    }

    private void look() {
        long now = HudOverlay.stamp();
        if (now - at < 4 && now >= at) return;
        at = now;
        java.util.Arrays.fill(counts, 0);
        if (mc.player != null)
            for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
                ItemStack s = mc.player.getInventory().getItem(i);
                int kind = s.is(Items.ARROW) ? 0 : s.is(Items.SPECTRAL_ARROW) ? 1 : s.is(Items.TIPPED_ARROW) ? 2 : -1;
                if (kind >= 0) counts[kinds.get() ? kind : 0] += s.getCount();
            }
        all = counts[0] + counts[1] + counts[2];
        for (int i = 0; i < 3; i++) said[i] = String.valueOf(counts[i]);
    }

    private boolean shows(int i) { return i == 0 || counts[i] > 0; }

    @Override float width(Glass p, boolean preview) {
        look();
        float w = 16;
        for (int i = 0; i < 3; i++) if (shows(i)) w += 28 + p.textWidth(said[i], 14);
        return w;
    }

    @Override float height(boolean preview) { return !preview && hide.get() && all == 0 ? 0 : Pill.H; }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        if (pictures[0] == null) {
            pictures[0] = new ItemStack(Items.ARROW);
            pictures[1] = new ItemStack(Items.SPECTRAL_ARROW);
            pictures[2] = new ItemStack(Items.TIPPED_ARROW);
        }
        panel(p, x, y, w, h, h / 2);
        float cx = x + 11;
        for (int i = 0; i < 3; i++) {
            if (!shows(i)) continue;
            item(p, pictures[i], cx, y + h / 2 - 8, 16, false);
            HudOverlay.text(p, said[i], cx + 19, y + h / 2, 14, all < low.get() ? Theme.AMBER : Theme.text());
            cx += 28 + p.textWidth(said[i], 14);
        }
    }
}

/** The time until something can be used again. The game only knows the share that is left, so the length is read off its pace. */
abstract class Cooling extends Chip {
    private float before;
    private double total;

    Cooling(String name, String description, Item picture, float x) {
        super(name, 1, description, x, 0.62f);
        standing = picture;
    }

    abstract ItemStack cooling();

    @Override void look() {
        ItemStack stack = cooling();
        float left = mc.player.getCooldowns().getCooldownPercent(stack, 0);
        if (left <= 0) {
            before = 0;
            total = 0;
            return;
        }
        double pace = before - left;
        if (pace > 1e-4) total = 1 / pace;
        else if (total == 0) {
            UseCooldown known = stack.get(DataComponents.USE_COOLDOWN);
            total = known != null ? known.ticks() : 100;
        }
        before = left;
        text = String.format(Locale.ROOT, "%.1f s", left * total / 20);
        bar = 1 - left;
    }

    @Override String sample() { return "0.8 s"; }
}

final class DamageArc extends ScreenMod {
    private static final int KEPT = 6;
    private final Setting<SettingColor> color = color("color", "Color of the arc.", new SettingColor(255, 120, 132));
    private final Setting<Integer> radius = count("radius", "How far from the crosshair.", 34, 16, 120);
    private final Setting<Double> stay = number("duration", "Seconds until it is gone.", 1.4, 0.3, 4);
    private final double[] fromX = new double[KEPT], fromZ = new double[KEPT];
    private final long[] at = new long[KEPT];
    private int next;

    DamageArc() { super(Visuals.Group.WORLD, "damage-arc", "A slim arc close to the crosshair that points to what hurt you."); }

    @Override public void onDeactivate() {
        super.onDeactivate();
        java.util.Arrays.fill(at, 0);
    }

    /** On the network thread. */
    @EventHandler
    private void onPacket(PacketEvent.Receive event) {
        if (event.packet instanceof ClientboundDamageEventPacket packet) mc.execute(() -> {
            if (!isActive() || mc.player == null || mc.level == null || packet.entityId() != mc.player.getId()) return;
            Entity by = mc.level.getEntity(packet.sourceCauseId() >= 0 ? packet.sourceCauseId() : packet.sourceDirectId());
            Vec3 from = packet.sourcePosition().orElse(by == null || by == mc.player ? null : by.position());
            if (from == null) return;
            fromX[next] = from.x;
            fromZ[next] = from.z;
            at[next] = System.nanoTime();
            next = (next + 1) % KEPT;
        });
    }

    @Override void paint(Glass p, float w, float h) {
        long now = System.nanoTime();
        for (int i = 0; i < KEPT; i++) {
            float t = at[i] == 0 ? 1 : (float) ((now - at[i]) / 1e9 / stay.get());
            if (t >= 1) continue;
            float yaw = (float) Math.toDegrees(Math.atan2(mc.player.getX() - fromX[i], fromZ[i] - mc.player.getZ()));
            float middle = (yaw - mc.gameRenderer.mainCamera().yRot()) / 360, a = (1 - t) * (1 - t), r = radius.get() + (1 - Math.min(1, t * 8)) * 8;
            int c = color.get().getPacked();
            CombatSet.arc(p, w / 2, h / 2, r, middle - 0.085f, middle + 0.085f, 5, Theme.alpha(c, a * 0.22f));
            CombatSet.arc(p, w / 2, h / 2, r, middle - 0.06f, middle + 0.06f, 2, Theme.alpha(c, a * 0.95f));
        }
    }
}

final class AttackRing extends ScreenMod {
    private final Setting<SettingColor> color = color("color", "Color of the ring.", CYAN);
    private final Setting<Integer> radius = count("radius", "How far from the crosshair.", 15, 8, 60);
    private final Setting<Double> thick = number("thickness", "How thick the line is.", 2, 0.8, 5);
    private final Setting<Boolean> always = flag("when-ready", "Keep a faint ring while you are ready to hit.", false);
    private float glow;
    private boolean ready = true;
    private long before;

    AttackRing() { super(Visuals.Group.FIRST_PERSON, "attack-ring", "A ring around the crosshair that fills up until your weapon hits at full strength."); }

    @Override void paint(Glass p, float w, float h) {
        long now = System.nanoTime();
        float ms = Math.min(100, (now - before) / 1e6f), full = mc.player.getAttackStrengthScale(mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        before = now;
        if (full >= 1 && !ready) glow = 1;
        ready = full >= 1;
        glow = Glass.ease(glow, 0, ms);
        if (!mc.options.getCameraType().isFirstPerson() || ready && glow < 0.02f && !always.get()) return;
        float cx = w / 2, cy = h / 2, r = radius.get() + glow * 2, t = thick.get().floatValue();
        int c = color.get().getPacked();
        if (ready) {
            p.ring(cx, cy, r + t / 2, t, Theme.alpha(c, Math.max(always.get() ? 0.3f : 0, glow)));
            return;
        }
        p.ring(cx, cy, r + t / 2, t, Theme.alpha(0xFFFFFFFF, 0.14f));
        CombatSet.arc(p, cx, cy, r, 0, full, t, Theme.alpha(c, 0.55f + 0.45f * full));
    }
}

final class BowCharge extends Chip {
    BowCharge() { super("bow-charge", 1, "How far a bow, crossbow or trident is drawn, and whether you have an arrow.", 0.5f, 0.57f); }

    @Override void look() {
        ItemStack held = mc.player.getMainHandItem(), using = mc.player.isUsingItem() ? mc.player.getUseItem() : ItemStack.EMPTY;
        if (using.getItem() instanceof BowItem) says(using, BowItem.getPowerForTime(mc.player.getTicksUsingItem()), "Full");
        else if (using.getItem() instanceof CrossbowItem) says(using, (float) mc.player.getTicksUsingItem() / Math.max(1, CrossbowItem.getChargeDuration(using, mc.player)), "Let go");
        else if (using.is(Items.TRIDENT)) says(using, mc.player.getTicksUsingItem() / 10f, "Ready");
        else if (held.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(held)) {
            icon = held;
            text = "Loaded";
            tint = Theme.CHECK;
        } else if (held.getItem() instanceof BowItem || held.getItem() instanceof CrossbowItem) {
            // Only worth a word if there is nothing to shoot.
            if (mc.player.hasInfiniteMaterials() || !mc.player.getProjectile(held).isEmpty()) return;
            icon = held;
            text = "No arrows";
            tint = Theme.WARN;
        }
    }

    private void says(ItemStack bow, float power, String done) {
        icon = bow;
        bar = Math.clamp(power, 0, 1);
        text = bar >= 1 ? done : Math.round(bar * 100) + "%";
        tint = bar >= 1 ? Theme.CHECK : 0;
        barColor = bar >= 1 ? Theme.CHECK : 0;
    }

    @Override String sample() { return "Bow 75%"; }
}

final class TargetArmor extends Chip {
    private final Setting<Integer> stay = count("duration", "Seconds it stays after a hit.", 6, 1, 30);
    private final Setting<Boolean> tough = flag("toughness", "Add the armor's toughness.", true);
    private LivingEntity target;
    private long at;

    TargetArmor() {
        super("target-armor", 5, "How much armor the one you hit last wears, as far as it can be seen.");
        standing = Items.DIAMOND_CHESTPLATE;
    }

    @Override public void onDeactivate() { target = null; }

    @EventHandler
    private void onAttack(AttackEntityEvent event) {
        if (!(event.entity instanceof LivingEntity living)) return;
        target = living;
        at = HudOverlay.stamp();
    }

    /** What the worn pieces add up to; servers do not always send the sum. */
    private static double worn(LivingEntity on, Holder<Attribute> what) {
        double[] sum = {0};
        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            if (!slot.isArmor()) continue;
            on.getItemBySlot(slot).forEachModifier(slot, (attribute, modifier) -> { if (attribute.equals(what)) sum[0] += modifier.amount(); });
        }
        return sum[0];
    }

    @Override void look() {
        if (target == null || target.isRemoved() || target.isDeadOrDying() || HudOverlay.stamp() - at > stay.get() * 20L) {
            target = null;
            return;
        }
        double armor = Math.min(30, Math.max(target.getArmorValue(), worn(target, Attributes.ARMOR)));
        double toughness = Math.max(worn(target, Attributes.ARMOR_TOUGHNESS), target.getAttributes().hasAttribute(Attributes.ARMOR_TOUGHNESS) ? target.getAttributeValue(Attributes.ARMOR_TOUGHNESS) : 0);
        text = String.format(Locale.ROOT, tough.get() ? "%.0f / 20 • %.0f tough" : "%.0f / 20", armor, toughness);
        bar = (float) Math.min(1, armor / 20);
    }

    @Override String sample() { return "16 / 20 • 8 tough"; }
}

/** Two small ticks beside the crosshair when a hit lands for which sprinting was started anew. */
final class SprintResetFlash extends ScreenMod {
    private final Setting<SettingColor> color = color("color", "Color of the ticks.", new SettingColor(150, 240, 190));
    private int target = -1;
    private boolean released = true;
    private long tried, at;

    SprintResetFlash() { super(Visuals.Group.FIRST_PERSON, "sprint-reset-flash", "A small tick at the crosshair when you hit right after starting to sprint again."); }

    @EventHandler
    private void onTick(TickEvent.Post event) { if (mc.player != null && !mc.player.isSprinting()) released = true; }

    @EventHandler
    private void onAttack(AttackEntityEvent event) {
        if (!mc.player.isSprinting() || !released) return;
        released = false;
        target = event.entity.getId();
        tried = System.nanoTime();
    }

    /** On the network thread. */
    @EventHandler
    private void onPacket(PacketEvent.Receive event) {
        if (event.packet instanceof ClientboundDamageEventPacket packet) mc.execute(() -> {
            if (!isActive() || packet.entityId() != target || System.nanoTime() - tried > 700_000_000L) return;
            target = -1;
            at = System.nanoTime();
        });
    }

    @Override void paint(Glass p, float w, float h) {
        float t = at == 0 ? 1 : (System.nanoTime() - at) / 3.2e8f;
        if (t >= 1) return;
        int c = Theme.alpha(color.get().getPacked(), 1 - t * t);
        float cx = w / 2, cy = h / 2, r = 11 + t * 4;
        for (int side = -1; side <= 1; side += 2) {
            p.stroke(cx + side * (r + 4), cy - 4, cx + side * r, cy, 2, c);
            p.stroke(cx + side * r, cy, cx + side * (r + 4), cy + 4, 2, c);
        }
    }
}

final class CrystalCooldown extends Chip {
    private final Setting<Integer> pace = count("pace", "How many ticks you want between two of them.", 10, 1, 40);
    private final Setting<Boolean> anchors = flag("respawn-anchors", "Respawn anchors, too.", true);
    private long at = Long.MIN_VALUE / 2;
    private float gap;

    CrystalCooldown() { super("crystal-cooldown", 1, "Helps you keep a steady pace with end crystals and respawn anchors.", 0.5f, 0.66f); }

    private void used(Item picture) {
        long now = System.nanoTime();
        gap = Math.min(9.99f, (now - at) / 1e9f);
        at = now;
        show(picture);
    }

    @EventHandler
    private void onInteract(InteractBlockEvent event) {
        ItemStack held = mc.player.getItemInHand(event.hand);
        if (held.is(Items.END_CRYSTAL)) used(Items.END_CRYSTAL);
        else if (anchors.get() && (held.is(Items.RESPAWN_ANCHOR) || mc.level.getBlockState(event.result.getBlockPos()).is(Blocks.RESPAWN_ANCHOR))) used(Items.RESPAWN_ANCHOR);
    }

    @EventHandler
    private void onAttack(AttackEntityEvent event) { if (event.entity instanceof EndCrystal) used(Items.END_CRYSTAL); }

    @Override void look() {
        float since = (System.nanoTime() - at) / 1e9f;
        if (since > 3) return;
        bar = Math.min(1, since * 20 / pace.get());
        boolean ready = bar >= 1;
        text = ready ? "Ready • " + String.format(Locale.ROOT, "%.2f s", gap) : "Wait";
        tint = ready ? Theme.CHECK : 0;
        barColor = ready ? Theme.CHECK : Theme.AMBER;
    }

    @Override String sample() { return "Crystal pace"; }
}

final class DebuffWarning extends Chip {
    private final Setting<Boolean> flash = flag("flash", "Flash for a moment when a new one starts.", true);
    private static final List<Holder<MobEffect>> BAD = List.of(MobEffects.WITHER, MobEffects.POISON, MobEffects.SLOWNESS, MobEffects.WEAKNESS);
    private int had;
    private long since;

    DebuffWarning() { super("debuff-warning", 2, "Warns you of poison, wither, slowness and weakness.", 0.5f, 0.36f); }

    @Override void look() {
        int has = 0;
        for (int i = 0; i < BAD.size(); i++) {
            MobEffectInstance e = mc.player.getEffect(BAD.get(i));
            if (e == null) continue;
            has |= 1 << i;
            text += (text.isEmpty() ? "" : " • ") + e.getEffect().value().getDisplayName().getString() + (e.getAmplifier() > 0 ? " " + (e.getAmplifier() + 1) : "")
                + (e.isInfiniteDuration() ? "" : " " + (e.getDuration() + 19) / 20 + "s");
        }
        if ((has & ~had) != 0) since = System.nanoTime();
        had = has;
        tint = Theme.WARN;
    }

    @Override boolean pictured() { return true; }

    @Override void picture(Glass p, float x, float cy) {
        float cx = x + 7;
        p.stroke(cx, cy - 6, cx - 6.5f, cy + 5, 1.4f, Theme.WARN);
        p.stroke(cx, cy - 6, cx + 6.5f, cy + 5, 1.4f, Theme.WARN);
        p.stroke(cx - 6.5f, cy + 5, cx + 6.5f, cy + 5, 1.4f, Theme.WARN);
        p.stroke(cx, cy - 2, cx, cy + 1.5f, 1.6f, Theme.text());
    }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        float seconds = (System.nanoTime() - since) / 1e9f;
        if (had != 0 && flash.get() && !Glass.still() && seconds < 2)
            p.glow(x, y, w, h, h / 2, Theme.alpha(0xFFFF5A6A, (0.5f + 0.5f * (float) Math.sin(seconds * 14)) * (1 - seconds / 2)), 5);
        super.draw(p, x, y, w, h);
    }

    @Override String sample() { return "Poison 8s"; }
}

/** Looks through the blocks around you now and then, and keeps the places of what it looked for. */
final class Finds {
    interface Wanted { boolean is(net.minecraft.world.level.block.state.BlockState state, BlockPos at); }

    private final List<BlockPos> found = new ArrayList<>();
    private final BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();

    List<BlockPos> list() { return found; }

    void clear() { found.clear(); }

    /** A cube this far each way around you, up to so many finds. */
    void look(net.minecraft.client.Minecraft mc, int wide, int high, int most, Wanted wanted) {
        found.clear();
        if (mc.player == null || mc.level == null) return;
        BlockPos me = mc.player.blockPosition();
        for (int y = Math.max(mc.level.getMinY(), me.getY() - high); y <= Math.min(mc.level.getMaxY(), me.getY() + high); y++)
            for (int x = -wide; x <= wide; x++)
                for (int z = -wide; z <= wide; z++) {
                    at.set(me.getX() + x, y, me.getZ() + z);
                    var state = mc.level.getBlockState(at);
                    if (state.isAir() || !wanted.is(state, at)) continue;
                    found.add(at.immutable());
                    if (found.size() >= most) return;
                }
    }
}

final class CobwebHighlight extends Tweak {
    private final Setting<SettingColor> color = color("color", "Color of the outline.", new SettingColor(190, 235, 255));
    private final Setting<Double> fill = number("fill", "How strong the inside is tinted.", 0.22, 0, 0.8);
    private final Setting<Integer> far = count("range", "How far around you, in blocks.", 10, 3, 16);
    private final Finds webs = new Finds();
    private final Color line = new Color(), side = new Color();

    CobwebHighlight() { super(Visuals.Group.WORLD, "cobweb-highlight", "Outlines the cobwebs near you that are in sight."); }

    @Override public void onDeactivate() { webs.clear(); }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (HudOverlay.stamp() % 8 == 0) webs.look(mc, far.get(), Math.min(8, far.get()), 200, (state, at) -> state.is(Blocks.COBWEB));
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (webs.list().isEmpty() || hidden() || Shots.hiding()) return;
        line.set(color.get());
        side.set(color.get()).a((int) (fill.get() * 255));
        for (BlockPos at : webs.list())
            event.depthRenderer.box(at.getX() + 0.01, at.getY() + 0.01, at.getZ() + 0.01, at.getX() + 0.99, at.getY() + 0.99, at.getZ() + 0.99, side, line,
                meteordevelopment.meteorclient.renderer.ShapeMode.Both, 0);
    }
}

final class HitSoundTuner extends Tweak {
    final Setting<Double> pitch = number("pitch", "How high your hits sound. 1 is the usual.", 1.15, 0.5, 2);
    final Setting<Double> volume = number("volume", "How loud they are. 1 is the usual.", 0.8, 0, 1);
    final Setting<Boolean> soft = flag("weak-hits", "Weak hits and misses, too.", true);

    HitSoundTuner() { super(Visuals.Group.WORLD, "hit-sound-tuner", "Changes the pitch and volume of the game's own hit sounds. Only you hear it."); }

    @Override public void onActivate() { Hooks.hitSound = this; }
    @Override public void onDeactivate() { Hooks.hitSound = null; }
}

final class ShieldOpacity extends Tweak {
    final Setting<Integer> percent = count("opacity", "How solid your shield is, in percent.", 45, 5, 100);
    final Setting<Boolean> raised = flag("only-raised", "Only while you hold it up.", true);

    ShieldOpacity() { super(Visuals.Group.FIRST_PERSON, "shield-opacity", "Lets you see through your own shield in first person."); }

    @Override public void onActivate() { Hooks.shield = this; }
    @Override public void onDeactivate() { Hooks.shield = null; }
}

/** The flash over what you hit yourself; Hit Color is for everything that is hurt. It has a row of its own in the game's little overlay picture. */
final class StruckColor extends Tweak {
    static final int ROW = 5, USUAL = 3;
    private final Setting<SettingColor> color = color("color", "What flashes over them.", VIOLET);
    private final Setting<Double> strength = number("strength", "How much of the thing itself is covered.", 0.5, 0, 1);
    private final int[] struck = new int[16];
    private int next;

    StruckColor() { super(Visuals.Group.WORLD, "hit-flash-color", "The color of the flash over players and mobs that you hit yourself."); }

    @Override public void onActivate() {
        java.util.Arrays.fill(struck, -1);
        Hooks.struck = this;
    }

    @Override public void onDeactivate() {
        Hooks.struck = null;
        DynamicTexture texture = texture();
        if (texture != null) paint(texture, texture.getPixels().getPixel(0, USUAL));
    }

    boolean hit(int id) {
        for (int one : struck) if (one == id) return true;
        return false;
    }

    @EventHandler
    private void onAttack(AttackEntityEvent event) {
        if (hit(event.entity.getId())) return;
        struck[next] = event.entity.getId();
        next = (next + 1) % struck.length;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        int wanted = Math.round((1 - strength.get().floatValue()) * 255) << 24 | color.get().getPacked() & 0xFFFFFF;
        DynamicTexture texture = texture();
        // Another color for all hits may have been painted over it.
        if (texture != null && texture.getPixels().getPixel(0, ROW) != wanted) paint(texture, wanted);
    }

    private DynamicTexture texture() { return mc.gameRenderer == null ? null : ((dev.aqua.mixin.OverlayAccessor) mc.gameRenderer.overlayTexture()).aqua$texture(); }

    private static void paint(DynamicTexture texture, int argb) {
        for (int x = 0; x < 16; x++) texture.getPixels().setPixel(x, ROW, argb);
        texture.upload();
    }
}
