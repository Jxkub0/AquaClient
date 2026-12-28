/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.client.renderer.state.level.WeatherRenderState;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.material.FogType;
import org.joml.Vector4f;

/** What the mixins ask for the mods of 1.2.5. Each field is null while its mod is off, and then the answer is the game's own. */
public final class Hooks {
    static CriticalParticles crits;
    static HitSoundTuner hitSound;
    static ShieldOpacity shield;
    static StruckColor struck;
    static ReconnectCountdown reconnect;
    static ShulkerPreview shulkers;
    static MapPreview maps;
    static EffectBars effectBars;
    static GlassDebug debug;
    static ContainerSearch search;
    static TitleCopy copy;
    static TradeComparison trades;
    static BobberOpacity bobber;
    static HungerOutline hunger;
    static HandGroups hands;
    static PerspectiveEasing perspective;
    static FogControl fog;
    static FovScaler fov;
    static FluidClarity fluids;
    static RainMute rainSound;
    static HorizonGlow horizon;
    static PumpkinView pumpkin;
    static DarknessSoftener darkness;
    static PortalWobble portal;
    static UnderwaterOverlay water;
    static BeamStabilizer beams;
    static RainDensity rain;
    static AmbientParticles ambient;
    static BobScaler bob;
    static ShakeScaler shake;
    static StarTwinkle stars;

    public static final RenderStateDataKey<Boolean> STRUCK = RenderStateDataKey.create(() -> "Aqua struck");
    private static boolean handsNow;

    private Hooks() {}

    private static boolean off(Object mod) { return mod == null || Panic.hidden(); }

    // ---- things ----
    /** Called before a thing that somebody picked up leaves the world. */
    public static void took(int thing, int by, int amount) {
        PickupNotifier on = PickupNotifier.live;
        Minecraft mc = Minecraft.getInstance();
        if (on == null || mc.player == null || mc.level == null || by != mc.player.getId()) return;
        Entity what = mc.level.getEntity(thing);
        if (what != null) on.took(what, amount);
    }

    public static boolean ownActionBar() { return ActionBarStyle.live != null && !Panic.hudHidden(); }

    // ---- particles ----
    /** How many of a particle there are to be; 1 for the usual. */
    public static int particles(ParticleOptions options, double x, double y, double z) {
        if (crits == null && rain == null && ambient == null || Panic.hidden()) return 1;
        if (rain != null && rain.leavesOut(options) || ambient != null && ambient.leavesOut(options, x, y, z)) return 0;
        if (!crit(options)) return 1;
        double n = crits.amount.get();
        return (int) n + (Math.random() < n - (int) n ? 1 : 0);
    }

    private static boolean crit(ParticleOptions options) {
        return crits != null && (options.getType() == ParticleTypes.CRIT || options.getType() == ParticleTypes.ENCHANTED_HIT && crits.magic.get());
    }

    /** The color of a spark, or 0. */
    public static int spark(ParticleOptions options) { return crits == null || !crit(options) || !crits.tinted.get() || Panic.hidden() ? 0 : crits.color.get().getPacked() | 0xFF000000; }

    // ---- sounds ----
    private static boolean rain(Identifier id) { return id.getPath().startsWith("weather.rain"); }

    public static boolean mutes(Identifier id) { return !off(rainSound) && rainSound.volume.get() == 0 && rain(id); }

    private static boolean blow(String path) { return path.startsWith("entity.player.attack.") && (hitSound.soft.get() || !path.endsWith("nodamage") && !path.endsWith("weak")); }

    public static float pitch(Identifier id, float vanilla) {
        return hitSound == null || id == null || Panic.hidden() || !blow(id.getPath()) ? vanilla : Math.clamp(vanilla * hitSound.pitch.get().floatValue(), 0.5f, 2);
    }

    public static float volume(Identifier id, float vanilla) {
        if (hitSound == null && rainSound == null && shake == null || id == null || Panic.hidden()) return vanilla;
        String path = id.getPath();
        if (hitSound != null && blow(path)) return Math.clamp(vanilla * hitSound.volume.get().floatValue(), 0, 1);
        if (rainSound != null && rain(id)) return vanilla * rainSound.volume.get() / 100;
        if (shake != null && (path.contains("explode") || path.startsWith("entity.lightning_bolt.") || path.startsWith("entity.ender_dragon."))) return vanilla * shake.rumble.get() / 100;
        return vanilla;
    }

    // ---- first person ----
    public static void hands(boolean now) { handsNow = now; }

    /** How solid the shield in your own hand is, 1 for the usual. */
    public static float shield() {
        if (shield == null || !handsNow || Panic.hidden()) return 1;
        Minecraft mc = Minecraft.getInstance();
        return shield.raised.get() && (mc.player == null || !mc.player.isBlocking()) ? 1 : shield.percent.get() / 100f;
    }

    public static void hold(ItemStack stack, PoseStack pose) {
        if (off(hands)) return;
        HandGroups.Place to = hands.place(stack);
        pose.translate(to.x.get(), to.y.get(), to.z.get());
        float k = to.size.get().floatValue();
        if (k != 1) pose.scale(k, k, k);
    }

    public static float fov(AbstractClientPlayer player, float vanilla) { return off(fov) ? vanilla : fov.scale(player, vanilla); }
    public static float bob(float vanilla) { return off(bob) ? vanilla : vanilla * bob.percent.get() / 100; }
    public static double tilt(double vanilla) { return off(shake) ? vanilla : shake.tilt(vanilla); }
    public static float distance(float whole) { return off(perspective) ? whole : perspective.distance(whole); }
    public static float portal(float vanilla) { return off(portal) ? vanilla : vanilla * portal.portal.get() / 100; }
    public static float nausea(float vanilla) { return off(portal) ? vanilla : vanilla * portal.nausea.get() / 100; }
    public static float veil(float vanilla) { return off(portal) ? vanilla : vanilla * portal.veil.get() / 100; }

    /** True if the mask of the pumpkin was replaced. */
    public static boolean pumpkin(GuiGraphicsExtractor g, Identifier texture) {
        if (off(pumpkin) || !texture.getPath().endsWith("pumpkinblur.png")) return false;
        pumpkin.draw(g);
        return true;
    }

    /** The color of the water in front of your eyes; no alpha at all means that it need not be drawn. */
    public static int water(int color) {
        if (off(water)) return color;
        int alpha = Math.round((color >>> 24) * water.opacity.get() / 100f), c = water.tinted.get() ? Theme.blend(color | 0xFF000000, water.tint.get().getPacked() | 0xFF000000, 0.5f) : color;
        return alpha << 24 | c & 0xFFFFFF;
    }

    // ---- world ----
    /** Which row of the game's overlay picture a hurt thing is drawn with, or -1. */
    public static int flash(LivingEntityRenderState state) { return struck != null && state.hasRedOverlay && !Panic.hidden() && state.getDataOrDefault(STRUCK, false) ? StruckColor.ROW : -1; }

    public static void mark(LivingEntity entity, LivingEntityRenderState state) { if (struck != null) state.setData(STRUCK, struck.hit(entity.getId())); }

    /** 0..1, how solid bobbers are. */
    public static float bobber() { return off(bobber) ? 1 : bobber.percent.get() / 100f; }
    public static float line() { return off(bobber) || !bobber.line.get() ? 1 : bobber.percent.get() / 100f; }

    public static boolean steadyBeam(double blocks) { return !off(beams) && beams.beams.get() && blocks >= beams.far.get(); }
    public static boolean calmPortal(double blocks) { return !off(beams) && beams.portals.get() && blocks >= beams.far.get(); }

    public static void rain(WeatherRenderState state) { if (!off(rain)) rain.thin(state); }

    public static int skyFlash(int left) { return left <= 0 || off(shake) ? left : left > Math.round(2 * (1 - shake.flash.get() / 100f)) ? left : 0; }

    public static float darkness(float vanilla) { return off(darkness) ? vanilla : vanilla * (1 - darkness.pulse.get() / 100f); }

    public static void sky(SkyRenderState state) {
        if (horizon == null && stars == null || Panic.hidden()) return;
        if (horizon != null) horizon.tint(state);
        if (stars != null) stars.light(state);
    }

    public static void fogColor(Vector4f color) {
        if (fog == null && horizon == null || Panic.hidden()) return;
        if (horizon != null) horizon.tint(color);
        if (fog != null && fog.tinted.get()) HorizonGlow.blend(color, fog.tint.get().getPacked(), fog.strength.get().floatValue());
    }

    public static void fog(FogData data, Camera camera) {
        if (fog == null && fluids == null && darkness == null || Panic.hidden()) return;
        FogType in = camera.getFluidInCamera();
        if (fluids != null) fluids.clear(data, in);
        boolean blind = camera.entity() instanceof LivingEntity living && (living.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS) || living.hasEffect(net.minecraft.world.effect.MobEffects.DARKNESS));
        if (blind) {
            if (darkness != null) darkness.soften(data, (LivingEntity) camera.entity());
        } else if (fog != null && in == FogType.NONE) fog.place(data);
    }

    // ---- windows ----
    public static java.util.List<Component> tooltip(ItemStack stack, java.util.List<Component> lines) { return Tip.apply(stack, lines); }

    public static TooltipComponent picture(ItemStack stack) {
        if (shulkers == null && maps == null || Panic.hidden() || Shots.hiding()) return null;
        TooltipComponent picture = shulkers == null ? null : shulkers.picture(stack);
        return picture == null && maps != null ? maps.picture(stack) : picture;
    }

    public static void effect(GuiGraphicsExtractor g, MobEffectInstance effect, int x, int y, int w) { if (effectBars != null) effectBars.draw(g, effect, x, y, w); }

    public static boolean debug() { return debug != null && debug.replaces(); }
    public static void debug(GuiGraphicsExtractor g, boolean left) { debug.draw(g, left); }

    public static EditBox searchField(Screen screen) { return search == null ? null : search.open(screen); }
    public static boolean key(Screen screen, KeyEvent event) { return search != null && !Panic.hidden() && search.key(screen, event); }
    public static boolean click(Screen screen, MouseButtonEvent event) {
        if (search != null) search.clicked(event);
        return copy != null && copy.click(screen, event);
    }

    public static void trade(GuiGraphicsExtractor g, MerchantOffer offer, int x, int y) { if (trades != null) trades.row(g, offer, x, y); }

    public static void over(GuiGraphicsExtractor g, Screen screen) { if (reconnect != null) reconnect.draw(g, screen); }
}
