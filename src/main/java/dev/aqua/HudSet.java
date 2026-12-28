/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.nio.IntBuffer;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import meteordevelopment.meteorclient.events.entity.player.AttackEntityEvent;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.BufferUtils;
import org.lwjgl.sdl.SDLPower;

/** A pill with a picture and, if wanted, a slim bar. What it says is worked out in ticks, never while drawing. */
abstract class Chip extends HudVisual {
    private static final float BAR = 44;
    private final int every;
    private long at = -10_000;
    private boolean safe;
    ItemStack icon = ItemStack.EMPTY;
    /** What to show as a picture as long as there is nothing better. Stacks cannot be made before a world is there. */
    Item standing;
    /** Nothing to say means nothing is drawn. */
    String text = "";
    /** Color of the text, 0 for the usual one. */
    int tint;
    /** 0..1 for a bar, or less than 0 for none. */
    float bar = -1;
    int barColor;

    Chip(String name, int every, String description) {
        super(name, description);
        this.every = every;
        Pill.spot(this);
    }

    Chip(String name, int every, String description, float x, float y) {
        super(name, description);
        this.every = every;
        home(x, y);
    }

    /** Makes this the picture. */
    void show(Item item) { if (!icon.is(item)) icon = new ItemStack(item); }

    /** Sets the fields above. The player and the world are there. */
    abstract void look();

    /** What the HUD editor shows while there is nothing to say. */
    String sample() { return title; }

    /** Whether something is painted on the left. */
    boolean pictured() { return !icon.isEmpty(); }

    void picture(Glass p, float x, float cy) { item(p, icon, x, cy - 8, 16, false); }

    static int slot(Setting<SettingColor> color) { return color.get().getPacked() | 0xFF000000; }

    private String text(boolean preview) {
        long stamp = HudOverlay.stamp();
        if (stamp - at >= every || stamp < at || safe != Config.data.safeStream) {
            at = stamp;
            safe = Config.data.safeStream;
            tint = 0;
            bar = -1;
            text = "";
            if (mc.player != null && mc.level != null) {
                if (standing != null) show(standing);
                standing = null;
                look();
            }
        }
        return text.isEmpty() && preview ? sample() : text;
    }

    @Override float width(Glass p, boolean preview) {
        String says = text(preview);
        return 26 + (pictured() ? 21 : 0) + p.textWidth(says, 13) + (bar >= 0 ? BAR + 9 : 0);
    }

    @Override float height(boolean preview) { return text(preview).isEmpty() ? 0 : Pill.H; }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        panel(p, x, y, w, h, h / 2);
        float cx = x + 13;
        if (pictured()) {
            picture(p, cx - 3, y + h / 2);
            cx += 18;
        }
        String says = text(true);
        HudOverlay.text(p, says, cx, y + h / 2, 13, tint == 0 ? Theme.text() : tint);
        if (bar >= 0) Widgets.bar(p, x + w - 13 - BAR, y + h / 2 - 2, BAR, 4, bar, barColor == 0 ? Theme.accent() : barColor);
    }
}

/** A small graph on glass. The numbers live in one array that is written round and round. */
abstract class Sparkline extends HudVisual {
    static final int MOST = 60;
    final float[] values = new float[MOST];
    int next, filled;
    private final String label;
    String said = "";
    /** What reaches up to the top of the graph at least. */
    private final float least;

    Sparkline(String name, String label, String description, float least, float x, float y) {
        super(name, description);
        this.label = label;
        this.least = least;
        home(x, y);
    }

    final void add(float value) {
        values[next] = value;
        next = next + 1 == MOST ? 0 : next + 1;
        if (filled < MOST) filled++;
    }

    abstract int color(float value);

    @Override public void onActivate() {
        next = filled = 0;
        said = "";
    }

    @Override float width(Glass p, boolean preview) { return MOST * 2 + 20; }
    @Override float height(boolean preview) { return 40; }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        panel(p, x, y, w, h, 11);
        HudOverlay.text(p, label, x + 10, y + 10, 10, Theme.dim());
        HudOverlay.text(p, said, x + w - 10 - p.textWidth(said, 10), y + 10, 10, Theme.text());
        float top = least;
        for (int i = 0; i < filled; i++) top = Math.max(top, values[i]);
        p.g.pose().pushMatrix();
        p.g.pose().translate(x + 10, y + h - 6);
        // Half units, so that whole numbers are fine enough.
        p.g.pose().scale(0.5f, 0.5f);
        for (int i = 0; i < filled; i++) {
            float v = values[Math.floorMod(next - filled + i, MOST)];
            int left = (MOST - filled + i) * 4, tall = Math.max(2, Math.round(v / top * 38));
            int color = color(v);
            p.g.fill(left, -tall, left + 3, 0, Theme.alpha(color, 0.35f * p.alpha));
            p.g.fill(left, -tall, left + 3, -tall + 2, Theme.alpha(color, p.alpha));
        }
        p.g.pose().popMatrix();
    }
}

/** The twenty HUD mods of 1.2.5. */
final class HudSet {
    private static final String[] WINDS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
    static final String HIDDEN = "hidden";

    private HudSet() {}

    static String wind(float yaw) { return WINDS[Math.floorMod(Math.round(yaw / 45), 8)]; }

    /** From one place to another, as a direction of the compass. */
    static String wind(Vec3 from, double x, double z) { return wind((float) Math.toDegrees(Math.atan2(from.x - x, z - from.z))); }

    static String clock(long seconds) {
        return seconds < 3600 ? String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60)
            : String.format(Locale.ROOT, "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
    }

    static List<HudVisual> all() {
        return List.of(new PickupNotifier(), new ActionBarStyle(),
            new Chip("biome-pill", 10, "The biome you are in, with its weather if you like.") {
                private final Setting<Boolean> warmth = flag("temperature", "Add how warm it is.", true);
                private final Setting<Boolean> falls = flag("downfall", "Add what falls from the sky there.", true);

                @Override void look() {
                    BlockPos at = mc.player.blockPosition();
                    var biome = mc.level.getBiome(at);
                    text = biome.unwrapKey().map(key -> I18n.get("biome." + key.identifier().getNamespace() + "." + key.identifier().getPath())).orElse("Unknown");
                    float warm = biome.value().getBaseTemperature();
                    if (warmth.get()) text += String.format(Locale.ROOT, " • %.2f", warm);
                    if (falls.get()) {
                        Biome.Precipitation wet = biome.value().getPrecipitationAt(at, mc.level.getSeaLevel());
                        text += wet == Biome.Precipitation.NONE ? " • dry" : wet == Biome.Precipitation.SNOW ? " • snow" : " • rain";
                    }
                    color = warm >= 1 ? 0xFFFFC070 : warm < 0.15f ? 0xFFBFE6FF : 0xFF8FE0A8;
                }

                private int color = 0xFF8FE0A8;
                @Override boolean pictured() { return true; }
                @Override void picture(Glass p, float x, float cy) {
                    p.orb(x + 7, cy, 9, Theme.alpha(color, 0.5f));
                    p.ring(x + 7, cy, 4.5f, 2.5f, color);
                }
            },
            new WorldClock(),
            new Chip("local-time", 10, "The time on your computer.") {
                private final Setting<Boolean> half = flag("12-hours", "With AM and PM.", false);
                private final Setting<Boolean> seconds = flag("seconds", "Count the seconds, too.", false);
                private final Setting<Boolean> day = flag("weekday", "Put the day of the week in front.", false);
                private LocalTime now = LocalTime.NOON;

                @Override void look() {
                    now = LocalTime.now();
                    text = (day.get() ? LocalDate.now().getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + " " : "")
                        + String.format(Locale.ROOT, half.get() ? "%d:%02d" : "%02d:%02d", half.get() ? (now.getHour() + 11) % 12 + 1 : now.getHour(), now.getMinute())
                        + (seconds.get() ? String.format(Locale.ROOT, ":%02d", now.getSecond()) : "") + (half.get() ? now.getHour() < 12 ? " AM" : " PM" : "");
                }

                @Override boolean pictured() { return true; }
                @Override void picture(Glass p, float x, float cy) {
                    float cx = x + 7;
                    p.ring(cx, cy, 6.5f, 1, Theme.dim());
                    double m = now.getMinute() / 60.0 * Math.PI * 2, h = (now.getHour() % 12 + now.getMinute() / 60.0) / 12 * Math.PI * 2;
                    p.stroke(cx, cy, cx + (float) Math.sin(m) * 5, cy - (float) Math.cos(m) * 5, 1.2f, Theme.text());
                    p.stroke(cx, cy, cx + (float) Math.sin(h) * 3.4f, cy - (float) Math.cos(h) * 3.4f, 1.5f, Theme.accent());
                }
            },
            new Chip("speedometer", 2, "How fast you move, with a bar up to the best of the last minute.") {
                private final Setting<Boolean> total = flag("total-velocity", "Count falling and climbing, too.", false);
                private Vec3 before;
                private long then;
                private double smooth, best = 6;

                @Override void look() {
                    Vec3 here = mc.player.position();
                    long stamp = HudOverlay.stamp(), passed = stamp - then;
                    double way = before == null || passed <= 0 || passed > 20 ? 0 : total.get() ? here.distanceTo(before) : Math.hypot(here.x - before.x, here.z - before.z);
                    double speed = passed <= 0 ? 0 : way * 20 / passed;
                    // A teleport is no speed.
                    if (speed > 200) speed = 0;
                    smooth += (speed - smooth) * 0.5;
                    if (smooth < 0.01) smooth = 0;
                    best = Math.max(Math.max(6, smooth), best * 0.9985);
                    before = here;
                    then = stamp;
                    text = String.format(Locale.ROOT, "%.2f b/s", smooth);
                    bar = (float) (smooth / best);
                }
            },
            new Chip("server-brand", 100, "What the server runs on: Paper, Fabric, Velocity and so on.") {
                @Override void look() {
                    String brand = mc.getConnection() == null ? null : mc.getConnection().serverBrand();
                    if (Config.data.safeStream) text = HIDDEN;
                    else if (mc.isLocalServer()) text = "Singleplayer";
                    else if (brand == null || brand.isBlank()) text = "Unknown";
                    else {
                        String plain = brand.replaceAll("§.", "").replaceAll("[^\\x20-\\x7E]", "").strip();
                        // Proxies put what they pass on to in brackets behind their own name, or the other way round.
                        plain = plain.replaceAll("\\s*\\(([^)]*)\\)", " • $1");
                        text = plain.length() > 30 ? plain.substring(0, 29) + "…" : plain.isEmpty() ? "Unknown" : plain;
                    }
                }

                @Override boolean pictured() { return true; }
                @Override void picture(Glass p, float x, float cy) {
                    for (int i = -1; i <= 1; i++) {
                        p.box(x + 1, cy + i * 4.6f - 1.7f, 12, 3.4f, 1.2f, Theme.alpha(Theme.text(), 0.22f), 0);
                        p.box(x + 2.2f, cy + i * 4.6f - 0.7f, 1.4f, 1.4f, 0.7f, Theme.accent(), 0);
                    }
                }
            },
            new TickEstimate(), new DistanceTracker(), new FrameSparkline(),
            new Chip("facing-display", 1, "The way you look, with the exact yaw and pitch.") {
                private final Setting<Boolean> pitch = flag("pitch", "Add how far up or down you look.", true);
                private int yawIs = Integer.MIN_VALUE, pitchIs;
                private String cached = "";

                @Override void look() {
                    int yaw = Math.round(Mth.wrapDegrees(mc.player.getYRot()) * 10), up = pitch.get() ? Math.round(mc.player.getXRot() * 10) : 0;
                    // Only a turn needs new words.
                    if (yaw != yawIs || up != pitchIs || cached.isEmpty()) {
                        yawIs = yaw;
                        pitchIs = up;
                        cached = wind(yaw / 10f) + String.format(Locale.ROOT, pitch.get() ? " • %.1f° / %.1f°" : " • %.1f°", yaw / 10f, up / 10f);
                    }
                    text = cached;
                }

                @Override boolean pictured() { return true; }
                @Override void picture(Glass p, float x, float cy) {
                    float cx = x + 7;
                    p.ring(cx, cy, 6.5f, 1, Theme.dim());
                    // The needle points north.
                    double a = Math.toRadians(180 - (mc.player == null ? 0 : mc.player.getYRot()));
                    p.stroke(cx, cy, cx + (float) Math.sin(a) * 5, cy - (float) Math.cos(a) * 5, 1.6f, 0xFFFF7A86);
                    p.stroke(cx, cy, cx - (float) Math.sin(a) * 5, cy + (float) Math.cos(a) * 5, 1.6f, Theme.text());
                }
            },
            new Chip("heap-usage", 20, "How much memory the game uses, and how often it cleans up.") {
                private final Setting<Boolean> cleanups = flag("cleanups", "Add how many times a minute memory is cleaned up.", false);
                private List<GarbageCollectorMXBean> collectors;
                private final Minute runs = new Minute();
                private long ran = -1;

                @Override void look() {
                    Runtime r = Runtime.getRuntime();
                    long used = r.totalMemory() - r.freeMemory(), most = r.maxMemory(), share = used * 100 / most;
                    text = share + "% • " + (used >> 20) + " / " + (most >> 20) + " MB";
                    bar = (float) used / most;
                    barColor = share > 90 ? Theme.WARN : share > 75 ? Theme.AMBER : 0;
                    if (!cleanups.get()) return;
                    if (collectors == null) collectors = ManagementFactory.getGarbageCollectorMXBeans();
                    long n = 0;
                    for (GarbageCollectorMXBean c : collectors) n += Math.max(0, c.getCollectionCount());
                    if (ran >= 0 && n > ran) runs.add((int) (n - ran));
                    ran = n;
                    text += " • GC " + runs.sum() + "/min";
                }
            },
            new Chip("session-timer", 20, "How long you have been in this world or on this server.") {
                private Object world;
                private long since;

                @Override void look() {
                    if (world != mc.getConnection()) {
                        world = mc.getConnection();
                        since = System.nanoTime();
                    }
                    text = clock((System.nanoTime() - since) / 1_000_000_000L);
                }

                @Override public void onDeactivate() { world = null; }
                @Override boolean pictured() { return true; }
                @Override void picture(Glass p, float x, float cy) {
                    // An hourglass.
                    p.stroke(x + 3, cy - 6, x + 11, cy - 6, 1.4f, Theme.text());
                    p.stroke(x + 3, cy + 6, x + 11, cy + 6, 1.4f, Theme.text());
                    p.stroke(x + 4, cy - 5, x + 10, cy + 5, 1.2f, Theme.accent());
                    p.stroke(x + 10, cy - 5, x + 4, cy + 5, 1.2f, Theme.accent());
                }
            },
            new PingHistory(), new SaturationBar(),
            new Chip("level-progress", 4, "Your experience in points: this level, and what is missing until level 30.") {
                private final Setting<Integer> goal = count("goal", "The level you save up for.", 30, 1, 100);

                @Override void look() {
                    int level = mc.player.experienceLevel, need = mc.player.getXpNeededForNextLevel(), have = Math.round(mc.player.experienceProgress * need);
                    long left = -have;
                    for (int i = level; i < goal.get(); i++) left += need(i);
                    text = "Level " + level + " • " + have + " / " + need + " • " + (level >= goal.get() ? goal.get() + " reached" : left + " to " + goal.get());
                    bar = need == 0 ? 0 : (float) have / need;
                    barColor = 0xFF9BE56B;
                    tint = level >= goal.get() ? 0xFFB6F08C : 0;
                }

                private static int need(int level) { return level >= 30 ? 112 + (level - 30) * 9 : level >= 15 ? 37 + (level - 15) * 5 : 7 + level * 2; }
                { standing = Items.EXPERIENCE_BOTTLE; }
            },
            new Pill("region-position", "Chunk", 5, "Your chunk, where in it you stand, and the region file it is saved in.") {
                @Override String now() {
                    if (Config.data.safeStream) return HIDDEN;
                    BlockPos at = mc.player.blockPosition();
                    int cx = at.getX() >> 4, cz = at.getZ() >> 4;
                    return cx + ", " + cz + " • " + (at.getX() & 15) + " " + (at.getZ() & 15) + " • r." + (cx >> 5) + "." + (cz >> 5);
                }
            },
            new Pill("rendered-entities", "E", 5, "How many entities are drawn, of all that are near.") {
                @Override String now() {
                    return mc.gameRenderer.gameRenderState().levelRenderState.lastEntityRenderStateCount + " / " + mc.level.getEntityCount();
                }
            },
            new Chip("dimension-badge", 20, "The dimension you are in, in its color.") {
                @Override void look() {
                    var key = mc.level.dimension();
                    if (key == Level.OVERWORLD) set(Items.GRASS_BLOCK, "Overworld", 0xFFA6ECB0);
                    else if (key == Level.NETHER) set(Items.NETHERRACK, "Nether", 0xFFFF9A86);
                    else if (key == Level.END) set(Items.END_STONE, "The End", 0xFFE3D6FF);
                    else {
                        String path = key.identifier().getPath(), name = path.substring(path.lastIndexOf('/') + 1).replace('_', ' ').strip();
                        // The name of a world may be the name of a server.
                        set(Items.COMPASS, Config.data.safeStream ? HIDDEN : name.isEmpty() ? "Unknown" : Character.toUpperCase(name.charAt(0)) + name.substring(1), 0);
                    }
                }

                private void set(Item picture, String name, int color) {
                    show(picture);
                    text = name;
                    tint = color;
                }
            },
            new BatteryStatus());
    }
}

/** What was picked up lately, one line for each kind. The packet of the pickup tells, so moving things about does not count. */
final class PickupNotifier extends HudVisual {
    private static final class Line {
        final ItemStack stack;
        final String name;
        int count;
        long at;
        float shown;
        String text = "";

        Line(ItemStack stack, String name) {
            this.stack = stack;
            this.name = name;
        }
    }

    static PickupNotifier live;
    private static final float ROW = 24;
    private final Setting<Double> stay = number("duration", "Seconds a line stays.", 4, 1, 15);
    private final Setting<Integer> most = count("lines", "How many lines at most.", 6, 1, 12);
    private final Setting<Boolean> things = flag("items", "Items you pick up.", true);
    private final Setting<Boolean> arrows = flag("arrows", "Arrows and tridents that you take back.", true);
    private final Setting<Boolean> orbs = flag("experience", "Experience orbs.", true);
    private final Setting<Boolean> totals = flag("total", "Add how many you have now.", false);
    private final List<Line> lines = new ArrayList<>();
    private long drawn;

    PickupNotifier() {
        super("pickup-notifier", "Says what you pick up: items, arrows and experience, grouped and fading away.");
        home(0.991f, 0.72f);
    }

    @Override public void onActivate() { live = this; }

    @Override public void onDeactivate() {
        live = null;
        lines.clear();
    }

    /** Before the game takes the thing out of the world. */
    void took(Entity thing, int amount) {
        if (thing instanceof ExperienceOrb orb) {
            if (orbs.get()) add(new ItemStack(Items.EXPERIENCE_BOTTLE), "XP", Math.max(1, orb.getValue()));
        } else if (thing instanceof ItemEntity item) {
            if (things.get()) add(item.getItem().copyWithCount(1), item.getItem().getHoverName().getString(), amount);
        } else if (thing instanceof AbstractArrow arrow && arrows.get()) {
            ItemStack stack = arrow.getPickupItemStackOrigin().copyWithCount(1);
            add(stack, stack.getHoverName().getString(), Math.max(1, amount));
        }
    }

    private void add(ItemStack stack, String name, int amount) {
        Line line = null;
        for (Line l : lines) if (l.name.equals(name) && ItemStack.isSameItem(l.stack, stack)) line = l;
        if (line == null) {
            line = new Line(stack, name);
            lines.add(line);
            while (lines.size() > most.get()) lines.removeFirst();
        }
        line.count += amount;
        line.at = System.nanoTime();
        int have = 0;
        if (totals.get() && !name.equals("XP") && mc.player != null) {
            have = amount;
            for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
                ItemStack s = mc.player.getInventory().getItem(i);
                if (ItemStack.isSameItem(s, stack)) have += s.getCount();
            }
        }
        line.text = "+" + line.count + "  " + name + (have > 0 ? "  (" + have + ")" : "");
    }

    @Override float width(Glass p, boolean preview) {
        float w = lines.isEmpty() ? 130 : 60;
        for (Line l : lines) w = Math.max(w, p.textWidth(l.text, 13) + 44);
        return w;
    }

    @Override float height(boolean preview) {
        long now = System.nanoTime();
        lines.removeIf(l -> now - l.at > stay.get() * 1e9);
        return lines.isEmpty() ? preview ? ROW + 8 : 0 : lines.size() * ROW + 8;
    }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        float all = p.alpha;
        long now = System.nanoTime();
        float ms = Math.min(100, (now - drawn) / 1e6f);
        drawn = now;
        if (lines.isEmpty()) {
            panel(p, x, y, w, h, 12);
            HudOverlay.text(p, "Pickups", x + 14, y + h / 2, 13, Theme.dim());
            return;
        }
        // The pane goes with the last line.
        float last = 0;
        for (Line l : lines) last = Math.max(last, fade(l, now));
        p.alpha = all * last;
        panel(p, x, y, w, h, 12);
        float cy = y + 4 + ROW / 2;
        for (Line l : lines) {
            l.shown = Glass.ease(l.shown, 1, ms * 1.4f);
            p.alpha = all * fade(l, now) * l.shown;
            item(p, l.stack, x + 10 + (1 - l.shown) * 14, cy - 8, 16, false);
            HudOverlay.text(p, l.text, x + 32 + (1 - l.shown) * 14, cy, 13, Theme.text());
            cy += ROW;
        }
        p.alpha = all;
    }

    private float fade(Line l, long now) { return (float) Math.clamp((stay.get() * 1e9 - (now - l.at)) / 6e8, 0, 1); }
}

/** The line above the hotbar in a place of its own, with its colors. */
final class ActionBarStyle extends HudVisual {
    static ActionBarStyle live;
    private final Setting<Boolean> glass = flag("glass", "A pane of glass behind it.", true);
    private final Setting<Boolean> shadow = flag("shadow", "A shadow under the letters.", true);

    ActionBarStyle() {
        super("action-bar-style", "Moves and styles the line that servers write above your hotbar.");
        home(0.5f, 0.8f);
    }

    @Override public void onActivate() { live = this; }
    @Override public void onDeactivate() { live = null; }

    private Component message() {
        dev.aqua.mixin.ActionBarAccessor bar = (dev.aqua.mixin.ActionBarAccessor) mc.gui.hud;
        return bar.aqua$left() > 0 ? bar.aqua$message() : null;
    }

    @Override float width(Glass p, boolean preview) {
        Component says = message();
        return (says == null ? 90 : mc.font.width(VanillaGlass.lettering(says.getVisualOrderText())) * 1.55f) + 28;
    }

    @Override float height(boolean preview) { return preview || message() != null ? 28 : 0; }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        Component says = message();
        float all = p.alpha;
        if (says != null) p.alpha *= Math.min(1, ((dev.aqua.mixin.ActionBarAccessor) mc.gui.hud).aqua$left() / 15f);
        if (p.alpha > 0.03f) {
            if (glass.get()) panel(p, x, y, w, h, h / 2);
            if (says == null) HudOverlay.text(p, "Action bar", x + 14, y + h / 2, 13, Theme.dim());
            else {
                FormattedCharSequence line = VanillaGlass.lettering(says.getVisualOrderText());
                p.g.pose().pushMatrix();
                p.g.pose().translate(x + 14, y + h / 2 - 6.4f);
                p.g.pose().scale(1.55f, 1.55f);
                p.g.text(mc.font, line, 0, 0, Theme.alpha(Theme.text(), p.alpha), shadow.get());
                p.g.pose().popMatrix();
            }
        }
        p.alpha = all;
    }
}

final class WorldClock extends Chip {
    private final Setting<Boolean> half = flag("12-hours", "With AM and PM.", false);
    private final Setting<Boolean> day = flag("day", "Add the number of the day.", true);
    private boolean night;

    WorldClock() { super("world-clock", 10, "The time in the world, with the day and the sun or the moon."); }

    @Override void look() {
        long time = mc.level.getOverworldClockTime(), of = Math.floorMod(time, 24000L);
        int hour = (int) (of / 1000 + 6) % 24, minute = (int) (of % 1000 * 60 / 1000);
        night = of >= 12542 && of < 23460;
        text = (half.get() ? String.format(Locale.ROOT, "%d:%02d %s", (hour + 11) % 12 + 1, minute, hour < 12 ? "AM" : "PM") : String.format(Locale.ROOT, "%02d:%02d", hour, minute))
            + (day.get() ? " • Day " + Math.floorDiv(time, 24000L) : "");
    }

    @Override boolean pictured() { return true; }

    @Override void picture(Glass p, float x, float cy) {
        float cx = x + 7;
        if (night) {
            p.orb(cx, cy, 10, 0x60BFD4FF);
            p.box(cx - 5, cy - 5, 10, 10, 5, 0xFFDDE8FF, 0);
            p.box(cx - 1.5f, cy - 6, 9, 9, 4.5f, 0xD0202A3C, 0);
            return;
        }
        p.orb(cx, cy, 11, 0x70FFD27A);
        p.box(cx - 3.5f, cy - 3.5f, 7, 7, 3.5f, 0xFFFFDC8A, 0);
        for (int i = 0; i < 8; i++) {
            float dx = (float) Math.cos(i * Math.PI / 4), dy = (float) Math.sin(i * Math.PI / 4);
            p.stroke(cx + dx * 5, cy + dy * 5, cx + dx * 7, cy + dy * 7, 1, 0xFFFFDC8A);
        }
    }
}

/** The server says once a second of its own time which tick it is at. How far apart that comes in is how fast it runs. */
final class TickEstimate extends Chip {
    private static final int KEPT = 12;
    private final long[] when = new long[KEPT], tick = new long[KEPT];
    private int next, filled;

    TickEstimate() { super("tps-estimator", 10, "How many ticks a second the server manages, from when its clock comes in."); }

    @Override public synchronized void onActivate() { next = filled = 0; }

    /** On the network thread. */
    @EventHandler
    private synchronized void onPacket(PacketEvent.Receive event) {
        if (!(event.packet instanceof ClientboundSetTimePacket packet)) return;
        long at = System.nanoTime();
        int last = (next + KEPT - 1) % KEPT;
        // Another world, or a clock that was set back.
        if (filled > 0 && (packet.gameTime() < tick[last] || packet.gameTime() - tick[last] > 1200)) next = filled = 0;
        if (filled > 0 && packet.gameTime() == tick[last]) return;
        when[next] = at;
        tick[next] = packet.gameTime();
        next = (next + 1) % KEPT;
        filled = Math.min(KEPT, filled + 1);
    }

    @Override synchronized void look() {
        if (filled < 3) {
            text = "TPS –";
            return;
        }
        int first = Math.floorMod(next - filled, KEPT), last = Math.floorMod(next - 1, KEPT);
        double seconds = (when[last] - when[first]) / 1e9, silent = (System.nanoTime() - when[last]) / 1e9;
        // A server that hangs says nothing at all.
        if (silent > 2.5) seconds += silent - 1;
        double tps = Math.min(20, (tick[last] - tick[first]) / Math.max(0.05, seconds));
        text = String.format(Locale.ROOT, "TPS %.1f • %.0f ms", tps, 1000 / Math.max(0.1, tps));
        bar = (float) tps / 20;
        barColor = tps < 12 ? Theme.WARN : tps < 17 ? Theme.AMBER : 0;
    }
}

final class DistanceTracker extends Chip {
    private final Setting<Keybind> mark = key("mark-key", "Marks where you stand. Without it, the place is marked when you switch this on.");
    private final Setting<Boolean> apart = flag("each-way", "Add how far it is along each axis.", true);
    private Vec3 point;
    private Object world;
    private boolean held;

    DistanceTracker() { super("distance-tracker", 1, "Marks a place and says how far away it is, and which way back."); }

    @Override public void onActivate() { point = null; }

    @Override void look() {
        boolean down = mc.gui.screen() == null && mark.get().isSet() && mark.get().isPressed();
        if (point == null || world != mc.level || down && !held) {
            if (down) Toasts.push(name, "Place marked", Toasts.Kind.GOOD);
            point = mc.player.position();
            world = mc.level;
        }
        held = down;
        Vec3 here = mc.player.position();
        double dx = here.x - point.x, dy = here.y - point.y, dz = here.z - point.z, far = Math.sqrt(dx * dx + dy * dy + dz * dz);
        text = far < 1.5 ? "At the mark" : String.format(Locale.ROOT, "%.0f m %s %s", far, Readouts.arrow(mc.player, point), HudSet.wind(here, point.x, point.z));
        if (apart.get() && far >= 1.5) text += String.format(Locale.ROOT, " • Δ %+.0f %+.0f %+.0f", dx, dy, dz);
    }
}

/** The time of every frame. Nothing is made while it draws. */
final class FrameSparkline extends Sparkline {
    private long before, told;
    private float sum, worst;
    private int n;

    FrameSparkline() { super("frame-sparkline", "Frame", "A tiny graph of the time each frame takes.", 20, 0.32f, 0.02f); }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        long now = System.nanoTime();
        float ms = (now - before) / 1e6f;
        before = now;
        if (ms < 1000) {
            add(ms);
            sum += ms;
            worst = Math.max(worst, ms);
            n++;
        }
        if (HudOverlay.stamp() - told >= 10 && n > 0 || HudOverlay.stamp() < told) {
            told = HudOverlay.stamp();
            said = Math.round(1000 * n / Math.max(0.01f, sum)) + " fps • " + Math.round(worst) + " ms";
            sum = worst = n = 0;
        }
        super.draw(p, x, y, w, h);
    }

    @Override int color(float ms) { return ms > 50 ? Theme.WARN : ms > 25 ? Theme.AMBER : Theme.accent(); }
}

final class PingHistory extends Sparkline {
    private long told;

    PingHistory() { super("ping-history", "Ping", "A tiny graph of your ping over the last two minutes, with its spikes.", 60, 0.56f, 0.02f); }

    @Override float height(boolean preview) {
        long stamp = HudOverlay.stamp();
        if (mc.player != null && (stamp - told >= 40 || stamp < told)) {
            told = stamp;
            int ping = PlayerUtils.getPing(), most = ping;
            add(ping);
            for (int i = 0; i < filled; i++) most = Math.max(most, (int) values[i]);
            said = ping + " ms • max " + most;
        }
        return super.height(preview);
    }

    @Override int color(float ping) { return ping > 250 ? Theme.WARN : ping > 120 ? Theme.AMBER : Theme.accent(); }
}

/** Hunger, saturation and how close the next loss is. Servers do not send the last one, so there it is worked out from what you do. */
final class SaturationBar extends HudVisual {
    private final Setting<Boolean> tired = flag("exhaustion", "Show how close you are to losing the next point.", true);
    private final Setting<Boolean> numbers = flag("numbers", "Write the values, too.", true);
    private double guess;
    private int food = 20;
    private float full = 5, spent;
    private Vec3 before;
    private boolean ground = true;
    private String says = "20 • 5.0";

    SaturationBar() {
        super("saturation-bar", "Your hunger with the saturation and exhaustion that the game hides.");
        home(0.68f, 0.9f);
    }

    @Override public void onActivate() {
        guess = 0;
        before = null;
    }

    @EventHandler
    private void onAttack(AttackEntityEvent event) { guess += 0.1; }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null) return;
        FoodData data = mc.player.getFoodData();
        if (data.getFoodLevel() != food || Math.abs(data.getSaturationLevel() - full) > 0.001f) {
            // A point is lost at four: what is left over goes on counting.
            if (data.getFoodLevel() < food || data.getSaturationLevel() < full) guess = Math.max(0, guess - 4);
            food = data.getFoodLevel();
            full = data.getSaturationLevel();
            says = String.format(Locale.ROOT, "%d • %.1f", food, full);
        }
        Vec3 here = mc.player.position();
        if (before != null) {
            double way = Math.min(2, Math.hypot(here.x - before.x, here.z - before.z));
            if (mc.player.isSwimming() || mc.player.isUnderWater()) guess += 0.01 * way;
            else if (mc.player.isSprinting() && mc.player.onGround()) guess += 0.1 * way;
            if (ground && !mc.player.onGround() && here.y > before.y + 0.3) guess += mc.player.isSprinting() ? 0.2 : 0.05;
        }
        before = here;
        ground = mc.player.onGround();
        guess = Math.min(guess, 3.99);
        double now = guess;
        if (mc.getSingleplayerServer() != null) {
            ServerPlayer real = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
            if (real != null) now = ((dev.aqua.mixin.FoodDataAccessor) real.getFoodData()).aqua$exhaustion();
        }
        spent = (float) Math.clamp(now / 4, 0, 1);
    }

    @Override float width(Glass p, boolean preview) { return 122 + (numbers.get() ? p.textWidth(says, 12) + 8 : 0); }
    @Override float height(boolean preview) { return tired.get() ? 32 : 26; }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        panel(p, x, y, w, h, 11);
        float wide = 102, cy = y + (tired.get() ? 9 : 10);
        p.box(x + 10, cy, wide, 6, 3, Theme.alpha(Theme.text(), 0.12f), 0);
        p.box(x + 10, cy, Math.max(6, wide * food / 20), 6, 3, 0xB8E0A060, 0);
        if (full > 0) p.box(x + 10, cy, Math.max(4, wide * Math.min(1, full / 20)), 6, 3, 0xC8FFDF70, 0x90FFF3C0);
        if (tired.get()) Widgets.bar(p, x + 10, cy + 10, wide, 3, 1 - spent, 0xFF9FD8FF);
        if (numbers.get()) HudOverlay.text(p, says, x + 120, y + h / 2, 12, full <= 0 ? Theme.AMBER : Theme.text());
    }
}

/** The battery, from the library the game's window runs on. A computer without one costs a single look. */
final class BatteryStatus extends Chip {
    private static final int BATTERY = 1, NONE = 2, CHARGING = 3;
    private final Setting<Boolean> time = flag("time-left", "Add how long it lasts, if the system knows.", true);
    private final Setting<Integer> warn = count("warn-below", "Turns red below this many percent.", 20, 5, 60);
    private IntBuffer seconds, percent;
    private boolean missing;
    private int state;
    private float charge = 0.7f;

    BatteryStatus() { super("battery-status", 600, "How full the battery of your laptop is. Not shown on a computer without one."); }

    @Override public void onActivate() { missing = false; }

    @Override void look() {
        if (missing) return;
        try {
            if (seconds == null) {
                seconds = BufferUtils.createIntBuffer(1);
                percent = BufferUtils.createIntBuffer(1);
            }
            state = SDLPower.SDL_GetPowerInfo(seconds, percent);
        } catch (Throwable e) {
            // A library without that function.
            missing = true;
            return;
        }
        int left = percent.get(0);
        if (state <= 0 || state == NONE || left < 0) {
            missing = true;
            return;
        }
        charge = left / 100f;
        text = left + "%" + (state == CHARGING ? " • charging" : state == BATTERY && time.get() && seconds.get(0) > 0
            ? String.format(Locale.ROOT, " • %d:%02d h", seconds.get(0) / 3600, seconds.get(0) / 60 % 60) : "");
        tint = state == BATTERY && left <= warn.get() ? Theme.WARN : 0;
    }

    @Override boolean pictured() { return true; }

    @Override void picture(Glass p, float x, float cy) {
        p.box(x, cy - 4, 13, 8, 2.2f, 0, Theme.dim());
        p.box(x + 13.5f, cy - 1.6f, 1.4f, 3.2f, 0.6f, Theme.dim(), 0);
        p.box(x + 1.5f, cy - 2.5f, Math.max(1.5f, 10 * charge), 5, 1.2f, charge * 100 <= warn.get() ? Theme.WARN : state == CHARGING ? Theme.CHECK : Theme.accent(), 0);
    }
}
