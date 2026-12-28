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


public final class Shapes {
    private static final int WHITE = -1;

    private Shapes() {
    }

    public static Shape sphere(float cx, float cy, float cz, float r) {
        return new Shapes.Solid() {
            @Override
            public float dist(float x, float y, float z) {
                return Shapes.length(x - cx, y - cy, z - cz) - r;
            }
        };
    }

    public static Shape ellipsoid(float cx, float cy, float cz, float rx, float ry, float rz) {
        return new Shapes.Solid() {
            @Override
            public float dist(float x, float y, float z) {
                float px = (x - cx) / rx;
                float py = (y - cy) / ry;
                float pz = (z - cz) / rz;
                float k0 = Shapes.length(px, py, pz);
                float k1 = Shapes.length(px / rx, py / ry, pz / rz);
                return k1 == 0.0F ? -Math.min(rx, Math.min(ry, rz)) : k0 * (k0 - 1.0F) / k1;
            }
        };
    }

    public static Shape box(float cx, float cy, float cz, float hx, float hy, float hz, float round) {
        return new Shapes.Solid() {
            @Override
            public float dist(float x, float y, float z) {
                float qx = Math.abs(x - cx) - hx + round;
                float qy = Math.abs(y - cy) - hy + round;
                float qz = Math.abs(z - cz) - hz + round;
                float outside = Shapes.length(Math.max(qx, 0.0F), Math.max(qy, 0.0F), Math.max(qz, 0.0F));
                return outside + Math.min(Math.max(qx, Math.max(qy, qz)), 0.0F) - round;
            }
        };
    }

    public static Shape capsule(float ax, float ay, float az, float bx, float by, float bz, float r) {
        return cone(ax, ay, az, r, bx, by, bz, r);
    }

    public static Shape cone(float ax, float ay, float az, float ra, float bx, float by, float bz, float rb) {
        final float bax = bx - ax;
        final float bay = by - ay;
        final float baz = bz - az;
        final float l2 = bax * bax + bay * bay + baz * baz;
        final float rr = ra - rb;
        final float a2 = l2 - rr * rr;
        final float il2 = 1.0F / l2;
        return new Shapes.Solid() {
            @Override
            public float dist(float x, float y, float z) {
                float pax = x - ax;
                float pay = y - ay;
                float paz = z - az;
                float yy = pax * bax + pay * bay + paz * baz;
                float zz = yy - l2;
                float cx = pax * l2 - bax * yy;
                float cy = pay * l2 - bay * yy;
                float cz = paz * l2 - baz * yy;
                float x2 = cx * cx + cy * cy + cz * cz;
                float y2 = yy * yy * l2;
                float z2 = zz * zz * l2;
                float k = Math.signum(rr) * rr * rr * x2;
                if (Math.signum(zz) * a2 * z2 > k) {
                    return (float)Math.sqrt(x2 + z2) * il2 - rb;
                } else {
                    return Math.signum(yy) * a2 * y2 < k ? (float)Math.sqrt(x2 + y2) * il2 - ra : ((float)Math.sqrt(x2 * a2 * il2) + yy * rr) * il2 - ra;
                }
            }
        };
    }

    public static Shape cylinder(float ax, float ay, float az, float bx, float by, float bz, float r) {
        final float bax = bx - ax;
        final float bay = by - ay;
        final float baz = bz - az;
        final float baba = bax * bax + bay * bay + baz * baz;
        return new Shapes.Solid() {
            @Override
            public float dist(float x, float y, float z) {
                float pax = x - ax;
                float pay = y - ay;
                float paz = z - az;
                float paba = pax * bax + pay * bay + paz * baz;
                float px = pax * baba - bax * paba;
                float py = pay * baba - bay * paba;
                float pz = paz * baba - baz * paba;
                float dx = Shapes.length(px, py, pz) - r * baba;
                float dy = Math.abs(paba - baba * 0.5F) - baba * 0.5F;
                float x2 = dx * dx;
                float y2 = dy * dy * baba;
                float d = Math.max(dx, dy) < 0.0F ? -Math.min(x2, y2) : (dx > 0.0F ? x2 : 0.0F) + (dy > 0.0F ? y2 : 0.0F);
                return Math.signum(d) * (float)Math.sqrt(Math.abs(d)) / baba;
            }
        };
    }

    public static Shape torus(float cx, float cy, float cz, float major, float minor) {
        return new Shapes.Solid() {
            @Override
            public float dist(float x, float y, float z) {
                float qx = (float)Math.sqrt((x - cx) * (x - cx) + (z - cz) * (z - cz)) - major;
                return (float)Math.sqrt(qx * qx + (y - cy) * (y - cy)) - minor;
            }
        };
    }

    public static Shape union(float smooth, Shape... shapes) {
        return new Shape() {
            @Override
            public float dist(float x, float y, float z) {
                float d = shapes[0].dist(x, y, z);

                for (int i = 1; i < shapes.length; i++) {
                    d = Shapes.smoothMin(d, shapes[i].dist(x, y, z), smooth);
                }

                return d;
            }

            @Override
            public int color(float x, float y, float z) {
                int best = 0;
                float bestD = Float.MAX_VALUE;

                for (int i = 0; i < shapes.length; i++) {
                    float d = shapes[i].dist(x, y, z);
                    if (d < bestD) {
                        bestD = d;
                        best = i;
                    }
                }

                return shapes[best].color(x, y, z);
            }
        };
    }

    public static Shape union(Shape... shapes) {
        return union(0.0F, shapes);
    }

    public static Shape subtract(float smooth, Shape base, Shape cut) {
        return new Shape() {
            @Override
            public float dist(float x, float y, float z) {
                return -Shapes.smoothMin(-base.dist(x, y, z), cut.dist(x, y, z), smooth);
            }

            @Override
            public int color(float x, float y, float z) {
                return -cut.dist(x, y, z) > base.dist(x, y, z) ? cut.color(x, y, z) : base.color(x, y, z);
            }
        };
    }

    public static Shape intersect(float smooth, Shape a, Shape b) {
        return new Shape() {
            @Override
            public float dist(float x, float y, float z) {
                return -Shapes.smoothMin(-a.dist(x, y, z), -b.dist(x, y, z), smooth);
            }

            @Override
            public int color(float x, float y, float z) {
                return a.color(x, y, z);
            }
        };
    }

    public static Shape halfSpace(float px, float py, float pz, float nx, float ny, float nz) {
        float len = length(nx, ny, nz);
        final float ux = nx / len;
        final float uy = ny / len;
        final float uz = nz / len;
        return new Shapes.Solid() {
            @Override
            public float dist(float x, float y, float z) {
                return (x - px) * ux + (y - py) * uy + (z - pz) * uz;
            }
        };
    }

    static float smoothMin(float a, float b, float k) {
        if (k <= 0.0F) {
            return Math.min(a, b);
        }

        float h = Math.max(k - Math.abs(a - b), 0.0F) / k;
        return Math.min(a, b) - h * h * k * 0.25F;
    }

    static float length(float x, float y, float z) {
        return (float)Math.sqrt(x * x + y * y + z * z);
    }

    private abstract static class Solid extends Shape {
        @Override
        public int color(float x, float y, float z) {
            return -1;
        }
    }
}
