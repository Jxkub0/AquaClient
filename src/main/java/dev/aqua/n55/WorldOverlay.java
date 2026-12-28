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

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class WorldOverlay {
    public static final String GUI_COLOR = "Theme Color";
    public static final String CUSTOM = "Custom";
    public static final String RAINBOW = "Rainbow";
    private static final int[][] EDGES = new int[][]{{0, 1}, {2, 3}, {4, 5}, {6, 7}, {0, 2}, {1, 3}, {4, 6}, {5, 7}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
    private static final float NEAR = 0.05F;

    private WorldOverlay() {
    }


    public static ModeSetting colorMode(String description) {
        return new ModeSetting("Color", description, "Theme Color", "Theme Color", "Custom", "Rainbow");
    }

    public static int color(ModeSetting mode, ColorSetting custom, float phase) {
        if (mode.is("Custom")) {
            return custom.get() | 0xFF000000;
        } else {
            return mode.is("Rainbow") ? rainbow(phase) : Look.accent() | 0xFF000000;
        }
    }

    public static int rainbow(float phase) {
        float hue = (float)(System.currentTimeMillis() % 4000L) / 4000.0F + phase;
        return Color.HSBtoRGB(hue - (float)Math.floor(hue), 0.7F, 1.0F) | 0xFF000000;
    }

    public static int alpha(int rgb, float alpha) {
        return Math.round(Mth.clamp(alpha, 0.0F, 1.0F) * 255.0F) << 24 | rgb & 16777215;
    }

    public static Vec3 lerped(Entity entity, float partialTick) {
        return new Vec3(
            Mth.lerp(partialTick, entity.xOld, entity.getX()),
            Mth.lerp(partialTick, entity.yOld, entity.getY()),
            Mth.lerp(partialTick, entity.zOld, entity.getZ())
        );
    }

    public static AABB lerpedBox(Entity entity, float partialTick) {
        Vec3 at = lerped(entity, partialTick);
        return entity.getBoundingBox().move(at.x - entity.getX(), at.y - entity.getY(), at.z - entity.getZ());
    }

    /** Something behind the name; color 0 is the theme's dim text. */
    public record Part(String text, int color) {}

    /**
     * A name tag over the point x, y (0..1 of the screen). textColor 0 is the theme's text, dot 0 leaves the dot out,
     * and so does a negative bar.
     */
    public record Label(String text, int textColor, int dot, List<Part> parts, float bar, int barColor, List<ItemStack> gear,
                        float scale, float x, float y) {}

    public static final class Frame {
        public int screenW;
        public int screenH;
        public float partialTick;
        public final BoxRenderer boxes = new BoxRenderer();
        private final Vector4f clip = new Vector4f();
        private final float[] xs = new float[4];
        private final float[] ys = new float[4];
        public float sx;
        public float sy;
        final List<Label> labels = new ArrayList<>();

        /** A name tag over a point on the screen; the HUD draws it in our glass. */
        public void label(String text, String detail, float x, float y, int color) {
            label(text, 0, color, List.of(new Part(detail, 0)), -1, 0, List.of(), 1, x, y);
        }

        void label(String text, int textColor, int dot, List<Part> parts, float bar, int barColor, List<ItemStack> gear, float scale,
                   float x, float y) {
            labels.add(new Label(text, textColor, dot, parts, bar, barColor, gear, scale, x / screenW, y / screenH));
        }

        /** How tall a tag with a scale of 1 is, in screen pixels. */
        float tagHeight() { return 22 * Math.min(screenW / 1288f, screenH / 724f); }

        public boolean project(double x, double y, double z) {
            Vector4f c = WorldProjection.toClip(x, y, z, this.clip);
            if (c.w < 0.05F) {
                return false;
            }

            this.sx = (c.x / c.w * 0.5F + 0.5F) * this.screenW;
            this.sy = (0.5F - c.y / c.w * 0.5F) * this.screenH;
            return true;
        }

        public boolean onScreen(float pad) {
            return this.sx > -pad && this.sy > -pad && this.sx < this.screenW + pad && this.sy < this.screenH + pad;
        }

        public void line(double x0, double y0, double z0, double x1, double y1, double z1, float width, int color) {
            this.boxes.line(x0, y0, z0, x1, y1, z1, width, color, this.screenW, this.screenH);
        }

        /** A line from the middle of the screen. */
        void tracer(double x, double y, double z, float width, int color) {
            Vec3 from = WorldProjection.cameraPos();
            Vector3f ahead = WorldProjection.forward();
            this.line(from.x + ahead.x(), from.y + ahead.y(), from.z + ahead.z(), x, y, z, width, color);
        }

        // ---- the box in hand: one after another, so none of them has to be made ----
        double x0, y0, z0, x1, y1, z1;

        /** Takes the box of an entity where it is in this frame, a little bigger. */
        void take(Entity entity, double grow) {
            AABB b = entity.getBoundingBox();
            double t = this.partialTick - 1.0;
            this.take(b, (entity.getX() - entity.xOld) * t, (entity.getY() - entity.yOld) * t, (entity.getZ() - entity.zOld) * t);
            this.grow(grow, grow, grow);
        }

        void take(AABB b) { this.take(b, 0.0, 0.0, 0.0); }

        private void take(AABB b, double dx, double dy, double dz) {
            this.x0 = b.minX + dx;
            this.y0 = b.minY + dy;
            this.z0 = b.minZ + dz;
            this.x1 = b.maxX + dx;
            this.y1 = b.maxY + dy;
            this.z1 = b.maxZ + dz;
        }

        void grow(double x, double y, double z) {
            this.x0 -= x;
            this.y0 -= y;
            this.z0 -= z;
            this.x1 += x;
            this.y1 += y;
            this.z1 += z;
        }

        /** Whether any of the box can be on the screen. */
        boolean sees() { return WorldProjection.sees(this.x0, this.y0, this.z0, this.x1, this.y1, this.z1); }

        double cornerX(int i) { return (i & 1) == 0 ? this.x0 : this.x1; }
        double cornerY(int i) { return (i & 2) == 0 ? this.y0 : this.y1; }
        double cornerZ(int i) { return (i & 4) == 0 ? this.z0 : this.z1; }

        void edges(float width, int color) {
            for (int[] e : EDGES)
                this.line(this.cornerX(e[0]), this.cornerY(e[0]), this.cornerZ(e[0]), this.cornerX(e[1]), this.cornerY(e[1]), this.cornerZ(e[1]), width, color);
        }

        void fill(int rgb, float opacity) {
            this.boxes.fillCube(this.x0, this.y0, this.z0, this.x1, this.y1, this.z1, rgb & 16777215, BoxRenderer.faceAlpha(opacity), this.screenW, this.screenH);
        }

        /** To the middle of the box. */
        void tracer(float width, int color) {
            this.tracer((this.x0 + this.x1) / 2.0, (this.y0 + this.y1) / 2.0, (this.z0 + this.z1) / 2.0, width, color);
        }

        public void edges(AABB b, float width, int color) {
            this.take(b);
            if (this.sees()) this.edges(width, color);
        }

        public void fill(AABB b, int rgb, float opacity) {
            this.take(b);
            if (this.sees()) this.fill(rgb, opacity);
        }

        public void ring(double cx, double y, double cz, double radius, int segments, float width, int color) {
            double step = (Math.PI * 2) / segments;

            for (int i = 0; i < segments; i++) {
                double a0 = i * step;
                double a1 = (i + 1) * step;
                this.line(cx + Math.cos(a0) * radius, y, cz + Math.sin(a0) * radius, cx + Math.cos(a1) * radius, y, cz + Math.sin(a1) * radius, width, color);
            }
        }

        public void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int argb) {
            Vec3[] corners = new Vec3[]{a, b, c, d};

            for (int i = 0; i < 4; i++) {
                if (!this.project(corners[i].x, corners[i].y, corners[i].z)) {
                    return;
                }

                this.xs[i] = this.sx;
                this.ys[i] = this.sy;
            }

            Canvas.fillConvex(this.xs, this.ys, 4, argb);
        }

        public void dot(double x, double y, double z, float size, int argb) {
            if (this.project(x, y, z) && this.onScreen(size * 4.0F)) {
                Canvas.glow(this.sx, this.sy, size * 3.0F, WorldOverlay.alpha(argb, (argb >>> 24) / 255.0F * 0.45F));
                Canvas.circle(this.sx, this.sy, size, argb);
            }
        }


        public void roundedSquare(double x0, double z0, double x1, double z1, double y, double radius, int rgb, float fillOp, float edgeWidth, float edgeOp) {
            radius = Math.min(radius, Math.min(x1 - x0, z1 - z0) / 2.0);
            int seg = 4;
            int n = 4 * (seg + 1);
            double[] wx = new double[n];
            double[] wz = new double[n];
            double[][] cs = new double[][]{
                {x1 - radius, z0 + radius, -90.0}, {x1 - radius, z1 - radius, 0.0}, {x0 + radius, z1 - radius, 90.0}, {x0 + radius, z0 + radius, 180.0}
            };
            int i = 0;

            for (double[] c : cs) {
                for (int k = 0; k <= seg; k++) {
                    double a = Math.toRadians(c[2] + 90.0 * k / seg);
                    wx[i] = c[0] + radius * Math.cos(a);
                    wz[i] = c[1] + radius * Math.sin(a);
                    i++;
                }
            }

            if (fillOp > 0.004F) {
                float[] fxs = new float[n];
                float[] fys = new float[n];
                boolean ok = true;

                for (int j = 0; j < n; j++) {
                    if (!this.project(wx[j], y, wz[j])) {
                        ok = false;
                        break;
                    }

                    fxs[j] = this.sx;
                    fys[j] = this.sy;
                }

                if (ok) {
                    Canvas.fillConvex(fxs, fys, n, WorldOverlay.alpha(rgb, fillOp));
                }
            }

            if (edgeOp > 0.004F) {
                for (int j = 0; j < n; j++) {
                    int k = (j + 1) % n;
                    this.line(wx[j], y, wz[j], wx[k], y, wz[k], edgeWidth, WorldOverlay.alpha(rgb, edgeOp));
                }
            }
        }
    }


}
