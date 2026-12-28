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

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;

public enum BodyPart {
    HEAD(0.0F, 0.0F, 0.0F),
    BODY(0.0F, 0.0F, 0.0F),
    RIGHT_ARM(-5.0F, 2.0F, 0.0F),
    LEFT_ARM(5.0F, 2.0F, 0.0F),
    RIGHT_LEG(-1.9F, 12.0F, 0.0F),
    LEFT_LEG(1.9F, 12.0F, 0.0F);

    public static final float DESIGN_NECK = 24.0F;
    public final float pivotX;
    public final float pivotY;
    public final float pivotZ;

    BodyPart(float pivotX, float pivotY, float pivotZ) {
        this.pivotX = pivotX;
        this.pivotY = pivotY;
        this.pivotZ = pivotZ;
    }

    public ModelPart of(PlayerModel model) {
        return switch (this) {
            case HEAD -> model.head;
            case BODY -> model.body;
            case RIGHT_ARM -> model.rightArm;
            case LEFT_ARM -> model.leftArm;
            case RIGHT_LEG -> model.rightLeg;
            case LEFT_LEG -> model.leftLeg;
        };
    }

    public float designPivotY() {
        return 24.0F - this.pivotY;
    }
}
