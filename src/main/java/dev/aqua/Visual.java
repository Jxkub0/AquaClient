/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.KeybindSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import net.minecraft.nbt.CompoundTag;

/** One of our own visual effects. Its state is kept in our config (see Visuals), not in Meteor's. */
public abstract class Visual extends Module {
    static final Category CATEGORY = new Category("Aqua Visuals");
    static final SettingColor CYAN = new SettingColor(95, 227, 245), VIOLET = new SettingColor(160, 140, 255),
        ICE = new SettingColor(232, 246, 255);

    final Visuals.Group group;
    private final SettingGroup options = settings.getDefaultGroup();

    /** Set if this is only a part of a module, see Merged. */
    Parts owner;

    @Override public boolean isActive() { return owner == null ? super.isActive() : owner.running(this); }

    protected SettingGroup options() { return options; }

    protected Visual(Visuals.Group group, String name, String description) {
        super(CATEGORY, name, description);
        this.group = group;
    }

    /** Null: Meteor then leaves this module out of its own file. */
    @Override
    public CompoundTag toTag() { return null; }

    /** Whether it belongs to neither set of visuals but to both, see Visuals.sourceOf. */
    boolean common() { return false; }

    /** The panic key hides every effect in the world and on the screen. */
    protected static boolean hidden() { return Panic.hidden(); }

    Setting<Boolean> flag(String name, String description, boolean value) {
        return options.add(new BoolSetting.Builder().name(name).description(description).defaultValue(value).build());
    }

    Setting<Integer> count(String name, String description, int value, int min, int max) {
        return options.add(new IntSetting.Builder().name(name).description(description).defaultValue(value)
            .range(min, max).sliderRange(min, max).build());
    }

    Setting<Double> number(String name, String description, double value, double min, double max) {
        return options.add(new DoubleSetting.Builder().name(name).description(description).defaultValue(value)
            .range(min, max).sliderRange(min, max).decimalPlaces(2).build());
    }

    Setting<String> text(String name, String description, String value) {
        return options.add(new StringSetting.Builder().name(name).description(description).defaultValue(value).build());
    }

    Setting<Keybind> key(String name, String description) {
        return options.add(Keys.quiet(new KeybindSetting.Builder().name(name).description(description).defaultValue(Keybind.none()).build()));
    }

    Setting<SettingColor> color(String name, String description, SettingColor value) {
        return options.add(new ColorSetting.Builder().name(name).description(description)
            .defaultValue(new SettingColor(value)).build());
    }

    <T extends Enum<?>> Setting<T> choice(String name, String description, T value) {
        return options.add(new EnumSetting.Builder<T>().name(name).description(description).defaultValue(value).build());
    }
}
