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

public final class Robot extends SdfDesign {
    private static final int STEEL = 10134445;
    private static final int DARK = 3883081;
    private static final int ORANGE = 15764004;
    private static final int CYAN = 5436927;

    public Robot() {
        super("Unit-7");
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
        Shape skull = Shapes.box(0.0F, 28.6F, 0.0F, 3.9F, 3.7F, 3.7F, 1.0F)
            .paint(Paint.speckled(10134445, 0.08F))
            .decal((x, y, z) -> z < -3.0F && y < 27.2F && y > 25.6F && Math.abs(x) < 2.4F && Math.floorMod((int)Math.floor(x * 2.5F), 2) == 0 ? -12894135 : 0);
        Shape visor = Shapes.box(0.0F, 29.0F, -3.55F, 3.1F, 1.0F, 0.5F, 0.45F).paint(Shape.glow(5436927));
        Shape bolts = Shapes.cylinder(-4.3F, 28.6F, 0.0F, 4.3F, 28.6F, 0.0F, 0.9F).paint(3883081);
        Shape antenna = Shapes.capsule(1.8F, 32.0F, 0.5F, 2.3F, 35.0F, 0.8F, 0.22F).paint(3883081);
        Shape tip = Shapes.sphere(2.3F, 35.4F, 0.8F, 0.55F).paint(Shape.glow(15764004));
        Shape neck = Shapes.cylinder(0.0F, 23.4F, 0.0F, 0.0F, 25.4F, 0.0F, 1.3F).paint(3883081);
        return Shapes.union(0.3F, skull, visor, bolts, antenna, tip, neck);
    }

    private static Shape body() {
        Shape chest = Shapes.box(0.0F, 19.6F, 0.0F, 3.8F, 4.2F, 2.1F, 0.9F)
            .paint(Paint.speckled(10134445, 0.08F))
            .decal((x, y, z) -> y > 22.6F && Math.abs(x) > 2.2F ? -1013212 : 0);
        Shape belly = Shapes.box(0.0F, 14.0F, 0.0F, 3.0F, 1.8F, 1.7F, 0.6F).paint(3883081);
        Shape core = Shapes.cylinder(0.0F, 20.0F, -1.9F, 0.0F, 20.0F, -2.5F, 1.1F).paint(Shape.glow(5436927));
        Shape ring = Shapes.torus(0.0F, 20.0F, -2.2F, 1.4F, 0.3F).rotate(0.0F, 20.0F, -2.2F, 90.0F, 0.0F, 0.0F).paint(15764004);
        return Shapes.union(0.3F, chest, belly, core, ring);
    }

    private static Shape arm() {
        Shape shoulder = Shapes.sphere(-5.3F, 22.2F, 0.0F, 1.9F).paint(15764004);
        Shape upper = Shapes.cylinder(-5.4F, 21.0F, 0.0F, -5.4F, 17.4F, 0.0F, 1.15F).paint(3883081);
        Shape elbow = Shapes.sphere(-5.4F, 17.0F, 0.0F, 1.2F).paint(10134445);
        Shape forearm = Shapes.box(-5.4F, 15.0F, 0.0F, 1.4F, 1.9F, 1.4F, 0.5F).paint(Paint.speckled(10134445, 0.08F));
        Shape hand = Shapes.box(-5.4F, 12.6F, 0.0F, 1.1F, 0.9F, 1.1F, 0.4F).paint(3883081);
        return Shapes.union(0.25F, shoulder, upper, elbow, forearm, hand);
    }

    private static Shape leg() {
        Shape thigh = Shapes.box(-1.9F, 9.4F, 0.0F, 1.6F, 2.6F, 1.6F, 0.6F).paint(Paint.speckled(10134445, 0.08F));
        Shape knee = Shapes.sphere(-1.9F, 6.6F, 0.0F, 1.25F).paint(15764004);
        Shape shin = Shapes.cylinder(-1.9F, 6.0F, 0.0F, -1.9F, 2.0F, 0.0F, 1.2F).paint(3883081);
        Shape foot = Shapes.box(-1.9F, 0.9F, -0.6F, 1.6F, 0.9F, 2.2F, 0.5F).paint(Paint.speckled(10134445, 0.08F));
        return Shapes.union(0.25F, thigh, knee, shin, foot);
    }
}
