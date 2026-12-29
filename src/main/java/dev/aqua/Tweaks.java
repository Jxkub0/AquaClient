/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.aqua.mixin.ActionBarAccessor;
import dev.aqua.mixin.OverlayAccessor;
import dev.aqua.mixin.SpriteContentsAccessor;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;

/**
 * A small change to the game itself. While it is off nothing of it runs: the places in the game that ask for it only
 * look at whether there is one.
 */
abstract class Tweak extends Visual {
    Tweak(Visuals.Group group, String name, String description) { super(group, name, description); }

    @Override boolean common() { return true; }
}

/** What the mixins ask. Everything here answers with a glance at a field while the tweak is off. */
public final class Tweaks {
    static HitColor hitColor;
    static HurtCamera hurtCamera;
    static ViewBobbing bobbing;
    static LowShield shield;
    static StaticFov fov;
    static Nameplates plates;
    static ChatTweaks chat;
    static FoodDetails food;
    static HotbarKeys hotbarKeys;

    private Tweaks() {}

    static List<Visual> all() {
        return List.of(new HitColor(), new HurtCamera(), new ViewBobbing(), new LowShield(), new StaticFov(), new ClearGlass(), new Nameplates(),
            new ChatTweaks(), new FoodDetails(), new HotbarKeys(), new ActionBarTweaks(), new BossBarTweaks(), new TitleTweaks(), new ScoreboardTweaks());
    }

    public static boolean toggles(KeyMapping key) { return ToggleMove.toggles(key); }

    public static double tilt(double vanilla) { return hurtCamera == null || Panic.hidden() ? vanilla : vanilla * hurtCamera.strength.get(); }
    public static boolean bobsWorld(boolean vanilla) { return vanilla && (bobbing == null || Panic.hidden() || bobbing.world.get()); }
    public static boolean bobsHand(boolean vanilla) { return vanilla && (bobbing == null || Panic.hidden() || bobbing.hand.get()); }

    public static void hold(ItemStack stack, PoseStack pose) {
        if (shield != null && !Panic.hidden() && stack.getItem() instanceof ShieldItem) pose.translate(0, -shield.lower.get(), 0);
    }

    public static float fov(AbstractClientPlayer player, float vanilla) {
        return fov == null || Panic.hidden() || fov.aiming.get() && (player.isUsingItem() || player.isScoping()) ? vanilla : 1;
    }

    public static boolean ownName(Entity entity) {
        Minecraft mc = Minecraft.getInstance();
        return plates != null && plates.own.get() && entity == Minecraft.getInstance().player && !Minecraft.getInstance().options.getCameraType().isFirstPerson() && !Panic.hidden();
    }

    public static float nameSize() { return plates == null || Panic.hidden() ? 1 : plates.size.get().floatValue(); }
    public static boolean throughWalls(boolean vanilla) { return vanilla && (plates == null || Panic.hidden() || plates.walls.get()); }

    /** What to put into the chat for a message, or null to leave it as it is. */
    public static Component chat(Component message, Lines lines) { return chat == null ? null : chat.arrived(message, lines); }
    public static boolean copies() { return chat != null && chat.copy.get() && !SafeStream.on(); }

    /** The chat, as far as we need it. */
    public interface Lines {
        List<GuiMessage> aqua$messages();
        /** Takes the newest message out again. */
        void aqua$dropLast();
        /** The message at this place on the screen, or null. */
        GuiMessage aqua$at(double x, double y);
    }

    /** Puts the message under the mouse on the clipboard. */
    public static boolean copy(Lines lines, double x, double y) {
        GuiMessage message = copies() ? lines.aqua$at(x, y) : null;
        if (message == null) return false;
        Minecraft.getInstance().keyboardHandler.setClipboard(message.content().getString());
        Toasts.push("copied", "Message copied", Toasts.Kind.GOOD);
        return true;
    }
}

final class HitColor extends Tweak {
    private final Setting<SettingColor> color = color("color", "What flashes over things you hit.", CYAN);
    private final Setting<Double> strength = number("strength", "How much of the thing itself is covered.", 0.45, 0, 1);
    private int painted;

    HitColor() { super(Visuals.Group.WORLD, "hit-color", "The color over players and mobs when they are hit."); }

    @Override public void onActivate() {
        Tweaks.hitColor = this;
        painted = 0;
    }

    @Override public void onDeactivate() {
        Tweaks.hitColor = null;
        paint(0xB2FF0000);
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        int wanted = Panic.hidden() ? 0xB2FF0000 : Math.round((1 - strength.get().floatValue()) * 255) << 24 | color.get().getPacked() & 0xFFFFFF;
        if (wanted == painted) return;
        painted = wanted;
        paint(wanted);
    }

    /** The upper half of the game's little overlay picture is what hurt things are drawn with. */
    private static void paint(int argb) {
        if (Minecraft.getInstance().gameRenderer == null) return;
        DynamicTexture texture = ((OverlayAccessor) Minecraft.getInstance().gameRenderer.overlayTexture()).aqua$texture();
        for (int y = 0; y < 8; y++) for (int x = 0; x < 16; x++) texture.getPixels().setPixel(x, y, argb);
        texture.upload();
    }
}

final class HurtCamera extends Tweak {
    final Setting<Double> strength = number("strength", "How far the camera tilts when you are hurt, 0 for not at all.", 0, 0, 1);

    HurtCamera() { super(Visuals.Group.FIRST_PERSON, "hurt-camera", "Less or no shaking when you are hurt."); }

    @Override public void onActivate() { Tweaks.hurtCamera = this; }
    @Override public void onDeactivate() { Tweaks.hurtCamera = null; }
}

final class ViewBobbing extends Tweak {
    final Setting<Boolean> world = flag("camera", "The view bobs while you walk.", false);
    final Setting<Boolean> hand = flag("hand", "Your hand bobs while you walk.", true);

    ViewBobbing() { super(Visuals.Group.FIRST_PERSON, "view-bobbing", "Bobbing for the camera and the hand, each by itself."); }

    @Override public void onActivate() { Tweaks.bobbing = this; }
    @Override public void onDeactivate() { Tweaks.bobbing = null; }
}

final class LowShield extends Tweak {
    final Setting<Double> lower = number("lower-by", "How far it moves down.", 0.25, 0, 0.6);

    LowShield() { super(Visuals.Group.FIRST_PERSON, "low-shield", "Holds your shield lower, so that you see more."); }

    @Override public void onActivate() { Tweaks.shield = this; }
    @Override public void onDeactivate() { Tweaks.shield = null; }
}

final class StaticFov extends Tweak {
    final Setting<Boolean> aiming = flag("keep-aiming", "Bows and spyglasses still zoom in.", true);

    StaticFov() { super(Visuals.Group.FIRST_PERSON, "static-fov", "Speed, sprinting and flying no longer change your field of view."); }

    @Override public void onActivate() { Tweaks.fov = this; }
    @Override public void onDeactivate() { Tweaks.fov = null; }
}

final class ClearGlass extends Tweak {
    private static final List<String> COLORS = List.of("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan",
        "purple", "blue", "brown", "green", "red", "black");

    private final Setting<Boolean> stained = flag("stained-glass", "Thin out the color of stained glass, too.", true);
    /** Which blocks picture our changes are in: a resource reload makes a new one. */
    private Object done;
    private boolean doneStained;

    ClearGlass() { super(Visuals.Group.WORLD, "clear-glass", "Glass blocks and panes keep only their edges."); }

    @Override public void onActivate() { done = null; }

    @Override public void onDeactivate() {
        paint(false, true);
        done = null;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        boolean both = stained.get();
        Object now = Panic.hidden() ? null : atlas().getTexture();
        if (now == done && both == doneStained) return;
        if (done != null) paint(false, true);
        done = now;
        doneStained = both;
        if (now != null) paint(true, both);
    }

    private static TextureAtlas atlas() { return (TextureAtlas) Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS); }

    private static void paint(boolean clear, boolean stained) {
        TextureAtlas atlas = atlas();
        paint(atlas, "glass", clear, 0);
        if (stained) for (String color : COLORS) paint(atlas, color + "_stained_glass", clear, 0.35f);
    }

    /** Over the picture on the graphics card alone; the one in memory stays as it was. */
    private static void paint(TextureAtlas atlas, String block, boolean clear, float left) {
        TextureAtlasSprite sprite = atlas.getSprite(net.minecraft.resources.Identifier.withDefaultNamespace("block/" + block));
        // An animated one would be painted over by the next frame of its own.
        if (sprite == atlas.missingSprite() || sprite.isAnimated()) return;
        // Around every sprite there is some room, which its own x and y do not know of.
        int left0 = Math.round(sprite.getU0() * atlas.getTexture().getWidth(0)), top0 = Math.round(sprite.getV0() * atlas.getTexture().getHeight(0));
        NativeImage[] levels = ((SpriteContentsAccessor) sprite.contents()).aqua$levels();
        for (int level = 0; level < Math.min(levels.length, atlas.getTexture().getMipLevels()); level++) {
            NativeImage image = levels[level];
            int w = image.getWidth(), h = image.getHeight(), edge = Math.max(1, w / 16);
            NativeImage copy = new NativeImage(w, h, false);
            try (copy) {
                copy.copyFrom(image);
                if (clear && w > 2)
                    for (int y = edge; y < h - edge; y++)
                        for (int x = edge; x < w - edge; x++) copy.setPixel(x, y, Theme.alpha(copy.getPixel(x, y), left));
                RenderSystem.getDevice().createCommandEncoder().writeToTexture(atlas.getTexture(), copy, level, 0, left0 >> level, top0 >> level);
            }
        }
    }
}

final class Nameplates extends Tweak {
    final Setting<Boolean> own = flag("own-name", "Show your own name in third person.", true);
    final Setting<Double> size = number("size", "How large names over players and mobs are.", 1, 0.5, 2);
    final Setting<Boolean> walls = flag("through-walls", "Names shimmer through walls, as the game has it.", true);

    Nameplates() { super(Visuals.Group.WORLD, "nameplates", "Your own name in third person, and the size of all names."); }

    @Override public void onActivate() { Tweaks.plates = this; }
    @Override public void onDeactivate() { Tweaks.plates = null; }
}

final class ChatTweaks extends Tweak {
    final Setting<Boolean> times = flag("timestamps", "Put the time in front of every message.", true);
    final Setting<Boolean> stack = flag("stack-repeats", "The same message again counts up instead of filling the chat.", true);
    final Setting<Boolean> copy = flag("copy", "Ctrl + click copies a message.", true);
    private String last = "";
    private int repeats;

    ChatTweaks() { super(Visuals.Group.INTERFACE, "chat-tweaks", "Timestamps, stacked repeats and copying for the chat."); }

    @Override public void onActivate() {
        Tweaks.chat = this;
        last = "";
    }

    @Override public void onDeactivate() { Tweaks.chat = null; }

    Component arrived(Component message, Tweaks.Lines lines) {
        String says = message.getString();
        repeats = stack.get() && !says.isBlank() && says.equals(last) && !lines.aqua$messages().isEmpty() ? repeats + 1 : 1;
        last = says;
        if (repeats > 1) lines.aqua$dropLast();
        if (!times.get() && repeats == 1) return null;
        var out = Component.empty();
        if (times.get()) {
            LocalTime now = LocalTime.now();
            out.append(Component.literal(String.format(Locale.ROOT, "%02d:%02d ", now.getHour(), now.getMinute())).withStyle(ChatFormatting.GRAY));
        }
        out.append(message);
        return repeats == 1 ? out : out.append(Component.literal(" (x" + repeats + ")").withStyle(ChatFormatting.AQUA));
    }
}

/** Saturation and what the food in your hand would give back, on the hunger bar. */
final class FoodDetails extends Tweak {
    private static final Glass GLASS = new Glass();
    private final Setting<Boolean> saturation = flag("saturation", "A golden line under the hunger bar for your saturation.", true);
    private final Setting<Boolean> preview = flag("food-preview", "Mark what the food you hold would fill up.", true);

    FoodDetails() { super(Visuals.Group.HUD, "saturation-overlay", "Shows saturation and what your food restores on the hunger bar."); }

    @Override public void onActivate() { Tweaks.food = this; }
    @Override public void onDeactivate() { Tweaks.food = null; }

    static void draw(GuiGraphicsExtractor g) {
        FoodDetails on = Tweaks.food;
        if (on == null || Panic.hudHidden() || Shots.hiding() || Minecraft.getInstance().player == null || Minecraft.getInstance().gameMode == null || !Minecraft.getInstance().gameMode.canHurtPlayer()
            || Minecraft.getInstance().player.getVehicle() instanceof LivingEntity) return;
        GLASS.g = g;
        FoodData food = Minecraft.getInstance().player.getFoodData();
        float right = g.guiWidth() / 2f + 91, y = g.guiHeight() - 39;
        if (on.preview.get()) {
            FoodProperties held = Minecraft.getInstance().player.getMainHandItem().get(DataComponents.FOOD);
            if (held == null) held = Minecraft.getInstance().player.getOffhandItem().get(DataComponents.FOOD);
            int now = food.getFoodLevel(), then = held == null ? now : Math.min(20, now + held.nutrition());
            if (then > now) GLASS.box(right - then * 4 - 1, y, (then - now) * 4, 9, 3, Theme.alpha(Theme.accent(), 0.28f), Theme.alpha(Theme.accent(), 0.7f));
        }
        if (!on.saturation.get()) return;
        float w = Math.clamp(food.getSaturationLevel(), 0, 20) * 4;
        GLASS.box(right - 81, y + 9.5f, 80, 1.5f, 0.75f, 0x50000000, 0);
        if (w > 0.4f) GLASS.box(right - 1 - w, y + 9.5f, w, 1.5f, 0.75f, 0xFFFFC94D, 0);
    }
}

/** The key of every hotbar slot. */
final class HotbarKeys extends Tweak {
    private static final Glass GLASS = new Glass();
    private final Setting<Boolean> taken = flag("only-empty", "Leave out slots with something in them.", false);
    private final String[] keys = new String[9];
    private long at = -20;

    HotbarKeys() { super(Visuals.Group.INTERFACE, "hotbar-keys", "Writes the key of every slot onto the hotbar."); }

    @Override public void onActivate() { Tweaks.hotbarKeys = this; }
    @Override public void onDeactivate() { Tweaks.hotbarKeys = null; }

    static void draw(GuiGraphicsExtractor g) {
        HotbarKeys on = Tweaks.hotbarKeys;
        if (on == null || Panic.hudHidden() || Shots.hiding() || Minecraft.getInstance().player == null || Minecraft.getInstance().player.isSpectator()) return;
        if (HudOverlay.stamp() - on.at >= 20) {
            on.at = HudOverlay.stamp();
            for (int i = 0; i < 9; i++) {
                String key = Minecraft.getInstance().options.keyHotbarSlots[i].isUnbound() ? "" : Minecraft.getInstance().options.keyHotbarSlots[i].getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT);
                on.keys[i] = key.length() > 4 ? key.substring(0, 4) : key;
            }
        }
        GLASS.g = g;
        // Over the items, which would otherwise hide them.
        g.nextStratum();
        float left = g.guiWidth() / 2f - 91, y = g.guiHeight() - 22;
        for (int i = 0; i < 9; i++) {
            if (on.taken.get() && !Minecraft.getInstance().player.getInventory().getItem(i).isEmpty()) continue;
            HudOverlay.text(GLASS, on.keys[i], left + 4 + i * 20, y + 6, 5.5f, Theme.WHITE);
        }
    }
}

/** Moves, resizes or hides a part of the game's own HUD. */
abstract class HudTweak extends Tweak {
    final Setting<Boolean> hide = flag("hide", "Do not show it at all.", false);
    final Setting<Double> size = number("size", "How large it is.", 1, 0.4, 2);
    final Setting<Integer> right = far("move-right", "Moves it sideways.", 300);
    final Setting<Integer> down = far("move-down", "Moves it up or down.", 200);
    /** The point that stays where it is when the size changes, 0..1 of the screen, and pixels from there. */
    final float ax, ay, dy;
    final int slot;
    /** By the part of the HUD they are for, null while off. */
    static final HudTweak[] ON = new HudTweak[13];
    static final int HOTBAR = 4, HEARTS = 5, FOOD = 6, ARMOR = 7, AIR = 8, MOUNT = 9, XP = 10, ITEM_NAME = 11, SUBTITLES = 12;

    HudTweak(int slot, String name, String what, float ax, float ay, float dy) {
        super(Visuals.Group.INTERFACE, name, "Moves, resizes or hides " + what + ".");
        this.slot = slot;
        this.ax = ax;
        this.ay = ay;
        this.dy = dy;
    }

    @Override public void onActivate() { ON[slot] = this; }
    @Override public void onDeactivate() { ON[slot] = null; }

    /** The slider goes as far as anybody wants to move it by hand, the HUD editor over the whole screen. */
    private Setting<Integer> far(String name, String what, int usual) {
        return options().add(new IntSetting.Builder().name(name).description(what).defaultValue(0).range(-8000, 8000).sliderRange(-usual, usual).build());
    }

    /** Where the point that stays is now. Put far away in a large window, it must not be lost in a small one. */
    float x(float w) { return Math.abs(right.get()) <= 300 ? w * ax + right.get() : Math.clamp(w * ax + right.get(), 0, w); }
    float y(float h) { return Math.abs(down.get()) <= 200 ? h * ay + dy + down.get() : Math.clamp(h * ay + dy + down.get(), 0, h); }

    /** What of ours goes with a part of the HUD moves along with it. */
    static void along(int slot, GuiGraphicsExtractor g, Runnable ours) {
        HudTweak tweak = ON[slot];
        if (tweak == null || Panic.hidden()) ours.run();
        else tweak.draw(g, ours);
    }

    /** Draws it with these changes. */
    void draw(GuiGraphicsExtractor g, Runnable vanilla) {
        if (hide.get()) return;
        float x = g.guiWidth() * ax, y = g.guiHeight() * ay + dy, k = size.get().floatValue();
        g.pose().pushMatrix();
        g.pose().translate(x(g.guiWidth()), y(g.guiHeight()));
        g.pose().scale(k, k);
        g.pose().translate(-x, -y);
        vanilla.run();
        g.pose().popMatrix();
    }
}

final class ActionBarTweaks extends HudTweak {
    private static final Glass GLASS = new Glass();
    private final Setting<Boolean> glass = flag("glass-style", "In the letters of this client instead of the game's.", false);
    private final Setting<Boolean> pane = options().add(new BoolSetting.Builder().name("pane").description("A pane of glass behind it.").defaultValue(true).visible(glass::get).build());
    private final Setting<Boolean> shadow = options().add(new BoolSetting.Builder().name("shadow").description("A shadow under the letters.").defaultValue(true).visible(glass::get).build());

    ActionBarTweaks() { super(0, "action-bar", "the line above the hotbar", 0.5f, 1, -68); }

    @Override void draw(GuiGraphicsExtractor g, Runnable vanilla) { super.draw(g, glass.get() ? () -> line(g) : vanilla); }

    private void line(GuiGraphicsExtractor g) {
        ActionBarAccessor bar = (ActionBarAccessor) mc.gui.hud;
        Component says = bar.aqua$left() > 0 ? bar.aqua$message() : null;
        float seen = Math.min(1, bar.aqua$left() / 15f);
        if (says == null || seen <= 0.03f) return;
        FormattedCharSequence letters = VanillaGlass.lettering(says.getVisualOrderText());
        float w = mc.font.width(letters), x = (g.guiWidth() - w) / 2f, y = g.guiHeight() - 68;
        GLASS.g = g;
        GLASS.alpha = seen;
        if (pane.get()) HudVisual.panel(GLASS, x - 9, y - 9, w + 18, 18, 9);
        GLASS.alpha = 1;
        g.pose().pushMatrix();
        g.pose().translate(x, y - 4);
        g.text(mc.font, letters, 0, 0, Theme.alpha(Theme.text(), seen), shadow.get());
        g.pose().popMatrix();
    }
}

final class BossBarTweaks extends HudTweak {
    BossBarTweaks() { super(1, "boss-bar", "boss bars", 0.5f, 0, 0); }
}

final class TitleTweaks extends HudTweak {
    TitleTweaks() { super(2, "title-text", "titles in the middle of the screen", 0.5f, 0.5f, 0); }
}

final class ScoreboardTweaks extends HudTweak {
    ScoreboardTweaks() { super(3, "scoreboard", "the scoreboard at the side", 1, 0.5f, 0); }
}
