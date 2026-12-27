/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

final class LightTrail extends Visual {
    private record Point(Vec3 at, double time) {}

    /** Farther than anyone moves between two frames: a teleport, which must not leave a streak. */
    private static final double JUMP = 6;
    private static final double SPACING = 0.08, RANGE = 64;

    private final Setting<SettingColor> from = color("color", "Color next to you.", CYAN);
    private final Setting<SettingColor> to = color("second-color", "Color at the far end.", VIOLET);
    private final Setting<Double> length = number("length", "Seconds until the trail has faded.", 0.9, 0.2, 4);
    private final Setting<Double> height = number("height", "Height of the ribbon, in blocks.", 0.9, 0.05, 2);
    private final Setting<Double> lift = number("lift", "How far above your feet it starts.", 0.3, 0, 1.5);
    private final Setting<Double> opacity = number("opacity", "Strength of the glow.", 0.55, 0.05, 1);
    private final Setting<Boolean> firstPerson = flag("in-first-person", "Also draw your own trail in first person.", true);
    private final Setting<Boolean> others = flag("other-players", "Also behind other players.", false);

    private final Map<UUID, Deque<Point>> trails = new HashMap<>();

    LightTrail() { super(Visuals.Group.WORLD, "light-trail", "A ribbon of light follows your movement."); }

    @Override
    public void onDeactivate() { trails.clear(); }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.level == null || mc.player == null) return;
        double now = Light.now();
        for (Player p : mc.level.players()) {
            if (p != mc.player && (!others.get() || p.distanceToSqr(mc.player) > RANGE * RANGE)) continue;
            Deque<Point> trail = trails.computeIfAbsent(p.getUUID(), id -> new ArrayDeque<>());
            Vec3 at = p.getPosition(event.tickDelta);
            Point last = trail.peekLast();
            if (last != null && last.at.distanceToSqr(at) > JUMP * JUMP) trail.clear();
            if (last == null || last.at.distanceToSqr(at) > SPACING * SPACING) trail.add(new Point(at, now));
        }
        for (Deque<Point> trail : trails.values())
            while (!trail.isEmpty() && now - trail.peekFirst().time > length.get()) trail.removeFirst();
        trails.values().removeIf(Deque::isEmpty);
        if (hidden()) return;
        trails.forEach((id, trail) -> {
            boolean own = id.equals(mc.player.getUUID()) && mc.options.getCameraType().isFirstPerson();
            // In first person the newest stretch would run right through the camera.
            if (!own || firstPerson.get()) draw(event, trail, now, own ? 0.15 : 0);
        });
    }

    private void draw(Render3DEvent event, Deque<Point> trail, double now, double skip) {
        Point before = null;
        for (Point p : trail) {
            if (now - p.time < skip) break;
            if (before != null) {
                Color c1 = at(now - before.time), c2 = at(now - p.time), none1 = Light.fade(c1, 0), none2 = Light.fade(c2, 0);
                double low1 = before.at.y + lift.get(), low2 = p.at.y + lift.get(), half = height.get() / 2;
                for (double side : new double[] {-half, half})
                    Light.patch(event.depthRenderer, before.at.x, low1 + half, before.at.z, c1, p.at.x, low2 + half, p.at.z, c2,
                        p.at.x, low2 + half + side, p.at.z, none2, before.at.x, low1 + half + side, before.at.z, none1);
            }
            before = p;
        }
    }

    private Color at(double age) {
        double t = age / length.get();
        return Light.fade(Light.mix(from.get(), to.get(), t), (1 - t) * opacity.get());
    }
}
