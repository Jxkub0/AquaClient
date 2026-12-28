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
import dev.aqua.n55.character.sdf.Paint;
import dev.aqua.n55.character.sdf.Shape;
import dev.aqua.n55.character.sdf.Shapes;

public final class Frog extends SdfDesign {
    private static final int GREEN = 6142794;
    private static final int BELLY = 15133096;
    private static final int SPOT = 3108394;
    private static final int DARK = 1845784;

    public Frog() {
        super("Frog");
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

    private static int skin(float x, float y, float z) {
        return z > 0.5F && Paint.hash(Math.round(x / 1.4F), Math.round(y / 1.4F), Math.round(z / 1.4F)) > 0.82F ? -13668822 : -10634422;
    }

    private static Shape head() {
        Shape skull = Shapes.ellipsoid(0.0F, 27.6F, -0.3F, 5.0F, 3.4F, 4.2F).paint(Frog::skin).decal((x, y, z) -> {
            if (z > -2.0F) {
                return 0;
            }

            if (Math.abs(y - (26.4F + 0.05F * x * x)) < 0.16F && Math.abs(x) < 3.6F) {
                return -14931432;
            }

            float bx = Math.abs(x) - 3.1F;
            float by = y - 27.0F;
            return bx * bx / 0.5F + by * by / 0.2F < 1.0F ? -1008992 : 0;
        });
        Shape eyes = Shapes.sphere(2.6F, 30.4F, -1.6F, 1.6F).mirrorX().paint((x, y, z) -> {
            if (y > 31.2F) {
                return -10634422;
            }

            float px = Math.abs(x) - 2.6F;
            float py = y - 30.4F;
            return z < -2.6F && px * px / 0.5F + py * py / 0.2F < 1.0F ? -14931432 : -131595;
        });
        return Shapes.union(0.8F, skull, eyes);
    }

    private static Shape body() {
        return Shapes.ellipsoid(0.0F, 17.5F, 0.0F, 4.2F, 6.2F, 3.0F)
            .paint(Frog::skin)
            .decal((x, y, z) -> z < -1.4F && x * x / 8.0F + (y - 16.5F) * (y - 16.5F) / 22.0F < 1.0F ? -1644120 : 0);
    }

    private static Shape arm() {
        Shape limb = Shapes.cone(-5.0F, 21.5F, 0.0F, 1.2F, -5.6F, 14.5F, -0.3F, 1.0F).paint(6142794);
        Shape fingers = Shapes.union(
                0.2F, Shapes.sphere(-5.6F, 13.5F, -0.6F, 0.55F), Shapes.sphere(-6.1F, 13.6F, -0.2F, 0.5F), Shapes.sphere(-5.2F, 13.6F, -0.1F, 0.5F)
            )
            .paint(8047454);
        return Shapes.union(0.4F, limb, fingers);
    }

    private static Shape leg() {
        Shape thigh = Shapes.ellipsoid(-1.9F, 9.0F, 0.0F, 1.9F, 3.4F, 2.1F).paint(Frog::skin);
        Shape shin = Shapes.cone(-1.9F, 6.0F, 0.2F, 1.2F, -1.9F, 1.5F, 0.0F, 1.0F).paint(6142794);
        Shape foot = Shapes.ellipsoid(-2.1F, 0.6F, -1.4F, 1.9F, 0.6F, 2.6F).paint(3108394);
        return Shapes.union(0.4F, thigh, shin, foot);
    }
}
