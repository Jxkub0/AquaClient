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
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

public class HitParticles extends Nova {
    private static final String CRIT = "Crit";
    private static final String MAGIC = "Magic";
    private static final String HEARTS = "Hearts";
    private static final String FLAME = "Flame";
    private static final String SOUL_FIRE = "Soul Fire";
    private static final String TOTEM = "Totem";
    private static final String STARS = "Stars";
    private static final String SPARKS = "Sparks";
    private static final String GLOW = "Glow";
    public final ModeSetting type = this.add(
        new ModeSetting(
            "Particle", "What bursts out when you hit something.", "Magic", "Crit", "Magic", "Hearts", "Flame", "Soul Fire", "Totem", "Stars", "Sparks", "Glow"
        )
    );
    public final NumberSetting amount = this.add(new NumberSetting("Amount", "Particles per hit.", 12.0, 1.0, 60.0, 1.0));
    public final NumberSetting spread = this.add(new NumberSetting("Spread", "How fast they fly out.", 0.3, 0.05, 1.0, 0.05));

    public HitParticles() {
        super(Visuals.Group.WORLD, "Hit Particles", "Bursts of particles out of whatever you hit.");
    }

    public static void onAttack(Entity target) {
        HitParticles module = Nova.get(HitParticles.class);
        if (module.isEnabled() && mc.level != null && target != null) {
            SimpleParticleType particle = switch (module.type.get()) {
                case "Crit" -> ParticleTypes.CRIT;
                case "Hearts" -> ParticleTypes.HEART;
                case "Flame" -> ParticleTypes.FLAME;
                case "Soul Fire" -> ParticleTypes.SOUL_FIRE_FLAME;
                case "Totem" -> ParticleTypes.TOTEM_OF_UNDYING;
                case "Stars" -> ParticleTypes.END_ROD;
                case "Sparks" -> ParticleTypes.ELECTRIC_SPARK;
                case "Glow" -> ParticleTypes.GLOW;
                default -> ParticleTypes.ENCHANTED_HIT;
            };
            ThreadLocalRandom rnd = ThreadLocalRandom.current();
            AABB box = target.getBoundingBox();
            double s = module.spread.get();

            for (int i = 0; i < module.amount.get(); i++) {
                double x = rnd.nextDouble(box.minX, box.maxX);
                double y = rnd.nextDouble(box.minY, box.maxY);
                double z = rnd.nextDouble(box.minZ, box.maxZ);
                mc.level.addParticle(particle, true, false, x, y, z, rnd.nextDouble(-s, s), rnd.nextDouble(-s * 0.3, s), rnd.nextDouble(-s, s));
            }
        }
    }
}
