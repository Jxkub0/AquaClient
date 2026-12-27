package dev.aqua;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/** Draws on a 1288x724 virtual canvas (half the mockup size) scaled to any window. */
abstract class GlassScreen extends Screen {
    private static final Style FONT = Style.EMPTY.withFont(
        new FontDescription.Resource(Identifier.fromNamespaceAndPath("aquaclient", "ui")));

    interface Drag { void to(float x); }
    private record Hit(float x, float y, float w, float h, Runnable left, Runnable right, Drag drag) {}

    private final List<Hit> hits = new ArrayList<>();
    private Drag dragging;
    private float scale, ox, oy;
    protected GuiGraphicsExtractor g;
    protected float mx, my;

    GlassScreen() { super(Component.literal("Aqua Client")); }

    protected abstract void draw();

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        g = graphics;
        scale = Math.min(width / 1288f, height / 724f);
        ox = (width - 1288 * scale) / 2;
        oy = (height - 724 * scale) / 2;
        mx = (mouseX - ox) / scale;
        my = (mouseY - oy) / scale;
        hits.clear();
        g.pose().pushMatrix();
        g.pose().translate(ox, oy);
        g.pose().scale(scale, scale);
        draw();
        g.pose().popMatrix();
    }

    @Override public boolean isPauseScreen() { return false; }

    // ---- input ----
    protected void click(float x, float y, float w, float h, Runnable left) { hits.add(new Hit(x, y, w, h, left, null, null)); }
    protected void click(float x, float y, float w, float h, Runnable left, Runnable right) { hits.add(new Hit(x, y, w, h, left, right, null)); }
    protected void drag(float x, float y, float w, float h, Drag d) { hits.add(new Hit(x, y, w, h, null, null, d)); }
    /** Makes everything drawn so far unclickable (used under popups). */
    protected void blockBelow() { hits.clear(); }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
        float x = (float) (e.x() - ox) / scale, y = (float) (e.y() - oy) / scale;
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (x < h.x || y < h.y || x >= h.x + h.w || y >= h.y + h.h) continue;
            if (h.drag != null && e.button() == 0) { dragging = h.drag; dragging.to(x); }
            else {
                Runnable r = e.button() == 0 ? h.left : h.right;
                if (r != null) r.run();
            }
            return true;
        }
        return super.mouseClicked(e, doubled);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (dragging == null) return super.mouseDragged(e, dx, dy);
        dragging.to((float) (e.x() - ox) / scale);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        dragging = null;
        return super.mouseReleased(e);
    }

    // ---- drawing ----
    private void span(int x1, int y, int x2, int color) { if (x2 > x1) g.fill(x1, y, x2, y + 1, color); }

    /** Rounded rect with anti-aliased corners and optional 1px edge (brighter on top). */
    protected void box(float x, float y, float w, float h, float r, int fill, int edge) {
        g.pose().pushMatrix();
        g.pose().scale(0.5f, 0.5f);
        int X = Math.round(x * 2), Y = Math.round(y * 2), W = Math.round(w * 2), H = Math.round(h * 2);
        int R = Math.min(Math.round(r * 2), Math.min(W, H) / 2);
        for (int row = 0; row < H; row++) {
            float d = row < R ? R - row - 0.5f : row >= H - R ? row - (H - R) + 0.5f : 0;
            float in = d > 0 ? R - (float) Math.sqrt(R * R - d * d) : 0;
            int i = (int) Math.ceil(in), l = X + i, rt = X + W - i, yy = Y + row;
            boolean cap = row < 2 || row >= H - 2;
            int ec = edge == 0 ? fill : row < 2 ? Theme.SPECULAR : edge;
            if (i > in) {
                int aa = Theme.alpha(ec, i - in);
                span(l - 1, yy, l, aa);
                span(rt, yy, rt + 1, aa);
            }
            if (cap) span(l, yy, rt, ec);
            else if (edge != 0) {
                int t = R > 0 && d > 0 ? 3 : 2;
                span(l, yy, l + t, edge);
                span(l + t, yy, rt - t, fill);
                span(rt - t, yy, rt, edge);
            } else span(l, yy, rt, fill);
        }
        g.pose().popMatrix();
    }

    protected void glow(float x, float y, float w, float h, float r, int color) {
        for (int i = 1; i <= 6; i++) box(x - i * 2, y - i * 2, w + i * 4, h + i * 4, r + i * 2, Theme.alpha(color, 0.035f), 0);
    }

    private Component ui(String s) { return Component.literal(s).withStyle(FONT); }

    protected float textWidth(String s, float px) { return font.width(ui(s)) * px / 11f; }

    /** px = font size; cy = vertical centre. */
    protected void text(String s, float x, float cy, float px, int color) {
        float k = px / 11f;
        g.pose().pushMatrix();
        g.pose().translate(x, cy - 4.5f * k);
        g.pose().scale(k, k);
        g.text(font, ui(s), 0, 0, color, false);
        g.pose().popMatrix();
    }

    protected void centered(String s, float cx, float cy, float px, int color) {
        text(s, cx - textWidth(s, px) / 2, cy, px, color);
    }

    protected void title(float y, float px, String subtitle) {
        float x = 644 - textWidth("Aqua Client", px) / 2;
        for (int d = 1; d <= 3; d++)
            for (int i = 0; i < 8; i++)
                text("Aqua Client", x + (float) Math.cos(i * Math.PI / 4) * d * 1.5f,
                    y + (float) Math.sin(i * Math.PI / 4) * d * 1.5f, px, 0x0C9FDCFF);
        for (float b = 0; b <= 1.5f; b += 0.75f) text("Aqua Client", x + b, y, px, Theme.TEXT);
        centered(subtitle, 644, y + px * 0.75f, 22, Theme.DIM);
    }

    private static final Map<String, String> ICONS = Map.of(
        "Favorites", "....#....|...###...|#########|.#######.|..#####..|..##.##..|.##...##.",
        "Combat", ".......##|......###|.....###.|#...###..|.#.###...|..###....|..##.....|.#..#....|#....#...",
        "Movement", "..###....|..###....|..###....|..####...|..#######|.########|.########",
        "Render", "..#####..|.##...##.|##..#..##|#..###..#|##..#..##|.##...##.|..#####..",
        "World", "..#####..|.#.###.#.|#..##...#|##.......|###..##.#|#....####|.#....##.|..#####..",
        "Player", "...###...|..#####..|..#####..|...###...|.........|.#######.|#########|#########",
        "Addons", "....#....|..#####..|#########|####.####|####.####|.###.###.|...#.#...",
        "Settings", "...###...|.#.###.#.|..#####..|###...###|###...###|..#####..|.#.###.#.|...###...",
        "Lock", "..#####..|.##...##.|.#.....#.|#########|####.####|####.####|#########");

    protected void icon(String name, float x, float cy, int color) {
        String[] rows = ICONS.getOrDefault(name, "").split("\\|");
        g.pose().pushMatrix();
        g.pose().translate(x, cy - rows.length * 0.75f);
        g.pose().scale(1.5f, 1.5f);
        for (int r = 0; r < rows.length; r++)
            for (int c = 0; c < rows[r].length(); c++)
                if (rows[r].charAt(c) == '#') g.fill(c, r, c + 1, r + 1, color);
        g.pose().popMatrix();
    }
}
