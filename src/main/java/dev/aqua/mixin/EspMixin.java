/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.aqua.n55.WorldProjection;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.systems.modules.render.ESP;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;

/** The box and wireframe modes draw nothing for entities out of view. */
@Mixin(value = ESP.class, remap = false)
public abstract class EspMixin {
    @WrapMethod(method = "drawBoundingBox", require = 0)
    private void aqua$inView(Render3DEvent event, Entity entity, Operation<Void> draw) {
        var box = entity.getBoundingBox();
        double room = 1.5 + 0.25 * Math.max(box.getYsize(), box.getXsize());
        if (WorldProjection.sees(box.minX - room, box.minY - room, box.minZ - room, box.maxX + room, box.maxY + room, box.maxZ + room))
            draw.call(event, entity);
    }
}
