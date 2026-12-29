/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.systems.modules.misc.DiscordPresence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The first time ever, Meteor switches its Discord presence on. Ours has taken its place by then, and starts off. */
@Mixin(value = MeteorClient.class, remap = false)
public abstract class MeteorFirstRunMixin {
    @WrapWithCondition(method = "/^lambda\\$onInitializeClient\\$\\d+$/", require = 0,
        at = @At(value = "INVOKE", target = "Lmeteordevelopment/meteorclient/systems/modules/misc/DiscordPresence;enable()V"))
    private static boolean aqua$there(DiscordPresence presence) { return presence != null; }
}
