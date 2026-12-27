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
import java.util.UUID;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

final class JumpRings extends Visual {
    private record Ring(Vec3 at, double born) {}

    private final Setting<SettingColor> from = color("color", "First color of the ring.", CYAN);
    private final Setting<SettingColor> to = color("second-color", "The ring runs into this color and back.", VIOLET);
    private final Setting<Double> radius = number("radius", "How far a ring spreads, in blocks.", 1.4, 0.5, 4);
    private final Setting<Double> width = number("width", "How wide the glow is, in blocks.", 0.18, 0.05, 0.6);
    private final Setting<Double> duration = number("duration", "Seconds until a ring is gone.", 0.9, 0.2, 3);
    private final Setting<Double> opacity = number("opacity", "Strength of the glow.", 0.8, 0.05, 1);
    private final Setting<Boolean> echo = flag("echo", "A weaker ring follows the first.", true);
    private final Setting<Boolean> others = flag("other-players", "Also for the jumps of others.", false);

    private final List<Ring> rings = new ArrayList<>();
    /** Where each player last stood on the ground; absent while in the air. */
    private final Map<UUID, Vec3> standing = new HashMap<>();

    JumpRings() { super(Visuals.Group.WORLD, "jump-rings", "A ring of light spreads over the ground when you jump."); }

    @Override
    public void onDeactivate() {
        rings.clear();
        standing.clear();
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.level == null) return;
        for (Player p : mc.level.players()) {
            if (p != mc.player && !others.get()) continue;
            if (p.onGround()) standing.put(p.getUUID(), p.position());
            else {
                Vec3 left = standing.remove(p.getUUID());
                // Walking off an edge leaves the ground too, but downwards.
                if (left != null && p.getY() > left.y + 0.05) rings.add(new Ring(left, Light.now()));
            }
        }
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        double now = Light.now(), life = duration.get();
        rings.removeIf(r -> now - r.born > life * 1.3);
        if (hidden()) return;
        for (Ring r : rings) {
            draw(event, r, (now - r.born) / life, 1);
            if (echo.get()) draw(event, r, (now - r.born) / life - 0.25, 0.45);
        }
    }

    private void draw(Render3DEvent event, Ring r, double t, double strength) {
        if (t <= 0 || t >= 1) return;
        double alpha = (1 - t) * strength * opacity.get(), spread = 1 - (1 - t) * (1 - t);
        Light.ring(event.depthRenderer, r.at.x, r.at.y + 0.03, r.at.z, 0.2 + (radius.get() - 0.2) * spread, width.get(),
            Light.fade(from.get(), alpha), Light.fade(to.get(), alpha));
    }
}
