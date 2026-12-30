/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;

/** Three ways into the client, and a pencil that changes how all of it looks. */
final class AquaMenuScreen extends GlassScreen {
    private final Screen back;
    /** Where the pencil was taken, NaN while it is not, and whether it was moved since. */
    private float grabX = Float.NaN, grabY, fromX, fromY;
    private boolean moved, sounded;

    AquaMenuScreen(Screen back) {
        this.back = back;
        animateOpen();
    }

    @Override boolean searchable() { return true; }

    @Override
    protected void init() {
        if (!sounded) UiSounds.open();
        AddonUpdates.lazily();
        sounded = true;
    }

    @Override
    protected void draw() {
        AquaMenu.draw(this);
        for (int i = AquaMenu.BUTTONS; i < AquaMenu.STATUS; i++) {
            float[] at = AquaMenu.AT[i];
            Config.Opens opens = AquaMenu.button(i).opens;
            click(at[0], at[1], at[2], at[3], () -> open(opens));
        }
        float[] pencil = AquaMenu.AT[AquaMenu.PENCIL];
        drag(pencil[0], pencil[1], pencil[2], pencil[3], this::pencil, this::edit);
        if (!moved && hovered(pencil[0], pencil[1], pencil[2], pencil[3])) {
            float w = textWidth("Edit • drag to move", 13) + 20, x = Math.clamp(pencil[0] + pencil[2] / 2 - w / 2, viewX() + 4, viewX() + viewWidth() - w - 4);
            float y = pencil[1] < viewY() + 40 ? pencil[1] + pencil[3] + 6 : pencil[1] - 30;
            box(x, y, w, 24, 12, Theme.popup(), Theme.edge());
            centered("Edit • drag to move", x + w / 2, y + 12, 13, Theme.text());
        }
    }

    private void open(Config.Opens opens) {
        minecraft.gui.setScreen(switch (opens) {
            case MOD_HUB -> Edition.hub() ? new ModHubScreen(this) : new HudEditorScreen(this, null);
            case MODULE_SELECTOR -> new HubScreen().from(this);
            case SETTINGS -> HubScreen.settings().from(this);
        });
    }

    private void edit() { minecraft.gui.setScreen(new AquaMenuEditor(new AquaMenuScreen(back))); }

    private void pencil(float x, float y) {
        float[] at = AquaMenu.AT[AquaMenu.PENCIL];
        if (Float.isNaN(grabX)) {
            grabX = x;
            grabY = y;
            fromX = at[0] + at[2] / 2;
            fromY = at[1] + at[3] / 2;
        }
        // A hand is never quite still: only a real pull moves it.
        moved |= Math.abs(x - grabX) + Math.abs(y - grabY) > 6;
        if (moved) AquaMenu.pencil(fromX + x - grabX, fromY + y - grabY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        boolean clicked = !Float.isNaN(grabX) && !moved;
        if (moved) Config.save();
        grabX = Float.NaN;
        moved = false;
        boolean taken = super.mouseReleased(e);
        if (clicked && !closing()) {
            UiSounds.click();
            edit();
        }
        return taken;
    }

    @Override
    public void onClose() {
        if (closing()) return;
        UiSounds.close();
        animateClose();
    }

    @Override protected void finishClose() { minecraft.gui.setScreen(back); }
}
