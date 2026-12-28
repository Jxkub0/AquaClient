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

import dev.aqua.Theme;
import net.minecraft.util.ARGB;

/** 55N's theme colors, taken from ours. */
public final class Look {
    private Look() {}

    static int accent() { return 0xFF000000 | Theme.accent(); }
    public static int lerpColor(int a, int b, float t) { return ARGB.linearLerp(Math.clamp(t, 0, 1), a, b); }
}
