/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 *
 * Ported from 55N Client with its author's permission.
 */
package dev.aqua.n55.emote;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

public class VapeEmote extends Emote {
    private static final float SHOWN = 0.25F;
    private static final float AT_MOUTH = 0.7F;
    private static final float DRAW_END = 2.3F;
    private static final float LOWERED = 2.9F;
    private static final float EXHALE_START = 2.6F;
    private static final float EXHALE_END = 4.6F;
    private static final float PUT_AWAY = 5.2F;
    private static final float[] MOUTH_POSE = new float[]{-1.8F, -0.63F, 0.0F};
    private static final float[] CHEST_POSE = new float[]{-0.85F, -0.4F, 0.0F};
    private static final float DRAW_LEAN = 0.12F;
    private static final float EXHALE_LEAN = 0.3F;
    private static final float EXHALE_PITCH = 15.0F;
    private final VapeModel model = new VapeModel();
    private final IntSupplier color;
    private final BooleanSupplier sound;

    public VapeEmote(IntSupplier color, BooleanSupplier sound) {
        super("Vape", 5.2F);
        this.color = color;
        this.sound = sound;
    }

    @Override
    public void pose(PlayerModel model, float time) {
        float weight = 1.0F;
        float[] target;
        if (time < 0.7F) {
            target = MOUTH_POSE;
            weight = ease(time / 0.7F);
        } else if (time < 2.3F) {
            target = MOUTH_POSE;
        } else if (time < 2.9F) {
            target = mix(MOUTH_POSE, CHEST_POSE, ease((time - 2.3F) / 0.60000014F));
        } else if (time < 4.6F) {
            target = CHEST_POSE;
        } else {
            target = CHEST_POSE;
            weight = 1.0F - ease((time - 4.6F) / 0.5999999F);
        }

        ModelPart arm = model.rightArm;
        arm.xRot = lerp(arm.xRot, target[0], weight);
        arm.yRot = lerp(arm.yRot, target[1], weight);
        arm.zRot = lerp(arm.zRot, target[2], weight);
        model.head.xRot = model.head.xRot - (0.12F * bump(time, 0.7F, 2.3F) + 0.3F * bump(time, 2.6F, 4.6F));
    }

    private static float[] mix(float[] a, float[] b, float t) {
        return new float[]{lerp(a[0], b[0], t), lerp(a[1], b[1], t), lerp(a[2], b[2], t)};
    }

    @Override
    public boolean holdsProp(float time) {
        return time < 5.2F;
    }

    @Override
    public void submitProp(PoseStack pose, SubmitNodeCollector collector, int light, float time) {
        float scale = Math.min(ease(time / 0.25F), ease((5.2F - time) / 0.25F));
        if (!(scale <= 0.0F)) {
            this.model.submit(pose, collector, light, scale, this.color.getAsInt(), bump(time, 0.7F, 2.3F));
        }
    }

    @Override
    public void tick(LocalPlayer player, float from, float time) {
        if (!(time < 2.6F) && !(from >= 4.6F)) {
            RandomSource random = player.getRandom();
            Vec3 look = Vec3.directionFromRotation(Math.max(-90.0F, player.getXRot() - 15.0F), player.getYRot());
            Vec3 mouth = player.getEyePosition().add(look.scale(0.3)).add(0.0, -0.15, 0.0);
            if (from < 2.6F && this.sound.getAsBoolean()) {
                player.level().playLocalSound(mouth.x, mouth.y, mouth.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.25F, 1.7F, false);
            }

            float progress = (time - 2.6F) / 2.0F;
            int puffs = Math.max(1, Math.round(lerp(10.0F, 2.0F, progress)));
            double push = lerp(0.11F, 0.04F, progress);

            for (int i = 0; i < puffs; i++) {
                double speed = push * (0.6 + random.nextDouble() * 0.8);
                double vx = look.x * speed + random.nextGaussian() * 0.018;
                double vy = look.y * speed + random.nextGaussian() * 0.01 + 0.006;
                double vz = look.z * speed + random.nextGaussian() * 0.018;
                Minecraft.getInstance().particleEngine.createParticle(ParticleTypes.WHITE_SMOKE, mouth.x, mouth.y, mouth.z, vx, vy, vz);
            }
        }
    }
}
