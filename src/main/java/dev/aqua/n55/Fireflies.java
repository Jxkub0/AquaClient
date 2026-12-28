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
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.render.Freecam;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class Fireflies extends Nova {
    private static Fireflies instance;
    public final NumberSetting count = this.add(new NumberSetting("Count", "How many fireflies are around you at once.", 30.0, 5.0, 120.0, 1.0));
    public final NumberSetting radius = this.add(new NumberSetting("Radius", "How far around you they fly.", 8.0, 3.0, 24.0, 1.0).suffix(" blocks"));
    public final NumberSetting size = this.add(new NumberSetting("Size", "How big each firefly's glow is.", 1.0, 0.4, 3.0, 0.1).suffix("x"));
    public final ModeSetting colorMode = this.add(
        new ModeSetting("Color", "Firefly yellow-green, the GUI's color, your own, or every color.", "Firefly", "Firefly", "Theme Color", "Custom", "Rainbow")
    );
    public final ColorSetting color = this.add(new ColorSetting("Firefly Color", "Color with the Custom color.", 8050943));
    public final BooleanSetting followFreecam = this.add(
        new BooleanSetting("Follow Freecam", "In Freecam the fireflies fly along with the camera instead of staying by your player.", true)
    );
    private final List<Fireflies.Fly> flies = new ArrayList<>();
    private Vec3 lastCenter;
    private boolean lastFlying;

    public Fireflies() {
        super(Visuals.Group.ATMOSPHERE, "Fireflies", "Glowing fireflies drifting around you.");
        instance = this;
    }


    @Override
    void tick() {
        if (mc.level != null && mc.player != null && !mc.isPaused()) {
            ThreadLocalRandom rnd = ThreadLocalRandom.current();
            double r = this.radius.get();
            Freecam freecam = Modules.get().get(Freecam.class);
            boolean flying = this.followFreecam.get() && freecam.isActive();
            Vec3 me = flying ? mc.gameRenderer.mainCamera().position().subtract(0.0, mc.player.getEyeHeight(), 0.0) : mc.player.position();
            Vec3 shift = flying && this.lastFlying && this.lastCenter != null ? me.subtract(this.lastCenter) : Vec3.ZERO;
            this.lastCenter = me;
            this.lastFlying = flying;

            while (this.flies.size() < this.count.get().intValue()) {
                Vec3 at = me.add(rnd.nextDouble(-r, r), rnd.nextDouble(0.2, 3.5), rnd.nextDouble(-r, r));
                this.flies.add(new Fireflies.Fly(at, rnd.nextLong(4000L, 9000L), rnd.nextFloat()));
            }

            long now = System.currentTimeMillis();
            Vec3 eye = WorldProjection.ready() ? WorldProjection.cameraPos() : mc.player.getEyePosition();
            Iterator<Fireflies.Fly> it = this.flies.iterator();

            while (it.hasNext()) {
                Fireflies.Fly fly = it.next();
                if (now - fly.born <= fly.life && !(fly.pos.distanceToSqr(me) > r * r * 2.5)) {
                    fly.vel = fly.vel.scale(0.92).add(rnd.nextDouble(-0.006, 0.006), rnd.nextDouble(-0.004, 0.0045), rnd.nextDouble(-0.006, 0.006));
                    fly.prev = fly.pos;
                    fly.pos = fly.pos.add(fly.vel).add(shift);
                    HitResult hit = mc.level.clip(new ClipContext(eye, fly.pos, Block.VISUAL, Fluid.NONE, mc.player));
                    fly.visible = hit.getType() == Type.MISS;
                } else {
                    it.remove();
                }
            }
        }
    }

    private int colorOf(float phase) {
        return this.colorMode.is("Firefly") ? -2556054 : WorldOverlay.color(this.colorMode, this.color, phase);
    }

    @Override
    void render(WorldOverlay.Frame frame) {
        if (this.isEnabled() && !this.flies.isEmpty()) {
            long now = System.currentTimeMillis();
            Vec3 cam = WorldProjection.cameraPos();

            for (Fireflies.Fly fly : this.flies) {
                if (fly.visible) {
                    float age = (float)(now - fly.born) / (float)fly.life;
                    float fade = Mth.clamp(Math.min(age * 6.0F, (1.0F - age) * 6.0F), 0.0F, 1.0F);
                    float blink = 0.7F + 0.3F * (float)Math.sin(now / 260.0 + fly.phase * 20.0F);
                    Vec3 p = fly.prev.lerp(fly.pos, frame.partialTick);
                    double distance = Math.max(1.0, p.distanceTo(cam));
                    float dot = (float)Mth.clamp(24.0 / distance, 3.0, 12.0) * this.size.get().floatValue();
                    if (frame.project(p.x, p.y, p.z) && frame.onScreen(dot * 4.0F)) {
                        int c = this.colorOf(fly.phase);
                        float a = fade * blink;
                        Canvas.glow(frame.sx, frame.sy, dot * 4.0F, WorldOverlay.alpha(c, 0.6F * a));
                        Canvas.circle(frame.sx, frame.sy, dot, WorldOverlay.alpha(c, a));
                        Canvas.circle(frame.sx, frame.sy, dot * 0.45F, WorldOverlay.alpha(16777215, a * 0.9F));
                    }
                }
            }
        }
    }

    private static final class Fly {
        Vec3 pos;
        Vec3 prev;
        Vec3 vel;
        final long born = System.currentTimeMillis();
        final long life;
        final float phase;
        boolean visible = true;

        Fly(Vec3 pos, long life, float phase) {
            this.pos = this.prev = pos;
            this.vel = Vec3.ZERO;
            this.life = life;
            this.phase = phase;
        }
    }
}
