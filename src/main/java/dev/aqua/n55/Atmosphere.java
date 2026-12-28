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

public class Atmosphere extends Nova {
    private static final String SNOW = "Snow";
    private static final String ASH = "Ash";
    private static final String PETALS = "Petals";
    private static final String LEAVES = "Pale Leaves";
    private static final String SPORES = "Spores";
    private static final String STARS = "Stars";
    private static final String EMBERS = "Embers";
    private static final String SOULS = "Souls";
    public final ModeSetting preset = this.add(
        new ModeSetting("Preset", "What floats around you.", "Snow", "Snow", "Ash", "Petals", "Pale Leaves", "Spores", "Stars", "Embers", "Souls")
    );
    public final NumberSetting amount = this.add(new NumberSetting("Amount", "Particles added every tick.", 18.0, 1.0, 60.0, 1.0));
    public final NumberSetting radius = this.add(new NumberSetting("Radius", "How far around you they appear.", 12.0, 4.0, 48.0, 1.0).suffix(" blocks"));
    public final NumberSetting wind = this.add(new NumberSetting("Wind", "How hard falling particles are blown sideways.", 0.3, 0.0, 1.0, 0.05));

    public Atmosphere() {
        super(Visuals.Group.ATMOSPHERE, "Atmosphere", "Snow, ash, petals and more drifting through the air around you.");
    }


    @Override
    void tick() {
        if (mc.level != null && mc.player != null && !mc.isPaused()) {
            ThreadLocalRandom rnd = ThreadLocalRandom.current();
            double r = this.radius.get();
            double w = this.wind.get() * 0.08;
            boolean falls = this.preset.is("Snow") || this.preset.is("Ash") || this.preset.is("Petals") || this.preset.is("Pale Leaves");
            boolean rises = this.preset.is("Embers") || this.preset.is("Souls");

            SimpleParticleType type = switch (this.preset.get()) {
                case "Ash" -> ParticleTypes.WHITE_ASH;
                case "Petals" -> ParticleTypes.CHERRY_LEAVES;
                case "Pale Leaves" -> ParticleTypes.PALE_OAK_LEAVES;
                case "Spores" -> ParticleTypes.SPORE_BLOSSOM_AIR;
                case "Stars" -> ParticleTypes.END_ROD;
                case "Embers" -> ParticleTypes.SMALL_FLAME;
                case "Souls" -> ParticleTypes.SOUL;
                default -> ParticleTypes.SNOWFLAKE;
            };

            for (int i = 0; i < this.amount.get(); i++) {
                double x = mc.player.getX() + rnd.nextDouble(-r, r);
                double z = mc.player.getZ() + rnd.nextDouble(-r, r);
                double y = mc.player.getY() + (falls ? rnd.nextDouble(0.0, 12.0) : (rises ? rnd.nextDouble(-2.0, 3.0) : rnd.nextDouble(-1.0, 6.0)));
                double vx = falls ? w : rnd.nextDouble(-0.01, 0.01);
                double vz = falls ? w * 0.4 : rnd.nextDouble(-0.01, 0.01);
                double vy = falls ? -0.06 : (rises ? 0.03 : rnd.nextDouble(-0.005, 0.01));
                if (this.preset.is("Stars")) {
                    vx *= 0.3;
                    vy *= 0.3;
                    vz *= 0.3;
                }

                mc.level.addParticle(type, true, false, x, y, z, vx, vy, vz);
            }
        }
    }
}
