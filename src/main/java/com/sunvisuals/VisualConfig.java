package com.sunvisuals.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public class VisualConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("sunvisuals.json");

    public static VisualConfig INSTANCE = new VisualConfig();

    // === 1. Килл-эффекты (1..16, где 16 = Warden) ===
    public boolean killEffectsEnabled = true;
    public int killEffectId = 16;
    public float killEffectScale = 1.0f;
    public int killEffectColor = 0xFF00E5FF;

    // === 2. Косметика на игроке ===
    public boolean wingsEnabled = true;
    public int wingsStyle = 1;
    public int wingsColorPrimary = 0xFFFFB700;
    public int wingsColorSecondary = 0xFFFF5500;
    public float wingsScale = 1.0f;

    public boolean haloEnabled = true;
    public int haloColor = 0xFFFFD700;
    public boolean hatEnabled = false;
    public boolean autoFitHelmet = true;
    public boolean capeEnabled = true;

    // === 3. Мир (небо и снег) ===
    public boolean cleanSkyEnabled = true;
    public int skyTopColor = 0xFF1A2A6C;
    public int skyBottomColor = 0xFFB21F1F;

    public boolean whiteSnowEnabled = true;
    public float snowBrightness = 1.0f;

    // === 4. Медиа и HUD ===
    public boolean dynamicIslandEnabled = true;
    public boolean worldLyricsEnabled = true;
    public float lyricsScale = 1.0f;

    // === 5. Интерфейс и загрузка ===
    public boolean customSplashEnabled = true;
    public int accentColor = 0xFFFF9E00;

    public static void load() {
        try {
            if (Files.exists(CONFIG_PATH)) {
                try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
                    VisualConfig loaded = GSON.fromJson(reader, VisualConfig.class);
                    if (loaded != null) {
                        INSTANCE = loaded;
                    }
                }
            } else {
                save();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
                GSON.toJson(INSTANCE, writer);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
