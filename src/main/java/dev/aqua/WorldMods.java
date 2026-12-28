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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

/** Light in the world. */
final class WorldMods {
    private WorldMods() {}

    static List<Visual> all() {
        return List.of(new ChunkBorders(), new DeathLight(), new KillBurst(), new ProjectileTrails(), new Footprints(), new OrbitLights(), new LandingWave(), new ShootingStars(), new Aurora());
    }
}

final class ChunkBorders extends Tweak {
    private final Setting<SettingColor> color = color("color", "Color of the corners.", CYAN);
    private final Setting<SettingColor> grid = color("grid-color", "Color of the lines between them.", VIOLET);
    private final Setting<Boolean> lines = flag("grid", "Lines on the walls, too.", true);
    private final Setting<Integer> high = count("height", "How far up and down from you, in blocks.", 24, 8, 96);

    ChunkBorders() { super(Visuals.Group.WORLD, "chunk-borders", "The borders of the chunk you stand in, as thin lines of light."); }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.player == null || hidden()) return;
        int x = mc.player.chunkPosition().getMinBlockX(), z = mc.player.chunkPosition().getMinBlockZ(), middle = Math.floorDiv(mc.player.getBlockY(), 4) * 4;
        double low = middle - high.get(), top = middle + high.get();
        Color strong = color.get(), weak = Light.fade(grid.get(), 0.35);
        for (int i = 0; i <= 16; i += 4) {
            if (i % 16 != 0 && !lines.get()) continue;
            Color c = i % 16 == 0 ? strong : weak;
            event.depthRenderer.line(x + i, low, z, x + i, top, z, c);
            event.depthRenderer.line(x + i, low, z + 16, x + i, top, z + 16, c);
            if (i % 16 == 0) continue;
            event.depthRenderer.line(x, low, z + i, x, top, z + i, c);
            event.depthRenderer.line(x + 16, low, z + i, x + 16, top, z + i, c);
        }
        if (!lines.get()) return;
        for (double y = low; y <= top; y += 4) {
            Color c = Math.floorMod((int) y, 16) == 0 ? strong : weak;
            event.depthRenderer.line(x, y, z, x + 16, y, z, c);
            event.depthRenderer.line(x, y, z + 16, x + 16, y, z + 16, c);
            event.depthRenderer.line(x, y, z, x, y, z + 16, c);
            event.depthRenderer.line(x + 16, y, z, x + 16, y, z + 16, c);
        }
    }
}

final class DeathLight extends Tweak {
    private final Setting<SettingColor> color = color("color", "Color of the pillar.", new SettingColor(255, 130, 140));
    private final Setting<Double> width = number("width", "How wide it is, in blocks.", 0.5, 0.1, 2);
    private final Setting<Integer> until = count("gone-within", "It goes out this close to it, in blocks.", 4, 0, 32);

    DeathLight() { super(Visuals.Group.WORLD, "death-light", "A pillar of light where you last died."); }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.player == null || mc.level == null || hidden() || Config.data.safeStream) return;
        GlobalPos died = mc.player.getLastDeathLocation().orElse(null);
        if (died == null || died.dimension() != mc.level.dimension()) return;
        double x = died.pos().getX() + 0.5, y = died.pos().getY(), z = died.pos().getZ() + 0.5, dx = x - event.offsetX, dz = z - event.offsetZ, far = Math.hypot(dx, dz);
        if (far < until.get()) return;
        // What is beyond the view is drawn nearer, in the same direction.
        double most = mc.options.getEffectiveRenderDistance() * 12.0, k = far > most ? most / far : 1;
        x = event.offsetX + dx * k;
        z = event.offsetZ + dz * k;
        double wide = width.get() * Math.max(1, far * k / 40), nx = -dz / far * wide, nz = dx / far * wide;
        Color c = Light.fade(color.get(), 0.55), rim = Light.fade(color.get(), 0);
        for (int side = -1; side <= 1; side += 2)
            Light.patch(event.renderer, x, y, z, c, x, y + 160, z, rim, x + side * nx, y + 160, z + side * nz, rim, x + side * nx, y, z + side * nz, rim);
    }
}

final class KillBurst extends Tweak {
    private final Setting<SettingColor> from = color("color", "Color of some sparks.", CYAN);
    private final Setting<SettingColor> to = color("second-color", "Color of the others.", VIOLET);
    private final Setting<Integer> amount = count("amount", "How many sparks.", 40, 8, 160);
    private final Setting<Double> size = number("size", "Size of the sparks, in blocks.", 0.12, 0.03, 0.4);
    private final Setting<Integer> far = count("range", "How far around you, in blocks.", 24, 4, 64);
    private final Motes motes = new Motes();
    private final java.util.Set<Integer> gone = new java.util.HashSet<>();

    KillBurst() { super(Visuals.Group.WORLD, "kill-burst", "Whatever dies near you goes up in light."); }

    @Override public void onDeactivate() {
        motes.all.clear();
        gone.clear();
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.level == null || mc.player == null) return;
        for (Motes.Mote m : motes.all) {
            m.vx *= 0.9;
            m.vy = m.vy * 0.9 + 0.004;
            m.vz *= 0.9;
        }
        motes.step(m -> true);
        gone.removeIf(id -> mc.level.getEntity(id) == null);
        double reach = far.get() * (double) far.get();
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof LivingEntity dead) || dead == mc.player || !dead.isDeadOrDying() || e.distanceToSqr(mc.player) > reach || !gone.add(e.getId()) || motes.all.size() > 600) continue;
            for (int i = 0; i < amount.get(); i++) {
                Motes.Mote m = new Motes.Mote(e.getX(), e.getY() + e.getBbHeight() / 2, e.getZ(), 16 + (int) (Math.random() * 22));
                m.vx = Motes.spread(0.28);
                m.vy = Math.random() * 0.3;
                m.vz = Motes.spread(0.28);
                motes.all.add(m);
            }
        }
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (hidden()) return;
        float d = event.tickDelta;
        for (Motes.Mote m : motes.all) Light.glow(event.depthRenderer, m.x(d), m.y(d), m.z(d), size.get() * (0.4 + 0.6 * m.left(d)), Light.fade(Light.mix(from.get(), to.get(), m.seed), m.left(d)));
    }
}

final class ProjectileTrails extends Tweak {
    private static final int TAIL = 14;
    private final Setting<SettingColor> from = color("color", "Color at the head.", CYAN);
    private final Setting<SettingColor> to = color("second-color", "Color at the tail.", VIOLET);
    private final Setting<Double> size = number("size", "How thick they are, in blocks.", 0.12, 0.03, 0.4);
    private final Setting<Boolean> own = flag("only-mine", "Only behind what you threw or shot yourself.", false);
    private final Map<Integer, Deque<Vec3>> trails = new HashMap<>();

    ProjectileTrails() { super(Visuals.Group.WORLD, "projectile-trails", "Arrows, pearls and everything else that flies draws a tail of light."); }

    @Override public void onDeactivate() { trails.clear(); }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.level == null) return;
        // Those that are gone or have landed fade from the end.
        trails.entrySet().removeIf(t -> {
            Entity e = mc.level.getEntity(t.getKey());
            if (e == null || still(e)) t.getValue().pollFirst();
            return t.getValue().isEmpty();
        });
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof Projectile flies) || still(e) || own.get() && flies.getOwner() != mc.player || trails.size() > 100 && !trails.containsKey(e.getId())) continue;
            Deque<Vec3> trail = trails.computeIfAbsent(e.getId(), id -> new ArrayDeque<>());
            trail.addLast(e.position().add(0, e.getBbHeight() / 2, 0));
            if (trail.size() > TAIL) trail.removeFirst();
        }
    }

    private static boolean still(Entity e) { return Math.abs(e.getX() - e.xOld) + Math.abs(e.getY() - e.yOld) + Math.abs(e.getZ() - e.zOld) < 0.02; }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (hidden()) return;
        for (Deque<Vec3> trail : trails.values()) {
            int i = 0, n = trail.size();
            Vec3 before = null;
            for (Vec3 at : trail) {
                double t = (double) ++i / n;
                Color c = Light.fade(Light.mix(to.get(), from.get(), t), t * 0.8);
                if (before != null) event.depthRenderer.line(before.x, before.y, before.z, at.x, at.y, at.z, c);
                Light.glow(event.depthRenderer, at.x, at.y, at.z, size.get() * (0.4 + 0.6 * t), Light.fade(c, 0.7));
                before = at;
            }
        }
    }
}

final class Footprints extends Tweak {
    private record Print(double x, double y, double z, float yaw, boolean left, double born) {}

    private final Setting<SettingColor> color = color("color", "Color of the prints.", CYAN);
    private final Setting<Double> stay = number("duration", "Seconds until a print is gone.", 5, 1, 30);
    private final Setting<Double> opacity = number("opacity", "How bright they are.", 0.7, 0.05, 1);
    private final Deque<Print> prints = new ArrayDeque<>();
    private Vec3 last;
    private boolean left;

    Footprints() { super(Visuals.Group.ATMOSPHERE, "footprints", "Your steps glow on the ground for a while."); }

    @Override public void onDeactivate() {
        prints.clear();
        last = null;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        while (!prints.isEmpty() && (Light.now() - prints.getFirst().born > stay.get() || prints.size() > 200)) prints.removeFirst();
        if (mc.player == null || !mc.player.onGround() || mc.player.isInWater()) return;
        Vec3 here = mc.player.position();
        if (last != null && last.distanceToSqr(here) < 0.6) return;
        double yaw = Math.toRadians(mc.player.getYRot()), side = left ? 0.13 : -0.13;
        prints.addLast(new Print(here.x + Math.cos(yaw) * side, here.y + 0.015, here.z + Math.sin(yaw) * side, (float) yaw, left, Light.now()));
        left = !left;
        last = here;
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (hidden()) return;
        double now = Light.now();
        for (Print p : prints) {
            Color c = Light.fade(color.get(), (1 - (now - p.born) / stay.get()) * opacity.get());
            foot(event, p, 0.05, 0.075, 0.12, c);
            foot(event, p, -0.13, 0.055, 0.06, c);
        }
    }

    /** One part of a print: how far ahead of its middle, half its width and half its length. */
    private static void foot(Render3DEvent event, Print p, double ahead, double wide, double lengthy, Color c) {
        double fx = -Math.sin(p.yaw), fz = Math.cos(p.yaw), x = p.x + fx * ahead, z = p.z + fz * ahead, ax = fx * lengthy, az = fz * lengthy, bx = fz * wide, bz = -fx * wide;
        event.depthRenderer.quad(x + ax + bx, p.y, z + az + bz, x + ax - bx, p.y, z + az - bz, x - ax - bx, p.y, z - az - bz, x - ax + bx, p.y, z - az + bz, c);
    }
}

final class OrbitLights extends Tweak {
    private static final int TAIL = 10;
    private final Setting<Integer> lights = count("lights", "How many there are.", 3, 1, 8);
    private final Setting<SettingColor> from = color("color", "Color of the first.", CYAN);
    private final Setting<SettingColor> to = color("second-color", "Color of the last.", VIOLET);
    private final Setting<Double> radius = number("radius", "How far from you, in blocks.", 0.9, 0.5, 3);
    private final Setting<Double> speed = number("speed", "How fast they circle.", 1, 0.1, 4);
    private final Setting<Double> size = number("size", "Size of the glow, in blocks.", 0.12, 0.04, 0.4);
    private final Setting<Boolean> first = flag("in-first-person", "While you look through your own eyes, too.", false);

    OrbitLights() { super(Visuals.Group.ATMOSPHERE, "orbit-lights", "Small lights circle around you."); }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.player == null || hidden() || !first.get() && mc.options.getCameraType().isFirstPerson()) return;
        Vec3 at = mc.player.getPosition(event.tickDelta);
        double time = Light.now() * speed.get() * 2;
        for (int i = 0; i < lights.get(); i++) {
            Color c = Light.mix(from.get(), to.get(), lights.get() == 1 ? 0 : (double) i / (lights.get() - 1));
            for (int k = 0; k < TAIL; k++) {
                double a = time - k * 0.09 + i * 2 * Math.PI / lights.get(), y = at.y + 1 + 0.55 * Math.sin(a * 0.7 + i * 1.9), fade = 1 - (double) k / TAIL;
                Light.glow(event.depthRenderer, at.x + Math.cos(a) * radius.get(), y, at.z + Math.sin(a) * radius.get(), size.get() * fade, Light.fade(c, fade * 0.8));
            }
        }
    }
}

final class LandingWave extends Tweak {
    private record Wave(Vec3 at, double strength, double born) {}

    private final Setting<SettingColor> color = color("color", "Color of the wave.", CYAN);
    private final Setting<Double> from = number("from-height", "From how deep a fall on, in blocks.", 1.5, 0.5, 20);
    private final Setting<Double> stay = number("duration", "Seconds until it is gone.", 0.7, 0.2, 3);
    private final List<Wave> waves = new ArrayList<>();
    private double fell;

    LandingWave() { super(Visuals.Group.ATMOSPHERE, "landing-wave", "A wave of light runs over the ground where you land."); }

    @Override public void onDeactivate() { waves.clear(); }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null) return;
        waves.removeIf(w -> Light.now() - w.born > stay.get());
        if (mc.player.onGround() && fell >= from.get()) waves.add(new Wave(mc.player.position(), Math.min(3, 1 + fell / 8), Light.now()));
        fell = mc.player.onGround() ? 0 : mc.player.fallDistance;
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (hidden()) return;
        for (Wave w : waves) {
            double t = Math.min(1, (Light.now() - w.born) / stay.get()), r = (0.3 + 1.7 * (1 - (1 - t) * (1 - t))) * w.strength, wide = 0.45 * w.strength * (1 - t * 0.6), y = w.at.y + 0.02;
            Color c = Light.fade(color.get(), (1 - t) * 0.8), rim = Light.fade(color.get(), 0);
            for (int i = 0; i < 40; i++) {
                double a = i * Math.PI / 20, b = (i + 1) * Math.PI / 20, in = Math.max(0, r - wide);
                Light.patch(event.depthRenderer, w.at.x + Math.cos(a) * r, y, w.at.z + Math.sin(a) * r, c, w.at.x + Math.cos(b) * r, y, w.at.z + Math.sin(b) * r, c,
                    w.at.x + Math.cos(b) * in, y, w.at.z + Math.sin(b) * in, rim, w.at.x + Math.cos(a) * in, y, w.at.z + Math.sin(a) * in, rim);
            }
        }
    }
}

final class ShootingStars extends Tweak {
    private record Star(double yaw, double pitch, double turn, double length, double born, double life) {}

    private final Setting<SettingColor> color = color("color", "Color of their tails.", ICE);
    private final Setting<Integer> often = count("per-minute", "How many a minute.", 14, 1, 120);
    private final Setting<Boolean> night = flag("only-at-night", "Not by day.", true);
    private final List<Star> stars = new ArrayList<>();

    ShootingStars() { super(Visuals.Group.ATMOSPHERE, "shooting-stars", "Stars fall across the night sky."); }

    @Override public void onDeactivate() { stars.clear(); }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        stars.removeIf(s -> Light.now() - s.born > s.life);
        if (mc.level == null || !Skies.open() || night.get() && !Skies.dark() || Math.random() * 1200 > often.get()) return;
        stars.add(new Star(Math.random() * 2 * Math.PI, 0.35 + Math.random() * 0.8, Motes.spread(0.5), 0.25 + Math.random() * 0.4, Light.now(), 0.7 + Math.random() * 0.8));
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (hidden() || stars.isEmpty()) return;
        double far = Skies.distance();
        for (Star s : stars) {
            double t = (Light.now() - s.born) / s.life;
            Color c = Light.fade(color.get(), Math.sin(Math.clamp(t, 0, 1) * Math.PI));
            Vec3 before = null;
            for (int i = 0; i <= 8; i++) {
                double at = s.length * (t - i * 0.03);
                Vec3 p = Skies.at(event, s.yaw + at * s.turn, s.pitch - at * 0.6, far);
                if (i == 0) Light.glow(event.depthRenderer, p.x, p.y, p.z, far * 0.008, c);
                else event.depthRenderer.line(before.x, before.y, before.z, p.x, p.y, p.z, Light.fade(c, 1 - (i - 1) / 8.0), Light.fade(c, 1 - i / 8.0));
                before = p;
            }
        }
    }
}

/** Places on the sky, for what is drawn far away. */
final class Skies {
    private Skies() {}

    static boolean open() { return net.minecraft.client.Minecraft.getInstance().level.dimension() == net.minecraft.world.level.Level.OVERWORLD; }

    static boolean dark() {
        long of = Math.floorMod(net.minecraft.client.Minecraft.getInstance().level.getOverworldClockTime(), 24000L);
        return of > 12800 && of < 23200;
    }

    static double distance() { return Math.max(48, net.minecraft.client.Minecraft.getInstance().options.getEffectiveRenderDistance() * 16 * 1.4); }

    static Vec3 at(Render3DEvent event, double yaw, double pitch, double far) {
        return new Vec3(event.offsetX + Math.cos(yaw) * Math.cos(pitch) * far, event.offsetY + Math.sin(pitch) * far, event.offsetZ + Math.sin(yaw) * Math.cos(pitch) * far);
    }
}

final class Aurora extends Tweak {
    private static final int PIECES = 48;
    private final Setting<SettingColor> low = color("color", "Color at the lower edge.", new SettingColor(90, 240, 190));
    private final Setting<SettingColor> high = color("second-color", "Color it runs into above.", VIOLET);
    private final Setting<Integer> bands = count("bands", "How many bands.", 3, 1, 6);
    private final Setting<Double> strength = number("strength", "How bright it is.", 0.45, 0.05, 1);
    private final Setting<Double> speed = number("speed", "How fast it moves.", 1, 0.1, 4);
    private final Setting<Boolean> night = flag("only-at-night", "Not by day.", true);

    Aurora() { super(Visuals.Group.ATMOSPHERE, "aurora", "Northern lights hang in the sky."); }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.level == null || hidden() || !Skies.open() || night.get() && !Skies.dark()) return;
        double far = Skies.distance(), time = Light.now() * speed.get();
        for (int band = 0; band < bands.get(); band++) {
            Vec3 a = null, b = null;
            Color ca = null, cb = null;
            for (int i = 0; i <= PIECES; i++) {
                double t = (double) i / PIECES, yaw = band * 1.05 + t * 2.6 + 0.12 * Math.sin(time * 0.13 + t * 9 + band), pitch = 0.32 + band * 0.13 + 0.07 * Math.sin(time * 0.21 + t * 11 + band * 2);
                double shine = strength.get() * Math.sin(t * Math.PI) * (0.6 + 0.4 * Math.sin(time * 0.7 + t * 23 + band * 3));
                Vec3 lower = Skies.at(event, yaw, pitch, far), upper = Skies.at(event, yaw, pitch + 0.2 + 0.05 * Math.sin(time * 0.4 + t * 17), far);
                Color c = Light.fade(low.get(), shine), end = Light.fade(high.get(), 0);
                if (a != null) Light.patch(event.depthRenderer, a.x, a.y, a.z, ca, lower.x, lower.y, lower.z, c, upper.x, upper.y, upper.z, end, b.x, b.y, b.z, cb);
                a = lower;
                b = upper;
                ca = c;
                cb = end;
            }
        }
    }
}
