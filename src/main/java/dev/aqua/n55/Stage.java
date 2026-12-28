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

import com.mojang.blaze3d.systems.RenderSystem;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.entity.player.AttackEntityEvent;
import meteordevelopment.meteorclient.events.render.GetFovEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.render.RenderAfterWorldEvent;
import meteordevelopment.meteorclient.events.world.BlockUpdateEvent;
import meteordevelopment.meteorclient.utils.render.RenderUtils;
import meteordevelopment.orbit.EventHandler;
import meteordevelopment.orbit.EventPriority;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;

/** Runs the ported visuals at the points of a frame where 55N drew them. */
final class Stage {
    private static final WorldOverlay.Frame FRAME = new WorldOverlay.Frame();

    private Stage() {}

    static void start() { MeteorClient.EVENT_BUS.subscribe(Stage.class); }

    @EventHandler(priority = EventPriority.LOW)
    private static void onRender(Render3DEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.gui.hud.isHidden()) return;
        WorldProjection.capture(mc.gameRenderer.mainCamera(), RenderSystem.getModelViewMatrixCopy(), RenderUtils.projection);
        FRAME.screenW = mc.getWindow().getWidth();
        FRAME.screenH = mc.getWindow().getHeight();
        FRAME.partialTick = event.tickDelta;
        Canvas.begin();
        try {
            for (Nova module : Nova.all()) if (module.isEnabled()) module.render(FRAME);
        } finally {
            Canvas.end();
        }
    }

    @EventHandler
    private static void onWorldDrawn(RenderAfterWorldEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        ColorGrading.apply();
        MotionBlur.apply();
    }

    @EventHandler
    private static void onBlock(BlockUpdateEvent event) {
        SpawnerBeam.onBlockChanged(event.pos, event.oldState, event.newState);
        BlockNotifier.onBlockChanged(event.pos, event.newState);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    private static void onFov(GetFovEvent event) {
        event.fov = CustomFov.fov(event.fov, Minecraft.getInstance().options.fov().get());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    private static void onAttack(AttackEntityEvent event) {
        TargetEsp.onAttack(event.entity);
        HitParticles.onAttack(event.entity);
    }
}
