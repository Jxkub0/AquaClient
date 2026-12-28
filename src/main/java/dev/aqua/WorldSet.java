/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import dev.aqua.mixin.CampfireAccessor;
import dev.aqua.mixin.FurnaceAccessor;
import dev.aqua.mixin.SpawnerRangeAccessor;
import dev.aqua.n55.Weather;
import dev.aqua.n55.WorldProjection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import meteordevelopment.meteorclient.events.entity.EntityAddedEvent;
import meteordevelopment.meteorclient.events.entity.player.InteractBlockEvent;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.misc.AutoReconnect;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector4f;

/** The twenty survival and world mods of 1.2.5. */
final class WorldSet {
    private static final net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();

    private WorldSet() {}

    /** What a server never tells is known in a world of your own. Asks there, on its own thread. */
    static boolean ask(Consumer<ServerLevel> question) {
        var server = mc.getSingleplayerServer();
        if (server == null || mc.level == null) return false;
        var where = mc.level.dimension();
        server.execute(() -> {
            ServerLevel level = server.getLevel(where);
            if (level != null) question.accept(level);
        });
        return true;
    }

    static BlockPos aimed() { return mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK ? hit.getBlockPos() : null; }
    static Entity aimedAt() { return mc.hitResult instanceof EntityHitResult hit ? hit.getEntity() : null; }

    static String place(BlockPos at) { return at.getX() + ", " + at.getY() + ", " + at.getZ(); }

    /** All loaded block entities this many chunks around you. */
    static void blockEntities(int chunks, Consumer<BlockEntity> each) {
        int cx = mc.player.chunkPosition().x(), cz = mc.player.chunkPosition().z();
        for (int x = -chunks; x <= chunks; x++)
            for (int z = -chunks; z <= chunks; z++) {
                LevelChunk chunk = mc.level.getChunkSource().getChunkNow(cx + x, cz + z);
                if (chunk != null) for (BlockEntity e : chunk.getBlockEntities().values()) each.accept(e);
            }
    }

    static List<Visual> all() {
        return List.of(new BuildLimit(), new ChunkGrid(), new SlimeChunks(), new LightNumbers(), new NearbyCounter(), new CropProgress(), new ReconnectCountdown(),
            new Pill("nether-converter", "Portal", 4, "Where you would be in the Nether, or in the Overworld, side by side with where you are.") {
                private final Setting<Boolean> own = flag("your-position", "Show where you are, too.", true);

                @Override String now() {
                    if (Config.data.safeStream) return HudSet.HIDDEN;
                    BlockPos at = mc.player.blockPosition();
                    boolean nether = mc.level.dimension() == Level.NETHER;
                    if (!nether && mc.level.dimension() != Level.OVERWORLD) return "none here";
                    int x = nether ? at.getX() * 8 : Math.floorDiv(at.getX(), 8), z = nether ? at.getZ() * 8 : Math.floorDiv(at.getZ(), 8);
                    return (own.get() ? (nether ? "Nether " : "Overworld ") + at.getX() + ", " + at.getZ() + " → " : "") + (nether ? "Overworld " : "Nether ") + x + ", " + z;
                }
            },
            new WeatherForecast(), new BedDistance(), new BeaconRange(), new SpawnerRange(), new VillagerBadge(), new HorseStats(), new BeehiveInfo(), new BreedingTimer(),
            new SmeltTimer(), new OxygenBar(), new ToolBreakWarning(),
            new Chip("target-distance", 1, "How far it is to the block or entity you look at, to the hundredth.", 0.5f, 0.53f) {
                private final Setting<Boolean> named = flag("name", "Add what it is.", true);
                private final Setting<Integer> far = count("range", "How far to look, in blocks.", 48, 6, 128);

                @Override void look() {
                    Vec3 eye = mc.player.getEyePosition();
                    Entity on = aimedAt();
                    HitResult hit = on != null ? mc.hitResult : mc.player.pick(far.get(), 1, false);
                    if (hit == null || hit.getType() == HitResult.Type.MISS) return;
                    double way = on != null ? Math.sqrt(on.getBoundingBox().distanceToSqr(eye)) : hit.getLocation().distanceTo(eye);
                    text = String.format(Locale.ROOT, "%.2f m", way);
                    // Names of players are private while streaming.
                    if (named.get()) text += " • " + (on != null ? (Config.data.safeStream || !on.hasCustomName() && !(on instanceof net.minecraft.world.entity.player.Player)
                        ? on.getType().getDescription() : on.getName()).getString() : mc.level.getBlockState(((BlockHitResult) hit).getBlockPos()).getBlock().getName().getString());
                    if (way <= (on != null ? mc.player.entityInteractionRange() : mc.player.blockInteractionRange())) tint = Theme.CHECK;
                }
                @Override String sample() { return "4.31 m • Stone"; }
            });
    }
}

/** A tint where building ends, and how far it is until there. */
final class BuildLimit extends Chip {
    private final Setting<Integer> near = count("tint-within", "Show the tint this many blocks below the limit.", 24, 2, 96);
    private final Setting<SettingColor> color = color("color", "Color of the tint.", new SettingColor(255, 130, 150));
    private final Setting<Boolean> pill = flag("pill", "The distance on the HUD.", true);
    private final Color line = new Color(), side = new Color();

    BuildLimit() { super("build-limit", 5, "A soft tint in the air where building ends, and how many blocks are left until there."); }

    @Override void look() {
        if (!pill.get()) return;
        int left = mc.level.getMaxY() - mc.player.getBlockY();
        text = left >= 0 ? left + " to the ceiling" : -left + " above the ceiling";
        tint = left < 0 ? Theme.WARN : left <= near.get() ? Theme.AMBER : 0;
        bar = Math.clamp(1 - (float) left / mc.level.getHeight(), 0, 1);
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.player == null || hidden() || Shots.hiding()) return;
        double top = mc.level.getMaxY() + 1, away = Math.abs(top - mc.player.getEyeY());
        if (away > near.get()) return;
        double strong = 1 - away / near.get(), x = Math.floor(mc.player.getX()), z = Math.floor(mc.player.getZ());
        for (int ring = 0; ring < 5; ring++) {
            side.set(color.get()).a((int) (34 * strong * (1 - ring / 5.0)));
            double r = 3 + ring * 3;
            event.depthRenderer.quadHorizontal(x - r, top, z - r, x + r + 1, z + r + 1, side);
        }
        line.set(color.get()).a((int) (90 * strong));
        for (int i = -8; i <= 9; i++) {
            event.depthRenderer.line(x + i, top, z - 8, x + i, top, z + 9, line);
            event.depthRenderer.line(x - 8, top, z + i, x + 9, top, z + i, line);
        }
    }
}

/** Panes of glass on the borders of the chunks around you. Two dozen of them, whatever the view distance. */
final class ChunkGrid extends Tweak {
    private final Setting<SettingColor> color = color("color", "Color of the panes.", CYAN);
    private final Setting<Double> fill = number("fill", "How strong the panes are tinted.", 0.12, 0, 0.6);
    private final Setting<Integer> around = count("chunks", "How many chunks around yours.", 1, 0, 3);
    private final Setting<Integer> high = count("height", "How far up and down from you, in blocks.", 20, 4, 96);
    private final Color line = new Color(), side = new Color(), none = new Color(0, 0, 0, 0);

    ChunkGrid() { super(Visuals.Group.WORLD, "chunk-grid", "The borders of the chunks around you as translucent panes."); }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.player == null || hidden() || Shots.hiding()) return;
        int x = mc.player.chunkPosition().getMinBlockX(), z = mc.player.chunkPosition().getMinBlockZ(), n = around.get();
        double low = mc.player.getY() - high.get(), middle = mc.player.getY(), top = mc.player.getY() + high.get(), from = -16 * n, to = 16 * n + 16;
        line.set(color.get()).a(150);
        for (int i = -n; i <= n + 1; i++) {
            // Your own chunk shows best.
            boolean own = i == 0 || i == 1;
            side.set(color.get()).a((int) (fill.get() * (own ? 255 : 110)));
            pane(event, x + i * 16, z + from, x + i * 16, z + to, low, middle, top);
            pane(event, x + from, z + i * 16, x + to, z + i * 16, low, middle, top);
            for (int j = -n; j <= n + 1; j++) event.depthRenderer.line(x + i * 16, low, z + j * 16, x + i * 16, top, z + j * 16, line);
        }
    }

    /** Fades out up and down. */
    private void pane(Render3DEvent event, double x1, double z1, double x2, double z2, double low, double middle, double top) {
        event.depthRenderer.quad(x1, low, z1, x1, middle, z1, x2, middle, z2, x2, low, z2, none, side, side, none);
        event.depthRenderer.quad(x1, middle, z1, x1, top, z1, x2, top, z2, x2, middle, z2, side, none, none, side);
    }
}

/** Which chunks slimes come up in follows from the seed. Servers keep theirs to themselves, so it has to be typed in there. */
final class SlimeChunks extends Chip {
    private final Setting<String> seed = text("seed", "The seed of the server's world, if you know it. Worlds of your own need none.", "");
    private final Setting<Boolean> outline = flag("outline", "Outline slime chunks around you.", true);
    private final Setting<Integer> around = count("chunks", "How far around you to outline them, in chunks.", 3, 1, 8);
    private final Setting<SettingColor> color = color("color", "Color of the outlines.", new SettingColor(130, 230, 130));
    private final Color side = new Color(), line = new Color();
    private boolean[] slime = {};
    private int cx, cz, n;
    private volatile Long own;

    SlimeChunks() {
        super("slime-chunks", 10, "Tells whether slimes can come up in this chunk. Works out of the seed.");
        standing = Items.SLIME_BALL;
    }

    @Override public void onActivate() { own = null; }

    static boolean slimy(int x, int z, long seed) { return WorldgenRandom.seedSlimeChunk(x, z, seed, 987234911L).nextInt(10) == 0; }

    private Long seed() {
        if (mc.getSingleplayerServer() != null) {
            if (own == null) WorldSet.ask(level -> own = level.getSeed());
            return own;
        }
        own = null;
        String typed = seed.get().strip();
        if (typed.isEmpty()) return null;
        try {
            return Long.parseLong(typed);
        } catch (NumberFormatException e) {
            // Words count as well, the way the game reads them.
            return (long) typed.hashCode();
        }
    }

    @Override void look() {
        slime = new boolean[0];
        if (mc.level.dimension() != Level.OVERWORLD) return;
        Long s = seed();
        if (s == null) {
            text = "Slimes: no seed";
            tint = Theme.dim();
            return;
        }
        cx = mc.player.chunkPosition().x();
        cz = mc.player.chunkPosition().z();
        boolean here = slimy(cx, cz, s);
        text = here ? mc.player.getY() < 40 ? "Slime chunk" : "Slime chunk below 40" : "No slime chunk";
        tint = here ? 0xFF9BE59B : 0;
        if (!outline.get()) return;
        n = around.get();
        boolean[] all = new boolean[(2 * n + 1) * (2 * n + 1)];
        for (int i = 0; i < all.length; i++) all[i] = slimy(cx - n + i % (2 * n + 1), cz - n + i / (2 * n + 1), s);
        slime = all;
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        boolean[] all = slime;
        // The places of slime chunks tell the seed.
        if (all.length == 0 || mc.player == null || hidden() || Shots.hiding() || Config.data.safeStream) return;
        side.set(color.get()).a(34);
        line.set(color.get()).a(170);
        double y = Math.floor(mc.player.getY()) + 0.03;
        for (int i = 0; i < all.length; i++) {
            if (!all[i]) continue;
            double x = (cx - n + i % (2 * n + 1)) * 16, z = (cz - n + i / (2 * n + 1)) * 16;
            event.depthRenderer.sideHorizontal(x + 0.1, y, z + 0.1, x + 15.9, z + 15.9, side, line, ShapeMode.Both);
        }
    }
}

/** Numbers on the ground. Looked up twice a second, only close by, and only where you can see them. */
final class LightNumbers extends ScreenMod {
    private static final int MOST = 160;
    private static final String[] SAY = {"0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11", "12", "13", "14", "15"};
    private final Setting<Integer> far = count("range", "How far around you, in blocks.", 8, 3, 14);
    private final Setting<Boolean> dark = flag("only-dark", "Only where monsters can spawn.", false);
    private final Setting<Boolean> sky = flag("sky-light", "Count the light of the sky, too.", false);
    private final double[] xs = new double[MOST], ys = new double[MOST], zs = new double[MOST];
    private final byte[] light = new byte[MOST];
    private final BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
    private final Vector4f clip = new Vector4f();
    private int n;

    LightNumbers() { super(Visuals.Group.WORLD, "light-numbers", "The light on the ground around you in numbers. Red is where monsters can spawn."); }

    @Override public void onDeactivate() {
        super.onDeactivate();
        n = 0;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (HudOverlay.stamp() % 10 != 0) return;
        int found = 0;
        if (mc.player != null && mc.level != null && !hidden()) {
            BlockPos me = mc.player.blockPosition();
            int r = far.get();
            Vec3 eye = mc.player.getEyePosition();
            for (int d = 0; d <= r && found < MOST; d++)
                for (int x = -d; x <= d && found < MOST; x++)
                    for (int z = -d; z <= d && found < MOST; z++) {
                        // Ring by ring, so that the nearest come first.
                        if (Math.max(Math.abs(x), Math.abs(z)) != d || x * x + z * z > r * r) continue;
                        for (int y = 3; y >= -4 && found < MOST; y--) {
                            at.set(me.getX() + x, me.getY() + y, me.getZ() + z);
                            BlockState here = mc.level.getBlockState(at);
                            if (!here.getCollisionShape(mc.level, at).isEmpty() || !here.getFluidState().isEmpty()) continue;
                            int block = mc.level.getBrightness(LightLayer.BLOCK, at), shown = sky.get() ? Math.max(block, mc.level.getBrightness(LightLayer.SKY, at)) : block;
                            if (dark.get() && block > 0) continue;
                            at.move(Direction.DOWN);
                            if (!mc.level.getBlockState(at).isFaceSturdy(mc.level, at, Direction.UP)) continue;
                            Vec3 spot = new Vec3(at.getX() + 0.5, at.getY() + 1.12, at.getZ() + 0.5);
                            if (mc.level.clip(new ClipContext(eye, spot, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player)).getType() != HitResult.Type.MISS) continue;
                            xs[found] = spot.x;
                            ys[found] = spot.y;
                            zs[found] = spot.z;
                            light[found++] = (byte) (block == 0 ? -1 - shown : shown);
                        }
                    }
        }
        n = found;
    }

    @Override void paint(Glass p, float w, float h) {
        if (n == 0) return;
        WorldProjection.capture(mc.gameRenderer.gameRenderState().levelRenderState.cameraRenderState);
        for (int i = 0; i < n; i++) {
            WorldProjection.toClip(xs[i], ys[i], zs[i], clip);
            if (clip.w < 0.4f || Math.abs(clip.x) > clip.w || Math.abs(clip.y) > clip.w) continue;
            float x = (clip.x / clip.w + 1) / 2 * w, y = (1 - clip.y / clip.w) / 2 * h, px = Math.clamp(90 / clip.w, 7, 22);
            boolean spawns = light[i] < 0;
            String says = SAY[spawns ? -1 - light[i] : light[i]];
            HudOverlay.text(p, says, x - p.textWidth(says, px) / 2, y, px, Theme.alpha(spawns ? Theme.WARN : light[i] < 8 ? Theme.AMBER : 0xFFA6ECB0, Math.clamp(1.3f - clip.w / 16, 0.35f, 1)));
        }
    }
}

/** Counts what is in plain sight for the game: loaded containers, or blocks that touch the air. Never what is buried. */
final class NearbyCounter extends Chip {
    enum What { Containers, Blocks }

    private final Setting<What> what = choice("count", "Containers around you, or one kind of block.", What.Containers);
    private final Setting<String> block = text("block", "For blocks: which one, or part of its name. Only those that touch the air count.", "ore");
    private final Setting<Integer> far = count("range", "How far around you, in blocks.", 10, 3, 16);
    private final Finds blocks = new Finds();

    NearbyCounter() { super("nearby-counter", 20, "Counts the containers around you, or the blocks of one kind that lie open."); }

    @Override public void onDeactivate() { blocks.clear(); }

    @Override void look() {
        int r = far.get();
        if (what.get() == What.Containers) {
            int[] n = {0};
            Vec3 me = mc.player.position();
            WorldSet.blockEntities(r / 16 + 1, e -> {
                BlockPos at = e.getBlockPos();
                if (e instanceof net.minecraft.world.Container && Math.abs(at.getX() + 0.5 - me.x) <= r && Math.abs(at.getY() + 0.5 - me.y) <= r && Math.abs(at.getZ() + 0.5 - me.z) <= r) n[0]++;
            });
            show(Items.CHEST);
            text = n[0] + (n[0] == 1 ? " container" : " containers");
            return;
        }
        String part = block.get().strip().toLowerCase(Locale.ROOT).replace(' ', '_').replace("minecraft:", "");
        if (part.isEmpty()) return;
        // The name of a block is only asked for once in a scan.
        Map<Block, Boolean> known = new HashMap<>();
        BlockPos.MutableBlockPos beside = new BlockPos.MutableBlockPos();
        Block[] first = {null};
        blocks.look(mc, r, r, 4096, (state, at) -> {
            if (!known.computeIfAbsent(state.getBlock(), b -> matches(BuiltInRegistries.BLOCK.getKey(b).getPath(), part))) return false;
            for (Direction d : Direction.values())
                if (!mc.level.getBlockState(beside.setWithOffset(at, d)).isSolidRender()) {
                    if (first[0] == null) first[0] = state.getBlock();
                    return true;
                }
            return false;
        });
        show(first[0] == null || first[0].asItem() == Items.AIR ? Items.STONE : first[0].asItem());
        text = blocks.list().size() + " × " + part.replace('_', ' ');
        blocks.clear();
    }

    /** "ore" is iron_ore, and not "forest". */
    private static boolean matches(String name, String part) {
        int at = ("_" + name + "_").indexOf("_" + part + "_");
        return at >= 0 || part.length() > 3 && name.contains(part);
    }
}

/** Over the crop you look at. */
final class CropProgress extends ScreenMod {
    private final Setting<Boolean> pane = flag("bar", "A small bar below the number.", true);
    private final Vector4f clip = new Vector4f();
    private BlockPos at;
    private float grown, shown;
    private String says = "";

    CropProgress() { super(Visuals.Group.WORLD, "crop-progress", "How ripe the crop you look at is, in percent right above it."); }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        BlockPos on = mc.level == null || mc.player == null ? null : WorldSet.aimed();
        float ripe = on == null ? -1 : ripe(mc.level.getBlockState(on));
        // Farmland below a crop counts for the crop.
        if (ripe < 0 && on != null && mc.level.getBlockState(on).is(Blocks.FARMLAND)) ripe = ripe(mc.level.getBlockState(on = on.above()));
        at = ripe < 0 ? null : on;
        if (at == null || ripe == grown && !says.isEmpty()) return;
        grown = ripe;
        says = ripe >= 1 ? "Ripe" : Math.round(ripe * 100) + "%";
    }

    private static float ripe(BlockState state) {
        for (Property<?> property : state.getProperties())
            if (property instanceof IntegerProperty age && age.getName().equals("age")) {
                // Cactus, cane and the like only use it to time their next block.
                if (!state.is(BlockTags.CROPS) && !state.is(Blocks.NETHER_WART) && !state.is(Blocks.COCOA) && !state.is(Blocks.SWEET_BERRY_BUSH)) return -1;
                int most = 0;
                for (int v : age.getPossibleValues()) most = Math.max(most, v);
                return most == 0 ? -1 : (float) state.getValue(age) / most;
            }
        return -1;
    }

    @Override void paint(Glass p, float w, float h) {
        if (at == null) {
            shown = 0;
            return;
        }
        shown = Glass.ease(shown, grown, 16);
        WorldProjection.capture(mc.gameRenderer.gameRenderState().levelRenderState.cameraRenderState);
        WorldProjection.toClip(at.getX() + 0.5, at.getY() + 1.15, at.getZ() + 0.5, clip);
        if (clip.w < 0.1f) return;
        float x = (clip.x / clip.w + 1) / 2 * w, y = (1 - clip.y / clip.w) / 2 * h, px = Math.clamp(70 / clip.w, 11, 18), wide = Math.max(54, p.textWidth(says, px) + 22), high = pane.get() ? px + 18 : px + 10;
        HudVisual.panel(p, x - wide / 2, y - high, wide, high, 9);
        int c = grown >= 1 ? Theme.CHECK : Theme.text();
        HudOverlay.text(p, says, x - p.textWidth(says, px) / 2, y - high + 5 + px / 2, px, c);
        if (pane.get()) Widgets.bar(p, x - wide / 2 + 9, y - 9, wide - 18, 4, shown, grown >= 1 ? Theme.CHECK : 0xFF9BE56B);
    }
}

/** Counts down on the screen that says why you were disconnected, and goes back in. */
final class ReconnectCountdown extends Tweak {
    private static final Glass GLASS = new Glass();
    private final Setting<Integer> wait = count("seconds", "How long to wait.", 10, 3, 120);
    private final Setting<Boolean> back = flag("reconnect", "Join again at the end. Off only counts for Meteor's Auto Reconnect.", true);
    private final Setting<Integer> most = count("attempts", "Give up after this many tries in a row.", 5, 1, 50);
    private Screen on;
    private long since;
    private int tries;

    ReconnectCountdown() {
        super(Visuals.Group.INTERFACE, "reconnect-countdown", "A countdown after you were disconnected, and then back onto the server.");
        // Meteor puts modules to sleep once you have left the world.
        runInMainMenu = true;
    }

    @Override public void onActivate() {
        on = null;
        tries = 0;
        Hooks.reconnect = this;
    }

    @Override public void onDeactivate() { Hooks.reconnect = null; }

    private static AutoReconnect meteor() { return Modules.get().get(AutoReconnect.class); }

    private float seconds() { return meteor().isActive() ? meteor().time.get().floatValue() : wait.get(); }

    private boolean counts() { return meteor().lastServerConnection != null && !mc.isLocalServer() && (meteor().isActive() || back.get() && tries < most.get()); }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.level != null && mc.player != null && mc.player.tickCount > 200) tries = 0;
        if (!(mc.gui.screen() instanceof DisconnectedScreen screen) || !counts()) {
            on = null;
            return;
        }
        if (screen != on) {
            on = screen;
            since = System.nanoTime();
        }
        // Meteor's module joins by itself.
        if (meteor().isActive() || (System.nanoTime() - since) / 1e9 < seconds()) return;
        on = null;
        tries++;
        var last = meteor().lastServerConnection;
        ConnectScreen.startConnecting(new net.minecraft.client.gui.screens.TitleScreen(), mc, last.left(), last.right(), false, null);
    }

    void draw(GuiGraphicsExtractor g, Screen screen) {
        if (screen != on || Panic.hidden()) return;
        float all = seconds(), left = Math.max(0, all - (System.nanoTime() - since) / 1e9f), scale = Math.min(g.guiWidth() / 1288f, g.guiHeight() / 724f), w = 300, h = 54;
        GLASS.g = g;
        g.pose().pushMatrix();
        g.pose().scale(scale, scale);
        float x = (g.guiWidth() / scale - w) / 2, y = g.guiHeight() / scale * 0.12f;
        HudVisual.panel(GLASS, x, y, w, h, 18);
        String says = "Reconnecting in " + (int) Math.ceil(left) + " s";
        GLASS.text(says, x + 20, y + 19, 16, Theme.text());
        String way = meteor().isActive() ? "Auto Reconnect" : "Try " + (tries + 1) + " of " + most.get();
        GLASS.text(way, x + w - 20 - GLASS.textWidth(way, 12), y + 19, 12, Theme.dim());
        Widgets.bar(GLASS, x + 20, y + 36, w - 40, 5, left / all, Theme.accent());
        g.pose().popMatrix();
    }
}

final class WeatherForecast extends Chip {
    private Object world;
    private int was = -1;
    private long since;
    private volatile int left = -1;

    WeatherForecast() { super("weather-forecast", 20, "The weather and how long it has been like that. In worlds of your own, also when it changes."); }

    @Override public void onActivate() { was = -1; }

    @Override void look() {
        // What the server says, whatever Yart's or Meteor's weather shows instead.
        int now = mc.level.isThundering() ? 2 : mc.level.isRaining() ? 1 : 0;
        if (now != was || world != mc.level) {
            // How long it had been so before you came is not known.
            since = was < 0 || world != mc.level ? -1 : System.nanoTime();
            was = now;
            world = mc.level;
        }
        if (!WorldSet.ask(level -> {
            var data = level.getWeatherData();
            left = data.getClearWeatherTime() > 0 ? data.getClearWeatherTime() : data.getRainTime();
        })) left = -1;
        show(now == 2 ? Items.TRIDENT : now == 1 ? Items.WATER_BUCKET : Items.SUNFLOWER);
        text = now == 2 ? "Thunder" : now == 1 ? "Rain" : "Clear";
        if (left > 0) text += " • " + (now == 0 ? "rain" : "clear") + " in " + HudSet.clock(left / 20);
        else if (since > 0) text += " • for " + HudSet.clock((System.nanoTime() - since) / 1_000_000_000L);
        float shown = Weather.rainLevel();
        if (shown >= 0 && shown > 0 != now > 0) text += shown > 0 ? " • shown as rain" : " • shown as clear";
    }
}

/** Remembers where you last slept. The game says that a new spawn point was set, but not where, so the bed you clicked is it. */
final class BedDistance extends Chip {
    private final Setting<String> saved = text("saved-point", "The last spawn point and its world. Filled in when you use a bed or a respawn anchor.", "");
    private String known;
    private String[] parts = {};
    private BlockPos clicked;
    private long at;

    BedDistance() {
        super("bed-distance", 4, "How far it is to your bed, and which way. Without one, to the spawn of the world.");
        standing = Items.BED.pick(net.minecraft.world.item.DyeColor.RED);
    }

    private String world() {
        return mc.getSingleplayerServer() != null ? "own:" + mc.getSingleplayerServer().getWorldData().getLevelName() : mc.getCurrentServer() == null ? "" : mc.getCurrentServer().ip;
    }

    @EventHandler
    private void onInteract(InteractBlockEvent event) {
        BlockState state = mc.level.getBlockState(event.result.getBlockPos());
        if (!(state.getBlock() instanceof BedBlock) && !state.is(Blocks.RESPAWN_ANCHOR)) return;
        clicked = event.result.getBlockPos().immutable();
        at = System.nanoTime();
    }

    /** On the network thread. */
    @EventHandler
    private void onPacket(PacketEvent.Receive event) {
        if (event.packet instanceof ClientboundSystemChatPacket packet && packet.content().getContents() instanceof TranslatableContents words && words.getKey().equals("block.minecraft.set_spawn"))
            mc.execute(() -> {
                if (!isActive() || mc.player == null || mc.level == null) return;
                BlockPos bed = clicked != null && System.nanoTime() - at < 10_000_000_000L ? clicked : mc.player.blockPosition();
                saved.set(world() + "|" + mc.level.dimension().identifier() + "|" + bed.getX() + "|" + bed.getY() + "|" + bed.getZ());
            });
    }

    @Override void look() {
        String now = saved.get();
        if (!now.equals(known)) {
            known = now;
            parts = now.split("\\|");
        }
        BlockPos to = null;
        String where = "", dimension = mc.level.dimension().identifier().toString();
        if (parts.length == 5 && parts[0].equals(world())) {
            try {
                to = new BlockPos(Integer.parseInt(parts[2]), Integer.parseInt(parts[3]), Integer.parseInt(parts[4]));
                where = "Bed";
                if (!parts[1].equals(dimension)) {
                    text = "Bed • other dimension";
                    return;
                }
            } catch (NumberFormatException e) {
                to = null;
            }
        }
        if (to == null) {
            var spawn = mc.level.getRespawnData();
            if (spawn == null || spawn.dimension() != mc.level.dimension()) return;
            to = spawn.pos();
            where = "Spawn";
        }
        Vec3 here = mc.player.position(), goal = Vec3.atBottomCenterOf(to);
        double far = here.distanceTo(goal);
        text = where + (far < 3 ? " • here" : String.format(Locale.ROOT, " • %.0f m %s %s", far, Readouts.arrow(mc.player, goal), HudSet.wind(here, goal.x, goal.z)));
    }

    @Override String sample() { return "Bed • 120 m NE"; }
}

/** Beacons near you that shine, with the box in which they help. How large that is follows from the pyramid below them. */
final class BeaconRange extends Tweak {
    private record Lit(BlockPos at, int range) {}

    private final Setting<SettingColor> color = color("color", "Color of the box.", CYAN);
    private final Setting<Double> fill = number("fill", "How strong its walls are tinted.", 0.08, 0, 0.5);
    private final Setting<Integer> around = count("chunks", "How far to look for beacons, in chunks.", 6, 1, 12);
    private final Setting<Boolean> ground = flag("floor", "Mark the edge at your feet, too.", true);
    private final Color line = new Color(), side = new Color();
    private List<Lit> lit = List.of();

    BeaconRange() { super(Visuals.Group.WORLD, "beacon-range", "Shows how far the beacons near you reach."); }

    @Override public void onDeactivate() { lit = List.of(); }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (HudOverlay.stamp() % 20 != 0) return;
        List<Lit> found = new ArrayList<>();
        if (mc.player != null && mc.level != null) WorldSet.blockEntities(around.get(), e -> {
            if (!(e instanceof BeaconBlockEntity beacon) || beacon.getBeamSections().isEmpty()) return;
            int levels = levels(e.getBlockPos());
            if (levels > 0) found.add(new Lit(e.getBlockPos(), levels * 10 + 10));
        });
        lit = found;
    }

    private int levels(BlockPos beacon) {
        for (int step = 1; step <= 4; step++)
            for (BlockPos at : BlockPos.betweenClosed(beacon.offset(-step, -step, -step), beacon.offset(step, -step, step)))
                if (!mc.level.getBlockState(at).is(BlockTags.BEACON_BASE_BLOCKS)) return step - 1;
        return 4;
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (lit.isEmpty() || mc.player == null || hidden() || Shots.hiding()) return;
        line.set(color.get()).a(200);
        side.set(color.get()).a((int) (fill.get() * 255));
        for (Lit b : lit) {
            double x1 = b.at.getX() - b.range, z1 = b.at.getZ() - b.range, x2 = b.at.getX() + b.range + 1, z2 = b.at.getZ() + b.range + 1, y1 = b.at.getY() - b.range;
            // It reaches up to the sky; as much of that as makes sense is drawn.
            double y2 = Math.min(b.at.getY() + b.range + 1 + mc.level.getHeight(), Math.max(b.at.getY(), mc.player.getY()) + 60);
            event.depthRenderer.box(x1, y1, z1, x2, y2, z2, side, line, ShapeMode.Both, 0);
            double y = mc.player.getY() + 0.05;
            if (!ground.get() || y < y1) continue;
            event.depthRenderer.line(x1, y, z1, x2, y, z1, line);
            event.depthRenderer.line(x2, y, z1, x2, y, z2, line);
            event.depthRenderer.line(x2, y, z2, x1, y, z2, line);
            event.depthRenderer.line(x1, y, z2, x1, y, z1, line);
        }
    }
}

final class SpawnerRange extends Tweak {
    private static final int STEPS = 48;
    private final Setting<SettingColor> sphere = color("range-color", "Color of the sphere in which you wake it.", VIOLET);
    private final Setting<SettingColor> zone = color("zone-color", "Color of the box in which mobs appear.", new SettingColor(255, 150, 120));
    private final Setting<Integer> stay = count("duration", "Seconds it stays after you look away.", 15, 0, 120);
    private final Color line = new Color(), side = new Color();
    private BlockPos at;
    private long seen;
    private int reach = 16, spread = 4;

    SpawnerRange() { super(Visuals.Group.WORLD, "spawner-range", "Look at a monster spawner to see from where it works and where its mobs appear."); }

    @Override public void onDeactivate() { at = null; }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || mc.level == null) {
            at = null;
            return;
        }
        if (mc.player.pick(20, 1, false) instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK && mc.level.getBlockEntity(hit.getBlockPos()) instanceof SpawnerBlockEntity spawner) {
            at = hit.getBlockPos().immutable();
            seen = HudOverlay.stamp();
            SpawnerRangeAccessor data = (SpawnerRangeAccessor) spawner.getSpawner();
            reach = data.aqua$playerRange();
            spread = data.aqua$spawnRange();
        } else if (at != null && (HudOverlay.stamp() - seen > stay.get() * 20L || !(mc.level.getBlockEntity(at) instanceof SpawnerBlockEntity))) at = null;
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (at == null || hidden() || Shots.hiding()) return;
        double x = at.getX() + 0.5, y = at.getY() + 0.5, z = at.getZ() + 0.5;
        line.set(sphere.get()).a(150);
        for (int k = 0; k < 4; k++) {
            double a = k * Math.PI / 4, up = Math.cos(a), across = Math.sin(a);
            // Four circles through the poles, and three around.
            double lx = 0, ly = 0, lz = 0, px = 0, pz = 0;
            double height = (k - 1) * reach * 0.6, wide = Math.sqrt(reach * reach - height * height);
            for (int i = 0; i <= STEPS; i++) {
                double t = i * Math.PI * 2 / STEPS, c = Math.cos(t), s = Math.sin(t);
                double nx = x + c * up * reach, ny = y + s * reach, nz = z + c * across * reach, qx = x + c * wide, qz = z + s * wide;
                if (i > 0) {
                    event.depthRenderer.line(lx, ly, lz, nx, ny, nz, line);
                    if (k < 3) event.depthRenderer.line(px, y + height, pz, qx, y + height, qz, line);
                }
                lx = nx;
                ly = ny;
                lz = nz;
                px = qx;
                pz = qz;
            }
        }
        line.set(zone.get()).a(220);
        side.set(zone.get()).a(26);
        event.depthRenderer.box(x - spread, at.getY() - 1, z - spread, x + spread, at.getY() + 2, z + spread, side, line, ShapeMode.Both, 0);
    }
}

final class VillagerBadge extends Chip {
    private static final String[] TIERS = {"", "Novice", "Apprentice", "Journeyman", "Expert", "Master"};
    private static final int[] METALS = {0, 0xFFC8C8C8, 0xFFE6E6F0, 0xFFFFD970, 0xFF8FF0B0, 0xFF8FE8FF};
    private static final Map<String, net.minecraft.world.item.Item> BLOCKS = Map.ofEntries(Map.entry("armorer", Items.BLAST_FURNACE), Map.entry("butcher", Items.SMOKER),
        Map.entry("cartographer", Items.CARTOGRAPHY_TABLE), Map.entry("cleric", Items.BREWING_STAND), Map.entry("farmer", Items.COMPOSTER), Map.entry("fisherman", Items.BARREL),
        Map.entry("fletcher", Items.FLETCHING_TABLE), Map.entry("leatherworker", Items.CAULDRON), Map.entry("librarian", Items.LECTERN), Map.entry("mason", Items.STONECUTTER),
        Map.entry("shepherd", Items.LOOM), Map.entry("toolsmith", Items.SMITHING_TABLE), Map.entry("weaponsmith", Items.GRINDSTONE));
    private final Setting<Boolean> hours = flag("restock", "Say whether villagers can restock at this time of day.", true);
    private String had = "";

    VillagerBadge() { super("villager-badge", 4, "The profession and rank of the villager you look at, and whether it restocks now.", 0.5f, 0.14f); }

    @Override void look() {
        if (!(WorldSet.aimedAt() instanceof Villager villager)) return;
        var data = villager.getVillagerData();
        Holder<VillagerProfession> job = data.profession();
        String path = job.unwrapKey().map(k -> k.identifier().getPath()).orElse("");
        if (!path.equals(had)) {
            had = path;
            icon = new ItemStack(BLOCKS.getOrDefault(path, Items.EMERALD));
        }
        int level = Math.clamp(data.level(), 1, 5);
        boolean works = BLOCKS.containsKey(path);
        text = villager.isBaby() ? "Child" : job.value().name().getString() + (works ? " • " + TIERS[level] + " " + level + "/5" : "");
        if (works && !villager.isBaby()) {
            tint = METALS[level];
            if (hours.get()) {
                // They restock at their block while they are at work.
                long of = Math.floorMod(mc.level.getOverworldClockTime(), 24000L);
                text += of >= 2000 && of < 9000 ? " • restocks now" : " • restocks in " + HudSet.clock((Math.floorMod(2000 - of, 24000L)) / 20);
            }
        }
    }

    @Override String sample() { return "Librarian • Expert 4/5"; }
}

final class HorseStats extends Chip {
    HorseStats() {
        super("horse-stats", 5, "Speed, jump height and health of the horse, donkey or mule you ride or look at.", 0.5f, 0.19f);
        standing = Items.SADDLE;
    }

    private static double value(LivingEntity of, Holder<Attribute> what) { return of.getAttributes().hasAttribute(what) ? of.getAttributeValue(what) : 0; }

    @Override void look() {
        Entity on = mc.player.getVehicle() instanceof AbstractHorse ridden ? ridden : WorldSet.aimedAt();
        if (!(on instanceof AbstractHorse horse)) return;
        double speed = value(horse, Attributes.MOVEMENT_SPEED) * 42.157787584, jump = value(horse, Attributes.JUMP_STRENGTH);
        // The way up adds up tick by tick: gravity takes 0.08, the air two percent.
        double height = 0;
        for (double v = jump; v > 0; v = (v - 0.08) * 0.98) height += v;
        text = String.format(Locale.ROOT, "%.1f b/s • jumps %.1f • %.1f / %.1f ♥", speed, height, horse.getHealth() / 2, horse.getMaxHealth() / 2);
        // The best a horse can be born with.
        bar = (float) Math.min(1, speed / 14.23);
    }

    @Override String sample() { return "9.8 b/s • jumps 3.1 • 12.0 ♥"; }
}

final class BeehiveInfo extends Chip {
    private volatile int bees = -1;
    private BlockPos asked;

    BeehiveInfo() {
        super("beehive-info", 5, "How much honey the hive or nest you look at holds, and how many bees. Servers do not send the bees.", 0.5f, 0.24f);
        standing = Items.HONEY_BOTTLE;
    }

    @Override void look() {
        BlockPos at = WorldSet.aimed();
        BlockState state = at == null ? null : mc.level.getBlockState(at);
        if (state == null || !(state.getBlock() instanceof BeehiveBlock)) {
            asked = null;
            return;
        }
        if (!at.equals(asked)) bees = -1;
        asked = at;
        WorldSet.ask(level -> { if (level.isLoaded(at) && level.getBlockEntity(at) instanceof BeehiveBlockEntity hive) bees = hive.getOccupantCount(); });
        int honey = state.getValue(BeehiveBlock.HONEY_LEVEL);
        text = (honey >= 5 ? "Honey ready" : "Honey " + honey + " / 5") + (bees >= 0 ? " • " + bees + (bees == 1 ? " bee" : " bees") : "");
        bar = honey / 5f;
        barColor = 0xFFFFC04D;
        tint = honey >= 5 ? 0xFFFFD77A : 0;
    }

    @Override String sample() { return "Honey 3 / 5 • 2 bees"; }
}

/** In a world of your own the age is known. A server only sends whether an animal is a baby, so there it counts from what you saw. */
final class BreedingTimer extends Chip {
    private static final int REST = 6000, GROW = 24000;
    /** When it can breed again, or is grown up, in ticks of the HUD. */
    private final Map<UUID, Long> until = new HashMap<>();
    private final Map<UUID, Long> love = new HashMap<>();
    private volatile int age;
    private volatile UUID aged;

    BreedingTimer() {
        super("breeding-timer", 4, "When the animal you look at can breed again, or its baby is grown. On servers, counted from what you saw.", 0.5f, 0.24f);
        standing = Items.WHEAT;
    }

    @Override public void onDeactivate() {
        until.clear();
        love.clear();
    }

    /** On the network thread. */
    @EventHandler
    private void onPacket(PacketEvent.Receive event) {
        if (event.packet instanceof ClientboundEntityEventPacket packet && packet.getEventId() == EntityEvent.IN_LOVE_HEARTS) mc.execute(() -> {
            if (isActive() && mc.level != null && packet.getEntity(mc.level) instanceof Animal animal) love.put(animal.getUUID(), HudOverlay.stamp());
        });
    }

    @EventHandler
    private void onAdded(EntityAddedEvent event) {
        // Whether it is a baby comes a moment later.
        if (event.entity instanceof AgeableMob mob) mc.execute(() -> mc.execute(() -> { if (isActive()) born(mob); }));
    }

    private void born(AgeableMob baby) {
        long now = HudOverlay.stamp();
        love.values().removeIf(at -> now - at > 700);
        until.values().removeIf(at -> at < now);
        if (love.isEmpty() || !baby.isBaby() || mc.level == null) return;
        int parents = 0;
        for (Entity e : mc.level.entitiesForRendering())
            if (e instanceof Animal parent && parent.getType() == baby.getType() && love.containsKey(parent.getUUID()) && parent.distanceToSqr(baby) < 9 && parents++ < 2) {
                love.remove(parent.getUUID());
                until.put(parent.getUUID(), now + REST);
            }
        if (parents > 0) until.put(baby.getUUID(), now + GROW);
    }

    @Override void look() {
        if (!(WorldSet.aimedAt() instanceof AgeableMob mob)) return;
        UUID id = mob.getUUID();
        boolean baby = mob.isBaby(), own = WorldSet.ask(level -> {
            if (level.getEntity(id) instanceof AgeableMob real) {
                age = real.getAge();
                aged = id;
            }
        });
        long left = own ? id.equals(aged) ? Math.abs(age) : 0 : until.getOrDefault(id, 0L) - HudOverlay.stamp();
        Long loves = love.get(id);
        if (left > 0) {
            text = (baby ? "Grown in " : "Breeds again in ") + (own ? "" : "~") + HudSet.clock(left / 20);
            bar = 1 - Math.min(1, (float) left / (baby ? GROW : REST));
        } else if (baby) text = "Baby";
        else if (loves != null && HudOverlay.stamp() - loves < 600) {
            text = "In love";
            tint = 0xFFFF9DB8;
        } else if (mob instanceof Animal && (own || until.containsKey(id))) {
            text = "Can breed";
            tint = Theme.CHECK;
        }
    }

    @Override String sample() { return "Breeds again in 3:20"; }
}

/** Your own worlds tell exactly. On a server a furnace only shows its progress while it is open, and from there on it is counted. */
final class SmeltTimer extends Chip {
    private record Seen(float progress, int pieces, int each, long at) {}
    private record Fire(long since, int most) {}

    private final Map<BlockPos, Seen> furnaces = new HashMap<>();
    private final Map<BlockPos, Fire> fires = new HashMap<>();
    private BlockPos opened;
    private volatile int done, whole, lit;
    private volatile BlockPos answered;

    SmeltTimer() { super("smelt-timer", 4, "How long the furnace or campfire you look at still needs. On servers a furnace has to be opened once.", 0.5f, 0.29f); }

    @Override public void onDeactivate() {
        furnaces.clear();
        fires.clear();
        opened = answered = null;
    }

    @EventHandler
    private void onInteract(InteractBlockEvent event) { opened = event.result.getBlockPos().immutable(); }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || opened == null || !(mc.player.containerMenu instanceof AbstractFurnaceMenu menu) || HudOverlay.stamp() % 5 != 0) return;
        if (furnaces.size() > 200) furnaces.clear();
        int each = mc.level.getBlockState(opened).is(Blocks.FURNACE) ? 200 : 100, pieces = menu.getSlot(0).getItem().getCount();
        if (pieces > 0 && menu.isLit()) furnaces.put(opened, new Seen(menu.getBurnProgress(), pieces, each, HudOverlay.stamp()));
        else furnaces.remove(opened);
    }

    @Override void look() {
        BlockPos at = WorldSet.aimed();
        BlockEntity there = at == null ? null : mc.level.getBlockEntity(at);
        if (there instanceof CampfireBlockEntity fire) campfire(at, fire);
        else if (there instanceof AbstractFurnaceBlockEntity) furnace(at);
    }

    private void furnace(BlockPos at) {
        icon = picture(mc.level.getBlockState(at));
        boolean own = WorldSet.ask(level -> {
            if (!level.isLoaded(at) || !(level.getBlockEntity(at) instanceof AbstractFurnaceBlockEntity real)) return;
            FurnaceAccessor data = (FurnaceAccessor) real;
            boolean any = !real.getItem(0).isEmpty();
            done = any ? data.aqua$cooked() : 0;
            whole = any ? data.aqua$whole() + (real.getItem(0).getCount() - 1) * data.aqua$whole() : 0;
            lit = data.aqua$lit();
            answered = at;
        });
        if (own) {
            if (!at.equals(answered)) return;
            if (whole == 0 || lit == 0) text = whole == 0 ? "Empty" : "No fuel";
            else says(whole - done, whole, "");
            return;
        }
        Seen seen = furnaces.get(at);
        if (seen == null) return;
        float all = seen.pieces * seen.each, left = all - seen.progress * seen.each - (HudOverlay.stamp() - seen.at);
        says((int) left, (int) all, "~");
    }

    private void says(int left, int all, String about) {
        if (left <= 0) {
            text = "Done";
            tint = Theme.CHECK;
            return;
        }
        text = "Done in " + about + HudSet.clock((left + 19) / 20);
        bar = Math.clamp(1 - (float) left / Math.max(1, all), 0, 1);
        barColor = 0xFFFFA65C;
    }

    private static ItemStack picture(BlockState state) { return new ItemStack(state.getBlock()); }

    private void campfire(BlockPos at, CampfireBlockEntity fire) {
        icon = picture(mc.level.getBlockState(at));
        int pieces = 0;
        for (ItemStack s : fire.getItems()) if (!s.isEmpty()) pieces++;
        if (pieces == 0) {
            fires.remove(at);
            return;
        }
        boolean own = WorldSet.ask(level -> {
            if (!level.isLoaded(at) || !(level.getBlockEntity(at) instanceof CampfireBlockEntity real)) return;
            CampfireAccessor data = (CampfireAccessor) real;
            int most = 0, of = 1;
            for (int i = 0; i < real.getItems().size(); i++)
                if (!real.getItems().get(i).isEmpty() && data.aqua$needs()[i] - data.aqua$cooked()[i] > most) {
                    most = data.aqua$needs()[i] - data.aqua$cooked()[i];
                    of = data.aqua$needs()[i];
                }
            done = of - most;
            whole = of;
            answered = at;
        });
        if (own) {
            if (at.equals(answered)) says(whole - done, whole, "");
            return;
        }
        // Counts from when the last piece was laid on.
        Fire known = fires.get(at);
        if (known == null || pieces > known.most) fires.put(at, known = new Fire(HudOverlay.stamp(), pieces));
        says((int) (600 - (HudOverlay.stamp() - known.since)), 600, "~");
    }

    @Override String sample() { return "Done in 0:42"; }
}

final class OxygenBar extends Chip {
    private final Setting<Integer> warn = count("warn-below", "Pulses below this many percent of air.", 30, 5, 90);
    private float full = 1;

    OxygenBar() { super("oxygen-bar", 1, "Your air while you are under water, with a soft pulse when it runs low.", 0.5f, 0.72f); }

    @Override void look() {
        int most = mc.player.getMaxAirSupply(), air = Math.max(0, mc.player.getAirSupply());
        full = most <= 0 ? 1 : (float) air / most;
        if (full >= 1 && !mc.player.isUnderWater()) return;
        text = String.format(Locale.ROOT, "%.0f s • %d%%", air / 20f, Math.round(full * 100));
        bar = full;
        boolean low = full * 100 < warn.get();
        tint = low ? Theme.WARN : 0;
        barColor = low ? Theme.WARN : 0xFF7FD4FF;
    }

    @Override boolean pictured() { return true; }

    @Override void picture(Glass p, float x, float cy) {
        p.ring(x + 5.5f, cy + 1, 5.5f, 1.2f, 0xFFBDEBFF);
        p.box(x + 3, cy - 2.5f, 2.4f, 2.4f, 1.2f, 0xE0FFFFFF, 0);
        p.ring(x + 12, cy - 4, 2.4f, 1, 0xFFBDEBFF);
    }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        if (!text.isEmpty() && full * 100 < warn.get())
            p.glow(x, y, w, h, h / 2, Theme.alpha(0xFFFF6A7A, Glass.still() ? 0.5f : 0.45f + 0.35f * (float) Math.sin(System.nanoTime() / 1.6e8)), 5);
        super.draw(p, x, y, w, h);
    }

    @Override String sample() { return "9 s • 60%"; }
}

/** A banner instead of a small note, and it stays until you put the tool away. */
final class ToolBreakWarning extends HudVisual {
    private final Setting<Integer> below = count("below-percent", "From how many percent down.", 10, 1, 50);
    private final Setting<Boolean> sound = flag("sound", "With a quiet sound when it starts.", true);
    private final Setting<Boolean> wear = flag("armor", "Watch what you wear, too.", false);
    private ItemStack worn = ItemStack.EMPTY;
    private String name = "", left = "";
    private float shown;
    private long before;

    ToolBreakWarning() {
        super("tool-break-warning", "A banner when the tool in your hand is about to break.");
        home(0.5f, 0.2f);
    }

    @Override public void onDeactivate() { worn = ItemStack.EMPTY; }

    private ItemStack weak() {
        ItemStack held = mc.player.getMainHandItem();
        if (low(held)) return held;
        if (wear.get()) for (var slot : net.minecraft.world.entity.EquipmentSlot.VALUES) if (slot.isArmor() && low(mc.player.getItemBySlot(slot))) return mc.player.getItemBySlot(slot);
        return ItemStack.EMPTY;
    }

    private boolean low(ItemStack s) { return s.isDamageableItem() && s.getDamageValue() > 0 && Readouts.left(s) * 100 < below.get(); }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || HudOverlay.stamp() % 4 != 0) return;
        ItemStack now = mc.player.isDeadOrDying() ? ItemStack.EMPTY : weak();
        if (worn.isEmpty() && !now.isEmpty() && sound.get() && !hidden())
            mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), 0.8f, 0.45f));
        worn = now;
        if (now.isEmpty()) return;
        name = now.getHoverName().getString() + " is about to break";
        left = now.getMaxDamage() - now.getDamageValue() + " of " + now.getMaxDamage() + " left";
    }

    @Override float width(Glass p, boolean preview) { return worn.isEmpty() ? 250 : Math.max(180, Math.max(p.textWidth(name, 15), p.textWidth(left, 12)) + 66); }
    @Override float height(boolean preview) { return preview || !worn.isEmpty() ? 46 : 0; }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        long now = System.nanoTime();
        float ms = (now - before) / 1e6f, all = p.alpha;
        before = now;
        // Slides in when it was not there a moment ago.
        shown = ms > 300 ? 0 : Glass.ease(shown, 1, ms);
        p.alpha *= shown;
        float beat = Glass.still() ? 0.6f : 0.55f + 0.25f * (float) Math.sin(now / 2.6e8);
        p.glow(x, y, w, h, 14, Theme.alpha(0xFFFF8A6A, beat), 4);
        panel(p, x, y, w, h, 14);
        if (worn.isEmpty()) HudOverlay.text(p, "Tool break warning", x + 16, y + h / 2, 14, Theme.dim());
        else {
            item(p, worn, x + 13, y + 11, 24, false);
            HudOverlay.text(p, name, x + 48, y + 16, 15, Theme.AMBER);
            HudOverlay.text(p, left, x + 48, y + 32, 12, Theme.dim());
        }
        p.alpha = all;
    }
}
