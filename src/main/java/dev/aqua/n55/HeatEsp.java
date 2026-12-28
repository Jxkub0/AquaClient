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
import java.awt.Color;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class HeatEsp extends Nova {
    public final NumberSetting range = this.add(
        new NumberSetting("Range", "How far away entities are shown; the color runs over this distance.", 64.0, 8.0, 256.0, 8.0).suffix(" blocks")
    );
    public final BooleanSetting playersOnly = this.add(new BooleanSetting("Players Only", "Only players; off shows every mob too.", true));
    public final BooleanSetting filled = this.add(new BooleanSetting("Filled", "Fills the boxes with a see-through tint.", true));
    public final NumberSetting fillOpacity = this.add(new NumberSetting("Fill Opacity", "How solid the fill is.", 18.0, 5.0, 60.0, 1.0).suffix("%"));
    public final NumberSetting thickness = this.add(
        new NumberSetting("Thickness", "Width of the box edges, in screen pixels.", 1.5, 0.5, 4.0, 0.25).suffix("px")
    );

    public HeatEsp() {
        super(Visuals.Group.WORLD, "Heat ESP", "Boxes round players, red when close and blue when far.");
    }

    private static int heat(float t) {
        return Color.HSBtoRGB(Mth.clamp(t, 0.0F, 1.0F) * 0.66F, 0.85F, 1.0F) | 0xFF000000;
    }

    @Override
    void render(WorldOverlay.Frame frame) {
        double max = this.range.get();
        List<LivingEntity> all = Seen.living();
        for (int i = 0; i < all.size(); i++) {
            LivingEntity entity = all.get(i);
            if (entity == mc.player || !entity.isAlive() || entity.isRemoved() || this.playersOnly.get() && !(entity instanceof Player)) continue;
            double distance = entity.distanceTo(mc.player);
            if (distance > max) continue;
            frame.take(entity, 0.05);
            if (!frame.sees()) continue;
            int c = heat((float) (distance / max));
            if (this.filled.get()) frame.fill(c, this.fillOpacity.get().floatValue() / 100.0F);
            frame.edges(this.thickness.get().floatValue(), WorldOverlay.alpha(c, 0.95F));
        }
    }
}
