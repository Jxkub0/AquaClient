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

import dev.aqua.n55.character.CharacterModel;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;

/** What a drawn player carries besides vanilla's render state. */
public final class Worn {
    public static final RenderStateDataKey<CharacterModel> CHARACTER = RenderStateDataKey.create(() -> "Aqua character");
    public static final RenderStateDataKey<Boolean> GLASS = RenderStateDataKey.create(() -> "Aqua glass");

    private Worn() {}
}
