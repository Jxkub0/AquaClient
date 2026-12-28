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
import java.util.List;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

public class HoleEsp extends Nova {
    private static HoleEsp instance;
    private static final int BEDROCK = 0;
    private static final int MIXED = 1;
    private static final int OBSIDIAN = 2;
    public final NumberSetting range = this.add(new NumberSetting("Range", "How far around you holes are searched for.", 8.0, 3.0, 16.0, 1.0).suffix(" blocks"));
    public final NumberSetting height = this.add(
        new NumberSetting("Height", "How tall the marker is, compared with a block.", 15.0, 1.0, 100.0, 1.0).suffix("%")
    );
    public final BooleanSetting fill = this.add(new BooleanSetting("Fill", "Fills the marker with a see-through tint.", true));
    public final BooleanSetting outline = this.add(new BooleanSetting("Outline", "Draws the marker's edges.", true));
    public final ColorSetting bedrockColor = this.add(new ColorSetting("Bedrock Color", "Holes walled with bedrock only.", 4063114));
    public final ColorSetting mixedColor = this.add(new ColorSetting("Mixed Color", "Holes walled with bedrock and obsidian.", 16765501));
    public final ColorSetting obsidianColor = this.add(new ColorSetting("Obsidian Color", "Holes walled with obsidian.", 16731486));
    private final List<HoleEsp.Hole> holes = new ArrayList<>();
    private int timer;

    public HoleEsp() {
        super(Visuals.Group.WORLD, "Hole ESP", "Marks safe bedrock and obsidian holes around you.");
        instance = this;
    }


    @Override
    void tick() {
        if (mc.level != null && mc.player != null && this.timer-- <= 0) {
            this.timer = 4;
            this.holes.clear();
            int r = this.range.get().intValue();
            BlockPos center = mc.player.blockPosition();
            MutableBlockPos pos = new MutableBlockPos();

            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    for (int dy = -4; dy <= 3; dy++) {
                        pos.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                        int kind = this.holeKind(pos);
                        if (kind >= 0) {
                            this.holes.add(new HoleEsp.Hole(pos.immutable(), kind));
                        }
                    }
                }
            }
        }
    }

    private int holeKind(BlockPos pos) {
        if (mc.level.getBlockState(pos).isAir() && mc.level.getBlockState(pos.above()).isAir()) {
            int bedrock = 0;
            int obsidian = 0;
            BlockPos[] sides = new BlockPos[]{
                pos.below(), pos.relative(Direction.NORTH), pos.relative(Direction.SOUTH), pos.relative(Direction.EAST), pos.relative(Direction.WEST)
            };

            for (BlockPos side : sides) {
                Block block = mc.level.getBlockState(side).getBlock();
                if (block == Blocks.BEDROCK) {
                    bedrock++;
                } else {
                    if (block != Blocks.OBSIDIAN
                        && block != Blocks.CRYING_OBSIDIAN
                        && block != Blocks.RESPAWN_ANCHOR
                        && block != Blocks.NETHERITE_BLOCK
                        && block != Blocks.ENDER_CHEST
                        && block != Blocks.REINFORCED_DEEPSLATE) {
                        return -1;
                    }

                    obsidian++;
                }
            }

            return obsidian == 0 ? 0 : (bedrock == 0 ? 2 : 1);
        } else {
            return -1;
        }
    }

    @Override
    void render(WorldOverlay.Frame frame) {
        if (this.isEnabled() && !this.holes.isEmpty()) {
            double h = this.height.get() / 100.0;

            for (HoleEsp.Hole hole : this.holes) {
                int c = hole.kind == 0 ? this.bedrockColor.get() : (hole.kind == 2 ? this.obsidianColor.get() : this.mixedColor.get()) | 0xFF000000;
                BlockPos p = hole.pos;
                AABB box = new AABB(p.getX(), p.getY(), p.getZ(), p.getX() + 1, p.getY() + h, p.getZ() + 1);
                if (this.fill.get()) {
                    frame.fill(box, c, 0.3F);
                }

                if (this.outline.get()) {
                    frame.edges(box, 1.5F, WorldOverlay.alpha(c, 0.9F));
                }
            }
        }
    }

    private record Hole(BlockPos pos, int kind) {
    }
}
