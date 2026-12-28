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
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;

public class NoExplosions extends Nova {
    private static NoExplosions instance;
    public final BooleanSetting big = this.add(new BooleanSetting("Big Explosions", "Hides the large explosion clouds.", true));
    public final BooleanSetting small = this.add(new BooleanSetting("Small Explosions", "Hides the small puffs too.", true));
    public final BooleanSetting mute = this.add(new BooleanSetting("Mute Sound", "Silences explosion bangs.", false));

    public NoExplosions() {
        super(Visuals.Group.WORLD, "No Explosions", "Hides explosion clouds so you can see during crystal PvP.");
        instance = this;
    }

    public static boolean hides(ParticleOptions options) {
        if (instance != null && instance.isEnabled()) {
            ParticleType<?> type = options.getType();
            return instance.big.get() && type == ParticleTypes.EXPLOSION_EMITTER || instance.small.get() && type == ParticleTypes.EXPLOSION;
        } else {
            return false;
        }
    }

    public static boolean mutes(Identifier sound) {
        return instance != null && instance.isEnabled() && instance.mute.get() && sound.getPath().contains("explode");
    }
}
