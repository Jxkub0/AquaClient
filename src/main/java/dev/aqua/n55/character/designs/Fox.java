/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 *
 * Ported from 55N Client with its author's permission.
 */
package dev.aqua.n55.character.designs;

import dev.aqua.n55.character.BodyPart;
import dev.aqua.n55.character.SdfDesign;
import dev.aqua.n55.character.sdf.Shape;
import dev.aqua.n55.character.sdf.Shapes;

public final class Fox extends SdfDesign {
    private static final int ORANGE = 15234346;
    private static final int WHITE = 16249320;
    private static final int DARK = 2826525;
    private static final int AMBER = 15905331;

    public Fox() {
        super("Fox");
    }

    @Override
    protected Shape part(BodyPart part) {
        return switch (part) {
            case HEAD -> head();
            case BODY -> body();
            case RIGHT_ARM -> arm();
            case LEFT_ARM -> arm().flipX();
            case RIGHT_LEG -> leg();
            case LEFT_LEG -> leg().flipX();
        };
    }

    private static Shape head() {
        Shape skull = Shapes.ellipsoid(0.0F, 28.5F, 0.0F, 4.2F, 3.9F, 4.0F).paint(15234346).decal(Fox::eyes);
        Shape snout = Shapes.cone(0.0F, 27.3F, -2.8F, 2.0F, 0.0F, 26.6F, -6.4F, 0.9F).paint((x, y, z) -> 0xFF000000 | (y > 27.0F ? 15234346 : 16249320));
        Shape nose = Shapes.sphere(0.0F, 26.9F, -7.1F, 0.6F).paint(2826525);
        Shape ears = Shapes.cone(2.6F, 31.2F, 0.2F, 1.6F, 3.4F, 35.5F, 0.6F, 0.3F).mirrorX().paint((x, y, z) -> 0xFF000000 | (y > 34.2F ? 2826525 : 15234346));
        Shape cheeks = Shapes.ellipsoid(3.3F, 26.8F, -1.0F, 1.6F, 1.2F, 1.5F).mirrorX().paint(16249320);
        Shape neck = Shapes.cone(0.0F, 23.5F, 0.3F, 1.6F, 0.0F, 26.0F, 0.3F, 1.8F).paint(16249320);
        return Shapes.union(0.7F, skull, snout, nose, ears, cheeks, neck);
    }

    private static int eyes(float x, float y, float z) {
        if (z > -2.5F) {
            return 0;
        } else {
            float ex = Math.abs(x) - 1.7F;
            float ey = y - 29.2F;
            if (ex * ex / 0.55F + ey * ey / 0.75F > 1.0F) {
                return 0;
            } else if (Math.abs(ex) < 0.18F) {
                return -13950691;
            } else {
                return ex * ex + (ey - 0.4F) * (ey - 0.4F) < 0.04F ? -1 : -871885;
            }
        }
    }

    private static Shape body() {
        Shape torso = Shapes.ellipsoid(0.0F, 18.5F, 0.0F, 3.6F, 5.5F, 2.3F)
            .paint(15234346)
            .decal((x, y, z) -> z < -1.2F && x * x / 4.8F + (y - 18.0F) * (y - 18.0F) / 22.0F < 1.0F ? -527896 : 0);
        Shape fluff = Shapes.ellipsoid(0.0F, 21.5F, -1.6F, 2.3F, 1.8F, 1.0F).paint(16249320);
        Shape tail = Shapes.union(
                0.8F,
                Shapes.cone(0.0F, 13.8F, 2.0F, 1.2F, 0.0F, 12.5F, 5.5F, 2.4F),
                Shapes.cone(0.0F, 12.5F, 5.5F, 2.4F, 0.0F, 14.5F, 9.0F, 1.9F),
                Shapes.sphere(0.0F, 15.2F, 10.0F, 1.4F)
            )
            .paint((x, y, z) -> 0xFF000000 | (z > 8.8F ? 16249320 : 15234346));
        return Shapes.union(0.6F, torso, fluff, tail);
    }

    private static Shape arm() {
        Shape limb = Shapes.cone(-5.3F, 22.0F, 0.0F, 1.5F, -5.5F, 14.2F, 0.0F, 1.25F).paint(15234346);
        Shape paw = Shapes.ellipsoid(-5.5F, 13.2F, 0.0F, 1.25F, 1.2F, 1.15F).paint(2826525);
        return Shapes.union(0.4F, limb, paw);
    }

    private static Shape leg() {
        Shape thigh = Shapes.cone(-1.9F, 12.5F, 0.2F, 1.9F, -1.9F, 4.5F, 0.4F, 1.3F).paint(15234346);
        Shape shin = Shapes.cone(-1.9F, 4.5F, 0.4F, 1.3F, -1.9F, 1.0F, 0.0F, 1.1F).paint(2826525);
        Shape foot = Shapes.ellipsoid(-1.9F, 0.8F, -0.9F, 1.3F, 0.8F, 2.0F).paint(2826525);
        return Shapes.union(0.4F, thigh, shin, foot);
    }
}
