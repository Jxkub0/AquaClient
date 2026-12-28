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

import com.mojang.blaze3d.Blaze3D;
import dev.aqua.Toasts;
import dev.aqua.Visuals;
import dev.aqua.n55.character.CharacterDesign;
import dev.aqua.n55.character.CharacterLibrary;
import dev.aqua.n55.character.CharacterModel;
import dev.aqua.n55.character.designs.Yuki;
import java.io.IOException;
import java.nio.file.Files;
import net.minecraft.world.entity.Avatar;

public class Character3D extends Nova {
    private static final String YOU = "You";
    private static final String EVERYONE = "Everyone";
    public final ModeSetting character = this.add(
        new ModeSetting(
            "Character",
            "Which character to be. Your own .glb models show up here too after Open Characters Folder.",
            "Yuki",
            CharacterLibrary.names().toArray(String[]::new)
        )
    );
    public final ModeSetting showOn = this.add(new ModeSetting("Show On", "Only you, or every player you can see.", "You", "You", "Everyone"));
    public final ModeSetting detail = this.add(
        new ModeSetting(
            "Detail", "How smooth the built-in characters are. Higher looks better but costs more frames.", CharacterDesign.Detail.MEDIUM.label, labels()
        )
    );
    public final BooleanSetting heldItems = this.add(new BooleanSetting("Held Items", "Still shows what the player holds.", true));
    public final BooleanSetting firstPersonArm = this.add(
        new BooleanSetting("First Person Arm", "Shows the character's arm instead of yours in first person.", true)
    );
    public final BooleanSetting openFolder = this.add(
        new BooleanSetting("Open Characters Folder", "Opens the folder to put .glb models in, then looks for new ones.", false)
    );

    public Character3D() {
        super(Visuals.Group.MODELS, "3D Character", "Replaces your player model with a 3D character.");
    }

    private static String[] labels() {
        CharacterDesign.Detail[] all = CharacterDesign.Detail.values();
        String[] labels = new String[all.length];

        for (int i = 0; i < all.length; i++) {
            labels[i] = all[i].label;
        }

        return labels;
    }

    @Override
    void onEnable() {
        this.refresh();
    }

    @Override
    void onDisable() {
        CharacterLibrary.forget();
    }

    @Override
    void onSettingChanged(Option<?> setting) {
        if (setting == this.openFolder && this.openFolder.get()) {
            this.openFolder.set(false);

            try {
                Files.createDirectories(CharacterLibrary.folder());
                Blaze3D.openPath(CharacterLibrary.folder());
            } catch (IOException e) {
                Toasts.info("character", "Couldn't create " + CharacterLibrary.folder() + ": " + e.getMessage());
            }

            this.refresh();
        }
    }

    private void refresh() {
        this.character.setModes(CharacterLibrary.refresh());
    }

    public static CharacterModel worn(Avatar avatar) {
        Character3D module = Nova.get(Character3D.class);
        if (!module.isEnabled() || mc.player == null) {
            return null;
        } else {
            return avatar != mc.player && !module.showOn.is("Everyone") ? null : module.model();
        }
    }

    public static CharacterModel firstPerson() {
        Character3D module = Nova.get(Character3D.class);
        return module.isEnabled() && module.firstPersonArm.get() ? module.model() : null;
    }

    public static boolean showsHeldItems() {
        return Nova.get(Character3D.class).heldItems.get();
    }

    private CharacterModel model() {
        CharacterDesign design = CharacterLibrary.byName(this.character.get());
        return CharacterLibrary.get(
            design,
            CharacterDesign.Detail.byLabel(this.detail.get()),
            name -> Toasts.info("character", "Preparing " + name + ", big models take a few seconds the first time"),
            problem -> {
                if (problem != null) {
                    Toasts.info("character", design.name() + ": " + problem);
                }
            }
        );
    }

}
