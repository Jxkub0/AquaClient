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

import java.util.List;
import java.util.function.IntSupplier;
import meteordevelopment.meteorclient.settings.BlockListSetting;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.ProvidedStringSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

/** A 55N setting kept in a Meteor one, so our menus, profiles and config all know it. */
abstract class Option<T> {
    Nova owner;

    abstract Setting<?> setting();
    public abstract T get();
    abstract void set(T value);
    void reset() { setting().reset(); }
    final void changed() { if (owner != null) owner.onSettingChanged(this); }
}

final class BooleanSetting extends Option<Boolean> {
    private final Setting<Boolean> setting;

    BooleanSetting(String name, String description, boolean value) {
        setting = new BoolSetting.Builder().name(Nova.slug(name)).description(description).defaultValue(value)
            .onChanged(v -> changed()).build();
    }

    @Override Setting<Boolean> setting() { return setting; }
    @Override public Boolean get() { return setting.get(); }
    @Override void set(Boolean value) { setting.set(value); }
}

final class NumberSetting extends Option<Double> {
    private final DoubleSetting.Builder builder;
    private final String description;
    private Setting<Double> setting;

    NumberSetting(String name, String description, double value, double min, double max, double step) {
        this.description = description;
        builder = new DoubleSetting.Builder().name(Nova.slug(name)).description(description).defaultValue(value)
            .range(min, max).sliderRange(min, max).decimalPlaces(step >= 1 ? 0 : step * 10 % 1 == 0 ? 1 : 2)
            .onChanged(v -> changed());
    }

    NumberSetting suffix(String unit) {
        builder.description(description + " (" + unit.strip() + ")");
        return this;
    }

    @Override Setting<Double> setting() {
        if (setting == null) setting = builder.build();
        return setting;
    }
    @Override public Double get() { return setting().get(); }
    @Override void set(Double value) { setting().set(value); }
}

final class ModeSetting extends Option<String> {
    private final String fallback;
    private final Setting<String> setting;
    private volatile String[] modes;

    ModeSetting(String name, String description, String value, String... modes) {
        this.modes = modes;
        fallback = value;
        setting = new ProvidedStringSetting.Builder().name(Nova.slug(name)).description(description).defaultValue(value)
            .supplier(() -> this.modes).onChanged(v -> changed()).build();
    }

    void setModes(List<String> next) { modes = next.toArray(String[]::new); }
    boolean is(String mode) { return get().equals(mode); }

    @Override Setting<String> setting() { return setting; }
    /** Anything a hand-edited config may hold counts as the default. */
    @Override public String get() {
        String now = setting.get();
        for (String mode : modes) if (mode.equals(now)) return mode;
        return fallback;
    }
    @Override void set(String value) { setting.set(value); }
}

final class ColorSetting extends Option<Integer> implements IntSupplier {
    private final Setting<SettingColor> setting;

    ColorSetting(String name, String description, int rgb) {
        setting = new meteordevelopment.meteorclient.settings.ColorSetting.Builder().name(Nova.slug(name)).description(description)
            .defaultValue(new SettingColor(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF)).onChanged(v -> changed()).build();
    }

    @Override Setting<SettingColor> setting() { return setting; }
    @Override public Integer get() {
        SettingColor c = setting.get();
        return 0xFF000000 | c.r << 16 | c.g << 8 | c.b;
    }
    @Override public int getAsInt() { return get(); }
    @Override void set(Integer rgb) { setting.set(new SettingColor(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF)); }
}

final class KeybindSetting extends Option<Keybind> {
    private final Setting<Keybind> setting;

    KeybindSetting(String name, String description, int key) {
        setting = dev.aqua.Keys.quiet(new meteordevelopment.meteorclient.settings.KeybindSetting.Builder().name(Nova.slug(name)).description(description)
            .defaultValue(Keybind.fromKey(key)).build());
    }

    boolean isDown() { return get().isSet() && get().isPressed(); }

    @Override Setting<Keybind> setting() { return setting; }
    @Override public Keybind get() { return setting.get(); }
    @Override void set(Keybind value) { setting.set(value); }
}

/** The blocks to watch; Meteor edits the list, each block gets a fixed color. */
final class BlockSelectionSetting extends Option<List<Block>> {
    private final Setting<List<Block>> setting;
    private int version;

    BlockSelectionSetting(String name, String description, Block... blocks) {
        setting = new BlockListSetting.Builder().name(Nova.slug(name)).description(description).defaultValue(blocks)
            .onChanged(v -> version++).build();
    }

    int version() { return version; }
    boolean contains(Block block) { return get().contains(block); }

    static int color(Block block) {
        if (block == net.minecraft.world.level.block.Blocks.SPAWNER) return 0xB87FDB;
        int hash = BuiltInRegistries.BLOCK.getKey(block).hashCode();
        return java.awt.Color.HSBtoRGB((hash & 65535) / 65535f, 0.6f, 1) & 0xFFFFFF;
    }

    @Override Setting<List<Block>> setting() { return setting; }
    @Override public List<Block> get() { return setting.get(); }
    @Override void set(List<Block> value) { setting.set(value); }
}
