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

    // === COMBAT ===
    public boolean targetEspEnabled = true;
    public int targetEspMode = 1; // 1=Shackles (Цепи-оковы), 2=Солнечное Кольцо, 3=Призраки, 4=3D-Ромб, 5=Руны, 6=Спираль ДНК, 7=Орбитальные Клинки, 8=Пульс-Сфера
    public int targetFilter = 0;  // 0=Все, 1=Игроки, 2=Мобы
    public boolean targetEspShaderGlow = true;
    public int targetEspColor = 0xFFFF5722;

    public boolean hitColorEnabled = true;
    public int customHitColor = 0xFFFF5722;
    public boolean hitParticlesEnabled = true;
    public boolean damagePopupsEnabled = true;

    public boolean killEffectsEnabled = true;
    public int killEffectId = 16; // 1..16 (11=Цепи Тьмы под пол, 15=Шахед, 16=Захват Вардена под пол)
    public boolean killEffectShaderGlow = true;
    public float killEffectScale = 1.0f;

    public boolean killPhrasesEnabled = true;
    public boolean killPhrasesMobs = true;
    public boolean killPhrasesSendToChat = false;
    public int selectedPhraseIndex = 0; // -1 = свой текст из поля ввода
    public String customKillPhrase = "Свет придаёт мне силу! Короля не убить.";

    // === RENDER (Визуалы мира и рук) ===
    public boolean punchyHandsEnabled = true;
    public boolean punchyHideSleeve = true; // Убирает ванильный рукав как в Punchy!
    public float handOffsetX = 0.05f;
    public float handOffsetY = -0.04f;
    public float handOffsetZ = -0.07f;
    public float handScale = 1.0f;
    public float punchySpringStiffness = 1.0f;
    public int swingAnimationMode = 1; // 1=Punchy, 2=Плавный разрез, 3=Круговой, 4=Мощный удар

    public boolean whiteSnowEnabled = true;
    public boolean blizzardEnabled = true; // Кинематографичная метель как в Pulse Visuals
    public int snowRadius = 1000;
    public float snowBrightness = 1.0f;

    public boolean customSkyEnabled = true;
    public int skyPreset = 1;
    public boolean customSunEnabled = true;
    public boolean customTimeEnabled = false;
    public long customWorldTime = 18000L;
    public boolean customFogEnabled = true;
    public int customFogColor = 0xFF141824;
    public float fogDensity = 1.0f;
    public boolean fullbrightEnabled = false;

    public boolean jumpWavesEnabled = true;
    public boolean trailsEnabled = true;
    public boolean playerAuraEnabled = true;
    public boolean blockOverlayEnabled = true;
    public boolean itemPhysicsEnabled = true;
    public boolean shaderBloomGlow = true;

    // === MISC (Перетаскиваемые HUD-элементы при открытом чате!) ===
    public boolean dynamicIslandEnabled = true;
    public int dynamicIslandX = -1, dynamicIslandY = 8;

    public boolean targetHudEnabled = true;
    public int targetHudX = -1, targetHudY = -1;

    public boolean watermarkEnabled = true;
    public int watermarkX = 10, watermarkY = 10;

    public boolean worldLyricsEnabled = true;
    public int lyricsX = -1, lyricsY = -1;

    public boolean armorTotemHudEnabled = true;
    public int armorHudX = -1, armorHudY = -1;

    public int cornerPetX = -1, cornerPetY = -1;

    // === COSMETICS (Только на тебе, без дублирования на чужих игроков) ===
    public int selectedWings = 1;     // 0..15
    public int selectedHalo = 1;      // 0..15
    public int selectedHat = 0;       // 0..15
    public boolean chinaHatEnabled = false;
    public int selectedCape = 0;      // 0..15
    public int selectedPet = 2;       // 0=выкл, 1=ChatGPT, 2=Claude, 3=DeepSeek, 4=Gemini (в правом нижнем углу!)
    public int customSwordStyle = 1;  // 0..20 (20 Живых 3D-Мечей!)
    public int customMaceStyle = 1;   // 0..5 (5 3D-Булав)
    public boolean autoFitHelmet = true;

    // === APPEARANCE & THEMES ===
    public boolean customSplashEnabled = true;
    public boolean clockScreenEnabled = true; // Большие часы вместо Press Any Key
    public boolean customMainMenuEnabled = true;
    public boolean ps5MenusEnabled = true;
    public boolean smoothWorldLoadingEnabled = true; // Скруглённый экран «Заходим в мир...»
    public String customAccountName = "";
    public int accentColor = 0xFFFF5722;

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

    public static void resetDefaults() {
        INSTANCE = new VisualConfig();
        save();
    }
}
