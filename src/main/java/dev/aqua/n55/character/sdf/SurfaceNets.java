/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 *
 * Ported from 55N Client with its author's permission.
 */
package dev.aqua.n55.character.sdf;

import java.util.Arrays;

public final class SurfaceNets {
    private static final int[][] EDGES = new int[][]{{0, 1}, {2, 3}, {4, 5}, {6, 7}, {0, 2}, {1, 3}, {4, 6}, {5, 7}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};

    private SurfaceNets() {
    }

    public static SurfaceNets.Mesh mesh(Shape shape, float minX, float minY, float minZ, float maxX, float maxY, float maxZ, float cell) {
        int nx = (int)Math.ceil((maxX - minX) / cell) + 1;
        int ny = (int)Math.ceil((maxY - minY) / cell) + 1;
        int nz = (int)Math.ceil((maxZ - minZ) / cell) + 1;
        float[] field = new float[nx * ny * nz];

        for (int k = 0; k < nz; k++) {
            for (int j = 0; j < ny; j++) {
                for (int i = 0; i < nx; i++) {
                    field[(k * ny + j) * nx + i] = shape.dist(minX + i * cell, minY + j * cell, minZ + k * cell);
                }
            }
        }

        int cx = nx - 1;
        int cy = ny - 1;
        int cz = nz - 1;
        int[] vertexOf = new int[cx * cy * cz];
        Arrays.fill(vertexOf, -1);
        float[] verts = new float[3072];
        int count = 0;
        float[] corner = new float[8];

        for (int k = 0; k < cz; k++) {
            for (int j = 0; j < cy; j++) {
                for (int i = 0; i < cx; i++) {
                    int mask = 0;

                    for (int c = 0; c < 8; c++) {
                        corner[c] = field[((k + (c >> 2 & 1)) * ny + j + (c >> 1 & 1)) * nx + i + (c & 1)];
                        if (corner[c] < 0.0F) {
                            mask |= 1 << c;
                        }
                    }

                    if (mask != 0 && mask != 255) {
                        float sx = 0.0F;
                        float sy = 0.0F;
                        float sz = 0.0F;
                        int crossings = 0;

                        for (int[] edge : EDGES) {
                            float a = corner[edge[0]];
                            float b = corner[edge[1]];
                            if (a < 0.0F != b < 0.0F) {
                                float t = a / (a - b);
                                int ca = edge[0];
                                int cb = edge[1];
                                sx += (ca & 1) + t * ((cb & 1) - (ca & 1));
                                sy += (ca >> 1 & 1) + t * ((cb >> 1 & 1) - (ca >> 1 & 1));
                                sz += (ca >> 2 & 1) + t * ((cb >> 2 & 1) - (ca >> 2 & 1));
                                crossings++;
                            }
                        }

                        if (3 * count + 3 > verts.length) {
                            verts = Arrays.copyOf(verts, verts.length * 2);
                        }

                        verts[3 * count] = minX + (i + sx / crossings) * cell;
                        verts[3 * count + 1] = minY + (j + sy / crossings) * cell;
                        verts[3 * count + 2] = minZ + (k + sz / crossings) * cell;
                        vertexOf[(k * cy + j) * cx + i] = count++;
                    }
                }
            }
        }

        int[] quads = new int[4096];
        int quadCount = 0;

        for (int k = 0; k < nz; k++) {
            for (int j = 0; j < ny; j++) {
                for (int i = 0; i < nx; i++) {
                    boolean inside = field[(k * ny + j) * nx + i] < 0.0F;

                    for (int axis = 0; axis < 3; axis++) {
                        int i2 = i + (axis == 0 ? 1 : 0);
                        int j2 = j + (axis == 1 ? 1 : 0);
                        int k2 = k + (axis == 2 ? 1 : 0);
                        if (i2 < nx && j2 < ny && k2 < nz && inside != field[(k2 * ny + j2) * nx + i2] < 0.0F) {
                            int[] a = cellsRound(i, j, k, axis);
                            if (a != null) {
                                int v0 = cell(vertexOf, a[0], a[1], a[2], cx, cy, cz);
                                int v1 = cell(vertexOf, a[3], a[4], a[5], cx, cy, cz);
                                int v2 = cell(vertexOf, a[6], a[7], a[8], cx, cy, cz);
                                int v3 = cell(vertexOf, a[9], a[10], a[11], cx, cy, cz);
                                if (v0 >= 0 && v1 >= 0 && v2 >= 0 && v3 >= 0) {
                                    if (4 * quadCount + 4 > quads.length) {
                                        quads = Arrays.copyOf(quads, quads.length * 2);
                                    }

                                    if (inside) {
                                        quads[4 * quadCount] = v0;
                                        quads[4 * quadCount + 1] = v1;
                                        quads[4 * quadCount + 2] = v2;
                                        quads[4 * quadCount + 3] = v3;
                                    } else {
                                        quads[4 * quadCount] = v0;
                                        quads[4 * quadCount + 1] = v3;
                                        quads[4 * quadCount + 2] = v2;
                                        quads[4 * quadCount + 3] = v1;
                                    }

                                    quadCount++;
                                }
                            }
                        }
                    }
                }
            }
        }

        if (quadCount == 0) {
            return SurfaceNets.Mesh.EMPTY;
        }

        float e = cell * 0.5F;
        float[] normals = new float[3 * count];
        int[] colors = new int[count];

        for (int v = 0; v < count; v++) {
            float x = verts[3 * v];
            float y = verts[3 * v + 1];
            float z = verts[3 * v + 2];
            float gx = shape.dist(x + e, y, z) - shape.dist(x - e, y, z);
            float gy = shape.dist(x, y + e, z) - shape.dist(x, y - e, z);
            float gz = shape.dist(x, y, z + e) - shape.dist(x, y, z - e);
            float len = (float)Math.sqrt(gx * gx + gy * gy + gz * gz);
            if (len < 1.0E-6F) {
                len = 1.0F;
            }

            normals[3 * v] = gx / len;
            normals[3 * v + 1] = gy / len;
            normals[3 * v + 2] = gz / len;
            colors[v] = shape.color(x, y, z);
        }

        float[] outPos = new float[12 * quadCount];
        float[] outNormal = new float[12 * quadCount];
        int[] outColor = new int[4 * quadCount];

        for (int q = 0; q < 4 * quadCount; q++) {
            int v = quads[q];
            System.arraycopy(verts, 3 * v, outPos, 3 * q, 3);
            System.arraycopy(normals, 3 * v, outNormal, 3 * q, 3);
            outColor[q] = colors[v];
        }

        return new SurfaceNets.Mesh(outPos, outNormal, outColor, quadCount);
    }

    private static int[] cellsRound(int i, int j, int k, int axis) {
        return switch (axis) {
            case 0 -> j >= 1 && k >= 1 ? new int[]{i, j - 1, k - 1, i, j, k - 1, i, j, k, i, j - 1, k} : null;
            case 1 -> i >= 1 && k >= 1 ? new int[]{i - 1, j, k - 1, i - 1, j, k, i, j, k, i, j, k - 1} : null;
            default -> i >= 1 && j >= 1 ? new int[]{i - 1, j - 1, k, i, j - 1, k, i, j, k, i - 1, j, k} : null;
        };
    }

    private static int cell(int[] vertexOf, int i, int j, int k, int cx, int cy, int cz) {
        return i >= 0 && j >= 0 && k >= 0 && i < cx && j < cy && k < cz ? vertexOf[(k * cy + j) * cx + i] : -1;
    }

    public record Mesh(float[] positions, float[] normals, int[] colors, int quads) {
        public static final SurfaceNets.Mesh EMPTY = new SurfaceNets.Mesh(new float[0], new float[0], new int[0], 0);
    }
}
