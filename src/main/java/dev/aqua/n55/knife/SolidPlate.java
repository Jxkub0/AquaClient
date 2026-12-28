/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 *
 * Ported from 55N Client with its author's permission.
 */
package dev.aqua.n55.knife;

import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Arrays;
import net.minecraft.client.renderer.texture.OverlayTexture;

final class SolidPlate {
    private static final int STRIDE = 8;
    private final float res;
    private final float pivotY;
    private final float pivotZ;
    private final SolidPlate.Thickness thickness;
    private final float[][] cornerHalf;
    private final int texU;
    private final int texV;
    private final int texSize;
    private float[] data = new float[4096];
    private int size;

    SolidPlate(boolean[][] filled, float res, float pivotY, float pivotZ, SolidPlate.Thickness thickness, int texU, int texV, int texSize) {
        this.res = res;
        this.pivotY = pivotY;
        this.pivotZ = pivotZ;
        this.thickness = thickness;
        this.texU = texU;
        this.texV = texV;
        this.texSize = texSize;
        int rows = filled.length;
        int cols = filled[0].length;
        this.cornerHalf = new float[rows + 1][cols + 1];

        for (int r = 0; r <= rows; r++) {
            for (int c = 0; c <= cols; c++) {
                this.cornerHalf[r][c] = thickness.half(r / res, c / res);
            }
        }

        for (int c = 0; c < cols; c++) {
            int r = 0;

            while (r < rows) {
                if (!filled[r][c]) {
                    r++;
                } else {
                    int end = r + 1;
                    if (this.level(r, c)) {
                        while (end < rows && filled[end][c] && this.level(end, c) && this.cornerHalf[end][c] == this.cornerHalf[r][c]) {
                            end++;
                        }
                    }

                    this.face(r, end, c, c + 1, 1);
                    this.face(r, end, c, c + 1, -1);
                    r = end;
                }
            }
        }

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (filled[r][c]) {
                    if (r == 0 || !filled[r - 1][c]) {
                        this.wall(r, c, r, c + 1, r, c, 0.0F, -1.0F, 0.0F);
                    }

                    if (r == rows - 1 || !filled[r + 1][c]) {
                        this.wall(r + 1, c, r + 1, c + 1, r, c, 0.0F, 1.0F, 0.0F);
                    }

                    if (c == 0 || !filled[r][c - 1]) {
                        this.wall(r, c, r + 1, c, r, c, 0.0F, 0.0F, -1.0F);
                    }

                    if (c == cols - 1 || !filled[r][c + 1]) {
                        this.wall(r, c + 1, r + 1, c + 1, r, c, 0.0F, 0.0F, 1.0F);
                    }
                }
            }
        }

        this.data = Arrays.copyOf(this.data, this.size);
    }

    private boolean level(int r, int c) {
        float h = this.cornerHalf[r][c];
        return this.cornerHalf[r + 1][c] == h && this.cornerHalf[r][c + 1] == h && this.cornerHalf[r + 1][c + 1] == h;
    }

    private void face(int r0, int r1, int c0, int c1, int side) {
        int[][] corners = new int[][]{{r0, c0}, {r1, c0}, {r1, c1}, {r0, c1}};

        for (int[] corner : corners) {
            int r = corner[0];
            int c = corner[1];
            float y = r / this.res;
            float z = c / this.res;
            float e = 0.25F / this.res;
            float dy = (this.thickness.half(y + e, z) - this.thickness.half(y - e, z)) / (2.0F * e);
            float dz = (this.thickness.half(y, z + e) - this.thickness.half(y, z - e)) / (2.0F * e);
            float len = (float)Math.sqrt(1.0F + dy * dy + dz * dz);
            this.vertex(
                side * this.cornerHalf[r][c], y, z, (float)(this.texU + c) / this.texSize, (float)(this.texV + r) / this.texSize, side / len, -dy / len, -dz / len
            );
        }
    }

    private void wall(int ar, int ac, int br, int bc, int r, int c, float nx, float ny, float nz) {
        float u = (this.texU + c + 0.5F) / this.texSize;
        float v = (this.texV + r + 0.5F) / this.texSize;
        float ha = this.cornerHalf[ar][ac];
        float hb = this.cornerHalf[br][bc];
        this.vertex(ha, ar / this.res, ac / this.res, u, v, nx, ny, nz);
        this.vertex(hb, br / this.res, bc / this.res, u, v, nx, ny, nz);
        this.vertex(-hb, br / this.res, bc / this.res, u, v, nx, ny, nz);
        this.vertex(-ha, ar / this.res, ac / this.res, u, v, nx, ny, nz);
    }

    private void vertex(float x, float y, float z, float u, float v, float nx, float ny, float nz) {
        if (this.size + 8 > this.data.length) {
            this.data = Arrays.copyOf(this.data, this.data.length * 2);
        }

        this.data[this.size++] = x;
        this.data[this.size++] = y - this.pivotY;
        this.data[this.size++] = z - this.pivotZ;
        this.data[this.size++] = u;
        this.data[this.size++] = v;
        this.data[this.size++] = nx;
        this.data[this.size++] = ny;
        this.data[this.size++] = nz;
    }

    void emit(Pose pose, VertexConsumer out, int light) {
        this.emit(pose, out, light, -1);
    }

    void emit(Pose pose, VertexConsumer out, int light, int color) {
        for (int k = 0; k < this.size; k += 8) {
            out.addVertex(pose, this.data[k], this.data[k + 1], this.data[k + 2])
                .setColor(color)
                .setUv(this.data[k + 3], this.data[k + 4])
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, this.data[k + 5], this.data[k + 6], this.data[k + 7]);
        }
    }

    interface Thickness {
        float half(float f, float g);
    }
}
