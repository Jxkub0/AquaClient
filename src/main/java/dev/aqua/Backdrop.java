/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.resources.Identifier;

/**
 * Glass that stays the same from one frame to the next, lights, slots and all, as one picture: it is painted when
 * something about it changes, and otherwise only copied to the screen. Until the frame is drawn more can be put on it.
 */
final class Backdrop implements PictureInPictureRenderState {
    /** Part of a texture; positions in the units of the screen, u and v from 0 to 1. */
    private record Picture(Identifier id, float x, float y, float w, float h, float u0, float v0, float u1, float v1) {}

    private static int generation;

    private final List<GlassShape> shapes = new ArrayList<>();
    private final List<Picture> pictures = new ArrayList<>();
    private int x0, y0, x1, y1, made;
    private ScreenRectangle bounds;

    static void register() { PictureInPictureRendererRegistry.register(context -> new Painter()); }

    /** Textures may have changed. */
    static void forget() {
        generation++;
        Painter.TYPES.clear();
    }

    /** Starts anew and goes into the frame where it is now; the area is cut off at the edges of the screen. */
    void place(GuiGraphicsExtractor g, float left, float up, float right, float down) {
        shapes.clear();
        pictures.clear();
        made = generation;
        x0 = Math.max(0, (int) Math.floor(left));
        y0 = Math.max(0, (int) Math.floor(up));
        x1 = Math.max(x0 + 1, Math.min(g.guiWidth(), (int) Math.ceil(right)));
        y1 = Math.max(y0 + 1, Math.min(g.guiHeight(), (int) Math.ceil(down)));
        bounds = new ScreenRectangle(x0, y0, x1 - x0, y1 - y0);
        g.guiRenderState.addPicturesInPictureState(this);
    }

    void add(GlassShape shape) { shapes.add(shape); }

    /** Over all the shapes. */
    void add(Identifier id, float x, float y, float w, float h, float u0, float v0, float u1, float v1) {
        pictures.add(new Picture(id, x, y, w, h, u0, v0, u1, v1));
    }

    @Override public int x0() { return x0; }
    @Override public int y0() { return y0; }
    @Override public int x1() { return x1; }
    @Override public int y1() { return y1; }
    @Override public float scale() { return 1; }
    @Override public ScreenRectangle scissorArea() { return null; }
    @Override public ScreenRectangle bounds() { return bounds; }

    private static final class Painter extends PictureInPictureRenderer<Backdrop> {
        private static final RenderType GLASS = RenderType.create("aqua_backdrop", RenderSetup.builder(RenderPipelines.GUI).createRenderSetup());
        static final Map<Identifier, RenderType> TYPES = new HashMap<>();

        /** What the texture shows. */
        private final List<GlassShape> shapes = new ArrayList<>();
        private final List<Picture> pictures = new ArrayList<>();
        private int x0, y0, scale, made = -1;

        private static RenderType type(Identifier texture) {
            return TYPES.computeIfAbsent(texture, id -> RenderType.create("aqua_backdrop_picture",
                RenderSetup.builder(RenderPipelines.GUI_TEXTURED).withTexture("Sampler0", id).createRenderSetup()));
        }

        private static int guiScale() { return Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState.guiScale; }

        @Override
        protected boolean textureIsReadyToBlit(Backdrop now) {
            if (made != now.made || x0 != now.x0 || y0 != now.y0 || scale != guiScale() || shapes.size() != now.shapes.size()
                || !pictures.equals(now.pictures)) return false;
            for (int i = 0; i < shapes.size(); i++) if (!shapes.get(i).alike(now.shapes.get(i))) return false;
            return true;
        }

        @Override
        protected void renderToTexture(Backdrop now, PoseStack unused, SubmitNodeCollector out) {
            made = now.made;
            x0 = now.x0;
            y0 = now.y0;
            scale = guiScale();
            shapes.clear();
            shapes.addAll(now.shapes);
            pictures.clear();
            pictures.addAll(now.pictures);
            // Drawn before anything can be put on the state again, so its own lists will do.
            out.order(0).submitCustomGeometry(new PoseStack(), GLASS, (pose, buffer) -> {
                for (GlassShape shape : shapes) shape.write(buffer, -x0, -y0, scale);
            });
            for (int i = 0; i < pictures.size(); i++) {
                Picture p = pictures.get(i);
                out.order(i + 1).submitCustomGeometry(new PoseStack(), type(p.id), (pose, buffer) -> picture(p, buffer));
            }
        }

        private void picture(Picture p, VertexConsumer out) {
            float left = (p.x - x0) * scale, up = (p.y - y0) * scale, right = left + p.w * scale, down = up + p.h * scale;
            out.addVertex(left, up, 0).setUv(p.u0, p.v0).setColor(-1);
            out.addVertex(left, down, 0).setUv(p.u0, p.v1).setColor(-1);
            out.addVertex(right, down, 0).setUv(p.u1, p.v1).setColor(-1);
            out.addVertex(right, up, 0).setUv(p.u1, p.v0).setColor(-1);
        }

        @Override public Class<Backdrop> getRenderStateClass() { return Backdrop.class; }
        @Override protected String getTextureLabel() { return "Aqua backdrop"; }
    }
}
