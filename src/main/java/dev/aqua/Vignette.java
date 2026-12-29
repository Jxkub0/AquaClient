/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.world.entity.EntityEvent;

/** Light at the edges of the screen when you are low on health or a totem saved you. */
final class Vignette extends Visual {
    private static final long POP_NANOS = 1_400_000_000L;
    private static final Glass GLASS = new Glass();
    private static Vignette live;

    private final Setting<Boolean> low = flag("low-health", "Glow while your health is low.", true);
    private final Setting<Double> below = number("below-hearts", "From how many hearts down.", 4, 0.5, 10);
    private final Setting<SettingColor> lowColor = color("low-color", "Color for low health.", new SettingColor(255, 70, 90));
    private final Setting<Boolean> pop = flag("totem-pop", "Flash when a totem of yours is used up.", true);
    private final Setting<SettingColor> popColor = color("totem-color", "Color for the totem.", new SettingColor(255, 214, 90));
    private final Setting<Double> strength = number("strength", "How bright it gets.", 0.6, 0.1, 1);
    private final Setting<Double> depth = number("depth", "How far it reaches in.", 0.35, 0.1, 0.8);
    private final Setting<Double> pulse = number("pulse-speed", "Beats a second; 0 for a steady light.", 1.1, 0, 3);
    private volatile long poppedAt = System.nanoTime() - POP_NANOS;
    private float shown;
    private long last = System.nanoTime();

    Vignette() { super(Visuals.Group.FIRST_PERSON, "health-vignette", "A pulsing glow at the screen's edges on low health or a totem pop."); }

    @Override public void onActivate() { live = this; }
    @Override public void onDeactivate() { live = null; }

    /** On the network thread. */
    @EventHandler
    private void onPacket(PacketEvent.Receive event) {
        if (event.packet instanceof ClientboundEntityEventPacket packet && packet.getEventId() == EntityEvent.PROTECTED_FROM_DEATH
            && mc.level != null && mc.player != null && packet.getEntity(mc.level) == mc.player) poppedAt = System.nanoTime();
    }

    static void draw(GuiGraphicsExtractor graphics) {
        Vignette own = live;
        if (own != null && !hidden() && own.mc.player != null) own.paint(graphics);
    }

    private void paint(GuiGraphicsExtractor graphics) {
        long now = System.nanoTime();
        float health = mc.player.getHealth(), limit = below.get().floatValue() * 2;
        float wanted = low.get() && health > 0 && health <= limit ? 0.45f + 0.55f * (1 - health / limit) : 0;
        shown = Glass.ease(shown, wanted, Math.min(100, (now - last) / 1e6f) * 0.6f);
        last = now;
        float popped = pop.get() ? 1 - (now - poppedAt) / (float) POP_NANOS : 0;
        if (shown <= 0 && popped <= 0) return;
        float w = graphics.guiWidth(), h = graphics.guiHeight(), reach = Math.min(w, h) * depth.get().floatValue() / 2;
        boolean steady = pulse.get() == 0 || Config.data.reduceMotion;
        float beat = steady ? 1 : 0.72f + 0.28f * (float) Math.sin(now / 1e9 * 2 * Math.PI * pulse.get());
        GLASS.g = graphics;
        float bright = strength.get().floatValue();
        if (shown > 0) GLASS.vignette(w, h, reach, Theme.alpha(lowColor.get().getPacked(), shown * bright * beat));
        if (popped > 0) GLASS.vignette(w, h, reach * 1.2f, Theme.alpha(popColor.get().getPacked(), popped * popped * bright));
    }
}
