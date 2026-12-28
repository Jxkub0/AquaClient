/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 *
 * Ported from 55N Client with its author's permission.
 */
package dev.aqua.n55.character;

import dev.aqua.n55.character.sdf.Shape;
import dev.aqua.n55.character.sdf.SurfaceNets;
import java.util.EnumMap;
import java.util.Map;

public abstract class SdfDesign implements CharacterDesign {
    private static final float SCAN_MIN_X = -20.0F;
    private static final float SCAN_MAX_X = 20.0F;
    private static final float SCAN_MIN_Y = -4.0F;
    private static final float SCAN_MAX_Y = 50.0F;
    private static final float SCAN_MIN_Z = -20.0F;
    private static final float SCAN_MAX_Z = 24.0F;
    private final String name;

    protected SdfDesign(String name) {
        this.name = name;
    }

    @Override
    public String name() {
        return this.name;
    }

    protected abstract Shape part(BodyPart bodyPart);

    @Override
    public CharacterModel bake(CharacterDesign.Detail detail) {
        Map<BodyPart, SurfaceNets.Mesh> meshes = new EnumMap<>(BodyPart.class);

        for (BodyPart part : BodyPart.values()) {
            Shape shape = this.part(part);
            if (shape != null) {
                float[] box = bounds(shape);
                if (box != null) {
                    meshes.put(part, SurfaceNets.mesh(shape, box[0], box[1], box[2], box[3], box[4], box[5], detail.cell));
                }
            }
        }

        return CharacterModel.fromDesignMeshes(this.name, meshes);
    }

    private static float[] bounds(Shape shape) {
        float minX = Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float minZ = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        float maxZ = -Float.MAX_VALUE;

        for (float z = -20.0F; z <= 24.0F; z++) {
            for (float y = -4.0F; y <= 50.0F; y++) {
                for (float x = -20.0F; x <= 20.0F; x++) {
                    if (!(shape.dist(x, y, z) > 0.9F)) {
                        minX = Math.min(minX, x);
                        minY = Math.min(minY, y);
                        minZ = Math.min(minZ, z);
                        maxX = Math.max(maxX, x);
                        maxY = Math.max(maxY, y);
                        maxZ = Math.max(maxZ, z);
                    }
                }
            }
        }

        return minX > maxX ? null : new float[]{minX - 1.5F, minY - 1.5F, minZ - 1.5F, maxX + 1.5F, maxY + 1.5F, maxZ + 1.5F};
    }
}
