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

import com.mojang.blaze3d.buffers.Std140Builder;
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
import java.util.function.Consumer;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.resources.Identifier;

/** One of 55N's full screen shaders, with the picture-sized textures it works on. */
final class PostEffect {
    private final String name, label, block;
    private final int size;
    private final String[] samplers;
    private RenderPipeline pipeline;
    /** The resource reload after which this did not work, or -1. */
    private int broken = -1;
    private MappableRingBuffer uniforms;
    /** A copy of the screen, the frame before, and a target of our own. Each exists once asked for. */
    private final GpuTexture[] textures = new GpuTexture[3];
    private final GpuTextureView[] views = new GpuTextureView[3];

    PostEffect(String name, String label, String block, int size, String... samplers) {
        this.name = name;
        this.label = label;
        this.block = block;
        this.size = size;
        this.samplers = samplers;
    }

    /** False if the shader is broken and nothing was drawn. */
    boolean draw(GpuTexture target, GpuTextureView view, Consumer<Std140Builder> values, GpuTextureView... inputs) {
        if (Fallback.reloading() || broken == Fallback.generation()) return false;
        try {
            if (pipeline == null) build(target);
            if (RenderSystem.getCompiledPipelineNullable(pipeline) != null) {
                run(view, values, inputs);
                return true;
            }
            fail(null);
        } catch (RuntimeException e) {
            fail(e);
        }
        return false;
    }

    private void fail(Throwable why) {
        broken = Fallback.generation();
        Fallback.report(label + " didn't load", "showing the plain picture", why);
    }

    private void run(GpuTextureView view, Consumer<Std140Builder> values, GpuTextureView... inputs) {
        GpuBuffer buffer = uniforms.currentBuffer();
        try (var mapped = buffer.map(false, true)) { values.accept(Std140Builder.intoBuffer(mapped.data())); }
        GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        try (RenderPass pass = encoder.createRenderPass(() -> "Aqua " + name, view, Optional.empty())) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline));
            for (int i = 0; i < samplers.length; i++) pass.setUniform(samplers[i], inputs[i], sampler);
            pass.setUniform(block, buffer);
            pass.draw(3, 1, 0, 0);
        }
        uniforms.rotate();
    }

    GpuTextureView copy(GpuTexture screen) { return stash(0, screen); }
    void keep(GpuTexture screen) { stash(1, screen); }
    GpuTextureView kept() { return views[1]; }
    /** True if there is no frame before this one to go by. */
    boolean resized(GpuTexture screen) { return ready(1, screen); }
    GpuTexture own(GpuTexture like) {
        ready(2, like);
        return textures[2];
    }
    GpuTextureView ownView() { return views[2]; }

    private GpuTextureView stash(int slot, GpuTexture screen) {
        ready(slot, screen);
        RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(screen, textures[slot], 0, 0, 0, 0, 0,
            screen.getWidth(0), screen.getHeight(0));
        return views[slot];
    }

    private boolean ready(int slot, GpuTexture like) {
        int w = like.getWidth(0), h = like.getHeight(0);
        GpuTexture now = textures[slot];
        if (now != null && now.getWidth(0) == w && now.getHeight(0) == h) return false;
        if (now != null) {
            views[slot].close();
            now.close();
        }
        int use = GpuTexture.USAGE_TEXTURE_BINDING | (slot == 2 ? GpuTexture.USAGE_RENDER_ATTACHMENT : GpuTexture.USAGE_COPY_DST);
        textures[slot] = RenderSystem.getDevice().createTexture("Aqua " + name, use, like.getFormat(), w, h, 1, 1);
        views[slot] = RenderSystem.getDevice().createTextureView(textures[slot]);
        return true;
    }

    private void build(GpuTexture target) {
        uniforms = new MappableRingBuffer(() -> "Aqua " + name, GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_MAP_WRITE, size);
        var layout = BindGroupLayout.builder();
        for (String sampler : samplers) layout.withUniform(sampler, UniformType.COMBINED_IMAGE_SAMPLER);
        pipeline = RenderPipeline.builder()
            .withLocation(id("pipeline/" + name))
            .withVertexShader("core/screenquad")
            .withFragmentShader(id("post/" + name))
            .withBindGroupLayout(layout.withUniform(block, UniformType.UNIFORM_BUFFER).build())
            .withColorTargetState(new ColorTargetState(Optional.empty(), target.getFormat(), ColorTargetState.WRITE_COLOR))
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .build();
    }

    private static Identifier id(String path) { return Identifier.fromNamespaceAndPath("aquaclient", path); }
}
