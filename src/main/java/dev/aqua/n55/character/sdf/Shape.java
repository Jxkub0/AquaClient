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


public abstract class Shape {
    public static final int GLOW_ALPHA = 254;

    public abstract float dist(float f, float g, float h);

    public abstract int color(float f, float g, float h);

    public static int glow(int rgb) {
        return -33554432 | rgb & 16777215;
    }

    public static boolean glows(int argb) {
        return argb >>> 24 == 254;
    }

    public Shape paint(int rgb) {
        int color = rgb >>> 24 == 0 ? 0xFF000000 | rgb : rgb;
        return this.paint((x, y, z) -> color);
    }

    public Shape paint(Paint paint) {
        final Shape base = this;
        return new Shape() {
            @Override
            public float dist(float x, float y, float z) {
                return base.dist(x, y, z);
            }

            @Override
            public int color(float x, float y, float z) {
                return paint.at(x, y, z);
            }
        };
    }

    public Shape decal(Paint over) {
        final Shape base = this;
        return new Shape() {
            @Override
            public float dist(float x, float y, float z) {
                return base.dist(x, y, z);
            }

            @Override
            public int color(float x, float y, float z) {
                int c = over.at(x, y, z);
                return c != 0 ? c : base.color(x, y, z);
            }
        };
    }

    public Shape move(float dx, float dy, float dz) {
        Shape base = this;
        return new Shape.Mapped(base) {
            @Override
            void map(float x, float y, float z, float[] out) {
                out[0] = x - dx;
                out[1] = y - dy;
                out[2] = z - dz;
            }
        };
    }

    public Shape rotate(float px, float py, float pz, float pitch, float yaw, float roll) {
        final float[] m = Shape.Rotation.inverse(pitch, yaw, roll);
        Shape base = this;
        return new Shape.Mapped(base) {
            @Override
            void map(float x, float y, float z, float[] out) {
                float lx = x - px;
                float ly = y - py;
                float lz = z - pz;
                out[0] = px + m[0] * lx + m[1] * ly + m[2] * lz;
                out[1] = py + m[3] * lx + m[4] * ly + m[5] * lz;
                out[2] = pz + m[6] * lx + m[7] * ly + m[8] * lz;
            }
        };
    }

    public Shape mirrorX() {
        Shape base = this;
        return new Shape.Mapped(base) {
            @Override
            void map(float x, float y, float z, float[] out) {
                out[0] = Math.abs(x);
                out[1] = y;
                out[2] = z;
            }
        };
    }

    public Shape flipX() {
        Shape base = this;
        return new Shape.Mapped(base) {
            @Override
            void map(float x, float y, float z, float[] out) {
                out[0] = -x;
                out[1] = y;
                out[2] = z;
            }
        };
    }

    public Shape grow(float r) {
        final Shape base = this;
        return new Shape() {
            @Override
            public float dist(float x, float y, float z) {
                return base.dist(x, y, z) - r;
            }

            @Override
            public int color(float x, float y, float z) {
                return base.color(x, y, z);
            }
        };
    }

    public Shape shell(float thickness) {
        final Shape base = this;
        return new Shape() {
            @Override
            public float dist(float x, float y, float z) {
                return Math.abs(base.dist(x, y, z)) - thickness / 2.0F;
            }

            @Override
            public int color(float x, float y, float z) {
                return base.color(x, y, z);
            }
        };
    }

    private abstract static class Mapped extends Shape {
        private final Shape base;
        private final ThreadLocal<float[]> scratch = ThreadLocal.withInitial(() -> new float[3]);

        Mapped(Shape base) {
            this.base = base;
        }

        abstract void map(float f, float g, float h, float[] fs);

        @Override
        public float dist(float x, float y, float z) {
            float[] p = this.scratch.get();
            this.map(x, y, z, p);
            return this.base.dist(p[0], p[1], p[2]);
        }

        @Override
        public int color(float x, float y, float z) {
            float[] p = this.scratch.get();
            this.map(x, y, z, p);
            return this.base.color(p[0], p[1], p[2]);
        }
    }

    static final class Rotation {
        private Rotation() {
        }

        static float[] forward(float pitch, float yaw, float roll) {
            double p = Math.toRadians(pitch);
            double yw = Math.toRadians(yaw);
            double r = Math.toRadians(roll);
            float cp = (float)Math.cos(p);
            float sp = (float)Math.sin(p);
            float cy = (float)Math.cos(yw);
            float sy = (float)Math.sin(yw);
            float cr = (float)Math.cos(r);
            float sr = (float)Math.sin(r);
            float[] rx = new float[]{1.0F, 0.0F, 0.0F, 0.0F, cp, -sp, 0.0F, sp, cp};
            float[] ry = new float[]{cy, 0.0F, sy, 0.0F, 1.0F, 0.0F, -sy, 0.0F, cy};
            float[] rz = new float[]{cr, -sr, 0.0F, sr, cr, 0.0F, 0.0F, 0.0F, 1.0F};
            return mul(ry, mul(rx, rz));
        }

        static float[] inverse(float pitch, float yaw, float roll) {
            float[] m = forward(pitch, yaw, roll);
            return new float[]{m[0], m[3], m[6], m[1], m[4], m[7], m[2], m[5], m[8]};
        }

        private static float[] mul(float[] a, float[] b) {
            float[] out = new float[9];

            for (int r = 0; r < 3; r++) {
                for (int c = 0; c < 3; c++) {
                    out[r * 3 + c] = a[r * 3] * b[c] + a[r * 3 + 1] * b[3 + c] + a[r * 3 + 2] * b[6 + c];
                }
            }

            return out;
        }
    }
}
