/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 *
 * Keeps the parts ported from 55N Client from failing hard.
 */
package dev.aqua.n55;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.aqua.Toasts;
import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.ResourceReloaderKeys;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.MissingItemModel;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

/** What happens when a model, shader or texture of a visual is missing or broken: the usual look comes back, with a word about it. */
public final class Fallback {
    private record Checked(ItemModel model, boolean whole) {}

    private static final Map<Identifier, Checked> MODELS = new HashMap<>();
    private static final Set<String> TOLD = new HashSet<>();
    private static int generation;
    private static boolean reloading;

    private Fallback() {}

    static void start() {
        ResourceLoader resources = ResourceLoader.get(PackType.CLIENT_RESOURCES);
        Identifier before = id("fallback_before"), after = id("fallback_after");
        resources.registerReloadListener(before, (ResourceManagerReloadListener) manager -> reloading = true);
        resources.registerReloadListener(after, (ResourceManagerReloadListener) manager -> {
            reloading = false;
            generation++;
            TOLD.clear();
        });
        for (Identifier part : List.of(ResourceReloaderKeys.Client.SHADERS, ResourceReloaderKeys.Client.MODELS, ResourceReloaderKeys.Client.ATLAS)) {
            resources.addListenerOrdering(before, part);
            resources.addListenerOrdering(part, after);
        }
    }

    private static Identifier id(String path) { return Identifier.fromNamespaceAndPath("aquaclient", path); }

    /** Goes up with every resource reload, which may mend what was broken. */
    public static int generation() { return generation; }

    /** Something that failed. It stays out of use until a resource reload gives it another chance. */
    public static final class Gate {
        private int shutAt = -1;

        public boolean shut() { return shutAt == generation; }

        public void shut(String what, String instead, Throwable why) {
            shutAt = generation;
            report(what, instead, why);
        }
    }

    /** The purple and black squares, which are never what anybody wanted to see. */
    public static boolean missing(TextureAtlasSprite sprite) {
        return sprite == null || sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation());
    }

    /** True while shaders, models and textures are being replaced: nothing can be said about them then. */
    static boolean reloading() {
        // Meteor starts its addons after the first load began, so the listeners only hear of later ones.
        return reloading || !Minecraft.getInstance().isGameLoadFinished();
    }

    /** Told once per resource reload. */
    public static void report(String what, String instead, Throwable why) {
        if (!TOLD.add(what)) return;
        Nova.LOGGER.warn("[Aqua] {}: {}", what, instead, why);
        Toasts.info("fallback/" + what, what + " • " + instead);
    }

    // ---- item models ----

    /** Whether this item model can be drawn with everything it is made of. */
    static boolean whole(Identifier id) {
        if (reloading()) return true;
        ItemModel now = Minecraft.getInstance().getModelManager().getItemModel(id);
        Checked checked = MODELS.get(id);
        // A reload bakes new models, so another one here means it is time to look again.
        if (checked == null || checked.model != now) {
            checked = new Checked(now, !(now instanceof MissingItemModel) && complete(id));
            MODELS.put(id, checked);
        }
        return checked.whole;
    }

    private static boolean complete(Identifier id) {
        try {
            return models(read(id.withPath(path -> "items/" + path + ".json")));
        } catch (IOException | RuntimeException e) {
            Nova.LOGGER.warn("[Aqua] Item model {} is broken", id, e);
            return false;
        }
    }

    private static JsonElement read(Identifier file) throws IOException {
        try (Reader in = Minecraft.getInstance().getResourceManager().openAsReader(file)) {
            return JsonParser.parseReader(in);
        }
    }

    /** Looks at every model named somewhere in an item definition. */
    private static boolean models(JsonElement json) throws IOException {
        if (json.isJsonArray()) {
            for (JsonElement each : json.getAsJsonArray()) if (!models(each)) return false;
        } else if (json.isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject().entrySet()) {
                JsonElement value = entry.getValue();
                boolean name = value.isJsonPrimitive() && (entry.getKey().equals("model") || entry.getKey().equals("base"));
                if (!(name ? textures(Identifier.parse(value.getAsString())) : models(value))) return false;
            }
        }
        return true;
    }

    private static boolean textures(Identifier model) throws IOException {
        // Vanilla's own models and what the game builds in are not ours to doubt.
        if (!model.getNamespace().equals("aquaclient")) return true;
        JsonObject json = read(model.withPath(path -> "models/" + path + ".json")).getAsJsonObject();
        if (json.has("textures"))
            for (JsonElement value : json.getAsJsonObject("textures").asMap().values()) {
                JsonElement sprite = value.isJsonObject() ? value.getAsJsonObject().get("sprite") : value;
                if (!sprite.getAsString().startsWith("#") && !stitched(Identifier.parse(sprite.getAsString()))) return false;
            }
        return !json.has("parent") || textures(Identifier.parse(json.get("parent").getAsString()));
    }

    /** Unreadable pictures never make it into an atlas. */
    private static boolean stitched(Identifier sprite) {
        boolean[] found = {false};
        Minecraft.getInstance().getAtlasManager().forEach((id, atlas) -> found[0] |= atlas.getSprite(sprite).contents().name().equals(sprite));
        return found[0];
    }
}
