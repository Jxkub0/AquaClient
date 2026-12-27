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

final class Drift extends Visual {
    enum Style {
        Snow(-0.07, 0.01), Ash(-0.025, 0.02), Petals(-0.045, 0.03), Stardust(0.012, 0.008);

        /** Blocks per tick, down if negative, and how much the air pushes it about. */
        final double fall, sway;

        Style(double fall, double sway) {
            this.fall = fall;
            this.sway = sway;
        }
    }

    private final Setting<Style> style = choice("style", "What is in the air.", Style.Snow);
    private final Setting<SettingColor> from = color("color", "Color of some of it.", ICE);
    private final Setting<SettingColor> to = color("second-color", "Color of the rest.", CYAN);
    private final Setting<Integer> amount = count("amount", "How much there is.", 180, 20, 600);
    private final Setting<Double> radius = number("radius", "How far around you, in blocks.", 14, 4, 32);
    private final Setting<Double> size = number("size", "Size of each piece, in blocks.", 0.07, 0.02, 0.3);
    private final Setting<Double> speed = number("speed", "How fast it falls or rises.", 1, 0.1, 4);
    private final Setting<Double> wind = number("wind", "How hard it is blown sideways.", 0.3, 0, 3);
    private final Setting<Double> opacity = number("opacity", "How solid it looks.", 0.7, 0.05, 1);
    private final Setting<Boolean> outdoors = flag("only-outdoors", "Only below the open sky.", true);

    private final Motes motes = new Motes();

    Drift() { super(Visuals.Group.ATMOSPHERE, "drift", "Snow, ash, petals or stardust drifts through the air."); }

    @Override
    public void onDeactivate() { motes.all.clear(); }

    private boolean fits(double x, double y, double z) {
        BlockPos at = BlockPos.containing(x, y, z);
        return mc.level.getBlockState(at).isAir() && (!outdoors.get() || mc.level.canSeeSky(at));
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.level == null) return;
        Vec3 eye = mc.gameRenderer.mainCamera().position();
        Style s = style.get();
        double far = radius.get(), blow = wind.get() * 0.04;
        for (Motes.Mote m : motes.all) {
            double beat = m.age * 0.08 + m.seed * 40;
            m.vx = blow + Math.sin(beat) * s.sway;
            m.vy = s.fall * speed.get() * (0.7 + 0.6 * m.seed);
            m.vz = blow * 0.4 + Math.cos(beat * 0.8) * s.sway;
        }
        motes.step(m -> eye.distanceToSqr(m.x, m.y, m.z) < far * far * 2.5 && fits(m.x, m.y, m.z));
        while (motes.all.size() > amount.get()) motes.all.removeLast();
        for (int i = 0; i < 20 && motes.all.size() < amount.get(); i++) {
            double x = eye.x + Motes.spread(far), y = eye.y + Motes.spread(Math.min(far, 9)) + 2, z = eye.z + Motes.spread(far);
            if (fits(x, y, z)) motes.all.add(new Motes.Mote(x, y, z, 100 + (int) (Math.random() * 160)));
        }
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (hidden()) return;
        float d = event.tickDelta;
        for (Motes.Mote m : motes.all) {
            Color c = Light.fade(Light.mix(from.get(), to.get(), m.seed), m.presence(d, 15) * opacity.get());
            double s = size.get() * (0.7 + 0.6 * m.seed);
            if (style.get() == Style.Petals) petal(event, m, d, s * 1.4, c);
            else Light.glow(event.depthRenderer, m.x(d), m.y(d), m.z(d), s, c);
        }
    }

    /** A small leaf that tumbles as it falls. */
    private static void petal(Render3DEvent event, Motes.Mote m, float d, double s, Color c) {
        double x = m.x(d), y = m.y(d), z = m.z(d), t = (m.age + d) * 0.09 + m.seed * 30;
        double ux = Math.cos(t) * s, uz = Math.sin(t) * s, uy = Math.sin(t * 1.3) * s * 0.6;
        double vx = -Math.sin(t) * s * 0.5, vz = Math.cos(t) * s * 0.5, vy = Math.cos(t * 0.9) * s * 0.4;
        Light.patch(event.depthRenderer, x + ux, y + uy, z + uz, Light.fade(c, 0.5), x + vx, y + vy, z + vz, c,
            x - ux, y - uy, z - uz, Light.fade(c, 0.5), x - vx, y - vy, z - vz, c);
    }
}
