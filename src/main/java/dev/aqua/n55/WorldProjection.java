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

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class WorldProjection {
    private static final Matrix4f VIEW_PROJECTION = new Matrix4f();
    private static final Vector3f FORWARD = new Vector3f(0.0F, 0.0F, -1.0F);
    private static Vec3 cameraPos = Vec3.ZERO;
    private static boolean ready;
    private static float projectionScaleY = 1.0F;

    private WorldProjection() {
    }

    public static void capture(Camera camera, Matrix4f view, Matrix4f projection) {
        VIEW_PROJECTION.set(projection).mul(view);
        projectionScaleY = projection.m11();
        cameraPos = camera.position();
        FORWARD.set(camera.forwardVector());
        ready = true;
    }

    /** For the HUD, which is put together before the world of the same frame is drawn. */
    static void capture(CameraRenderState camera) {
        VIEW_PROJECTION.set(camera.projectionMatrix).mul(camera.viewRotationMatrix);
        projectionScaleY = camera.projectionMatrix.m11();
        cameraPos = camera.pos;
        ready = true;
    }

    public static Matrix4f skyInverse(Matrix4f dest) {
        return VIEW_PROJECTION.invert(dest);
    }

    public static float projectionScaleY() {
        return projectionScaleY;
    }

    public static boolean ready() {
        return ready;
    }

    public static Vec3 cameraPos() {
        return cameraPos;
    }

    public static Vector3f forward() {
        return FORWARD;
    }

    public static Vector4f toClip(double x, double y, double z, Vector4f dest) {
        dest.set((float)(x - cameraPos.x), (float)(y - cameraPos.y), (float)(z - cameraPos.z), 1.0F);
        return VIEW_PROJECTION.transform(dest);
    }

    public static Vector4f toClipDirection(double x, double y, double z, Vector4f dest) {
        dest.set((float)x, (float)y, (float)z, 0.0F);
        return VIEW_PROJECTION.transform(dest);
    }
}
