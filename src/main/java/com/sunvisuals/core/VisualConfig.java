package com.sunvisuals.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public class VisualConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_DIR = FabricLoader.getInstance().getConfigDir().resolve("sunvisuals");

    public static VisualConfig INSTANCE = new VisualConfig();
    public static String activeConfigName = "default";

    // === COMBAT ===
    public boolean targetEspEnabled = true;
    public int targetEspMode = 1; // 1..8 (1=Shackles)
    public int targetFilter = 0;  // 0=Все, 1=Игроки, 2=Мобы
    public boolean targetEspShaderGlow = true;
    public int targetEspColor = 0xFFFF5722;

    public boolean hitColorEnabled = true;
    public int customHitColor = 0xFFFF5722;
    public boolean hitParticlesEnabled = true;
    public boolean damagePopupsEnabled = true;

    public boolean killPhrasesEnabled = true;
    public boolean killPhrasesMobs = true;
    public boolean killPhrasesSendToChat = false;
    public int selectedPhraseIndex = 0;
    public String customKillPhrase = "С Новым Годом, {name}! Короля не убить.";

    // === RENDER ===
    public boolean punchyHandsEnabled = true;
    public boolean punchyHideSleeve = true;
    public float handOffsetX = 0.05f;
    public float handOffsetY = -0.04f;
    public float handOffsetZ = -0.07f;
    public float handScale = 1.0f;
    public float punchySpringStiffness = 1.0f;
    public int swingAnimationMode = 1;

    public boolean whiteSnowEnabled = true;
    public boolean blizzardEnabled = true;
    public boolean frostBreathEnabled = true;
    public boolean snowDriftEnabled = true;
    public int snowRadius = 256;
    public float snowBrightness = 1.0f;

    public boolean customSkyEnabled = true;
    public int skyPreset = 4;
    public boolean customSunEnabled = true;
    public boolean fullbrightEnabled = false;

    public boolean jumpWavesEnabled = true;
    public boolean trailsEnabled = true;
    public boolean playerAuraEnabled = true;
    public boolean shaderBloomGlow = true;

    // === MISC ===
    public boolean dynamicIslandEnabled = true;
    public boolean holidayGarlandEnabled = true;
    public int dynamicIslandX = -1, dynamicIslandY = 8;

    public boolean targetHudEnabled = true;
    public int targetHudX = -1, targetHudY = -1;

    public boolean worldLyricsEnabled = true;
    public boolean armorTotemHudEnabled = true;
    public int armorHudX = -1, armorHudY = -1;

    public int cornerPetX = -1, cornerPetY = -1;

    // === COSMETICS ===
    public int selectedWings = 1;
    public int selectedHalo = 1;
    public int selectedHat = 0;
    public boolean chinaHatEnabled = false;
    public int selectedCape = 0;
    public int selectedPet = 2;       // 0=выкл, 1=ChatGPT, 2=Claude, 3=DeepSeek, 4=Gemini
    public int customSwordStyle = 21; // 1..22
    public int customMaceStyle = 1;   // 1..5
    public boolean killEffectsEnabled = true;
    public int killEffectId = 17;     // 1..22
    public boolean killEffectShaderGlow = true;
    public float killEffectScale = 1.0f;
    public boolean autoFitHelmet = true;

    // === HIDDEN DEFAULTS ===
    public boolean customSplashEnabled = true;
    public boolean clockScreenEnabled = true;
    public boolean customMainMenuEnabled = true;
    public boolean ps5MenusEnabled = true;
    public boolean smoothWorldLoadingEnabled = true;
    public boolean guiSnowEnabled = true;
    public String customAccountName = "";
    public int accentColor = 0xFF00E5FF;

    public static void load() {
        loadNamed(activeConfigName);
    }

    public static void save() {
        saveNamed(activeConfigName);
    }

    public static void saveNamed(String rawName) {
        String clean = sanitizeName(rawName);
        activeConfigName = clean;
        try {
            Files.createDirectories(CONFIG_DIR);
            Path target = CONFIG_DIR.resolve(clean + ".sunvis");
            try (Writer writer = Files.newBufferedWriter(target)) {
                GSON.toJson(INSTANCE, writer);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static boolean loadNamed(String rawName) {
        String clean = sanitizeName(rawName);
        try {
            Files.createDirectories(CONFIG_DIR);
            Path target = CONFIG_DIR.resolve(clean + ".sunvis");
            if (Files.exists(target)) {
                try (Reader reader = Files.newBufferedReader(target)) {
                    VisualConfig loaded = GSON.fromJson(reader, VisualConfig.class);
                    if (loaded != null) {
                        INSTANCE = loaded;
                        activeConfigName = clean;
                        return true;
                    }
                }
            } else if ("default".equals(clean)) {
                saveNamed("default");
                return true;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    public static void deleteNamed(String rawName) {
        String clean = sanitizeName(rawName);
        if ("default".equals(clean)) return;
        try {
            Files.deleteIfExists(CONFIG_DIR.resolve(clean + ".sunvis"));
            if (clean.equals(activeConfigName)) {
                loadNamed("default");
            }
        } catch (Exception ignored) {
        }
    }

    public static List<String> listConfigs() {
        List<String> list = new ArrayList<>();
        try {
            Files.createDirectories(CONFIG_DIR);
            try (Stream<Path> stream = Files.list(CONFIG_DIR)) {
                stream.filter(p -> p.toString().endsWith(".sunvis"))
                        .forEach(p -> {
                            String fn = p.getFileName().toString();
                            list.add(fn.substring(0, fn.length() - 7));
                        });
            }
        } catch (Exception ignored) {
        }
        if (list.isEmpty()) {
            saveNamed("default");
            list.add("default");
        }
        return list;
    }

    private static String sanitizeName(String name) {
        if (name == null) return "default";
        String s = name.trim().replaceAll("[^a-zA-Z0-9а-яА-ЯёЁ_-]", "");
        return s.isEmpty() ? "default" : s;
    }

    public static void resetDefaults() {
        INSTANCE = new VisualConfig();
        saveNamed(activeConfigName);
    }
}
