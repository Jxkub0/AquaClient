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

import java.util.EnumMap;
import java.util.Map;

public final class KnifeTricks {
    public static final KnifeTricks.Trick FLIP_OPEN = trick("Flip Open", 1.1F)
        .key(KnifeTricks.Channel.BITE, 0.0F, 180.0F, 0.5F, 180.0F, 0.78F, 0.0F, 1.0F, 0.0F)
        .key(KnifeTricks.Channel.SAFE, 0.0F, 180.0F, 0.28F, 0.0F, 1.0F, 0.0F)
        .key(KnifeTricks.Channel.YAW, 0.0F, 0.0F, 0.3F, 0.0F, 0.75F, 360.0F, 1.0F, 360.0F)
        .key(KnifeTricks.Channel.ROLL, 0.0F, -40.0F, 0.3F, 20.0F, 0.8F, -10.0F, 1.0F, 0.0F)
        .key(KnifeTricks.Channel.Y, 0.0F, -0.15F, 0.4F, 0.05F, 1.0F, 0.0F)
        .build();
    public static final KnifeTricks.Trick FAN = trick("Fan", 1.4F)
        .key(KnifeTricks.Channel.SAFE, 0.0F, 0.0F, 0.15F, 180.0F, 0.3F, 180.0F, 0.45F, 0.0F, 0.6F, 0.0F, 0.75F, 180.0F, 0.9F, 0.0F, 1.0F, 0.0F)
        .key(KnifeTricks.Channel.BITE, 0.0F, 0.0F, 0.22F, 0.0F, 0.37F, 180.0F, 0.52F, 0.0F, 1.0F, 0.0F)
        .key(KnifeTricks.Channel.YAW, 0.0F, 0.0F, 0.5F, 360.0F, 1.0F, 720.0F)
        .key(KnifeTricks.Channel.ROLL, 0.0F, 0.0F, 0.25F, 25.0F, 0.5F, -25.0F, 0.75F, 25.0F, 1.0F, 0.0F)
        .build();
    public static final KnifeTricks.Trick AERIAL = trick("Aerial", 1.3F)
        .key(KnifeTricks.Channel.Y, 0.0F, 0.0F, 0.15F, -0.05F, 0.45F, 0.55F, 0.75F, 0.1F, 0.9F, -0.03F, 1.0F, 0.0F)
        .key(KnifeTricks.Channel.Z, 0.0F, 0.0F, 0.45F, -0.12F, 1.0F, 0.0F)
        .key(KnifeTricks.Channel.PITCH, 0.0F, 0.0F, 0.15F, 0.0F, 0.85F, 720.0F, 1.0F, 720.0F)
        .key(KnifeTricks.Channel.BITE, 0.0F, 0.0F, 0.3F, 120.0F, 0.5F, 200.0F, 0.7F, 90.0F, 0.9F, 0.0F, 1.0F, 0.0F)
        .key(KnifeTricks.Channel.SAFE, 0.0F, 0.0F, 0.35F, -150.0F, 0.6F, 40.0F, 0.85F, 0.0F, 1.0F, 0.0F)
        .build();
    public static final KnifeTricks.Trick HELICOPTER = trick("Helicopter", 1.2F)
        .key(KnifeTricks.Channel.ROLL, 0.0F, 0.0F, 0.1F, 0.0F, 0.9F, 720.0F, 1.0F, 720.0F)
        .key(KnifeTricks.Channel.BITE, 0.0F, 0.0F, 0.2F, 70.0F, 0.8F, 70.0F, 1.0F, 0.0F)
        .key(KnifeTricks.Channel.SAFE, 0.0F, 0.0F, 0.2F, -70.0F, 0.8F, -70.0F, 1.0F, 0.0F)
        .key(KnifeTricks.Channel.X, 0.0F, 0.0F, 0.2F, -0.08F, 0.8F, -0.08F, 1.0F, 0.0F)
        .build();
    public static final KnifeTricks.Trick INSPECT = trick("Inspect", 2.0F)
        .key(KnifeTricks.Channel.YAW, 0.0F, 0.0F, 0.25F, -70.0F, 0.55F, -70.0F, 0.7F, 40.0F, 0.9F, 40.0F, 1.0F, 0.0F)
        .key(KnifeTricks.Channel.PITCH, 0.0F, 0.0F, 0.25F, 15.0F, 0.7F, -10.0F, 1.0F, 0.0F)
        .key(KnifeTricks.Channel.X, 0.0F, 0.0F, 0.25F, -0.15F, 0.7F, -0.05F, 1.0F, 0.0F)
        .key(KnifeTricks.Channel.Y, 0.0F, 0.0F, 0.25F, 0.08F, 0.7F, 0.08F, 1.0F, 0.0F)
        .build();
    public static final KnifeTricks.Trick[] ALL = new KnifeTricks.Trick[]{FLIP_OPEN, FAN, AERIAL, HELICOPTER, INSPECT};

    private KnifeTricks() {
    }

    public static KnifeTricks.Trick byName(String name) {
        for (KnifeTricks.Trick trick : ALL) {
            if (trick.name.equals(name)) {
                return trick;
            }
        }

        return FLIP_OPEN;
    }

    private static float ease(float t) {
        return t < 0.5F ? 4.0F * t * t * t : 1.0F - (float)Math.pow(-2.0F * t + 2.0F, 3.0) / 2.0F;
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static KnifeTricks.Builder trick(String name, float seconds) {
        return new KnifeTricks.Builder(name, seconds);
    }

    private static final class Builder {
        private final String name;
        private final float seconds;
        private final Map<KnifeTricks.Channel, float[][]> keys = new EnumMap<>(KnifeTricks.Channel.class);

        Builder(String name, float seconds) {
            this.name = name;
            this.seconds = seconds;
        }

        KnifeTricks.Builder key(KnifeTricks.Channel channel, float... timesAndValues) {
            float[][] frames = new float[timesAndValues.length / 2][];

            for (int i = 0; i < frames.length; i++) {
                frames[i] = new float[]{timesAndValues[i * 2], timesAndValues[i * 2 + 1]};
            }

            this.keys.put(channel, frames);
            return this;
        }

        KnifeTricks.Trick build() {
            return new KnifeTricks.Trick(this.name, this.seconds, this.keys);
        }
    }

    public enum Channel {
        X,
        Y,
        Z,
        PITCH,
        YAW,
        ROLL,
        BITE,
        SAFE;
    }

    public record Trick(String name, float seconds, Map<KnifeTricks.Channel, float[][]> keys) {
        public float sample(KnifeTricks.Channel channel, float t) {
            float[][] frames = this.keys.get(channel);
            if (frames == null) {
                return 0.0F;
            }

            if (t <= frames[0][0]) {
                return frames[0][1];
            }

            for (int i = 1; i < frames.length; i++) {
                if (t <= frames[i][0]) {
                    float span = frames[i][0] - frames[i - 1][0];
                    float local = span <= 0.0F ? 1.0F : (t - frames[i - 1][0]) / span;
                    return KnifeTricks.lerp(frames[i - 1][1], frames[i][1], KnifeTricks.ease(local));
                }
            }

            return frames[frames.length - 1][1];
        }
    }
}
