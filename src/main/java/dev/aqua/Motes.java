/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Small lights that move once per tick and are drawn in between. */
final class Motes {
    static final class Mote {
        double x, y, z, oldX, oldY, oldZ, vx, vy, vz;
        /** 0..1, different for each: spreads colours, sizes and rhythms. */
        final double seed = Math.random();
        int age;
        final int life;

        Mote(double x, double y, double z, int life) {
            this.x = oldX = x;
            this.y = oldY = y;
            this.z = oldZ = z;
            this.life = life;
        }

        double x(float delta) { return oldX + (x - oldX) * delta; }
        double y(float delta) { return oldY + (y - oldY) * delta; }
        double z(float delta) { return oldZ + (z - oldZ) * delta; }

        /** Fades in and out at both ends of its life, given in ticks. */
        double presence(float delta, double ramp) {
            double t = age + delta;
            return Math.clamp(Math.min(t, life - t) / ramp, 0, 1);
        }

        double left(float delta) { return Math.clamp(1 - (age + delta) / life, 0, 1); }
    }

    final List<Mote> all = new ArrayList<>();

    static double spread(double range) { return (Math.random() * 2 - 1) * range; }

    /** Moves every light by its speed and drops those that are too old or no longer wanted. */
    void step(Predicate<Mote> keep) {
        for (Mote m : all) {
            m.oldX = m.x;
            m.oldY = m.y;
            m.oldZ = m.z;
            m.x += m.vx;
            m.y += m.vy;
            m.z += m.vz;
            m.age++;
        }
        all.removeIf(m -> m.age >= m.life || !keep.test(m));
    }
}
