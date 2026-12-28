package dev.nova;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

public final class Config {
    public static final class Mod {
        public boolean on = true;
        public int x, y, color = 0xFFFFFFFF;
        public float scale = 1f;
        public boolean background = true, shadow = true;
        transient int w = 50, h = 8;
        Mod() {}
        Mod(int x, int y) { this.x = x; this.y = y; }
    }

    /** Video settings saved before the FPS preset, so it can be undone. */
    public static final class Video {
        int render, simulation, fpsLimit, blend;
        double entityDistance;
        boolean vsync, shadows;
    }

    /** Category name first, then its mods. */
    static final String[][] GROUPS = {
        {"HUD", "FPS", "Frame time", "CPS", "Keystrokes", "Clock", "Date", "Session", "Stopwatch", "Memory", "Ping", "Server"},
        {"PvP", "Armor", "Potions", "Arrows", "Totems", "Held item", "Target", "Saturation", "Crosshair dot"},
        {"World", "Coordinates", "Direction", "Rotation", "Speed", "Day"}
    };

    public Map<String, Mod> mods = new LinkedHashMap<>();
    public Video previousVideo;
    public String cape = "none";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("nova-client.json");

    static Config load() {
        Config c = null;
        try {
            if (Files.exists(FILE)) c = GSON.fromJson(Files.readString(FILE), Config.class);
        } catch (IOException | RuntimeException e) {
            System.err.println("[NOVA] Could not read config: " + e);
        }
        if (c == null) c = new Config();
        int i = 0;
        for (String[] group : GROUPS) {
            for (int j = 1; j < group.length; j++, i++) {
                Mod m = new Mod(4 + i / 12 * 100, 4 + i % 12 * 14);
                m.on = group[j].equals("FPS");
                c.mods.putIfAbsent(group[j], m);
            }
        }
        return c;
    }

    void save() {
        try {
            Files.writeString(FILE, GSON.toJson(this));
        } catch (IOException e) {
            System.err.println("[NOVA] Could not save config: " + e);
        }
    }
}
