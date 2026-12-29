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
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** A visual that is a HUD widget: HudOverlay places and draws it, the HUD editor moves it. */
abstract class HudVisual extends Visual {
    final Setting<Double> scale = number("scale", "Size of the widget.", 1, 0.5, 2);
    final Setting<Double> opacity = number("opacity", "How solid the glass and text are.", 1, 0.1, 1);

    HudVisual(String name, String description) {
        super(Visuals.Group.HUD, name, description);
        ((dev.aqua.mixin.ModuleTitle) this).aqua$setTitle(title.replace("Fps", "FPS").replace("Cps", "CPS").replace("Tps", "TPS").replace("Dps", "DPS").replace("Hud", "HUD").replace(" Display", ""));
    }

    /** Where it is until somebody moves it, see Config.Hud.widgets. */
    private float homeX = 0.5f, homeY = 0.5f;

    void home(float x, float y) {
        homeX = x;
        homeY = y;
    }

    /** Where a part of ours would be. */
    void home(HudVisual part) { home(part.homeX, part.homeY); }

    /** Whether there is anything of it on the HUD while it is on, see Merged. */
    boolean shows() { return true; }

    /** Makes it so. */
    void appear() {}

    /** Its place, for those that HudOverlay.Widget does not name one by one. */
    Config.HudWidget place() {
        Config.HudWidget place = Config.data.hud.widgets.get(name);
        if (place == null) Config.data.hud.widgets.put(name, place = new Config.HudWidget(homeX, homeY));
        return place;
    }

    @Override boolean common() { return true; }

    /** The size at scale 1, in menu units. preview: the editor needs something to show. */
    abstract float width(Glass p, boolean preview);
    abstract float height(boolean preview);

    /** Draws with the top left corner at x, y. */
    abstract void draw(Glass p, float x, float y, float w, float h);

    static void panel(Glass p, float x, float y, float w, float h, float r) {
        p.g.nextStratum();
        p.orb(x + 20, y + h / 2, Math.min(40, h), Theme.orbA());
        p.orb(x + w - 20, y + h / 2, Math.min(40, h), Theme.orbB());
        p.glow(x, y, w, h, r, Theme.accent(), 2);
        p.box(x, y, w, h, r, Theme.frost(), Theme.edge());
    }

    static void item(Glass p, ItemStack stack, float x, float y, float size, boolean count) {
        p.g.pose().pushMatrix();
        p.g.pose().translate(x, y);
        p.g.pose().scale(size / 16, size / 16);
        p.g.item(stack, 0, 0);
        if (count) p.g.itemDecorations(net.minecraft.client.Minecraft.getInstance().font, stack, 0, 0);
        p.g.pose().popMatrix();
    }
}

final class Keystrokes extends HudVisual {
    private static final float KEY = 32, GAP = 4, FULL = 3 * KEY + 2 * GAP;

    private final Setting<Boolean> mouse = flag("mouse-buttons", "Show the attack and use buttons with clicks per second.", true);
    private final Setting<Boolean> jump = flag("jump-key", "Show the jump key.", true);
    /** How lit each key is, 0..1. */
    private final float[] lit = new float[7];
    private final List<Long> left = new ArrayList<>(), right = new ArrayList<>();
    private boolean leftDown, rightDown;
    private long last = System.nanoTime();

    Keystrokes() { super("keystrokes", "Shows the movement keys and mouse buttons you press."); }

    @Override float width(Glass p, boolean preview) { return FULL; }

    @Override float height(boolean preview) {
        return 2 * KEY + GAP + (mouse.get() ? KEY + GAP : 0) + (jump.get() ? 20 + GAP : 0);
    }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        long now = System.nanoTime();
        float ms = Math.min(100, (now - last) / 1e6f);
        last = now;
        p.g.nextStratum();
        p.orb(x + 20, y + h / 2, 40, Theme.orbA());
        p.orb(x + w - 20, y + h / 2, 40, Theme.orbB());
        key(p, 0, mc.options.keyUp, x + KEY + GAP, y, KEY, KEY, ms);
        y += KEY + GAP;
        key(p, 1, mc.options.keyLeft, x, y, KEY, KEY, ms);
        key(p, 2, mc.options.keyDown, x + KEY + GAP, y, KEY, KEY, ms);
        key(p, 3, mc.options.keyRight, x + 2 * (KEY + GAP), y, KEY, KEY, ms);
        y += KEY + GAP;
        if (mouse.get()) {
            float half = (FULL - GAP) / 2;
            boolean l = mc.options.keyAttack.isDown(), r = mc.options.keyUse.isDown();
            button(p, 4, "LMB", l, rate(left, l && !leftDown, now), x, y, half, ms);
            button(p, 5, "RMB", r, rate(right, r && !rightDown, now), x + half + GAP, y, half, ms);
            leftDown = l;
            rightDown = r;
            y += KEY + GAP;
        }
        if (!jump.get()) return;
        glass(p, 6, mc.options.keyJump.isDown(), x, y, FULL, 20, ms);
        p.box(x + FULL / 2 - 16, y + 9, 32, 2, 1, Theme.text(), 0);
    }

    /** Clicks within the last second. */
    private static int rate(List<Long> clicks, boolean pressed, long now) {
        if (pressed) clicks.add(now);
        while (!clicks.isEmpty() && now - clicks.getFirst() > 1_000_000_000L) clicks.removeFirst();
        return clicks.size();
    }

    private void glass(Glass p, int i, boolean down, float x, float y, float w, float h, float ms) {
        lit[i] = Glass.ease(lit[i], down ? 1 : 0, ms * 2);
        if (lit[i] > 0) p.glow(x, y, w, h, 8, Theme.alpha(Theme.accent(), lit[i]), 2);
        p.box(x, y, w, h, 8, Theme.blend(Theme.frost(), Theme.alpha(Theme.accent(), 0.45f), lit[i]),
            Theme.blend(Theme.edge(), Theme.specular(), lit[i]));
    }

    private void key(Glass p, int i, KeyMapping key, float x, float y, float w, float h, float ms) {
        glass(p, i, key.isDown(), x, y, w, h, ms);
        p.fitted(key.getTranslatedKeyMessage().getString().toUpperCase(java.util.Locale.ROOT), x + w / 2, y + h / 2, 14, Theme.text(), w - 6);
    }

    private void button(Glass p, int i, String name, boolean down, int cps, float x, float y, float w, float ms) {
        glass(p, i, down, x, y, w, KEY, ms);
        p.fitted(name, x + w / 2, y + 12, 12, Theme.text(), w - 6);
        p.fitted(cps + " CPS", x + w / 2, y + 23, 9, Theme.dim(), w - 6);
    }
}

final class InventoryView extends HudVisual {
    private static final float SLOT = 22, PAD = 8;

    private final Setting<Boolean> slots = flag("slots", "Draw a small pane behind every slot.", true);
    private final Setting<Boolean> hideEmpty = flag("hide-when-empty", "Only show it while you carry something.", false);

    InventoryView() { super("inventory-view", "Shows the three rows of your inventory."); }

    private boolean empty() {
        for (int i = Inventory.getSelectionSize(); i < Inventory.INVENTORY_SIZE; i++)
            if (mc.player != null && !mc.player.getInventory().getItem(i).isEmpty()) return false;
        return true;
    }

    @Override float width(Glass p, boolean preview) { return 9 * SLOT + 2 * PAD; }

    @Override float height(boolean preview) { return !preview && hideEmpty.get() && empty() ? 0 : 3 * SLOT + 2 * PAD; }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        panel(p, x, y, w, h, 12);
        for (int i = 0; i < 27; i++) {
            float sx = x + PAD + i % 9 * SLOT, sy = y + PAD + i / 9 * SLOT;
            if (slots.get()) p.box(sx + 1, sy + 1, SLOT - 2, SLOT - 2, 4, Theme.pill(), 0);
            ItemStack stack = mc.player == null ? ItemStack.EMPTY : mc.player.getInventory().getItem(Inventory.getSelectionSize() + i);
            if (!stack.isEmpty()) item(p, stack, sx + 2, sy + 2, SLOT - 4, true);
        }
    }
}

final class TotemCounter extends HudVisual {
    private static final float H = 28;

    private final Setting<Boolean> warn = flag("warn", "Turn red when you are down to the last one.", true);
    private final Setting<Boolean> hideZero = flag("hide-without-totems", "Hide it while you have none.", false);

    TotemCounter() { super("totem-counter", "Counts the totems of undying you carry."); }

    private ItemStack totem;

    private int count() {
        if (mc.player == null) return 0;
        int n = 0;
        Inventory inventory = mc.player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++)
            if (inventory.getItem(i).is(Items.TOTEM_OF_UNDYING)) n += inventory.getItem(i).getCount();
        return n;
    }

    @Override float width(Glass p, boolean preview) { return 50 + p.textWidth(String.valueOf(count()), 15); }

    @Override float height(boolean preview) { return !preview && hideZero.get() && count() == 0 ? 0 : H; }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        int n = count();
        panel(p, x, y, w, h, h / 2);
        if (totem == null) totem = new ItemStack(Items.TOTEM_OF_UNDYING);
        item(p, totem, x + 12, y + 5, 18, false);
        HudOverlay.text(p, String.valueOf(n), x + 37, y + h / 2, 15, warn.get() && n <= 1 ? Theme.WARN : Theme.text());
    }
}

/** One of the styles of Direction. */
final class Heading extends HudVisual {
    private static final float H = 28;
    private static final String[] POINTS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};

    private final Setting<Boolean> angles = flag("angles", "Show yaw and pitch in degrees.", true);
    private final Setting<Boolean> axis = flag("axis", "Show which coordinate grows ahead of you.", true);

    Heading() { super("direction", "Shows where you are looking."); }

    /** The last text and what it was made of: it is asked for twice a frame and changes far less often. */
    private String said = "";
    private int saidFor = Integer.MIN_VALUE;

    private String text() {
        boolean known = mc.player != null;
        int made = !known ? -1 : Math.round(net.minecraft.util.Mth.wrapDegrees(mc.gameRenderer.mainCamera().yRot()) * 10) * 2003
            + Math.round(mc.gameRenderer.mainCamera().xRot() * 10) * 4 + (axis.get() ? 1 : 0) + (angles.get() ? 2 : 0);
        if (made != saidFor) {
            saidFor = made;
            said = compose();
        }
        return said;
    }

    private String compose() {
        float yaw = 0, pitch = 0;
        String ahead = "+Z";
        if (mc.player != null) {
            yaw = net.minecraft.util.Mth.wrapDegrees(mc.gameRenderer.mainCamera().yRot());
            pitch = mc.gameRenderer.mainCamera().xRot();
            var facing = net.minecraft.core.Direction.fromYRot(yaw);
            ahead = (facing.getAxisDirection().getStep() > 0 ? "+" : "-") + (facing.getAxis() == Axis.X ? "X" : "Z");
        }
        String out = POINTS[Math.floorMod(Math.round(yaw / 45), 8)];
        if (axis.get()) out += "  •  " + ahead;
        if (angles.get()) out += String.format(java.util.Locale.ROOT, "  •  %.1f° / %.1f°", yaw, pitch);
        return out;
    }

    @Override float width(Glass p, boolean preview) { return p.textWidth(text(), 14) + 28; }

    @Override float height(boolean preview) { return H; }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        panel(p, x, y, w, h, h / 2);
        HudOverlay.text(p, text(), x + 14, y + h / 2, 14, Theme.text());
    }
}

final class Hotkeys extends HudVisual {
    private static final float ROW = 20, HEAD = 26;
    private static final int MOST = 14;

    private record Bind(String title, String key, boolean on) {}

    private final Setting<Boolean> activeOnly = flag("only-active", "Leave out modules that are off.", false);

    Hotkeys() { super("hotkeys", "Lists the modules that have a keybind."); }

    private List<Bind> known = List.of();
    private long knownAt = -1;

    private List<Bind> binds() {
        if (knownAt == HudOverlay.stamp()) return known;
        knownAt = HudOverlay.stamp();
        return known = collect();
    }

    private List<Bind> collect() {
        List<Bind> out = new ArrayList<>();
        for (Module m : Modules.get().getAll())
            if (m.keybind.isSet() && (m.isActive() || !activeOnly.get())) out.add(new Bind(m.title, m.keybind.toString(), m.isActive()));
        out.sort(java.util.Comparator.comparing(Bind::title));
        return out.size() > MOST ? out.subList(0, MOST) : out;
    }

    @Override float width(Glass p, boolean preview) {
        float w = 130;
        for (Bind b : binds()) w = Math.max(w, p.textWidth(b.title, 13) + p.textWidth(b.key, 12) + 48);
        return w;
    }

    @Override float height(boolean preview) {
        int n = binds().size();
        return n == 0 && !preview ? 0 : HEAD + Math.max(1, n) * ROW + 6;
    }

    @Override void draw(Glass p, float x, float y, float w, float h) {
        panel(p, x, y, w, h, 12);
        HudOverlay.text(p, MenuText.HUD_HOTKEYS.show(), x + 12, y + 14, 14, Theme.text());
        p.box(x + 1, y + HEAD - 1, w - 2, 1, 0, Theme.edge(), 0);
        List<Bind> binds = binds();
        if (binds.isEmpty()) HudOverlay.text(p, "No keybinds yet", x + 12, y + HEAD + ROW / 2 + 2, 13, Theme.dim());
        float cy = y + HEAD + ROW / 2 + 2;
        for (Bind b : binds) {
            HudOverlay.text(p, b.title, x + 12, cy, 13, b.on ? Theme.text() : Theme.dim());
            HudOverlay.text(p, b.key, x + w - 12 - p.textWidth(b.key, 12), cy, 12, b.on ? Theme.accent() : Theme.dim());
            cy += ROW;
        }
    }
}
