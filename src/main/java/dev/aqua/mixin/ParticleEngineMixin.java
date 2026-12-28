/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.aqua.Hooks;
import dev.aqua.MoreMods;
import dev.aqua.n55.NoExplosions;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParticleEngine.class)
public abstract class ParticleEngineMixin {
    @Unique private static boolean aqua$more;

    @Shadow public abstract Particle createParticle(ParticleOptions options, double x, double y, double z, double vx, double vy, double vz);

    @Inject(method = "createParticle", at = @At("HEAD"), cancellable = true)
    private void aqua$hide(ParticleOptions options, double x, double y, double z, double vx, double vy, double vz,
                           CallbackInfoReturnable<Particle> cir) {
        if (aqua$more) return;
        int n = Hooks.particles(options, x, y, z);
        if (n == 0 || NoExplosions.hides(options) || MoreMods.leavesOut()) {
            cir.setReturnValue(null);
            return;
        }
        if (n == 1) return;
        aqua$more = true;
        try {
            // Not quite in the same place, or nobody would see that there are more.
            for (int i = 1; i < n; i++)
                createParticle(options, x + (Math.random() - 0.5) * 0.3, y + (Math.random() - 0.5) * 0.3, z + (Math.random() - 0.5) * 0.3, vx * 1.2, vy, vz * 1.2);
        } finally {
            aqua$more = false;
        }
    }

    @ModifyReturnValue(method = "createParticle", at = @At("RETURN"), require = 0)
    private Particle aqua$color(Particle particle, ParticleOptions options) {
        int color = Hooks.spark(options);
        if (color != 0 && particle instanceof SingleQuadParticle spark) spark.setColor((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f);
        return particle;
    }
}
