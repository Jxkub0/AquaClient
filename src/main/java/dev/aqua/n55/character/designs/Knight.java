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

public final class Knight extends SdfDesign {
    private static final int STEEL = 12107976;
    private static final int DARK = 6054764;
    private static final int GOLD = 14266442;
    private static final int RED = 12725562;
    private static final int BLUE = 3100318;
    private static final int LEATHER = 5913380;

    public Knight() {
        super("Knight");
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
        Shape dome = Shapes.union(0.6F, Shapes.sphere(0.0F, 29.4F, 0.0F, 4.4F), Shapes.cylinder(0.0F, 24.6F, 0.0F, 0.0F, 29.4F, 0.0F, 4.2F))
            .paint(12107976)
            .decal((x, y, z) -> z < -3.6F && y < 27.4F && y > 25.4F && Math.floorMod(Math.round(x * 1.4F) + Math.round(y * 1.4F), 3) == 0 ? -10722452 : 0);
        Shape helmet = Shapes.subtract(0.2F, dome, Shapes.box(0.0F, 28.8F, -4.2F, 2.8F, 0.35F, 1.2F, 0.1F).paint(1382170));
        Shape ridge = Shapes.intersect(
                0.1F,
                Shapes.torus(0.0F, 29.4F, 0.0F, 4.35F, 0.42F).rotate(0.0F, 29.4F, 0.0F, 0.0F, 0.0F, 90.0F),
                Shapes.halfSpace(0.0F, 29.6F, 0.0F, 0.0F, -1.0F, 0.0F)
            )
            .paint(14266442);
        Shape plume = Shapes.union(
                0.8F, Shapes.cone(0.0F, 33.5F, 1.5F, 0.6F, 0.0F, 35.2F, 5.5F, 1.6F), Shapes.cone(0.0F, 35.2F, 5.5F, 1.6F, 0.0F, 31.5F, 8.5F, 0.6F)
            )
            .paint(12725562);
        return Shapes.union(0.2F, helmet, ridge, plume);
    }

    private static Shape body() {
        Shape breastplate = Shapes.union(1.0F, Shapes.box(0.0F, 19.0F, 0.0F, 3.9F, 4.8F, 2.2F, 1.4F), Shapes.ellipsoid(0.0F, 20.5F, -0.6F, 3.8F, 3.0F, 2.3F))
            .paint(12107976)
            .decal((x, y, z) -> !(y > 23.0F) && (!(z < -1.5F) || !(Math.abs(x) < 0.25F) || !(y > 16.0F)) ? 0 : -2510774);
        Shape belt = Shapes.box(0.0F, 14.4F, 0.0F, 3.95F, 0.7F, 2.3F, 0.3F).paint(5913380);
        Shape buckle = Shapes.box(0.0F, 14.4F, -2.3F, 0.8F, 0.6F, 0.25F, 0.15F).paint(14266442);
        Shape tabard = Shapes.box(0.0F, 12.6F, -2.05F, 2.2F, 2.4F, 0.3F, 0.2F)
            .paint(3100318)
            .decal(
                (x, y, z) -> !(z < -2.0F) || (!(Math.abs(x) < 0.3F) || !(Math.abs(y - 12.8F) < 1.6F)) && (!(Math.abs(y - 13.4F) < 0.3F) || !(Math.abs(x) < 1.1F))
                    ? 0
                    : -2510774
            );
        Shape cape = Shapes.box(0.0F, 15.5F, 2.6F, 3.9F, 8.0F, 0.35F, 0.3F)
            .rotate(0.0F, 23.0F, 2.4F, -8.0F, 0.0F, 0.0F)
            .paint(Paint.verticalFade(2242927, 3100318, 8.0F, 22.0F));
        return Shapes.union(0.3F, breastplate, belt, buckle, tabard, cape);
    }

    private static Shape arm() {
        Shape pauldron = Shapes.ellipsoid(-5.6F, 22.4F, 0.0F, 2.4F, 1.9F, 2.4F).paint((x, y, z) -> 0xFF000000 | (y < 21.2F ? 14266442 : 12107976));
        Shape upper = Shapes.cylinder(-5.5F, 21.0F, 0.0F, -5.5F, 17.0F, 0.0F, 1.25F).paint(Paint.speckled(6054764, 0.3F));
        Shape vambrace = Shapes.cone(-5.5F, 17.0F, 0.0F, 1.45F, -5.5F, 13.8F, 0.0F, 1.3F).paint(12107976);
        Shape gauntlet = Shapes.box(-5.5F, 12.8F, 0.0F, 1.3F, 1.0F, 1.3F, 0.5F).paint(6054764);
        return Shapes.union(0.3F, pauldron, upper, vambrace, gauntlet);
    }

    private static Shape leg() {
        Shape cuisse = Shapes.cone(-1.9F, 12.3F, 0.0F, 1.85F, -1.9F, 7.2F, 0.0F, 1.55F).paint(12107976);
        Shape knee = Shapes.sphere(-1.9F, 6.6F, -0.3F, 1.4F).paint((x, y, z) -> 0xFF000000 | (z < -1.2F ? 14266442 : 12107976));
        Shape greave = Shapes.cone(-1.9F, 6.3F, 0.0F, 1.5F, -1.9F, 1.8F, 0.0F, 1.3F).paint(12107976);
        Shape sabaton = Shapes.box(-1.9F, 0.8F, -0.6F, 1.5F, 0.8F, 2.1F, 0.6F).paint(6054764);
        return Shapes.union(0.3F, cuisse, knee, greave, sabaton);
    }
}
