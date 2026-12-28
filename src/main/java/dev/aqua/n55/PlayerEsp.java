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

import dev.aqua.Visuals;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class PlayerEsp extends Nova {
    private static final String HEALTH = "Health";
    private static final int RED = 0xFFFF5566, AMBER = 0xFFFFBB33, GREEN = 0xFF55EE88;
    public final ModeSetting style = this.add(new ModeSetting("Style", "A full rounded box, or just its corners.", "Box", "Box", "Corners"));
    public final ModeSetting colorMode = this.add(
        new ModeSetting("Color", "The theme's color, one of your own, or green to red by how much health they have.",
            WorldOverlay.GUI_COLOR, WorldOverlay.GUI_COLOR, WorldOverlay.CUSTOM, HEALTH)
    );
    public final ColorSetting color = this.add(new ColorSetting("Box Color", "Color of the boxes with the Custom color.", 0x8B6CFF));
    public final BooleanSetting fill = this.add(new BooleanSetting("Fill", "Fills the box with a see-through tint, like the menu's glass panels.", true));
    public final NumberSetting fillOpacity = this.add(new NumberSetting("Fill Opacity", "How solid the fill is.", 12.0, 2.0, 60.0, 1.0).suffix("%"));
    public final BooleanSetting glow = this.add(new BooleanSetting("Glow", "A soft glow round each box.", true));
    public final BooleanSetting healthBar = this.add(new BooleanSetting("Health Bar", "A pill beside the box that empties as they lose health.", true));
    public final BooleanSetting nameTag = this.add(
        new BooleanSetting("Name", "A pill under the box with their name and distance. Left out while Name Tags shows players.", true)
    );
    public final BooleanSetting tracers = this.add(new BooleanSetting("Tracers", "Draws a line from your crosshair to each player.", false));
    public final NumberSetting thickness = this.add(
        new NumberSetting("Thickness", "Width of the box edges and tracers, in screen pixels.", 1.5, 0.5, 4.0, 0.25).suffix("px")
    );
    public final NumberSetting range = this.add(new NumberSetting("Range", "How far away players are shown.", 128.0, 16.0, 512.0, 16.0).suffix(" blocks"));
    public final BooleanSetting invisible = this.add(new BooleanSetting("Invisible", "Shows invisible players too.", true));
    public final BooleanSetting showSelf = this.add(new BooleanSetting("Show Yourself", "A box round your own player too, seen in third person.", false));

    public PlayerEsp() { super(Visuals.Group.WORLD, "Player ESP", "Highlights players through walls with frosted boxes."); }

    private static final Comparator<Shown> FARTHEST = Comparator.comparingDouble(s -> -s.distance);
    private final List<Shown> shown = new ArrayList<>();
    private int made = -1;

    /** Farthest first, so the nearest ends up on top. Who is shown is worked out once a tick. */
    private List<Shown> shown() {
        if (this.made == Seen.tick()) return this.shown;
        this.made = Seen.tick();
        this.shown.clear();
        double max = this.range.get() * this.range.get();
        List<LivingEntity> all = Seen.living();
        for (int i = 0; i < all.size(); i++) {
            if (!(all.get(i) instanceof Player player) || player == mc.player && !this.showSelf.get()) continue;
            if (player.isSpectator() || !player.isAlive() || !this.invisible.get() && player.isInvisibleTo(mc.player)) continue;
            double distance = player.distanceToSqr(mc.player);
            if (distance <= max) this.shown.add(new Shown(player, Math.sqrt(distance)));
        }
        this.shown.sort(FARTHEST);
        return this.shown;
    }

    @Override
    void onSettingChanged(Option<?> option) { this.made = -1; }

    @Override
    void onDisable() {
        this.shown.clear();
        this.made = -1;
    }

    /** Finds a player's box on the screen of this frame; false if there is none. */
    private static boolean project(Shown box, WorldOverlay.Frame frame) {
        if (box.player.isRemoved() || box.player == mc.player && mc.options.getCameraType().isFirstPerson()) return false;
        frame.take(box.player, 0.0);
        frame.grow(0.1, 0.05, 0.1);
        if (!frame.sees()) return false;
        float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        for (int i = 0; i < 8; i++) {
            if (!frame.project(frame.cornerX(i), frame.cornerY(i), frame.cornerZ(i))) return false;
            minX = Math.min(minX, frame.sx);
            maxX = Math.max(maxX, frame.sx);
            minY = Math.min(minY, frame.sy);
            maxY = Math.max(maxY, frame.sy);
        }
        box.x = minX;
        box.y = minY;
        box.w = maxX - minX;
        box.h = maxY - minY;
        return maxX >= 0 && maxY >= 0 && minX <= frame.screenW && minY <= frame.screenH;
    }

    static float healthFraction(Player player) {
        float max = player.getMaxHealth() + player.getAbsorptionAmount();
        return max > 0.0F ? Mth.clamp((player.getHealth() + player.getAbsorptionAmount()) / max, 0.0F, 1.0F) : 0.0F;
    }

    private static int healthColor(float fraction) {
        return fraction < 0.5F ? Look.lerpColor(RED, AMBER, fraction * 2.0F) : Look.lerpColor(AMBER, GREEN, (fraction - 0.5F) * 2.0F);
    }

    private int colorFor(Player player) {
        int friend = Look.friend(player);
        if (friend != 0) return friend;
        return this.colorMode.is(HEALTH) ? healthColor(healthFraction(player)) : WorldOverlay.color(this.colorMode, this.color, 0.0F);
    }

    @Override
    void render(WorldOverlay.Frame frame) {
        List<Shown> all = this.shown();
        for (int i = 0; i < all.size(); i++) if (project(all.get(i), frame)) this.drawBox(all.get(i), frame);
    }

    private void drawBox(Shown box, WorldOverlay.Frame frame) {
        int c = this.colorFor(box.player);
        float x = box.x, y = box.y, w = box.w, h = box.h, line = this.thickness.get().floatValue();
        float round = Math.min(w, h) * 0.12F, radius = Mth.clamp(round, 2.0F, 10.0F);
        if (this.glow.get())
            Canvas.frame(x, y, w, h, radius, Mth.clamp(round, 3.0F, 10.0F), WorldOverlay.alpha(c, 0.2F), WorldOverlay.alpha(c, 0.0F));
        if (this.fill.get()) Canvas.roundedRect(x, y, w, h, radius, WorldOverlay.alpha(c, this.fillOpacity.get().floatValue() / 100.0F));
        if (this.style.is("Box")) {
            Canvas.frame(x + line + 0.75F, y + line + 0.75F, w - 2 * line - 1.5F, h - 2 * line - 1.5F, radius, line + 1.5F, 0x70000000, 0x70000000);
            Canvas.frame(x + line, y + line, w - 2 * line, h - 2 * line, radius, line, c, c);
        } else drawCorners(x, y, w, h, line, c);
        if (this.healthBar.get()) {
            float fraction = healthFraction(box.player), barW = Math.max(2.0F, line + 1.5F), barX = x - barW - Math.max(2.0F, line + 1.0F);
            Canvas.roundedRect(barX - 0.5F, y - 0.5F, barW + 1.0F, h + 1.0F, barW / 2.0F + 0.5F, 0x90000000);
            float filled = h * fraction;
            if (filled > 0.5F) Canvas.roundedRect(barX, y + h - filled, barW, filled, barW / 2.0F, healthColor(fraction));
        }
        if (this.tracers.get()) {
            float fromX = frame.screenW / 2.0F, fromY = frame.screenH / 2.0F, toX = x + w / 2.0F, toY = y + h;
            Canvas.line(fromX, fromY, toX, toY, line + 1.5F, 0x50000000);
            Canvas.line(fromX, fromY, toX, toY, line, WorldOverlay.alpha(c, 0.85F));
        }
    }

    private static void drawCorners(float x, float y, float w, float h, float line, int color) {
        float len = Math.min(w, h) * 0.25F;
        for (int pass = 0; pass < 2; pass++) {
            int c = pass == 0 ? 0x70000000 : color;
            float width = pass == 0 ? line + 1.5F : line;
            for (int corner = 0; corner < 4; corner++) {
                boolean right = (corner & 1) != 0, low = corner >= 2;
                float cx = right ? x + w : x, cy = low ? y + h : y;
                Canvas.line(cx, cy, right ? cx - len : cx + len, cy, width, c);
                Canvas.line(cx, cy, cx, low ? cy - len : cy + len, width, c);
            }
        }
    }

    @Override
    void labels(WorldOverlay.Frame frame) {
        if (!this.nameTag.get() || NameTags.showsPlayers()) return;
        List<Shown> all = this.shown();
        for (int i = 0; i < all.size(); i++) {
            Shown box = all.get(i);
            if (project(box, frame))
                frame.label(Look.name(box.player), box.away, box.x + box.w / 2.0F, box.y + box.h + frame.tagHeight() + 2.0F, this.colorFor(box.player));
        }
    }

    private static final class Shown {
        final Player player;
        final double distance;
        final String away;
        float x, y, w, h;

        Shown(Player player, double distance) {
            this.player = player;
            this.distance = distance;
            this.away = Math.round(distance) + "m";
        }
    }
}
