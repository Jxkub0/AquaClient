/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.aqua.n55.EspArea;
import dev.aqua.n55.StorageScan;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.systems.modules.render.StorageESP;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Chests are looked for a few times a second instead of every frame, and only those in view are drawn. */
@Mixin(value = StorageESP.class, remap = false)
public abstract class StorageEspMixin {
    @Shadow @Final private Setting<Boolean> tracers;

    @WrapOperation(method = "onRender", require = 0, at = @At(value = "INVOKE",
        target = "Lmeteordevelopment/meteorclient/utils/Utils;blockEntities()Ljava/lang/Iterable;"))
    private Iterable<BlockEntity> aqua$seen(Operation<Iterable<BlockEntity>> all) { return StorageScan.of(all::call, tracers.get()); }

    @Inject(method = "renderShader", at = @At("HEAD"))
    private void aqua$outlined(Render3DEvent event, BlockEntity block, CallbackInfo ci) { EspArea.storage(block.getBlockPos()); }
}
