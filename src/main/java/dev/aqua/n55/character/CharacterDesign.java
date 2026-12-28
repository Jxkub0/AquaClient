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


public interface CharacterDesign {
    String name();

    CharacterModel bake(CharacterDesign.Detail detail) throws Exception;

    default boolean usesDetail() {
        return true;
    }

    enum Detail {
        LOW("Low", 0.6F),
        MEDIUM("Medium", 0.4F),
        HIGH("High", 0.28F);

        public final String label;
        public final float cell;

        Detail(String label, float cell) {
            this.label = label;
            this.cell = cell;
        }

        public static CharacterDesign.Detail byLabel(String label) {
            for (CharacterDesign.Detail detail : values()) {
                if (detail.label.equals(label)) {
                    return detail;
                }
            }

            return MEDIUM;
        }
    }
}
