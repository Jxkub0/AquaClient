/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.n55;

import java.util.Arrays;
import meteordevelopment.meteorclient.utils.render.postprocess.PostProcessShaders;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.phys.AABB;
import org.joml.Vector4f;

/**
 * Where on the screen the outlines of Meteor's ESPs can be. Meteor looks for them in every pixel of the window, some
 * twenty-five times each; this keeps that to the parts with something to outline in them, and to none if there is nothing.
 */
public final class EspArea {
    /** The window is split into this many tiles; a tile is looked at whole or not at all. */
    private static final int COLUMNS = 32, ROWS = 20, MOST_PARTS = 48;
    /** Outlines are up to ten pixels wide. */
    private static final float EDGE = 14;
    private static final EspArea ENTITIES = new EspArea(), CHAMS = new EspArea(), STORAGE = new EspArea();
    private static final int[][] EDGES = {{0, 1}, {2, 3}, {4, 5}, {6, 7}, {0, 2}, {1, 3}, {4, 6}, {5, 7}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
    private static final Vector4f[] CORNERS = new Vector4f[8];
    /** Set while an outline is being drawn. */
    private static EspArea drawing;

    static { Arrays.setAll(CORNERS, i -> new Vector4f()); }

    /** Six numbers for each box. */
    private double[] boxes = new double[6 * 32];
    private int count;
    private boolean everywhere;
    /** Something was drawn into the shader's own picture since that was last cleared. */
    private boolean used = true;
    private final int[] tiles = new int[ROWS];
    /** Left, bottom, width and height of each part, in pixels. */
    private final int[] parts = new int[4 * MOST_PARTS];

    private float left, right, low, high;

    private EspArea() {}

    /** Null for a shader that is none of Meteor's three. */
    public static EspArea of(Object shader) {
        if (shader == PostProcessShaders.ENTITY_OUTLINE) return ENTITIES;
        if (shader == PostProcessShaders.CHAMS) return CHAMS;
        return shader == PostProcessShaders.STORAGE_OUTLINE ? STORAGE : null;
    }

    public static EspArea drawing() { return drawing; }

    /** What was drawing before, to be given back afterwards. */
    public static EspArea draw(EspArea area) {
        EspArea before = drawing;
        drawing = area;
        return before;
    }

    /** At the start of a frame. */
    public void begin() {
        count = 0;
        everywhere = false;
    }

    /** True if the shader's picture has to be cleared. */
    public boolean dirty() {
        boolean was = used;
        used = false;
        return was;
    }

    /** The picture is a new one, with anything in it. */
    public void soil() { used = true; }

    public boolean empty() { return count == 0 && !everywhere; }

    public void add(Entity entity) {
        used = true;
        // Beams, lines and displays reach far out of their entity's box.
        if (!(entity instanceof LivingEntity || entity instanceof ItemEntity) || entity instanceof Guardian || entity instanceof EnderDragon
            || entity instanceof Leashable leashed && leashed.isLeashed()) {
            everywhere = true;
            return;
        }
        AABB box = entity.getBoundingBox();
        double room = room(entity, box), dx = entity.xOld - entity.getX(), dy = entity.yOld - entity.getY(), dz = entity.zOld - entity.getZ();
        add(box.minX + Math.min(0, dx) - room, box.minY + Math.min(0, dy) - room, box.minZ + Math.min(0, dz) - room,
            box.maxX + Math.max(0, dx) + room, box.maxY + Math.max(0, dy) + room, box.maxZ + Math.max(0, dz) + room);
    }

    /** How far a model can stand out of its entity's box: limbs, tails, wings and whatever is held. */
    private static double room(Entity entity, AABB box) {
        double tall = Math.max(box.getYsize(), box.getXsize()), room = 0.7 + 0.25 * tall;
        if (entity instanceof LivingEntity living) {
            if (!living.getMainHandItem().isEmpty() || !living.getOffhandItem().isEmpty()) room += 1;
            if (living instanceof Phantom || living.isFallFlying() || living.isAutoSpinAttack()) room += 1.2;
            // Falls over.
            if (living.deathTime > 0) room += tall;
        }
        return room;
    }

    public static void storage(BlockPos pos) {
        STORAGE.used = true;
        // Open lids stand out a little.
        STORAGE.add(pos.getX() - 0.7, pos.getY() - 0.7, pos.getZ() - 0.7, pos.getX() + 1.7, pos.getY() + 1.7, pos.getZ() + 1.7);
    }

    private void add(double x0, double y0, double z0, double x1, double y1, double z1) {
        int at = 6 * count++;
        if (at == boxes.length) boxes = Arrays.copyOf(boxes, 2 * at);
        boxes[at] = x0;
        boxes[at + 1] = y0;
        boxes[at + 2] = z0;
        boxes[at + 3] = x1;
        boxes[at + 4] = y1;
        boxes[at + 5] = z1;
    }

    /** Works out the parts of a window this big; they never overlap. Returns how many there are. */
    public int split(int width, int height) {
        if (everywhere || !WorldProjection.ready()) return whole(width, height);
        Arrays.fill(tiles, 0);
        for (int i = 0; i < count; i++) if (project(6 * i, width, height)) mark(width, height);
        int found = 0;
        for (int row = 0; row < ROWS; row++)
            while (tiles[row] != 0) {
                int first = Integer.numberOfTrailingZeros(tiles[row]), wide = Integer.numberOfTrailingZeros(~(tiles[row] >>> first));
                int run = (wide >= 32 ? -1 : (1 << wide) - 1) << first, end = row;
                while (end < ROWS && (tiles[end] & run) == run) tiles[end++] &= ~run;
                if (found == MOST_PARTS) return whole(width, height);
                int x = width * first / COLUMNS, y = height * row / ROWS, at = 4 * found++;
                parts[at] = x;
                parts[at + 1] = y;
                parts[at + 2] = width * (first + wide) / COLUMNS - x;
                parts[at + 3] = height * end / ROWS - y;
            }
        return found;
    }

    /** 0 to 3 for the left, bottom, width and height. */
    public int part(int i, int side) { return parts[4 * i + side]; }

    private int whole(int width, int height) {
        parts[0] = parts[1] = 0;
        parts[2] = width;
        parts[3] = height;
        return 1;
    }

    /** Finds the box's place on the screen, from the bottom left. False if it is behind you or beside the window. */
    private boolean project(int at, int width, int height) {
        left = low = Float.MAX_VALUE;
        right = high = -Float.MAX_VALUE;
        for (int i = 0; i < 8; i++)
            WorldProjection.toClip(boxes[at + ((i & 1) == 0 ? 0 : 3)], boxes[at + ((i & 2) == 0 ? 1 : 4)], boxes[at + ((i & 4) == 0 ? 2 : 5)], CORNERS[i]);
        for (int[] edge : EDGES) {
            Vector4f a = CORNERS[edge[0]], b = CORNERS[edge[1]];
            boolean aIn = a.w >= BoxRenderer.NEAR, bIn = b.w >= BoxRenderer.NEAR;
            if (aIn) reach(a.x, a.y, a.w, width, height);
            if (bIn) reach(b.x, b.y, b.w, width, height);
            if (aIn == bIn) continue;
            float t = (BoxRenderer.NEAR - a.w) / (b.w - a.w);
            reach(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t, BoxRenderer.NEAR, width, height);
        }
        return right >= -EDGE && high >= -EDGE && left <= width + EDGE && low <= height + EDGE && left <= right;
    }

    private void reach(float x, float y, float w, int width, int height) {
        float sx = (x / w * 0.5F + 0.5F) * width, sy = (y / w * 0.5F + 0.5F) * height;
        left = Math.min(left, sx);
        right = Math.max(right, sx);
        low = Math.min(low, sy);
        high = Math.max(high, sy);
    }

    private void mark(int width, int height) {
        int x0 = tile(left - EDGE, width, COLUMNS), x1 = tile(right + EDGE, width, COLUMNS), y0 = tile(low - EDGE, height, ROWS), y1 = tile(high + EDGE, height, ROWS);
        int across = x1 - x0 == 31 ? -1 : (1 << x1 - x0 + 1) - 1 << x0;
        for (int row = y0; row <= y1; row++) tiles[row] |= across;
    }

    private static int tile(float at, int size, int count) { return Math.clamp((long) Math.floor(at * count / size), 0, count - 1); }
}
