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

public final class Yuki extends SdfDesign {
    private static final int SKIN = 16177091;
    private static final int HAIR = 15133942;
    private static final int HAIR_SHADE = 12175070;
    private static final int NAVY = 2634323;
    private static final int WHITE = 16053496;
    private static final int RED = 14168906;
    private static final int SOCK = 15856113;
    private static final int SHOE = 3811882;

    public Yuki() {
        super("Yuki");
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
        Shape face = Shapes.ellipsoid(0.0F, 29.0F, -0.2F, 4.5F, 4.6F, 4.4F).paint(16177091).decal(Yuki::face);
        Shape neck = Shapes.capsule(0.0F, 23.4F, 0.2F, 0.0F, 25.6F, 0.2F, 1.1F).paint(16177091);
        Paint hair = (x, y, z) -> 0xFF000000 | Paint.mix(12175070, 15133942, (y - 12.0F) / 18.0F);
        Shape cap = Shapes.subtract(0.8F, Shapes.sphere(0.0F, 29.8F, 0.5F, 5.0F), Shapes.box(0.0F, 27.1F, -4.6F, 3.9F, 3.3F, 3.0F, 1.2F).paint(hair)).paint(hair);
        Shape bangs = Shapes.union(
                0.5F,
                Shapes.ellipsoid(-2.7F, 31.0F, -4.0F, 1.3F, 1.9F, 0.8F),
                Shapes.ellipsoid(-0.9F, 31.2F, -4.4F, 1.3F, 1.7F, 0.8F),
                Shapes.ellipsoid(0.9F, 31.2F, -4.4F, 1.3F, 1.7F, 0.8F),
                Shapes.ellipsoid(2.7F, 31.0F, -4.0F, 1.3F, 1.9F, 0.8F)
            )
            .paint(hair);
        Shape sideLocks = Shapes.cone(4.3F, 29.0F, -1.8F, 1.3F, 4.0F, 20.5F, -1.6F, 0.6F).mirrorX().paint(hair);
        Shape back = Shapes.cone(1.8F, 28.0F, 3.0F, 3.2F, 1.6F, 12.5F, 2.9F, 1.6F).mirrorX().paint(hair);
        Shape ahoge = Shapes.union(Shapes.capsule(0.0F, 34.4F, 0.3F, 0.6F, 36.0F, -0.8F, 0.35F), Shapes.capsule(0.6F, 36.0F, -0.8F, -0.2F, 36.8F, -1.6F, 0.3F))
            .paint(hair);
        Shape clip = Shapes.union(0.2F, Shapes.sphere(3.7F, 31.6F, -2.5F, 0.7F), Shapes.capsule(3.2F, 31.6F, -2.8F, 4.2F, 31.6F, -2.2F, 0.25F)).paint(8378623);
        return Shapes.union(0.6F, face, neck, cap, bangs, sideLocks, back, ahoge, clip);
    }

    private static int face(float x, float y, float z) {
        if (z > -2.2F) {
            return 0;
        }

        float ex = Math.abs(x) - 1.75F;
        float ey = y - 28.3F;
        float eye = sq(ex / 1.05F) + sq(ey / 1.45F);
        if (eye < 1.0F) {
            if (ey > 1.0F) {
                return -14016461;
            } else if (sq(ex + 0.35F) + sq(ey - 0.55F) < 0.12F) {
                return -1;
            } else {
                return sq(ex / 0.5F) + sq((ey + 0.1F) / 0.8F) < 1.0F ? -14996907 : 0xFF000000 | Paint.mix(2842569, 9430015, (0.9F - ey) / 2.3F);
            }
        } else if (ey > 0.8F && ey < 1.25F && ex > 0.6F && ex < 1.5F) {
            return -14016461;
        } else if (sq((Math.abs(x) - 2.9F) / 0.9F) + sq((y - 26.9F) / 0.45F) < 1.0F) {
            return -875600;
        } else {
            return Math.abs(x) < 0.45F && Math.abs(y - 25.9F) < 0.18F ? -4040602 : 0;
        }
    }

    private static Shape body() {
        Shape top = Shapes.union(1.0F, Shapes.box(0.0F, 19.5F, 0.0F, 3.5F, 4.3F, 1.9F, 1.4F), Shapes.ellipsoid(0.0F, 21.2F, -0.4F, 3.3F, 2.2F, 2.0F))
            .paint(2634323);
        Shape collar = Shapes.union(
                0.3F, Shapes.box(0.0F, 22.6F, 1.5F, 3.6F, 1.6F, 0.7F, 0.5F), Shapes.capsule(2.6F, 23.2F, -1.4F, 0.0F, 20.8F, -2.0F, 0.45F).mirrorX()
            )
            .paint(16053496);
        Shape scarf = Shapes.union(
                0.2F, Shapes.ellipsoid(0.0F, 20.6F, -2.1F, 0.9F, 0.7F, 0.5F), Shapes.capsule(0.0F, 20.4F, -2.1F, 0.5F, 18.6F, -2.2F, 0.35F).mirrorX()
            )
            .paint(14168906);
        Paint pleats = (x, y, z) -> {
            double angle = Math.atan2(z, x);
            return 0xFF000000 | Paint.shade(2765912, (int)Math.floor((angle + Math.PI) * 16.0 / Math.PI) % 2 == 0 ? 1.0F : 0.78F);
        };
        Shape skirt = Shapes.intersect(
                0.2F, Shapes.cone(0.0F, 15.8F, 0.0F, 3.4F, 0.0F, 10.0F, 0.0F, 5.0F), Shapes.halfSpace(0.0F, 10.4F, 0.0F, 0.0F, -1.0F, 0.0F)
            )
            .paint(pleats);
        Shape band = Shapes.torus(0.0F, 15.6F, 0.0F, 3.3F, 0.5F).paint(1975360);
        return Shapes.union(0.5F, top, collar, scarf, skirt, band);
    }

    private static Shape arm() {
        Shape sleeve = Shapes.cone(-5.2F, 22.3F, 0.0F, 1.6F, -5.4F, 17.5F, 0.0F, 1.35F).paint(2634323);
        Shape cuff = Shapes.cylinder(-5.4F, 18.2F, 0.0F, -5.45F, 17.3F, 0.0F, 1.45F).paint(16053496);
        Shape forearm = Shapes.cone(-5.4F, 17.5F, 0.0F, 1.15F, -5.5F, 13.6F, 0.0F, 0.95F).paint(16177091);
        Shape hand = Shapes.ellipsoid(-5.5F, 12.9F, 0.0F, 0.95F, 1.15F, 0.85F).paint(16177091);
        return Shapes.union(0.4F, sleeve, cuff, forearm, hand);
    }

    private static Shape leg() {
        Shape thigh = Shapes.cone(-1.9F, 12.5F, 0.0F, 1.6F, -1.9F, 7.0F, 0.0F, 1.3F).paint(16177091);
        Shape sock = Shapes.cone(-1.9F, 8.6F, 0.0F, 1.38F, -1.9F, 1.6F, 0.0F, 1.1F).paint((x, y, z) -> 0xFF000000 | (y > 8.0F ? 2765912 : 15856113));
        Shape shoe = Shapes.box(-1.9F, 0.75F, -0.4F, 1.25F, 0.75F, 1.8F, 0.6F).paint(3811882);
        return Shapes.union(0.3F, thigh, sock, shoe);
    }

    private static float sq(float v) {
        return v * v;
    }
}
