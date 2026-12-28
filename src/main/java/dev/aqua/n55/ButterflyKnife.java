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

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.aqua.Visuals;
import dev.aqua.n55.knife.BayonetModel;
import dev.aqua.n55.knife.BowieModel;
import dev.aqua.n55.knife.DaggerModel;
import dev.aqua.n55.knife.Finish;
import dev.aqua.n55.knife.FoldingKnifeModel;
import dev.aqua.n55.knife.KarambitModel;
import dev.aqua.n55.knife.KatanaModel;
import dev.aqua.n55.knife.KnifeModel;
import dev.aqua.n55.knife.KnifeSkin;
import dev.aqua.n55.knife.KnifeTricks;
import dev.aqua.n55.knife.StilettoModel;
import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class ButterflyKnife extends Nova {
    private static final String SWORDS = "Swords";
    private static final String ANY_ITEM = "Any Item";
    private static final String RANDOM = "Random";
    private static final String FOLDING = "Folding";
    private static final String BAYONET = "Bayonet";
    private static final String KATANA = "Katana";
    private static final String KARAMBIT = "Karambit";
    private static final String STILETTO = "Stiletto";
    private static final String BOWIE = "Bowie";
    private static final String DAGGER = "Dagger";
    private static final float WORN_SIZE = 1.0F;
    private static final float WORN_TILT = 62.0F;
    private static final float MOVE_STEP = 0.02F;
    private static final Quaternionf REST = spineRotation(new Vector3f(-0.1F, 0.7F, -0.7F), new Vector3f(0.7F, 0.3F, 0.65F));
    private static final float GRIP_IN = 0.12F;
    private static final float GRIP_UP = 0.2F;
    private static final Vector3f FOREARM = new Vector3f(-0.25F, 0.4F, -0.88F);
    private static final Quaternionf HAND_RIGHT = restRotation(FOREARM, new Vector3f(-0.1F, 0.7F, -0.7F));
    private static final Quaternionf HAND_LEFT = restRotation(new Vector3f(-FOREARM.x, FOREARM.y, FOREARM.z), new Vector3f(0.1F, 0.7F, -0.7F));
    private static final float HAND_SCALE = 0.7F;
    public final ModeSetting style = this.add(
        new ModeSetting(
            "Style",
            "A folding knife with a Damascus blade, a bayonet, a katana, a karambit, a stiletto, a Bowie knife or a dagger.",
            "Folding",
            "Folding",
            "Bayonet",
            "Katana",
            "Karambit",
            "Stiletto",
            "Bowie",
            "Dagger"
        )
    );
    public final ModeSetting skin = this.add(
        new ModeSetting(
            "Skin",
            "Colors the whole knife like a sword material. Match Sword copies the sword you're holding; Custom uses the colors below.",
            KnifeSkin.CUSTOM.label(),
            KnifeSkin.labels()
        )
    );
    public final ModeSetting finish = this.add(
        new ModeSetting("Blade Finish", "How the blade is painted: plain steel in the Blade Color, or a pattern.", Finish.STEEL.label(), Finish.labels())
    );
    public final BooleanSetting glow = this.add(new BooleanSetting("Glow", "Makes the blade glow, even in the dark.", false));
    public final ModeSetting showOn = this.add(new ModeSetting("Show On", "Which held items turn into the knife.", "Swords", "Swords", "Any Item"));
    public final ModeSetting trick = this.add(new ModeSetting("Trick", "The trick the Trick Key plays.", "Random", trickNames()));
    public final KeybindSetting trickKey = this.add(new KeybindSetting("Trick Key", "Press to play a trick.", InputConstants.KEY_R));
    public final BooleanSetting drawFlip = this.add(new BooleanSetting("Draw Flip", "Flips the knife open whenever you switch to it.", true));
    public final BooleanSetting autoTricks = this.add(new BooleanSetting("Auto Tricks", "Plays a random trick by itself every so often.", true));
    public final NumberSetting trickEvery = this.add(
        new NumberSetting("Trick Every", "How long Auto Tricks waits between tricks.", 8.0, 3.0, 30.0, 1.0).suffix(" s")
    );
    public final NumberSetting speed = this.add(new NumberSetting("Speed", "How fast the tricks play.", 1.0, 0.5, 2.0, 0.1).suffix("x"));
    public final NumberSetting size = this.add(new NumberSetting("Size", "How big the knife is.", 100.0, 50.0, 300.0, 5.0).suffix("%"));
    public final NumberSetting moveX = this.add(
        new NumberSetting("Left/Right", "Moves the knife left (below 0) or right (above 0) in your view.", 0.0, -10.0, 10.0, 0.5)
    );
    public final NumberSetting moveY = this.add(
        new NumberSetting("Up/Down", "Moves the knife down (below 0) or up (above 0) in your view.", 0.0, -10.0, 10.0, 0.5)
    );
    public final NumberSetting moveZ = this.add(
        new NumberSetting("Forward/Back", "Moves the knife away from you (above 0) or closer (below 0).", 0.0, -10.0, 10.0, 0.5)
    );
    public final BooleanSetting showHand = this.add(
        new BooleanSetting("Show Hand", "Draws your arm with its fist round the handle, so you're really holding the knife.", true)
    );
    public final BooleanSetting scabbard = this.add(
        new BooleanSetting("Scabbard", "With the katana, wears its scabbard at your hip in third person, the sword in it when you're not holding it.", true)
    );
    public final ColorSetting gripColor = this.add(
        new ColorSetting("Grip Color", "Color of the folding knife's and bayonet's grip, and the katana's wrap and scabbard.", 2763825)
    );
    public final ColorSetting bladeColor = this.add(new ColorSetting("Blade Color", "Color of the blade with the Steel finish.", 13225686));
    private final KnifeModel folding = new FoldingKnifeModel();
    private final KnifeModel bayonet = new BayonetModel();
    private final KatanaModel katana = new KatanaModel();
    private final KnifeModel karambit = new KarambitModel();
    private final KnifeModel stiletto = new StilettoModel();
    private final KnifeModel bowie = new BowieModel();
    private final KnifeModel dagger = new DaggerModel();
    private KnifeTricks.Trick playing;
    private long trickStart;
    private long lastTrickEnd = System.nanoTime();
    private boolean trickKeyWasDown;
    private boolean wasHolding;

    public ButterflyKnife() {
        super(Visuals.Group.MODELS, "Knife", "Turns your sword into a knife or a katana and does tricks with it.");
    }


    private static String[] trickNames() {
        String[] names = Arrays.stream(KnifeTricks.ALL).map(KnifeTricks.Trick::name).toArray(String[]::new);
        String[] withRandom = new String[names.length + 1];
        withRandom[0] = "Random";
        System.arraycopy(names, 0, withRandom, 1, names.length);
        return withRandom;
    }

    @Override
    void onEnable() {
        this.playing = null;
        this.wasHolding = false;
    }

    public void play(KnifeTricks.Trick next) {
        this.playing = next;
        this.trickStart = System.nanoTime();
        HandAura.onTrick();
    }

    @Override
    void tick() {
        if (mc.player != null) {
            boolean holding = this.shows(mc.player.getMainHandItem());
            if (holding && !this.wasHolding && this.drawFlip.get()) {
                this.play(KnifeTricks.FLIP_OPEN);
            }

            this.wasHolding = holding;
            if (holding) {
                boolean keyDown = mc.gui.screen() == null && this.trickKey.isDown();
                if (keyDown && !this.trickKeyWasDown) {
                    this.play(this.chosenTrick());
                }

                this.trickKeyWasDown = keyDown;
                long idleNanos = (long)(this.trickEvery.get() * 1.0E9);
                if (this.autoTricks.get() && this.playing == null && System.nanoTime() - this.lastTrickEnd > idleNanos) {
                    this.play(this.randomTrick());
                }
            }
        }
    }

    private KnifeTricks.Trick chosenTrick() {
        return this.trick.is("Random") ? this.randomTrick() : KnifeTricks.byName(this.trick.get());
    }

    private KnifeTricks.Trick randomTrick() {
        KnifeTricks.Trick next;
        do {
            next = KnifeTricks.ALL[ThreadLocalRandom.current().nextInt(KnifeTricks.ALL.length)];
        } while (next == this.playing && KnifeTricks.ALL.length > 1);

        return next;
    }

    private boolean shows(ItemStack stack) {
        return stack.isEmpty() ? false : this.showOn.is("Any Item") || stack.is(ItemTags.SWORDS);
    }

    public static boolean render(LivingEntity entity, ItemStack stack, ItemDisplayContext context, PoseStack pose, SubmitNodeCollector collector, int light) {
        ButterflyKnife knife = Nova.get(ButterflyKnife.class);
        if (!knife.isEnabled() || entity != mc.player || !context.firstPerson()) {
            return false;
        } else if (stack == mc.player.getMainHandItem() && knife.shows(stack)) {
            Fallback.Gate gate = knife.gates.computeIfAbsent(knife.style.get(), style -> new Fallback.Gate());
            if (gate.shut()) return false;
            RuntimeException problem = knife.model().problem(knife.gripColorFor(), knife.bladeColorFor());
            if (problem == null) {
                // On a stack of its own: if it stops half way, the game's is still in order.
                PoseStack own = new PoseStack();
                own.last().set(pose.last());
                try {
                    knife.draw(own, collector, light, context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND);
                    return true;
                } catch (RuntimeException e) {
                    problem = e;
                }
            }
            gate.shut("The " + knife.style.get() + " knife didn't load", "showing the held item", problem);
            return false;
        } else {
            return false;
        }
    }

    private final java.util.Map<String, Fallback.Gate> gates = new java.util.HashMap<>();

    private KnifeModel model() {
        KnifeModel model = switch (this.style.get()) {
            case "Bayonet" -> this.bayonet;
            case "Katana" -> this.katana;
            case "Karambit" -> this.karambit;
            case "Stiletto" -> this.stiletto;
            case "Bowie" -> this.bowie;
            case "Dagger" -> this.dagger;
            default -> this.folding;
        };
        model.setLook(Finish.byLabel(this.finish.get()), this.glow.get());
        return model;
    }

    private void draw(PoseStack pose, SubmitNodeCollector collector, int light, boolean leftHand) {
        float t = 0.0F;
        if (this.playing != null) {
            t = (float)((System.nanoTime() - this.trickStart) / 1.0E9 * this.speed.get() / this.playing.seconds());
            if (t >= 1.0F) {
                this.playing = null;
                this.lastTrickEnd = System.nanoTime();
                t = 0.0F;
            }
        }

        KnifeTricks.Trick trick = this.playing;

        KnifeModel model = this.model();
        int handle = this.gripColorFor();
        int blade = this.bladeColorFor();
        pose.pushPose();
        float side = leftHand ? -1.0F : 1.0F;
        pose.translate(side * (this.moveX.get() * 0.02F - 0.12F), this.moveY.get() * 0.02F + 0.2F, -this.moveZ.get() * 0.02F);
        if (this.showHand.get()) {
            submitHand(pose, collector, light, leftHand);
        }

        if (leftHand) {
            pose.scale(-1.0F, 1.0F, 1.0F);
        }

        float knifeSize = this.size.get().floatValue() / 100.0F;
        pose.mulPose(new Matrix4f().rotation(REST));
        pose.translate(0.0F, model.gripToPivot() * knifeSize, 0.0F);
        double now = System.nanoTime() / 1.0E9;
        float sway = trick == null ? (float)Math.sin(now * 1.6) * 2.5F : 0.0F;
        pose.translate(value(trick, KnifeTricks.Channel.X, t), value(trick, KnifeTricks.Channel.Y, t), value(trick, KnifeTricks.Channel.Z, t));
        KnifeModel.rotate(
            pose, value(trick, KnifeTricks.Channel.PITCH, t), value(trick, KnifeTricks.Channel.YAW, t), value(trick, KnifeTricks.Channel.ROLL, t) + sway
        );
        model.submit(pose, collector, light, knifeSize, value(trick, KnifeTricks.Channel.BITE, t), value(trick, KnifeTricks.Channel.SAFE, t), handle, blade);
        pose.popPose();
    }

    private static void submitHand(PoseStack pose, SubmitNodeCollector collector, int light, boolean leftHand) {
        AbstractClientPlayer player = mc.player;
        AvatarRenderer<?> renderer = (AvatarRenderer<?>) mc.getEntityRenderDispatcher().getRenderer(player);
        PlayerSkin skin = player.getSkin();
        pose.pushPose();
        pose.mulPose(new Matrix4f().rotation(leftHand ? HAND_LEFT : HAND_RIGHT));
        pose.scale(0.7F, 0.7F, 0.7F);
        float across = skin.model() == PlayerModelType.SLIM ? 5.5F : 6.0F;
        pose.translate((leftHand ? -across : across) / 16.0F, -0.625F, 0.0F);
        if (leftHand) {
            renderer.renderLeftHand(pose, collector, light, skin.body().texturePath(), player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE));
        } else {
            renderer.renderRightHand(pose, collector, light, skin.body().texturePath(), player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE));
        }

        pose.popPose();
    }

    private int gripColorFor() {
        KnifeSkin look = KnifeSkin.byLabel(this.skin.get()).resolve(mc.player.getMainHandItem());
        return look.hasColors() ? look.grip() : this.gripColor.get();
    }

    private int bladeColorFor() {
        KnifeSkin look = KnifeSkin.byLabel(this.skin.get()).resolve(mc.player.getMainHandItem());
        return look.hasColors() ? look.blade() : this.bladeColor.get();
    }

    public static void submitScabbard(AvatarRenderState state, PlayerModel model, PoseStack pose, SubmitNodeCollector collector, int light) {
        ButterflyKnife knife = Nova.get(ButterflyKnife.class);
        if (knife.isEnabled() && knife.style.is("Katana") && knife.scabbard.get()
            && knife.katana.problem(knife.gripColorFor(), knife.bladeColorFor()) == null) {
            if (mc.player != null && state.id == mc.player.getId() && !state.isInvisible) {
                boolean sheathed = !knife.shows(mc.player.getMainHandItem());
                pose.pushPose();
                model.root().translateAndRotate(pose);
                model.body.translateAndRotate(pose);
                pose.translate(0.325F, 0.7125F, -0.025F);
                pose.mulPose(new Matrix4f().rotation(Axis.XP.rotationDegrees(62.0F)));
                pose.mulPose(new Matrix4f().rotation(Axis.YP.rotationDegrees(180.0F)));
                pose.translate(0.0F, -KatanaModel.mouthFromPivot() * 1.0F, 0.0F);
                knife.katana.submitWorn(pose, collector, light, 1.0F, sheathed, knife.gripColorFor(), knife.bladeColorFor());
                pose.popPose();
            }
        }
    }

    private static Quaternionf restRotation(Vector3f length, Vector3f flatFacing) {
        Vector3f y = new Vector3f(length).normalize();
        Vector3f x = new Vector3f(flatFacing).sub(new Vector3f(y).mul(flatFacing.dot(y))).normalize();
        Vector3f z = new Vector3f(x).cross(y);
        return new Quaternionf().setFromNormalized(new Matrix3f(x, y, z));
    }

    private static Quaternionf spineRotation(Vector3f length, Vector3f spine) {
        Vector3f y = new Vector3f(length).normalize();
        Vector3f z = new Vector3f(spine).sub(new Vector3f(y).mul(spine.dot(y))).normalize();
        return restRotation(length, new Vector3f(y).cross(z));
    }

    private static float value(KnifeTricks.Trick trick, KnifeTricks.Channel channel, float t) {
        return trick == null ? 0.0F : trick.sample(channel, t);
    }
}
