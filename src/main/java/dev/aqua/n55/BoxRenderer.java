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

import org.joml.Vector4f;

public final class BoxRenderer {
    /** Nothing closer to the camera than this is drawn. */
    static final float NEAR = 0.05F;
    private static final float SCREEN_PAD = 16.0F;
    private static final int[][] FACES = new int[][]{{0, 1, 5, 4}, {2, 3, 7, 6}, {0, 1, 3, 2}, {4, 5, 7, 6}, {0, 2, 6, 4}, {1, 3, 7, 5}};
    private static final float[] FACE_SHADE = new float[]{0.5F, 1.0F, 0.8F, 0.8F, 0.65F, 0.65F};
    private final Vector4f clipA = new Vector4f();
    private final Vector4f clipB = new Vector4f();
    private final Vector4f[] corners = new Vector4f[8];
    private final float[] px = new float[20];
    private final float[] py = new float[20];
    private float t0;
    private float t1;

    public BoxRenderer() {
        for (int i = 0; i < this.corners.length; i++) {
            this.corners[i] = new Vector4f();
        }
    }

    public static float faceAlpha(float opacity) {
        return 1.0F - (float)Math.sqrt(1.0F - Math.min(opacity, 0.999F));
    }

    public void fillCube(double x0, double y0, double z0, double x1, double y1, double z1, int rgb, float faceAlpha, int screenW, int screenH) {
        for (int i = 0; i < 8; i++) {
            WorldProjection.toClip((i & 1) == 0 ? x0 : x1, (i & 2) == 0 ? y0 : y1, (i & 4) == 0 ? z0 : z1, this.corners[i]);
        }

        for (int f = 0; f < FACES.length; f++) {
            int n = this.clipFace(FACES[f], screenW, screenH);
            if (n >= 3) {
                float minX = Float.MAX_VALUE;
                float minY = Float.MAX_VALUE;
                float maxX = -Float.MAX_VALUE;
                float maxY = -Float.MAX_VALUE;

                for (int i = 0; i < n; i++) {
                    minX = Math.min(minX, this.px[i]);
                    maxX = Math.max(maxX, this.px[i]);
                    minY = Math.min(minY, this.py[i]);
                    maxY = Math.max(maxY, this.py[i]);
                }

                if (!(maxX < 0.0F) && !(maxY < 0.0F) && !(minX > screenW) && !(minY > screenH)) {
                    float shade = FACE_SHADE[f];
                    int r = Math.round((rgb >> 16 & 0xFF) * shade);
                    int gr = Math.round((rgb >> 8 & 0xFF) * shade);
                    int bl = Math.round((rgb & 0xFF) * shade);
                    int color = Math.round(faceAlpha * 255.0F) << 24 | r << 16 | gr << 8 | bl;
                    Canvas.fillConvex(this.px, this.py, n, color);
                }
            }
        }
    }

    private int clipFace(int[] face, int screenW, int screenH) {
        int n = 0;

        for (int k = 0; k < face.length; k++) {
            Vector4f cur = this.corners[face[k]];
            Vector4f next = this.corners[face[(k + 1) % face.length]];
            boolean curIn = cur.w >= NEAR;
            boolean nextIn = next.w >= NEAR;
            if (curIn) {
                n = this.project(cur, n, screenW, screenH);
            }

            if (curIn != nextIn) {
                n = this.project(this.clipA.set(cur).lerp(next, (NEAR - cur.w) / (next.w - cur.w)), n, screenW, screenH);
            }
        }

        return n;
    }

    private int project(Vector4f clip, int n, int screenW, int screenH) {
        this.px[n] = (clip.x / clip.w * 0.5F + 0.5F) * screenW;
        this.py[n] = (0.5F - clip.y / clip.w * 0.5F) * screenH;
        return n + 1;
    }

    public void line(double x0, double y0, double z0, double x1, double y1, double z1, float width, int color, int screenW, int screenH) {
        Vector4f a = WorldProjection.toClip(x0, y0, z0, this.clipA);
        Vector4f b = WorldProjection.toClip(x1, y1, z1, this.clipB);
        if (!(a.w < NEAR) || !(b.w < NEAR)) {
            if (a.w < NEAR) {
                a.lerp(b, (NEAR - a.w) / (b.w - a.w));
            } else if (b.w < NEAR) {
                b.lerp(a, (NEAR - b.w) / (a.w - b.w));
            }

            float ax = (a.x / a.w * 0.5F + 0.5F) * screenW;
            float ay = (0.5F - a.y / a.w * 0.5F) * screenH;
            float bx = (b.x / b.w * 0.5F + 0.5F) * screenW;
            float by = (0.5F - b.y / b.w * 0.5F) * screenH;
            float dx = bx - ax;
            float dy = by - ay;
            this.t0 = 0.0F;
            this.t1 = 1.0F;
            if (!this.cut(-dx, ax + SCREEN_PAD) || !this.cut(dx, screenW + SCREEN_PAD - ax) || !this.cut(-dy, ay + SCREEN_PAD)
                || !this.cut(dy, screenH + SCREEN_PAD - ay)) return;

            Canvas.line(ax + dx * this.t0, ay + dy * this.t0, ax + dx * this.t1, ay + dy * this.t1, width, color);
        }
    }

    /** Shortens the line to one side of the screen; false if nothing of it is left. */
    private boolean cut(float p, float q) {
        if (p == 0.0F) return q >= 0.0F;
        if (p < 0.0F) this.t0 = Math.max(this.t0, q / p);
        else this.t1 = Math.min(this.t1, q / p);
        return this.t0 <= this.t1;
    }
}
