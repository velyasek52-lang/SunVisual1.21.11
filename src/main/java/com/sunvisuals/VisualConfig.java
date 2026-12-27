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

    // === 1. Килл-эффекты (1..16, русские названия, дубль жертвы, Шахед и Варден) ===
    public boolean killEffectsEnabled = true;
    public int killEffectId = 15; // 15 = Удар Шахеда, 16 = Захват Вардена
    public float killEffectScale = 1.0f;
    public int killEffectColor = 0xFFFF9E00;

    // === 2. Косметика (5 категорий по 15 видов = 75 штук, 0 = выкл, 1..15 = вид) ===
    public int selectedWings = 1;
    public int selectedHalo = 1;
    public int selectedHat = 0;
    public int selectedPet = 1;
    public int selectedCape = 0;
    public boolean autoFitHelmet = true;
    public int cosmeticPrimaryColor = 0xFFFF9E00;
    public int cosmeticSecondaryColor = 0xFFFF3D00;

    // === 3. 3D-Руки (как в Punchy) + Кастом Меч и Булава ===
    public boolean punchyHandsEnabled = true;
    public float handOffsetX = 0.08f;
    public float handOffsetY = -0.05f;
    public float handOffsetZ = -0.10f;
    public float handScale = 1.0f;
    public float swingSpeed = 1.15f;

    public int customSwordStyle = 1; // 0 = Ваниль, 1..6 = Кастом 3D-мечи
    public int customMaceStyle = 1;  // 0 = Ваниль, 1..5 = Кастом 3D-булавы

    // === 4. TargetESP ===
    public boolean targetEspEnabled = true;
    public int targetEspMode = 1; // 1 = Кольцо, 2 = Призраки, 3 = Ромб
    public int targetEspColor = 0xFFFF9E00;

    // === 5. Атмосфера и Мир (Небо, Снег на всю карту, Время, Погода, Туман) ===
    public boolean customSkyEnabled = true;
    public int skyPreset = 1; // 1 = Закат Солнца, 2 = Глубокий Космос, 3 = Киберпанк, 4 = Северное Сияние, 5 = Ночь
    public boolean whiteSnowEnabled = true;
    public int snowRadius = 64; // Радиус снега по карте (32..96 блоков)
    public boolean snowfallParticles = true; // Падающий снег в атмосфере

    public boolean customTimeEnabled = false;
    public long customWorldTime = 13000L; // Закат/ночь
    public boolean customFogEnabled = true;
    public int customFogColor = 0xFF1A1423;
    public float fogDistanceMultiplier = 1.2f;
    public boolean fullbrightEnabled = false;

    // === 6. Медиа (Dynamic Island и World Lyrics) ===
    public boolean dynamicIslandEnabled = true;
    public boolean worldLyricsEnabled = true;
    public float lyricsScale = 1.0f;

    // === 7. Интерфейс, Main Menu, PS5-меню и загрузка ===
    public boolean customSplashEnabled = true;
    public boolean pressAnyKeyEnabled = true;
    public boolean customMainMenuEnabled = true;
    public boolean ps5MenusEnabled = true;
    public String customAccountName = "";
    public int accentColor = 0xFFFF9E00;

    public static void load() {
            // === 8. Kill Phrases (Фразы после убийства) ===
    public boolean killPhrasesEnabled = true;
    public boolean killPhrasesSendToChat = false; // false = показывать красивым баннером на экране, true = писать в чат
    public int selectedPhraseIndex = 0; // 0 = случайная из списка, 1..N = конкретная, или своя
    public String customKillPhrase = "Свет придаёт мне силу! Короля не убить.";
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
