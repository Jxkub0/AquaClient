/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

final class Fireflies extends Visual {
    private final Setting<SettingColor> from = color("color", "Color of some fireflies.", CYAN);
    private final Setting<SettingColor> to = color("second-color", "Color of the others.", VIOLET);
    private final Setting<Integer> amount = count("amount", "How many are around you.", 40, 5, 200);
    private final Setting<Double> radius = number("radius", "How far around you they live, in blocks.", 14, 4, 32);
    private final Setting<Double> size = number("size", "Size of the glow, in blocks.", 0.14, 0.04, 0.5);
    private final Setting<Double> speed = number("speed", "How fast they wander.", 1, 0.1, 4);
    private final Setting<Double> opacity = number("opacity", "Strength of the glow.", 0.85, 0.05, 1);
    private final Setting<Boolean> nightOnly = flag("only-in-the-dark", "Leave out brightly lit places.", false);

    private final Motes motes = new Motes();

    Fireflies() { super(Visuals.Group.ATMOSPHERE, "fireflies", "Fireflies wander through the air around you."); }

    @Override
    public void onDeactivate() { motes.all.clear(); }

    private boolean fits(double x, double y, double z) {
        BlockPos at = BlockPos.containing(x, y, z);
        return mc.level.getBlockState(at).isAir() && (!nightOnly.get() || mc.level.getMaxLocalRawBrightness(at) < 8);
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.level == null) return;
        Vec3 eye = mc.gameRenderer.mainCamera().position();
        double far = radius.get(), pace = speed.get() * 0.012;
        for (Motes.Mote m : motes.all) {
            m.vx = Math.clamp(m.vx + Motes.spread(pace), -pace * 4, pace * 4);
            m.vy = Math.clamp(m.vy + Motes.spread(pace * 0.6), -pace * 2, pace * 2);
            m.vz = Math.clamp(m.vz + Motes.spread(pace), -pace * 4, pace * 4);
        }
        motes.step(m -> eye.distanceToSqr(m.x, m.y, m.z) < far * far * 1.7 && fits(m.x, m.y, m.z));
        while (motes.all.size() > amount.get()) motes.all.removeLast();
        // A few per tick, so they do not all blink in at once.
        for (int i = 0; i < 6 && motes.all.size() < amount.get(); i++) {
            double x = eye.x + Motes.spread(far), y = eye.y + Motes.spread(Math.min(far, 5)), z = eye.z + Motes.spread(far);
            if (fits(x, y, z)) motes.all.add(new Motes.Mote(x, y, z, 120 + (int) (Math.random() * 200)));
        }
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (hidden()) return;
        float d = event.tickDelta;
        for (Motes.Mote m : motes.all) {
            double pulse = 0.55 + 0.45 * Math.sin((m.age + d) * (0.12 + 0.1 * m.seed) + m.seed * 20);
            double alpha = m.presence(d, 20) * pulse * opacity.get();
            Color c = Light.mix(from.get(), to.get(), m.seed);
            Light.glow(event.depthRenderer, m.x(d), m.y(d), m.z(d), size.get(), Light.fade(c, alpha * 0.6));
            Light.glow(event.depthRenderer, m.x(d), m.y(d), m.z(d), size.get() * 0.35, Light.fade(Light.mix(c, ICE, 0.6), alpha));
        }
    }
}
