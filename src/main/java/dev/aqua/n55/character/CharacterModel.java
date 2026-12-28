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

import dev.aqua.n55.character.sdf.SurfaceNets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map.Entry;
import java.util.Map;

public final class CharacterModel {
    private final String name;
    private final Map<BodyPart, CharacterModel.Piece> pieces;

    public CharacterModel(String name, Map<BodyPart, CharacterModel.Piece> pieces) {
        this.name = name;
        this.pieces = pieces;
    }

    public String name() {
        return this.name;
    }

    public CharacterModel.Piece piece(BodyPart part) {
        return this.pieces.get(part);
    }

    /** Loads the textures now, so a broken one shows before the character is used. */
    void prepare() {
        for (CharacterModel.Piece piece : this.pieces.values())
            for (CharacterModel.Group group : piece.groups) group.texture.id();
    }

    public void release() {
        for (CharacterModel.Piece piece : this.pieces.values()) {
            for (CharacterModel.Group group : piece.groups) {
                group.texture.release();
            }
        }
    }

    public static CharacterModel fromDesignMeshes(String name, Map<BodyPart, SurfaceNets.Mesh> meshes) {
        Map<BodyPart, CharacterModel.Piece> pieces = new EnumMap<>(BodyPart.class);

        for (Entry<BodyPart, SurfaceNets.Mesh> entry : meshes.entrySet()) {
            BodyPart part = entry.getKey();
            SurfaceNets.Mesh mesh = entry.getValue();
            if (mesh.quads() != 0) {
                int vertices = mesh.quads() * 4;
                float[] pos = new float[vertices * 3];
                float[] normal = new float[vertices * 3];
                float[] uv = new float[vertices * 2];

                for (int v = 0; v < vertices; v++) {
                    pos[3 * v] = mesh.positions()[3 * v] - part.pivotX;
                    pos[3 * v + 1] = 24.0F - mesh.positions()[3 * v + 1] - part.pivotY;
                    pos[3 * v + 2] = mesh.positions()[3 * v + 2] - part.pivotZ;
                    normal[3 * v] = mesh.normals()[3 * v];
                    normal[3 * v + 1] = -mesh.normals()[3 * v + 1];
                    normal[3 * v + 2] = mesh.normals()[3 * v + 2];
                    uv[2 * v] = 0.5F;
                    uv[2 * v + 1] = 0.5F;
                }

                List<CharacterModel.Group> groups = new ArrayList<>(1);
                groups.add(new CharacterModel.Group(CharacterTexture.WHITE, pos, normal, uv, mesh.colors(), vertices));
                pieces.put(part, new CharacterModel.Piece(part.pivotX, part.pivotY, part.pivotZ, groups));
            }
        }

        return new CharacterModel(name, pieces);
    }

    public record Group(CharacterTexture texture, float[] positions, float[] normals, float[] uvs, int[] colors, int vertices) {
    }

    public record Piece(float pivotX, float pivotY, float pivotZ, List<CharacterModel.Group> groups) {
    }
}
