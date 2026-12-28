/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import meteordevelopment.meteorclient.events.entity.player.AttackEntityEvent;
import meteordevelopment.meteorclient.events.entity.player.BreakBlockEvent;
import meteordevelopment.meteorclient.events.meteor.MouseClickEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.misc.input.KeyAction;
import meteordevelopment.meteorclient.utils.world.TickRate;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The widgets that came with 1.2.4. */
final class MoreHud {
    private MoreHud() {}

    static List<Visual> all() {
        return List.of(new CompassBar(), new SkyDial(), new MouseStrokes(), new SpeedGraph(), new TpsGraph(), new PackPill(), new MiningRate(), new XpRate(), new JumpLength(), new TopSpeed(),
            new KillTally(), new KillStreak(), new DamageRate(), new Accuracy(), new FillLevel(), new PetStatus(), new VillagerCard());
    }
}

/** Whom you have hit lately, to tell whose death was your doing. */
final class Fight {
    private final LivingEntity[] hit = new LivingEntity[8];
    private final long[] at = new long[8];
    private int next;

    void hit(Entity entity) {
        if (!(entity instanceof LivingEntity living)) return;
        for (int i = 0; i < hit.length; i++)
            if (hit[i] == living) {
                at[i] = HudOverlay.stamp();
                return;
            }
        hit[next] = living;
        at[next] = HudOverlay.stamp();
        next = (next + 1) % hit.length;
    }

    /** How many of them died since the last call; to be asked once a tick. */
    int died() {
        int n = 0;
        for (int i = 0; i < hit.length; i++) {
            if (hit[i] == null) continue;
            boolean dead = hit[i].isDeadOrDying();
            if (dead) n++;
            if (dead || hit[i].isRemoved() || HudOverlay.stamp() - at[i] > 100) hit[i] = null;
        }
        return n;
    }

    void clear() { java.util.Arrays.fill(hit, null); }
}

final class CompassBar extends HudVisual {
    private static final String[] NAMES = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
    private static final float WIDE = 300;
    private final Setting<Integer> view = count("view", "How many degrees it spans.", 160, 60, 300);
    private final Setting<Boolean> degrees = flag("degrees", "Your heading as a number below it.", true);
    private String said = "";
    private int heading = -1;

    CompassBar() {
        super("compass-bar", "A strip with the points of the compass that turns with you.");
        home(0.5f, 0.13f);
    }

    @Override float width(Glass p, boolean preview) { return WIDE; }
    @Override float height(boolean preview) { return degrees.get() ? 40 : 28; }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        panel(p, x, y, w, h, 12);
        float yaw = mc.player == null ? 180 : mc.gameRenderer.mainCamera().yRot(), half = view.get() / 2f, middle = x + w / 2, per = (w / 2 - 14) / half;
        for (int a = 0; a < 360; a += 15) {
            float off = Mth.wrapDegrees(a - yaw), away = Math.abs(off) / half;
            if (away >= 1) continue;
            float cx = middle + off * per, fade = Math.min(1, (1 - away) * 2.5f);
            if (a % 45 != 0) p.box(cx - 0.5f, y + 11, 1, 6, 0, Theme.alpha(Theme.dim(), fade), 0);
            else {
                String name = NAMES[a / 45];
                float px = a % 90 == 0 ? 15 : 11;
                HudOverlay.text(p, name, cx - p.textWidth(name, px) / 2, y + 14, px, Theme.alpha(a == 180 ? Theme.accent() : Theme.text(), fade));
            }
        }
        p.box(middle - 1, y + 2, 2, 4, 1, Theme.accent(), 0);
        if (!degrees.get()) return;
        // Counted from north, as on a real compass.
        int now = Math.floorMod(Math.round(yaw) + 180, 360);
        if (now != heading) said = (heading = now) + "°";
        HudOverlay.text(p, said, middle - p.textWidth(said, 11) / 2, y + 31, 11, Theme.dim());
    }
}

final class SkyDial extends HudVisual {
    private String said = "";
    private int minute = -1;

    SkyDial() {
        super("sky-dial", "Sun and moon on their way across the sky, with the time of the world.");
        home(0.83f, 0.03f);
    }

    @Override float width(Glass p, boolean preview) { return 124; }
    @Override float height(boolean preview) { return 62; }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        panel(p, x, y, w, h, 14);
        int of = mc.level == null ? 3000 : (int) Math.floorMod(mc.level.getOverworldClockTime(), 24000L);
        boolean day = of < 12000;
        float cx = x + w / 2, foot = y + 42, r = 32, t = of % 12000 / 12000f;
        for (int i = 0; i < 14; i++) {
            double a = Math.PI * i / 14, b = Math.PI * (i + 1) / 14;
            p.stroke(cx - (float) Math.cos(a) * r * 1.4f, foot - (float) Math.sin(a) * r, cx - (float) Math.cos(b) * r * 1.4f, foot - (float) Math.sin(b) * r, 1.2f, Theme.alpha(Theme.dim(), i < t * 14 ? 0.8f : 0.35f));
        }
        float sx = cx - (float) Math.cos(Math.PI * t) * r * 1.4f, sy = foot - (float) Math.sin(Math.PI * t) * r;
        int light = day ? 0xFFFFD873 : 0xFFCFE0FF;
        p.orb(sx, sy, 16, Theme.alpha(light, 0.5f));
        p.box(sx - 5, sy - 5, 10, 10, 5, light, 0);
        int now = Math.floorMod(of * 60 / 1000 + 360, 1440);
        if (now != minute) said = Readouts.say("%02d:%02d", (minute = now) / 60, now % 60);
        HudOverlay.text(p, said, cx - p.textWidth(said, 13) / 2, y + h - 11, 13, Theme.text());
    }
}

final class MouseStrokes extends HudVisual {
    private final Setting<Double> gain = number("sensitivity", "How far the light moves.", 1, 0.2, 4);
    private float yaw, pitch, dx, dy;
    private long last = System.nanoTime();

    MouseStrokes() {
        super("mouse-strokes", "How you move your mouse, as a light on a pad of glass.");
        home(0.14f, 0.986f);
    }

    @Override float width(Glass p, boolean preview) { return 104; }
    @Override float height(boolean preview) { return 68; }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        long now = System.nanoTime();
        float ms = Math.clamp((now - last) / 1e6f, 1, 100);
        last = now;
        if (mc.player != null) {
            float k = gain.get().floatValue() * 40 / ms, wantX = Math.clamp(Mth.wrapDegrees(mc.player.getYRot() - yaw) * k, -40, 40), wantY = Math.clamp((mc.player.getXRot() - pitch) * k, -22, 22);
            yaw = mc.player.getYRot();
            pitch = mc.player.getXRot();
            dx = Glass.ease(dx, wantX, ms * 1.5f);
            dy = Glass.ease(dy, wantY, ms * 1.5f);
        }
        panel(p, x, y, w, h, 12);
        float cx = x + w / 2, cy = y + h / 2;
        p.box(cx - 1, y + 10, 2, h - 20, 1, Theme.pill(), 0);
        p.box(x + 10, cy - 1, w - 20, 2, 1, Theme.pill(), 0);
        p.stroke(cx, cy, cx + dx, cy + dy, 2, Theme.alpha(Theme.accent(), 0.5f));
        p.glow(cx + dx - 5, cy + dy - 5, 10, 10, 5, Theme.accent(), 3);
        p.box(cx + dx - 5, cy + dy - 5, 10, 10, 5, Theme.active(), Theme.specular());
    }
}

final class SpeedGraph extends Graph {
    private Vec3 before;

    SpeedGraph() {
        super("speed-graph", "Speed", "How fast you were over the last quarter of a minute.", 0.66f);
        home(0.7f, 0.66f);
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || HudOverlay.stamp() % 5 != 0) return;
        Vec3 here = mc.player.position();
        double speed = before == null ? 0 : Math.hypot(here.x - before.x, here.z - before.z) * 4;
        before = here;
        // A teleport is no speed.
        if (speed < 200) add((float) speed, Readouts.say("%.1f b/s", speed));
    }

    @Override int color(float value) { return Theme.accent(); }
}

final class TpsGraph extends Graph {
    TpsGraph() {
        super("tps-graph", "TPS", "How fast the server ran over the last minute.", 0.77f);
        home(0.7f, 0.77f);
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || HudOverlay.stamp() % 20 != 0) return;
        float tps = TickRate.INSTANCE.getTickRate();
        add(tps, Readouts.say("%.1f", tps));
    }

    @Override int color(float value) { return value < 12 ? Theme.WARN : value < 17 ? Theme.AMBER : Theme.accent(); }
}

final class PackPill extends Pill {
    PackPill() { super("resource-pack-display", "Pack", 40, "The resource pack on top of the others."); }

    @Override String now() {
        Pack top = null;
        for (Pack pack : mc.getResourcePackRepository().getSelectedPacks()) if (!pack.isRequired() && !pack.isFixedPosition()) top = pack;
        String name = top == null ? "Default" : top.getTitle().getString();
        return name.length() > 26 ? name.substring(0, 25) + "…" : name;
    }
}

/** What happened within the last minute. */
final class Minute {
    private record Part(long at, int amount) {}

    private final Deque<Part> parts = new ArrayDeque<>();
    private int sum;

    void add(int amount) {
        parts.addLast(new Part(System.nanoTime(), amount));
        sum += amount;
    }

    int sum() {
        long now = System.nanoTime();
        while (!parts.isEmpty() && now - parts.getFirst().at > 60_000_000_000L) sum -= parts.removeFirst().amount;
        return sum;
    }

    void clear() {
        parts.clear();
        sum = 0;
    }
}

final class MiningRate extends Pill {
    private final Minute minute = new Minute();

    MiningRate() { super("mining-rate", "Mined", 5, "How many blocks you broke within the last minute."); }

    @Override public void onActivate() { minute.clear(); }

    @EventHandler
    private void onBreak(BreakBlockEvent event) { minute.add(1); }

    @Override String now() { return minute.sum() + " / min"; }
}

final class XpRate extends Pill {
    private final Minute minute = new Minute();
    private int before = -1;

    XpRate() { super("experience-rate", "XP gained", 5, "How much experience you got within the last minute."); }

    @Override public void onActivate() {
        minute.clear();
        before = -1;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null) return;
        int now = mc.player.totalExperience;
        if (before >= 0 && now > before) minute.add(now - before);
        before = now;
    }

    @Override String now() { return minute.sum() + " / min"; }
}

final class JumpLength extends Pill {
    private Vec3 from, ground;
    private double last, best;

    JumpLength() { super("jump-distance", "Jump", 1, "How far your last jump took you, and your best one since you switched it on."); }

    @Override public void onActivate() {
        from = ground = null;
        last = best = 0;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null) return;
        Vec3 here = mc.player.position();
        if (mc.player.onGround()) {
            if (from != null) {
                last = Math.hypot(here.x - from.x, here.z - from.z);
                if (last > 100) last = 0;
                best = Math.max(best, last);
            }
            from = null;
            ground = here;
        } else if (mc.player.isFallFlying() || mc.player.isInWater() || mc.player.isPassenger() || mc.player.getAbilities().flying) from = ground = null;
        else if (from == null && ground != null && here.y > ground.y) from = ground;
    }

    @Override String now() { return Readouts.say("%.2f • best %.2f", last, best); }
}

final class TopSpeed extends Pill {
    private Vec3 before;
    private double top;

    TopSpeed() { super("top-speed", "Top speed", 4, "The fastest you have been since you switched it on."); }

    @Override public void onActivate() {
        before = null;
        top = 0;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null) return;
        Vec3 here = mc.player.position();
        double speed = before == null ? 0 : Math.hypot(here.x - before.x, here.z - before.z) * 20;
        before = here;
        if (speed < 200) top = Math.max(top, speed);
    }

    @Override String now() { return Readouts.say("%.1f b/s", top); }
}

final class KillTally extends Tally {
    private final Fight fight = new Fight();

    KillTally() { super("kill-counter", "Kills", "How many of those you hit have died."); }

    @Override public void onDeactivate() { fight.clear(); }

    @EventHandler
    private void onHit(AttackEntityEvent event) { fight.hit(event.entity); }

    @EventHandler
    private void onTick(TickEvent.Post event) { count += fight.died(); }
}

final class KillStreak extends Pill {
    private final Fight fight = new Fight();
    private int streak, best;

    KillStreak() { super("kill-streak", "Streak", 2, "Kills since you last died, and your best streak."); }

    @Override public void onActivate() { streak = best = 0; }
    @Override public void onDeactivate() { fight.clear(); }

    @EventHandler
    private void onHit(AttackEntityEvent event) { fight.hit(event.entity); }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        streak += fight.died();
        best = Math.max(best, streak);
        if (mc.player != null && mc.player.isDeadOrDying()) streak = 0;
    }

    @Override String now() {
        tint = streak >= 3 ? Theme.accent() : 0;
        return streak + " • best " + best;
    }
}

final class DamageRate extends Pill {
    private static final int SPAN = 100;
    private final float[] lost = new float[SPAN];
    private LivingEntity target;
    private float had, sum;
    private int at;

    DamageRate() { super("dps-meter", "Damage", 4, "How much health a second whatever you hit has lost over the last five seconds."); }

    @Override public void onActivate() {
        java.util.Arrays.fill(lost, 0);
        sum = 0;
        target = null;
    }

    @Override public void onDeactivate() { target = null; }

    @EventHandler
    private void onHit(AttackEntityEvent event) {
        if (!(event.entity instanceof LivingEntity hit) || hit == target) return;
        target = hit;
        had = hit.getHealth();
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        at = (at + 1) % SPAN;
        sum -= lost[at];
        lost[at] = 0;
        if (target == null) return;
        float has = target.getHealth();
        if (has < had) sum += lost[at] = had - has;
        had = has;
        if (target.isRemoved() || target.isDeadOrDying()) target = null;
    }

    @Override String now() { return Readouts.say("%.1f / s", Math.max(0, sum / 5)); }
}

final class Accuracy extends Pill {
    private int swings, hits;

    Accuracy() { super("accuracy-display", "Accuracy", 2, "How many of your swings hit. Those at blocks don't count, and it starts over when switched on."); }

    @Override public void onActivate() { swings = hits = 0; }

    @EventHandler
    private void onClick(MouseClickEvent event) {
        if (event.action != KeyAction.Press || mc.gui.screen() != null || event.button() != mc.options.keyAttack.getDefaultKey().getValue()) return;
        if (mc.hitResult == null || mc.hitResult.getType() != HitResult.Type.BLOCK) swings++;
    }

    @EventHandler
    private void onHit(AttackEntityEvent event) { hits++; }

    @Override String now() { return swings == 0 ? "–" : Math.min(100, Math.round(100f * hits / Math.max(swings, hits))) + "% • " + hits + " / " + Math.max(swings, hits); }
}

final class FillLevel extends Pill {
    private static final IntegerProperty[] KINDS = {BlockStateProperties.LEVEL_HONEY, BlockStateProperties.LEVEL_COMPOSTER, BlockStateProperties.LEVEL_CAULDRON, BlockStateProperties.RESPAWN_ANCHOR_CHARGES};
    private static final int[] FULL = {5, 8, 3, 4};

    FillLevel() { super("fill-level", "Filled", 4, "How full the hive, composter, cauldron or respawn anchor you look at is."); }

    @Override String now() {
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return "";
        BlockState state = mc.level.getBlockState(hit.getBlockPos());
        for (int i = 0; i < KINDS.length; i++)
            if (state.hasProperty(KINDS[i])) {
                int has = state.getValue(KINDS[i]);
                tint = has >= FULL[i] ? Theme.CHECK : 0;
                return has >= FULL[i] ? "full" : has + " / " + FULL[i];
            }
        return "";
    }
}

final class PetStatus extends HudVisual {
    private record Pet(String name, float left, String says) {}

    private static final List<Pet> SAMPLES = List.of(new Pet("Wolf", 0.8f, "12 m"), new Pet("Cat", 0.35f, "4 m"));
    private final Setting<Integer> most = count("most", "How many it lists.", 6, 1, 16);
    private List<Pet> pets = List.of();
    private long at = -20;

    PetStatus() {
        super("pet-status", "Your tamed animals nearby, how they are and how far away.");
        home(0.991f, 0.42f);
    }

    private List<Pet> look(boolean preview) {
        if (HudOverlay.stamp() - at >= 10 || HudOverlay.stamp() < at) {
            at = HudOverlay.stamp();
            List<Pet> found = new ArrayList<>();
            if (mc.level != null && mc.player != null)
                for (Entity e : mc.level.entitiesForRendering()) {
                    if (found.size() >= most.get() || !(e instanceof OwnableEntity owned) || !(e instanceof LivingEntity pet) || owned.getOwnerReference() == null || pet.isDeadOrDying()) continue;
                    if (owned.getOwnerReference().getUUID().equals(mc.player.getUUID())) found.add(new Pet(e.getName().getString(), Readouts.health(pet), Math.round(e.distanceTo(mc.player)) + " m"));
                }
            pets = found;
        }
        return preview && pets.isEmpty() ? SAMPLES : pets;
    }

    @Override float width(Glass p, boolean preview) { return 170; }
    @Override float height(boolean preview) { return look(preview).isEmpty() ? 0 : look(preview).size() * 26 + 10; }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        panel(p, x, y, w, h, 12);
        List<Pet> all = pets.isEmpty() ? SAMPLES : pets;
        for (int i = 0; i < all.size(); i++) {
            Pet pet = all.get(i);
            float cy = y + 5 + i * 26;
            p.line(pet.name, x + 12, cy + 10, 13, Theme.text(), 100);
            HudOverlay.text(p, pet.says, x + w - 12 - p.textWidth(pet.says, 11), cy + 10, 11, Theme.dim());
            Widgets.bar(p, x + 12, cy + 19, w - 24, 3, pet.left, Widgets.health(pet.left));
        }
    }
}

final class VillagerCard extends Card {
    VillagerCard() { super("villager-info", "Job and level of the villager you look at.", 0.5f, 0.2f); }

    @Override boolean look() {
        if (!(mc.hitResult instanceof EntityHitResult hit) || !(hit.getEntity() instanceof Villager villager)) return false;
        var data = villager.getVillagerData();
        String job = data.profession().unwrapKey().map(key -> key.identifier().getPath()).orElse("none");
        icon = new ItemStack(Items.EMERALD);
        title = villager.isBaby() ? "Child" : I18n.get("entity.minecraft.villager." + job);
        line = job.equals("none") || job.equals("nitwit") || villager.isBaby() ? "does not trade" : "Level " + data.level() + " • " + I18n.get("merchant.level." + data.level());
        return true;
    }

    @Override void sample() {
        icon = new ItemStack(Items.EMERALD);
        title = I18n.get("entity.minecraft.villager.librarian");
        line = "Level 3 • " + I18n.get("merchant.level.3");
    }
}
