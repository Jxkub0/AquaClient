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
import dev.aqua.EmoteWheel;
import dev.aqua.Visuals;
import dev.aqua.n55.emote.Emote;
import dev.aqua.n55.emote.VapeEmote;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.item.ItemStack;

public class Emotes extends Nova {
    private static final String FRONT = "Front";
    private static final String BACK = "Back";
    private static final String KEEP = "Don't Change";
    private static final int MOVE_GRACE_TICKS = 4;
    public final KeybindSetting wheelKey = this.add(
        new KeybindSetting("Wheel Key", "Hold to open the emote wheel, then let go over an emote to play it.", InputConstants.KEY_B)
    );
    public final ModeSetting camera = this.add(
        new ModeSetting("Camera", "Where the camera goes while an emote plays, so you can watch it.", "Front", "Front", "Back", "Don't Change")
    );
    public final BooleanSetting stopOnMove = this.add(new BooleanSetting("Stop On Move", "Stops the emote when you walk, jump or attack.", true));
    public final BooleanSetting sound = this.add(new BooleanSetting("Sound", "Plays the emotes' sounds; only you hear them.", true));
    public final ColorSetting vapeColor = this.add(new ColorSetting("Vape Color", "Color of the vape.", 5227511));
    public final List<Emote> emotes = List.of(new VapeEmote(this.vapeColor::get, this.sound::get));
    private Emote playing;
    private long startNanos;
    private float lastTime;
    private int playedTicks;
    private CameraType cameraBefore;
    private boolean keyWasDown;

    public Emotes() {
        super(Visuals.Group.MODELS, "Emotes", "An emote wheel: hold the wheel key, pick an emote and let go.");
    }


    @Override
    void onDisable() {
        this.stop();
    }

    public void play(Emote emote) {
        if (mc.player != null) {
            this.stop();
            this.playing = emote;
            this.startNanos = System.nanoTime();
            this.lastTime = 0.0F;
            this.playedTicks = 0;
            if (!this.camera.is("Don't Change") && mc.options.getCameraType() == CameraType.FIRST_PERSON) {
                this.cameraBefore = mc.options.getCameraType();
                mc.options.setCameraType(this.camera.is("Front") ? CameraType.THIRD_PERSON_FRONT : CameraType.THIRD_PERSON_BACK);
            }
        }
    }

    public void stop() {
        this.playing = null;
        if (this.cameraBefore != null) {
            mc.options.setCameraType(this.cameraBefore);
            this.cameraBefore = null;
        }
    }

    private float time() {
        return (float)(System.nanoTime() - this.startNanos) / 1.0E9F;
    }

    @Override
    void tick() {
        if (mc.player == null) {
            this.playing = null;
            this.cameraBefore = null;
        } else {
            boolean down = this.isEnabled() && this.wheelKey.isDown();
            if (down && !this.keyWasDown && mc.gui.screen() == null) {
                EmoteWheel.open(this);
            }

            this.keyWasDown = down;
            if (this.playing != null) {
                float time = this.time();
                if (!(time >= this.playing.seconds()) && (!this.stopOnMove.get() || ++this.playedTicks <= 4 || !this.moving())) {
                    this.playing.tick(mc.player, this.lastTime, time);
                    this.lastTime = time;
                } else {
                    this.stop();
                }
            }
        }
    }

    public boolean wheelHeld() { return this.isEnabled() && this.wheelKey.isDown(); }

    private boolean moving() {
        return mc.options.keyUp.isDown()
            || mc.options.keyDown.isDown()
            || mc.options.keyLeft.isDown()
            || mc.options.keyRight.isDown()
            || mc.options.keyJump.isDown()
            || mc.options.keyAttack.isDown();
    }

    private static Emotes playingOn(AvatarRenderState state) {
        Emotes emotes = Nova.get(Emotes.class);
        return emotes.isEnabled() && emotes.playing != null && mc.player != null && state.id == mc.player.getId() ? emotes : null;
    }

    public static void poseModel(PlayerModel model, AvatarRenderState state) {
        Emotes emotes = playingOn(state);
        if (emotes != null) {
            emotes.playing.pose(model, emotes.time());
        }
    }

    public static void hideHeldItem(AvatarRenderState state) {
        Emotes emotes = playingOn(state);
        if (emotes != null && emotes.playing.holdsProp(emotes.time())) {
            state.rightHandItemState.clear();
            state.rightHandItemStack = ItemStack.EMPTY;
        }
    }

    public static void submitProp(AvatarRenderState state, PlayerModel model, PoseStack pose, SubmitNodeCollector collector, int light) {
        Emotes emotes = playingOn(state);
        if (emotes != null) {
            float time = emotes.time();
            if (emotes.playing.holdsProp(time)) {
                pose.pushPose();
                model.root().translateAndRotate(pose);
                model.rightArm.translateAndRotate(pose);
                emotes.playing.submitProp(pose, collector, light, time);
                pose.popPose();
            }
        }
    }
}
