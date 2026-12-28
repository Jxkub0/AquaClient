/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Locale;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

final class SetupScreen extends GlassScreen {
    private static final String[] TITLES = {"WELCOME TO AQUA CLIENT", "GLASS STYLE", "THEME & ACCENT GLOW", "UI & BUTTONS"};
    private static final String[] NEXT = {"Next: Glass Style Selection →", "Next: Theme & Accent →",
        "Next: UI Customization →", "Finish & Launch"};

    private EditBox name;
    private int step;
    private float slide;

    @Override
    protected void init() {
        String start = name != null ? name.getValue()
            : Config.data.name.isEmpty() ? minecraft.getUser().getName() : Config.data.name;
        // Invisible: handles typing only; the text is drawn in our own font.
        name = new EditBox(font, 0, 0, 1, 1, Component.literal("Profile name"));
        name.setMaxLength(Config.MAX_NAME);
        name.setValue(start);
        addWidget(name);
        if (step == 0) setFocused(name);
    }

    private String user() {
        String s = name.getValue().strip();
        return s.isEmpty() ? minecraft.getUser().getName() : s;
    }

    private void go(int target) {
        Config.data.name = user();
        Config.save();
        step = target;
        slide = 0;
        setFocused(step == 0 ? name : null);
    }

    private void next() {
        if (step < 3) {
            go(step + 1);
            return;
        }
        Config.data.name = user();
        Config.data.setupCompleted = true;
        Config.save();
        minecraft.gui.setScreen(new HubScreen());
    }

    @Override
    public void removed() {
        Config.data.name = user();
        super.removed();
    }

    @Override
    protected void draw() {
        slide = approach(slide, 1);
        orb(350, 270, 230, Theme.orbA());
        orb(950, 580, 240, Theme.orbB());
        header(102, 68, user());
        box(314, 208, 660, 450, 24, Theme.panel(), Theme.edge());

        g.pose().pushMatrix();
        g.pose().translate((1 - slide) * 30, 0);
        centered(TITLES[step], 644, 249, 25, Theme.text());
        centered("First-Time Setup Wizard • Step " + (step + 1) + " of 4", 644, 278, 16, Theme.dim());
        switch (step) {
            case 0 -> welcome();
            case 1 -> styles();
            case 2 -> colors();
            default -> sizing();
        }
        g.pose().popMatrix();

        if (step > 0) button(340, 597, 110, 38, "← Back", false, () -> go(step - 1));
        else {
            box(340, 601, 154, 30, 15, Theme.pill(), Theme.edge());
            fitted("Welcome • Step 1/4", 417, 616, 14, Theme.dim(), 130);
        }
        button(686, 593, 262, 46, NEXT[step], step == 3, this::next);
    }

    private void welcome() {
        box(340, 312, 608, 93, 13, Theme.pill(), Theme.edge());
        line("Welcome to Aqua Client! This quick guided setup will help you configure your", 337);
        line("visual style, theme, accent colors, and interface scale. You can re-adjust all", 358);
        line("choices anytime in Client Settings.", 379);

        box(340, 422, 608, 95, 13, Theme.pill(), Theme.edge());
        text("Enter Your Name / Profile Name:", 356, 446, 16, Theme.text());
        box(356, 464, 576, 36, 8, Theme.pill(), getFocused() == name ? Theme.specular() : Theme.edge());
        text(name.getValue(), 369, 482, 16, Theme.text());
        if (getFocused() == name && System.currentTimeMillis() / 500 % 2 == 0)
            box(371 + textWidth(name.getValue(), 16), 473, 1, 18, 0, Theme.text(), 0);
        click(356, 464, 576, 36, () -> setFocused(name));

        box(340, 534, 608, 39, 11, Theme.pill(), Theme.edge());
        text("✓", 357, 553, 16, Theme.CHECK);
        label("Addon compatibility enabled • Minecraft 26.3 • Clean Liquid Glass Interface", 378, 553, 14, Theme.text(), 556);
    }

    private void line(String s, float cy) {
        text(s, 356, cy, Math.min(16, 16 * 576 / textWidth(s, 16)), Theme.text());
    }

    private void styles() {
        preview(340, Config.GlassStyle.LIQUID, "Liquid Glass", "Frosted blur, specular edge, glow");
        preview(652, Config.GlassStyle.FLAT, "Classic Flat / Clear", "Crisp clear glass, no blur or glow");
    }

    private void preview(float x, Config.GlassStyle style, String label, String detail) {
        Config.GlassStyle chosen = Config.data.glassStyle;
        boolean selected = chosen == style;
        if (selected) glow(x, 312, 296, 260, 16, Theme.accent());
        box(x, 312, 296, 260, 16, selected ? Theme.active() : Theme.pill(), selected ? Theme.specular() : Theme.edge());
        // Render the sample in the card's own style, then restore.
        Config.data.glassStyle = style;
        orb(x + 80, 380, 60, Theme.orbA());
        orb(x + 220, 440, 60, Theme.orbB());
        box(x + 38, 345, 220, 130, 14, Theme.liquid() ? Theme.active() : Theme.alpha(Theme.pill(), 0.4f), Theme.edge());
        box(x + 58, 368, 180, 30, 12, Theme.pill(), Theme.edge());
        box(x + 58, 410, 180, 30, 12, Theme.pill(), Theme.edge());
        Config.data.glassStyle = chosen;
        centered(label, x + 148, 510, 18, Theme.text());
        fitted(detail, x + 148, 538, 14, Theme.dim(), 276);
        click(x, 312, 296, 260, () -> Config.data.glassStyle = style);
    }

    private void colors() {
        text("Theme Mode", 356, 330, 16, Theme.text());
        String[] modes = {"Light", "Dark", "Pure Clear"};
        for (Config.ThemeMode mode : Config.ThemeMode.values())
            button(356 + mode.ordinal() * 196, 352, 182, 40 * sizeFactor(), modes[mode.ordinal()],
                Config.data.themeMode == mode, () -> Config.data.themeMode = mode);

        text("Accent Glow", 356, 436, 16, Theme.text());
        String[] accents = {"Cyan", "Violet", "Aqua Mix", "Ice White"};
        for (Config.Accent a : Config.Accent.values()) {
            // Colors of your own are picked in the settings.
            if (a == Config.Accent.CUSTOM) continue;
            float x = 356 + a.ordinal() * 146;
            button(x, 458, 136, 40 * sizeFactor(), accents[a.ordinal()],
                Config.data.accent == a, () -> {
                    Config.data.accent = a;
                    Config.data.themePreset = "";
                });
            box(x + 38, 514, 60, 8, 4, Theme.alpha(Theme.accent(a), 0.55f), Theme.alpha(Theme.accent(a), 0.8f));
        }
    }

    private void sizing() {
        text("Button Size", 356, 317, 16, Theme.text());
        segments(590, 302, 342, Config.data.buttonSize.ordinal(),
            i -> Config.data.buttonSize = Config.ButtonSize.values()[i], "Compact", "Normal", "Large");

        setting(364, "Corner Rounding: " + Math.round(Config.data.cornerRounding) + " px",
            Config.data.cornerRounding, 0, 24, v -> Config.data.cornerRounding = Math.round(v));
        setting(408, "Blur Depth: " + Math.round(Config.data.blurDepth) + (Theme.liquid() ? "" : " (Liquid only)"),
            Config.data.blurDepth, 0, 10, v -> Config.data.blurDepth = Math.round(v));
        setting(452, "Font Size: " + Math.round(Config.data.fontSize),
            Config.data.fontSize, 14, 18, v -> Config.data.fontSize = Math.round(v));
        setting(496, String.format(Locale.ROOT, "Animation Speed: %.1fx", Config.data.animationSpeed),
            Config.data.animationSpeed, 0.5f, 2, v -> Config.data.animationSpeed = v);

        float f = sizeFactor();
        button(356, 527, 190, 37 * f, "Sample Button", false, () -> {});
        toggle("preview", 580, 547 - 10 * f, System.currentTimeMillis() / 900 % 2 == 0);
    }

    private interface Setter { void set(float value); }

    private void setting(float cy, String label, float value, float min, float max, Setter setter) {
        label(label, 356, cy, 16, Theme.text(), 218);
        slider(590, cy, 330, (value - min) / (max - min), v -> setter.set(min + v * (max - min)));
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (e.key() == InputConstants.KEY_RETURN) { next(); return true; }
        return super.keyPressed(e);
    }
}
