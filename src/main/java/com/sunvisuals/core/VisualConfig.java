package com.sunvisuals.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

public class VisualConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_DIR = FabricLoader.getInstance().getConfigDir().resolve("sunvisuals_configs");
    private static final Path LEGACY_CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("sunvisuals.json");

    public static String activeConfigName = "default";
    public static VisualConfig INSTANCE = new VisualConfig();

    // Общие настройки UI и PS5-меню
    public boolean ps5MenusEnabled = true;
    public boolean customMainMenuEnabled = true;
    public boolean clockScreenEnabled = true;
    public boolean smoothWorldLoadingEnabled = true;
    public String customAccountName = "";
    public int accentColor = 0xFF00E5FF;
    public boolean guiSnowEnabled = true;

    // Smooth Camera (плавная камера как в CS2 / CS:GO)
    public boolean smoothCameraEnabled = true;
    public float smoothCameraSpeed = 0.25f;
    public float thirdPersonDistance = 4.2f;

    // 3D Items & Hands (HMI) + Инерция камеры + ViewModel X/Y/Z
    public boolean punchyHandsEnabled = true;
    public boolean hmiHandWithItems = true;
    public int swingAnimationMode = 1;
    public float punchySpringStiffness = 1.0f;
    public boolean punchyHideSleeve = true;
    public boolean handCameraSway = true;
    public float viewModelOffsetX = 0.0f;
    public float viewModelOffsetY = 0.0f;
    public float viewModelOffsetZ = 0.0f;

    // Легитные PvP-индикаторы (без круга у прицела)
    public boolean critCrosshairEnabled = false;
    public boolean potionTimersHudEnabled = true;
    public boolean armorDurabilityHudEnabled = true;

    // Реалистичный поблочный снег + Метель + Позёмка + Морозное дыхание
    public boolean whiteSnowEnabled = true;
    public int snowRadius = 128;
    public float snowBrightness = 0.98f;
    public boolean blizzardEnabled = true;
    public boolean snowDriftEnabled = true;
    public boolean frostBreathEnabled = true;

    // Небо, Солнце и Шейдеры
    public boolean customSkyEnabled = true;
    public int skyPreset = 1;
    public boolean customSunEnabled = true;
    public boolean fullbrightEnabled = false;
    public boolean shaderBloomGlow = true;

    // Косметика
    public int selectedWings = 0;
    public int selectedHalo = 0;
    public int selectedHat = 0;
    public int selectedPet = 2;
    public int selectedCape = 0;
    public boolean chinaHatEnabled = false;
    public boolean autoFitHelmet = true;

    // Pack Studio: Мечи и Булавы (.png)
    public int customSwordStyle = 0;
    public int customMaceStyle = 0;

    // TargetESP + Hit Visuals + Атмосфера
    public boolean targetEspEnabled = true;
    public int targetEspMode = 1;
    public int targetFilter = 0;
    public int targetEspColor = 0xFF00E5FF;
    public boolean targetEspShaderGlow = true;
    public boolean hitColorEnabled = true;
    public boolean hitParticlesEnabled = true;
    public boolean damagePopupsEnabled = true;
    public boolean jumpWavesEnabled = true;
    public boolean trailsEnabled = true;
    public boolean playerAuraEnabled = true;

    // Kill Effects (22 шт.) и Kill Phrases
    public boolean killEffectsEnabled = true;
    public int killEffectId = 16;
    public boolean killPhrasesEnabled = false;
    public boolean killPhrasesMobs = false;
    public boolean killPhrasesSendToChat = false;
    public int selectedPhraseIndex = 0;
    public String customKillPhrase = "GG, {target}!";

    // HUD и Dynamic Island + World Lyrics
    public boolean dynamicIslandEnabled = true;
    public boolean holidayGarlandEnabled = true;
    public boolean worldLyricsEnabled = true;
    public boolean targetHudEnabled = true;
    public boolean armorTotemHudEnabled = true;

    // Позиции перетаскиваемых HUD
    public int dynamicIslandX = -1;
    public int dynamicIslandY = 8;
    public int targetHudX = -1;
    public int targetHudY = -1;
    public int armorHudX = -1;
    public int armorHudY = -1;
    public int cornerPetX = -1;
    public int cornerPetY = -1;

    private static Path resolveConfigPath(String name) {
        String safe = (name == null || name.isBlank()) ? "default" : name.replaceAll("[^a-zA-Z0-9_\\-а-яА-Я]", "_");
        return CONFIG_DIR.resolve(safe + ".sunvis");
    }

    public static void load() {
        try {
            Files.createDirectories(CONFIG_DIR);
            Path target = resolveConfigPath(activeConfigName);
            if (!Files.exists(target) && Files.exists(LEGACY_CONFIG_PATH)) {
                Files.copy(LEGACY_CONFIG_PATH, target);
            }
            if (Files.exists(target)) {
                String json = Files.readString(target);
                VisualConfig loaded = GSON.fromJson(json, VisualConfig.class);
                if (loaded != null) {
                    INSTANCE = loaded;
                    return;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        save();
    }

    public static void save() {
        saveNamed(activeConfigName);
    }

    public static void saveNamed(String name) {
        try {
            Files.createDirectories(CONFIG_DIR);
            String clean = (name == null || name.isBlank()) ? "default" : name.trim();
            activeConfigName = clean;
            Files.writeString(resolveConfigPath(clean), GSON.toJson(INSTANCE));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static boolean loadNamed(String name) {
        try {
            Path p = resolveConfigPath(name);
            if (!Files.exists(p)) return false;
            VisualConfig loaded = GSON.fromJson(Files.readString(p), VisualConfig.class);
            if (loaded != null) {
                INSTANCE = loaded;
                activeConfigName = name;
                return true;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    public static boolean deleteNamed(String name) {
        if ("default".equalsIgnoreCase(name)) return false;
        try {
            boolean deleted = Files.deleteIfExists(resolveConfigPath(name));
            if (deleted && name.equalsIgnoreCase(activeConfigName)) {
                activeConfigName = "default";
                load();
            }
            return deleted;
        } catch (IOException e) {
            return false;
        }
    }

    public static List listConfigs() {
        List result = new ArrayList();
        try {
            Files.createDirectories(CONFIG_DIR);
            try (Stream stream = Files.list(CONFIG_DIR)) {
                stream.forEach(obj -> {
                    Path p = (Path) obj;
                    String fn = p.getFileName().toString();
                    if (fn.endsWith(".sunvis")) {
                        result.add(fn.substring(0, fn.length() - 7));
                    }
                });
            }
        } catch (IOException ignored) {
        }
        if (!result.contains("default")) {
            result.add(0, "default");
        }
        Collections.sort(result);
        return result;
    }
}
