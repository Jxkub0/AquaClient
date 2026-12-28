/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.util.List;
import java.util.Locale;
import meteordevelopment.meteorclient.events.game.ReceiveMessageEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.client.gui.components.toasts.RecipeToast;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.TutorialToast;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/** Small helpers for the inventory, the chat and the camera. What mixins ask answers with a glance at a field while it is off. */
public final class HandyMods {
    static DropGuard guard;
    static QuietToasts quiet;
    static HotbarGlow glow;
    static SmoothChat chat;

    private HandyMods() {}

    static List<Visual> all() {
        return List.of(new DropGuard(), new QuietToasts(), new HotbarGlow(), new ChatMentions(), new ChatFilter(), new BackgroundMute(), new SnapLook(), new FlightView(), new SmoothCamera(),
            new HotbarTweaks(), new HeartTweaks(), new FoodTweaks(), new ArmorTweaks(), new AirTweaks(), new MountTweaks(), new XpTweaks(), new ItemNameTweaks(), new SubtitleTweaks(), new GalleryKey(), new SmoothChat());
    }

    /** How far the chat still has to rise, in its own units. */
    public static float chatSlide() { return chat == null || Panic.hidden() ? 0 : chat.left(); }

    public static void chatGrew(int high) { if (chat != null) chat.grew(high); }

    /** Whether what is in the hand stays there for now. */
    public static boolean keeps(ItemStack held) { return guard != null && !Panic.hidden() && guard.keeps(held); }

    public static boolean mutes(Toast toast) { return quiet != null && !Panic.hidden() && quiet.mutes(toast); }
}

/** Not something that is on or off, but a module, so that it can have a key like all the others. */
final class GalleryKey extends Tweak {
    GalleryKey() { super(Visuals.Group.INTERFACE, "screenshot-gallery", "Opens your F2 screenshots and panoramas. Give it a key to get there from the game."); }

    @Override public void onActivate() {
        mc.schedule(() -> {
            if (!isActive()) return;
            disable();
            if (!Panic.hidden()) GalleryScreen.show(false);
        });
    }
}

final class SmoothChat extends Tweak {
    private final Setting<Double> time = number("time", "How many seconds a new line takes.", 0.2, 0.05, 0.6);
    private long since;
    private float from;

    SmoothChat() { super(Visuals.Group.INTERFACE, "smooth-chat", "New chat messages slide in instead of jumping."); }

    @Override public void onActivate() { HandyMods.chat = this; }
    @Override public void onDeactivate() { HandyMods.chat = null; }

    void grew(int high) {
        from = Math.min(high * 1.5f, left() + high);
        since = System.nanoTime();
    }

    float left() {
        if (from == 0) return 0;
        float rest = 1 - (System.nanoTime() - since) / (float) (time.get() * 1e9);
        if (rest > 0) return from * rest * rest * rest;
        return from = 0;
    }
}

final class DropGuard extends Tweak {
    private final Setting<Boolean> enchanted = flag("enchanted", "Guard what is enchanted.", true);
    private final Setting<Boolean> tools = flag("tools-and-armor", "Guard everything that can wear out.", true);
    private final Setting<Double> within = number("within", "Seconds in which you have to press again.", 1, 0.3, 3);
    private long asked;
    private ItemStack about = ItemStack.EMPTY;

    DropGuard() { super(Visuals.Group.INTERFACE, "drop-guard", "Press the drop key twice to throw away something valuable."); }

    @Override public void onActivate() { HandyMods.guard = this; }

    @Override public void onDeactivate() {
        HandyMods.guard = null;
        about = ItemStack.EMPTY;
    }

    boolean keeps(ItemStack held) {
        if (held.isEmpty() || !(enchanted.get() && held.isEnchanted() || tools.get() && held.isDamageableItem())) return false;
        long now = System.nanoTime();
        if (about == held && now - asked < within.get() * 1e9) {
            about = ItemStack.EMPTY;
            return false;
        }
        about = held;
        asked = now;
        Toasts.alert(name, "Press again to drop " + held.getItemName().getString(), 1500);
        return true;
    }
}

final class QuietToasts extends Tweak {
    private final Setting<Boolean> recipes = flag("recipes", "No messages about new recipes.", true);
    private final Setting<Boolean> tutorial = flag("tutorial", "No hints for beginners.", true);
    private final Setting<Boolean> advancements = flag("advancements", "No messages about advancements.", false);

    QuietToasts() { super(Visuals.Group.INTERFACE, "quiet-toasts", "Keeps the game's own messages out of the corner of the screen."); }

    @Override public void onActivate() { HandyMods.quiet = this; }
    @Override public void onDeactivate() { HandyMods.quiet = null; }

    boolean mutes(Toast toast) {
        return recipes.get() && toast instanceof RecipeToast || tutorial.get() && toast instanceof TutorialToast || advancements.get() && toast instanceof AdvancementToast;
    }
}

final class HotbarGlow extends Tweak {
    private static final Glass GLASS = new Glass();
    private final Setting<SettingColor> color = color("color", "Color of the light.", CYAN);
    private final Setting<Boolean> glide = flag("glide", "It glides from slot to slot.", true);
    private float at = -1;
    private long last;

    HotbarGlow() { super(Visuals.Group.INTERFACE, "hotbar-glow", "A soft light around the slot in your hand."); }

    @Override public void onActivate() {
        HandyMods.glow = this;
        at = -1;
    }

    @Override public void onDeactivate() { HandyMods.glow = null; }

    static void draw(GuiGraphicsExtractor g) {
        HotbarGlow on = HandyMods.glow;
        Minecraft mc = Minecraft.getInstance();
        if (on == null || Panic.hudHidden() || Shots.hiding() || mc.player == null || mc.player.isSpectator()) return;
        int slot = mc.player.getInventory().getSelectedSlot();
        long now = System.nanoTime();
        float ms = Math.min(100, (now - on.last) / 1e6f);
        on.last = now;
        on.at = on.at < 0 || !on.glide.get() || Glass.still() ? slot : Math.abs(slot - on.at) < 0.01f ? slot : on.at + (slot - on.at) * Math.min(1, ms / 60);
        GLASS.g = g;
        float x = g.guiWidth() / 2f - 91 + on.at * 20, y = g.guiHeight() - 22;
        int c = on.color.get().getPacked();
        GLASS.glow(x + 1, y + 1, 20, 20, 5, c, 3);
        GLASS.box(x + 1, y + 1, 20, 20, 5, Theme.alpha(c, 0.12f), Theme.alpha(c, 0.8f));
    }
}

final class ChatMentions extends Tweak {
    private final Setting<String> more = text("more-words", "Other words to listen for, with commas between them.", "");
    private final Setting<Boolean> sound = flag("sound", "With a soft chime.", true);
    private final Setting<Boolean> mark = flag("highlight", "Give the message a color.", true);

    ChatMentions() { super(Visuals.Group.INTERFACE, "chat-mentions", "Tells you when somebody writes your name in the chat."); }

    @EventHandler
    private void onMessage(ReceiveMessageEvent event) {
        if (mc.player == null || Panic.hidden() || Config.data.safeStream) return;
        String own = mc.getUser().getName(), says = event.getMessage().getString();
        // Your own messages have your name in front.
        int at = says.toLowerCase(Locale.ROOT).indexOf(own.toLowerCase(Locale.ROOT));
        boolean named = at > 0 && !says.startsWith("<" + own + ">") && says.lastIndexOf(own) > says.indexOf('>') || Words.any(more.get(), says);
        if (!named) return;
        if (sound.get()) Alert.chime(1.6f);
        if (mark.get()) event.setMessage(Component.empty().append(event.getMessage()).withStyle(ChatFormatting.AQUA));
    }
}

final class ChatFilter extends Tweak {
    private final Setting<String> words = text("words", "Messages with one of these are left out, with commas between them.", "");

    ChatFilter() { super(Visuals.Group.INTERFACE, "chat-filter", "Leaves out chat messages with words you don't want to read."); }

    @EventHandler
    private void onMessage(ReceiveMessageEvent event) { if (!Panic.hidden() && Words.any(words.get(), event.getMessage().getString())) event.cancel(); }
}

final class Words {
    private Words() {}

    /** Whether the text has one of the words in a list with commas. */
    static boolean any(String list, String text) {
        if (list.isBlank()) return false;
        String low = text.toLowerCase(Locale.ROOT);
        for (String word : list.toLowerCase(Locale.ROOT).split(",")) if (!word.isBlank() && low.contains(word.strip())) return true;
        return false;
    }
}

final class BackgroundMute extends Tweak {
    private final Setting<Double> volume = number("volume", "How much of the sound is left.", 0, 0, 1);
    private boolean quiet;

    BackgroundMute() { super(Visuals.Group.INTERFACE, "background-mute", "Turns the game's sound down while you are in another window."); }

    @Override public void onDeactivate() { set(false); }

    @EventHandler
    private void onTick(TickEvent.Post event) { set(!mc.isWindowActive()); }

    private void set(boolean now) {
        if (now == quiet) return;
        quiet = now;
        float own = mc.options.getSoundSourceVolume(SoundSource.MASTER);
        mc.getSoundManager().updateCategoryVolume(SoundSource.MASTER, now ? own * volume.get().floatValue() : own);
    }
}

final class SnapLook extends Tweak {
    enum Side { Behind, Front }

    private final Setting<Keybind> hold = key("hold", "The view changes for as long as you hold it.");
    private final Setting<Side> side = choice("view", "Where you look from.", Side.Front);
    private CameraType before;

    SnapLook() { super(Visuals.Group.FIRST_PERSON, "snap-look", "Hold a key to look at yourself; let go to be back. Set its key first."); }

    @Override public void onDeactivate() { back(); }

    private void back() {
        if (before != null) mc.options.setCameraType(before);
        before = null;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        boolean held = mc.gui.screen() == null && hold.get().isPressed();
        if (held && before == null) {
            before = mc.options.getCameraType();
            mc.options.setCameraType(side.get() == Side.Front ? CameraType.THIRD_PERSON_FRONT : CameraType.THIRD_PERSON_BACK);
        } else if (!held) back();
    }
}

final class FlightView extends Tweak {
    private final Setting<Boolean> glide = flag("elytra", "While you glide.", true);
    private final Setting<Boolean> ride = flag("riding", "While you ride something.", false);
    private CameraType before;

    FlightView() { super(Visuals.Group.FIRST_PERSON, "flight-view", "Shows you from behind while you glide, and goes back when you land."); }

    @Override public void onDeactivate() { back(); }

    private void back() {
        if (before != null && mc.options.getCameraType() == CameraType.THIRD_PERSON_BACK) mc.options.setCameraType(before);
        before = null;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        boolean now = mc.player != null && (glide.get() && mc.player.isFallFlying() || ride.get() && mc.player.isPassenger());
        if (now && before == null) {
            before = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else if (!now) back();
    }
}

final class SmoothCamera extends Tweak {
    private boolean before;

    SmoothCamera() { super(Visuals.Group.FIRST_PERSON, "smooth-camera", "The camera follows the mouse slowly and evenly, for filming."); }

    @Override public void onActivate() {
        before = mc.options.smoothCamera;
        mc.options.smoothCamera = true;
    }

    @Override public void onDeactivate() { mc.options.smoothCamera = before; }
}

final class HotbarTweaks extends HudTweak {
    HotbarTweaks() { super(HOTBAR, "hotbar", "the hotbar", 0.5f, 1, 0); }
}

final class HeartTweaks extends HudTweak {
    HeartTweaks() { super(HEARTS, "heart-bar", "your hearts", 0.5f, 1, -39); }
}

final class FoodTweaks extends HudTweak {
    FoodTweaks() { super(FOOD, "hunger-bar", "the hunger bar", 0.5f, 1, -39); }
}

final class ArmorTweaks extends HudTweak {
    ArmorTweaks() { super(ARMOR, "armor-bar", "the armor bar", 0.5f, 1, -49); }
}

final class AirTweaks extends HudTweak {
    AirTweaks() { super(AIR, "air-bar", "the bubbles under water", 0.5f, 1, -49); }
}

final class MountTweaks extends HudTweak {
    MountTweaks() { super(MOUNT, "mount-bar", "the hearts of what you ride", 0.5f, 1, -39); }
}

final class XpTweaks extends HudTweak {
    XpTweaks() { super(XP, "experience-bar", "the experience bar and your level", 0.5f, 1, -29); }
}

final class ItemNameTweaks extends HudTweak {
    ItemNameTweaks() { super(ITEM_NAME, "item-name", "the name of what you just took in hand", 0.5f, 1, -59); }
}

final class SubtitleTweaks extends HudTweak {
    SubtitleTweaks() { super(SUBTITLES, "subtitle-box", "the subtitles for sounds", 1, 1, -35); }
}
