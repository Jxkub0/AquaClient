/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GlyphRenderState;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import org.joml.Matrix4f;

/**
 * The letters of one string that share a texture, as a single mesh. The game makes an element of every letter, every
 * frame, which was most of what the menu and the HUD left for the garbage collector.
 */
final class GlyphRun {
    private static final int NUMBERS = 4, LIGHT = 15728880;
    private static final Placed[] KNOWN = new Placed[1 << 12];

    private final RenderPipeline pipeline;
    private final TextureSetup texture;
    private final GpuTextureView view;
    /** x, y, u and v of every corner in the units of the font. */
    private final float[] corners;
    /** White takes the color of the text; any other comes from a color code in it. */
    private final int[] inks;
    private final float left, top, right, bottom;

    private GlyphRun(RenderPipeline pipeline, TextureSetup texture, GpuTextureView view, float[] corners, int[] inks) {
        this.pipeline = pipeline;
        this.texture = texture;
        this.view = view;
        this.corners = corners;
        this.inks = inks;
        float left = Float.MAX_VALUE, top = Float.MAX_VALUE, right = -Float.MAX_VALUE, bottom = -Float.MAX_VALUE;
        for (int i = 0; i < corners.length; i += NUMBERS) {
            left = Math.min(left, corners[i]);
            right = Math.max(right, corners[i]);
            top = Math.min(top, corners[i + 1]);
            bottom = Math.max(bottom, corners[i + 1]);
        }
        this.left = left;
        this.top = top;
        this.right = right;
        this.bottom = bottom;
    }

    static void forget() { Arrays.fill(KNOWN, null); }

    /** Whether the font was loaded anew since. */
    static boolean gone(GlyphRun[] runs) {
        for (GlyphRun run : runs) if (run.view.isClosed()) return true;
        return false;
    }

    static GlyphRun[] of(FormattedCharSequence text) {
        List<Recorder> recorders = new ArrayList<>();
        Matrix4f still = new Matrix4f();
        Minecraft.getInstance().font.prepareText(text, 0, 0, 0xFFFFFFFF, false, false, 0).visit(new Font.GlyphVisitor() {
            @Override public void acceptRenderable(TextRenderable glyph) {
                Recorder into = null;
                for (Recorder r : recorders) if (r.view == glyph.textureView() && r.pipeline == glyph.guiPipeline()) into = r;
                if (into == null) recorders.add(into = new Recorder(glyph));
                glyph.render(still, into, LIGHT, true);
            }
        });
        GlyphRun[] runs = new GlyphRun[recorders.size()];
        for (int i = 0; i < runs.length; i++) runs[i] = recorders.get(i).run();
        return runs;
    }

    /** The run at a place and in a color; the same one again if nothing changed. */
    GuiElementRenderState at(Matrix3x2fc pose, int color, ScreenRectangle scissor) {
        int hash = System.identityHashCode(this);
        hash = 31 * hash + Float.floatToRawIntBits(pose.m00());
        hash = 31 * hash + Float.floatToRawIntBits(pose.m20());
        hash = 31 * hash + Float.floatToRawIntBits(pose.m21());
        hash = 31 * hash + color;
        int slot = hash * 0x9E3779B9 >>> 20;
        Placed known = KNOWN[slot];
        if (known != null && known.run == this && known.color == color && GlassShape.same(known.pose, pose) && Objects.equals(known.scissor, scissor))
            return known;
        return KNOWN[slot] = new Placed(this, new Matrix3x2f(pose), color, scissor);
    }

    private static final class Placed implements GuiElementRenderState {
        private final GlyphRun run;
        private final Matrix3x2f pose;
        private final int color;
        private final ScreenRectangle scissor, bounds;
        private float[] mesh;
        private int builds;

        Placed(GlyphRun run, Matrix3x2f pose, int color, ScreenRectangle scissor) {
            this.run = run;
            this.pose = pose;
            this.color = color;
            this.scissor = scissor;
            int x = (int) Math.floor(run.left), y = (int) Math.floor(run.top);
            ScreenRectangle all = new ScreenRectangle(x, y, (int) Math.ceil(run.right) - x, (int) Math.ceil(run.bottom) - y).transformMaxBounds(pose);
            bounds = scissor == null ? all : scissor.intersection(all);
        }

        @Override public RenderPipeline pipeline() { return run.pipeline; }
        @Override public TextureSetup textureSetup() { return run.texture; }
        @Override public ScreenRectangle scissorArea() { return scissor; }
        @Override public ScreenRectangle bounds() { return bounds; }

        @Override
        public void buildVertices(VertexConsumer out) {
            float[] c = run.corners;
            if (mesh == null && ++builds == 2) {
                mesh = new float[c.length / 2];
                for (int i = 0; i < c.length; i += NUMBERS) {
                    mesh[i / 2] = x(c[i], c[i + 1]);
                    mesh[i / 2 + 1] = y(c[i], c[i + 1]);
                }
            }
            for (int i = 0; i < c.length; i += NUMBERS) {
                int own = run.inks[i / NUMBERS];
                float x = mesh == null ? x(c[i], c[i + 1]) : mesh[i / 2], y = mesh == null ? y(c[i], c[i + 1]) : mesh[i / 2 + 1];
                out.addVertex(x, y, 0).setUv(c[i + 2], c[i + 3]).setColor((own & 0xFFFFFF) == 0xFFFFFF ? color : color & 0xFF000000 | own & 0xFFFFFF)
                    .setLight(LIGHT);
            }
        }

        private float x(float x, float y) { return pose.m00 * x + pose.m10 * y + pose.m20; }
        private float y(float x, float y) { return pose.m01 * x + pose.m11 * y + pose.m21; }
    }

    /** Takes down what a letter would have sent to the graphics card. */
    private static final class Recorder implements VertexConsumer {
        final GpuTextureView view;
        final RenderPipeline pipeline;
        private final TextureSetup texture;
        private float[] corners = new float[64];
        private int[] inks = new int[16];
        private int count;

        Recorder(TextRenderable glyph) {
            view = glyph.textureView();
            pipeline = glyph.guiPipeline();
            texture = new GlyphRenderState(new Matrix3x2f(), glyph, null).textureSetup();
        }

        GlyphRun run() { return new GlyphRun(pipeline, texture, view, Arrays.copyOf(corners, count * NUMBERS), Arrays.copyOf(inks, count)); }

        @Override public VertexConsumer addVertex(float x, float y, float z) {
            if (++count > inks.length) {
                inks = Arrays.copyOf(inks, 2 * inks.length);
                corners = Arrays.copyOf(corners, 2 * corners.length);
            }
            corners[count * NUMBERS - 4] = x;
            corners[count * NUMBERS - 3] = y;
            return this;
        }

        @Override public VertexConsumer setColor(int r, int g, int b, int a) { return setColor(a << 24 | r << 16 | g << 8 | b); }

        @Override public VertexConsumer setColor(int color) {
            inks[count - 1] = color;
            return this;
        }

        @Override public VertexConsumer setUv(float u, float v) {
            corners[count * NUMBERS - 2] = u;
            corners[count * NUMBERS - 1] = v;
            return this;
        }

        @Override public VertexConsumer setUv1(int u, int v) { return this; }
        @Override public VertexConsumer setUv2(int u, int v) { return this; }
        @Override public VertexConsumer setUv3(float u, float v) { return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { return this; }
        @Override public VertexConsumer setLineWidth(float width) { return this; }
    }
}
