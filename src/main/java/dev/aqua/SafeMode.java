/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.input.KeyEvent;

/** Ctrl + Shift + U: the interface as it came, even if the menu can no longer be used to ask for it. */
public final class SafeMode {
    private SafeMode() {}

    public static boolean pressed(KeyEvent e) {
        if (e.key() != InputConstants.KEY_U || !e.hasControlDown() || !e.hasShiftDown() || Panic.hidden()) return false;
        GeneralPanel.recover();
        return true;
    }
}
