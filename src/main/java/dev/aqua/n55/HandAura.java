/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 *
 * Ported from 55N Client with its author's permission.
 */
package dev.aqua.n55;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.Window;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.aqua.Visuals;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.HitResult.Type;

public class HandAura extends Nova {
    private static final String GUI_COLOR = "Theme Color";
    private static final String CUSTOM = "Custom";
    private static final float DESIGN_HEIGHT = 1080.0F;
    private static final int MAX_REACH = 32;
    private static final double SHEEN_SECONDS = 1.1;
    private static final double PULSE_SECONDS = 2.4;
    private static final String SLASH_BOTH = "Swings & Tricks";
    private static final String SLASH_SWINGS = "Swings";
    private static final String SLASH_TRICKS = "Tricks";
    private static final String SLASH_OFF = "Off";
    private static final int MAX_SLASHES = 8;
    private static final int SLASH_POINTS = 40;
    public final ModeSetting colorMode = this.add(
        new ModeSetting("Color", "Glow in the ClickGUI's color, or one of your own.", "Theme Color", "Theme Color", "Custom")
    );
    public final ColorSetting color = this.add(new ColorSetting("Glow Color", "Color of the glow with the Custom color.", 9137407));
    public final NumberSetting reach = this.add(new NumberSetting("Reach", "How far the glow spreads out from the hand.", 10.0, 2.0, 24.0, 1.0).suffix("px"));
    public final NumberSetting strength = this.add(new NumberSetting("Strength", "How bright the glow is.", 80.0, 10.0, 200.0, 5.0).suffix("%"));
    public final BooleanSetting outline = this.add(new BooleanSetting("Outline", "A crisp line right round the hand and item.", true));
    public final NumberSetting outlineWidth = this.add(new NumberSetting("Outline Width", "How thick the outline is.", 1.5, 0.5, 4.0, 0.25).suffix("px"));
    public final NumberSetting tint = this.add(new NumberSetting("Hand Tint", "Washes the hand and item in the glow color.", 0.0, 0.0, 100.0, 5.0).suffix("%"));
    public final NumberSetting rim = this.add(new NumberSetting("Rim", "Light along the inside edge of the hand and item.", 35.0, 0.0, 100.0, 5.0).suffix("%"));
    public final NumberSetting rimWidth = this.add(
        new NumberSetting("Rim Width", "How far the rim light reaches in from the edge.", 3.0, 1.0, 8.0, 0.5).suffix("px")
    );
    public final BooleanSetting pulse = this.add(new BooleanSetting("Pulse", "The glow slowly breathes brighter and dimmer.", true));
    public final BooleanSetting sheen = this.add(new BooleanSetting("Sheen", "A band of light sweeps across the hand every so often.", true));
    public final NumberSetting sheenEvery = this.add(
        new NumberSetting("Sheen Every", "How long the sheen waits between sweeps.", 4.0, 1.0, 15.0, 0.5).suffix(" s")
    );
    public final ColorSetting sheenColor = this.add(new ColorSetting("Sheen Color", "Color of the sweeping band of light.", 15920895));
    public final ModeSetting slash = this.add(
        new ModeSetting(
            "Slash",
            "A glowing slash in the aura's color when you swing at the air or a mob, and a spin of light when the Knife does a trick.",
            "Swings & Tricks",
            "Swings & Tricks",
            "Swings",
            "Tricks",
            "Off"
        )
    );
    public final NumberSetting slashSize = this.add(new NumberSetting("Slash Size", "How big and thick the slash is.", 100.0, 50.0, 200.0, 5.0).suffix("%"));
    private final PostEffect spread = new PostEffect("hand_aura_spread", "Hand Aura", "HandAuraConfig", 64, "DepthSampler");
    private final PostEffect effect = new PostEffect("hand_aura", "Hand Aura", "HandAuraConfig", 64, "InSampler", "DepthSampler", "SpreadSampler");
    private final List<HandAura.Slash> slashes = new ArrayList<>();
    private boolean wasSwinging;
    private float lastSwingTime;

    public HandAura() {
        super(Visuals.Group.FIRST_PERSON, "Hand Aura", "Adds a glowing outline to your hand and held item.");
    }


    private boolean showsHand() {
        return this.isEnabled()
            && mc.level != null
            && mc.player != null
            && !mc.player.isSpectator()
            && mc.options.getCameraType().isFirstPerson()
            && !mc.gui.hud.isHidden();
    }

    @Override
    void tick() {
        if (mc.player == null) {
            this.slashes.clear();
            this.wasSwinging = false;
        } else {
            boolean swinging = mc.player.isSwinging();
            float time = mc.player.getSwingAnimation(1);
            boolean newSwing = swinging && (!this.wasSwinging || time < this.lastSwingTime);
            this.wasSwinging = swinging;
            this.lastSwingTime = time;
            if (newSwing && this.showsHand() && (this.slash.is("Swings & Tricks") || this.slash.is("Swings"))) {
                if (mc.hitResult == null || mc.hitResult.getType() != Type.BLOCK) {
                    HumanoidArm main = mc.options.mainHand().get();
                    HumanoidArm arm = mc.player.getCurrentSwing().hand() == InteractionHand.OFF_HAND ? main.getOpposite() : main;
                    ThreadLocalRandom rnd = ThreadLocalRandom.current();
                    float size = this.slashSize.get().floatValue() / 100.0F;
                    float tilt = (float)Math.toRadians(rnd.nextDouble(-9.0, 9.0));
                    this.add(
                        new HandAura.Slash(
                            System.nanoTime(),
                            0.32,
                            0.55F,
                            1.05F + rnd.nextFloat(-0.05F, 0.05F),
                            0.75F * rnd.nextFloat(0.92F, 1.08F),
                            (float)Math.toRadians(-22.0) + tilt,
                            (float)Math.toRadians(-172.0) + tilt,
                            0.08F * size,
                            arm == HumanoidArm.LEFT
                        )
                    );
                }
            }
        }
    }

    public static void onTrick() {
        HandAura aura = Nova.get(HandAura.class);
        if (aura.showsHand() && (aura.slash.is("Swings & Tricks") || aura.slash.is("Tricks"))) {
            boolean left = mc.options.mainHand().get() == HumanoidArm.LEFT;
            float size = aura.slashSize.get().floatValue() / 100.0F;
            long now = System.nanoTime();
            float full = (float) (Math.PI * 2);
            aura.add(
                new HandAura.Slash(now, 0.5, 0.42F, 0.8F, 0.2F * size, (float)Math.toRadians(200.0), (float)Math.toRadians(200.0) - full, 0.045F * size, left)
            );
            aura.add(
                new HandAura.Slash(
                    now + 90000000L, 0.55, 0.4F, 0.78F, 0.27F * size, (float)Math.toRadians(20.0), (float)Math.toRadians(20.0) - full, 0.03F * size, left
                )
            );
        }
    }

    private void add(HandAura.Slash s) {
        if (this.slashes.size() >= 8) {
            this.slashes.remove(0);
        }

        this.slashes.add(s);
    }

    private int glowRgb() {
        return (this.colorMode.is("Theme Color") ? Look.accent() : this.color.get()) & 16777215;
    }

    @Override
    void render(WorldOverlay.Frame frame) {
        if (!this.slashes.isEmpty()) {
            if (!this.showsHand()) {
                this.slashes.clear();
            } else {
                Window window = mc.getWindow();
                float w = window.getWidth();
                float h = window.getHeight();
                    int rgb = this.glowRgb();
                int bright = Look.lerpColor(0xFF000000 | rgb, -1, 0.55F) & 16777215;
                long now = System.nanoTime();
                Iterator<HandAura.Slash> it = this.slashes.iterator();

                while (it.hasNext()) {
                    HandAura.Slash s = it.next();
                    float p = (float)((now - s.start) / 1.0E9 / s.seconds);
                    if (p >= 1.0F) {
                        it.remove();
                    } else if (!(p < 0.0F)) {
                        float head = 1.0F - (1.0F - Math.min(1.0F, p / 0.55F)) * (1.0F - Math.min(1.0F, p / 0.55F));
                        float tail = Math.max(0.0F, (p - 0.15F) / 0.85F);
                        tail = tail * tail * (3.0F - 2.0F * tail);
                        if (!(head - tail < 0.004F)) {
                            float fade = p < 0.7F ? 1.0F : 1.0F - (p - 0.7F) / 0.3F;
                            arc(s, head, tail, w, h, 3.2F, rgb, 0.4F * fade);
                            arc(s, head, tail, w, h, 1.0F, rgb, 0.85F * fade);
                            arc(s, head, tail, w, h, 0.35F, bright, fade);
                        }
                    }
                }

            }
        }
    }

    private static void arc(HandAura.Slash s, float head, float tail, float w, float h, float widthScale, int rgb, float alpha) {
        int n = 40;
        float[] ox = new float[n];
        float[] oy = new float[n];
        float[] mx = new float[n];
        float[] my = new float[n];
        float[] ix = new float[n];
        float[] iy = new float[n];
        int[] clear = new int[n];
        int[] solid = new int[n];
        float side = s.left ? -1.0F : 1.0F;

        for (int i = 0; i < n; i++) {
            float u = i / (n - 1.0F);
            float angle = s.from + (s.to - s.from) * (tail + (head - tail) * u);
            float cos = (float)Math.cos(angle);
            float sin = (float)Math.sin(angle);
            float thick = s.width * widthScale * (float)Math.sin(Math.PI * Math.pow(u, 2.4)) * h / 2.0F;
            float x = w / 2.0F + side * (s.cx + s.radius * cos) * h;
            float y = (s.cy + s.radius * sin) * h;
            float nx = side * cos;
            float ny = sin;
            mx[i] = x;
            my[i] = y;
            ox[i] = x + nx * thick;
            oy[i] = y + ny * thick;
            ix[i] = x - nx * thick;
            iy[i] = y - ny * thick;
            int a = Math.round(Mth.clamp(alpha * (0.35F + 0.65F * u), 0.0F, 1.0F) * 255.0F);
            solid[i] = a << 24 | rgb;
            clear[i] = rgb;
        }

        Canvas.strip(ox, oy, clear, mx, my, solid, n);
        Canvas.strip(mx, my, solid, ix, iy, clear, n);
    }

    /** Right after the hand was drawn, while its depth buffer holds nothing else. */
    public static void apply(GpuTextureView depth) {
        HandAura aura = Nova.get(HandAura.class);
        if (aura == null || !aura.showsHand()) return;
        float windowScale = mc.getWindow().getHeight() / DESIGN_HEIGHT;
        int reach = Math.clamp(Math.round(aura.reach.get().floatValue() * windowScale), 1, MAX_REACH);
        double now = System.nanoTime() / 1.0E9;
        float pulse = aura.pulse.get() ? (float) (0.75 + 0.25 * Math.sin(now * 2 * Math.PI / PULSE_SECONDS)) : 1;
        float line = aura.outline.get() ? Math.max(0.5F, aura.outlineWidth.get().floatValue() * windowScale) : 0;
        double sweep = now % (SHEEN_SECONDS + aura.sheenEvery.get()) / SHEEN_SECONDS;
        float sheen = aura.sheen.get() && sweep <= 1 ? (float) (-0.2 + 1.8 * sweep) : -1;
        int rgb = aura.glowRgb(), light = aura.sheenColor.get();
        Consumer<Std140Builder> uniforms = u -> u
            .putVec4((rgb >> 16 & 0xFF) / 255F, (rgb >> 8 & 0xFF) / 255F, (rgb & 0xFF) / 255F, 1)
            .putVec4(reach, aura.strength.get().floatValue() / 100 * pulse, aura.tint.get().floatValue() / 100, line)
            .putVec4(sheen, aura.rim.get().floatValue() / 100, Math.max(1, aura.rimWidth.get().floatValue() * windowScale), 0)
            .putVec4((light >> 16 & 0xFF) / 255F, (light >> 8 & 0xFF) / 255F, (light & 0xFF) / 255F, 1);
        RenderTarget screen = mc.gameRenderer.mainRenderTarget();
        // Without the glow this pass makes, the next one would color the whole screen.
        if (!aura.spread.draw(aura.spread.own(screen.getColorTexture()), aura.spread.ownView(), uniforms, depth)) return;
        aura.effect.draw(screen.getColorTexture(), screen.getColorTextureView(), uniforms,
            aura.effect.copy(screen.getColorTexture()), depth, aura.spread.ownView());
    }

    private record Slash(long start, double seconds, float cx, float cy, float radius, float from, float to, float width, boolean left) {
    }
}
