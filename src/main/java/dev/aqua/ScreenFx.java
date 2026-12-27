/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.Optional;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.render.color.Color;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.resources.Identifier;

/** One pass over the finished world, before the HUD: colour grading, then motion blur. */
final class ScreenFx {
    private static final int UNIFORMS = 48;
    private static final double FRAME = 1 / 60.0;

    /** The frame as the game drew it, and the previous one as we showed it. */
    private static GpuTexture scene, history;
    private static GpuTextureView sceneView, historyView;
    private static RenderPipeline pipeline;
    private static MappableRingBuffer uniforms;
    private static boolean remembered;
    private static double last;

    private ScreenFx() {}

    /** Drops the previous frame, so that an old picture does not flash up. */
    static void forget() { remembered = false; }

    static void draw() {
        double now = Light.now(), passed = now - last;
        last = now;
        if (Visual.hidden()) {
            forget();
            return;
        }
        ColorGrading grading = Modules.get().get(ColorGrading.class);
        MotionBlur blur = Modules.get().get(MotionBlur.class);
        if (!grading.isActive()) grading = null;
        if (!blur.isActive()) blur = null;
        RenderTarget target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        GpuTexture screen = target.getColorTexture();
        prepare(screen);
        if (blur == null || passed > 0.5) forget();
        // The same trail at any frame rate.
        float keep = remembered ? (float) Math.pow(blur.strength.get(), Math.max(passed, 0.001) / FRAME) : 0;

        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        int w = screen.getWidth(0), h = screen.getHeight(0);
        encoder.copyTextureToTexture(screen, scene, 0, 0, 0, 0, 0, w, h);
        GpuBuffer buffer = uniforms.currentBuffer();
        try (var mapped = buffer.map(false, true)) { write(Std140Builder.intoBuffer(mapped.data()), grading, keep); }
        GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
        try (RenderPass pass = encoder.createRenderPass(() -> "Aqua screen effects", target.getColorTextureView(), Optional.empty())) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline));
            pass.setUniform("SceneSampler", sceneView, sampler);
            pass.setUniform("HistorySampler", historyView, sampler);
            pass.setUniform("ScreenFx", buffer);
            pass.draw(3, 1, 0, 0);
        }
        uniforms.rotate();
        if (blur == null) return;
        encoder.copyTextureToTexture(screen, history, 0, 0, 0, 0, 0, w, h);
        remembered = true;
    }

    private static void write(Std140Builder out, ColorGrading g, float keep) {
        if (g == null) {
            out.putVec4(0, 1, 1, 0).putVec4(1, 1, 1, 0).putVec4(0, keep, 0, 0);
            return;
        }
        Color t = g.tint.get();
        out.putVec4(f(g.brightness.get()), f(g.contrast.get()), f(g.saturation.get()), f(g.warmth.get()))
            .putVec4(t.r / 255f, t.g / 255f, t.b / 255f, f(g.strength.get()))
            .putVec4(f(g.vignette.get()), keep, 0, 0);
    }

    private static float f(double v) { return (float) v; }

    private static void prepare(GpuTexture like) {
        if (uniforms == null) {
            uniforms = new MappableRingBuffer(() -> "Aqua screen effects", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_MAP_WRITE, UNIFORMS);
            pipeline = RenderPipeline.builder()
                .withLocation(id("pipeline/screen_fx"))
                .withVertexShader("core/screenquad")
                .withFragmentShader(id("post/screen_fx"))
                .withBindGroupLayout(BindGroupLayout.builder()
                    .withUniform("SceneSampler", UniformType.COMBINED_IMAGE_SAMPLER)
                    .withUniform("HistorySampler", UniformType.COMBINED_IMAGE_SAMPLER)
                    .withUniform("ScreenFx", UniformType.UNIFORM_BUFFER).build())
                .withColorTargetState(new ColorTargetState(Optional.empty(), like.getFormat(), ColorTargetState.WRITE_COLOR))
                .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                .build();
        }
        int w = like.getWidth(0), h = like.getHeight(0);
        if (scene != null && scene.getWidth(0) == w && scene.getHeight(0) == h) return;
        if (scene != null) {
            sceneView.close();
            historyView.close();
            scene.close();
            history.close();
        }
        scene = texture("Aqua scene", like, w, h);
        history = texture("Aqua history", like, w, h);
        sceneView = RenderSystem.getDevice().createTextureView(scene);
        historyView = RenderSystem.getDevice().createTextureView(history);
        forget();
    }

    private static GpuTexture texture(String name, GpuTexture like, int w, int h) {
        return RenderSystem.getDevice().createTexture(name, GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
            like.getFormat(), w, h, 1, 1);
    }

    private static Identifier id(String path) { return Identifier.fromNamespaceAndPath("aquaclient", path); }
}
