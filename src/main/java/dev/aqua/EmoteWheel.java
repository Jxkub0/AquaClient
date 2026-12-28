/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import dev.aqua.n55.Emotes;
import dev.aqua.n55.emote.Emote;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;

/** 55N's emote wheel in our glass: hold the key, point at an emote, let go. */
public final class EmoteWheel extends GlassScreen {
    private static final int SLOTS = 8;
    private static final float CX = 644, CY = 362, RADIUS = 150, SIZE = 92, DEAD = 28;

    private final Emotes emotes;
    private int pointed = -1;
    private boolean chosen;

    private EmoteWheel(Emotes emotes) {
        this.emotes = emotes;
        animateOpen();
    }

    public static void open(Emotes emotes) { Minecraft.getInstance().gui.setScreen(new EmoteWheel(emotes)); }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {}
    @Override
    public boolean isPauseScreen() { return false; }

    private Emote at(int slot) {
        List<Emote> all = emotes.emotes;
        return slot >= 0 && slot < all.size() ? all.get(slot) : null;
    }

    @Override
    protected void draw() {
        float dx = mx - CX, dy = my - CY;
        double turn = Math.toDegrees(Math.atan2(dy, dx)) + 90 + 180.0 / SLOTS;
        pointed = dx * dx + dy * dy < DEAD * DEAD ? -1 : (int) ((turn % 360 + 360) % 360 / (360.0 / SLOTS));
        orb(CX - 70, CY - 50, 170, Theme.orbA());
        orb(CX + 70, CY + 50, 170, Theme.orbB());
        for (int i = 0; i < SLOTS; i++) {
            Emote emote = at(i);
            float over = eased("wheel/" + i, i == pointed && emote != null ? 1 : 0), size = SIZE + 8 * over;
            double angle = Math.toRadians(-90 + i * 360.0 / SLOTS);
            float x = CX + (float) Math.cos(angle) * RADIUS, y = CY + (float) Math.sin(angle) * RADIUS;
            if (over > 0) glow(x - size / 2, y - size / 2, size, size, size / 2, Theme.alpha(Theme.accent(), over));
            box(x - size / 2, y - size / 2, size, size, size / 2, emote == null ? Theme.alpha(Theme.frost(), 0.5f)
                : Theme.blend(Theme.frost(), Theme.active(), over), Theme.blend(Theme.edge(), Theme.specular(), over));
            fitted(emote == null ? "Empty" : emote.name(), x, y, 15, emote == null ? Theme.faint() : Theme.text(), size - 16);
        }
        Emote picked = at(pointed);
        box(CX - 55, CY - 55, 110, 110, 55, Theme.popup(), Theme.specular());
        fitted(picked == null ? "Emotes" : picked.name(), CX, CY - 9, 16, Theme.text(), 94);
        fitted(picked == null ? "Point at one" : "Let go to play", CX, CY + 11, 12, Theme.dim(), 94);
    }

    /** Watched here, as the bind may be a key or a mouse button. */
    @Override
    public void tick() {
        super.tick();
        if (!emotes.wheelHeld()) choose();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        choose();
        return true;
    }

    private void choose() {
        if (chosen) return;
        chosen = true;
        Emote emote = emotes.isEnabled() ? at(pointed) : null;
        minecraft.gui.setScreen(null);
        if (emote != null) emotes.play(emote);
    }
}
