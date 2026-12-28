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
import net.minecraft.world.entity.LivingEntity;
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
    private static final EquipmentSlot[] GEAR = {EquipmentSlot.MAINHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
        EquipmentSlot.FEET, EquipmentSlot.OFFHAND};
    private static final Comparator<Tag> FARTHEST = Comparator.comparingDouble(t -> -t.depth);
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
    private final List<Tag> tags = new ArrayList<>(), near = new ArrayList<>();
    private int ticks, made = -1;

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
    void onDisable() {
        this.spawnerNames.clear();
        this.tags.clear();
        this.near.clear();
        this.made = -1;
    }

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
        List<Tag> tags = this.known();
        this.near.clear();
        for (int i = 0; i < tags.size(); i++) if (this.project(tags.get(i), frame)) this.near.add(tags.get(i));
        this.near.sort(FARTHEST);
        for (int i = 0; i < this.near.size(); i++) {
            Tag tag = this.near.get(i);
            frame.label(tag.text, tag.color, 0, tag.parts, tag.bar, tag.barColor, tag.gear, tag.scale, tag.x, tag.y);
        }
    }

    /** Everything with a tag and what the tag says, worked out once a tick. */
    private List<Tag> known() {
        if (this.made == Seen.tick()) return this.tags;
        this.made = Seen.tick();
        this.tags.clear();
        Vec3 camera = WorldProjection.cameraPos();
        double max = this.range.get() * this.range.get();
        if (this.players.get()) {
            List<LivingEntity> all = Seen.living();
            for (int i = 0; i < all.size(); i++)
                if (all.get(i) instanceof Player player && !player.isSpectator() && (player != mc.player || this.showSelf.get())
                    && player.distanceToSqr(camera) <= max) this.tags.add(this.player(player));
        }
        if (this.items.get()) {
            List<ItemEntity> all = Seen.items();
            for (int i = 0; i < all.size(); i++) {
                ItemEntity item = all.get(i);
                ItemStack stack = item.getItem();
                if (stack.isEmpty() || item.distanceToSqr(camera) > max) continue;
                Tag tag = new Tag(stack.getHoverName().getString(), 0, stack.getCount() > 1 ? List.of(new WorldOverlay.Part("x" + stack.getCount(), 0)) : List.of());
                tag.entity = item;
                tag.above = item.getBbHeight() + 0.25;
                this.tags.add(tag);
            }
        }
        this.spawnerNames.forEach((pos, name) -> {
            Tag tag = new Tag(name, 0, List.of());
            tag.at = Vec3.atCenterOf(pos);
            tag.above = 0.75;
            this.tags.add(tag);
        });
        return this.tags;
    }

    @Override
    void onSettingChanged(Option<?> option) { this.made = -1; }

    private boolean project(Tag tag, WorldOverlay.Frame frame) {
        double x, y, z;
        if (tag.entity != null) {
            Entity entity = tag.entity;
            if (entity.isRemoved() || entity == mc.player && mc.options.getCameraType().isFirstPerson()) return false;
            x = Mth.lerp(frame.partialTick, entity.xOld, entity.getX());
            y = Mth.lerp(frame.partialTick, entity.yOld, entity.getY());
            z = Mth.lerp(frame.partialTick, entity.zOld, entity.getZ());
        } else {
            x = tag.at.x;
            y = tag.at.y;
            z = tag.at.z;
        }
        y += tag.above;
        if (!frame.project(x, y, z) || !frame.onScreen(200.0F)) return false;
        Vec3 camera = WorldProjection.cameraPos();
        tag.depth = Math.sqrt(camera.distanceToSqr(x, y, z));
        tag.scale = this.scale.get().floatValue() * (float) Mth.clamp(1.0 - tag.depth * 0.01, 0.5, 1.0);
        tag.x = frame.sx;
        tag.y = frame.sy;
        return true;
    }

    private Tag player(Player player) {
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
        Tag tag = new Tag(Look.name(player), Look.friend(player), parts);
        tag.entity = player;
        tag.above = player.getBbHeight() + 0.5;
        if (this.health.get()) tag.bar = fraction;
        tag.barColor = healthColor;
        if (this.armor.get()) tag.gear = gear(player);
        return tag;
    }

    private static List<ItemStack> gear(Player player) {
        List<ItemStack> gear = new ArrayList<>();
        for (EquipmentSlot slot : GEAR) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!stack.isEmpty()) gear.add(stack);
        }
        return gear;
    }

    private static final class Tag {
        final String text;
        final int color;
        final List<WorldOverlay.Part> parts;
        /** What it is over: an entity, or a place. */
        Entity entity;
        Vec3 at;
        double above;
        float bar = -1.0F;
        int barColor;
        List<ItemStack> gear = List.of();
        /** Where it is in this frame. */
        float x, y, scale;
        double depth;

        Tag(String text, int color, List<WorldOverlay.Part> parts) {
            this.text = text;
            this.color = color;
            this.parts = parts;
        }
    }
}
