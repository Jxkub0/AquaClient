/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.time.LocalTime;
import java.util.List;
import java.util.Locale;
import meteordevelopment.meteorclient.events.entity.player.AttackEntityEvent;
import meteordevelopment.meteorclient.events.meteor.MouseClickEvent;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.misc.input.KeyAction;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.meteorclient.utils.world.TickRate;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.phys.Vec3;

/** One value on a pill of glass. What it says is put together a few times a second, not every frame. */
abstract class Pill extends HudVisual {
    static final float H = 26;

    private final String label;
    private final int every;
    private final Setting<Boolean> named = flag("label", "Say what the value is.", true);
    private String said = "";
    private long at = -10_000;
    private boolean safe;
    /** Text color for the value, 0 for the usual. */
    int tint;

    /** every: how many ticks a value is good for. */
    Pill(String name, String label, int every, String description, float x, float y) {
        super(name, description);
        this.label = label;
        this.every = every;
        home(x, y);
    }

    /** For one that finds a place of its own: down the sides, clear of the crosshair and the hotbar. */
    Pill(String name, String label, int every, String description) {
        this(name, label, every, description, 0, 0);
        spot(this);
    }

    private static final float[] COLUMNS = {0.009f, 0.17f, 0.991f, 0.83f, 0.32f, 0.68f};
    private static int spots;

    static void spot(HudVisual visual) {
        // Six columns of ten, and then shorter ones below them.
        int more = spots - COLUMNS.length * 10;
        if (more < 0) visual.home(COLUMNS[spots / 10], 0.12f + spots % 10 * 0.05f);
        else if (more < 20) visual.home(COLUMNS[(more / 5 + 2) % 4], 0.62f + more % 5 * 0.045f);
        // And then between all of those.
        else visual.home(COLUMNS[(more - 20) / 10 % 6], 0.095f + (more - 20) % 10 * 0.05f);
        spots++;
    }

    /** What to show, or an empty text for nothing at all. */
    abstract String now();

    private String text() {
        long stamp = HudOverlay.stamp();
        if (stamp - at >= every || stamp < at || safe != Config.data.safeStream) {
            at = stamp;
            safe = Config.data.safeStream;
            tint = 0;
            said = mc.player == null || mc.level == null ? "–" : now();
        }
        return said;
    }

    @Override float width(Glass p, boolean preview) {
        return 26 + (names() ? p.textWidth(label, 13) + 7 : 0) + p.textWidth(text(), 13);
    }

    private boolean names() { return !label.isEmpty() && named.get(); }

    @Override float height(boolean preview) { return !preview && text().isEmpty() ? 0 : H; }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        panel(p, x, y, w, h, h / 2);
        float cx = x + 13;
        if (names()) {
            HudOverlay.text(p, label, cx, y + h / 2, 13, Theme.alpha(Theme.text(), 0.75f));
            cx += p.textWidth(label, 13) + 7;
        }
        HudOverlay.text(p, text(), cx, y + h / 2, 13, tint == 0 ? Theme.text() : tint);
    }

    /** All of them but those that keep count of something. Each needs a class of its own, as Meteor tells modules apart by it. */
    static List<HudVisual> all() {
        return List.of(
            new Pill("fps-display", "FPS", 5, "Your frames per second.", 0.009f, 0.62f) {
                @Override String now() { return String.valueOf(mc.getFps()); }
            },
            new Pill("ping-display", "Ping", 20, "How long the server takes to answer.", 0.009f, 0.67f) {
                @Override String now() {
                    int ping = PlayerUtils.getPing();
                    tint = ping > 250 ? Theme.WARN : ping > 120 ? Theme.AMBER : 0;
                    return ping + " ms";
                }
            },
            new Pill("tps-display", "TPS", 20, "How fast the server runs, 20 is full speed.", 0.009f, 0.72f) {
                @Override String now() {
                    float tps = TickRate.INSTANCE.getTickRate();
                    tint = tps < 12 ? Theme.WARN : tps < 17 ? Theme.AMBER : 0;
                    return String.format(Locale.ROOT, "%.1f", tps);
                }
            },
            new Pill("coords-display", "XYZ", 2, "Where you are.", 0.009f, 0.77f) {
                @Override String now() {
                    if (Config.data.safeStream) return "hidden";
                    BlockPos at = mc.player.blockPosition();
                    return at.getX() + " / " + at.getY() + " / " + at.getZ();
                }
            },
            new Pill("biome-display", "Biome", 20, "The biome you are in.", 0.009f, 0.82f) {
                @Override String now() {
                    return mc.level.getBiome(mc.player.blockPosition()).unwrapKey()
                        .map(key -> I18n.get("biome." + key.identifier().getNamespace() + "." + key.identifier().getPath())).orElse("Unknown");
                }
            },
            new Pill("speed-display", "Speed", 4, "How fast you move, in blocks per second.", 0.009f, 0.87f) {
                private final Setting<Boolean> flat = flag("horizontal-only", "Leave out falling and climbing.", true);
                private Vec3 before;
                private long then;

                @Override String now() {
                    Vec3 here = mc.player.position();
                    long stamp = HudOverlay.stamp(), passed = stamp - then;
                    double way = before == null || passed <= 0 || passed > 20 ? 0
                        : flat.get() ? Math.hypot(here.x - before.x, here.z - before.z) : here.distanceTo(before);
                    before = here;
                    then = stamp;
                    return String.format(Locale.ROOT, "%.2f b/s", passed <= 0 ? 0 : way * 20 / passed);
                }
            },
            new Pill("clock-display", "Time", 20, "The time where you are.", 0.17f, 0.62f) {
                private final Setting<Boolean> half = flag("12-hours", "With AM and PM.", false);

                @Override String now() {
                    LocalTime t = LocalTime.now();
                    return half.get() ? String.format(Locale.ROOT, "%d:%02d %s", (t.getHour() + 11) % 12 + 1, t.getMinute(), t.getHour() < 12 ? "AM" : "PM")
                        : String.format(Locale.ROOT, "%02d:%02d", t.getHour(), t.getMinute());
                }
            },
            new Pill("day-counter", "Day", 20, "The world's day and its time.", 0.17f, 0.67f) {
                @Override String now() {
                    long time = mc.level.getOverworldClockTime(), of = Math.floorMod(time, 24000L);
                    return time / 24000 + " • " + String.format(Locale.ROOT, "%02d:%02d", (of / 1000 + 6) % 24, of % 1000 * 60 / 1000);
                }
            },
            new Pill("playtime-display", "Played", 20, "How long you have been in this world or on this server.", 0.17f, 0.72f) {
                private Object world;
                private long since;

                @Override String now() {
                    if (world != mc.getConnection()) {
                        world = mc.getConnection();
                        since = System.nanoTime();
                    }
                    long s = (System.nanoTime() - since) / 1_000_000_000L;
                    return s < 3600 ? String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60) : String.format(Locale.ROOT, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60);
                }
            },
            new Pill("memory-display", "Memory", 20, "How much of its memory the game uses.", 0.17f, 0.77f) {
                @Override String now() {
                    Runtime r = Runtime.getRuntime();
                    long used = r.totalMemory() - r.freeMemory(), share = used * 100 / r.maxMemory();
                    tint = share > 90 ? Theme.WARN : share > 75 ? Theme.AMBER : 0;
                    return share + "% • " + (used >> 20) + " MB";
                }
            },
            new Pill("server-display", "Server", 40, "The address you play on.", 0.17f, 0.82f) {
                @Override String now() {
                    if (Config.data.safeStream) return "hidden";
                    return mc.isLocalServer() ? "Singleplayer" : mc.getCurrentServer() == null ? "Unknown" : mc.getCurrentServer().ip;
                }
            },
            new Pill("light-level", "Light", 5, "The light where you stand, and whether monsters can spawn there.", 0.17f, 0.87f) {
                @Override String now() {
                    BlockPos at = mc.player.blockPosition();
                    int block = mc.level.getBrightness(LightLayer.BLOCK, at), sky = mc.level.getBrightness(LightLayer.SKY, at);
                    tint = block == 0 ? Theme.AMBER : 0;
                    return block + " block • " + sky + " sky";
                }
            },
            new Pill("height-limit", "Height", 5, "How far it is to the highest block you can place.", 0.17f, 0.92f) {
                private final Setting<Integer> near = count("warn-within", "Turns amber this many blocks below the limit.", 16, 1, 64);

                @Override String now() {
                    int y = mc.player.blockPosition().getY(), top = mc.level.getMaxY(), left = top - y;
                    tint = left < 0 ? Theme.WARN : left <= near.get() ? Theme.AMBER : 0;
                    return (Config.data.safeStream ? "" : y + " / " + top + " • ") + Math.max(0, left) + " left";
                }
            });
    }
}

/** Counts your clicks, by the second. */
final class ClickRate extends Pill {
    private final Setting<Boolean> both = flag("right-button", "Count the right mouse button, too.", true);
    /** When the last clicks were, round and round. */
    private final long[][] clicks = new long[2][64];
    private final int[] next = new int[2];

    ClickRate() { super("cps-counter", "CPS", 1, "Your clicks per second.", 0.33f, 0.92f); }

    @EventHandler
    private void onClick(MouseClickEvent event) {
        if (event.action != KeyAction.Press || mc.gui.screen() != null) return;
        int which = event.button() == mc.options.keyAttack.getDefaultKey().getValue() ? 0 : event.button() == mc.options.keyUse.getDefaultKey().getValue() ? 1 : -1;
        if (which >= 0) clicks[which][next[which]++ & 63] = System.nanoTime();
    }

    private int rate(int which) {
        long now = System.nanoTime();
        int n = 0;
        for (long at : clicks[which]) if (at != 0 && now - at < 1_000_000_000L) n++;
        return n;
    }

    @Override String now() { return both.get() ? rate(0) + " | " + rate(1) : String.valueOf(rate(0)); }
}

final class ReachPill extends Pill {
    private final Setting<Integer> hold = count("hold", "How many seconds a hit stays on show.", 4, 1, 20);
    private double last;
    private long at;

    ReachPill() { super("reach-display", "Reach", 1, "How far away your last hit was.", 0.33f, 0.87f); }

    @EventHandler
    private void onHit(AttackEntityEvent event) {
        if (mc.player == null) return;
        Vec3 eye = mc.player.getEyePosition();
        var box = event.entity.getBoundingBox();
        last = Math.sqrt(box.distanceToSqr(eye));
        at = HudOverlay.stamp();
    }

    @Override String now() {
        return at == 0 || HudOverlay.stamp() - at > hold.get() * 20L ? "–" : String.format(Locale.ROOT, "%.2f blocks", last);
    }
}

final class ComboPill extends Pill {
    private final Setting<Boolean> hide = flag("hide-without-combo", "Only show it from the second hit on.", false);
    private int hits, hurt;
    private long at;

    ComboPill() { super("combo-counter", "Combo", 1, "Hits you landed in a row without being hit.", 0.33f, 0.82f); }

    @EventHandler
    private void onHit(AttackEntityEvent event) {
        // While it still blinks from the last hit, another one does nothing.
        if (event.entity instanceof LivingEntity target && target.isAlive() && target.hurtTime <= 1) {
            hits++;
            at = HudOverlay.stamp();
        }
    }

    @Override String now() {
        int now = mc.player.hurtTime;
        if (now > hurt || HudOverlay.stamp() - at > 60) hits = 0;
        hurt = now;
        tint = hits >= 3 ? Theme.accent() : 0;
        return hide.get() && hits < 2 ? "" : hits + (hits == 1 ? " hit" : " hits");
    }
}

/** How many more of what you hold you carry, and your arrows. */
final class ItemCounter extends HudVisual {
    private final Setting<Boolean> ammo = flag("arrows-for-bows", "Count arrows while you hold a bow or crossbow.", true);
    private final Setting<Integer> low = count("warn-below", "Turns amber below this many.", 16, 0, 256);
    private ItemStack shown = ItemStack.EMPTY;
    private String said = "";
    private int count;
    private long at = -1;

    ItemCounter() {
        super("item-counter", "Counts what you hold in all of your inventory.");
        home(0.62f, 0.986f);
    }

    private void look() {
        if (at == HudOverlay.stamp()) return;
        at = HudOverlay.stamp();
        ItemStack held = mc.player == null ? ItemStack.EMPTY : mc.player.getMainHandItem(), arrow = held.isEmpty() ? held : mc.player.getProjectile(held);
        shown = ammo.get() && !arrow.isEmpty() ? arrow : held;
        int n = 0;
        if (!shown.isEmpty()) {
            var inventory = mc.player.getInventory();
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                ItemStack s = inventory.getItem(i);
                if (s.is(shown.getItem())) n += s.getCount();
            }
        }
        if (n != count || said.isEmpty()) said = String.valueOf(count = n);
    }

    private boolean stacks() { return !shown.isEmpty() && shown.isStackable(); }

    @Override float width(Glass p, boolean preview) {
        look();
        return 44 + p.textWidth(said, 14);
    }

    @Override float height(boolean preview) {
        look();
        return preview || stacks() ? Pill.H : 0;
    }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        panel(p, x, y, w, h, h / 2);
        if (!shown.isEmpty()) item(p, shown, x + 10, y + 5, 16, false);
        HudOverlay.text(p, said, x + 32, y + h / 2, 14, stacks() && count < low.get() ? Theme.AMBER : Theme.text());
    }
}
