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

    // === 1. Килл-эффекты (1..16) ===
    public boolean killEffectsEnabled = true;
    public int killEffectId = 15; // 15 = Шахед, 16 = Захват Вардена
    public float killEffectScale = 1.0f;

    // === 2. Cosmetics (всё в одной вкладке: Крылья, Нимбы, Шапки, 4 ИИ-пета, Плащи, 3D-Мечи, 3D-Булавы) ===
    public int selectedWings = 1;    // 0..15
    public int selectedHalo = 1;     // 0..15
    public int selectedHat = 0;      // 0..15
    public int selectedPet = 2;      // 0 = выкл, 1 = ChatGPT, 2 = Claude, 3 = DeepSeek, 4 = Gemini
    public int selectedCape = 0;     // 0..15
    public int customSwordStyle = 1; // 0 = ваниль, 1..6 = 3D-Мечи (вкл. Катана и Магическая Коса)
    public int customMaceStyle = 1;  // 0 = ваниль, 1..5 = 3D-Булавы
    public boolean autoFitHelmet = true;

    // === 3. Visuals (Волны при прыжке, Шлейфы, Урон и частицы, China Hat, Броня/Тотемы, Punchy! 3D-Руки, Aspect Ratio) ===
    public boolean jumpWavesEnabled = true;
    public boolean trailsEnabled = true;
    public boolean hitParticlesEnabled = true;
    public boolean chinaHatEnabled = false;
    public boolean armorTotemHudEnabled = true;
    public boolean punchyHandsEnabled = true;
    public float handOffsetX = 0.05f;
    public float handOffsetY = -0.04f;
    public float handOffsetZ = -0.07f;
    public float handScale = 1.0f;
    public float punchySpringStiffness = 1.0f;

    // === 4. TargetESP (7 режимов) и Скруглённый TargetHUD ===
    public boolean targetEspEnabled = true;
    public boolean targetHudEnabled = true;
    public int targetEspMode = 1; // 1..7
    public int targetEspColor = 0xFFFF5722;

    // === 5. Атмосфера и Мир ===
    public boolean customSkyEnabled = true;
    public int skyPreset = 1;
    public boolean whiteSnowEnabled = true;
    public int snowRadius = 64;
    public float snowBrightness = 1.0f;

    // === 6. Медиа, Dynamic Island и World Lyrics ===
    public boolean dynamicIslandEnabled = true;
    public boolean worldLyricsEnabled = true;
    public float lyricsScale = 1.15f;

    // === 7. Интерфейс, Загрузка без лого, Press Any Key, Main Menu + Customization ===
    public boolean customSplashEnabled = true;
    public boolean pressAnyKeyEnabled = true;
    public boolean customMainMenuEnabled = true;
    public int mainMenuBackgroundId = 1; // 1..4 кастом-фоны в Customization
    public boolean ps5MenusEnabled = true;
    public String customAccountName = "";
    public int accentColor = 0xFFFF5722;

    // === 8. Kill Phrases ===
    public boolean killPhrasesEnabled = true;
    public boolean killPhrasesSendToChat = false;
    public int selectedPhraseIndex = 0;
    public String customKillPhrase = "Свет придаёт мне силу! Короля не убить.";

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
