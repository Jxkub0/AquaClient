/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 *
 * Ported from 55N Client with its author's permission.
 */
package dev.aqua.n55;

import dev.aqua.Visuals;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

public class TargetEsp extends Nova {
    private static final String RING = "Ring";
    private static final String ORBS = "Orbs";
    private static final String BOTH = "Both";
    private static final long HOLD_MS = 4000L;
    private static TargetEsp instance;
    public final ModeSetting style = this.add(new ModeSetting("Style", "A rising ring, orbiting orbs, or both.", "Ring", "Ring", "Orbs", "Both"));
    public final ModeSetting colorMode = this.add(WorldOverlay.colorMode("The GUI's color, your own, or cycling through every color."));
    public final ColorSetting color = this.add(new ColorSetting("Marker Color", "Color with the Custom color.", 16731514));
    public final BooleanSetting playersOnly = this.add(new BooleanSetting("Players Only", "Only marks players.", false));
    public final BooleanSetting crosshair = this.add(new BooleanSetting("Crosshair Target", "Also marks whoever you're aiming at before you hit them.", true));
    public final NumberSetting speed = this.add(new NumberSetting("Speed", "How fast the marker moves.", 1.0, 0.2, 3.0, 0.1).suffix("x"));
    public final NumberSetting range = this.add(new NumberSetting("Range", "How far away a target can be.", 8.0, 3.0, 32.0, 1.0).suffix(" blocks"));
    private Entity lastHit;
    private long lastHitAt;

    public TargetEsp() {
        super(Visuals.Group.WORLD, "Target ESP", "A ring or orbs round whoever you're fighting.");
        instance = this;
    }


    public static void onAttack(Entity target) {
        if (instance != null) {
            instance.lastHit = target;
            instance.lastHitAt = System.currentTimeMillis();
        }
    }

    private boolean valid(Entity entity) {
        return entity instanceof LivingEntity living
            && living.isAlive()
            && entity != mc.player
            && (!this.playersOnly.get() || entity instanceof Player)
            && entity.distanceTo(mc.player) <= this.range.get();
    }

    private Entity target() {
        if (this.lastHit != null && System.currentTimeMillis() - this.lastHitAt < 4000L && this.valid(this.lastHit)) {
            return this.lastHit;
        } else {
            return this.crosshair.get() && this.valid(mc.crosshairPickEntity) ? mc.crosshairPickEntity : null;
        }
    }

    @Override
    void render(WorldOverlay.Frame frame) {
        if (this.isEnabled()) {
            Entity target = this.target();
            if (target != null) {
                AABB box = WorldOverlay.lerpedBox(target, frame.partialTick);
                double cx = (box.minX + box.maxX) / 2.0;
                double cz = (box.minZ + box.maxZ) / 2.0;
                double h = box.getYsize();
                double radius = Math.max(box.getXsize(), box.getZsize()) * 0.75 + 0.15;
                double time = System.nanoTime() / 1.0E9 * this.speed.get();
                int c = WorldOverlay.color(this.colorMode, this.color, 0.0F);
                if (!this.style.is("Orbs")) {
                    double up = (Math.sin(time * 2.2) * 0.5 + 0.5) * h;
                    double y = box.minY + up;

                    for (int i = 5; i >= 1; i--) {
                        double trailY = y - Math.cos(time * 2.2) * 0.06 * i;
                        frame.ring(cx, trailY, cz, radius, 40, 2.0F, WorldOverlay.alpha(c, 0.07F * (6 - i)));
                    }

                    frame.ring(cx, y, cz, radius, 48, 4.5F, WorldOverlay.alpha(c, 0.25F));
                    frame.ring(cx, y, cz, radius, 48, 2.0F, WorldOverlay.alpha(c, 0.95F));
                }

                if (!this.style.is("Ring")) {
                    for (int i = 0; i < 3; i++) {
                        double angle = time * 3.0 + i * Math.PI * 2.0 / 3.0;
                        double y = box.minY + h * (0.5 + 0.35 * Math.sin(time * 2.0 + i * 2.1));
                        frame.dot(cx + Math.cos(angle) * radius, y, cz + Math.sin(angle) * radius, 5.0F, c);
                    }
                }
            }
        }
    }
}
