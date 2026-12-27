/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import meteordevelopment.meteorclient.events.entity.player.AttackEntityEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.renderer.Renderer3D;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import meteordevelopment.orbit.EventPriority;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

final class TargetHalo extends Visual {
    enum Style { Halo, Orbs }

    private static final int STEPS = 48, ORBS = 3, TAIL = 14;

    private final Setting<Style> style = choice("style", "A gliding ring, or lights that circle the target.", Style.Halo);
    private final Setting<SettingColor> from = color("color", "First color.", CYAN);
    private final Setting<SettingColor> to = color("second-color", "Second color.", VIOLET);
    private final Setting<Double> speed = number("speed", "How fast it moves.", 1, 0.2, 3);
    private final Setting<Double> scale = number("scale", "Size relative to the target.", 1, 0.6, 2);
    private final Setting<Double> opacity = number("opacity", "Strength of the glow.", 0.8, 0.05, 1);
    private final Setting<Double> hold = number("hold", "Seconds it stays after your last hit.", 3, 0.5, 10);
    private final Setting<Boolean> playersOnly = flag("players-only", "Ignore mobs.", false);
    private final Setting<Boolean> walls = flag("through-walls", "Keep it visible behind blocks.", false);

    private LivingEntity target;
    private double hitAt;

    TargetHalo() { super(Visuals.Group.WORLD, "target-halo", "Light circles whoever you are fighting."); }

    @Override
    public void onDeactivate() { target = null; }

    @EventHandler(priority = EventPriority.LOWEST)
    private void onAttack(AttackEntityEvent event) {
        if (!(event.entity instanceof LivingEntity living) || playersOnly.get() && !(living instanceof Player)) return;
        target = living;
        hitAt = Light.now();
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (target == null) return;
        double left = hold.get() - (Light.now() - hitAt);
        if (left <= 0 || target.isRemoved() || target.level() != mc.level) {
            target = null;
            return;
        }
        if (hidden()) return;
        double alpha = opacity.get() * Math.min(1, left / 0.4);
        Color a = Light.fade(from.get(), alpha), b = Light.fade(to.get(), alpha);
        Renderer3D r = walls.get() ? event.renderer : event.depthRenderer;
        Vec3 at = target.getPosition(event.tickDelta);
        double radius = (target.getBbWidth() * 0.75 + 0.2) * scale.get(), height = target.getBbHeight();
        if (style.get() == Style.Halo) halo(r, at, radius, height, a, b);
        else orbs(r, at, radius, height, a, b);
    }

    /** The ring glides up and down and drags a veil behind it. */
    private void halo(Renderer3D r, Vec3 at, double radius, double height, Color a, Color b) {
        double phase = Light.now() * speed.get() * 2.2;
        double y = at.y + height * (0.5 - 0.5 * Math.cos(phase)), veil = -Math.sin(phase) * height * 0.35;
        Light.ring(r, at.x, y, at.z, radius, 0.06 * scale.get(), a, b);
        for (int i = 0; i < STEPS; i++) {
            double t1 = (double) i / STEPS, t2 = (double) (i + 1) / STEPS;
            double x1 = at.x + Math.cos(t1 * 2 * Math.PI) * radius, z1 = at.z + Math.sin(t1 * 2 * Math.PI) * radius;
            double x2 = at.x + Math.cos(t2 * 2 * Math.PI) * radius, z2 = at.z + Math.sin(t2 * 2 * Math.PI) * radius;
            Color c1 = Light.around(a, b, t1), c2 = Light.around(a, b, t2);
            Light.patch(r, x1, y, z1, Light.fade(c1, 0.55), x2, y, z2, Light.fade(c2, 0.55),
                x2, y + veil, z2, Light.fade(c2, 0), x1, y + veil, z1, Light.fade(c1, 0));
        }
    }

    private void orbs(Renderer3D r, Vec3 at, double radius, double height, Color a, Color b) {
        double phase = Light.now() * speed.get() * 3;
        for (int orb = 0; orb < ORBS; orb++) {
            Color c = Light.mix(a, b, (double) orb / (ORBS - 1));
            for (int i = 0; i < TAIL; i++) {
                double p = phase - i * 0.09, turn = p + orb * 2 * Math.PI / ORBS, left = 1 - (double) i / TAIL;
                Light.glow(r, at.x + Math.cos(turn) * radius, at.y + height * (0.5 + 0.35 * Math.sin(p * 0.7 + orb * 2)),
                    at.z + Math.sin(turn) * radius, 0.16 * scale.get() * left, Light.fade(c, left));
            }
        }
    }
}
