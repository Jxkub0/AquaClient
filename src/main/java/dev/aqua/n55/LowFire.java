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

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.aqua.Visuals;
import java.awt.Color;
import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import org.joml.Matrix4f;

public class LowFire extends Nova {
    private static final String NORMAL = "Normal";
    private static final String CUSTOM = "Custom";
    private static final String RAINBOW = "Rainbow";
    private static final Identifier FIRE_TEXTURE = Identifier.withDefaultNamespace("textures/block/fire_1.png");
    private static final Identifier GREY_FIRE = Identifier.fromNamespaceAndPath("aquaclient", "dynamic/grey_fire");
    private static final float TIP_Y = 0.02F;
    private static final float DROP_MARGIN = 0.05F;
    private static final long FRAME_MS = 50L;
    private static final float RAINBOW_SECONDS = 4.0F;
    public final NumberSetting height = this.add(
        new NumberSetting("Height", "How far up the screen the fire reaches. 100% is vanilla, 0% hides it.", 40.0, 0.0, 100.0, 5.0).suffix("%")
    );
    public final NumberSetting opacity = this.add(new NumberSetting("Opacity", "How solid the flames are.", 90.0, 10.0, 100.0, 5.0).suffix("%"));
    public final ModeSetting colorMode = this.add(
        new ModeSetting(
            "Color", "Normal keeps the orange fire. Custom uses the Flame Color, Rainbow cycles through every color.", "Normal", "Normal", "Custom", "Rainbow"
        )
    );
    public final ColorSetting flameColor = this.add(new ColorSetting("Flame Color", "Color of the flames with the Custom color.", 4172287));
    private int frames;
    private int tried = -1;
    private static final Fallback.Gate ABSENT = new Fallback.Gate();

    public LowFire() {
        super(Visuals.Group.FIRST_PERSON, "Low Fire", "Lowers the fire on your screen and lets you color it.");
    }

    public static boolean draw(PoseStack pose, SubmitNodeCollector collector, TextureAtlasSprite sprite) {
        LowFire fire = Nova.get(LowFire.class);
        return fire != null && fire.render(pose, collector, sprite);
    }

    /** True if there are no flames to show, only the box for a missing picture: then the screen stays free, whichever visual is on. */
    public static boolean absent(TextureAtlasSprite sprite) {
        if (!Fallback.missing(sprite)) return false;
        if (!ABSENT.shut() && !Fallback.reloading()) ABSENT.shut("The fire texture is missing", "showing no fire on your screen", null);
        return true;
    }

    private boolean render(PoseStack pose, SubmitNodeCollector collector, TextureAtlasSprite sprite) {
        if (!this.isEnabled()) {
            return false;
        }

        if (this.height.get() <= 0.0) {
            return true;
        }

        boolean grey = !this.colorMode.is("Normal") && this.greyFireReady();
        if (!grey && Fallback.missing(sprite)) {
            return absent(sprite);
        }

        float halfScreen = 0.5F * (float)Math.tan(Math.toRadians(mc.options.fov().get()) / 2.0);
        float drop = (0.02F + halfScreen + 0.05F) * (1.0F - this.height.get().floatValue() / 100.0F);
        float alpha = this.opacity.get().floatValue() / 100.0F;
        int color = 16777215;
        Identifier texture;
        float u0;
        float u1;
        float v0;
        float v1;
        if (grey) {
            color = this.colorMode.is("Rainbow") ? rainbow() : this.flameColor.get();
            int frame = (int)(System.currentTimeMillis() / 50L % this.frames);
            u0 = 0.0F;
            u1 = 1.0F;
            v0 = (float)frame / this.frames;
            v1 = (float)(frame + 1) / this.frames;
            texture = GREY_FIRE;
        } else {
            u0 = sprite.getU0();
            u1 = sprite.getU1();
            v0 = sprite.getV0();
            v1 = sprite.getV1();
            texture = sprite.atlasLocation();
        }

        float r = (color >> 16 & 0xFF) / 255.0F;
        float g = (color >> 8 & 0xFF) / 255.0F;
        float b = (color & 0xFF) / 255.0F;

        for (int side = 0; side < 2; side++) {
            float sign = side * 2 - 1;
            pose.pushPose();
            pose.translate(-sign * 0.24F, -0.3F - drop, 0.0F);
            pose.mulPose(new Matrix4f().rotation(Axis.YP.rotationDegrees(sign * 10.0F)));
            collector.submitCustomGeometry(pose, RenderTypes.fireScreenEffect(texture), (at, consumer) -> {
                Matrix4f matrix = at.pose();
            consumer.addVertex(matrix, -0.5F, -0.5F, -0.5F).setUv(u1, v1).setColor(r, g, b, alpha);
            consumer.addVertex(matrix, 0.5F, -0.5F, -0.5F).setUv(u0, v1).setColor(r, g, b, alpha);
            consumer.addVertex(matrix, 0.5F, 0.5F, -0.5F).setUv(u0, v0).setColor(r, g, b, alpha);
            consumer.addVertex(matrix, -0.5F, 0.5F, -0.5F).setUv(u1, v0).setColor(r, g, b, alpha);
            });
            pose.popPose();
        }

        return true;
    }

    private static int rainbow() {
        float hue = (float)(System.currentTimeMillis() % 4000L) / 4000.0F;
        return Color.HSBtoRGB(hue, 0.75F, 1.0F) & 16777215;
    }

    private boolean greyFireReady() {
        // Another resource pack may have brought other flames, or mended broken ones.
        if (this.tried == Fallback.generation() || Fallback.reloading()) return this.frames > 0;
        this.tried = Fallback.generation();
        this.frames = 0;
        Optional<Resource> resource = mc.getResourceManager().getResource(FIRE_TEXTURE);
        if (resource.isEmpty()) {
            Fallback.report("The colored fire didn't load", "showing the usual fire", null);
            return false;
        }

        try (InputStream in = resource.get().open()) {
            NativeImage image = NativeImage.read(in);
            int w = image.getWidth();
            int h = image.getHeight();
            if (w < 1 || h < 1) throw new IOException("empty picture");

            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int argb = image.getPixel(x, y);
                    int red = argb >> 16 & 0xFF;
                    int green = argb >> 8 & 0xFF;
                    int blue = argb & 0xFF;
                    int light = Math.min(255, Math.round((0.3F * red + 0.59F * green + 0.11F * blue) * 1.35F));
                    image.setPixel(x, y, argb & 0xFF000000 | light << 16 | light << 8 | light);
                }
            }

            mc.getTextureManager().register(GREY_FIRE, new DynamicTexture(() -> "Aqua grey fire", image));
            this.frames = Math.max(1, h / w);
            return true;
        } catch (IOException | RuntimeException e) {
            Fallback.report("The colored fire didn't load", "showing the usual fire", e);
            return false;
        }
    }
}
