/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;

/**
 * The game's chat on one pane of glass, with a light under the message below the mouse and a button that copies it.
 * How a message breaks into lines is worked out once, when it arrives; a frame only looks at the lines in view.
 */
public final class GlassChat {
    private static final Glass P = new Glass();
    /** How far the words move in from the edge, in the units of the chat. */
    public static final float INSET = 4;
    private static final float BUTTON = 34;

    private static boolean on, settled;
    /** The frame being put together, or null while the chat is only asked where its links are. */
    private static GuiGraphicsExtractor g;
    private static boolean open;
    private static float mouseX, mouseY, frameMs;
    private static long last;
    private static float tall;

    /** The message under the mouse, how lit it is, and the lines it takes in view. */
    private static GuiMessage hovered, copied;
    private static float lit;
    private static int from, to;
    private static long copiedAt;
    /** The button, in pixels of the interface; no width for none. */
    private static float bx, by, bw, bh;

    private GlassChat() {}

    /** At the start of every frame. Letters of another font break into other lines, so those are made anew when it changes. */
    static void begin(boolean now) {
        on = now;
        bw = 0;
        Minecraft mc = Minecraft.getInstance();
        if (settled == on || mc.player == null) return;
        settled = on;
        mc.gui.hud.getChat().rescaleChat();
    }

    public static boolean on() { return on; }

    /** The lines of a message, in our font. */
    public static GuiMessage lettered(GuiMessage m) {
        if (!settled || !on) return m;
        return new GuiMessage(m.addedTime(), Component.empty().withStyle(Glass.FONT).append(m.content()), m.signature(), m.source(), m.tag());
    }

    // ---- drawing ----
    public static void start(GuiGraphicsExtractor graphics, int x, int y, boolean foreground) {
        g = graphics;
        open = foreground;
        mouseX = x;
        mouseY = y;
        long now = System.nanoTime();
        frameMs = Math.min(100, (now - last) / 1e6f);
        last = now;
    }

    public static void end() { g = null; }

    /** What of a line is left after this many ticks, as the game counts it. */
    private static float left(GuiMessage.Line line, int ticks) {
        if (open) return 1;
        float t = Math.clamp((1 - (ticks - line.addedTime()) / 200f) * 10, 0, 1);
        return t * t;
    }

    /**
     * Instead of the strip behind every line. The words come after it, moved by slide.
     * @return how many lines are in view, or -1 if the game should go on by itself
     */
    public static int pane(List<GuiMessage.Line> lines, int scroll, int page, int ticks, int width, int bottom, int high, float scale, float slide, boolean waiting, boolean restricted) {
        if (!on || g == null) return -1;
        int most = Math.min(lines.size() - scroll, page), count = 0;
        float sum = 0, strongest = 0;
        for (int i = 0; i < most; i++) {
            float a = left(lines.get(i + scroll), ticks);
            if (a <= 1e-5f) continue;
            count++;
            sum += a;
            strongest = Math.max(strongest, a);
        }
        if (restricted) {
            sum++;
            strongest = 1;
        }
        float solid = Minecraft.getInstance().options.textBackgroundOpacity().get().floatValue();
        if (sum == 0) {
            tall = 0;
            return 0;
        }
        P.g = g;
        P.band = 1 / (scale * Minecraft.getInstance().getWindow().getGuiScale()) * Math.max(1, Math.round(Minecraft.getInstance().getWindow().getGuiScale() / 2f));
        P.alpha = Math.min(1, solid * 2) * strongest;
        float want = sum * high;
        tall = tall <= 0 || want < tall || Math.abs(want - tall) < 0.4f ? want : Glass.ease(tall, want, frameMs * 2);
        float x = -INSET - 3, y = bottom - tall - 3 - slide, w = width + INSET + 11, h = tall + (waiting ? 9 : 0) + 6;
        boolean rich = Quality.level() != Config.GlassQuality.LITE && !Quality.dropped();
        if (rich) {
            P.orb(x + 26, y + h - 8, Math.min(60, h + 14), Theme.orbA());
            P.orb(x + w - 30, y + 8, Math.min(60, h + 14), Theme.orbB());
            P.glow(x, y, w, h, 6, Theme.accent(), 2);
        }
        P.box(x, y, w, h, 6, fill(rich), Theme.specular());
        if (open) hover(lines, scroll, most, width, bottom, high, scale);
        P.alpha = 1;
        return count;
    }

    /** The game's letters are white, so the pane stays dark enough for them in the light theme, too. */
    private static int fill(boolean rich) {
        return Config.data.themeMode == Config.ThemeMode.LIGHT ? 0x90202C38 : Theme.dense(rich ? Theme.frost() : Theme.popup());
    }

    private static void hover(List<GuiMessage.Line> lines, int scroll, int most, int width, int bottom, int high, float scale) {
        // With the words moved in, and as far to the right as the button reaches.
        float x = mouseX / scale - INSET, y = mouseY / scale;
        int at = (int) Math.floor((bottom - y) / high);
        GuiMessage now = at >= 0 && at < most && x >= -INSET - 3 && x < width + 12 + BUTTON && !SafeStream.on() ? lines.get(at + scroll).parent() : null;
        if (now != hovered) lit = 0;
        hovered = now;
        if (now == null) return;
        lit = Glass.ease(lit, 1, frameMs * 1.6f);
        from = to = at;
        while (from > 0 && lines.get(from - 1 + scroll).parent() == now) from--;
        while (to < most - 1 && lines.get(to + 1 + scroll).parent() == now) to++;
        P.box(-INSET - 1, bottom - (to + 1) * high, width + INSET + 7, (to - from + 1) * high, 3.5f, Theme.alpha(Theme.active(), lit * 0.8f), Theme.alpha(Theme.edge(), lit * 0.8f));
    }

    /** Over the words: the button for the message under the mouse. */
    public static void button(int width, int bottom, int high, float scale) {
        if (!on || g == null || !open || hovered == null) return;
        P.g = g;
        float x = width + 12, y = bottom - (from + to + 1) / 2f * high - 6, room = g.guiWidth() / scale - INSET;
        // Next to the chat, or on it where the window ends there.
        if (x + BUTTON + 4 > room) x = width - BUTTON + 2;
        bx = (x + INSET) * scale;
        by = y * scale;
        bw = BUTTON * scale;
        bh = 12 * scale;
        boolean over = mouseX >= bx && mouseY >= by && mouseX < bx + bw && mouseY < by + bh, done = copied == hovered && System.nanoTime() - copiedAt < 1_500_000_000L;
        g.nextStratum();
        P.alpha = lit;
        if (over || done) P.glow(x, y, BUTTON, 12, 6, Theme.accent(), 2);
        P.box(x, y, BUTTON, 12, 6, over ? Theme.active() : Theme.popup(), over ? Theme.specular() : Theme.edge());
        P.fitted(done ? "Copied" : "Copy", x + BUTTON / 2, y + 6, 8, Theme.text(), BUTTON - 6);
        P.alpha = 1;
        if (over) g.requestCursor(com.mojang.blaze3d.platform.cursor.CursorTypes.POINTING_HAND);
    }

    /** What the game would fill apart from the lines: only the handle that shows how far one has scrolled is still needed. */
    public static boolean fill(int x0, int y0, int x1, int y1) {
        if (!on || g == null) return false;
        if (x1 - x0 != 2) return true;
        P.g = g;
        P.box(x0, Math.min(y0, y1), 2.5f, Math.max(8, Math.abs(y1 - y0)), 1.2f, Theme.alpha(Theme.WHITE, 0.55f), 0);
        return true;
    }

    /** Behind what is being typed. */
    public static boolean input(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1) {
        if (!on) return false;
        P.g = graphics;
        P.band = Math.max(1, Math.round(Minecraft.getInstance().getWindow().getGuiScale() / 2f)) / (float) Minecraft.getInstance().getWindow().getGuiScale();
        P.box(x0, y0, x1 - x0, y1 - y0, 5, fill(true), Theme.specular());
        return true;
    }

    /** True if the click was on the button. */
    public static boolean clicked(double x, double y, int button) {
        if (button != com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT || bw <= 0 || hovered == null || x < bx || y < by || x >= bx + bw || y >= by + bh) return false;
        copy(hovered);
        return true;
    }

    static void copy(GuiMessage message) {
        Minecraft.getInstance().keyboardHandler.setClipboard(message.content().getString());
        copied = message;
        copiedAt = System.nanoTime();
        Toasts.push("copied", "Message copied", Toasts.Kind.GOOD);
    }
}
