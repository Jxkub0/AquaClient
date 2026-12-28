/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.util.List;
import java.util.Set;
import meteordevelopment.meteorclient.events.game.ChangePerspectiveEvent;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.client.renderer.state.level.WeatherRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.HitResult;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** The twenty camera and atmosphere mods of 1.2.5. */
final class CameraSet {
    private CameraSet() {}

    static List<Visual> all() {
        return List.of(new BobberOpacity(), new HungerOutline(), new HandGroups(), new FocusVignette(), new PerspectiveEasing(), new FogControl(), new FovScaler(), new FluidClarity(),
            new RainMute(), new HorizonGlow(), new PumpkinView(), new DarknessSoftener(), new PortalWobble(), new UnderwaterOverlay(), new BeamStabilizer(), new RainDensity(),
            new AmbientParticles(), new BobScaler(), new ShakeScaler(), new StarTwinkle());
    }
}

final class BobberOpacity extends Tweak {
    final Setting<Integer> percent = count("opacity", "How solid the bobber is. 0 is invisible.", 40, 0, 100);
    final Setting<Boolean> line = flag("line", "Fade the line along with it.", false);

    BobberOpacity() { super(Visuals.Group.WORLD, "bobber-opacity", "Fades fishing bobbers, down to nothing."); }

    @Override public void onActivate() { Hooks.bobber = this; }
    @Override public void onDeactivate() { Hooks.bobber = null; }
}

/** A frame on the hunger bar around as much of it as your saturation covers. */
final class HungerOutline extends Tweak {
    enum Mode { Color, Inverse }

    private final Setting<Mode> mode = choice("mode", "A color of yours, or the opposite of whatever is behind it.", Mode.Color);
    private final Setting<SettingColor> color = color("color", "That color.", new SettingColor(255, 214, 90));
    private final Setting<Double> opacity = number("opacity", "How strong the color is.", 0.9, 0.1, 1);

    HungerOutline() { super(Visuals.Group.HUD, "hunger-outline", "Frames your saturation on the hunger bar, in a color of your choice or in inverse contrast."); }

    @Override public void onActivate() { Hooks.hunger = this; }
    @Override public void onDeactivate() { Hooks.hunger = null; }

    void draw(GuiGraphicsExtractor g) {
        if (Panic.hudHidden() || Shots.hiding() || mc.player == null || mc.gameMode == null || !mc.gameMode.canHurtPlayer() || mc.player.getVehicle() instanceof LivingEntity) return;
        int w = Math.round(Math.clamp(mc.player.getFoodData().getSaturationLevel(), 0, 20) * 4), right = g.guiWidth() / 2 + 91, y = g.guiHeight() - 39;
        if (w < 2) return;
        if (mode.get() == Mode.Color) {
            SlotMods.GLASS.g = g;
            SlotMods.GLASS.box(right - w - 1, y - 1, w + 2, 11, 3, 0, Theme.alpha(color.get().getPacked(), opacity.get().floatValue()));
            return;
        }
        int x0 = right - w - 1, x1 = right + 1;
        g.fill(RenderPipelines.GUI_INVERT, x0, y - 1, x1, y, -1);
        g.fill(RenderPipelines.GUI_INVERT, x0, y + 9, x1, y + 10, -1);
        g.fill(RenderPipelines.GUI_INVERT, x0, y, x0 + 1, y + 9, -1);
        g.fill(RenderPipelines.GUI_INVERT, x1 - 1, y, x1, y + 9, -1);
    }
}

/** Where the hand and what is in it sit, for one group of things at a time. */
final class HandGroups extends Tweak {
    static final class Place {
        final Setting<Double> x, y, z, size;

        Place(HandGroups of, String name, String what) {
            x = of.number(name + "-x", "Moves " + what + " sideways.", 0, -1, 1);
            y = of.number(name + "-y", "Moves " + what + " up or down.", 0, -1, 1);
            z = of.number(name + "-z", "Moves " + what + " closer or away.", 0, -1, 1);
            size = of.number(name + "-size", "How large it is.", 1, 0.3, 2);
        }
    }

    private final Place hand = new Place(this, "hand", "your empty hand"), swords = new Place(this, "swords", "swords"), potions = new Place(this, "potions", "potions"),
        food = new Place(this, "food", "food"), others = new Place(this, "others", "everything else");

    HandGroups() { super(Visuals.Group.FIRST_PERSON, "hand-groups", "Moves and resizes your empty hand, swords, potions, food and all else, each on its own."); }

    @Override public void onActivate() { Hooks.hands = this; }
    @Override public void onDeactivate() { Hooks.hands = null; }

    Place place(ItemStack stack) {
        return stack.isEmpty() ? hand : stack.is(ItemTags.SWORDS) ? swords : stack.has(DataComponents.POTION_CONTENTS) ? potions : stack.has(DataComponents.FOOD) ? food : others;
    }
}

/** Darker edges that grow stronger when you look at something close, like a lens that focuses. */
final class FocusVignette extends ScreenMod {
    private final Setting<Double> opacity = number("opacity", "How dark the edges get.", 0.5, 0.05, 1);
    private final Setting<Double> radius = number("radius", "How far in they reach.", 0.45, 0.1, 1);
    private final Setting<Boolean> focus = flag("focus", "Stronger for close things, weaker for a wide view.", true);
    private final Setting<SettingColor> color = color("color", "Color of the edges.", new SettingColor(4, 8, 16));
    private float near;
    private long before;

    FocusVignette() { super(Visuals.Group.ATMOSPHERE, "focus-vignette", "Soft cinematic edges that close in when you look at something near."); }

    @Override void paint(Glass p, float w, float h) {
        long now = System.nanoTime();
        float ms = Math.min(100, (now - before) / 1e6f);
        before = now;
        HitResult hit = mc.hitResult;
        near = Glass.ease(near, !focus.get() || hit != null && hit.getType() != HitResult.Type.MISS ? 1 : 0.35f, ms / 3);
        float deep = h * radius.get().floatValue(), a = opacity.get().floatValue() * near;
        int c = color.get().getPacked();
        // Two of them, one in the other, fall off softer than one.
        p.vignette(w, h, deep, Theme.alpha(c, a * 0.6f));
        p.vignette(w, h, deep * 0.5f, Theme.alpha(c, a * 0.6f));
    }
}

final class PerspectiveEasing extends Tweak {
    private final Setting<Double> time = number("seconds", "How long the camera takes.", 0.3, 0.05, 1.5);
    private long since;
    private float from = 1, now = 1;
    /** On its way back into your eyes. */
    private boolean leaving;

    PerspectiveEasing() { super(Visuals.Group.FIRST_PERSON, "perspective-easing", "The camera glides out and back in when you change the perspective."); }

    @Override public void onActivate() {
        leaving = false;
        since = 0;
        now = 1;
        Hooks.perspective = this;
    }

    @Override public void onDeactivate() {
        Hooks.perspective = null;
        now = 0;
        if (leaving) mc.options.setCameraType(CameraType.FIRST_PERSON);
        leaving = false;
    }

    @EventHandler
    private void onChange(ChangePerspectiveEvent event) {
        if (hidden() || mc.player == null) return;
        CameraType old = mc.options.getCameraType();
        if (event.perspective == CameraType.FIRST_PERSON && !old.isFirstPerson() && !(leaving && now <= 0.02f)) {
            // The game changes over once the camera has arrived.
            event.cancel();
            if (!leaving) start(true, now);
        } else if (event.perspective != old && !leaving) start(false, old.isFirstPerson() ? 0 : 0.35f);
    }

    private void start(boolean back, float at) {
        leaving = back;
        from = at;
        since = System.nanoTime();
    }

    float distance(float whole) {
        if (since == 0) return whole;
        float t = (float) Math.min(1, (System.nanoTime() - since) / 1e9 / time.get()), eased = 1 - (1 - t) * (1 - t) * (1 - t);
        now = from + ((leaving ? 0 : 1) - from) * eased;
        if (t >= 1) {
            since = 0;
            if (leaving) mc.execute(() -> {
                if (!leaving) return;
                now = 0;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                leaving = false;
                now = 1;
            });
        }
        return whole * now;
    }
}

final class FogControl extends Tweak {
    final Setting<Integer> distance = count("distance", "Where the fog ends, in percent of your render distance.", 80, 10, 300);
    final Setting<Double> softness = number("softness", "How long the way into the fog is. 0 is a wall.", 0.6, 0, 1);
    final Setting<Boolean> tinted = flag("tinted", "Give the fog a color.", true);
    final Setting<SettingColor> tint = color("tint", "That color.", new SettingColor(120, 175, 215));
    final Setting<Double> strength = number("tint-strength", "How much of it.", 0.35, 0, 1);

    FogControl() { super(Visuals.Group.ATMOSPHERE, "fog-control", "How far away the fog is, how soft, and what color it has."); }

    @Override public void onActivate() { Hooks.fog = this; }
    @Override public void onDeactivate() { Hooks.fog = null; }

    void place(FogData fog) {
        float end = fog.renderDistanceEnd * distance.get() / 100f, start = end * (1 - softness.get().floatValue() * 0.9f);
        if (distance.get() <= 100) {
            fog.renderDistanceEnd = end;
            fog.renderDistanceStart = Math.min(start, end - 1);
        }
        // Rain and biomes have fog of their own; the distance holds for that, too.
        fog.environmentalEnd = distance.get() > 100 ? Math.max(fog.environmentalEnd, end) : Math.min(fog.environmentalEnd, Math.max(end, 8));
        fog.environmentalStart = Math.min(distance.get() > 100 ? Math.max(fog.environmentalStart, start) : fog.environmentalStart, fog.environmentalEnd - 1);
    }
}

final class FovScaler extends Tweak {
    private final Setting<Integer> moving = count("movement", "How much sprinting, flying and speed change the view, in percent.", 40, 0, 100);
    private final Setting<Integer> bow = count("bow", "How much a drawn bow zooms in, in percent.", 100, 0, 100);

    FovScaler() { super(Visuals.Group.FIRST_PERSON, "fov-scaler", "How strongly sprinting, speed potions and bows change the field of view."); }

    @Override public void onActivate() { Hooks.fov = this; }
    @Override public void onDeactivate() { Hooks.fov = null; }

    float scale(AbstractClientPlayer player, float vanilla) {
        if (player.isScoping()) return vanilla;
        float drawn = 1;
        if (player.isUsingItem() && player.getUseItem().getItem() instanceof BowItem) {
            float t = Math.min(1, player.getTicksUsingItem() / 20f);
            drawn = 1 - t * t * 0.15f * mc.options.fovEffectScale().get().floatValue();
        }
        return (1 + (vanilla / drawn - 1) * moving.get() / 100f) * (1 + (drawn - 1) * bow.get() / 100f);
    }
}

final class FluidClarity extends Tweak {
    private final Setting<Integer> water = count("water", "How much clearer water is, in percent.", 50, 0, 100);
    private final Setting<Integer> lava = count("lava", "How much clearer lava is, in percent.", 25, 0, 100);

    FluidClarity() { super(Visuals.Group.ATMOSPHERE, "fluid-clarity", "Thinner fog under water and in lava."); }

    @Override public void onActivate() { Hooks.fluids = this; }
    @Override public void onDeactivate() { Hooks.fluids = null; }

    void clear(FogData fog, FogType in) {
        float t = (in == FogType.WATER ? water.get() : in == FogType.LAVA ? lava.get() : 0) / 100f;
        if (t <= 0) return;
        // Lava only opens up to a few blocks: it is a comfort and no window.
        float far = in == FogType.LAVA ? 12 : Math.max(fog.environmentalEnd, fog.renderDistanceEnd);
        fog.environmentalStart += (far * 0.35f - fog.environmentalStart) * t;
        fog.environmentalEnd += (far - fog.environmentalEnd) * t;
        fog.skyEnd = fog.cloudEnd = fog.environmentalEnd;
    }
}

final class RainMute extends Tweak {
    final Setting<Integer> volume = count("volume", "How loud rain still is, in percent.", 0, 0, 100);

    RainMute() { super(Visuals.Group.ATMOSPHERE, "rain-mute", "Mutes rain, and nothing else."); }

    @Override public void onActivate() { Hooks.rainSound = this; }
    @Override public void onDeactivate() { Hooks.rainSound = null; }
}

final class HorizonGlow extends Tweak {
    private final Setting<Double> strength = number("strength", "How strong the glow is.", 0.35, 0.05, 1);
    private final Setting<Boolean> accent = flag("theme-color", "Use the accent of your theme.", true);
    private final Setting<SettingColor> color = color("color", "The color without that.", CYAN);
    private final Vector4f glow = new Vector4f();
    private final Vector3f sky = new Vector3f();

    HorizonGlow() { super(Visuals.Group.ATMOSPHERE, "horizon-glow", "A soft glow on the horizon in the color of your theme."); }

    @Override public void onActivate() { Hooks.horizon = this; }
    @Override public void onDeactivate() { Hooks.horizon = null; }

    private int color() { return accent.get() ? Theme.accent() : color.get().getPacked(); }

    void tint(SkyRenderState state) {
        if (state.skyColor == null || state.sunriseAndSunsetColor == null) return;
        int c = color();
        float a = strength.get().floatValue(), r = (c >> 16 & 255) / 255f, g = (c >> 8 & 255) / 255f, b = (c & 255) / 255f;
        glow.set(state.sunriseAndSunsetColor);
        // A sunset keeps some of its own colors.
        float own = Math.min(1, glow.w) * 0.5f;
        glow.set(r + (glow.x - r) * own, g + (glow.y - g) * own, b + (glow.z - b) * own, Math.max(glow.w, a * 0.8f));
        state.sunriseAndSunsetColor = glow;
        sky.set(state.skyColor).lerp(new Vector3f(r, g, b), a * 0.12f);
        state.skyColor = sky;
    }

    void tint(Vector4f fog) { blend(fog, color(), strength.get().floatValue() * 0.3f); }

    static void blend(Vector4f into, int c, float t) {
        // As dark as it was: a glow at night does not light up the land.
        float light = Math.max(into.x, Math.max(into.y, into.z));
        into.x += ((c >> 16 & 255) / 255f * light - into.x) * t;
        into.y += ((c >> 8 & 255) / 255f * light - into.y) * t;
        into.z += ((c & 255) / 255f * light - into.z) * t;
    }
}

final class PumpkinView extends Tweak {
    enum Look { Frost, Nothing }

    private final Setting<Look> look = choice("look", "A frosted edge instead, or nothing at all.", Look.Frost);

    PumpkinView() { super(Visuals.Group.FIRST_PERSON, "pumpkin-view", "Takes the dark mask of a carved pumpkin out of your view."); }

    @Override public void onActivate() { Hooks.pumpkin = this; }
    @Override public void onDeactivate() { Hooks.pumpkin = null; }

    void draw(GuiGraphicsExtractor g) {
        if (look.get() == Look.Nothing) return;
        SlotMods.GLASS.g = g;
        SlotMods.GLASS.vignette(g.guiWidth(), g.guiHeight(), g.guiHeight() * 0.16f, 0x59FFB066);
        SlotMods.GLASS.box(1.5f, 1.5f, g.guiWidth() - 3, g.guiHeight() - 3, 9, 0, 0x59FFE0BC);
    }
}

final class DarknessSoftener extends Tweak {
    final Setting<Integer> pulse = count("darkness", "How much weaker the pulsing of Darkness is, in percent.", 50, 0, 80);
    private final Setting<Integer> blind = count("fog", "How much further you see with Blindness and Darkness, in percent.", 30, 0, 60);

    DarknessSoftener() { super(Visuals.Group.ATMOSPHERE, "darkness-softener", "Easier on the eyes: Blindness and Darkness are a little less dark."); }

    @Override public void onActivate() { Hooks.darkness = this; }
    @Override public void onDeactivate() { Hooks.darkness = null; }

    void soften(FogData fog, LivingEntity entity) {
        if (!entity.hasEffect(MobEffects.BLINDNESS) && !entity.hasEffect(MobEffects.DARKNESS)) return;
        // A few blocks more, whatever the render distance.
        float more = 1 + blind.get() / 100f;
        fog.environmentalStart *= more;
        fog.environmentalEnd *= more;
        fog.skyEnd *= more;
        fog.cloudEnd *= more;
    }
}

final class PortalWobble extends Tweak {
    final Setting<Integer> portal = count("portal", "How much a portal bends the view, in percent.", 20, 0, 100);
    final Setting<Integer> nausea = count("nausea", "How much Nausea bends it, in percent.", 100, 0, 100);
    final Setting<Integer> veil = count("overlay", "How strong the purple veil of a portal is, in percent.", 60, 0, 100);

    PortalWobble() { super(Visuals.Group.FIRST_PERSON, "portal-wobble", "Less bending of the view in Nether portals, or none."); }

    @Override public void onActivate() { Hooks.portal = this; }
    @Override public void onDeactivate() { Hooks.portal = null; }
}

final class UnderwaterOverlay extends Tweak {
    final Setting<Integer> opacity = count("opacity", "How strong the picture of water over your view is, in percent.", 25, 0, 100);
    final Setting<Boolean> tinted = flag("tinted", "Tint it.", false);
    final Setting<SettingColor> tint = color("tint", "That color.", CYAN);

    UnderwaterOverlay() { super(Visuals.Group.FIRST_PERSON, "underwater-overlay", "Thins out the water in front of your eyes while you dive."); }

    @Override public void onActivate() { Hooks.water = this; }
    @Override public void onDeactivate() { Hooks.water = null; }
}

final class BeamStabilizer extends Tweak {
    final Setting<Integer> far = count("beyond", "From how many blocks away.", 32, 0, 256);
    final Setting<Boolean> beams = flag("beacon-beams", "Hold beams still, and never thinner than a pixel or two.", true);
    final Setting<Boolean> portals = flag("end-portals", "Give far end portals an even surface instead of the flickering stars.", true);

    BeamStabilizer() { super(Visuals.Group.WORLD, "beam-stabilizer", "Far beacon beams and end portals stop shimmering."); }

    @Override public void onActivate() { Hooks.beams = this; }
    @Override public void onDeactivate() { Hooks.beams = null; }
}

final class RainDensity extends Tweak {
    private final Setting<Integer> percent = count("percent", "How much of the rain and snow is drawn.", 40, 0, 100);

    RainDensity() { super(Visuals.Group.ATMOSPHERE, "rain-density", "Thinner rain and snow. Helps slow computers in a storm."); }

    @Override public void onActivate() { Hooks.rain = this; }
    @Override public void onDeactivate() { Hooks.rain = null; }

    private boolean drops(int x, int z) {
        int h = x * 0x1F1F1F1F ^ z * 0x2C1B3C6D;
        h ^= h >>> 15;
        h *= 0x297A2D39;
        return Math.floorMod(h ^ h >>> 15, 100) >= percent.get();
    }

    /** Always the same columns, so that nothing flickers. */
    void thin(WeatherRenderState state) {
        state.rainColumns.removeIf(c -> drops(c.x(), c.z()));
        state.snowColumns.removeIf(c -> drops(c.x(), c.z()));
    }

    /** The splashes on the ground. */
    boolean leavesOut(ParticleOptions options) { return options.getType() == ParticleTypes.RAIN && Math.random() * 100 >= percent.get(); }
}

final class AmbientParticles extends Tweak {
    private static final Set<ParticleType<?>> AMBIENT = Set.of(ParticleTypes.ASH, ParticleTypes.WHITE_ASH, ParticleTypes.CRIMSON_SPORE, ParticleTypes.WARPED_SPORE, ParticleTypes.SPORE_BLOSSOM_AIR,
        ParticleTypes.FALLING_SPORE_BLOSSOM, ParticleTypes.MYCELIUM, ParticleTypes.UNDERWATER, ParticleTypes.CHERRY_LEAVES, ParticleTypes.PALE_OAK_LEAVES, ParticleTypes.RED_POPLAR_LEAVES,
        ParticleTypes.ORANGE_POPLAR_LEAVES, ParticleTypes.YELLOW_POPLAR_LEAVES, ParticleTypes.TINTED_LEAVES, ParticleTypes.FIREFLY, ParticleTypes.DUST_PLUME, ParticleTypes.FALLING_DUST);
    private final Setting<Integer> far = count("distance", "None further away than this, in blocks.", 10, 0, 32);
    private final Setting<Integer> percent = count("percent", "How many of the near ones are left.", 60, 0, 100);

    AmbientParticles() { super(Visuals.Group.ATMOSPHERE, "ambient-particles", "Fewer spores, ash, leaves and dust in the air, and none far away. Saves time on slow computers."); }

    @Override public void onActivate() { Hooks.ambient = this; }
    @Override public void onDeactivate() { Hooks.ambient = null; }

    boolean leavesOut(ParticleOptions options, double x, double y, double z) {
        if (!AMBIENT.contains(options.getType())) return false;
        return Math.random() * 100 >= percent.get() || mc.player != null && mc.player.distanceToSqr(x, y, z) > (double) far.get() * far.get();
    }
}

final class BobScaler extends Tweak {
    final Setting<Integer> percent = count("percent", "How much the view bobs while you walk.", 40, 0, 100);

    BobScaler() { super(Visuals.Group.FIRST_PERSON, "bob-scaler", "Less view bobbing, to the percent, instead of only on or off."); }

    @Override public void onActivate() { Hooks.bob = this; }
    @Override public void onDeactivate() { Hooks.bob = null; }
}

final class ShakeScaler extends Tweak {
    private final Setting<Integer> shake = count("shake", "How far explosions tilt the camera, in percent.", 20, 0, 100);
    final Setting<Integer> flash = count("lightning", "How much lightning lights up the sky, in percent.", 50, 0, 100);
    final Setting<Integer> rumble = count("rumble", "How loud explosions, thunder and dragons are, in percent.", 60, 0, 100);
    private volatile long boom;

    ShakeScaler() { super(Visuals.Group.FIRST_PERSON, "shake-scaler", "Tones down explosions, lightning and dragons: the tilt of the camera, the flash and the rumble."); }

    @Override public void onActivate() {
        boom = 0;
        Hooks.shake = this;
    }

    @Override public void onDeactivate() { Hooks.shake = null; }

    /** On the network thread. */
    @EventHandler
    private void onPacket(PacketEvent.Receive event) {
        if (event.packet instanceof ClientboundExplodePacket packet && mc.player != null && packet.center().distanceTo(mc.player.position()) < 24) boom = System.nanoTime();
    }

    /** Only what follows an explosion near you; other hits tilt as ever. */
    double tilt(double vanilla) { return boom != 0 && System.nanoTime() - boom < 1_500_000_000L ? vanilla * shake.get() / 100 : vanilla; }
}

final class StarTwinkle extends Tweak {
    private final Setting<Double> boost = number("brightness", "How much brighter the stars are.", 0.35, 0, 1);
    private final Setting<Double> twinkle = number("twinkle", "How much they twinkle. The Lite glass quality holds them still.", 0.25, 0, 0.6);

    StarTwinkle() { super(Visuals.Group.ATMOSPHERE, "star-twinkle", "Brighter stars that twinkle softly on clear nights."); }

    @Override public void onActivate() { Hooks.stars = this; }
    @Override public void onDeactivate() { Hooks.stars = null; }

    void light(SkyRenderState state) {
        if (state.starBrightness <= 0.01f) return;
        double t = System.nanoTime() / 1e9, wave = 0;
        // Slow waves that never line up look like the air moving.
        if (Quality.level() != Config.GlassQuality.LITE && !Quality.dropped() && !Glass.still()) wave = (Math.sin(t * 2.3) + Math.sin(t * 3.7 + 1) + Math.sin(t * 5.9 + 2)) / 3 * twinkle.get();
        // Clouds of a storm cover them as before: the game takes the rain off afterwards.
        state.starBrightness = (float) Math.clamp(state.starBrightness * (1 + boost.get()) * (1 + wave), 0, 1);
    }
}
