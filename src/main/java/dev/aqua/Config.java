package dev.aqua;

import com.google.gson.Gson;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

public final class Config {
    public static final class Data { public String name = ""; public boolean setupDone; }
    public static Data data = new Data();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("aqua_client_config.json");

    static void load() {
        try {
            if (Files.exists(FILE)) {
                Data d = new Gson().fromJson(Files.readString(FILE), Data.class);
                if (d != null && d.name != null) data = d;
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[Aqua] config load failed: " + e);
        }
    }

    static void save() {
        try {
            Files.writeString(FILE, new Gson().toJson(data));
        } catch (IOException e) {
            System.err.println("[Aqua] config save failed: " + e);
        }
    }
}
