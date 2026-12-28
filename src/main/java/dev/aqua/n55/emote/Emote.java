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
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;

public abstract class Emote {
    private final String name;
    private final float seconds;

    protected Emote(String name, float seconds) {
        this.name = name;
        this.seconds = seconds;
    }

    public String name() {
        return this.name;
    }

    public float seconds() {
        return this.seconds;
    }

    public abstract void pose(PlayerModel playerModel, float f);

    public boolean holdsProp(float time) {
        return false;
    }

    public void submitProp(PoseStack pose, SubmitNodeCollector collector, int light, float time) {
    }

    public void tick(LocalPlayer player, float from, float time) {
    }

    protected static float ease(float t) {
        t = Math.max(0.0F, Math.min(1.0F, t));
        return t * t * (3.0F - 2.0F * t);
    }

    protected static float lerp(float from, float to, float t) {
        return from + (to - from) * t;
    }

    protected static float bump(float time, float start, float end) {
        return !(time <= start) && !(time >= end) ? (float)Math.sin((time - start) / (end - start) * Math.PI) : 0.0F;
    }
}
