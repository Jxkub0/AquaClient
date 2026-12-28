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
import java.util.Comparator;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Boxes and tracers for chosen blocks. The chunks in range are searched a few at a time. */
abstract class EspModule extends Nova {
    private static final long SEARCH_NANOS = 4_000_000L;
    private static final int MAX_PER_CHUNK = 256;
    private static final Found[] NONE = {};
    private static final String BLOCK = "Per Block";
    public final NumberSetting range = this.add(
        new NumberSetting("Render Distance", "How many chunks away blocks are shown.", 8.0, 1.0, 32.0, 1.0).suffix(" chunks")
    );
    public final BlockSelectionSetting blocks;
    public final ModeSetting colorMode = this.add(
        new ModeSetting("Color", "A color for each kind of block, the theme's color or one of your own.", BLOCK, BLOCK, WorldOverlay.GUI_COLOR, WorldOverlay.CUSTOM)
    );
    public final ColorSetting color = this.add(new ColorSetting("Block Color", "Color of the blocks with the Custom color.", 0x8B6CFF));
    public final BooleanSetting fill = this.add(new BooleanSetting("Fill", "Fills each block with its color, even through walls.", true));
    public final NumberSetting fillSize = this.add(
        new NumberSetting("Fill Size", "Size of the filled cube compared with the block.", 75.0, 10.0, 100.0, 5.0).suffix("%")
    );
    public final NumberSetting fillOpacity = this.add(new NumberSetting("Fill Opacity", "How solid the fill is.", 50.0, 5.0, 100.0, 5.0).suffix("%"));
    public final BooleanSetting outline = this.add(new BooleanSetting("Outline", "Draws the edges of each block's box.", false));
    public final BooleanSetting tracers = this.add(new BooleanSetting("Tracers", "Draws a line from your crosshair to each block.", true));
    public final BooleanSetting tracersBelowZero = this.add(
        new BooleanSetting("Tracers Below Y 0", "Only draws tracers to blocks below Y 0; the ones higher up are still shown, without a line.", false)
    );
    public final NumberSetting thickness = this.add(
        new NumberSetting("Tracer Thickness", "Width of the tracers and outlines, in screen pixels.", 1.0, 0.5, 3.0, 0.25).suffix("px")
    );
    private final Map<Block, Integer> colors;
    private final Long2ObjectOpenHashMap<Found> found = new Long2ObjectOpenHashMap<>();
    /** The chunks in found that have something to show. */
    private Found[] shown = NONE;
    private boolean changed;
    private final LongOpenHashSet dirty = new LongOpenHashSet();
    /** The chosen blocks, as a set to ask quickly. */
    private Set<Block> wanted = Set.of();
    /** Everything in range was searched from this chunk, so there is nothing to look for until something changes. */
    private long doneAt = ChunkPos.INVALID_CHUNK_POS;
    private int seenVersion = -1;
    private ClientLevel seenLevel;
    private int[][] offsets = new int[0][];
    private int offsetsRadius = -1;

    EspModule(String name, String description, Map<Block, Integer> defaults) {
        super(Visuals.Group.WORLD, name, description);
        this.colors = defaults;
        this.blocks = this.add(new BlockSelectionSetting("Blocks", "Which blocks to show.", defaults.keySet().toArray(Block[]::new)));
    }

    @Override
    void onDisable() { this.forget(); }

    private void forget() {
        this.found.clear();
        this.shown = NONE;
        this.dirty.clear();
        this.doneAt = ChunkPos.INVALID_CHUNK_POS;
    }

    void unloaded(LevelChunk chunk) { this.loaded(chunk); }

    void loaded(LevelChunk chunk) {
        if (!this.isActive()) return;
        this.found.remove(chunk.getPos().pack());
        this.changed = true;
        this.doneAt = ChunkPos.INVALID_CHUNK_POS;
    }

    void blockChanged(BlockPos pos, BlockState old, BlockState now) {
        if (!this.isEnabled() || !this.blocks.contains(old.getBlock()) && !this.blocks.contains(now.getBlock())) return;
        // The other half of a double chest can lie in the next chunk.
        for (int dx = -1; dx <= 1; dx += 2)
            for (int dz = -1; dz <= 1; dz += 2) this.dirty.add(ChunkPos.pack(pos.getX() + dx >> 4, pos.getZ() + dz >> 4));
    }

    private void processDirty(ClientLevel level) {
        if (this.dirty.isEmpty()) return;
        for (LongIterator it = this.dirty.iterator(); it.hasNext();) {
            long key = it.nextLong();
            if (this.found.containsKey(key)) this.scan(level, ChunkPos.getX(key), ChunkPos.getZ(key), this.wanted);
        }
        this.dirty.clear();
    }

    @Override
    void tick() {
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) {
            this.forget();
            return;
        }
        if (this.blocks.version() != this.seenVersion || level != this.seenLevel) {
            this.forget();
            this.wanted = new HashSet<>(this.blocks.get());
            this.seenVersion = this.blocks.version();
            this.seenLevel = level;
        }
        int radius = this.range.get().intValue();
        if (radius != this.offsetsRadius) {
            this.offsets = offsetsWithin(radius);
            this.offsetsRadius = radius;
            this.doneAt = ChunkPos.INVALID_CHUNK_POS;
        }
        ChunkPos center = mc.player.chunkPosition();
        this.processDirty(level);
        long here = center.pack();
        // Chunks that are not here yet report themselves once they are, see loaded.
        if (this.doneAt == here) return;
        this.changed |= this.found.keySet().removeIf((long key) -> {
            int dx = ChunkPos.getX(key) - center.x(), dz = ChunkPos.getZ(key) - center.z();
            return dx * dx + dz * dz > radius * radius;
        });
        if (this.wanted.isEmpty()) return;
        long deadline = System.nanoTime() + SEARCH_NANOS;
        for (int i = 0; i < this.offsets.length; i++) {
            if (System.nanoTime() >= deadline) return;
            int cx = center.x() + this.offsets[i][0], cz = center.z() + this.offsets[i][1];
            if (!this.found.containsKey(ChunkPos.pack(cx, cz))) this.scan(level, cx, cz, this.wanted);
        }
        this.doneAt = here;
    }

    /** Nearest first. */
    private static int[][] offsetsWithin(int radius) {
        List<int[]> list = new ArrayList<>();
        for (int dx = -radius; dx <= radius; dx++)
            for (int dz = -radius; dz <= radius; dz++) if (dx * dx + dz * dz <= radius * radius) list.add(new int[]{dx, dz});
        list.sort(Comparator.comparingInt(o -> o[0] * o[0] + o[1] * o[1]));
        return list.toArray(new int[0][]);
    }

    private void scan(ClientLevel level, int cx, int cz, Set<Block> wanted) {
        LevelChunk chunk = level.getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, false);
        if (chunk == null) return;
        List<Target> list = new ArrayList<>();
        LevelChunkSection[] sections = chunk.getSections();
        for (int i = 0; i < sections.length && list.size() < MAX_PER_CHUNK; i++) {
            LevelChunkSection section = sections[i];
            if (section == null || section.hasOnlyAir() || !section.maybeHas(s -> wanted.contains(s.getBlock()))) continue;
            int minY = SectionPos.sectionToBlockCoord(level.getSectionYFromSectionIndex(i));
            for (int at = 0; at < 4096 && list.size() < MAX_PER_CHUNK; at++) {
                int x = at & 15, z = at >> 4 & 15, y = at >> 8;
                BlockState state = section.getBlockState(x, y, z);
                if (!wanted.contains(state.getBlock())) continue;
                AABB box = boxOf(level, new BlockPos((cx << 4) + x, minY + y, (cz << 4) + z), state);
                if (box != null) list.add(new Target(box, state.getBlock()));
            }
        }
        this.found.put(ChunkPos.pack(cx, cz), Found.of(list));
        this.changed = true;
    }

    /** Null for the right half of a double chest: the left one covers both. */
    private static AABB boxOf(ClientLevel level, BlockPos pos, BlockState state) {
        AABB box = shapeBox(level, pos, state);
        if (!state.hasProperty(ChestBlock.TYPE) || state.getValue(ChestBlock.TYPE) == ChestType.SINGLE) return box;
        if (state.getValue(ChestBlock.TYPE) == ChestType.RIGHT) return null;
        BlockPos other = pos.relative(ChestBlock.getConnectedDirection(state));
        return box.minmax(shapeBox(level, other, level.getBlockState(other)));
    }

    private static AABB shapeBox(ClientLevel level, BlockPos pos, BlockState state) {
        VoxelShape shape = state.getShape(level, pos);
        return shape.isEmpty() ? new AABB(pos) : shape.bounds().move(pos);
    }

    private int colorOf(Block block) {
        if (!this.colorMode.is(BLOCK)) return WorldOverlay.color(this.colorMode, this.color, 0.0F);
        Integer own = this.colors.get(block);
        return own != null ? own : BlockSelectionSetting.color(block);
    }

    @Override
    void render(WorldOverlay.Frame frame) {
        this.processDirty(mc.level);
        float width = this.thickness.get().floatValue(), opacity = this.fillOpacity.get().floatValue() / 100.0F;
        double shrink = (1.0 - this.fillSize.get() / 100.0) / 2.0;
        if (this.changed) {
            this.changed = false;
            this.shown = this.found.values().stream().filter(f -> f.targets.length > 0).toArray(Found[]::new);
        }
        boolean fill = this.fill.get(), outline = this.outline.get(), lines = this.tracers.get(), below = this.tracersBelowZero.get();
        for (Found chunk : this.shown) {
            boolean seen = WorldProjection.sees(chunk.x0, chunk.y0, chunk.z0, chunk.x1, chunk.y1, chunk.z1);
            // A line starts in front of you wherever the block is.
            if (!seen && !lines) continue;
            for (Target target : chunk.targets) {
                AABB b = target.box;
                boolean line = lines && (!below || b.minY < 0.0);
                frame.take(b);
                boolean box = seen && frame.sees();
                if (!box && !line) continue;
                int rgb = this.colorOf(target.block);
                if (box && fill) {
                    frame.grow(-b.getXsize() * shrink, -b.getYsize() * shrink, -b.getZsize() * shrink);
                    frame.fill(rgb, opacity);
                    frame.take(b);
                }
                if (box && outline) frame.edges(width, WorldOverlay.alpha(rgb, 0.94F));
                if (line) frame.tracer(width, WorldOverlay.alpha(rgb, 0.78F));
            }
        }
    }

    private record Target(AABB box, Block block) {}

    /** What a chunk has, and the box round all of it. */
    private record Found(Target[] targets, double x0, double y0, double z0, double x1, double y1, double z1) {
        static Found of(List<Target> list) {
            if (list.isEmpty()) return new Found(new Target[0], 0, 0, 0, 0, 0, 0);
            AABB all = list.getFirst().box;
            for (Target target : list) all = all.minmax(target.box);
            return new Found(list.toArray(Target[]::new), all.minX, all.minY, all.minZ, all.maxX, all.maxY, all.maxZ);
        }
    }
}
