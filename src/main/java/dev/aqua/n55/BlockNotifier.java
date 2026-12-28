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

import dev.aqua.Toasts;
import dev.aqua.Visuals;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;

public class BlockNotifier extends Nova {
    private static BlockNotifier instance;
    public final BlockSelectionSetting blocks = this.add(new BlockSelectionSetting("Blocks", "Which blocks to be told about.", Blocks.SPAWNER));
    public final NumberSetting duration = this.add(new NumberSetting("Duration", "How long each alert stays up.", 10.0, 3.0, 30.0, 1.0).suffix(" s"));
    public final NumberSetting maxAlerts = this.add(
        new NumberSetting(
            "Max Alerts", "Alerts per kind of block before it stops telling you about more, so a spawner room doesn't spam you.", 3.0, 1.0, 20.0, 1.0
        )
    );
    public final BooleanSetting sound = this.add(new BooleanSetting("Sound", "Plays a ding with each alert.", true));
    private final Set<BlockPos> seen = new HashSet<>();
    private final Queue<BlockPos> queue = new ArrayDeque<>();
    private final Map<Block, Integer> counts = new HashMap<>();
    private BlockNotifier.Alert alert;
    private ClientLevel seenLevel;
    private int seenVersion = -1;
    private boolean searchAll;

    public BlockNotifier() {
        super(Visuals.Group.WORLD, "Block Notifier", "Alerts you when chosen blocks, like spawners, load in nearby.");
        instance = this;
    }


    @Override
    void onEnable() {
        this.reset();
    }

    @Override
    void onDisable() {
        this.reset();
    }

    private void reset() {
        this.seen.clear();
        this.queue.clear();
        this.counts.clear();
        this.alert = null;
        this.searchAll = true;
    }


    private float alertProgress() {
        return (float)((System.nanoTime() - this.alert.startedNanos) / (this.duration.get() * 1.0E9));
    }

    public static void onBlockChanged(BlockPos pos, BlockState now) {
        if (instance != null && instance.isEnabled() && instance.blocks.contains(now.getBlock())) {
            instance.enqueue(pos.immutable());
        }
    }

    void loaded(LevelChunk chunk) {
        if (this.isEnabled() && !this.searchAll) this.scan(chunk);
    }

    /** One of our own toasts: what it is, how far away and where. */
    private void show(String title, BlockPos pos) {
        int away = (int) Math.sqrt(pos.distToCenterSqr(mc.player.position()));
        Toasts.alert("block-notifier", title + " • " + away + " m • " + pos.getX() + " " + pos.getY() + " " + pos.getZ(),
            this.duration.get().floatValue() * 1000);
    }

    private void enqueue(BlockPos pos) {
        if (this.seen.add(pos)) {
            this.queue.add(pos);
        }
    }

    @Override
    void tick() {
        ClientLevel level = mc.level;
        if (this.isEnabled() && level != null && mc.player != null) {
            if (level != this.seenLevel || this.blocks.version() != this.seenVersion) {
                this.reset();
                this.seenLevel = level;
                this.seenVersion = this.blocks.version();
            }

            if (this.searchAll) {
                this.searchAll = false;
                int radius = mc.options.getEffectiveRenderDistance();
                ChunkPos center = mc.player.chunkPosition();

                for (int dx = -radius; dx <= radius; dx++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        LevelChunk chunk = level.getChunkSource().getChunk(center.x() + dx, center.z() + dz, ChunkStatus.FULL, false);
                        if (chunk != null) {
                            this.scan(chunk);
                        }
                    }
                }
            }

            if (this.alert == null || !(this.alertProgress() < 1.0F)) {
                this.alert = null;

                BlockPos pos;
                while ((pos = this.queue.poll()) != null) {
                    Block block = level.getBlockState(pos).getBlock();
                    if (this.blocks.contains(block) && this.counts.getOrDefault(block, 0) < this.maxAlerts.get().intValue()) {
                        this.counts.merge(block, 1, Integer::sum);
                        this.alert = new BlockNotifier.Alert(System.nanoTime());
                        this.show(titleOf(level, pos, block), pos);
                        if (this.sound.get()) {
                            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0F));
                        }
                        break;
                    }
                }
            }
        }
    }

    private static String titleOf(ClientLevel level, BlockPos pos, Block block) {
        if (block == Blocks.SPAWNER) {
            String mob = Spawners.mobName(level, pos);
            return mob == null ? "Spawner" : mob + " Spawner";
        } else {
            return block.getName().getString();
        }
    }

    private void scan(LevelChunk chunk) {
        Set<Block> watched = Set.copyOf(this.blocks.get());
        if (!watched.isEmpty()) {
            LevelChunkSection[] sections = chunk.getSections();
            int minX = chunk.getPos().getMinBlockX();
            int minZ = chunk.getPos().getMinBlockZ();

            for (int i = 0; i < sections.length; i++) {
                LevelChunkSection section = sections[i];
                if (section != null && !section.hasOnlyAir() && section.maybeHas(s -> watched.contains(s.getBlock()))) {
                    int minY = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(i));

                    for (int y = 0; y < 16; y++) {
                        for (int z = 0; z < 16; z++) {
                            for (int x = 0; x < 16; x++) {
                                if (watched.contains(section.getBlockState(x, y, z).getBlock())) {
                                    this.enqueue(new BlockPos(minX + x, minY + y, minZ + z));
                                }
                            }
                        }
                    }
                }
            }
        }
    }


    private record Alert(long startedNanos) {
    }
}
