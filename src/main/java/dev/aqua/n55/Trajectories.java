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
import java.util.Locale;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

public class Trajectories extends Nova {
    private static final int MAX_TICKS = 300;
    /** Your own path starts this far away, clear of your hand. */
    private static final double START_GAP = 1.5;
    /** Length of one dash or bead with its gap, and how fast they drift, in blocks. */
    private static final double PATTERN = 0.7, FLOW_SPEED = 1.6;
    private static final float GHOST_ALPHA = 0.35F;
    private static final Physics ARROW = new Physics(3.0, 0.05, 0.99, 0.6, true, 0.0F);
    private static final Physics CROSSBOW_ARROW = new Physics(3.15, 0.05, 0.99, 0.6, true, 0.0F);
    private static final Physics TRIDENT = new Physics(2.5, 0.05, 0.99, 0.99, true, 0.0F);
    private static final Physics THROWN = new Physics(1.5, 0.03, 0.99, 0.8, false, 0.0F);
    private static final Physics POTION = new Physics(0.5, 0.05, 0.99, 0.8, false, -20.0F);
    private static final Physics XP_BOTTLE = new Physics(0.7, 0.07, 0.99, 0.8, false, -20.0F);
    public final BooleanSetting aimPreview = this.add(new BooleanSetting("Aim Preview", "Shows where your shot will land while you aim it.", true));
    public final BooleanSetting ghostArc = this.add(
        new BooleanSetting("Ghost Arc", "A faint full-power arc while you hold a bow, crossbow or trident without drawing it.", false)
    );
    public final BooleanSetting inFlight = this.add(
        new BooleanSetting("In Flight", "Shows where pearls, arrows and tridents already in the air will land.", true)
    );
    public final BooleanSetting othersShots = this.add(
        new BooleanSetting("Others' Shots", "In Flight also follows other players' projectiles, not just yours.", true)
    );
    public final NumberSetting range = this.add(
        new NumberSetting("Range", "Projectiles in the air are only followed this close to you.", 128.0, 16.0, 256.0, 8.0).suffix(" blocks")
    );
    public final BooleanSetting bows = this.add(new BooleanSetting("Bows & Crossbows", "Paths for bows and crossbows, and arrows in the air.", true));
    public final BooleanSetting tridents = this.add(new BooleanSetting("Tridents", "Paths for tridents.", true));
    public final BooleanSetting pearls = this.add(new BooleanSetting("Ender Pearls", "Paths for ender pearls.", true));
    public final BooleanSetting throwables = this.add(
        new BooleanSetting("Throwables", "Paths for snowballs, eggs, splash potions and bottles o' enchanting.", true)
    );
    public final ModeSetting colorMode = this.add(WorldOverlay.colorMode("Paths in the theme's color, one of your own, or a rainbow."));
    public final ColorSetting pathColor = this.add(new ColorSetting("Path Color", "Color of the paths with the Custom color.", 0x8B6CFF));
    public final ColorSetting hitColor = this.add(new ColorSetting("Hit Color", "Color of a player or mob the shot would hit.", 0xFF5577));
    public final ModeSetting pathStyle = this.add(
        new ModeSetting("Path", "A solid line, a dashed one, or a row of beads.", "Solid", "Solid", "Dashes", "Beads")
    );
    public final BooleanSetting flow = this.add(new BooleanSetting("Flow", "Dashes and beads drift along the path towards where it lands.", true));
    public final NumberSetting thickness = this.add(
        new NumberSetting("Thickness", "Width of the path lines, in screen pixels.", 2.0, 0.5, 5.0, 0.25).suffix("px")
    );
    public final BooleanSetting halo = this.add(new BooleanSetting("Halo", "A soft glow along the path.", false));
    public final BooleanSetting throughWalls = this.add(
        new BooleanSetting("Through Walls", "Shows the parts of a path that are behind blocks. Off, they're drawn very faint.", true)
    );
    public final ModeSetting marker = this.add(
        new ModeSetting("Marker", "The shape marking the spot the path ends on.", "Square", "Square", "Ring", "Cross", "None")
    );
    public final NumberSetting markerSize = this.add(new NumberSetting("Marker Size", "How big the landing marker is.", 100.0, 25.0, 200.0, 5.0).suffix("%"));
    public final BooleanSetting targetBox = this.add(new BooleanSetting("Target Box", "Boxes the player or mob the shot would hit.", true));
    public final BooleanSetting info = this.add(new BooleanSetting("Flight Info", "A label at the landing spot with the distance and flight time.", true));
    /** Worked out for the labels, then used once more for the same frame's world. */
    private List<Path> ready;

    public Trajectories() { super(Visuals.Group.WORLD, "Trajectories", "Shows where your projectiles will land."); }

    @Override
    void onDisable() { this.ready = null; }

    private List<Path> paths(float partialTick) {
        List<Path> paths = new ArrayList<>();
        Player player = mc.player;
        if (this.aimPreview.get() || this.ghostArc.get()) {
            Path own = this.ownShot(player, player.getMainHandItem(), partialTick);
            if (own == null) own = this.ownShot(player, player.getOffhandItem(), partialTick);
            if (own != null) paths.add(own);
        }
        if (!this.inFlight.get()) return paths;
        double max = this.range.get() * this.range.get();
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof Projectile projectile) || !this.shows(entity) || entity.distanceToSqr(player) > max) continue;
            if (!this.othersShots.get() && projectile.getOwner() != player) continue;
            // One that is stuck somewhere has already landed.
            if (entity.getX() == entity.xOld && entity.getY() == entity.yOld && entity.getZ() == entity.zOld) continue;
            boolean arrow = entity instanceof AbstractArrow;
            double waterDrag = entity instanceof ThrownTrident ? 0.99 : arrow ? 0.6 : 0.8;
            Physics physics = new Physics(0.0, entity.getGravity(), 0.99, waterDrag, arrow, 0.0F);
            paths.add(this.follow(WorldOverlay.lerped(entity, partialTick), entity.getDeltaMovement(), physics, entity, projectile.getOwner(), false, false));
        }
        return paths;
    }

    private boolean shows(Entity entity) {
        if (entity instanceof ThrownTrident) return this.tridents.get();
        if (entity instanceof AbstractArrow) return this.bows.get();
        return entity instanceof ThrownEnderpearl ? this.pearls.get() : entity instanceof ThrowableProjectile && this.throwables.get();
    }

    private Path ownShot(Player player, ItemStack stack, float partialTick) {
        Physics physics = null;
        double speed = 0.0;
        boolean ghost = false, aim = this.aimPreview.get();
        boolean using = player.isUsingItem() && player.getUseItem() == stack;
        if (stack.is(Items.BOW) && this.bows.get()) {
            float power = using ? BowItem.getPowerForTime(player.getTicksUsingItem()) : 0.0F;
            if (aim && power >= 0.1F) {
                physics = ARROW;
                speed = ARROW.speed * power;
            } else if (!using && this.ghostArc.get()) {
                physics = ARROW;
                ghost = true;
            }
        } else if (stack.is(Items.CROSSBOW) && this.bows.get()) {
            ChargedProjectiles loaded = stack.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);
            boolean charged = CrossbowItem.isCharged(stack);
            if (aim && charged && !loaded.contains(Items.FIREWORK_ROCKET)) physics = CROSSBOW_ARROW;
            else if (!charged && this.ghostArc.get()) {
                physics = CROSSBOW_ARROW;
                ghost = true;
            }
        } else if (stack.is(Items.TRIDENT) && this.tridents.get()) {
            if (aim && using) physics = TRIDENT;
            else if (!using && this.ghostArc.get()) {
                physics = TRIDENT;
                ghost = true;
            }
        } else {
            if (!aim) return null;
            if (stack.is(Items.ENDER_PEARL) && this.pearls.get()) physics = THROWN;
            else if (this.throwables.get()) {
                if (stack.is(Items.SNOWBALL) || stack.is(Items.EGG) || stack.is(Items.BLUE_EGG) || stack.is(Items.BROWN_EGG)) physics = THROWN;
                else if (stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION)) physics = POTION;
                else if (stack.is(Items.EXPERIENCE_BOTTLE)) physics = XP_BOTTLE;
            }
        }
        if (physics == null) return null;
        if (speed == 0.0) speed = physics.speed;
        float yaw = player.getViewYRot(partialTick) * Mth.DEG_TO_RAD, pitch = player.getViewXRot(partialTick) * Mth.DEG_TO_RAD;
        float lift = pitch + physics.pitchOffset * Mth.DEG_TO_RAD;
        Vec3 direction = new Vec3(-Mth.sin(yaw) * Mth.cos(pitch), -Mth.sin(lift), Mth.cos(yaw) * Mth.cos(pitch)).normalize();
        Vec3 moving = player.getKnownMovement();
        Vec3 velocity = direction.scale(speed).add(moving.x, player.onGround() ? 0.0 : moving.y, moving.z);
        return this.follow(player.getEyePosition(partialTick).subtract(0.0, 0.1, 0.0), velocity, physics, player, player, true, ghost);
    }

    private Path follow(Vec3 pos, Vec3 velocity, Physics physics, Entity projectile, Entity owner, boolean own, boolean ghost) {
        List<Vec3> points = new ArrayList<>();
        points.add(pos);
        BlockHitResult hit = null;
        AABB bounds = new AABB(pos, pos);
        int ticks = 0;
        while (ticks < MAX_TICKS && pos.y > mc.level.getMinY() - 16) {
            ticks++;
            if (!physics.movesFirst) velocity = slowDown(pos, velocity, physics);
            Vec3 next = pos.add(velocity);
            BlockHitResult block = mc.level.clip(
                new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (block.getType() != HitResult.Type.MISS) {
                hit = block;
                next = block.getLocation();
            }
            points.add(next);
            bounds = bounds.minmax(new AABB(next, next));
            if (hit != null) break;
            pos = next;
            if (physics.movesFirst) velocity = slowDown(pos, velocity, physics);
        }
        return firstEntityHit(points, hit, ticks, bounds, projectile, owner, own, ghost);
    }

    private static Vec3 slowDown(Vec3 pos, Vec3 velocity, Physics physics) {
        double drag = mc.level.getFluidState(BlockPos.containing(pos)).isEmpty() ? physics.airDrag : physics.waterDrag;
        return physics.movesFirst ? velocity.scale(drag).subtract(0.0, physics.gravity, 0.0) : velocity.subtract(0.0, physics.gravity, 0.0).scale(drag);
    }

    private static Path firstEntityHit(List<Vec3> points, BlockHitResult blockHit, int ticks, AABB bounds, Entity projectile, Entity owner,
                                       boolean own, boolean ghost) {
        List<Entity> candidates = mc.level.getEntities(projectile, bounds.inflate(1.0),
            e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator() && e != owner && e != mc.player);
        if (!candidates.isEmpty())
            for (int i = 0; i + 1 < points.size(); i++) {
                Vec3 a = points.get(i), b = points.get(i + 1), nearestAt = null;
                Entity nearest = null;
                for (Entity entity : candidates) {
                    Optional<Vec3> at = entity.getBoundingBox().inflate(0.3).clip(a, b);
                    if (at.isPresent() && (nearestAt == null || a.distanceToSqr(at.get()) < a.distanceToSqr(nearestAt))) {
                        nearest = entity;
                        nearestAt = at.get();
                    }
                }
                if (nearest == null) continue;
                List<Vec3> cut = new ArrayList<>(points.subList(0, i + 1));
                cut.add(nearestAt);
                return new Path(cut, null, nearest, i + 1, own, ghost);
            }
        return new Path(points, blockHit, null, ticks, own, ghost);
    }

    // ---- drawing ----
    private int color() { return WorldOverlay.color(this.colorMode, this.pathColor, 0.0F); }
    private int hit() { return 0xFF000000 | this.hitColor.get(); }

    @Override
    void labels(WorldOverlay.Frame frame) {
        this.ready = this.paths(frame.partialTick);
        if (!this.info.get()) return;
        for (Path path : this.ready) {
            if (path.ghost || path.hit == null && path.hitEntity == null) continue;
            Vec3 end = path.points.getLast();
            if (!frame.project(end.x, end.y + 0.35, end.z) || !frame.onScreen(0.0F)) continue;
            String text = String.format(Locale.ROOT, "%.1fm", end.distanceTo(mc.player.getEyePosition()));
            if (path.hitEntity != null) text = path.hitEntity.getName().getString() + "  " + text;
            frame.label(text, String.format(Locale.ROOT, "%.1fs", path.ticks / 20.0F), frame.sx, frame.sy, path.hitEntity != null ? this.hit() : this.color());
        }
    }

    @Override
    void render(WorldOverlay.Frame frame) {
        List<Path> paths = this.ready != null ? this.ready : this.paths(frame.partialTick);
        this.ready = null;
        int color = this.color(), hit = this.hit();
        float width = this.thickness.get().floatValue();
        for (Path path : paths) {
            float fade = path.ghost ? GHOST_ALPHA : 1.0F;
            this.drawPath(frame, path, color, path.hitEntity != null ? hit : color, fade, width);
            if (path.hitEntity != null) {
                if (!this.targetBox.get()) continue;
                AABB box = WorldOverlay.lerpedBox(path.hitEntity, frame.partialTick).inflate(0.05);
                frame.fill(box, hit, 0.22F);
                frame.edges(box, width, WorldOverlay.alpha(hit, 0.95F * fade));
            } else if (path.hit != null && !this.marker.is("None")) this.drawBlockMarker(frame, path.hit, color, fade, width);
        }
    }

    private void drawPath(WorldOverlay.Frame frame, Path path, int color, int endColor, float fade, float width) {
        List<Vec3> points = path.points;
        int last = points.size() - 1;
        boolean[] hidden = this.throughWalls.get() ? null : hiddenPoints(points);
        double offset = this.flow.get() ? System.nanoTime() / 1.0E9 * FLOW_SPEED % PATTERN : 0.0, travelled = 0.0;
        for (int i = 0; i < last; i++) {
            Vec3 a = points.get(i), b = points.get(i + 1);
            double length = a.distanceTo(b), from = travelled;
            travelled += length;
            if (length <= 0.0 || path.own && travelled < START_GAP) continue;
            float t = (float) i / Math.max(1, last);
            float alpha = fade * (path.own ? Math.min(1.0F, 0.3F + (float) (travelled - START_GAP) * 0.12F) : 0.9F);
            if (hidden != null && hidden[i] && hidden[i + 1]) alpha *= 0.15F;
            int segment = Look.lerpColor(Look.lerpColor(color, -1, 0.2F * (1.0F - t)), endColor, t * t);
            if (this.halo.get()) line(frame, a, b, width + 7.0F, WorldOverlay.alpha(segment, alpha * 0.16F));
            switch (this.pathStyle.get()) {
                case "Dashes" -> dashes(frame, a, b, from, length, offset, width, segment, alpha);
                case "Beads" -> beads(frame, a, b, from, length, offset, width, segment, alpha);
                default -> outlined(frame, a, b, width, segment, alpha);
            }
        }
    }

    private static void line(WorldOverlay.Frame frame, Vec3 a, Vec3 b, float width, int color) { frame.line(a.x, a.y, a.z, b.x, b.y, b.z, width, color); }

    private static void outlined(WorldOverlay.Frame frame, Vec3 a, Vec3 b, float width, int color, float alpha) {
        line(frame, a, b, width + 2.0F, WorldOverlay.alpha(0, 0.5F * alpha));
        line(frame, a, b, width, WorldOverlay.alpha(color, alpha));
    }

    private static void dashes(WorldOverlay.Frame frame, Vec3 a, Vec3 b, double from, double length, double offset, float width, int color, float alpha) {
        for (double s = Math.floor((from - offset) / PATTERN) * PATTERN + offset; s < from + length; s += PATTERN) {
            double lo = Math.max(s, from), hi = Math.min(s + PATTERN * 0.55, from + length);
            if (hi > lo) outlined(frame, a.lerp(b, (lo - from) / length), a.lerp(b, (hi - from) / length), width, color, alpha);
        }
    }

    private static void beads(WorldOverlay.Frame frame, Vec3 a, Vec3 b, double from, double length, double offset, float width, int color, float alpha) {
        for (double s = Math.ceil((from - offset) / PATTERN) * PATTERN + offset; s < from + length; s += PATTERN) {
            Vec3 p = a.lerp(b, (s - from) / length);
            if (!frame.project(p.x, p.y, p.z)) continue;
            float depth = Math.max(0.05F, (float) p.distanceTo(WorldProjection.cameraPos()));
            float size = Mth.clamp(width * 20.8F / depth, width * 1.2F, width * 4.0F);
            Canvas.circle(frame.sx, frame.sy, size + 2.0F, WorldOverlay.alpha(0, 0.5F * alpha));
            Canvas.circle(frame.sx, frame.sy, size, WorldOverlay.alpha(color, alpha));
        }
    }

    private static boolean[] hiddenPoints(List<Vec3> points) {
        Vec3 camera = WorldProjection.cameraPos();
        boolean[] hidden = new boolean[points.size()];
        for (int i = 0; i < hidden.length; i++) {
            Vec3 p = points.get(i);
            BlockHitResult hit = mc.level.clip(new ClipContext(camera, p, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, CollisionContext.empty()));
            hidden[i] = hit.getType() != HitResult.Type.MISS && hit.getLocation().distanceToSqr(camera) < p.distanceToSqr(camera) - 0.05;
        }
        return hidden;
    }

    /** Lies flat on the side of the block that is hit. */
    private void drawBlockMarker(WorldOverlay.Frame frame, BlockHitResult hit, int color, float fade, float width) {
        Direction face = hit.getDirection();
        Vec3 u = face.getAxis() == Direction.Axis.X ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 v = face.getAxis() == Direction.Axis.Z ? new Vec3(0, 1, 0) : new Vec3(0, 0, 1);
        double size = 0.3 * this.markerSize.get() / 100.0;
        Vec3 center = hit.getLocation().add(new Vec3(face.getStepX(), face.getStepY(), face.getStepZ()).scale(0.01));
        int strong = WorldOverlay.alpha(color, 0.95F * fade);
        if (this.marker.is("Cross")) {
            line(frame, at(center, u, v, -size, -size), at(center, u, v, size, size), width, strong);
            line(frame, at(center, u, v, -size, size), at(center, u, v, size, -size), width, strong);
            return;
        }
        boolean ring = this.marker.is("Ring");
        int corners = ring ? 24 : 4;
        Vec3[] outline = new Vec3[corners];
        float[] xs = new float[corners], ys = new float[corners];
        boolean inFront = true;
        for (int i = 0; i < corners; i++) {
            double angle = i * Math.PI * 2.0 / corners;
            outline[i] = ring ? at(center, u, v, Math.cos(angle) * size, Math.sin(angle) * size)
                : at(center, u, v, i == 1 || i == 2 ? size : -size, i >= 2 ? size : -size);
            inFront &= frame.project(outline[i].x, outline[i].y, outline[i].z);
            xs[i] = frame.sx;
            ys[i] = frame.sy;
        }
        if (inFront) Canvas.fillConvex(xs, ys, corners, WorldOverlay.alpha(color, 0.28F * fade));
        for (int i = 0; i < corners; i++) line(frame, outline[i], outline[(i + 1) % corners], width, strong);
        double arm = size * 0.4;
        int white = WorldOverlay.alpha(-1, 0.94F * fade);
        line(frame, at(center, u, v, -arm, 0), at(center, u, v, arm, 0), width, white);
        line(frame, at(center, u, v, 0, -arm), at(center, u, v, 0, arm), width, white);
    }

    private static Vec3 at(Vec3 center, Vec3 u, Vec3 v, double along, double across) { return center.add(u.scale(along)).add(v.scale(across)); }

    private record Path(List<Vec3> points, BlockHitResult hit, Entity hitEntity, int ticks, boolean own, boolean ghost) {}

    private record Physics(double speed, double gravity, double airDrag, double waterDrag, boolean movesFirst, float pitchOffset) {}
}
