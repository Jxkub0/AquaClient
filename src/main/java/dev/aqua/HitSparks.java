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
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import meteordevelopment.orbit.EventPriority;
import net.minecraft.world.entity.LivingEntity;

final class HitSparks extends Visual {
    private static final int MOST = 600;

    private final Setting<SettingColor> from = color("color", "Color of some sparks.", CYAN);
    private final Setting<SettingColor> to = color("second-color", "Color of the others.", VIOLET);
    private final Setting<Integer> amount = count("amount", "Sparks per hit.", 18, 1, 60);
    private final Setting<Double> size = number("size", "Size of a spark, in blocks.", 0.09, 0.02, 0.4);
    private final Setting<Double> speed = number("speed", "How fast they fly.", 0.16, 0.02, 0.6);
    private final Setting<Double> gravity = number("gravity", "How fast they drop; 0 lets them float.", 0.4, 0, 2);
    private final Setting<Double> duration = number("duration", "Seconds until they are gone.", 0.9, 0.2, 3);
    private final Setting<Double> opacity = number("opacity", "Strength of the glow.", 0.9, 0.05, 1);

    private final Motes motes = new Motes();

    HitSparks() { super(Visuals.Group.WORLD, "hit-sparks", "Sparks of light burst out of whatever you hit."); }

    @Override
    public void onDeactivate() { motes.all.clear(); }

    @EventHandler(priority = EventPriority.LOWEST)
    private void onAttack(AttackEntityEvent event) {
        if (!(event.entity instanceof LivingEntity e)) return;
        for (int i = 0; i < amount.get() && motes.all.size() < MOST; i++) {
            Motes.Mote m = new Motes.Mote(e.getX() + Motes.spread(e.getBbWidth() / 2),
                e.getY() + e.getBbHeight() * (0.35 + Math.random() * 0.5), e.getZ() + Motes.spread(e.getBbWidth() / 2),
                (int) Math.ceil(duration.get() * 20 * (0.6 + Math.random() * 0.4)));
            m.vx = Motes.spread(speed.get());
            m.vy = Math.random() * speed.get();
            m.vz = Motes.spread(speed.get());
            motes.all.add(m);
        }
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        for (Motes.Mote m : motes.all) {
            m.vx *= 0.93;
            m.vy = m.vy * 0.93 - gravity.get() * 0.02;
            m.vz *= 0.93;
        }
        motes.step(m -> true);
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (hidden()) return;
        float d = event.tickDelta;
        for (Motes.Mote m : motes.all) {
            double left = m.left(d);
            Light.glow(event.depthRenderer, m.x(d), m.y(d), m.z(d), size.get() * (0.4 + 0.6 * left),
                Light.fade(Light.mix(from.get(), to.get(), m.seed), left * opacity.get()));
        }
    }
}
