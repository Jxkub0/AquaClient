/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.systems.modules.Modules;

/** Adds our visuals to Meteor as modules, so toggling, keybinds, settings and events work like everywhere else. */
public final class VisualsAddon extends MeteorAddon {
    @Override
    public void onRegisterCategories() { Modules.registerCategory(Visual.CATEGORY); }

    @Override
    public void onInitialize() { Visuals.register(); }

    @Override
    public String getPackage() { return "dev.aqua"; }
}
