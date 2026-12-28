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

import com.mojang.blaze3d.platform.Window;
import dev.aqua.Visuals;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector4f;

public class SpawnerBeam extends Nova {
    private static final float NEAR = 0.05F;
    private static final float SCREEN_PAD = 16.0F;
    private static final float MIN_HALF_PX = 1.5F;
    private static final float[][] GLOW_LAYERS = new float[][]{{4.0F, 0.1F}, {2.5F, 0.18F}, {1.6F, 0.3F}};
    private static final float CENTER_WIDTH = 0.35F;
    private static final float CENTER_WHITEN = 0.6F;
    private static SpawnerBeam instance;
    public final ColorSetting color = this.add(new ColorSetting("Color", "Color of the beams.", 12091355));
    public final NumberSetting height = this.add(new NumberSetting("Height", "How far up the beams reach.", 128.0, 8.0, 384.0, 8.0).suffix(" blocks"));
    public final NumberSetting width = this.add(
        new NumberSetting("Width", "How thick the beams are. Far-off beams never get thinner than a few pixels.", 1.0, 0.2, 4.0, 0.1).suffix(" blocks")
    );
    public final NumberSetting opacity = this.add(new NumberSetting("Opacity", "How solid the beams are.", 70.0, 5.0, 100.0, 5.0).suffix("%"));
    public final BooleanSetting glow = this.add(new BooleanSetting("Glow", "Adds a soft haze around each beam.", true));
    public final NumberSetting range = this.add(
        new NumberSetting("Range", "Spawners farther away than this get no beam.", 256.0, 16.0, 512.0, 16.0).suffix(" blocks")
    );
    private final Map<Long, Set<BlockPos>> spawners = new HashMap<>();
    private ClientLevel seenLevel;
    private boolean searchAll;
    private final Vector4f bottomClip = new Vector4f();
    private final Vector4f topClip = new Vector4f();
    private final Vector4f sideClip = new Vector4f();
    private final float[] quadX = new float[4];
    private final float[] quadY = new float[4];
    private float startX;
    private float startY;
    private float endX;
    private float endY;
    private float startHalf;
    private float endHalf;

    public SpawnerBeam() {
        super(Visuals.Group.WORLD, "Spawner Beam", "Shines a big beam of light up out of every spawner nearby.");
        instance = this;
    }


    @Override
    void onEnable() {
        this.spawners.clear();
        this.searchAll = true;
    }

    @Override
    void onDisable() {
        this.spawners.clear();
    }

    public static void onBlockChanged(BlockPos pos, BlockState old, BlockState now) {
        if (instance != null && instance.isActive()) {
            boolean was = old.is(Blocks.SPAWNER);
            boolean is = now.is(Blocks.SPAWNER);
            if (was != is) {
                long chunk = ChunkPos.pack(pos.getX() >> 4, pos.getZ() >> 4);
                if (is) {
                    instance.spawners.computeIfAbsent(chunk, k -> new HashSet<>()).add(pos.immutable());
                } else {
                    Set<BlockPos> found = instance.spawners.get(chunk);
                    if (found != null) {
                        found.remove(pos);
                    }
                }
            }
        }
    }

    @Override
    void tick() {
        ClientLevel level = mc.level;
        if (this.isEnabled() && level != null && mc.player != null) {
            if (level != this.seenLevel) {
                this.seenLevel = level;
                this.spawners.clear();
                this.searchAll = true;
            }

            if (this.searchAll) {
                this.searchAll = false;
                int radius = mc.options.getEffectiveRenderDistance() + 2;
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
        }
    }

    void loaded(LevelChunk chunk) {
        if (this.isActive() && !this.searchAll) this.scan(chunk);
    }

    void unloaded(LevelChunk chunk) { this.spawners.remove(chunk.getPos().pack()); }

    private void scan(LevelChunk chunk) {
        Set<BlockPos> found = new HashSet<>();
        LevelChunkSection[] sections = chunk.getSections();
        int minX = chunk.getPos().getMinBlockX();
        int minZ = chunk.getPos().getMinBlockZ();

        for (int i = 0; i < sections.length; i++) {
            LevelChunkSection section = sections[i];
            if (section != null && !section.hasOnlyAir() && section.maybeHas(s -> s.is(Blocks.SPAWNER))) {
                int minY = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(i));

                for (int y = 0; y < 16; y++) {
                    for (int z = 0; z < 16; z++) {
                        for (int x = 0; x < 16; x++) {
                            if (section.getBlockState(x, y, z).is(Blocks.SPAWNER)) {
                                found.add(new BlockPos(minX + x, minY + y, minZ + z));
                            }
                        }
                    }
                }
            }
        }

        if (found.isEmpty()) {
            this.spawners.remove(chunk.getPos().pack());
        } else {
            this.spawners.put(chunk.getPos().pack(), found);
        }
    }

    @Override
    void render(WorldOverlay.Frame frame) {
        if (this.isEnabled() && mc.level != null && mc.level == this.seenLevel && !this.spawners.isEmpty() && WorldProjection.ready()) {
            Window window = mc.getWindow();
            int screenW = window.getWidth();
            int screenH = window.getHeight();
            int rgb = this.color.get() & 16777215;
            int centerRgb = Look.lerpColor(this.color.get(), -1, 0.6F) & 16777215;
            float alpha = this.opacity.get().floatValue() / 100.0F;
            double tall = this.height.get();
            double maxDistanceSq = this.range.get() * this.range.get();
            Vec3 cam = WorldProjection.cameraPos();
            Vector3f forward = WorldProjection.forward();
            double sideX = -forward.z();
            double sideZ = forward.x();
            double sideLength = Math.sqrt(sideX * sideX + sideZ * sideZ);
            if (sideLength < 1.0E-4) {
                sideX = 1.0;
                sideZ = 0.0;
            } else {
                sideX /= sideLength;
                sideZ /= sideLength;
            }

            double half = this.width.get() / 2.0;
            WorldProjection.toClipDirection(sideX * half, 0.0, sideZ * half, this.sideClip);

            for (Set<BlockPos> found : this.spawners.values()) {
                for (BlockPos pos : found) {
                    double x = pos.getX() + 0.5;
                    double z = pos.getZ() + 0.5;
                    double dx = x - cam.x;
                    double dz = z - cam.z;
                    if (!(dx * dx + dz * dz > maxDistanceSq) && this.project(x, pos.getY(), pos.getY() + tall, z, screenW, screenH)) {
                        if (this.glow.get()) {
                            for (float[] layer : GLOW_LAYERS) {
                                this.strip(layer[0], rgb, alpha * layer[1]);
                            }
                        }

                        this.strip(1.0F, rgb, alpha);
                        this.strip(0.35F, centerRgb, Math.min(1.0F, alpha * 1.4F));
                    }
                }
            }

        }
    }

    private boolean project(double x, double bottom, double top, double z, int screenW, int screenH) {
        Vector4f a = WorldProjection.toClip(x, bottom, z, this.bottomClip);
        Vector4f b = WorldProjection.toClip(x, top, z, this.topClip);
        if (a.w < 0.05F && b.w < 0.05F) {
            return false;
        }

        if (a.w < 0.05F) {
            a.lerp(b, (0.05F - a.w) / (b.w - a.w));
        } else if (b.w < 0.05F) {
            b.lerp(a, (0.05F - b.w) / (a.w - b.w));
        }

        float ax = (a.x / a.w * 0.5F + 0.5F) * screenW;
        float ay = (0.5F - a.y / a.w * 0.5F) * screenH;
        float bx = (b.x / b.w * 0.5F + 0.5F) * screenW;
        float by = (0.5F - b.y / b.w * 0.5F) * screenH;
        float sx = this.sideClip.x * 0.5F * screenW;
        float sy = this.sideClip.y * 0.5F * screenH;
        float side = (float)Math.sqrt(sx * sx + sy * sy);
        float aHalf = side / a.w;
        float bHalf = side / b.w;
        float pad = 16.0F + Math.max(aHalf, bHalf) * GLOW_LAYERS[0][0];
        float dx = bx - ax;
        float dy = by - ay;
        float[] p = new float[]{-dx, dx, -dy, dy};
        float[] q = new float[]{ax + pad, screenW + pad - ax, ay + pad, screenH + pad - ay};
        float t0 = 0.0F;
        float t1 = 1.0F;

        for (int i = 0; i < 4; i++) {
            if (p[i] == 0.0F) {
                if (q[i] < 0.0F) {
                    return false;
                }
            } else {
                float t = q[i] / p[i];
                if (p[i] < 0.0F) {
                    t0 = Math.max(t0, t);
                } else {
                    t1 = Math.min(t1, t);
                }

                if (t0 > t1) {
                    return false;
                }
            }
        }

        this.startX = ax + dx * t0;
        this.startY = ay + dy * t0;
        this.endX = ax + dx * t1;
        this.endY = ay + dy * t1;
        this.startHalf = Math.max(1.5F, aHalf + (bHalf - aHalf) * t0);
        this.endHalf = Math.max(1.5F, aHalf + (bHalf - aHalf) * t1);
        return true;
    }

    private void strip(float scale, int rgb, float alpha) {
        float dx = this.endX - this.startX;
        float dy = this.endY - this.startY;
        float length = (float)Math.sqrt(dx * dx + dy * dy);
        float nx = length < 0.001F ? 1.0F : -dy / length;
        float ny = length < 0.001F ? 0.0F : dx / length;
        float a = this.startHalf * scale;
        float b = this.endHalf * scale;
        this.quadX[0] = this.startX + nx * a;
        this.quadY[0] = this.startY + ny * a;
        this.quadX[1] = this.endX + nx * b;
        this.quadY[1] = this.endY + ny * b;
        this.quadX[2] = this.endX - nx * b;
        this.quadY[2] = this.endY - ny * b;
        this.quadX[3] = this.startX - nx * a;
        this.quadY[3] = this.startY - ny * a;
        Canvas.fillConvex(this.quadX, this.quadY, 4, Math.round(Math.min(1.0F, alpha) * 255.0F) << 24 | rgb);
    }
}
