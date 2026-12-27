package dev.aqua;

import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.platform.InputConstants;

final class SetupScreen extends GlassScreen {
    private EditBox name;

    @Override
    protected void init() {
        String start = name != null ? name.getValue()
            : Config.data.name.isEmpty() ? minecraft.getUser().getName() : Config.data.name;
        // Invisible: handles typing only; the text is drawn in our own font.
        name = new EditBox(font, 0, 0, 1, 1, Component.literal("Profile name"));
        name.setMaxLength(32);
        name.setValue(start);
        addWidget(name);
        setFocused(name);
    }

    private String user() {
        String s = name.getValue().strip();
        return s.isEmpty() ? minecraft.getUser().getName() : s;
    }

    private void next() {
        Config.data.name = user();
        Config.data.setupDone = true;
        Config.save();
        minecraft.gui.setScreen(new HubScreen());
    }

    @Override
    protected void draw() {
        title(102, 68, user() + " • 26.3");
        glow(314, 208, 440, 300, 24, Theme.VIOLET);
        glow(560, 420, 414, 238, 24, Theme.CYAN);
        box(314, 208, 660, 450, 24, Theme.PANEL, Theme.EDGE);
        centered("WELCOME TO AQUA CLIENT", 644, 249, 25, Theme.TEXT);
        centered("First-Time Setup Wizard • Step 1 of 4", 644, 278, 16, Theme.DIM);

        box(340, 312, 608, 93, 13, Theme.PILL, Theme.EDGE);
        text("Welcome to Aqua Client! This quick guided setup will help you configure your", 356, 337, 16, Theme.TEXT);
        text("visual style, theme, accent colors, and interface scale. You can re-adjust all", 356, 358, 16, Theme.TEXT);
        text("choices anytime in Client Settings.", 356, 379, 16, Theme.TEXT);

        box(340, 422, 608, 95, 13, Theme.PILL, Theme.EDGE);
        text("Enter Your Name / Profile Name:", 356, 446, 16, Theme.TEXT);
        box(356, 464, 576, 36, 8, Theme.PILL, getFocused() == name ? Theme.SPECULAR : Theme.EDGE);
        text(name.getValue(), 369, 482, 16, Theme.TEXT);
        if (System.currentTimeMillis() / 500 % 2 == 0)
            box(371 + textWidth(name.getValue(), 16), 473, 1, 18, 0, Theme.TEXT, 0);
        click(356, 464, 576, 36, () -> setFocused(name));

        box(340, 534, 608, 39, 11, Theme.PILL, Theme.EDGE);
        text("✓", 357, 553, 16, Theme.CHECK);
        text("Addon compatibility enabled • Minecraft 26.3 • Clean Liquid Glass Interface", 378, 553, 15, Theme.TEXT);

        box(340, 601, 154, 30, 15, Theme.PILL, Theme.EDGE);
        centered("Welcome • Step 1/4", 417, 616, 15, Theme.DIM);
        boolean hover = mx >= 686 && mx < 948 && my >= 593 && my < 639;
        if (hover) glow(686, 593, 262, 46, 23, Theme.CYAN);
        box(686, 593, 262, 46, 23, Theme.PILL, Theme.SPECULAR);
        box(690, 597, 254, 38, 19, hover ? Theme.ACTIVE : Theme.PILL, Theme.EDGE);
        centered("Next: Glass Style Selection →", 817, 616, 16, Theme.TEXT);
        click(686, 593, 262, 46, this::next);
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (e.key() == InputConstants.KEY_RETURN) { next(); return true; }
        return super.keyPressed(e);
    }
}
