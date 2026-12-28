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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;

public class MobEsp extends Nova {
    public final BooleanSetting hostile = this.add(new BooleanSetting("Hostile", "Shows monsters.", true));
    public final ColorSetting hostileColor = this.add(new ColorSetting("Hostile Color", "Color of monsters' boxes.", 0xFF4D5E));
    public final BooleanSetting passive = this.add(new BooleanSetting("Passive", "Shows animals, villagers and other friendly mobs.", true));
    public final ColorSetting passiveColor = this.add(new ColorSetting("Passive Color", "Color of friendly mobs' boxes.", 0x4DFF8A));
    public final BooleanSetting fill = this.add(new BooleanSetting("Fill", "Fills the boxes with a see-through tint.", true));
    public final NumberSetting fillOpacity = this.add(new NumberSetting("Fill Opacity", "How solid the fill is.", 15.0, 5.0, 60.0, 1.0).suffix("%"));
    public final BooleanSetting tracers = this.add(new BooleanSetting("Tracers", "Draws a line from your crosshair to each mob.", false));
    public final NumberSetting thickness = this.add(
        new NumberSetting("Thickness", "Width of the edges and tracers, in screen pixels.", 1.25, 0.5, 4.0, 0.25).suffix("px")
    );
    public final NumberSetting range = this.add(new NumberSetting("Range", "How far away mobs are shown.", 64.0, 8.0, 256.0, 8.0).suffix(" blocks"));

    public MobEsp() {
        super(Visuals.Group.WORLD, "Mob ESP", "Shows hostile and passive mobs through walls.");
    }

    @Override
    void render(WorldOverlay.Frame frame) {
        double max = this.range.get() * this.range.get();
        float width = this.thickness.get().floatValue();
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof Mob mob) || !mob.isAlive() || entity.distanceToSqr(mc.player) > max) continue;
            boolean enemy = entity instanceof Enemy;
            if (!(enemy ? this.hostile : this.passive).get()) continue;
            int c = (enemy ? this.hostileColor : this.passiveColor).get();
            AABB box = WorldOverlay.lerpedBox(entity, frame.partialTick);
            if (this.fill.get()) frame.fill(box, c, this.fillOpacity.get().floatValue() / 100.0F);
            frame.edges(box, width, WorldOverlay.alpha(c, 0.9F));
            if (this.tracers.get()) frame.tracer(box.getCenter(), width, WorldOverlay.alpha(c, 0.75F));
        }
    }
}
