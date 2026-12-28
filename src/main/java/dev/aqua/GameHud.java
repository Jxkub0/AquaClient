/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.util.ArrayList;
import java.util.List;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.network.chat.numbers.StyledFormat;

/** A part of the game's own HUD in our editor. Moving one switches on the mod of the hub that does it. */
record GameHud(HudTweak tweak) implements HudOverlay.Item {
    private static List<GameHud> all;

    static List<GameHud> all() {
        if (all != null) return all;
        List<GameHud> out = new ArrayList<>();
        for (Class<? extends HudTweak> type : List.of(ScoreboardTweaks.class, BossBarTweaks.class, ActionBarTweaks.class, TitleTweaks.class, HotbarTweaks.class,
            HeartTweaks.class, FoodTweaks.class, ArmorTweaks.class, AirTweaks.class, MountTweaks.class, XpTweaks.class, ItemNameTweaks.class, SubtitleTweaks.class))
            out.add(new GameHud(Modules.get().get(type)));
        return all = out;
    }

    static GameHud scoreboard() { return all().getFirst(); }

    @Override public String label() { return tweak.title; }

    /** Only for the side it is on; the place itself is among the tweak's options. */
    @Override public Config.HudWidget config() {
        Minecraft mc = Minecraft.getInstance();
        float w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        float[] at = bounds(w, h);
        SIDE.place(at[0] + at[2] / 2 > w / 2 ? 1 : 0, at[1] + at[3] / 2 > h / 2 ? 1 : 0);
        return SIDE;
    }

    private static final Config.HudWidget SIDE = new Config.HudWidget(0, 0);

    @Override public boolean on() { return !tweak.isActive() || !tweak.hide.get(); }

    @Override public void flip() {
        boolean hide = on();
        use();
        tweak.hide.set(hide);
    }

    private void use() { if (!tweak.isActive()) tweak.toggle(); }

    @Override public float scale() { return tweak.isActive() ? tweak.size.get().floatValue() : 1; }
    @Override public float opacity() { return 1; }

    @Override public void scale(float k) {
        use();
        tweak.size.set((double) Math.clamp(Math.round(k * 100) / 100f, 0.4f, 2));
    }

    @Override public void opacity(float a) {}

    @Override public void resetStyle() {
        tweak.size.reset();
        tweak.right.reset();
        tweak.down.reset();
        tweak.hide.reset();
        if (tweak.isActive()) tweak.toggle();
    }

    @Override public void moveTo(float x, float y, HudOverlay.Layout l, float w, float h) {
        use();
        float unit = unit();
        tweak.right.set(Math.round(tweak.right.get() + (x - l.x()) * unit));
        tweak.down.set(Math.round(tweak.down.get() + (y - l.y()) * unit));
    }

    /** GUI pixels in one unit of the editor. */
    private static float unit() {
        Minecraft mc = Minecraft.getInstance();
        return Math.min(mc.getWindow().getGuiScaledWidth() / 1288f, mc.getWindow().getGuiScaledHeight() / 724f);
    }

    /** Where it is now, in the units of the editor. */
    HudOverlay.Layout layout() {
        Minecraft mc = Minecraft.getInstance();
        float unit = unit();
        float[] at = bounds(mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
        return new HudOverlay.Layout(this, List.of(), at[0] / unit, at[1] / unit, at[2] / unit, at[3] / unit);
    }

    private float[] bounds(float w, float h) {
        float[] at = home(w, h);
        if (!tweak.isActive()) return at;
        float k = tweak.size.get().floatValue(), ax = w * tweak.ax, ay = h * tweak.ay + tweak.dy;
        return new float[] {(at[0] - ax) * k + tweak.x(w), (at[1] - ay) * k + tweak.y(h), at[2] * k, at[3] * k};
    }

    /** Where the game puts it. What is not there right now gets the room it usually takes. */
    private float[] home(float w, float h) {
        float mid = w / 2;
        return switch (tweak.slot) {
            case 0 -> new float[] {mid - 75, h - 73, 150, 11};
            case 1 -> new float[] {mid - 91, 2, 182, 16};
            case 2 -> new float[] {mid - 110, h / 2 - 42, 220, 64};
            case 3 -> board(w, h);
            case HudTweak.HOTBAR -> new float[] {mid - 91, h - 22, 182, 22};
            case HudTweak.HEARTS -> new float[] {mid - 91, h - 39, 81, 9};
            case HudTweak.FOOD, HudTweak.MOUNT -> new float[] {mid + 10, h - 39, 81, 9};
            case HudTweak.ARMOR -> new float[] {mid - 91, h - 49, 81, 9};
            case HudTweak.AIR -> new float[] {mid + 10, h - 49, 81, 9};
            case HudTweak.XP -> new float[] {mid - 91, h - 29, 182, 5};
            case HudTweak.ITEM_NAME -> new float[] {mid - 60, h - 60, 120, 11};
            default -> new float[] {w - 92, h - 55, 90, 20};
        };
    }

    static Objective objective() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return null;
        Scoreboard board = mc.level.getScoreboard();
        PlayerTeam team = board.getPlayersTeam(mc.player.getScoreboardName());
        Objective own = team == null || team.getColor().isEmpty() ? null : board.getDisplayObjective(team.getColor().get().displaySlot());
        return own != null ? own : board.getDisplayObjective(DisplaySlot.SIDEBAR);
    }

    /** As wide and as high as the game draws it. */
    private static float[] board(float w, float h) {
        Objective shown = objective();
        int rows = 5, wide = 92;
        if (shown != null) {
            Font font = Minecraft.getInstance().font;
            Scoreboard board = shown.getScoreboard();
            var format = shown.numberFormatOrDefault(StyledFormat.SIDEBAR_DEFAULT);
            List<PlayerScoreEntry> scores = board.listPlayerScores(shown).stream().filter(s -> !s.isHidden()).limit(15).toList();
            rows = scores.size();
            wide = font.width(shown.getDisplayName());
            for (PlayerScoreEntry s : scores) {
                int number = font.width(s.formatValue(format));
                wide = Math.max(wide, font.width(PlayerTeam.formatNameForTeam(board.getPlayersTeam(s.owner()), s.ownerName())) + (number > 0 ? font.width(": ") + number : 0));
            }
        }
        float bottom = (int) (h / 2) + rows * 3;
        return new float[] {w - wide - 5, bottom - rows * 9 - 10, wide + 4, rows * 9 + 10};
    }

    /** Whether the game shows it by itself at the moment. */
    boolean there() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !on()) return false;
        boolean survival = mc.gameMode != null && mc.gameMode.canHurtPlayer();
        return switch (tweak.slot) {
            case 3 -> objective() != null && !Config.data.safeStream;
            case HudTweak.HOTBAR -> !mc.player.isSpectator();
            case HudTweak.HEARTS, HudTweak.FOOD, HudTweak.XP -> survival;
            case HudTweak.ARMOR -> survival && mc.player.getArmorValue() > 0;
            default -> false;
        };
    }
}
