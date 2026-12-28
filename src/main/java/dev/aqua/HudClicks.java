/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import net.minecraft.client.Minecraft;

/** Mouse clicks on the HUD while the chat is open. */
public final class HudClicks {
    private static final Glass GLASS = new Glass();

    private HudClicks() {}

    public static boolean clicked(double x, double y) {
        Minecraft mc = Minecraft.getInstance();
        HudOverlay.Item widget = HudOverlay.Widget.MUSIC;
        if (!widget.on() || Panic.hudHidden() || mc.gui.hud.isHidden() || Config.data.hud.withChat == Config.Aware.HIDE) return false;
        float width = mc.getWindow().getGuiScaledWidth(), height = mc.getWindow().getGuiScaledHeight();
        float scale = Math.min(width / 1288f, height / 724f);
        HudOverlay.Layout l = HudOverlay.layout(GLASS, widget, width / scale, height / scale, false);
        MusicHud music = (MusicHud) widget.visual();
        float k = music.scale.get().floatValue();
        float at = (float) (x / scale - l.x()) / k, down = (float) (y / scale - l.y()) / k;
        return at >= 0 && down >= 0 && at <= l.w() / k && down <= l.h() / k && music.click(at, down);
    }
}
