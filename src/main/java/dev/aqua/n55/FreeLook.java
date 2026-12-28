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
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.render.Freecam;
import net.minecraft.client.CameraType;
import net.minecraft.util.Mth;

public class FreeLook extends Nova {
    public final NumberSetting sensitivity = this.add(
        new NumberSetting("Sensitivity", "How fast the camera turns, compared to your normal mouse speed.", 1.0, 0.1, 3.0, 0.1).suffix("x")
    );
    public final BooleanSetting autoThirdPerson = this.add(
        new BooleanSetting("Auto Third Person", "Switches to third person while Free Look is on, so you can see around yourself.", true)
    );
    public final BooleanSetting throughWalls = this.add(
        new BooleanSetting("Through Walls", "Lets the third person camera pass through blocks instead of moving in close.", false)
    );
    public final BooleanSetting scrollZoom = this.add(
        new BooleanSetting("Scroll Zoom", "Scroll to move the third person camera further out or back in, instead of changing hotbar slot.", true)
    );
    public final NumberSetting maxDistance = this.add(
        new NumberSetting("Max Distance", "How far out the camera can zoom.", 32.0, 6.0, 64.0, 1.0).suffix(" blocks")
    );
    public final BooleanSetting smoothZoom = this.add(new BooleanSetting("Smooth Zoom", "Glides to the new distance instead of jumping there.", true));
    private float cameraYaw, cameraPitch;
    /** What to go back to, or null if the view was left alone. */
    private CameraType previous;
    private boolean zoomed;
    private float zoomTarget, zoomNow, normalDistance = 4.0F;
    private long lastZoomFrame;

    public FreeLook() { super(Visuals.Group.FIRST_PERSON, "Free Look", "Look around without turning your player."); }

    @Override
    void onEnable() {
        if (mc.player == null || hidden()) return;
        this.cameraYaw = mc.player.getYRot();
        this.cameraPitch = mc.player.getXRot();
        this.zoomed = false;
        if (this.autoThirdPerson.get()) {
            this.previous = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
    }

    @Override
    void onDisable() {
        if (this.previous != null && mc.options.getCameraType() == CameraType.THIRD_PERSON_BACK) mc.options.setCameraType(this.previous);
        this.previous = null;
    }

    /** The view goes back to normal along with everything else. */
    @Override
    void onPanic(boolean hidden) {
        if (hidden) this.onDisable();
        else this.onEnable();
    }

    /** The module while it steers the camera, else null. */
    public static FreeLook active() {
        FreeLook look = Nova.get(FreeLook.class);
        return look != null && look.isEnabled() && mc.player != null && !Modules.get().isActive(Freecam.class) ? look : null;
    }

    public void turn(double yaw, double pitch) {
        float scale = this.sensitivity.get().floatValue() * 0.15F;
        this.cameraYaw += (float) yaw * scale;
        this.cameraPitch = Mth.clamp(this.cameraPitch + (float) pitch * scale, -90.0F, 90.0F);
    }

    /** True if the wheel moved the camera. */
    public static boolean scroll(double notches) {
        FreeLook look = active();
        if (look == null || !look.scrollZoom.get() || mc.gui.screen() != null || mc.options.getCameraType().isFirstPerson()) return false;
        if (!look.zoomed) {
            look.zoomTarget = look.zoomNow = look.normalDistance;
            look.zoomed = true;
        }
        look.zoomTarget = Mth.clamp(look.zoomTarget * (float) Math.pow(0.85, notches), 1.0F, look.maxDistance.get().floatValue());
        return true;
    }

    public float cameraDistance(float normal) {
        this.normalDistance = normal;
        long now = System.nanoTime();
        float dt = Math.min(0.1F, (now - this.lastZoomFrame) / 1.0E9F);
        this.lastZoomFrame = now;
        if (!this.zoomed) return normal;
        this.zoomTarget = Math.min(this.zoomTarget, this.maxDistance.get().floatValue());
        this.zoomNow = this.smoothZoom.get() ? this.zoomNow + (this.zoomTarget - this.zoomNow) * (1.0F - (float) Math.exp(-dt * 10.0F))
            : this.zoomTarget;
        return this.zoomNow;
    }

    public float cameraYaw() { return this.cameraYaw; }
    public float cameraPitch() { return this.cameraPitch; }
    public boolean throughWalls() { return this.throughWalls.get(); }
}
