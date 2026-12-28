/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.mojang.blaze3d.platform.NativeImage;
import dev.aqua.n55.WorldProjection;
import java.io.IOException;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import meteordevelopment.meteorclient.events.entity.player.AttackEntityEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector4f;

/** The rest of what came with 1.2.4. What mixins ask answers with a glance at a field while it is off. */
public final class MoreMods {
    static SoundFilter sounds;
    static ParticleAmount particles;
    static ScrollTooltips tooltips;

    private MoreMods() {}

    static List<Visual> all() {
        return List.of(new BreakReminder(), new HitBoxes(), new TntTimer(), new KillSound(), new Heartbeat(), new GlintColor(), new AmmoAlert(), new WrongTool(), new DarkAlert(),
            new SoundFilter(), new ParticleAmount(), new ItemLabels(), new ScrollTooltips(), new BookLabels(), new SlotDurability(), new PotionSlots(), new ItemTotals(),
            new PhotoGrid(), new RainLens(), new FrostEdge(), new LensFlare(), new Embers(), new RainRipples());
    }

    public static boolean mutes(Identifier sound) { return sounds != null && !Panic.hidden() && sounds.mutes(sound); }

    public static boolean leavesOut() { return particles != null && !Panic.hidden() && Math.random() * 100 >= particles.percent.get(); }

    /** Where the top of a tooltip goes that would be at y. */
    public static int tooltip(int y, int high, int window) { return tooltips == null || Panic.hidden() ? y : tooltips.place(y, high, window); }

    /** True if turning the wheel moved a tooltip. */
    public static boolean scroll(double by) { return tooltips != null && !Panic.hidden() && tooltips.scroll(by); }
}

// ---- telling ----
final class BreakReminder extends Alert {
    private final Setting<Integer> minutes = count("minutes", "How long you play between two breaks.", 45, 5, 240);
    private long since;

    BreakReminder() { super("break-reminder", "Reminds you to rest your eyes after a while."); }

    @Override public void onActivate() {
        super.onActivate();
        since = System.nanoTime();
    }

    @Override String now() {
        if (System.nanoTime() - since < minutes.get() * 60_000_000_000L) return null;
        since = System.nanoTime();
        return "Time for a short break";
    }
}

final class AmmoAlert extends Alert {
    private final Setting<Integer> below = count("below", "From how many arrows down.", 8, 1, 64);

    AmmoAlert() { super("ammo-alert", "Tells you when the arrows for the bow in your hand run low."); }

    @Override String now() {
        ItemStack held = mc.player.getMainHandItem();
        if (!(held.getItem() instanceof ProjectileWeaponItem) || mc.player.hasInfiniteMaterials()) return null;
        ItemStack arrow = mc.player.getProjectile(held);
        if (arrow.isEmpty()) return "Out of arrows";
        int n = 0;
        for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
            ItemStack s = mc.player.getInventory().getItem(i);
            if (s.is(arrow.getItem())) n += s.getCount();
        }
        return n < below.get() ? "Few arrows left" : null;
    }
}

final class WrongTool extends Alert {
    WrongTool() { super("wrong-tool-alert", "Tells you when a block would drop nothing with the tool you hold.", 2); }

    @Override String now() {
        if (mc.gameMode == null || !mc.gameMode.isDestroying() || mc.player.hasInfiniteMaterials() || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return null;
        BlockState state = mc.level.getBlockState(hit.getBlockPos());
        return state.requiresCorrectToolForDrops() && !mc.player.getMainHandItem().isCorrectToolForDrops(state) ? "Wrong tool, it drops nothing" : null;
    }
}

final class DarkAlert extends Alert {
    DarkAlert() { super("dark-alert", "Tells you when it is dark enough for monsters where you stand."); }

    @Override String now() {
        BlockPos at = mc.player.blockPosition();
        if (!mc.player.onGround() || mc.level.getBrightness(LightLayer.BLOCK, at) > 0) return null;
        long of = Math.floorMod(mc.level.getOverworldClockTime(), 24000L);
        return mc.level.getBrightness(LightLayer.SKY, at) - (of > 13000 && of < 23000 ? 11 : 0) <= 4 ? "Monsters can appear here" : null;
    }
}

final class KillSound extends Tweak {
    enum Sound { Firework, Bell, Level, Totem, Anvil }

    private final Setting<Sound> sound = choice("sound", "What you hear.", Sound.Firework);
    private final Setting<Double> volume = number("volume", "How loud it is.", 0.6, 0.05, 1);
    private final Setting<Double> pitch = number("pitch", "How high it is.", 1, 0.5, 2);
    private final Fight fight = new Fight();

    KillSound() { super(Visuals.Group.WORLD, "kill-sound", "A sound of your choice when somebody you hit dies. Only you hear it."); }

    @Override public void onDeactivate() { fight.clear(); }

    @EventHandler
    private void onHit(AttackEntityEvent event) { fight.hit(event.entity); }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (fight.died() == 0 || hidden()) return;
        var what = switch (sound.get()) {
            case Firework -> SoundEvents.FIREWORK_ROCKET_BLAST;
            case Bell -> SoundEvents.NOTE_BLOCK_BELL.value();
            case Level -> SoundEvents.PLAYER_LEVELUP;
            case Totem -> SoundEvents.TOTEM_USE;
            case Anvil -> SoundEvents.ANVIL_LAND;
        };
        mc.getSoundManager().play(SimpleSoundInstance.forUI(what, pitch.get().floatValue(), volume.get().floatValue()));
    }
}

/** A heartbeat that gets faster, with a soft red breath at the edges. */
final class Heartbeat extends ScreenMod {
    private final Setting<Double> below = number("below-hearts", "From how many hearts down.", 4, 0.5, 10);
    private final Setting<Double> volume = number("volume", "How loud it is.", 0.7, 0, 1);
    private final Setting<Boolean> pulse = flag("pulse", "The edges of the screen glow with every beat.", true);
    private int wait;
    private long beat;

    Heartbeat() { super(Visuals.Group.WORLD, "heartbeat", "You hear your heart when your health is low."); }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || hidden() || mc.player.isDeadOrDying() || mc.player.getHealth() > below.get() * 2 || --wait > 0) return;
        wait = 14 + Math.round(mc.player.getHealth() * 2);
        beat = System.nanoTime();
        if (volume.get() > 0) mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.WARDEN_HEARTBEAT, 1.1f, volume.get().floatValue()));
    }

    @Override void paint(Glass p, float w, float h) {
        float t = (System.nanoTime() - beat) / 6e8f;
        if (pulse.get() && t < 1) p.vignette(w, h, Math.min(w, h) * 0.22f, Theme.alpha(0xFFE0405A, (1 - t) * 0.35f));
    }
}

// ---- in the world ----
final class HitBoxes extends Tweak {
    private final Setting<SettingColor> color = color("color", "Color of the boxes.", CYAN);
    private final Setting<Boolean> players = flag("players", "Around players.", true);
    private final Setting<Boolean> creatures = flag("creatures", "Around animals and monsters.", true);
    private final Setting<Boolean> things = flag("things", "Around items, arrows and the like.", false);
    private final Setting<Boolean> view = flag("view-line", "A line where they look.", true);
    private final Setting<Integer> far = count("range", "How far around you, in blocks.", 24, 4, 64);

    HitBoxes() { super(Visuals.Group.WORLD, "hitbox-outlines", "The box of everything you can hit. Never seen through walls."); }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.player == null || mc.level == null || hidden()) return;
        double reach = far.get() * (double) far.get();
        Color c = color.get();
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e == mc.player || e.isInvisible() || e.distanceToSqr(mc.player) > reach || !(e instanceof Player ? players : e instanceof LivingEntity ? creatures : things).get()) continue;
            Vec3 at = e.getPosition(event.tickDelta);
            double w = e.getBbWidth() / 2, h = e.getBbHeight();
            event.depthRenderer.boxLines(at.x - w, at.y, at.z - w, at.x + w, at.y + h, at.z + w, c, 0);
            if (!view.get() || !(e instanceof LivingEntity)) continue;
            Vec3 look = e.getViewVector(event.tickDelta);
            double eye = at.y + e.getEyeHeight();
            event.depthRenderer.line(at.x, eye, at.z, at.x + look.x * 1.5, eye + look.y * 1.5, at.z + look.z * 1.5, VIOLET);
        }
    }
}

/** Writes over things in the world. What it says is put together a few times a second. */
abstract class Labels extends ScreenMod {
    record Label(Entity on, String text, int color) {}

    private final Setting<Integer> far = count("range", "How far around you, in blocks.", 16, 4, 48);
    private final Setting<Double> size = number("size", "How large the words are.", 1, 0.5, 2);
    private final Vector4f clip = new Vector4f();
    private final int every;
    private List<Label> labels = List.of();

    Labels(String name, String description, int every) {
        super(Visuals.Group.WORLD, name, description);
        this.every = every;
    }

    /** What to write on it, or null. */
    abstract Label label(Entity e);

    @Override public void onDeactivate() {
        super.onDeactivate();
        labels = List.of();
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (HudOverlay.stamp() % every != 0) return;
        List<Label> found = null;
        if (mc.level != null && mc.player != null) {
            double reach = far.get() * (double) far.get();
            for (Entity e : mc.level.entitiesForRendering()) {
                if (e.distanceToSqr(mc.player) > reach) continue;
                Label label = label(e);
                // Never through walls.
                if (label == null || !mc.player.hasLineOfSight(e)) continue;
                if (found == null) found = new ArrayList<>();
                found.add(label);
                if (found.size() >= 60) break;
            }
        }
        labels = found == null ? List.of() : found;
    }

    @Override void paint(Glass p, float w, float h) {
        if (labels.isEmpty()) return;
        float delta = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        WorldProjection.capture(mc.gameRenderer.gameRenderState().levelRenderState.cameraRenderState);
        for (Label label : labels) {
            if (label.on.isRemoved()) continue;
            Vec3 at = label.on.getPosition(delta);
            WorldProjection.toClip(at.x, at.y + label.on.getBbHeight() + 0.45, at.z, clip);
            if (clip.w < 0.1f) continue;
            float x = (clip.x / clip.w + 1) / 2 * w, y = (1 - clip.y / clip.w) / 2 * h, px = Math.clamp(80 / clip.w, 8, 18) * size.get().floatValue(), wide = p.textWidth(label.text, px) + px;
            p.box(x - wide / 2, y - px * 0.8f, wide, px * 1.6f, px * 0.8f, Theme.frost(), Theme.edge());
            HudOverlay.text(p, label.text, x - wide / 2 + px / 2, y, px, label.color == 0 ? Theme.text() : label.color);
        }
    }
}

final class TntTimer extends Labels {
    TntTimer() {
        super("tnt-timer", "The seconds until lit TNT goes off, written over it.", 2);
        ((dev.aqua.mixin.ModuleTitle) (Object) this).aqua$setTitle("TNT Timer");
    }

    @Override Label label(Entity e) {
        if (!(e instanceof PrimedTnt tnt)) return null;
        int left = tnt.getFuse();
        return new Label(e, Readouts.say("%.1f", left / 20f), left < 20 ? Theme.WARN : left < 40 ? Theme.AMBER : 0);
    }
}

final class ItemLabels extends Labels {
    private final Setting<Boolean> rare = flag("rare-only", "Only over what is rare or enchanted.", false);

    ItemLabels() { super("item-labels", "Name and number over things that lie on the ground.", 5); }

    @Override Label label(Entity e) {
        if (!(e instanceof ItemEntity item) || item.getItem().isEmpty()) return null;
        ItemStack stack = item.getItem();
        int tint = switch (stack.getRarity()) {
            case COMMON -> 0;
            case UNCOMMON -> 0xFFFFE066;
            case RARE -> 0xFF5FE3F5;
            case EPIC -> 0xFFD98CFF;
        };
        if (tint == 0 && rare.get()) return null;
        String name = stack.getHoverName().getString();
        return new Label(e, stack.getCount() > 1 ? name + " ×" + stack.getCount() : name, tint);
    }
}

/** The light that runs over enchanted things, in a color of your own. */
final class GlintColor extends Tweak {
    private static final Identifier[] PICTURES = {Identifier.withDefaultNamespace("textures/misc/enchanted_glint_item.png"), Identifier.withDefaultNamespace("textures/misc/enchanted_glint_armor.png")};
    private final Setting<SettingColor> color = color("color", "Color of the light.", CYAN);
    private final Setting<Double> strength = number("strength", "How bright it is.", 1, 0, 2);
    private int painted;

    /** Read like the game's own, then colored, so that resource packs still count. */
    private static final class Tinted extends SimpleTexture {
        private final int color;
        private final float strength;

        Tinted(Identifier id, int color, float strength) {
            super(id);
            this.color = color;
            this.strength = strength;
        }

        @Override public TextureContents loadContents(ResourceManager resources) throws IOException {
            TextureContents read = super.loadContents(resources);
            NativeImage image = read.image();
            for (int y = 0; y < image.getHeight(); y++)
                for (int x = 0; x < image.getWidth(); x++) {
                    int c = image.getPixel(x, y);
                    float light = Math.max(c >> 16 & 0xFF, Math.max(c >> 8 & 0xFF, c & 0xFF)) / 255f * strength;
                    image.setPixel(x, y, c & 0xFF000000 | part(16, light) << 16 | part(8, light) << 8 | part(0, light));
                }
            return read;
        }

        private int part(int shift, float light) { return Math.min(255, Math.round((color >> shift & 0xFF) * light)); }
    }

    GlintColor() { super(Visuals.Group.WORLD, "glint-color", "The shimmer of enchanted things in a color of your choice."); }

    @Override public void onActivate() { painted = 0; }
    @Override public void onDeactivate() { paint(false); }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        int wanted = hidden() ? 0 : (color.get().getPacked() | 0xFF000000) * 31 + (int) (strength.get() * 100) | 1;
        if (wanted == painted) return;
        painted = wanted;
        paint(wanted != 0);
    }

    private void paint(boolean ours) {
        if (mc.getTextureManager() == null) return;
        for (Identifier id : PICTURES) mc.getTextureManager().registerAndLoad(id, ours ? new Tinted(id, color.get().getPacked(), strength.get().floatValue()) : new SimpleTexture(id));
    }
}

final class SoundFilter extends Tweak {
    private final Setting<String> names = text("sounds", "Parts of the names of sounds, with commas between them.", "block.portal.ambient, weather.rain");
    private String known;
    private String[] parts = {};

    SoundFilter() { super(Visuals.Group.WORLD, "sound-filter", "Leaves out the sounds you name, such as portals, rain or cows."); }

    @Override public void onActivate() { MoreMods.sounds = this; }
    @Override public void onDeactivate() { MoreMods.sounds = null; }

    boolean mutes(Identifier sound) {
        String now = names.get();
        if (!now.equals(known)) {
            known = now;
            parts = java.util.Arrays.stream(now.toLowerCase(Locale.ROOT).split(",")).map(String::strip).filter(s -> !s.isEmpty()).toArray(String[]::new);
        }
        for (String part : parts) if (sound.getPath().contains(part)) return true;
        return false;
    }
}

final class ParticleAmount extends Tweak {
    final Setting<Integer> percent = count("percent", "How many of all particles are left.", 40, 0, 100);

    ParticleAmount() { super(Visuals.Group.WORLD, "particle-amount", "Fewer particles, to the percent. Helps slow computers in large fights."); }

    @Override public void onActivate() { MoreMods.particles = this; }
    @Override public void onDeactivate() { MoreMods.particles = null; }
}

// ---- inventory ----
final class ScrollTooltips extends Tweak {
    private int moved, high, room;
    private long seen;

    ScrollTooltips() { super(Visuals.Group.INTERFACE, "scrollable-tooltips", "Turn the mouse wheel to read tooltips that are taller than the window."); }

    @Override public void onActivate() { MoreMods.tooltips = this; }
    @Override public void onDeactivate() { MoreMods.tooltips = null; }

    int place(int y, int tall, int window) {
        if (tall + 12 <= window) return y;
        if (tall != high || System.nanoTime() - seen > 1_500_000_000L) moved = 0;
        high = tall;
        room = tall + 12 - window;
        seen = System.nanoTime();
        return 6 - Math.min(moved, room);
    }

    boolean scroll(double by) {
        if (by == 0 || mc.gui.screen() == null || System.nanoTime() - seen > 1_500_000_000L) return false;
        moved = Math.clamp(moved + (by < 0 ? 18 : -18), 0, room);
        return true;
    }
}

/** One that draws on slots, before or after what lies in them. */
abstract class SlotTweak extends Tweak {
    SlotTweak(String name, String description) { super(Visuals.Group.INTERFACE, name, description); }

    void behind(ItemStack stack, int x, int y) {}
    void over(ItemStack stack, int x, int y) {}
    /** Where nothing is. */
    void empty(Slot slot) {}
    void below(AbstractContainerMenu menu, Slot hovered, int width, int height) {}

    @Override public void onActivate() { SlotMods.add(this); }
    @Override public void onDeactivate() { SlotMods.remove(this); }
}

final class BookLabels extends SlotTweak {
    private static final String[] LEVEL = {"", "I", "II", "III", "IV", "V"};
    /** What was worked out for each book, found again by the very thing it carries. */
    private final Map<ItemEnchantments, String> known = new IdentityHashMap<>();

    BookLabels() { super("book-labels", "Writes on enchanted books what they are for."); }

    @Override public void onDeactivate() {
        super.onDeactivate();
        known.clear();
    }

    @Override void over(ItemStack stack, int x, int y) {
        ItemEnchantments stored = stack.get(DataComponents.STORED_ENCHANTMENTS);
        if (stored == null || stored.isEmpty()) return;
        if (known.size() > 400) known.clear();
        String says = known.computeIfAbsent(stored, BookLabels::name);
        SlotMods.GLASS.box(x - 0.5f, y - 0.5f, SlotMods.GLASS.textWidth(says, 5.5f) + 3, 7, 2, Theme.alpha(Theme.popup(), 0.75f), 0);
        SlotMods.GLASS.text(says, x + 1, y + 3, 5.5f, Theme.text());
    }

    private static String name(ItemEnchantments stored) {
        var first = stored.entrySet().iterator().next();
        String name = first.getKey().value().description().getString();
        int level = first.getIntValue(), space = name.indexOf(' ');
        String brief = space > 0 && space + 1 < name.length() ? name.charAt(0) + "." + name.substring(space + 1, Math.min(name.length(), space + 4)) : name.substring(0, Math.min(4, name.length()));
        return stored.size() > 1 ? brief + " +" + (stored.size() - 1) : first.getKey().value().getMaxLevel() == 1 ? brief : brief + " " + (level < LEVEL.length ? LEVEL[level] : level);
    }
}

final class SlotDurability extends SlotTweak {
    private static final String[] SAYS = new String[100];
    private final Setting<Integer> below = count("below-percent", "Only from this many percent down.", 99, 1, 99);

    SlotDurability() { super("slot-durability", "How many percent of a tool or a piece of armor are left, on its slot."); }

    @Override void over(ItemStack stack, int x, int y) {
        if (!stack.isDamaged()) return;
        int left = Math.min(99, (int) (Readouts.left(stack) * 100));
        if (left > below.get()) return;
        if (SAYS[left] == null) SAYS[left] = left + "%";
        HudOverlay.text(SlotMods.GLASS, SAYS[left], x + 16 - SlotMods.GLASS.textWidth(SAYS[left], 6), y + 3, 6, Widgets.health(left / 100f));
    }
}

final class PotionSlots extends SlotTweak {
    private final Setting<Double> strength = number("strength", "How strong the color is.", 0.5, 0.1, 1);

    PotionSlots() { super("potion-slots", "Slots with potions and tipped arrows glow in the color of what is in them."); }

    @Override void behind(ItemStack stack, int x, int y) {
        var potion = stack.get(DataComponents.POTION_CONTENTS);
        if (potion == null || !potion.hasEffects()) return;
        int c = 0xFF000000 | potion.getColor();
        SlotMods.GLASS.box(x, y, 16, 16, 4, Theme.alpha(c, strength.get().floatValue() * 0.6f), Theme.alpha(c, strength.get().floatValue()));
    }
}

final class ItemTotals extends SlotTweak {
    private String said = "";
    private ItemStack about = ItemStack.EMPTY;
    private long at = -1;

    ItemTotals() { super("item-totals", "Point at something to see how many of it are in this window."); }

    @Override void below(AbstractContainerMenu menu, Slot hovered, int width, int height) {
        if (hovered == null || !hovered.hasItem()) return;
        ItemStack stack = hovered.getItem();
        if (at != HudOverlay.stamp() || about != stack) {
            at = HudOverlay.stamp();
            about = stack;
            int n = 0, stacks = 0;
            for (Slot slot : menu.slots)
                if (slot.getItem().is(stack.getItem())) {
                    n += slot.getItem().getCount();
                    stacks++;
                }
            said = stacks < 2 ? "" : n + " in " + stacks + " slots";
        }
        if (said.isEmpty()) return;
        Glass p = SlotMods.GLASS;
        float w = p.textWidth(said, 8) + 14, x = (width - w) / 2f;
        p.glow(x, height + 3, w, 14, 7, Theme.accent(), 2);
        p.box(x, height + 3, w, 14, 7, Theme.frost(), Theme.edge());
        HudOverlay.text(p, said, x + 7, height + 10, 8, Theme.text());
    }
}

// ---- on the screen ----
final class PhotoGrid extends ScreenMod {
    enum Lines { Thirds, Golden, Center }

    private final Setting<Lines> lines = choice("lines", "Where the lines are.", Lines.Thirds);
    private final Setting<Double> strength = number("strength", "How strong they are.", 0.4, 0.05, 1);

    PhotoGrid() { super(Visuals.Group.FIRST_PERSON, "photo-grid", "Thin lines over the view that help with screenshots."); }

    @Override void paint(Glass p, float w, float h) {
        int c = Theme.alpha(Theme.WHITE, strength.get().floatValue());
        float at = switch (lines.get()) {
            case Thirds -> 1 / 3f;
            case Golden -> 0.382f;
            case Center -> 0.5f;
        };
        for (int i = 0; i < (at == 0.5f ? 1 : 2); i++) {
            float k = i == 0 ? at : 1 - at;
            p.box(w * k - 0.5f, 0, 1, h, 0, c, 0);
            p.box(0, h * k - 0.5f, w, 1, 0, c, 0);
        }
    }
}

/** Drops that run down the glass while you stand in the rain. */
final class RainLens extends ScreenMod {
    private static final int MOST = 40;
    private final Setting<Integer> amount = count("amount", "How many drops there are.", 24, 4, MOST);
    private final Setting<Double> strength = number("strength", "How clearly you see them.", 0.6, 0.1, 1);
    private final float[] x = new float[MOST], y = new float[MOST], size = new float[MOST], age = new float[MOST];
    private boolean wet;
    private float shown;
    private long last = System.nanoTime();

    RainLens() { super(Visuals.Group.FIRST_PERSON, "rain-lens", "Drops on the screen while you are out in the rain."); }

    @Override public void onActivate() {
        super.onActivate();
        shown = 0;
        for (int i = 0; i < MOST; i++) age[i] = 1 + (float) Math.random() * 2;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        wet = mc.level != null && mc.player != null && mc.level.isRaining() && mc.level.isRainingAt(BlockPos.containing(mc.gameRenderer.mainCamera().position()));
    }

    @Override void paint(Glass p, float w, float h) {
        long now = System.nanoTime();
        float ms = Math.min(100, (now - last) / 1e6f);
        last = now;
        shown = Glass.ease(shown, wet ? 1 : 0, ms * 0.3f);
        if (shown < 0.02f) return;
        for (int i = 0; i < amount.get(); i++) {
            age[i] += ms / 2600;
            if (age[i] >= 1) {
                if (!wet) continue;
                age[i] = age[i] > 2.5f ? (float) Math.random() * 0.6f : 0;
                x[i] = (float) Math.random();
                y[i] = (float) Math.random() * 0.85f;
                size[i] = 3 + (float) Math.random() * 8;
            }
            float t = age[i], s = size[i], a = shown * strength.get().floatValue() * Math.min(1, t * 8) * (1 - t), cx = x[i] * w, cy = y[i] * h + t * t * s * 14;
            if (t > 0.35f) p.box(cx - s * 0.15f, cy - s * (t - 0.35f) * 5, s * 0.3f, s * (t - 0.35f) * 5, s * 0.15f, Theme.alpha(0x30FFFFFF, a), 0);
            p.box(cx - s / 2, cy - s * 0.6f, s, s * 1.2f, s / 2, Theme.alpha(0x38D8ECFF, a), Theme.alpha(0xA0FFFFFF, a));
            p.box(cx - s * 0.22f, cy - s * 0.35f, s * 0.22f, s * 0.22f, s * 0.11f, Theme.alpha(0xE0FFFFFF, a), 0);
        }
    }
}

final class FrostEdge extends ScreenMod {
    private final Setting<Double> strength = number("strength", "How strong it is.", 0.55, 0.05, 1);
    private float cold, shown;
    private long last = System.nanoTime();

    FrostEdge() { super(Visuals.Group.FIRST_PERSON, "frost-edge", "The edges of the screen freeze over in cold places."); }

    @Override public void onActivate() {
        super.onActivate();
        shown = 0;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || mc.level == null || HudOverlay.stamp() % 10 != 0) return;
        BlockPos at = mc.player.blockPosition();
        cold = Math.max(mc.player.getPercentFrozen(), mc.level.getBiome(at).value().coldEnoughToSnow(at, mc.level.getSeaLevel()) ? mc.level.isRainingAt(at) || mc.level.isRaining() ? 0.8f : 0.55f : 0);
    }

    @Override void paint(Glass p, float w, float h) {
        long now = System.nanoTime();
        shown = Glass.ease(shown, cold, Math.min(100, (now - last) / 1e6f) * 0.1f);
        last = now;
        float a = shown * strength.get().floatValue();
        if (a < 0.02f) return;
        p.vignette(w, h, Math.min(w, h) * 0.3f * shown, Theme.alpha(0xFFE4F4FF, a));
        // Needles of ice that grow in from the edges; where they are never changes.
        for (int i = 0; i < 72; i++) {
            double r = i * 0.61803 % 1, q = i * 0.41421 % 1;
            boolean side = i % 2 == 0, far = i % 4 < 2;
            float along = (float) r * (side ? h : w), deep = (14 + (float) q * 46) * shown, lean = (float) (q - 0.5) * 30;
            float x0 = side ? far ? w : 0 : along, y0 = side ? along : far ? h : 0;
            p.stroke(x0, y0, side ? far ? w - deep : deep : along + lean, side ? along + lean : far ? h - deep : deep, 1.3f, Theme.alpha(0x90FFFFFF, a));
        }
    }
}

final class LensFlare extends ScreenMod {
    private static final float[] AT = {0.35f, 0.6f, 1.25f, 1.6f, 1.9f}, SIZE = {20, 9, 34, 14, 52};
    private final Setting<Double> strength = number("strength", "How strong it is.", 0.5, 0.05, 1);
    private final Vector4f clip = new Vector4f();
    private boolean free;
    private float shown;
    private long last = System.nanoTime();

    LensFlare() { super(Visuals.Group.FIRST_PERSON, "lens-flare", "Soft spots of light when you look towards the sun."); }

    private Vec3 sun() {
        double a = mc.gameRenderer.gameRenderState().levelRenderState.skyRenderState.sunAngle;
        return new Vec3(-Math.sin(a), Math.cos(a), 0);
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.level == null || mc.player == null || HudOverlay.stamp() % 3 != 0) return;
        Vec3 eye = mc.gameRenderer.mainCamera().position(), sun = sun();
        free = mc.level.dimensionType().hasSkyLight() && !mc.level.isRaining() && sun.y > 0
            && mc.level.clip(new ClipContext(eye, eye.add(sun.scale(120)), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player)).getType() == HitResult.Type.MISS;
    }

    @Override void paint(Glass p, float w, float h) {
        long now = System.nanoTime();
        float ms = Math.min(100, (now - last) / 1e6f), sx = 0, sy = 0;
        last = now;
        boolean seen = false;
        if (free || shown > 0.02f) {
            var camera = mc.gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
            Vec3 to = camera.pos.add(sun().scale(100));
            WorldProjection.capture(camera);
            WorldProjection.toClip(to.x, to.y, to.z, clip);
            sx = clip.x / clip.w;
            sy = -clip.y / clip.w;
            seen = clip.w > 0;
        }
        float near = seen ? Math.clamp(1.4f - (float) Math.hypot(sx, sy), 0, 1) : 0;
        shown = Glass.ease(shown, free ? near : 0, ms * 0.6f);
        if (!seen || shown < 0.02f) return;
        float a = shown * strength.get().floatValue(), x = (sx + 1) / 2 * w, y = (sy + 1) / 2 * h, dx = w / 2 - x, dy = h / 2 - y;
        p.orb(x, y, 260, Theme.alpha(0xFFFFF2D0, a));
        for (int i = 0; i < AT.length; i++) {
            float r = SIZE[i], cx = x + dx * AT[i], cy = y + dy * AT[i];
            int c = i % 2 == 0 ? 0xFF5FE3F5 : 0xFFA08CFF;
            p.orb(cx, cy, r * 1.6f, Theme.alpha(c, a * 0.6f));
            p.box(cx - r, cy - r, 2 * r, 2 * r, r, Theme.alpha(c, a * 0.14f), Theme.alpha(Theme.WHITE | 0xFF000000, a * 0.3f));
        }
    }
}

final class Embers extends Tweak {
    private final Setting<SettingColor> from = color("color", "Color of some sparks.", new SettingColor(255, 170, 90));
    private final Setting<SettingColor> to = color("second-color", "Color of the others.", new SettingColor(255, 96, 70));
    private final Setting<Integer> amount = count("amount", "How many are around you.", 60, 5, 200);
    private final Setting<Double> radius = number("radius", "How far around you, in blocks.", 12, 4, 32);
    private final Setting<Double> size = number("size", "Size of a spark, in blocks.", 0.07, 0.02, 0.3);
    private final Motes motes = new Motes();

    Embers() { super(Visuals.Group.ATMOSPHERE, "embers", "Sparks rise from the ground, as over a fire."); }

    @Override public void onDeactivate() { motes.all.clear(); }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.level == null) return;
        Vec3 eye = mc.gameRenderer.mainCamera().position();
        double far = radius.get();
        for (Motes.Mote m : motes.all) {
            m.vx = Math.clamp(m.vx + Motes.spread(0.006), -0.04, 0.04);
            m.vz = Math.clamp(m.vz + Motes.spread(0.006), -0.04, 0.04);
        }
        motes.step(m -> eye.distanceToSqr(m.x, m.y, m.z) < far * far * 1.8 && mc.level.getBlockState(BlockPos.containing(m.x, m.y, m.z)).isAir());
        while (motes.all.size() > amount.get()) motes.all.removeLast();
        for (int i = 0; i < 5 && motes.all.size() < amount.get(); i++) {
            double x = eye.x + Motes.spread(far), y = eye.y - 3 + Math.random() * 3, z = eye.z + Motes.spread(far);
            if (!mc.level.getBlockState(BlockPos.containing(x, y, z)).isAir()) continue;
            Motes.Mote m = new Motes.Mote(x, y, z, 50 + (int) (Math.random() * 70));
            m.vy = 0.025 + Math.random() * 0.05;
            motes.all.add(m);
        }
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (hidden()) return;
        float d = event.tickDelta;
        for (Motes.Mote m : motes.all) {
            Color c = Light.fade(Light.mix(from.get(), to.get(), m.seed), m.presence(d, 14) * (0.6 + 0.4 * Math.sin((m.age + d) * 0.6 + m.seed * 20)));
            Light.glow(event.depthRenderer, m.x(d), m.y(d), m.z(d), size.get() * 2.4, Light.fade(c, 0.35));
            Light.glow(event.depthRenderer, m.x(d), m.y(d), m.z(d), size.get(), c);
        }
    }
}

final class RainRipples extends Tweak {
    private static final int SIDES = 12;
    private final Setting<SettingColor> color = color("color", "Color of the rings.", ICE);
    private final Setting<Integer> amount = count("amount", "How many appear every second.", 60, 10, 200);
    private final Setting<Double> size = number("size", "How far they spread, in blocks.", 0.35, 0.1, 1);
    private final Motes motes = new Motes();
    private double owed;

    RainRipples() { super(Visuals.Group.ATMOSPHERE, "rain-ripples", "Rings of light spread where the rain hits the ground."); }

    @Override public void onDeactivate() { motes.all.clear(); }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.level == null || mc.player == null) return;
        motes.step(m -> true);
        if (!mc.level.isRaining()) return;
        owed = Math.min(20, owed + amount.get() / 20.0);
        for (; owed >= 1; owed--) {
            double x = mc.player.getX() + Motes.spread(10), z = mc.player.getZ() + Motes.spread(10);
            int y = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
            BlockPos at = BlockPos.containing(x, y, z);
            if (Math.abs(y - mc.player.getY()) < 12 && mc.level.isRainingAt(at)) motes.all.add(new Motes.Mote(x, y + 0.02, z, 14));
        }
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (hidden()) return;
        for (Motes.Mote m : motes.all) {
            double left = m.left(event.tickDelta), r = size.get() * (1 - left) * (0.6 + 0.4 * m.seed), px = m.x + r, pz = m.z;
            Color c = Light.fade(color.get(), left * 0.7);
            for (int i = 1; i <= SIDES; i++) {
                double a = i * 2 * Math.PI / SIDES, x = m.x + Math.cos(a) * r, z = m.z + Math.sin(a) * r;
                event.depthRenderer.line(px, m.y, pz, x, m.y, z, c);
                px = x;
                pz = z;
            }
        }
    }
}
