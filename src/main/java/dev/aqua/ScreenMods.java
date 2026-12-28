/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import dev.aqua.n55.WorldProjection;
import it.unimi.dsi.fastutil.ints.Int2FloatOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import meteordevelopment.meteorclient.events.entity.player.AttackEntityEvent;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector4f;

/** Paints over the screen, below the HUD. Nobody asks for it while it is off: the list only holds what is on. */
abstract class ScreenMod extends Tweak {
    private static final Glass GLASS = new Glass();
    private static ScreenMod[] on = {};

    ScreenMod(Visuals.Group group, String name, String description) { super(group, name, description); }

    @Override public void onActivate() {
        ScreenMod[] more = java.util.Arrays.copyOf(on, on.length + 1);
        more[on.length] = this;
        on = more;
    }

    @Override public void onDeactivate() { on = java.util.Arrays.stream(on).filter(m -> m != this).toArray(ScreenMod[]::new); }

    /** The screen is w wide and h high in menu units. */
    abstract void paint(Glass p, float w, float h);

    static void draw(GuiGraphicsExtractor graphics) {
        if (on.length == 0 || hidden() || Shots.hiding() || net.minecraft.client.Minecraft.getInstance().player == null) return;
        float scale = Math.min(graphics.guiWidth() / 1288f, graphics.guiHeight() / 724f);
        GLASS.g = graphics;
        graphics.pose().pushMatrix();
        graphics.pose().scale(scale, scale);
        for (ScreenMod mod : on) mod.paint(GLASS, graphics.guiWidth() / scale, graphics.guiHeight() / scale);
        graphics.pose().popMatrix();
    }

    static List<Visual> all() {
        return List.of(new HitMarker(), new HitSound(), new DamageNumbers(), new HitDirection(), new Letterbox(), new SoftVignette(), new ScreenTint(), new SpeedLines());
    }
}

final class HitMarker extends ScreenMod {
    private final Setting<SettingColor> color = color("color", "Color of the marker.", ICE);
    private final Setting<SettingColor> last = color("kill-color", "Color for the hit that finished something off.", new SettingColor(255, 120, 130));
    private final Setting<Double> size = number("size", "How large it is.", 1, 0.5, 3);
    private final Setting<Double> stay = number("duration", "Seconds until it is gone.", 0.35, 0.1, 1.5);
    private LivingEntity target;
    private long at;

    HitMarker() { super(Visuals.Group.WORLD, "hit-marker", "Four short strokes around the crosshair when you hit something."); }

    @Override public void onDeactivate() {
        super.onDeactivate();
        target = null;
    }

    @EventHandler
    private void onHit(AttackEntityEvent event) {
        if (!(event.entity instanceof LivingEntity hit)) return;
        target = hit;
        at = System.nanoTime();
    }

    @Override void paint(Glass p, float w, float h) {
        if (target == null) return;
        float t = (System.nanoTime() - at) / 1e9f / stay.get().floatValue();
        if (t >= 1) {
            target = null;
            return;
        }
        int c = Theme.alpha((target.isDeadOrDying() ? last : color).get().getPacked(), 1 - t * t);
        float k = size.get().floatValue(), in = (6 + 4 * t) * k, out = in + 6 * k, x = w / 2, y = h / 2;
        for (int sx = -1; sx <= 1; sx += 2) for (int sy = -1; sy <= 1; sy += 2) p.stroke(x + sx * in, y + sy * in, x + sx * out, y + sy * out, 1.6f * k, c);
    }
}

final class HitSound extends Tweak {
    enum Sound {
        Chime(SoundEvents.AMETHYST_BLOCK_CHIME), Ding(SoundEvents.ARROW_HIT_PLAYER), Orb(SoundEvents.EXPERIENCE_ORB_PICKUP), Bell(SoundEvents.NOTE_BLOCK_BELL.value()), Click(SoundEvents.NOTE_BLOCK_HAT.value());

        final SoundEvent event;

        Sound(SoundEvent event) { this.event = event; }
    }

    private final Setting<Sound> sound = choice("sound", "What you hear.", Sound.Chime);
    private final Setting<Double> volume = number("volume", "How loud it is.", 0.6, 0.05, 1);
    private final Setting<Double> pitch = number("pitch", "How high it is.", 1.4, 0.5, 2);

    HitSound() { super(Visuals.Group.WORLD, "hit-sound", "A sound of your choice when you hit something. Only you hear it."); }

    @EventHandler
    private void onHit(AttackEntityEvent event) {
        if (event.entity instanceof LivingEntity && !hidden())
            mc.getSoundManager().play(SimpleSoundInstance.forUI(sound.get().event, pitch.get().floatValue(), volume.get().floatValue()));
    }
}

/** How much health things around you lose or win back, as numbers that float up. */
final class DamageNumbers extends ScreenMod {
    private record Number(double x, double y, double z, String text, boolean heals, long born) {}

    private final Setting<SettingColor> hurt = color("damage-color", "Color for lost health.", new SettingColor(255, 120, 130));
    private final Setting<SettingColor> heal = color("healing-color", "Color for health won back.", new SettingColor(110, 235, 150));
    private final Setting<Boolean> healing = flag("healing", "Health won back, too.", true);
    private final Setting<Double> size = number("size", "How large the numbers are.", 1, 0.5, 3);
    private final Setting<Double> stay = number("duration", "Seconds until they are gone.", 1.1, 0.3, 4);
    private final Setting<Integer> far = count("range", "How far around you, in blocks.", 24, 4, 64);
    private final Int2FloatOpenHashMap known = new Int2FloatOpenHashMap(), fresh = new Int2FloatOpenHashMap();
    private final List<Number> numbers = new ArrayList<>();
    private final Vector4f clip = new Vector4f();
    private Object level;

    DamageNumbers() { super(Visuals.Group.WORLD, "damage-numbers", "Numbers float up from whatever gets hurt."); }

    @Override public void onDeactivate() {
        super.onDeactivate();
        known.clear();
        numbers.clear();
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.level == null || mc.player == null) return;
        if (level != mc.level) known.clear();
        level = mc.level;
        long now = System.nanoTime();
        numbers.removeIf(n -> now - n.born > stay.get() * 1e9);
        fresh.clear();
        double reach = far.get() * (double) far.get();
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e == mc.player || !(e instanceof LivingEntity living) || e.distanceToSqr(mc.player) > reach || e.isInvisible()) continue;
            float has = living.getHealth(), had = known.getOrDefault(e.getId(), has);
            fresh.put(e.getId(), has);
            if (Math.abs(has - had) < 0.05f || has > had && !healing.get() || numbers.size() > 60) continue;
            numbers.add(new Number(e.getX() + Motes.spread(0.3), e.getY() + e.getBbHeight() * 0.8, e.getZ() + Motes.spread(0.3), Readouts.say("%+.1f", has - had), has > had, now));
        }
        known.clear();
        known.putAll(fresh);
    }

    @Override void paint(Glass p, float w, float h) {
        if (numbers.isEmpty()) return;
        long now = System.nanoTime();
        WorldProjection.capture(mc.gameRenderer.gameRenderState().levelRenderState.cameraRenderState);
        for (Number n : numbers) {
            float t = (float) ((now - n.born) / 1e9 / stay.get());
            if (t >= 1) continue;
            WorldProjection.toClip(n.x, n.y + 0.9 * (1 - (1 - t) * (1 - t)), n.z, clip);
            if (clip.w < 0.1f) continue;
            float x = (clip.x / clip.w + 1) / 2 * w, y = (1 - clip.y / clip.w) / 2 * h, px = Math.clamp(90 / clip.w, 9, 26) * size.get().floatValue();
            HudOverlay.text(p, n.text, x - p.textWidth(n.text, px) / 2, y, px, Theme.alpha((n.heals ? heal : hurt).get().getPacked(), Math.min(1, (1 - t) * 2)));
        }
    }
}

/** A glowing arc on the side a hit came from. */
final class HitDirection extends ScreenMod {
    private record Hit(Vec3 from, long at) {}

    private final Setting<SettingColor> color = color("color", "Color of the arc.", new SettingColor(255, 110, 120));
    private final Setting<Integer> radius = count("radius", "How far from the middle of the screen.", 70, 30, 250);
    private final Setting<Double> stay = number("duration", "Seconds until it is gone.", 1.2, 0.3, 4);
    private final List<Hit> hits = new ArrayList<>();

    HitDirection() { super(Visuals.Group.WORLD, "hit-direction", "Shows from which side you were hit."); }

    @Override public void onDeactivate() {
        super.onDeactivate();
        hits.clear();
    }

    /** On the network thread. */
    @EventHandler
    private void onPacket(PacketEvent.Receive event) {
        if (event.packet instanceof ClientboundDamageEventPacket packet) mc.execute(() -> hurt(packet));
    }

    private void hurt(ClientboundDamageEventPacket packet) {
        if (!isActive() || mc.player == null || mc.level == null || packet.entityId() != mc.player.getId()) return;
        Entity by = mc.level.getEntity(packet.sourceDirectId() >= 0 ? packet.sourceDirectId() : packet.sourceCauseId());
        Vec3 from = packet.sourcePosition().orElse(by == null || by == mc.player ? null : by.position());
        if (from == null) return;
        if (hits.size() > 5) hits.removeFirst();
        hits.add(new Hit(from, System.nanoTime()));
    }

    @Override void paint(Glass p, float w, float h) {
        if (hits.isEmpty()) return;
        long now = System.nanoTime();
        hits.removeIf(hit -> now - hit.at > stay.get() * 1e9);
        for (Hit hit : hits) {
            float t = (float) ((now - hit.at) / 1e9 / stay.get()), r = radius.get();
            double yaw = Math.toDegrees(Math.atan2(mc.player.getX() - hit.from.x, hit.from.z - mc.player.getZ())), middle = Math.toRadians(yaw - mc.gameRenderer.mainCamera().yRot());
            for (int i = -6; i < 6; i++) {
                double a = middle + i * 0.07, b = a + 0.07;
                p.stroke(w / 2 + (float) Math.sin(a) * r, h / 2 - (float) Math.cos(a) * r, w / 2 + (float) Math.sin(b) * r, h / 2 - (float) Math.cos(b) * r, 4 - Math.abs(i + 0.5f) * 0.45f,
                    Theme.alpha(color.get().getPacked(), (1 - t) * (1 - Math.abs(i + 0.5f) / 7)));
            }
        }
    }
}

final class Letterbox extends ScreenMod {
    private final Setting<Double> height = number("height", "How much of the screen each bar takes.", 0.1, 0.02, 0.3);
    private final Setting<Double> strength = number("strength", "How dark the bars are.", 1, 0.2, 1);
    private float shown;
    private long last;

    Letterbox() { super(Visuals.Group.FIRST_PERSON, "cinema-bars", "Dark bars above and below, as in the cinema."); }

    @Override public void onActivate() {
        super.onActivate();
        shown = 0;
        last = System.nanoTime();
    }

    @Override void paint(Glass p, float w, float h) {
        long now = System.nanoTime();
        shown = Glass.ease(shown, 1, Math.min(100, (now - last) / 1e6f) * 0.5f);
        last = now;
        int high = Math.round(h * height.get().floatValue() * shown), c = Theme.alpha(0xFF000000, strength.get().floatValue());
        p.fill(0, 0, (int) Math.ceil(w), high, c);
        p.fill(0, (int) Math.floor(h) - high, (int) Math.ceil(w), (int) Math.ceil(h), c);
    }
}

final class SoftVignette extends ScreenMod {
    private final Setting<SettingColor> color = color("color", "Color of the edges.", new SettingColor(4, 10, 22));
    private final Setting<Double> strength = number("strength", "How strong it is.", 0.5, 0.05, 1);
    private final Setting<Double> depth = number("depth", "How far it reaches in.", 0.5, 0.1, 1);

    SoftVignette() { super(Visuals.Group.FIRST_PERSON, "soft-vignette", "Softly darkens the edges of the screen, like a lens."); }

    @Override void paint(Glass p, float w, float h) {
        p.vignette(w, h, Math.min(w, h) * depth.get().floatValue() / 2, Theme.alpha(color.get().getPacked(), strength.get().floatValue()));
    }
}

final class ScreenTint extends ScreenMod {
    private final Setting<SettingColor> color = color("color", "Color over the world.", CYAN);
    private final Setting<Double> strength = number("strength", "How strong it is.", 0.08, 0.01, 0.5);

    ScreenTint() { super(Visuals.Group.FIRST_PERSON, "screen-tint", "A thin wash of color over the world."); }

    @Override void paint(Glass p, float w, float h) { p.fill(0, 0, (int) Math.ceil(w), (int) Math.ceil(h), Theme.alpha(color.get().getPacked(), strength.get().floatValue())); }
}

/** Streaks at the edges of the screen while you are fast. */
final class SpeedLines extends ScreenMod {
    private static final int LINES = 46;
    private final Setting<Integer> from = count("from-speed", "From how many blocks per second on.", 9, 4, 40);
    private final Setting<SettingColor> color = color("color", "Color of the streaks.", ICE);
    private final Setting<Double> strength = number("strength", "How strong they are.", 0.5, 0.05, 1);
    private float shown;
    private long last = System.nanoTime();
    private double speed;
    private Vec3 before;

    SpeedLines() { super(Visuals.Group.FIRST_PERSON, "speed-lines", "Streaks of light at the edges of the screen while you are fast."); }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null) return;
        Vec3 here = mc.player.position();
        speed = before == null ? 0 : here.distanceTo(before) * 20;
        before = here;
    }

    @Override void paint(Glass p, float w, float h) {
        long now = System.nanoTime();
        double over = speed > 200 ? 0 : (speed - from.get()) / from.get();
        shown = Glass.ease(shown, (float) Math.clamp(over + 0.25, 0, 1) * (over > 0 ? 1 : 0), Math.min(100, (now - last) / 1e6f) * 0.6f);
        last = now;
        if (shown < 0.02f) return;
        double time = now / 1e9;
        for (int i = 0; i < LINES; i++) {
            double angle = i * 2.39996, t = (time * (1.3 + i % 5 * 0.22) + i * 0.37) % 1, in = 0.62 + 0.4 * t, out = in + 0.05 + 0.12 * t;
            float cos = (float) Math.cos(angle) * w / 2, sin = (float) Math.sin(angle) * h / 2;
            p.stroke(w / 2 + cos * (float) in * 1.3f, h / 2 + sin * (float) in * 1.3f, w / 2 + cos * (float) out * 1.3f, h / 2 + sin * (float) out * 1.3f, 1.4f,
                Theme.alpha(color.get().getPacked(), (float) (shown * strength.get() * Math.sin(t * Math.PI))));
        }
    }
}
