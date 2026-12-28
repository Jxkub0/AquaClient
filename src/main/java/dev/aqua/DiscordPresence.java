/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import com.google.gson.JsonObject;
import java.util.regex.Pattern;
import meteordevelopment.meteorclient.settings.Setting;
import net.minecraft.client.multiplayer.ServerData;

/** Discord Rich Presence, and nothing else of Discord. */
final class DiscordPresence extends Visual {
    /** 55N's registered application, used with its author's permission. */
    private static final String APPLICATION = "1566215364507869299";
    private static final Pattern ID = Pattern.compile("\\d{17,20}"), RAW_ADDRESS = Pattern.compile("[\\d.:\\[\\]]*|(?i)localhost(:\\d+)?|.*:.*:.*");
    private static final int EVERY = 20, MAX = 128;

    private final Setting<String> status = text("status", "The first line. Leave it empty for the default.", "");
    private final Setting<Boolean> showPlace = flag("show-world", "Show the world or server you play on. A bare IP address is never shown.", true);
    private final Setting<Boolean> showTime = flag("show-time", "Show how long you have been playing.", true);
    private final Setting<String> application = text("application-id",
        "Discord titles the status with this application's name. Make your own at discord.com/developers to change it.", APPLICATION);
    private DiscordIpc ipc;
    private String connected = "";
    private long since;
    private int ticks;

    DiscordPresence() { super(Visuals.Group.SOCIAL, "discord-presence", "Shows on your Discord profile that you play with Aqua Client."); }

    @Override
    public void onActivate() {
        since = System.currentTimeMillis() / 1000;
        ticks = 0;
    }

    @Override
    public void onDeactivate() {
        if (ipc != null) ipc.stop();
        ipc = null;
    }

    void tick() {
        if (!isActive() || ticks++ % EVERY != 0) return;
        String id = ID.matcher(application.get().strip()).matches() ? application.get().strip() : APPLICATION;
        if (ipc != null && !id.equals(connected)) onDeactivate();
        if (ipc == null) ipc = new DiscordIpc(connected = id);
        ipc.show(hidden() ? null : activity());
    }

    private JsonObject activity() {
        JsonObject activity = new JsonObject();
        String first = status.get().strip();
        // Discord refuses lines of a single character.
        activity.addProperty("details", cut(first.length() < 2 ? "Aqua Client • Minecraft " + AddonStore.GAME : first));
        activity.addProperty("state", cut(place()));
        if (showTime.get()) {
            JsonObject times = new JsonObject();
            times.addProperty("start", since);
            activity.add("timestamps", times);
        }
        return activity;
    }

    private static String cut(String s) { return s.length() > MAX ? s.substring(0, MAX - 1) + "…" : s; }

    private String place() {
        if (mc.level == null || mc.player == null) return "In the menus";
        var own = mc.getSingleplayerServer();
        if (own != null) return showPlace.get() ? "Singleplayer: " + own.getWorldData().getLevelName() : "Playing singleplayer";
        ServerData server = mc.getCurrentServer();
        if (server != null && server.isRealm()) return "Playing on Realms";
        return server == null || !showPlace.get() || RAW_ADDRESS.matcher(server.ip).matches() ? "Playing multiplayer" : "Playing on " + server.ip;
    }
}
