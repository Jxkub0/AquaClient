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

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import dev.aqua.Config;
import dev.aqua.Visuals;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.storage.LevelResource;

public class Waypoints extends Nova {
    /** Not in the main config, whose profiles may be passed on to others: these are places and server addresses. */
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("aqua_client_waypoints.json");
    public final KeybindSetting setKey = this.add(new KeybindSetting("Set Waypoint Key", "Press to drop a waypoint where you stand.", InputConstants.KEY_N));
    public final ModeSetting colorMode = this.add(WorldOverlay.colorMode("The menu's color, your own, or each waypoint its own rainbow color."));
    public final ColorSetting color = this.add(new ColorSetting("Waypoint Color", "Color with the Custom color.", 0x3FA9FF));
    public final BooleanSetting beam = this.add(new BooleanSetting("Beam", "A beam of light going up from each waypoint.", true));
    public final NumberSetting beamHeight = this.add(new NumberSetting("Beam Height", "How tall the beams are.", 60.0, 5.0, 256.0, 5.0).suffix(" blocks"));
    public final BooleanSetting labels = this.add(new BooleanSetting("Labels", "Shows each waypoint's name and distance.", true));
    public final BooleanSetting removeNearest = this.add(new BooleanSetting("Remove Nearest", "Deletes the waypoint closest to you.", false));
    public final BooleanSetting clear = this.add(new BooleanSetting("Clear Here", "Deletes every waypoint on this server.", false));
    private final List<Waypoint> waypoints = new ArrayList<>();
    private boolean keyWasDown;

    public Waypoints() {
        super(Visuals.Group.WORLD, "Waypoints", "Beams and names marking places you want to find again.");
        this.load();
    }

    private record Waypoint(String name, String server, String dimension, int x, int y, int z) {
    }

    private static String server() {
        ServerData data = mc.getCurrentServer();
        if (data != null) return data.ip;
        return mc.getSingleplayerServer() == null ? "" : "singleplayer/" + mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT).normalize().getFileName();
    }

    private static String dimension() {
        return mc.level == null ? "" : mc.level.dimension().identifier().toString();
    }

    private List<Waypoint> here() {
        String server = server(), dimension = dimension();
        return this.waypoints.stream().filter(w -> w.server.equals(server) && w.dimension.equals(dimension)).toList();
    }

    @Override
    void tick() {
        if (mc.player == null || mc.level == null) return;
        boolean down = mc.gui.screen() == null && this.setKey.isDown();
        if (down && !this.keyWasDown) this.addHere();
        this.keyWasDown = down;
    }

    private void addHere() {
        String server = server();
        int number = 1;
        while (this.named(server, "Waypoint " + number)) number++;
        Waypoint at = new Waypoint("Waypoint " + number, server, dimension(), mc.player.getBlockX(), mc.player.getBlockY(), mc.player.getBlockZ());
        this.waypoints.add(at);
        this.save();
        mc.player.sendOverlayMessage(Component.literal("Set " + at.name + " at " + at.x + " " + at.y + " " + at.z));
    }

    private boolean named(String server, String name) {
        return this.waypoints.stream().anyMatch(w -> w.server.equals(server) && w.name.equals(name));
    }

    /** Two of the options are buttons: they do their job and switch themselves off. */
    @Override
    void onSettingChanged(Option<?> setting) {
        if (setting == this.removeNearest && this.removeNearest.get()) {
            this.removeNearest.set(false);
            if (mc.player == null) return;
            this.here().stream().min(Comparator.comparingDouble(w -> mc.player.distanceToSqr(w.x + 0.5, w.y, w.z + 0.5))).ifPresent(this.waypoints::remove);
            this.save();
        } else if (setting == this.clear && this.clear.get()) {
            this.clear.set(false);
            if (mc.player == null) return;
            String server = server();
            this.waypoints.removeIf(w -> w.server.equals(server));
            this.save();
        }
    }

    private int colorOf(Waypoint w) { return WorldOverlay.color(this.colorMode, this.color, (this.waypoints.indexOf(w) + 1) * 0.17F); }

    @Override
    void render(WorldOverlay.Frame frame) {
        if (!this.beam.get()) return;
        for (Waypoint w : this.here()) {
            int c = this.colorOf(w);
            double x = w.x + 0.5, z = w.z + 0.5, top = w.y + this.beamHeight.get();
            frame.line(x, w.y, z, x, top, z, 7.0F, WorldOverlay.alpha(c, 0.18F));
            frame.line(x, w.y, z, x, top, z, 2.5F, WorldOverlay.alpha(c, 0.85F));
            frame.ring(x, w.y + 0.02, z, 0.45, 24, 2.0F, WorldOverlay.alpha(c, 0.8F));
        }
    }

    @Override
    void labels(WorldOverlay.Frame frame) {
        if (!this.labels.get()) return;
        for (Waypoint w : this.here()) {
            double x = w.x + 0.5, z = w.z + 0.5;
            if (!frame.project(x, w.y + 1.6, z)) continue;
            float sx = Mth.clamp(frame.sx, 60.0F, Math.max(60, frame.screenW - 60)), sy = Mth.clamp(frame.sy, 40.0F, Math.max(40, frame.screenH - 10));
            frame.label(w.name, Math.round(Math.sqrt(mc.player.distanceToSqr(x, w.y, z))) + "m", sx, sy, this.colorOf(w));
        }
    }

    private void save() {
        JsonArray all = new JsonArray();
        for (Waypoint w : this.waypoints) {
            JsonObject o = new JsonObject();
            o.addProperty("name", w.name);
            o.addProperty("server", w.server);
            o.addProperty("dimension", w.dimension);
            o.addProperty("x", w.x);
            o.addProperty("y", w.y);
            o.addProperty("z", w.z);
            all.add(o);
        }
        String json = new GsonBuilder().setPrettyPrinting().create().toJson(all);
        Config.io(() -> {
            try {
                Config.replace(FILE, json);
            } catch (IOException e) {
                LOGGER.error("[Aqua] waypoints not saved", e);
            }
        });
    }

    private void load() {
        if (!Files.exists(FILE)) return;
        try {
            for (JsonElement e : JsonParser.parseString(Files.readString(FILE)).getAsJsonArray()) {
                JsonObject o = e.getAsJsonObject();
                this.waypoints.add(new Waypoint(o.get("name").getAsString(), o.get("server").getAsString(), o.get("dimension").getAsString(),
                    o.get("x").getAsInt(), o.get("y").getAsInt(), o.get("z").getAsInt()));
            }
        } catch (IOException | RuntimeException e) {
            LOGGER.error("[Aqua] waypoints not read; they are kept in a .bak file", e);
            try {
                Files.copy(FILE, FILE.resolveSibling(FILE.getFileName() + ".bak"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException again) {
                LOGGER.error("[Aqua] waypoints not backed up", again);
            }
        }
    }
}
