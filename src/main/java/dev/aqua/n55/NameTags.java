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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;

public class NameTags extends Nova {
    private static final int GREEN = 0xFF55FF55, AMBER = 0xFFFFBB33, RED = 0xFFFF5555;
    private static final int SPAWNER_SEARCH_TICKS = 20;
    public final BooleanSetting players = this.add(new BooleanSetting("Players", "Tags above players.", true));
    public final BooleanSetting showSelf = this.add(new BooleanSetting("Show Yourself", "A tag above your own player too, seen in third person.", false));
    public final BooleanSetting replaceVanilla = this.add(
        new BooleanSetting("Replace Vanilla", "Hides Minecraft's own name tags above players, so there's only one.", true)
    );
    public final BooleanSetting health = this.add(new BooleanSetting("Health", "Shows health, with a bar under the name.", true));
    public final BooleanSetting ping = this.add(new BooleanSetting("Ping", "Shows each player's connection delay.", true));
    public final BooleanSetting distance = this.add(new BooleanSetting("Distance", "Shows how far away each player is.", false));
    public final BooleanSetting armor = this.add(new BooleanSetting("Armor", "Shows what each player is holding and wearing above their tag.", true));
    public final BooleanSetting items = this.add(new BooleanSetting("Items", "Tags on dropped items, with the stack size.", false));
    public final BooleanSetting spawners = this.add(new BooleanSetting("Spawners", "Tags on spawners, saying which mob they make.", false));
    public final NumberSetting scale = this.add(new NumberSetting("Scale", "How big the tags are.", 1.0, 0.5, 3.0, 0.1).suffix("x"));
    public final NumberSetting range = this.add(new NumberSetting("Range", "How far away tags are shown.", 200.0, 10.0, 500.0, 10.0).suffix(" blocks"));
    private final Map<BlockPos, String> spawnerNames = new LinkedHashMap<>();
    private int ticks;

    public NameTags() { super(Visuals.Group.WORLD, "Name Tags", "Clear name tags with health, ping and gear above players, items and spawners."); }

    static boolean showsPlayers() {
        NameTags tags = Nova.get(NameTags.class);
        return tags.isEnabled() && tags.players.get();
    }

    /** Whether Minecraft's own tag above this entity goes. */
    public static boolean replaces(Entity entity) {
        return entity instanceof Player && entity != mc.player && Nova.get(NameTags.class) != null && showsPlayers()
            && Nova.get(NameTags.class).replaceVanilla.get();
    }

    @Override
    void onDisable() { this.spawnerNames.clear(); }

    @Override
    void tick() {
        if (mc.level == null || mc.player == null || !this.spawners.get()) {
            this.spawnerNames.clear();
            return;
        }
        if (this.ticks++ % SPAWNER_SEARCH_TICKS != 0) return;
        this.spawnerNames.clear();
        double max = this.range.get() * this.range.get();
        int radius = Math.min(mc.options.getEffectiveRenderDistance(), (int) Math.ceil(this.range.get() / 16.0));
        ChunkPos center = mc.player.chunkPosition();
        for (int dx = -radius; dx <= radius; dx++)
            for (int dz = -radius; dz <= radius; dz++) {
                LevelChunk chunk = mc.level.getChunkSource().getChunk(center.x() + dx, center.z() + dz, ChunkStatus.FULL, false);
                if (chunk == null) continue;
                for (BlockEntity block : chunk.getBlockEntities().values()) {
                    BlockPos pos = block.getBlockPos();
                    if (!(block instanceof SpawnerBlockEntity) || Vec3.atCenterOf(pos).distanceToSqr(mc.player.position()) > max) continue;
                    String mob = Spawners.mobName(mc.level, pos);
                    this.spawnerNames.put(pos, (mob == null ? "Empty" : mob) + " Spawner");
                }
            }
    }

    @Override
    void labels(WorldOverlay.Frame frame) {
        Vec3 camera = WorldProjection.cameraPos();
        double max = this.range.get() * this.range.get();
        List<Tag> tags = new ArrayList<>();
        for (Entity entity : mc.level.entitiesForRendering()) {
            boolean item = entity instanceof ItemEntity;
            if (!(item ? this.items.get() : entity instanceof Player player && this.players.get() && !player.isSpectator()
                && (player != mc.player || this.showSelf.get() && !mc.options.getCameraType().isFirstPerson()))) continue;
            if (entity.isRemoved() || entity.distanceToSqr(camera) > max) continue;
            Vec3 at = WorldOverlay.lerped(entity, frame.partialTick).add(0.0, entity.getBbHeight() + (item ? 0.25 : 0.5), 0.0);
            this.project(tags, frame, camera, at, entity, null);
        }
        this.spawnerNames.forEach((pos, name) -> this.project(tags, frame, camera, Vec3.atCenterOf(pos).add(0.0, 0.75, 0.0), null, name));
        tags.sort(Comparator.comparingDouble(t -> -t.depth));
        for (Tag tag : tags) {
            if (tag.entity instanceof Player player) this.player(frame, player, tag);
            else if (tag.entity instanceof ItemEntity item) {
                ItemStack stack = item.getItem();
                if (!stack.isEmpty()) plain(frame, tag, stack.getHoverName().getString(), stack.getCount() > 1 ? "x" + stack.getCount() : "");
            } else plain(frame, tag, tag.spawner, "");
        }
    }

    private void project(List<Tag> tags, WorldOverlay.Frame frame, Vec3 camera, Vec3 at, Entity entity, String spawner) {
        if (!frame.project(at.x, at.y, at.z) || !frame.onScreen(200.0F)) return;
        double depth = at.distanceTo(camera);
        float scale = this.scale.get().floatValue() * (float) Mth.clamp(1.0 - depth * 0.01, 0.5, 1.0);
        tags.add(new Tag(frame.sx, frame.sy, scale, depth, entity, spawner));
    }

    private static void plain(WorldOverlay.Frame frame, Tag tag, String text, String detail) {
        List<WorldOverlay.Part> parts = detail.isEmpty() ? List.of() : List.of(new WorldOverlay.Part(detail, 0));
        frame.label(text, 0, 0, parts, -1.0F, 0, List.of(), tag.scale, tag.x, tag.y);
    }

    private void player(WorldOverlay.Frame frame, Player player, Tag tag) {
        float fraction = PlayerEsp.healthFraction(player);
        int healthColor = fraction <= 0.33F ? RED : fraction <= 0.66F ? AMBER : GREEN;
        List<WorldOverlay.Part> parts = new ArrayList<>();
        if (this.health.get())
            parts.add(new WorldOverlay.Part(String.valueOf(Math.round(player.getHealth() + player.getAbsorptionAmount())), healthColor));
        if (this.ping.get()) {
            PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(player.getUUID());
            int latency = info == null ? 0 : info.getLatency();
            parts.add(new WorldOverlay.Part(latency + "ms", latency < 100 ? GREEN : latency < 200 ? AMBER : RED));
        }
        if (this.distance.get()) parts.add(new WorldOverlay.Part(Math.round(player.distanceTo(mc.player) * 10.0F) / 10.0 + "m", 0));
        frame.label(Look.name(player), Look.friend(player), 0, parts, this.health.get() ? fraction : -1.0F, healthColor,
            this.armor.get() ? gear(player) : List.of(), tag.scale, tag.x, tag.y);
    }

    private static List<ItemStack> gear(Player player) {
        List<ItemStack> gear = new ArrayList<>();
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.MAINHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
            EquipmentSlot.FEET, EquipmentSlot.OFFHAND}) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!stack.isEmpty()) gear.add(stack);
        }
        return gear;
    }

    private record Tag(float x, float y, float scale, double depth, Entity entity, String spawner) {}
}
