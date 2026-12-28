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
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.world.entity.player.Player;

public class JumpCircles extends Nova {
    private static JumpCircles instance;
    public final ModeSetting colorMode = this.add(WorldOverlay.colorMode("The GUI's color, your own, or cycling through every color."));
    public final ColorSetting color = this.add(new ColorSetting("Circle Color", "Color with the Custom color.", 9137407));
    public final NumberSetting size = this.add(new NumberSetting("Size", "How wide the ring spreads, in blocks.", 1.6, 0.5, 4.0, 0.1));
    public final NumberSetting lifetime = this.add(new NumberSetting("Lifetime", "How long each ring lasts.", 1.2, 0.3, 3.0, 0.1).suffix(" s"));
    public final NumberSetting thickness = this.add(new NumberSetting("Thickness", "Width of the ring, in screen pixels.", 2.5, 0.5, 6.0, 0.25).suffix("px"));
    public final BooleanSetting shockwave = this.add(new BooleanSetting("Shockwave", "A second, fainter ring follows the first.", true));
    public final BooleanSetting others = this.add(new BooleanSetting("Others", "Shows rings for other players' jumps too.", false));
    private final List<JumpCircles.Circle> circles = new ArrayList<>();
    private final Map<Integer, Boolean> wasOnGround = new HashMap<>();

    public JumpCircles() {
        super(Visuals.Group.WORLD, "Jump Circles", "A spreading ring on the ground whenever you jump.");
        instance = this;
    }


    @Override
    void tick() {
        if (mc.level != null && mc.player != null) {
            for (Player player : mc.level.players()) {
                if (player == mc.player || this.others.get()) {
                    boolean ground = player.onGround();
                    Boolean before = this.wasOnGround.put(player.getId(), ground);
                    if (before != null && before && !ground && player.getDeltaMovement().y > 0.2) {
                        this.circles
                            .add(new JumpCircles.Circle(player.getX(), player.getY() + 0.02, player.getZ(), System.currentTimeMillis(), this.circles.size() * 0.13F));
                    }
                }
            }

            if (this.wasOnGround.size() > 256) {
                this.wasOnGround.clear();
            }
        }
    }

    @Override
    void render(WorldOverlay.Frame frame) {
        if (this.isEnabled() && !this.circles.isEmpty()) {
            long now = System.currentTimeMillis();
            double life = this.lifetime.get() * 1000.0;
            float width = this.thickness.get().floatValue();
            Iterator<JumpCircles.Circle> it = this.circles.iterator();

            while (it.hasNext()) {
                JumpCircles.Circle circle = it.next();
                float t = (float)((now - circle.start) / life);
                if (t >= 1.0F) {
                    it.remove();
                } else {
                    float eased = 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
                    int c = WorldOverlay.color(this.colorMode, this.color, circle.phase);
                    double r = this.size.get() * eased;
                    frame.ring(circle.x, circle.y, circle.z, r, 48, width + 3.0F, WorldOverlay.alpha(c, 0.18F * (1.0F - t)));
                    frame.ring(circle.x, circle.y, circle.z, r, 48, width, WorldOverlay.alpha(c, 0.9F * (1.0F - t)));
                    if (this.shockwave.get() && t > 0.15F) {
                        float t2 = (t - 0.15F) / 0.85F;
                        double r2 = this.size.get() * (1.0F - (1.0F - t2) * (1.0F - t2)) * 0.75;
                        frame.ring(circle.x, circle.y, circle.z, r2, 40, width * 0.6F, WorldOverlay.alpha(c, 0.5F * (1.0F - t2)));
                    }
                }
            }
        }
    }

    private record Circle(double x, double y, double z, long start, float phase) {
    }
}
