/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.aqua.n55.EspArea;
import meteordevelopment.meteorclient.utils.render.postprocess.ChamsShader;
import meteordevelopment.meteorclient.utils.render.postprocess.EntityOutlineShader;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Remembers where the outlined entities are. */
@Mixin(value = {EntityOutlineShader.class, ChamsShader.class}, remap = false)
public abstract class EntityShaderMixin {
    @ModifyReturnValue(method = "shouldDraw(Lnet/minecraft/world/entity/Entity;)Z", at = @At("RETURN"))
    private boolean aqua$seen(boolean draws, Entity entity) {
        EspArea area = draws ? EspArea.of(this) : null;
        if (area != null) area.add(entity);
        return draws;
    }
}
