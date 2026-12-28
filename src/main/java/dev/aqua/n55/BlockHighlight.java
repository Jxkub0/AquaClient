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
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class BlockHighlight extends Nova {
    private static BlockHighlight instance;
    public final ModeSetting colorMode = this.add(WorldOverlay.colorMode("The GUI's color, your own, or cycling through every color."));
    public final ColorSetting color = this.add(new ColorSetting("Highlight Color", "Color with the Custom color.", 9137407));
    public final BooleanSetting outline = this.add(new BooleanSetting("Outline", "Draws the block's edges.", true));
    public final BooleanSetting fill = this.add(new BooleanSetting("Fill", "Fills the block with a see-through tint.", true));
    public final NumberSetting fillOpacity = this.add(new NumberSetting("Fill Opacity", "How solid the fill is.", 20.0, 5.0, 80.0, 5.0).suffix("%"));
    public final NumberSetting thickness = this.add(new NumberSetting("Thickness", "Width of the outline, in screen pixels.", 2.0, 0.5, 5.0, 0.25).suffix("px"));
    public final BooleanSetting pulse = this.add(new BooleanSetting("Pulse", "Gently fades the highlight in and out.", false));
    public final BooleanSetting hideVanilla = this.add(new BooleanSetting("Hide Vanilla", "Hides Minecraft's own black outline.", true));

    public BlockHighlight() {
        super(Visuals.Group.WORLD, "Block Highlight", "A colored outline and fill on the block you look at.");
        instance = this;
    }


    public static boolean hidesVanilla() {
        return instance != null && instance.isEnabled() && instance.hideVanilla.get();
    }

    @Override
    void render(WorldOverlay.Frame frame) {
        if (this.isEnabled() && mc.hitResult instanceof BlockHitResult hit && hit.getType() == Type.BLOCK) {
            BlockPos pos = hit.getBlockPos();
            BlockState state = mc.level.getBlockState(pos);
            VoxelShape shape = state.getShape(mc.level, pos, CollisionContext.of(mc.player));
            if (!shape.isEmpty()) {
                AABB box = shape.bounds().move(pos).inflate(0.002);
                float strength = this.pulse.get() ? 0.55F + 0.45F * (float)Math.sin(System.currentTimeMillis() / 300.0) : 1.0F;
                int c = WorldOverlay.color(this.colorMode, this.color, 0.0F);
                if (this.fill.get()) {
                    frame.fill(box, c, this.fillOpacity.get().floatValue() / 100.0F * strength);
                }

                if (this.outline.get()) {
                    frame.edges(box, this.thickness.get().floatValue(), WorldOverlay.alpha(c, 0.95F * strength));
                }
            }
        }
    }
}
