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

import com.google.common.collect.MapMaker;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.aqua.mixin.RenderSetupAccessor;
import dev.aqua.mixin.RenderTypeAccessor;
import dev.aqua.mixin.TextureBindingAccessor;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentMap;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.oit.OitPipelineSet;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;

public final class GlassRender {
    public static final GlassRender.Swap PASS = new GlassRender.Swap(null, 0, true);
    private static final Material BODY = pipeline("glass_body");
    private static final Material ITEM = pipeline("glass_item", "ITEM");
    private static final Material GUI = pipeline("glass_gui", "ITEM", "GUI");
    private static final Material ARMOR = pipeline("glass_armor", true, "ARMOR");
    private static final Map<Identifier, RenderType> ITEM_TYPES = new HashMap<>();
    private static final Map<Identifier, RenderType> GUI_TYPES = new HashMap<>();
    private static final Map<Identifier, RenderType> ARMOR_TYPES = new HashMap<>();
    private static final ConcurrentMap<BakedQuad, BakedQuad> ITEM_QUADS = new MapMaker().weakKeys().makeMap();
    private static final ConcurrentMap<BakedQuad, BakedQuad> GUI_QUADS = new MapMaker().weakKeys().makeMap();
    private static RenderType wide;
    private static RenderType slim;
    private static boolean active;
    private static int checked = -1;
    private static boolean usable;
    private static boolean busy;
    private static boolean slimArms;
    private static Identifier skin;

    private GlassRender() {
    }

    private static Material pipeline(String name, String... defines) {
        return pipeline(name, false, defines);
    }

    private static Material pipeline(String name, boolean cull, String... defines) {
        RenderPipeline.Builder builder = RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET, RenderPipelines.GLOBALS_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("aquaclient", "pipeline/" + name))
            .withVertexShader(Identifier.fromNamespaceAndPath("aquaclient", "core/glass"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("aquaclient", "core/glass"));

        for (String define : defines) {
            builder.withShaderDefine(define);
        }

        // Optional: without them the game still starts, see usable().
        RenderPipeline plain = RenderPipelines.registerOptional(builder.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false)).withCull(cull).build());

        // The same for the game's "improved transparency", which draws in three passes.
        RenderPipeline.Builder sorted = RenderPipeline.builder(RenderPipelines.OIT_ENTITY_SNIPPET, RenderPipelines.GLOBALS_SNIPPET)
            .withVertexShader(Identifier.fromNamespaceAndPath("aquaclient", "core/glass"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("aquaclient", "core/glass"))
            .withCull(cull);
        for (String define : defines) {
            sorted.withShaderDefine(define);
        }
        OitPipelineSet set = OitPipelineSet.builder("aqua_" + name, sorted)
            .withAccumulateModifier(b -> b.withBindGroupLayout(BindGroupLayouts.SAMPLER2)).build();
        for (RenderPipeline pass : passes(set)) RenderPipelines.registerOptional(pass);
        return new Material(plain, set);
    }

    private static List<RenderPipeline> passes(OitPipelineSet set) {
        return List.of(set.depthBoundsPipeline(), set.transmittancePipeline(), set.accumulatePipeline());
    }

    /** False while the glass shader or its textures are broken; everything then keeps its usual look. */
    static boolean usable() {
        if (Fallback.reloading()) return false;
        if (checked != Fallback.generation()) {
            checked = Fallback.generation();
            Throwable why = null;
            try {
                GlassTextures.body(false);
                usable = true;
                for (Material material : List.of(BODY, ITEM, GUI, ARMOR)) {
                    usable &= compiles(material.plain);
                    for (RenderPipeline pass : passes(material.sorted)) usable &= compiles(pass);
                }
            } catch (RuntimeException e) {
                usable = false;
                why = e;
            }
            if (!usable) Fallback.report("The Glass shader didn't load", "showing everything as usual", why);
        }
        return usable;
    }

    private static boolean compiles(RenderPipeline pipeline) { return RenderSystem.getCompiledPipelineNullable(pipeline) != null; }

    private record Material(RenderPipeline plain, OitPipelineSet sorted) {}

    private static RenderType armorGlass(Identifier texture) {
        return ARMOR_TYPES.computeIfAbsent(
            texture, t -> type("aqua_glass_armor_" + t.getNamespace() + "_" + t.getPath().replace('/', '_').replace('.', '_'), ARMOR, t)
        );
    }

    private static RenderType type(String name, Material material, Identifier texture) {
        RenderSetup setup = RenderSetup.builder(material.plain).setOitPipelines(material.sorted).withTexture("Sampler0", texture).useLightmap().sortOnUpload().createRenderSetup();
        return RenderType.create(name, setup);
    }

    public static RenderType body(boolean slimSkin) {
        if (wide == null) {
            wide = type("aqua_glass_wide", BODY, GlassTextures.body(false));
            slim = type("aqua_glass_slim", BODY, GlassTextures.body(true));
        }

        return slimSkin ? slim : wide;
    }

    public static RenderType textured(Identifier texture, boolean gui) {
        Map<Identifier, RenderType> types = gui ? GUI_TYPES : ITEM_TYPES;
        return types.computeIfAbsent(
            texture,
            t -> type("aqua_glass_" + (gui ? "gui_" : "") + t.getNamespace() + "_" + t.getPath().replace('/', '_').replace('.', '_'), gui ? GUI : ITEM, t)
        );
    }

    public static void begin(Identifier skinTexture, boolean slimSkin) {
        active = true;
        skin = skinTexture;
        slimArms = slimSkin;
    }

    public static void end() {
        active = false;
        skin = null;
    }

    public static boolean busy() { return busy; }

    public static boolean active() {
        return active && !busy;
    }

    public static void busy(boolean value) {
        busy = value;
    }

    public static GlassRender.Swap model(Model<?> model, RenderType type, int color, boolean sprite) {
        if (isGlint(type)) {
            return null;
        }

        Identifier drawn = texture(type);
        if (skin != null && skin.equals(drawn)) {
            return new GlassRender.Swap(body(slimArms), Glass.tint(), false);
        }

        if (!(model instanceof HumanoidModel) || drawn == null || !drawn.getPath().contains("equipment/")) {
            return gear(type, color);
        }

        if (!Glass.get().armor.get()) {
            return PASS;
        }

        Identifier texture = texture(type);
        return texture == null ? PASS : new GlassRender.Swap(armorGlass(texture), color, true);
    }

    /** The same quads made of glass, or null to leave them alone. */
    public static ItemQuads quads(ItemQuads quads, ItemDisplayContext context) {
        Glass glass = Glass.get();
        if (glass == null || !glass.isEnabled() || quads.isEmpty()) return null;
        boolean gui = context == ItemDisplayContext.GUI;
        if (!(gui ? glass.inventory : glass.items).get()) return null;
        ConcurrentMap<BakedQuad, BakedQuad> made = gui ? GUI_QUADS : ITEM_QUADS;
        List<BakedQuad> all = new ArrayList<>(quads.all().size());
        for (BakedQuad quad : quads.all()) all.add(made.computeIfAbsent(quad, q -> glass(q, gui)));
        return new ItemQuads(all, List.of(), all);
    }

    private static BakedQuad glass(BakedQuad q, boolean gui) {
        BakedQuad.MaterialInfo m = q.materialInfo();
        Identifier texture = texture(m.itemRenderType());
        if (texture == null) return q;
        BakedQuad.MaterialInfo clear = new BakedQuad.MaterialInfo(m.sprite(), m.layer(), textured(texture, gui), m.itemGlintRenderType(),
            m.itemGlintSpecialRenderType(), m.tintIndex(), m.shadeDirectionOverride(), m.lightEmission());
        return new BakedQuad(q.position0(), q.position1(), q.position2(), q.position3(),
            q.packedUV0(), q.packedUV1(), q.packedUV2(), q.packedUV3(), q.direction(), clear);
    }

    private static GlassRender.Swap gear(RenderType type, int color) {
        if (!Glass.get().armor.get()) {
            return PASS;
        }

        Identifier texture = texture(type);
        return texture == null ? PASS : new GlassRender.Swap(textured(texture, false), color, true);
    }

    private static boolean isGlint(RenderType type) {
        return type.toString().contains("glint");
    }

    public static Identifier texture(RenderType type) {
        Object binding = ((RenderSetupAccessor) (Object) ((RenderTypeAccessor) type).aqua$state()).aqua$textures().get("Sampler0");
        return binding == null ? null : ((TextureBindingAccessor) binding).aqua$location();
    }

    public record Swap(RenderType type, int color, boolean keepSprite) {
    }
}
