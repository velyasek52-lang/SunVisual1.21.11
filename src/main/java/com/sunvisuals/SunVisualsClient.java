package com.sunvisuals;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.CreateWorldScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.network.MultiplayerServerListPinger;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.option.ServerList;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.network.NetworkingBackend;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.Heightmap;
import net.minecraft.world.level.storage.LevelSummary;
import org.lwjgl.glfw.GLFW;

import java.awt.Color;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class SunVisualsClient implements ClientModInitializer {

    public static class ModConfig {
        public boolean watermark = true;
        public boolean worldLyrics = true;
        public boolean customHotbar = true;
        public boolean targetHud = true;
        public boolean keystrokes = true;
        public boolean keystrokesCps = true;
        public boolean customCrosshair = true;
        public int crosshairSize = 5;
        public boolean hitMarkers = true;
        public boolean nameBadge = true;
        public boolean jumpCircles = true;
        public int jumpCircleStyle = 0;
        public float jumpCircleRadius = 1.45f;
        public boolean playerTrails = true;
        public float trailLength = 0.85f;
        public boolean chinaHat = true;
        public int chinaHatStyle = 0;
        public boolean auraRings = false;
        public int targetEspStyle = 0;

        public boolean atmosphereEnabled = true;
        public int customSkyMode = 1;
        public int atmosphereWeatherMode = 0;
        public boolean snowOnBlocks = true;
        public boolean fogEnabled = true;
        public int fogColorMode = 0;
        public int fogCustomColor = 0xFFFFFFFF;
        public float fogAlpha = 0.60f;
        public int timePreset = 0;
        public boolean fullbright = false;

        public boolean autoSprint = true;
        public boolean damageIndicator = true;
        public boolean hitParticles = true;
        public int particleCount = 14;
        public boolean entityEsp = false;
        public boolean optimizeVisuals = false;
        public boolean optimizeParticles = false;
        public boolean lowFire = true;
        public boolean noHurtCam = true;
        public boolean customMenu = true;
        public int aiPetType = 1;

        public boolean cosmeticsEnabled = true;
        public int wingType = 1;
        public int wingTexture = 0;
        public int wingColorMode = 0;
        public int wingCustomColor = 0xFFF59E0B;

        public int hatType = 1;
        public int hatTexture = 1;
        public int hatColorMode = 0;
        public int hatCustomColor = 0xFF65A30D;

        public int capeType = 1;
        public int capeTexture = 0;
        public int capeColorMode = 0;
        public int capeCustomColor = 0xFFF59E0B;

        public int petType = 1;
        public int petTexture = 1;
        public int petColorMode = 0;
        public int petCustomColor = 0xFFEA580C;
        public float cosmeticScale = 1.0f;

        public int killEffectType = 15;
        public int killEffectColorMode = 0;
        public int killEffectCustomColor = 0xFFF59E0B;
        public int shahedColorMode = 0;
        public boolean killEffectSounds = true;
        public float killEffectScale = 1.0f;

        public boolean killSayEnabled = false;
        public int killSayPreset = 0;
        public String killSayCustom = "Свет придаёт мне силу!";

        public int themeMode = 0;
        public int presetIndex = 0;
        public float customHue = 0.08f;
        public int bgIndex = 0;

        public int hudX = 22;
        public int hudY = 66;
        public int keysX = 16;
        public int keysY = 178;
    }

    public static ModConfig cfg = new ModConfig();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File CONFIG_DIR = new File(FabricLoader.getInstance().getConfigDir().toFile(), "sunvisuals");
    private static final File PROFILES_DIR = new File(CONFIG_DIR, "profiles");
    private static final File MAIN_CONFIG_FILE = new File(CONFIG_DIR, "active_config.json");
    public static String activeProfileName = "default";

    private static KeyBinding openGuiKey;
    private static boolean wasAttackPressed = false;
    private static boolean wasOnGround = true;

    public static LivingEntity currentTarget = null;
    private static long lastTargetHitTime = 0L;
    private static long hitMarkerTime = 0L;
    private static int lastHurtTime = 0;
    private static final List<Long> leftClicks = new ArrayList<>();
    private static final List<Long> rightClicks = new ArrayList<>();
    private static boolean wasLmbDown = false;
    private static boolean wasRmbDown = false;
    private static float animatedTargetHp = 20.0f;

    private static final Map<Integer, LivingEntity> trackedTargets = new HashMap<>();
    private static final List<DamagePopup> damagePopups = new ArrayList<>();
    private static final Random rng = new Random();
    public static final long bootTime = System.currentTimeMillis();
    public static boolean introDismissed = false;

    private static String aiPetKillQuote = "";
    private static long aiPetKillQuoteTime = 0L;

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private static final int[] PRESET_COLORS = {0xFFF59E0B, 0xFFF43F5E, 0xFFA855F7, 0xFF38BDF8, 0xFF10B981, 0xFFFFFFFF};
    private static final String[] PRESET_NAMES = {"Sun Gold", "Rose Neon", "Amethyst", "Cyber Blue", "Emerald", "Pure White"};
    private static final String[] BG_NAMES = {"1. Неон-Частицы", "2. Градиент", "3. Волны", "4. Космос", "5. Кибер-Сетка"};
    private static final String[] ATMO_WEATHER_NAMES = {"Обычная", "Снегопад", "Снег + Гроза", "Ливень (Лужи)"};
    private static final String[] TIME_NAMES = {"Обычное", "День", "Закат", "Ночь"};
    private static final String[] AI_PET_NAMES = {"Выкл", "Claude", "Gemini", "DeepSeek", "ChatGPT"};
    private static final String[] COLOR_MODES = {"Как тема", "Свой цвет", "RGB Перелив"};
    private static final int[] SWATCH_COLORS = {
            0xFFF59E0B, 0xFFEF4444, 0xFFEC4899, 0xFFA855F7, 0xFF38BDF8, 0xFF10B981, 0xFFFFFFFF, 0xFF18181B
    };
    private static final String[] KILL_PHRASE_PRESETS = {
            "Свет придаёт мне силу!",
            "Короля не убить!",
            "GG! Хорошая игра.",
            "Легко! Удачи в следующей катке.",
            "SunVisuals делает разницу.",
            "Отправляйся на спавн!"
    };

    private static class DamagePopup {
        final double x, y, z;
        final float dmg;
        final long time;
        DamagePopup(double x, double y, double z, float dmg, long time) {
            this.x = x; this.y = y; this.z = z; this.dmg = dmg; this.time = time;
        }
    }

    @Override
    public void onInitializeClient() {
        CONFIG_DIR.mkdirs();
        PROFILES_DIR.mkdirs();
        loadConfig(MAIN_CONFIG_FILE);
        SunModels3D.initWorldRenderer();
        SunMediaTracker.start();

        KeyBinding.Category sunCategory = KeyBinding.Category.create(Identifier.of("sunvisuals", "main"));
        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Открыть меню SunVisuals",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                sunCategory
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (cfg.customMenu) {
                Screen cur = client.currentScreen;
                if (cur instanceof TitleScreen && !(cur instanceof ModernTitleScreen)) {
                    client.setScreen(new ModernTitleScreen());
} else if (cur instanceof MultiplayerScreen) {
client.setScreen(new PS5MultiplayerScreen(new ModernTitleScreen()));
} else if (cur instanceof SelectWorldScreen) {
client.setScreen(new PS5SingleplayerScreen(new ModernTitleScreen()));
}
}
while (openGuiKey.wasPressed()) {
if (client.currentScreen instanceof CsGuiScreen) {
client.setScreen(null);
} else {
client.setScreen(new CsGuiScreen());
}
}
if (client.player == null || client.world == null) return;
long now = System.currentTimeMillis();
long win = client.getWindow().getHandle();
boolean lmb = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
boolean rmb = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
if (lmb && !wasLmbDown) leftClicks.add(now);
if (rmb && !wasRmbDown) rightClicks.add(now);
wasLmbDown = lmb;
wasRmbDown = rmb;
leftClicks.removeIf(t -> now - t > 1000L);
rightClicks.removeIf(t -> now - t > 1000L);
if (cfg.autoSprint && client.options.forwardKey.isPressed() && !client.player.isSneaking() && !client.player.horizontalCollision) {
client.player.setSprinting(true);
}
if (cfg.fullbright) {
client.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 400, 0, false, false));
}
            if (cfg.atmosphereEnabled) {
                if (cfg.timePreset == 1) client.world.getLevelProperties().setTimeOfDay(6000L);
                else if (cfg.timePreset == 2) client.world.getLevelProperties().setTimeOfDay(12800L);
                else if (cfg.timePreset == 3) client.world.getLevelProperties().setTimeOfDay(18000L);

                if (cfg.atmosphereWeatherMode == 1 || cfg.atmosphereWeatherMode == 2) {
                    int spawnCount = cfg.optimizeParticles ? 5 : 11;
                    for (int s = 0; spawnCount > s; s++) {
                        double sx = client.player.getX() + (rng.nextDouble() - 0.5) * 20.0;
                        double sy = client.player.getY() + 4.5 + rng.nextDouble() * 5.0;
                        double sz = client.player.getZ() + (rng.nextDouble() - 0.5) * 20.0;
                        float szFlake = 0.65f + rng.nextFloat() * 0.65f;
                        SunModels3D.snowFlakes3D.add(new SunModels3D.SnowFlake3D(
                                sx, sy, sz,
                                (rng.nextDouble() - 0.5) * 0.03,
                                -0.055 - rng.nextDouble() * 0.035,
                                (rng.nextDouble() - 0.5) * 0.03,
                                szFlake, now));
                    }
                    if (cfg.atmosphereWeatherMode == 2 && rng.nextInt(55) == 0) {
                        double lx = client.player.getX() + (rng.nextDouble() - 0.5) * 32.0;
                        double lz = client.player.getZ() + (rng.nextDouble() - 0.5) * 32.0;
                        SunModels3D.stormBolts.add(new SunModels3D.StormBolt3D(lx, client.player.getY(), lz, now, rng.nextInt(1000)));
                        client.player.playSound(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 0.45f, 0.9f + rng.nextFloat() * 0.2f);
                    }
                } else if (cfg.atmosphereWeatherMode == 3) {
                    int drops = cfg.optimizeParticles ? 5 : 10;
                    for (int d = 0; drops > d; d++) {
                        double rx = client.player.getX() + (rng.nextDouble() - 0.5) * 18.0;
                        double ry = client.player.getY() + 4.0 + rng.nextDouble() * 5.0;
                        double rz = client.player.getZ() + (rng.nextDouble() - 0.5) * 18.0;
                        client.world.addParticleClient(ParticleTypes.RAIN, rx, ry, rz, 0.0, -0.5, 0.0);
                    }
                    if (rng.nextInt(4) == 0 && 26 > SunModels3D.fullPuddles.size()) {
                        double px = client.player.getX() + (rng.nextDouble() - 0.5) * 18.0;
                        double pz = client.player.getZ() + (rng.nextDouble() - 0.5) * 18.0;
                        int topY = client.world.getTopY(Heightmap.Type.MOTION_BLOCKING, (int) Math.floor(px), (int) Math.floor(pz));
                        BlockPos groundPos = new BlockPos((int) Math.floor(px), topY - 1, (int) Math.floor(pz));
                        BlockState bs = client.world.getBlockState(groundPos);
                        if (!bs.isAir() && bs.isSolidBlock(client.world, groundPos)) {
                            SunModels3D.fullPuddles.add(new SunModels3D.PuddleSpot(px, topY, pz, 0.65 + rng.nextDouble() * 0.75, now));
                        }
                    }
                }
            }

            if (cfg.lowFire && client.player.isOnFire()) {
                client.player.extinguish();
            }
            if (cfg.noHurtCam) {
                client.player.hurtTime = 0;
            }

            boolean onGround = client.player.isOnGround();
            if (cfg.jumpCircles && wasOnGround && !onGround && client.player.getVelocity().y > 0.08) {
                SunModels3D.jumpRings.add(new SunModels3D.JumpRing(
                        client.player.getX(), client.player.getY() + 0.03, client.player.getZ(), now, getAccentColor(), cfg.jumpCircleStyle));
            }
            wasOnGround = onGround;

            if (cfg.playerTrails) {
                double speedSq = client.player.getVelocity().horizontalLengthSquared();
                if (speedSq > 0.002) {
                    SunModels3D.trailNodes.add(new SunModels3D.TrailNode(
                            client.player.getX(), client.player.getY() + 0.45, client.player.getZ(), now, getAccentColor()));
                }
            }

            Entity aimed = client.targetedEntity;
            if (aimed instanceof LivingEntity livingAim && livingAim != client.player && livingAim.isAlive()) {
                if (client.options.attackKey.isPressed() || lmb) {
                    currentTarget = livingAim;
                    lastTargetHitTime = now;
                    trackedTargets.put(livingAim.getId(), livingAim);
                }
            }

            boolean attackPressed = client.options.attackKey.isPressed() || lmb;
            if (attackPressed && !wasAttackPressed) {
                if (aimed instanceof LivingEntity living && living != client.player) {
                    currentTarget = living;
                    lastTargetHitTime = now;
                    hitMarkerTime = now;
                    trackedTargets.put(living.getId(), living);

                    if (cfg.hitParticles) {
                        int count = cfg.optimizeParticles ? Math.max(4, cfg.particleCount / 2) : cfg.particleCount;
                        for (int i = 0; count > i; i++) {
                            double vx = (rng.nextDouble() - 0.5) * 0.35;
                            double vy = rng.nextDouble() * 0.25 + 0.05;
                            double vz = (rng.nextDouble() - 0.5) * 0.35;
                            client.world.addParticleClient(ParticleTypes.CRIT, living.getX(), living.getY() + living.getHeight() * 0.5, living.getZ(), vx, vy, vz);
                        }
                    }
                }
            }
            wasAttackPressed = attackPressed;

            if (currentTarget != null && (!currentTarget.isAlive() || now - lastTargetHitTime > 6000L)) {
                if (!currentTarget.isAlive()) {
                    trackedTargets.put(currentTarget.getId(), currentTarget);
                } else {
                    currentTarget = null;
                }
            }

            Iterator<Map.Entry<Integer, LivingEntity>> it = trackedTargets.entrySet().iterator();
            while (it.hasNext()) {
                LivingEntity target = it.next().getValue();
                if (target == null) { it.remove(); continue; }
                if (target.isDead() || !target.isAlive() || 0.0f >= target.getHealth() || target.isRemoved()) {
                    String victimName = target.getName().getString();
                    if (cfg.killEffectType > 0) {
                        int keCol = SunModels3D.resolvePartColor(cfg.killEffectColorMode, cfg.killEffectCustomColor, getAccentColor(), 0.0f);
                        SunModels3D.killAnims.add(new SunModels3D.KillAnim(
                                target.getX(), target.getY(), target.getZ(),
                                client.player.getX(), client.player.getY(), client.player.getZ(),
                                target.getHeight(), target.getWidth(), target.getYaw(), target,
                                cfg.killEffectType, now, keCol));
                        if (cfg.killEffectSounds) playEffectSpecificSound(client, cfg.killEffectType);
                    }
                    if (cfg.aiPetType > 0) {
                        aiPetKillQuote = getAiPetKillLine(cfg.aiPetType, victimName);
                        aiPetKillQuoteTime = now;
                    }
                    if (cfg.killSayEnabled && client.player.networkHandler != null) {
                        String phrase = cfg.killSayCustom.isBlank() ? KILL_PHRASE_PRESETS[cfg.killSayPreset] : cfg.killSayCustom;
                        client.player.networkHandler.sendChatMessage(phrase.replace("%player%", victimName));
                    }
                    if (currentTarget == target) currentTarget = null;
                    it.remove();
                } else if (now - lastTargetHitTime > 15000L) {
                    it.remove();
                }
            }

            if (cfg.damageIndicator && currentTarget != null && currentTarget.isAlive()) {
                if (currentTarget.hurtTime > 0 && lastHurtTime == 0) {
                    damagePopups.add(new DamagePopup(
                            currentTarget.getX() + (rng.nextDouble() - 0.5) * 0.4,
                            currentTarget.getY() + currentTarget.getHeight() + 0.2,
                            currentTarget.getZ() + (rng.nextDouble() - 0.5) * 0.4,
                            2.0f + rng.nextFloat() * 4.5f, now));
                }
                lastHurtTime = currentTarget.hurtTime;
            }
        });

        HudRenderCallback.EVENT.register((drawContext, tickCounter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null || client.world == null) return;
            if (client.options.hudHidden) return;

            int accent = getAccentColor() | 0xFF000000;

            SunModels3D.renderCustomSky3D(drawContext, client, cfg, accent);
            SunModels3D.renderAll3D(drawContext, client, cfg, accent);

            if (cfg.watermark) {
                renderWatermark(drawContext, client, accent);
            }

            if (cfg.aiPetType > 0) {
                renderAiMascot(drawContext, client, accent);
            }

            if (cfg.customCrosshair) {
                renderCrosshair(drawContext, client, accent);
            }

            if (cfg.hitMarkers && 180L > System.currentTimeMillis() - hitMarkerTime) {
                renderHitMarker(drawContext, client, accent);
            }

if (cfg.keystrokes) {
renderKeystrokes(drawContext, client, accent);
}
if (cfg.targetHud) {
renderTargetHud(drawContext, client, accent);
}
if (cfg.damageIndicator) {
renderDamagePopups(drawContext, client, accent);
}
});
}
private static String getAiPetKillLine(int petType, String victim) {
int r = rng.nextInt(5);
return switch (petType) {
case 1 -> switch (r) {
case 0 -> "Claude: Изи фраг " + victim + "! Даже не вспотел.";
case 1 -> "Claude: " + victim + " отправлен на спавн.";
case 2 -> "Claude: Слишком чисто, " + victim + " не успел моргнуть.";
case 3 -> "Claude: Красиво разложили " + victim + "!";
default -> "Claude: Минус " + victim + " — без шансов!";
};
case 2 -> switch (r) {
case 0 -> "Gemini: Просчитал " + victim + " на 1000 шагов вперёд!";
case 1 -> "Gemini: Шанс выживания " + victim + " был 0.01%.";
case 2 -> "Gemini: Минус " + victim + " — идеальный удар!";
case 3 -> "Gemini: Чистый фраг по " + victim + "!";
default -> "Gemini: " + victim + " устранён с первой попытки.";
};
case 3 -> switch (r) {
case 0 -> "DeepSeek: Анализ завершён: " + victim + " уничтожен.";
case 1 -> "DeepSeek: " + victim + " не прошёл проверку.";
case 2 -> "DeepSeek: Лёгкая победа над " + victim + ".";
case 3 -> "DeepSeek: Нашёл слабую точку " + victim + " за 0.01с.";
default -> "DeepSeek: Маршрут для " + victim + " — на спавн!";
};
default -> switch (r) {
case 0 -> "ChatGPT: Заявляю: " + victim + " разнесён в хлам!";
case 1 -> "ChatGPT: Сгенерировал путёвку на спавн для " + victim + ".";
case 2 -> "ChatGPT: " + victim + ", спроси у меня гайд по PvP!";
case 3 -> "ChatGPT: Запрос выполнен: " + victim + " ликвидирован.";
default -> "ChatGPT: Топ-1 сегодня точно не " + victim + "!";
};
};
}
private static void drawAiPetAvatarLarge(DrawContext ctx, int x, int y, int petType) {
switch (petType) {
case 1 -> {
int bodyCol = 0xFFD97757;
int shadowCol = 0xFF9A3412;
ctx.fill(x + 8, y + 11, x + 41, y + 32, shadowCol);
ctx.fill(x + 3, y + 18, x + 9, y + 25, shadowCol);
ctx.fill(x + 40, y + 18, x + 46, y + 25, shadowCol);
ctx.fill(x + 8, y + 9, x + 40, y + 30, bodyCol);
ctx.fill(x + 3, y + 16, x + 8, y + 23, bodyCol);
ctx.fill(x + 40, y + 16, x + 45, y + 23, bodyCol);
ctx.fill(x + 11, y + 30, x + 15, y + 39, bodyCol);
ctx.fill(x + 18, y + 30, x + 22, y + 39, bodyCol);
ctx.fill(x + 26, y + 30, x + 30, y + 39, bodyCol);
ctx.fill(x + 33, y + 30, x + 37, y + 39, bodyCol);
ctx.fill(x + 14, y + 14, x + 18, y + 21, 0xFF0B0C10);
ctx.fill(x + 30, y + 14, x + 34, y + 21, 0xFF0B0C10);
}
case 2 -> {
int cx = x + 24;
int cy = y + 24;
int maxR = 20;
for (int dy = -maxR; maxR >= dy; dy++) {
double normY = Math.abs(dy) / (double) maxR;
double spanRatio = Math.pow(Math.max(0.0, 1.0 - Math.pow(normY, 0.58)), 1.0 / 0.58);
int halfW = (int) Math.round(spanRatio * maxR);
for (int dx = -halfW; halfW >= dx; dx++) {
float t = (dx + maxR) / (float) (maxR * 2);
int col;
if (0.35f > t) {
col = SunModels3D.blendColor(0xFFFACC15, 0xFF34D399, t / 0.35f) | 0xFF000000;
} else if (0.70f > t) {
col = SunModels3D.blendColor(0xFF34D399, 0xFF3B82F6, (t - 0.35f) / 0.35f) | 0xFF000000;
} else {
col = SunModels3D.blendColor(0xFF3B82F6, 0xFF8B5CF6, (t - 0.70f) / 0.30f) | 0xFF000000;
}
ctx.fill(cx + dx, cy + dy, cx + dx + 1, cy + dy + 1, col);
}
}
}
case 3 -> {
int whaleBlue = 0xFF4F6DF5;
drawSmoothRect(ctx, x + 7, y + 12, 26, 25, 12, whaleBlue);
ctx.fill(x + 17, y + 8, x + 22, y + 13, whaleBlue);
ctx.fill(x + 19, y + 6, x + 21, y + 9, whaleBlue);
drawSmoothRect(ctx, x + 29, y + 14, 9, 13, 4, whaleBlue);
drawSmoothRect(ctx, x + 31, y + 7, 6, 9, 3, whaleBlue);
drawSmoothRect(ctx, x + 36, y + 9, 7, 8, 3, whaleBlue);
drawSmoothRect(ctx, x + 24, y + 29, 9, 5, 2, whaleBlue);
drawSmoothRect(ctx, x + 10, y + 18, 13, 15, 6, 0xFFFFFFFF);
drawSmoothRect(ctx, x + 22, y + 18, 6, 5, 2, 0xFFFFFFFF);
ctx.fill(x + 23, y + 19, x + 25, y + 21, 0xFF1E3A8A);
}
default -> {
drawSmoothRect(ctx, x + 6, y + 6, 36, 36, 18, 0xFF10A37F);
drawSmoothRect(ctx, x + 12, y + 12, 24, 24, 12, 0xFFFFFFFF);
drawSmoothRect(ctx, x + 17, y + 17, 14, 14, 7, 0xFF10A37F);
}
}
}
    public static void playEffectSpecificSound(MinecraftClient client, int effectType) {
        if (client == null || client.player == null) return;
        float vol = 0.85f;
        switch (effectType) {
            case 1 -> client.player.playSound(SoundEvents.ITEM_TRIDENT_THUNDER.value(), vol, 1.15f);
            case 2 -> client.player.playSound(SoundEvents.ENTITY_ENDERMAN_TELEPORT, vol, 0.55f);
            case 3 -> client.player.playSound(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, vol, 1.0f);
            case 4 -> client.player.playSound(SoundEvents.ENTITY_GENERIC_EXPLODE.value(), vol, 0.85f);
            case 5 -> client.player.playSound(SoundEvents.BLOCK_BEACON_ACTIVATE, vol, 1.35f);
            case 6 -> client.player.playSound(SoundEvents.BLOCK_GLASS_BREAK, vol, 0.85f);
            case 7 -> client.player.playSound(SoundEvents.BLOCK_BEACON_POWER_SELECT, vol, 1.65f);
            case 8 -> client.player.playSound(SoundEvents.ENTITY_WITHER_SHOOT, vol, 0.7f);
            case 9 -> client.player.playSound(SoundEvents.ENTITY_GENERIC_EXPLODE.value(), vol, 0.65f);
            case 10 -> client.player.playSound(SoundEvents.BLOCK_CHAIN_PLACE, vol, 0.75f);
            case 11 -> client.player.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, vol, 1.25f);
            case 12 -> client.player.playSound(SoundEvents.BLOCK_PORTAL_TRIGGER, vol * 0.7f, 1.2f);
            case 13 -> client.player.playSound(SoundEvents.BLOCK_ANVIL_LAND, vol * 0.8f, 0.65f);
            case 14 -> client.player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, vol, 0.6f);
            case 15 -> client.player.playSound(SoundEvents.ENTITY_GENERIC_EXPLODE.value(), vol, 0.78f);
        }
    }

    public static int getAccentColor() {
        if (cfg.themeMode == 2) {
            float hue = (System.currentTimeMillis() % 4500L) / 4500.0f;
            return Color.HSBtoRGB(hue, 0.78f, 1.0f) | 0xFF000000;
        }
        if (cfg.themeMode == 1) {
            return Color.HSBtoRGB(cfg.customHue, 0.82f, 1.0f) | 0xFF000000;
        }
        return PRESET_COLORS[MathHelper.clamp(cfg.presetIndex, 0, PRESET_COLORS.length - 1)] | 0xFF000000;
    }

    public static void drawSmoothRect(DrawContext ctx, int x, int y, int w, int h, int radius, int color) {
        if (0 >= w || 0 >= h) return;
        int r = Math.min(radius, Math.min(w, h) / 2);
        if (0 >= r) {
            ctx.fill(x, y, x + w, y + h, color);
            return;
        }
        ctx.fill(x + r, y, x + w - r, y + h, color);
        ctx.fill(x, y + r, x + r, y + h - r, color);
        ctx.fill(x + w - r, y + r, x + w, y + h - r, color);

        for (int dy = 0; r > dy; dy++) {
            double normY = (r - dy - 0.5) / r;
            int dx = (int) Math.round(r - Math.sqrt(Math.max(0.0, 1.0 - normY * normY)) * r);
            ctx.fill(x + dx, y + dy, x + r, y + dy + 1, color);
            ctx.fill(x + w - r, y + dy, x + w - dx, y + dy + 1, color);
            ctx.fill(x + dx, y + h - 1 - dy, x + r, y + h - dy, color);
            ctx.fill(x + w - r, y + h - 1 - dy, x + w - dx, y + h - dy, color);
        }
    }

    public static void drawCleanText(DrawContext ctx, MinecraftClient client, String text, int x, int y, int color, boolean centered) {
        int solidCol = ((color >>> 24) == 0) ? (color | 0xFF000000) : color;
        if (centered) {
            int w = SunFont.getWidth(client, text);
            SunFont.drawTextAlpha(ctx, client, text, x - w / 2, y, solidCol);
        } else {
            SunFont.drawTextAlpha(ctx, client, text, x, y, solidCol);
        }
    }

    private void renderWatermark(DrawContext ctx, MinecraftClient client, int accent) {
        int sw = client.getWindow().getScaledWidth();
        String track = SunMediaTracker.currentTrackTitle;
        boolean playing = !track.isEmpty();
        long now = System.currentTimeMillis();

        String mainText;
        if (playing) {
            String full = "Сейчас играет: " + track;
            if (full.length() > 40) {
                int offset = (int) ((now / 220L) % (full.length() + 6));
                String loop = full + "   •   " + full;
                mainText = loop.substring(Math.min(offset, loop.length() - 38), Math.min(offset + 38, loop.length()));
            } else {
                mainText = full;
            }
        } else {
            String user = client.player.getName().getString();
            int fps = client.getCurrentFps();
            String time = LocalTime.now().format(TIME_FMT);
            mainText = "SunVisuals  •  " + user + "  •  " + fps + " FPS  •  " + time;
        }

        int pulse = (int) (Math.abs(SunModels3D.fastSin(now * 0.004)) * 2);
        int textW = SunFont.getWidth(client, mainText);
        int w = textW + (playing ? 54 : 36) + pulse;
        int h = 23;
        int x = sw / 2 - w / 2;
        int y = 7;

        drawSmoothRect(ctx, x, y, w, h, h / 2, 0xD80B0C11);

        SunModels3D.drawPlayerBadge2D(ctx, x + 5, y + 4, 15, accent);
        drawCleanText(ctx, client, mainText, x + 24, y + 8, playing ? 0xFFFFFFFF : 0xFFE2E8F0, false);

        if (playing) {
            int eqX = x + w - 22;
            for (int b = 0; 4 > b; b++) {
                int barH = 3 + (int) (Math.abs(SunModels3D.fastSin(now * 0.009 + b * 1.4)) * 9);
                ctx.fill(eqX + b * 4, y + 16 - barH, eqX + b * 4 + 2, y + 16, accent);
            }
        }
    }

    private void renderAiMascot(DrawContext ctx, MinecraftClient client, int accent) {
        int sw = client.getWindow().getScaledWidth();
        int sh = client.getWindow().getScaledHeight();
        long now = System.currentTimeMillis();
        int bob = (int) (Math.sin(now / 260.0) * 3.0);

        int petSize = 48;
        int px = sw - petSize - 12;
        int py = sh - petSize - 12 + bob;

        drawAiPetAvatarLarge(ctx, px, py, cfg.aiPetType);

        if (4800L > now - aiPetKillQuoteTime && !aiPetKillQuote.isEmpty()) {
            int tw = SunFont.getWidth(client, aiPetKillQuote);
            int bw = tw + 20;
            int bh = 22;
            int bx = px - bw - 8;
            int by = py + (petSize - bh) / 2;

            drawSmoothRect(ctx, bx, by, bw, bh, 11, 0xEB0B0C11);
            drawCleanText(ctx, client, aiPetKillQuote, bx + 10, by + 7, 0xFFFFFFFF, false);
        }
    }

    private void renderCrosshair(DrawContext ctx, MinecraftClient client, int accent) {
        int cx = client.getWindow().getScaledWidth() / 2;
        int cy = client.getWindow().getScaledHeight() / 2;
        int s = cfg.crosshairSize;
        int gap = 3;
        ctx.fill(cx - 1, cy - 1, cx + 1, cy + 1, 0xFFFFFFFF);
        ctx.fill(cx - gap - s, cy - 1, cx - gap, cy + 1, accent);
        ctx.fill(cx + gap, cy - 1, cx + gap + s, cy + 1, accent);
        ctx.fill(cx - 1, cy - gap - s, cx + 1, cy - gap, accent);
        ctx.fill(cx - 1, cy + gap, cx + 1, cy + gap + s, accent);
    }

    private void renderHitMarker(DrawContext ctx, MinecraftClient client, int accent) {
        int cx = client.getWindow().getScaledWidth() / 2;
        int cy = client.getWindow().getScaledHeight() / 2;
        for (int i = 3; 7 >= i; i++) {
            ctx.fill(cx - i, cy - i, cx - i + 2, cy - i + 2, accent);
            ctx.fill(cx + i - 1, cy - i, cx + i + 1, cy - i + 2, accent);
            ctx.fill(cx - i, cy + i - 1, cx - i + 2, cy + i + 1, accent);
            ctx.fill(cx + i - 1, cy + i - 1, cx + i + 1, cy + i + 1, accent);
        }
    }

    private void renderKeystrokes(DrawContext ctx, MinecraftClient client, int accent) {
        int x = cfg.keysX;
        int y = cfg.keysY;
        int s = 23;
        int g = 3;
        drawKey(ctx, client, x + s + g, y, s, s, "W", client.options.forwardKey.isPressed(), accent);
        drawKey(ctx, client, x, y + s + g, s, s, "A", client.options.leftKey.isPressed(), accent);
        drawKey(ctx, client, x + s + g, y + s + g, s, s, "S", client.options.backKey.isPressed(), accent);
        drawKey(ctx, client, x + (s + g) * 2, y + s + g, s, s, "D", client.options.rightKey.isPressed(), accent);

        int fullW = s * 3 + g * 2;
        drawKey(ctx, client, x, y + (s + g) * 2, fullW, 18, "SPACE", client.options.jumpKey.isPressed(), accent);

        if (cfg.keystrokesCps) {
            int halfW = (fullW - g) / 2;
            drawKey(ctx, client, x, y + (s + g) * 2 + 21, halfW, 18, "LMB " + leftClicks.size(), wasLmbDown, accent);
            drawKey(ctx, client, x + halfW + g, y + (s + g) * 2 + 21, halfW, 18, "RMB " + rightClicks.size(), wasRmbDown, accent);
        }
    }

    private void drawKey(DrawContext ctx, MinecraftClient client, int x, int y, int w, int h, String label, boolean pressed, int accent) {
        drawSmoothRect(ctx, x, y, w, h, 6, pressed ? (accent | 0xFF000000) : 0xD80C0D12);
        drawCleanText(ctx, client, label, x + w / 2, y + (h - 7) / 2, pressed ? 0xFF000000 : 0xFFE2E8F0, true);
    }

    private void renderTargetHud(DrawContext ctx, MinecraftClient client, int accent) {
        boolean isMenu = client.currentScreen instanceof CsGuiScreen;
        if (!isMenu && (currentTarget == null || !currentTarget.isAlive() || System.currentTimeMillis() - lastTargetHitTime > 4500L)) {
            return;
        }
        String name = isMenu ? "Target Preview" : currentTarget.getName().getString();
        float hp = isMenu ? 16.5f : currentTarget.getHealth();
        float maxHp = isMenu ? 20.0f : Math.max(1.0f, currentTarget.getMaxHealth());
        animatedTargetHp = MathHelper.lerp(0.18f, animatedTargetHp, hp);

        int x = cfg.hudX;
        int y = cfg.hudY;
        int w = 166;
        int h = 46;

        drawSmoothRect(ctx, x, y, w, h, 16, 0xDF0C0D12);
        SunModels3D.drawPlayerBadge2D(ctx, x + 7, y + 7, 32, accent);

String trimmed = client.textRenderer.trimToWidth(name, 108);
drawCleanText(ctx, client, trimmed, x + 46, y + 9, 0xFFFFFFFF, false);
drawCleanText(ctx, client, String.format("%.1f HP", animatedTargetHp), x + 46, y + 20, 0xFF94A3B8, false);
int barX = x + 46;
int barY = y + 32;
int barW = 108;
drawSmoothRect(ctx, barX, barY, barW, 6, 3, 0xFF1E202B);
float ratio = MathHelper.clamp(animatedTargetHp / maxHp, 0.0f, 1.0f);
int fillW = Math.max(6, (int) (barW * ratio));
drawSmoothRect(ctx, barX, barY, fillW, 6, 3, accent | 0xFF000000);
}
private void renderDamagePopups(DrawContext ctx, MinecraftClient client, int accent) {
long now = System.currentTimeMillis();
damagePopups.removeIf(p -> now - p.time > 900L);
int sw = client.getWindow().getScaledWidth();
int sh = client.getWindow().getScaledHeight();
for (int i = 0; damagePopups.size() > i; i++) {
DamagePopup dp = damagePopups.get(i);
float age = (now - dp.time) / 900.0f;
int alpha = (int) ((1.0f - age) * 255);
int px = sw / 2 + 18 + (i % 3) * 12;
int py = sh / 2 - 14 - (int) (age * 26);
drawCleanText(ctx, client, String.format("-%.1f", dp.dmg), px, py, SunModels3D.withAlpha(alpha, accent), false);
}
}
public static void saveConfig(File file) {
try {
file.getParentFile().mkdirs();
try (FileWriter writer = new FileWriter(file)) {
GSON.toJson(cfg, writer);
}
} catch (Exception ignored) {}
}
public static void loadConfig(File file) {
try {
if (file.exists()) {
try (FileReader reader = new FileReader(file)) {
ModConfig loaded = GSON.fromJson(reader, ModConfig.class);
if (loaded != null) cfg = loaded;
}
} else {
saveConfig(file);
}
} catch (Exception ignored) {}
}
public static void renderCustomBackground(DrawContext ctx, int w, int h, int accent, int bgIdx) {
ctx.fill(0, 0, w, h, 0xFF07080C);
long now = System.currentTimeMillis();
int solidAccent = accent | 0xFF000000;
switch (bgIdx) {
case 1 -> {
for (int y = 0; h > y; y += 4) {
float t = y / (float) Math.max(1, h);
int col = SunModels3D.blendColor(0xFF07080C, solidAccent, t * 0.28f) | 0xFF000000;
ctx.fill(0, y, w, y + 4, col);
}
}
case 2 -> {
for (int wave = 0; 4 > wave; wave++) {
for (int x = 0; w > x; x += 8) {
int wy = (int) (h * (0.28 + wave * 0.17) + SunModels3D.fastSin(x * 0.008 + now * 0.0018 + wave) * 20);
ctx.fill(x, wy, x + 8, wy + 2, SunModels3D.blendColor(0xFF07080C, solidAccent, 0.45f) | 0xFF000000);
}
}
}
case 3 -> {
for (int i = 0; 65 > i; i++) {
int sx = (i * 197 + (int) (now / 45L)) % Math.max(1, w);
int sy = (i * 89) % Math.max(1, h);
float pulse = (float) Math.abs(SunModels3D.fastSin(now * 0.002 + i));
int base = (i % 4 == 0) ? solidAccent : 0xFFFFFFFF;
int col = SunModels3D.blendColor(0xFF07080C, base, 0.35f + pulse * 0.65f) | 0xFF000000;
ctx.fill(sx, sy, sx + 2, sy + 2, col);
}
}
case 4 -> {
int step = 34;
int off = (int) ((now / 35L) % step);
int gridCol = SunModels3D.blendColor(0xFF07080C, solidAccent, 0.18f) | 0xFF000000;
for (int x = off; w > x; x += step) ctx.fill(x, 0, x + 1, h, gridCol);
for (int y = off; h > y; y += step) ctx.fill(0, y, w, y + 1, gridCol);
}
default -> {
for (int i = 0; 36 > i; i++) {
int px = (i * 149 + (int) (now / 26L)) % Math.max(1, w);
int py = (i * 97 + (int) (now / 36L)) % Math.max(1, h);
int r = (i % 3) + 2;
int col = SunModels3D.blendColor(0xFF07080C, solidAccent, 0.35f) | 0xFF000000;
drawSmoothRect(ctx, px, py, r * 2, r * 2, r, col);
}
}
}
}
    public static class ModernTitleScreen extends Screen {
        private boolean showThemePopup = false;

        public ModernTitleScreen() {
            super(Text.literal("SunVisuals Menu"));
        }

        @Override
        public boolean keyPressed(KeyInput input) {
            if (!introDismissed) {
                if (System.currentTimeMillis() - bootTime >= 2400L) introDismissed = true;
                return true;
            }
            if (input.key() == GLFW.GLFW_KEY_ESCAPE && showThemePopup) {
                showThemePopup = false;
                return true;
            }
            return super.keyPressed(input);
        }

        @Override
        public boolean mouseClicked(Click click, boolean doubled) {
            int mx = (int) click.x(), my = (int) click.y();
            if (!introDismissed) {
                if (System.currentTimeMillis() - bootTime >= 2400L) introDismissed = true;
                return true;
            }

            int panelW = 195, rightX = this.width - panelW - 38, btnStartY = this.height / 2 - 22;
            if (inside(mx, my, rightX, btnStartY, panelW, 25)) { this.client.setScreen(new PS5SingleplayerScreen(this)); return true; }
            if (inside(mx, my, rightX, btnStartY + 31, panelW, 25)) { this.client.setScreen(new PS5MultiplayerScreen(this)); return true; }
            if (inside(mx, my, rightX, btnStartY + 62, panelW, 25)) { this.client.setScreen(new OptionsScreen(this, this.client.options)); return true; }
            if (inside(mx, my, rightX, btnStartY + 93, panelW, 25)) { showThemePopup = !showThemePopup; return true; }

            if (showThemePopup) {
                int popW = 200, popX = rightX - popW - 14, popY = btnStartY + 12;
                if (inside(mx, my, popX + 12, popY + 30, popW - 24, 24)) {
                    cfg.bgIndex = (cfg.bgIndex + 1) % BG_NAMES.length;
                    saveConfig(MAIN_CONFIG_FILE);
                    return true;
                }
                if (inside(mx, my, popX + 12, popY + 60, popW - 24, 24)) {
                    if (cfg.themeMode == 0) {
                        cfg.presetIndex++;
                        if (cfg.presetIndex >= PRESET_COLORS.length) { cfg.presetIndex = 0; cfg.themeMode = 2; }
                    } else { cfg.themeMode = 0; cfg.presetIndex = 0; }
                    saveConfig(MAIN_CONFIG_FILE);
                    return true;
                }
                if (inside(mx, my, popX + popW - 24, popY + 8, 16, 16)) { showThemePopup = false; return true; }
            }

            if (inside(mx, my, this.width - 34, this.height - 30, 22, 22)) { this.client.scheduleStop(); return true; }
            return super.mouseClicked(click, doubled);
        }

        private boolean inside(int mx, int my, int x, int y, int w, int h) { return mx >= x && x + w >= mx && my >= y && y + h >= my; }

        @Override
        public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
            int accent = getAccentColor() | 0xFF000000;
            renderCustomBackground(ctx, this.width, this.height, accent, cfg.bgIndex);
            long now = System.currentTimeMillis(), elapsed = now - bootTime;

            if (!introDismissed) {
                if (2600L > elapsed) {
                    float fadeIn = Math.min(1.0f, elapsed / 650.0f);
                    float fadeOut = elapsed > 1950L ? Math.max(0.0f, 1.0f - (elapsed - 1950L) / 650.0f) : 1.0f;
                    int alphaHello = (int) (fadeIn * fadeOut * 255.0f);
                    if (alphaHello > 5) {
                        SunFont.drawScaledText(ctx, this.client, "Здравствуйте, " + this.client.getSession().getUsername() + "!",
                                this.width / 2, this.height / 2 - 12 + (int) ((1.0f - fadeIn) * 14.0f), 2.15f,
                                SunModels3D.withAlpha(alphaHello, 0xFFFFFFFF), true);
                    }
                } else {
                    float promptIn = Math.min(1.0f, (elapsed - 2600L) / 500.0f);
                    int pulseAlpha = (int) (promptIn * (145 + Math.abs(SunModels3D.fastSin(now * 0.0032)) * 110));
                    SunFont.drawScaledText(ctx, this.client, "Press any key...", this.width / 2, this.height / 2 - 8, 1.45f,
                            SunModels3D.withAlpha(pulseAlpha, accent), true);
                }
                return;
            }

            int panelW = 195, rightX = this.width - panelW - 38, centerY = this.height / 2, logoY = centerY - 78;
            drawSmoothRect(ctx, rightX, logoY - 6, panelW, 46, 16, 0xE60D0E14);
            SunModels3D.drawPlayerBadge2D(ctx, rightX + 10, logoY - 1, 36, accent);
            drawCleanText(ctx, this.client, "SUN VISUALS", rightX + 54, logoY + 6, 0xFFFFFFFF, false);
            drawCleanText(ctx, this.client, "1.21.11  •  CLIENT", rightX + 54, logoY + 19, accent, false);

            int btnStartY = centerY - 22;
            drawMenuBtn(ctx, rightX, btnStartY, panelW, 25, "Одиночная игра", mouseX, mouseY, accent, false);
            drawMenuBtn(ctx, rightX, btnStartY + 31, panelW, 25, "Сетевая игра", mouseX, mouseY, accent, false);
            drawMenuBtn(ctx, rightX, btnStartY + 62, panelW, 25, "Настройки", mouseX, mouseY, accent, false);
            drawMenuBtn(ctx, rightX, btnStartY + 93, panelW, 25, "Фон и тема", mouseX, mouseY, accent, showThemePopup);

            if (showThemePopup) {
                int popW = 200, popH = 100, popX = rightX - popW - 14, popY = btnStartY + 12;
                drawSmoothRect(ctx, popX, popY, popW, popH, 15, 0xF20B0C12);
                drawCleanText(ctx, this.client, "Фон и тема", popX + 12, popY + 10, 0xFFFFFFFF, false);
                drawCleanText(ctx, this.client, "✕", popX + popW - 18, popY + 10, 0xFF94A3B8, false);
                drawMenuBtn(ctx, popX + 12, popY + 30, popW - 24, 24, "Фон: " + BG_NAMES[cfg.bgIndex], mouseX, mouseY, accent, false);
                drawMenuBtn(ctx, popX + 12, popY + 60, popW - 24, 24, "Тема: " + (cfg.themeMode == 2 ? "RGB Перелив" : PRESET_NAMES[cfg.presetIndex]), mouseX, mouseY, accent, false);
            }

            drawMenuBtn(ctx, this.width - 34, this.height - 30, 22, 22, "✕", mouseX, mouseY, accent, false);
            drawCleanText(ctx, this.client, "Right Shift — Меню визуалов", 14, this.height - 18, 0xFF64748B, false);
        }

        private void drawMenuBtn(DrawContext ctx, int x, int y, int w, int h, String label, int mx, int my, int accent, boolean active) {
            boolean hover = inside(mx, my, x, y, w, h);
            drawSmoothRect(ctx, x, y, w, h, 12, active ? (accent | 0xFF000000) : (hover ? 0xF0181B26 : 0xE00D0E14));
            drawCleanText(ctx, this.client, label, x + w / 2, y + (h - 7) / 2, active ? 0xFF000000 : (hover ? 0xFFFFFFFF : 0xFFCBD5E1), true);
        }
    }

    public static class PS5MultiplayerScreen extends Screen {
        private final Screen parent;
        private ServerList serverList;
        private final MultiplayerServerListPinger pinger = new MultiplayerServerListPinger();
        private final Map<String, Identifier> iconCache = new HashMap<>();
        private int selectedIndex = 0, modalMode = 0, activeField = 1;
        private float smoothScrollIndex = 0f;
        private String inputName = "Sun Server", inputIp = "";

        public PS5MultiplayerScreen(Screen parent) { super(Text.literal("PS5 Multiplayer")); this.parent = parent; }

        @Override protected void init() { this.serverList = new ServerList(this.client); this.serverList.loadFile(); pingAllServers(); }

        private void pingAllServers() {
            if (this.serverList == null) return;
            for (int i = 0; this.serverList.size() > i; i++) {
                try { this.pinger.add(this.serverList.get(i), () -> this.serverList.saveFile(), () -> {}, NetworkingBackend.remote(this.client.options.shouldUseNativeTransport())); } catch (Exception ignored) {}
            }
        }

        @Override public void tick() { this.pinger.tick(); }
        @Override public void removed() { this.pinger.cancel(); }

        private Identifier getServerIcon(ServerInfo info, int idx) {
            String key = info.address + "_" + idx;
            if (iconCache.containsKey(key)) return iconCache.get(key);
            byte[] fav = info.getFavicon();
            if (fav != null && fav.length > 0) {
                try {
                    Identifier id = Identifier.of("sunvisuals", "srv_icon_" + Math.abs(key.hashCode()));
                    this.client.getTextureManager().registerTexture(id, new NativeImageBackedTexture(() -> key, NativeImage.read(new ByteArrayInputStream(fav))));
                    iconCache.put(key, id);
                    return id;
                } catch (Exception ignored) {}
            }
            iconCache.put(key, null);
            return null;
        }

        @Override public boolean mouseScrolled(double mx, double my, double h, double v) {
            if (modalMode == 0 && serverList != null && serverList.size() > 0) {
                selectedIndex = MathHelper.clamp(selectedIndex + (0 > v ? 1 : -1), 0, serverList.size() - 1);
                return true;
            }
            return super.mouseScrolled(mx, my, h, v);
        }

        @Override public boolean charTyped(CharInput input) {
            if (modalMode > 0) {
                char c = (char) input.codepoint();
                if (c >= 32) {
                    if (activeField == 0 && 28 > inputName.length()) inputName += c;
                    else if (activeField == 1 && 48 > inputIp.length()) inputIp += c;
                }
                return true;
            }
            return super.charTyped(input);
        }

        @Override public boolean keyPressed(KeyInput input) {
            int k = input.key();
            if (modalMode > 0) {
                if (k == GLFW.GLFW_KEY_ESCAPE) { modalMode = 0; return true; }
if (k == GLFW.GLFW_KEY_TAB && modalMode == 2) { activeField = 1 - activeField; return true; }
if (k == GLFW.GLFW_KEY_BACKSPACE) {
if (activeField == 0 && !inputName.isEmpty()) inputName = inputName.substring(0, inputName.length() - 1);
else if (activeField == 1 && !inputIp.isEmpty()) inputIp = inputIp.substring(0, inputIp.length() - 1);
return true;
}
if (k == GLFW.GLFW_KEY_ENTER && !inputIp.isBlank()) { confirmModal(); return true; }
return true;
}
if (k == GLFW.GLFW_KEY_ESCAPE) { this.client.setScreen(this.parent); return true; }
if (serverList != null && serverList.size() > 0) {
if (k == GLFW.GLFW_KEY_RIGHT || k == GLFW.GLFW_KEY_D) { selectedIndex = Math.min(serverList.size() - 1, selectedIndex + 1); return true; }
if (k == GLFW.GLFW_KEY_LEFT || k == GLFW.GLFW_KEY_A) { selectedIndex = Math.max(0, selectedIndex - 1); return true; }
if (k == GLFW.GLFW_KEY_ENTER) { connectToSelected(); return true; }
}
return super.keyPressed(input);
}
private void confirmModal() {
if (inputIp.isBlank()) return;
if (modalMode == 1) {
ServerInfo d = new ServerInfo("Direct Connect", inputIp.trim(), ServerInfo.ServerType.OTHER);
ConnectScreen.connect(this, this.client, ServerAddress.parse(d.address), d, false, null);
} else if (modalMode == 2) {
serverList.add(new ServerInfo(inputName.isBlank() ? "Minecraft Server" : inputName.trim(), inputIp.trim(), ServerInfo.ServerType.OTHER), false);
serverList.saveFile();
selectedIndex = serverList.size() - 1;
pingAllServers();
}
modalMode = 0;
}
private void connectToSelected() {
if (serverList == null || 0 >= serverList.size()) return;
ServerInfo info = serverList.get(MathHelper.clamp(selectedIndex, 0, serverList.size() - 1));
ConnectScreen.connect(this, this.client, ServerAddress.parse(info.address), info, false, null);
}
@Override public boolean mouseClicked(Click click, boolean doubled) {
int mx = (int) click.x(), my = (int) click.y();
if (modalMode > 0) {
int mw = 280, mh = modalMode == 2 ? 148 : 112, mx0 = this.width / 2 - mw / 2, my0 = this.height / 2 - mh / 2;
if (modalMode == 2 && inside(mx, my, mx0 + 16, my0 + 36, mw - 32, 24)) { activeField = 0; return true; }
int ipY = modalMode == 2 ? my0 + 68 : my0 + 38;
if (inside(mx, my, mx0 + 16, ipY, mw - 32, 24)) { activeField = 1; return true; }
int btnY = my0 + mh - 34;
if (inside(mx, my, mx0 + 16, btnY, 118, 22)) { confirmModal(); return true; }
if (inside(mx, my, mx0 + mw - 134, btnY, 118, 22)) { modalMode = 0; return true; }
return true;
}
int count = serverList != null ? serverList.size() : 0;
for (int i = 0; count > i; i++) {
boolean sel = (i == selectedIndex);
int cw = sel ? 104 : 78, cx = (int) (56 + (i - smoothScrollIndex) * 94), cy = sel ? 56 : 70;
if (inside(mx, my, cx, cy, cw, cw)) {
if (sel && doubled) connectToSelected(); else selectedIndex = i;
return true;
}
}
int bottomY = this.height - 46;
if (inside(mx, my, 56, bottomY, 128, 28)) { connectToSelected(); return true; }
if (inside(mx, my, 194, bottomY, 92, 28)) { modalMode = 1; inputIp = ""; activeField = 1; return true; }
if (inside(mx, my, 294, bottomY, 92, 28)) { modalMode = 2; inputName = "Сервер #" + (count + 1); inputIp = ""; activeField = 1; return true; }
if (inside(mx, my, 394, bottomY, 84, 28)) { this.pinger.cancel(); iconCache.clear(); this.serverList.loadFile(); pingAllServers(); return true; }
if (inside(mx, my, 486, bottomY, 82, 28) && count > 0) { serverList.remove(serverList.get(selectedIndex)); serverList.saveFile(); selectedIndex = Math.max(0, Math.min(selectedIndex, serverList.size() - 1)); return true; }
if (inside(mx, my, this.width - 116, bottomY, 76, 28)) { this.client.setScreen(this.parent); return true; }
return super.mouseClicked(click, doubled);
}
private boolean inside(int mx, int my, int x, int y, int w, int h) { return mx >= x && x + w >= mx && my >= y && y + h >= my; }
@Override public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
int accent = getAccentColor() | 0xFF000000;
renderCustomBackground(ctx, this.width, this.height, accent, cfg.bgIndex);
SunFont.drawScaledText(ctx, this.client, "Сетевая игра", 56, 22, 1.35f, 0xFFFFFFFF, false);
String topRight = this.client.getSession().getUsername() + "   •   " + LocalTime.now().format(TIME_FMT);
drawCleanText(ctx, this.client, topRight, this.width - SunFont.getWidth(this.client, topRight) - 42, 25, 0xFFCBD5E1, false);
int count = serverList != null ? serverList.size() : 0;
smoothScrollIndex = MathHelper.lerp(0.18f, smoothScrollIndex, Math.max(0, selectedIndex - 2));
if (count == 0) {
drawSmoothRect(ctx, 56, 64, 104, 104, 20, 0xE611131C);
drawCleanText(ctx, this.client, "Нет серверов", 108, 112, 0xFF94A3B8, true);
} else {
for (int i = 0; count > i; i++) {
ServerInfo info = serverList.get(i);
boolean sel = (i == selectedIndex);
int cw = sel ? 104 : 78, cx = (int) (56 + (i - smoothScrollIndex) * 94), cy = sel ? 56 : 70;
if (-120 > cx || cx > this.width + 40) continue;
drawSmoothRect(ctx, cx, cy, cw, cw, 20, sel ? 0xFF1A1E2E : 0xDC11131C);
Identifier icon = getServerIcon(info, i);
int pad = sel ? 8 : 6, iconSz = cw - pad * 2;
if (icon != null) ctx.drawTexture(RenderPipelines.GUI_TEXTURED, icon, cx + pad, cy + pad, 0f, 0f, iconSz, iconSz, iconSz, iconSz);
else SunModels3D.drawPlayerBadge2D(ctx, cx + cw / 2 - 18, cy + cw / 2 - 18, 36, accent);
if (sel) drawCleanText(ctx, this.client, this.client.textRenderer.trimToWidth(info.name, 140), cx + cw + 14, cy + 84, 0xFFFFFFFF, false);
}
ServerInfo cur = serverList.get(MathHelper.clamp(selectedIndex, 0, count - 1));
drawSmoothRect(ctx, 56, 188, this.width - 96, this.height - 246, 18, 0xE60D0E14);
SunFont.drawScaledText(ctx, this.client, cur.name, 74, 202, 1.55f, 0xFFFFFFFF, false);
drawCleanText(ctx, this.client, cur.playerCountLabel != null ? "Онлайн: " + cur.playerCountLabel.getString() : "IP: " + cur.address, 74, 224, accent, false);
if (cur.label != null) {
List<OrderedText> lines = this.client.textRenderer.wrapLines(cur.label, this.width - 140);
for (int l = 0; Math.min(3, lines.size()) > l; l++) ctx.drawText(this.client.textRenderer, lines.get(l), 74, 242 + l * 12, 0xFFCBD5E1, false);
}
}
int bottomY = this.height - 46;
drawSmoothRect(ctx, 56, bottomY, 128, 28, 14, accent);
drawCleanText(ctx, this.client, "Играть", 120, bottomY + 10, 0xFF000000, true);
drawPs5SubBtn(ctx, 194, bottomY, 92, 28, "По адресу", mouseX, mouseY);
drawPs5SubBtn(ctx, 294, bottomY, 92, 28, "Добавить", mouseX, mouseY);
drawPs5SubBtn(ctx, 394, bottomY, 84, 28, "Обновить", mouseX, mouseY);
drawPs5SubBtn(ctx, 486, bottomY, 82, 28, "Удалить", mouseX, mouseY);
drawPs5SubBtn(ctx, this.width - 116, bottomY, 76, 28, "Назад", mouseX, mouseY);
if (modalMode > 0) {
ctx.fill(0, 0, this.width, this.height, 0xC8050609);
int mw = 280, mh = modalMode == 2 ? 148 : 112, mx0 = this.width / 2 - mw / 2, my0 = this.height / 2 - mh / 2;
drawSmoothRect(ctx, mx0, my0, mw, mh, 17, 0xF50B0C11);
drawCleanText(ctx, this.client, modalMode == 2 ? "Добавить сервер" : "Подключение по адресу", mx0 + 16, my0 + 14, 0xFFFFFFFF, false);
if (modalMode == 2) {
drawSmoothRect(ctx, mx0 + 16, my0 + 36, mw - 32, 24, 10, activeField == 0 ? 0xFF1E2233 : 0xFF131620);
drawCleanText(ctx, this.client, "Имя: " + inputName + (activeField == 0 ? "" : ""), mx0 + 24, my0 + 44, 0xFFFFFFFF, false);
}
int ipY = modalMode == 2 ? my0 + 68 : my0 + 38;
drawSmoothRect(ctx, mx0 + 16, ipY, mw - 32, 24, 10, activeField == 1 ? 0xFF1E2233 : 0xFF131620);
drawCleanText(ctx, this.client, "IP: " + inputIp + (activeField == 1 ? "" : ""), mx0 + 24, ipY + 8, 0xFFFFFFFF, false);
int btnY = my0 + mh - 34;
drawSmoothRect(ctx, mx0 + 16, btnY, 118, 22, 11, accent);
drawCleanText(ctx, this.client, "Готово", mx0 + 75, btnY + 7, 0xFF000000, true);
drawPs5SubBtn(ctx, mx0 + mw - 134, btnY, 118, 22, "Отмена", mouseX, mouseY);
}
}
private void drawPs5SubBtn(DrawContext ctx, int x, int y, int w, int h, String txt, int mx, int my) {
boolean hov = inside(mx, my, x, y, w, h);
drawSmoothRect(ctx, x, y, w, h, h / 2, hov ? 0xF0222634 : 0xDC131620);
drawCleanText(ctx, this.client, txt, x + w / 2, y + (h - 7) / 2, hov ? 0xFFFFFFFF : 0xFFCBD5E1, true);
}
}
public static class PS5SingleplayerScreen extends Screen {
private final Screen parent;
private List<LevelSummary> worlds = new ArrayList<>();
private final Map<String, Identifier> worldIcons = new HashMap<>();
private int selectedIndex = 0;
private float smoothScrollIndex = 0f;
public PS5SingleplayerScreen(Screen parent) { super(Text.literal("PS5 Singleplayer")); this.parent = parent; }
@Override protected void init() { loadWorlds(); }
private void loadWorlds() {
try { this.worlds = this.client.getLevelStorage().loadSummaries(this.client.getLevelStorage().getLevelList()).join(); }
catch (Exception e) { this.worlds = new ArrayList<>(); }
}
private Identifier getWorldIcon(LevelSummary sum) {
String key = sum.getName();
if (worldIcons.containsKey(key)) return worldIcons.get(key);
Path ip = sum.getIconPath();
if (ip != null && ip.toFile().exists()) {
try (FileInputStream fis = new FileInputStream(ip.toFile())) {
Identifier id = Identifier.of("sunvisuals", "wld_icon_" + Math.abs(key.hashCode()));
this.client.getTextureManager().registerTexture(id, new NativeImageBackedTexture(() -> key, NativeImage.read(fis)));
worldIcons.put(key, id);
return id;
} catch (Exception ignored) {}
}
worldIcons.put(key, null);
return null;
}
@Override public boolean mouseScrolled(double mx, double my, double h, double v) {
if (!worlds.isEmpty()) { selectedIndex = MathHelper.clamp(selectedIndex + (0 > v ? 1 : -1), 0, worlds.size() - 1); return true; }
return super.mouseScrolled(mx, my, h, v);
}
@Override public boolean keyPressed(KeyInput input) {
int k = input.key();
if (k == GLFW.GLFW_KEY_ESCAPE) { this.client.setScreen(this.parent); return true; }
if (!worlds.isEmpty()) {
if (k == GLFW.GLFW_KEY_RIGHT || k == GLFW.GLFW_KEY_D) { selectedIndex = Math.min(worlds.size() - 1, selectedIndex + 1); return true; }
if (k == GLFW.GLFW_KEY_LEFT || k == GLFW.GLFW_KEY_A) { selectedIndex = Math.max(0, selectedIndex - 1); return true; }
if (k == GLFW.GLFW_KEY_ENTER) { playSelectedWorld(); return true; }
}
return super.keyPressed(input);
}
private void playSelectedWorld() {
if (worlds.isEmpty()) return;
this.client.createIntegratedServerLoader().start(worlds.get(MathHelper.clamp(selectedIndex, 0, worlds.size() - 1)).getName(), () -> this.client.setScreen(this));
}
@Override public boolean mouseClicked(Click click, boolean doubled) {
int mx = (int) click.x(), my = (int) click.y();
for (int i = 0; worlds.size() > i; i++) {
boolean sel = (i == selectedIndex);
int cw = sel ? 104 : 78, cx = (int) (56 + (i - smoothScrollIndex) * 94), cy = sel ? 56 : 70;
if (inside(mx, my, cx, cy, cw, cw)) { if (sel && doubled) playSelectedWorld(); else selectedIndex = i; return true; }
}
int bottomY = this.height - 46;
if (inside(mx, my, 56, bottomY, 128, 28)) { playSelectedWorld(); return true; }
if (inside(mx, my, 194, bottomY, 134, 28)) { CreateWorldScreen.show(this.client, () -> this.client.setScreen(this)); return true; }
if (inside(mx, my, 336, bottomY, 84, 28) && !worlds.isEmpty()) {
try (var session = this.client.getLevelStorage().createSessionWithoutSymlinkCheck(worlds.get(selectedIndex).getName())) { session.deleteSessionLock(); loadWorlds(); selectedIndex = Math.max(0, Math.min(selectedIndex, worlds.size() - 1)); } catch (Exception ignored) {}
return true;
}
if (inside(mx, my, this.width - 116, bottomY, 76, 28)) { this.client.setScreen(this.parent); return true; }
return super.mouseClicked(click, doubled);
}
private boolean inside(int mx, int my, int x, int y, int w, int h) { return mx >= x && x + w >= mx && my >= y && y + h >= my; }
@Override public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
int accent = getAccentColor() | 0xFF000000;
renderCustomBackground(ctx, this.width, this.height, accent, cfg.bgIndex);
SunFont.drawScaledText(ctx, this.client, "Одиночная игра", 56, 22, 1.35f, 0xFFFFFFFF, false);
String topRight = this.client.getSession().getUsername() + "   •   " + LocalTime.now().format(TIME_FMT);
drawCleanText(ctx, this.client, topRight, this.width - SunFont.getWidth(this.client, topRight) - 42, 25, 0xFFCBD5E1, false);
smoothScrollIndex = MathHelper.lerp(0.18f, smoothScrollIndex, Math.max(0, selectedIndex - 2));
if (worlds.isEmpty()) {
drawSmoothRect(ctx, 56, 64, 104, 104, 20, 0xE611131C);
drawCleanText(ctx, this.client, "Нет миров", 108, 112, 0xFF94A3B8, true);
} else {
for (int i = 0; worlds.size() > i; i++) {
LevelSummary sum = worlds.get(i);
boolean sel = (i == selectedIndex);
int cw = sel ? 104 : 78, cx = (int) (56 + (i - smoothScrollIndex) * 94), cy = sel ? 56 : 70;
if (-120 > cx || cx > this.width + 40) continue;
drawSmoothRect(ctx, cx, cy, cw, cw, 20, sel ? 0xFF1A1E2E : 0xDC11131C);
Identifier icon = getWorldIcon(sum);
int pad = sel ? 8 : 6, iconSz = cw - pad * 2;
if (icon != null) ctx.drawTexture(RenderPipelines.GUI_TEXTURED, icon, cx + pad, cy + pad, 0f, 0f, iconSz, iconSz, iconSz, iconSz);
else SunModels3D.drawPlayerBadge2D(ctx, cx + cw / 2 - 18, cy + cw / 2 - 18, 36, accent);
if (sel) drawCleanText(ctx, this.client, this.client.textRenderer.trimToWidth(sum.getDisplayName(), 150), cx + cw + 14, cy + 84, 0xFFFFFFFF, false);
}
LevelSummary cur = worlds.get(MathHelper.clamp(selectedIndex, 0, worlds.size() - 1));
drawSmoothRect(ctx, 56, 188, this.width - 96, this.height - 246, 18, 0xE60D0E14);
SunFont.drawScaledText(ctx, this.client, cur.getDisplayName(), 74, 202, 1.55f, 0xFFFFFFFF, false);
drawCleanText(ctx, this.client, "Режим: " + cur.getGameMode().getTranslatableName().getString() + "   •   Версия: " + cur.getVersion().getString(), 74, 224, accent, false);
drawCleanText(ctx, this.client, "Последний запуск: " + DATE_FMT.format(Instant.ofEpochMilli(cur.getLastPlayed()).atZone(ZoneId.systemDefault())), 74, 242, 0xFFCBD5E1, false);
}
int bottomY = this.height - 46;
drawSmoothRect(ctx, 56, bottomY, 128, 28, 14, accent);
drawCleanText(ctx, this.client, "Играть", 120, bottomY + 10, 0xFF000000, true);
drawPs5SubBtn(ctx, 194, bottomY, 134, 28, "Создать новый мир", mouseX, mouseY);
drawPs5SubBtn(ctx, 336, bottomY, 84, 28, "Удалить", mouseX, mouseY);
drawPs5SubBtn(ctx, this.width - 116, bottomY, 76, 28, "Назад", mouseX, mouseY);
}
private void drawPs5SubBtn(DrawContext ctx, int x, int y, int w, int h, String txt, int mx, int my) {
boolean hov = inside(mx, my, x, y, w, h);
drawSmoothRect(ctx, x, y, w, h, h / 2, hov ? 0xF0222634 : 0xDC131620);
drawCleanText(ctx, this.client, txt, x + w / 2, y + (h - 7) / 2, hov ? 0xFFFFFFFF : 0xFFCBD5E1, true);
}
}
public static class CsGuiScreen extends Screen {
private int activeTab = 0, scrollOffset = 0, maxScroll = 0, dragOffX = 0, dragOffY = 0;
private boolean draggingHud = false, draggingKeys = false, typingProfile = false, typingPhrase = false;
private String newProfileName = "";
public CsGuiScreen() { super(Text.literal("SunVisuals CS-GUI")); }
@Override public boolean shouldPause() { return false; }
@Override public boolean mouseScrolled(double mx, double my, double h, double v) {
if (maxScroll > 0) { scrollOffset = MathHelper.clamp(scrollOffset - (int) (v * 22), 0, maxScroll); return true; }
return super.mouseScrolled(mx, my, h, v);
}
@Override public boolean charTyped(CharInput input) {
char chr = (char) input.codepoint();
if (typingProfile) {
if ((Character.isLetterOrDigit(chr) || chr == '_' || chr == '-') && 16 > newProfileName.length()) newProfileName += chr;
return true;
}
if (typingPhrase) {
if (chr >= 32 && 60 > cfg.killSayCustom.length()) cfg.killSayCustom += chr;
return true;
}
return super.charTyped(input);
}
@Override public boolean keyPressed(KeyInput input) {
int k = input.key();
if (typingProfile) {
if (k == GLFW.GLFW_KEY_BACKSPACE && !newProfileName.isEmpty()) newProfileName = newProfileName.substring(0, newProfileName.length() - 1);
else if (k == GLFW.GLFW_KEY_ENTER && !newProfileName.isEmpty()) { saveConfig(new File(PROFILES_DIR, newProfileName + ".json")); activeProfileName = newProfileName; newProfileName = ""; typingProfile = false; }
else if (k == GLFW.GLFW_KEY_ESCAPE) typingProfile = false;
return true;
}
if (typingPhrase) {
if (k == GLFW.GLFW_KEY_BACKSPACE && !cfg.killSayCustom.isEmpty()) cfg.killSayCustom = cfg.killSayCustom.substring(0, cfg.killSayCustom.length() - 1);
else if (k == GLFW.GLFW_KEY_ENTER || k == GLFW.GLFW_KEY_ESCAPE) { typingPhrase = false; save(); }
return true;
}
if (k == GLFW.GLFW_KEY_ESCAPE || k == GLFW.GLFW_KEY_RIGHT_SHIFT) { save(); this.client.setScreen(null); return true; }
return super.keyPressed(input);
}
@Override public boolean mouseClicked(Click click, boolean doubled) {
int mx = (int) click.x(), my = (int) click.y();
if (click.button() == 0) {
if (cfg.targetHud && inside(mx, my, cfg.hudX, cfg.hudY, 166, 46)) { draggingHud = true; dragOffX = mx - cfg.hudX; dragOffY = my - cfg.hudY; return true; }
if (cfg.keystrokes && inside(mx, my, cfg.keysX, cfg.keysY, 75, 92)) { draggingKeys = true; dragOffX = mx - cfg.keysX; dragOffY = my - cfg.keysY; return true; }
}
int wx = this.width / 2 - 270, wy = this.height / 2 - 180;
for (int t = 0; 8 > t; t++) {
if (inside(mx, my, wx + 12, wy + 48 + t * 31, 112, 25)) { activeTab = t; scrollOffset = 0; typingProfile = false; typingPhrase = false; return true; }
}
int cx = wx + 136, cw = 390, cyStart = wy + 20, cyEnd = wy + 344;
if (!inside(mx, my, cx, cyStart, cw, cyEnd - cyStart)) return super.mouseClicked(click, doubled);
int y = cyStart - scrollOffset;
if (activeTab == 0) {
if (checkToggle(mx, my, cx, y, cw)) { cfg.watermark = !cfg.watermark; save(); return true; } y += 27;
if (checkToggle(mx, my, cx, y, cw)) { cfg.customHotbar = !cfg.customHotbar; save(); return true; } y += 27;
if (checkToggle(mx, my, cx, y, cw)) { cfg.targetHud = !cfg.targetHud; save(); return true; } y += 27;
if (checkToggle(mx, my, cx, y, cw)) { cfg.keystrokes = !cfg.keystrokes; save(); return true; } y += 27;
if (checkToggle(mx, my, cx, y, cw)) { cfg.keystrokesCps = !cfg.keystrokesCps; save(); return true; } y += 27;
if (checkToggle(mx, my, cx, y, cw)) { cfg.customCrosshair = !cfg.customCrosshair; save(); return true; } y += 27;
if (checkToggle(mx, my, cx, y, cw)) { cfg.hitMarkers = !cfg.hitMarkers; save(); return true; } y += 27;
if (checkToggle(mx, my, cx, y, cw)) { cfg.jumpCircles = !cfg.jumpCircles; save(); return true; } y += 27;
if (checkToggle(mx, my, cx, y, cw)) { cfg.jumpCircleStyle = (cfg.jumpCircleStyle + 1) % SunModels3D.JUMP_CIRCLE_NAMES.length; save(); return true; } y += 27;
if (checkToggle(mx, my, cx, y, cw)) { cfg.playerTrails = !cfg.playerTrails; save(); return true; } y += 27;
if (checkToggle(mx, my, cx, y, cw)) { cfg.chinaHat = !cfg.chinaHat; save(); return true; } y += 27;
if (checkToggle(mx, my, cx, y, cw)) { cfg.chinaHatStyle = (cfg.chinaHatStyle + 1) % SunModels3D.CHINA_HAT_NAMES.length; save(); return true; } y += 27;
if (checkToggle(mx, my, cx, y, cw)) { cfg.auraRings = !cfg.auraRings; save(); return true; } y += 27;
if (checkToggle(mx, my, cx, y, cw)) { cfg.targetEspStyle = (cfg.targetEspStyle + 1) % SunModels3D.TARGET_ESP_NAMES.length; save(); return true; }
} else if (activeTab == 1) {
if (checkToggle(mx, my, cx, y, cw)) { cfg.atmosphereEnabled = !cfg.atmosphereEnabled; save(); return true; } y += 27;
if (checkToggle(mx, my, cx, y, cw)) { cfg.worldLyrics = !cfg.worldLyrics; save(); return true; } y += 27;
if (checkToggle(mx, my, cx, y, cw)) { cfg.customSkyMode = (cfg.customSkyMode + 1) % SunModels3D.CUSTOM_SKY_NAMES.length; save(); return true; } y += 27;
if (checkToggle(mx, my, cx, y, cw)) { cfg.atmosphereWeatherMode = (cfg.atmosphereWeatherMode + 1) % ATMO_WEATHER_NAMES.length; save(); return true; } y += 27;
if (checkToggle(mx, my, cx, y, cw)) { cfg.snowOnBlocks = !cfg.snowOnBlocks; save(); return true; } y += 27;
if (checkToggle(mx, my, cx, y, cw)) { cfg.fogEnabled = !cfg.fogEnabled; save(); return true; } y += 27;
if (checkToggle(mx, my, cx, y, cw)) { cfg.fogColorMode = (cfg.fogColorMode + 1) % 2; save(); return true; } y += 27;
int swIdx = handleColorSwatchClick(mx, my, cx, y);
if (swIdx >= 0) { cfg.fogColorMode = 1; cfg.fogCustomColor = SWATCH_COLORS[swIdx]; save(); return true; } y += 25;
if (inside(mx, my, cx + 115, y, cw - 122, 20)) { cfg.fogAlpha = MathHelper.clamp((mx - (cx + 115)) / (float) (cw - 122), 0.1f, 1.0f); save(); return true; } y += 27;
if (checkToggle(mx, my, cx, y, cw)) { cfg.timePreset = (cfg.timePreset + 1) % TIME_NAMES.length; save(); return true; } y += 27;
if (checkToggle(mx, my, cx, y, cw)) { cfg.fullbright = !cfg.fullbright; save(); return true; }
} else if (activeTab == 2) {
if (checkToggle(mx, my, cx, y, cw)) { cfg.cosmeticsEnabled = !cfg.cosmeticsEnabled; save(); return true; } y += 28;
if (checkToggle(mx, my, cx, y, cw)) { cfg.wingType = (cfg.wingType + 1) % SunGeoEngine.GEO_WING_NAMES.length; save(); return true; } y += 27;
if (checkToggle(mx, my, cx, y, cw)) { cfg.wingColorMode = (cfg.wingColorMode + 1) % COLOR_MODES.length; save(); return true; } y += 26;
int wSw = handleColorSwatchClick(mx, my, cx, y);
if (wSw >= 0) { cfg.wingColorMode = 1; cfg.wingCustomColor = SWATCH_COLORS[wSw]; save(); return true; } y += 28;
if (checkToggle(mx, my, cx, y, cw)) { cfg.hatType = (cfg.hatType + 1) % SunGeoEngine.GEO_HAT_NAMES.length; save(); return true; } y += 27;
if (checkToggle(mx, my, cx, y, cw)) { cfg.hatColorMode = (cfg.hatColorMode + 1) % COLOR_MODES.length; save(); return true; } y += 26;
int hSw = handleColorSwatchClick(mx, my, cx, y);
if (hSw >= 0) { cfg.hatColorMode = 1; cfg.hatCustomColor = SWATCH_COLORS[hSw]; save(); return true; } y += 28;
if (checkToggle(mx, my, cx, y, cw)) { cfg.capeType = (cfg.capeType + 1) % SunGeoEngine.GEO_CAPE_NAMES.length; save(); return true; } y += 27;
if (checkToggle(mx, my, cx, y, cw)) { cfg.capeColorMode = (cfg.capeColorMode + 1) % COLOR_MODES.length; save(); return true; } y += 26;
int cSw = handleColorSwatchClick(mx, my, cx, y);
if (cSw >= 0) { cfg.capeColorMode = 1; cfg.capeCustomColor = SWATCH_COLORS[cSw]; save(); return true; } y += 28;
if (checkToggle(mx, my, cx, y, cw)) { cfg.petType = (cfg.petType + 1) % SunGeoEngine.GEO_PET_NAMES.length; save(); return true; } y += 27;
if (checkToggle(mx, my, cx, y, cw)) { cfg.petColorMode = (cfg.petColorMode + 1) % COLOR_MODES.length; save(); return true; } y += 26;
int pSw = handleColorSwatchClick(mx, my, cx, y);
if (pSw >= 0) { cfg.petColorMode = 1; cfg.petCustomColor = SWATCH_COLORS[pSw]; save(); return true; }
} else if (activeTab == 3) {
if (checkToggle(mx, my, cx, y, cw)) { cfg.killEffectType = (cfg.killEffectType + 1) % SunModels3D.KILL_EFFECT_NAMES.length; save(); return true; } y += 27;
if (cfg.killEffectType == 15) {
if (checkToggle(mx, my, cx, y, cw)) { cfg.shahedColorMode = (cfg.shahedColorMode + 1) % SunModels3D.SHAHED_COLORS.length; save(); return true; } y += 27;
}
if (checkToggle(mx, my, cx, y, cw)) { cfg.killEffectColorMode = (cfg.killEffectColorMode + 1) % COLOR_MODES.length; save(); return true; } y += 26;
int kSw = handleColorSwatchClick(mx, my, cx, y);
if (kSw >= 0) { cfg.killEffectColorMode = 1; cfg.killEffectCustomColor = SWATCH_COLORS[kSw]; save(); return true; } y += 27;
if (checkToggle(mx, my, cx, y, cw)) { cfg.killEffectSounds = !cfg.killEffectSounds; save(); return true; } y += 27;
if (inside(mx, my, cx + 115, y, cw - 122, 20)) { cfg.killEffectScale = 0.6f + MathHelper.clamp((mx - (cx + 115)) / (float) (cw - 122), 0.0f, 1.0f) * 1.1f; save(); return true; } y += 28;
if (inside(mx, my, cx, y, cw, 26) && this.client.player != null && cfg.killEffectType > 0) {
float yawRad = (float) Math.toRadians(this.client.player.getYaw());
int keCol = SunModels3D.resolvePartColor(cfg.killEffectColorMode, cfg.killEffectCustomColor, getAccentColor(), 0.0f);
SunModels3D.killAnims.add(new SunModels3D.KillAnim(
this.client.player.getX() - Math.sin(yawRad) * 3.5, this.client.player.getY(), this.client.player.getZ() + Math.cos(yawRad) * 3.5,
this.client.player.getX(), this.client.player.getY(), this.client.player.getZ(),
1.8f, 0.6f, this.client.player.getYaw(), this.client.player, cfg.killEffectType, System.currentTimeMillis(), keCol));
if (cfg.killEffectSounds) playEffectSpecificSound(this.client, cfg.killEffectType);
return true;
}
} else if (activeTab == 4) {
if (checkToggle(mx, my, cx, y, cw)) { cfg.killSayEnabled = !cfg.killSayEnabled; save(); return true; } y += 28;
if (checkToggle(mx, my, cx, y, cw)) { cfg.killSayPreset = (cfg.killSayPreset + 1) % KILL_PHRASE_PRESETS.length; cfg.killSayCustom = KILL_PHRASE_PRESETS[cfg.killSayPreset]; save(); return true; } y += 28;
if (inside(mx, my, cx, y, cw, 24)) { typingPhrase = true; return true; }
} else if (activeTab == 5) {
if (checkToggle(mx, my, cx, y, cw)) { cfg.autoSprint = !cfg.autoSprint; save(); return true; } y += 27;
if (checkToggle(mx, my, cx, y, cw)) { cfg.damageIndicator = !cfg.damageIndicator; save(); return true; } y += 27;
if (checkToggle(mx, my, cx, y, cw)) { cfg.hitParticles = !cfg.hitParticles; save(); return true; } y += 27;
if (checkToggle(mx, my, cx, y, cw)) { cfg.entityEsp = !cfg.entityEsp; save(); return true; } y += 27;
if (checkToggle(mx, my, cx, y, cw)) { cfg.lowFire = !cfg.lowFire; save(); return true; } y += 27;
if (checkToggle(mx, my, cx, y, cw)) { cfg.noHurtCam = !cfg.noHurtCam; save(); return true; } y += 27;
if (checkToggle(mx, my, cx, y, cw)) { cfg.aiPetType = (cfg.aiPetType + 1) % AI_PET_NAMES.length; save(); return true; } y += 27;
if (checkToggle(mx, my, cx, y, cw)) { cfg.optimizeVisuals = !cfg.optimizeVisuals; save(); return true; }
} else if (activeTab == 6) {
if (checkToggle(mx, my, cx, y, cw)) { cfg.themeMode = (cfg.themeMode + 1) % 3; save(); return true; } y += 28;
for (int i = 0; PRESET_COLORS.length > i; i++) {
if (inside(mx, my, cx + (i % 2) * (cw / 2 + 2), y + (i / 2) * 28, cw / 2 - 4, 24)) { cfg.themeMode = 0; cfg.presetIndex = i; save(); return true; }
}
y += 88;
if (inside(mx, my, cx, y, cw, 18)) { cfg.themeMode = 1; cfg.customHue = MathHelper.clamp((mx - cx) / (float) cw, 0.0f, 1.0f); save(); return true; }
} else if (activeTab == 7) {
if (inside(mx, my, cx, y, cw - 74, 24)) { typingProfile = true; return true; }
if (inside(mx, my, cx + cw - 68, y, 68, 24)) {
String name = newProfileName.isEmpty() ? "profile_" + (System.currentTimeMillis() % 1000) : newProfileName;
saveConfig(new File(PROFILES_DIR, name + ".json")); activeProfileName = name; newProfileName = ""; typingProfile = false; return true;
}
y += 32;
File[] files = PROFILES_DIR.listFiles((dir, name) -> name.endsWith(".json"));
if (files != null) {
for (File f : files) {
if (inside(mx, my, cx, y, cw - 98, 22)) { loadConfig(f); save(); activeProfileName = f.getName().replace(".json", ""); return true; }
if (inside(mx, my, cx + cw - 94, y, 45, 22)) { saveConfig(f); activeProfileName = f.getName().replace(".json", ""); return true; }
if (inside(mx, my, cx + cw - 45, y, 45, 22)) { f.delete(); if (activeProfileName.equals(f.getName().replace(".json", ""))) activeProfileName = "default"; return true; }
y += 26;
}
}
}
return super.mouseClicked(click, doubled);
}
private int handleColorSwatchClick(int mx, int my, int cx, int y) {
for (int i = 0; SWATCH_COLORS.length > i; i++) if (inside(mx, my, cx + 6 + i * 28, y, 22, 18)) return i;
return -1;
}
@Override public boolean mouseReleased(Click click) { if (draggingHud || draggingKeys) { draggingHud = false; draggingKeys = false; save(); } return super.mouseReleased(click); }
@Override public void mouseMoved(double mx, double my) {
if (draggingHud) { cfg.hudX = MathHelper.clamp((int) mx - dragOffX, 4, this.width - 170); cfg.hudY = MathHelper.clamp((int) my - dragOffY, 4, this.height - 50); }
if (draggingKeys) { cfg.keysX = MathHelper.clamp((int) mx - dragOffX, 4, this.width - 80); cfg.keysY = MathHelper.clamp((int) my - dragOffY, 4, this.height - 95); }
super.mouseMoved(mx, my);
}
private void save() { saveConfig(MAIN_CONFIG_FILE); }
private boolean checkToggle(int mx, int my, int x, int y, int w) { return inside(mx, my, x, y, w, 23); }
private boolean inside(int mx, int my, int x, int y, int w, int h) { return mx >= x && x + w >= mx && my >= y && y + h >= my; }
@Override public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
int accent = getAccentColor() | 0xFF000000;
ctx.fill(0, 0, this.width, this.height, 0x80050609);
int wx = this.width / 2 - 270, wy = this.height / 2 - 180;
drawSmoothRect(ctx, wx, wy, 540, 360, 19, 0xF00B0C11);
drawSmoothRect(ctx, wx + 8, wy + 8, 120, 344, 15, 0xF20E1017);
SunModels3D.drawPlayerBadge2D(ctx, wx + 15, wy + 15, 24, accent);
drawCleanText(ctx, this.client, "SunVisuals", wx + 44, wy + 19, 0xFFFFFFFF, false);
drawCleanText(ctx, this.client, "1.21.11", wx + 44, wy + 30, accent, false);
String[] names = {"Visuals", "Atmosphere", "Cosmetics", "Kill Effects", "Phrases", "Misc", "Themes", "Configs"};
for (int t = 0; names.length > t; t++) {
int ty = wy + 48 + t * 31;
boolean sel = (activeTab == t);
drawSmoothRect(ctx, wx + 12, ty, 112, 25, 11, sel ? accent : 0xFF141722);
drawCleanText(ctx, this.client, names[t], wx + 22, ty + 9, sel ? 0xFF000000 : 0xFFCBD5E1, false);
}
int footY = wy + 316;
drawSmoothRect(ctx, wx + 12, footY, 112, 32, 10, 0xFF131620);
String userName = (this.client.player != null) ? this.client.player.getName().getString() : this.client.getSession().getUsername();
drawCleanText(ctx, this.client, this.client.textRenderer.trimToWidth(userName, 96), wx + 19, footY + 6, 0xFFFFFFFF, false);
drawCleanText(ctx, this.client, "CFG: " + this.client.textRenderer.trimToWidth(activeProfileName, 74), wx + 19, footY + 18, accent, false);
int cx = wx + 136, cw = 390, cyStart = wy + 20, cyEnd = wy + 344, viewH = cyEnd - cyStart;
ctx.enableScissor(cx - 2, cyStart, cx + cw + 4, cyEnd);
int y = cyStart - scrollOffset, startY = y;
if (activeTab == 0) {
drawToggle(ctx, cx, y, cw, "Dynamic Island (Островок)", cfg.watermark, accent); y += 27;
drawToggle(ctx, cx, y, cw, "Custom Hotbar (Чёрный хотбар)", cfg.customHotbar, accent); y += 27;
drawToggle(ctx, cx, y, cw, "Target HUD", cfg.targetHud, accent); y += 27;
drawToggle(ctx, cx, y, cw, "Keystrokes (WASD)", cfg.keystrokes, accent); y += 27;
drawToggle(ctx, cx, y, cw, "Счётчик CPS в Keystrokes", cfg.keystrokesCps, accent); y += 27;
drawToggle(ctx, cx, y, cw, "Кастомный прицел", cfg.customCrosshair, accent); y += 27;
drawToggle(ctx, cx, y, cw, "Хитмаркеры при ударе", cfg.hitMarkers, accent); y += 27;
drawToggle(ctx, cx, y, cw, "Jump Circles (3D-круги прыжка)", cfg.jumpCircles, accent); y += 27;
drawCycle(ctx, cx, y, cw, "Стиль круга", SunModels3D.JUMP_CIRCLE_NAMES[cfg.jumpCircleStyle], accent); y += 27;
drawToggle(ctx, cx, y, cw, "3D Trails (Шлейф за игроком)", cfg.playerTrails, accent); y += 27;
drawToggle(ctx, cx, y, cw, "China Hat (3D-нимб)", cfg.chinaHat, accent); y += 27;
drawCycle(ctx, cx, y, cw, "Стиль China Hat", SunModels3D.CHINA_HAT_NAMES[cfg.chinaHatStyle], accent); y += 27;
drawToggle(ctx, cx, y, cw, "Aura Rings (Орбиты)", cfg.auraRings, accent); y += 27;
drawCycle(ctx, cx, y, cw, "Target ESP", SunModels3D.TARGET_ESP_NAMES[cfg.targetEspStyle], accent); y += 27;
} else if (activeTab == 1) {
drawToggle(ctx, cx, y, cw, "Модуль Атмосферы", cfg.atmosphereEnabled, accent); y += 27;
drawToggle(ctx, cx, y, cw, "WorldLyrics (Слова трека в мире)", cfg.worldLyrics, accent); y += 27;
drawCycle(ctx, cx, y, cw, "Небо и 3D-Облака", SunModels3D.CUSTOM_SKY_NAMES[cfg.customSkyMode], accent); y += 27;
drawCycle(ctx, cx, y, cw, "Погода", ATMO_WEATHER_NAMES[cfg.atmosphereWeatherMode], accent); y += 27;
drawToggle(ctx, cx, y, cw, "Текстура снега на блоках", cfg.snowOnBlocks, accent); y += 27;
drawToggle(ctx, cx, y, cw, "Независимый 3D-Туман", cfg.fogEnabled, accent); y += 27;
drawCycle(ctx, cx, y, cw, "Цвет тумана", cfg.fogColorMode == 0 ? "Как тема" : "Свой цвет", accent); y += 27;
drawColorSwatches(ctx, cx, y, cfg.fogCustomColor, cfg.fogColorMode == 1); y += 25;
drawSliderRow(ctx, cx, y, cw, "Плотность тумана", cfg.fogAlpha, accent); y += 27;
drawCycle(ctx, cx, y, cw, "Время суток", TIME_NAMES[cfg.timePreset], accent); y += 27;
drawToggle(ctx, cx, y, cw, "Fullbright (Ночное зрение)", cfg.fullbright, accent); y += 27;
} else if (activeTab == 2) {
drawToggle(ctx, cx, y, cw, "3D Cosmetics (Blockbench Модели)", cfg.cosmeticsEnabled, accent); y += 28;
drawCycle(ctx, cx, y, cw, "Крылья", SunGeoEngine.GEO_WING_NAMES[cfg.wingType], accent); y += 27;
drawCycle(ctx, cx, y, cw, "Цвет крыльев", COLOR_MODES[cfg.wingColorMode], accent); y += 26;
drawColorSwatches(ctx, cx, y, cfg.wingCustomColor, cfg.wingColorMode == 1); y += 28;
drawCycle(ctx, cx, y, cw, "Шляпа", SunGeoEngine.GEO_HAT_NAMES[cfg.hatType], accent); y += 27;
drawCycle(ctx, cx, y, cw, "Цвет шляпы", COLOR_MODES[cfg.hatColorMode], accent); y += 26;
drawColorSwatches(ctx, cx, y, cfg.hatCustomColor, cfg.hatColorMode == 1); y += 28;
drawCycle(ctx, cx, y, cw, "Плащ / Спина", SunGeoEngine.GEO_CAPE_NAMES[cfg.capeType], accent); y += 27;
drawCycle(ctx, cx, y, cw, "Цвет плаща", COLOR_MODES[cfg.capeColorMode], accent); y += 26;
drawColorSwatches(ctx, cx, y, cfg.capeCustomColor, cfg.capeColorMode == 1); y += 28;
drawCycle(ctx, cx, y, cw, "Питомец", SunGeoEngine.GEO_PET_NAMES[cfg.petType], accent); y += 27;
drawCycle(ctx, cx, y, cw, "Цвет питомца", COLOR_MODES[cfg.petColorMode], accent); y += 26;
drawColorSwatches(ctx, cx, y, cfg.petCustomColor, cfg.petColorMode == 1); y += 28;
} else if (activeTab == 3) {
drawCycle(ctx, cx, y, cw, "Эффект", SunModels3D.KILL_EFFECT_NAMES[cfg.killEffectType], accent); y += 27;
if (cfg.killEffectType == 15) {
drawCycle(ctx, cx, y, cw, "Корпус Шахеда", SunModels3D.SHAHED_COLORS[cfg.shahedColorMode], accent); y += 27;
}
drawCycle(ctx, cx, y, cw, "Цвет эффекта", COLOR_MODES[cfg.killEffectColorMode], accent); y += 26;
drawColorSwatches(ctx, cx, y, cfg.killEffectCustomColor, cfg.killEffectColorMode == 1); y += 27;
drawToggle(ctx, cx, y, cw, "Звуки эффектов убийства", cfg.killEffectSounds, accent); y += 27;
drawSliderRow(ctx, cx, y, cw, "Размер эффекта", (cfg.killEffectScale - 0.6f) / 1.1f, accent); y += 28;
drawSmoothRect(ctx, cx, y, cw, 26, 12, accent);
drawCleanText(ctx, this.client, "Тест Kill-анимации (Перед собой)", cx + cw / 2, y + 9, 0xFF000000, true); y += 30;
} else if (activeTab == 4) {
drawToggle(ctx, cx, y, cw, "Фразы после килла", cfg.killSayEnabled, accent); y += 28;
drawCycle(ctx, cx, y, cw, "Пресет", KILL_PHRASE_PRESETS[cfg.killSayPreset], accent); y += 28;
drawSmoothRect(ctx, cx, y, cw, 24, 11, typingPhrase ? 0xFF1E2233 : 0xFF131620);
drawCleanText(ctx, this.client, "Текст: " + cfg.killSayCustom + (typingPhrase ? "" : ""), cx + 10, y + 8, 0xFFFFFFFF, false); y += 30;
drawCleanText(ctx, this.client, "Подсказка: %player% заменится на ник убитого", cx + 6, y, 0xFF64748B, false); y += 18;
} else if (activeTab == 5) {
drawToggle(ctx, cx, y, cw, "AutoSprint (Авто-бег)", cfg.autoSprint, accent); y += 27;
drawToggle(ctx, cx, y, cw, "Индикатор урона (-HP)", cfg.damageIndicator, accent); y += 27;
drawToggle(ctx, cx, y, cw, "Частицы при ударе", cfg.hitParticles, accent); y += 27;
drawToggle(ctx, cx, y, cw, "Entity ESP (Подсветка)", cfg.entityEsp, accent); y += 27;
drawToggle(ctx, cx, y, cw, "Low Fire (Без огня)", cfg.lowFire, accent); y += 27;
drawToggle(ctx, cx, y, cw, "No Hurt Cam (Без тряски)", cfg.noHurtCam, accent); y += 27;
drawCycle(ctx, cx, y, cw, "AI Питомец", AI_PET_NAMES[cfg.aiPetType], accent); y += 27;
drawToggle(ctx, cx, y, cw, "Оптимизация 3D-шейдеров", cfg.optimizeVisuals, accent); y += 27;
} else if (activeTab == 6) {
String mName = cfg.themeMode == 0 ? "Пресет" : (cfg.themeMode == 1 ? "Свой цвет" : "RGB Перелив");
drawCycle(ctx, cx, y, cw, "Режим", mName, accent); y += 28;
for (int i = 0; PRESET_COLORS.length > i; i++) {
int bx = cx + (i % 2) * (cw / 2 + 2), by = y + (i / 2) * 28;
boolean active = (cfg.themeMode == 0 && cfg.presetIndex == i);
drawSmoothRect(ctx, bx, by, cw / 2 - 4, 24, 11, active ? (PRESET_COLORS[i] | 0xFF000000) : 0xFF131620);
drawCleanText(ctx, this.client, PRESET_NAMES[i], bx + 10, by + 8, active ? 0xFF000000 : 0xFFE2E8F0, false);
}
y += 88;
for (int px = 0; cw > px; px += 4) ctx.fill(cx + px, y, cx + px + 4, y + 15, Color.HSBtoRGB(px / (float) cw, 0.85f, 1.0f) | 0xFF000000);
drawSmoothRect(ctx, cx + (int) (cfg.customHue * (cw - 6)), y - 2, 6, 19, 3, 0xFFFFFFFF);
y += 24;
} else if (activeTab == 7) {
drawSmoothRect(ctx, cx, y, cw - 74, 24, 11, typingProfile ? 0xFF1E2233 : 0xFF131620);
drawCleanText(ctx, this.client, newProfileName.isEmpty() && !typingProfile ? "Имя профиля..." : newProfileName + (typingProfile ? "" : ""), cx + 10, y + 8, 0xFF94A3B8, false);
drawSmoothRect(ctx, cx + cw - 68, y, 68, 24, 11, accent);
drawCleanText(ctx, this.client, "Создать", cx + cw - 34, y + 8, 0xFF000000, true);
y += 32;
File[] files = PROFILES_DIR.listFiles((dir, name) -> name.endsWith(".json"));
if (files != null) {
for (File f : files) {
String pName = f.getName().replace(".json", "");
boolean isAct = pName.equals(activeProfileName);
drawSmoothRect(ctx, cx, y, cw - 98, 22, 10, isAct ? 0xFF1B2030 : 0xFF131620);
drawCleanText(ctx, this.client, pName, cx + 10, y + 7, isAct ? accent : 0xFFE2E8F0, false);
drawSmoothRect(ctx, cx + cw - 94, y, 45, 22, 10, 0xFF1E2433);
drawCleanText(ctx, this.client, "Save", cx + cw - 71, y + 7, 0xFFFFFFFF, true);
drawSmoothRect(ctx, cx + cw - 45, y, 45, 22, 10, 0xFF3F151D);
drawCleanText(ctx, this.client, "Del", cx + cw - 22, y + 7, 0xFFFCA5A5, true);
y += 26;
}
}
}
int totalContentH = y - startY;
maxScroll = Math.max(0, totalContentH - viewH + 10);
ctx.disableScissor();
if (maxScroll > 0) {
int trackH = viewH - 6, thumbH = Math.max(24, (int) ((viewH / (float) totalContentH) * trackH));
int thumbY = cyStart + 3 + (int) ((scrollOffset / (float) maxScroll) * (trackH - thumbH));
drawSmoothRect(ctx, wx + 532, cyStart + 3, 3, trackH, 2, 0xFF1A1E2B);
drawSmoothRect(ctx, wx + 532, thumbY, 3, thumbH, 2, accent);
}
}
private void drawColorSwatches(DrawContext ctx, int x, int y, int selectedCol, boolean customActive) {
for (int i = 0; SWATCH_COLORS.length > i; i++) {
int sx = x + 6 + i * 28, c = SWATCH_COLORS[i] | 0xFF000000;
if (customActive && c == (selectedCol | 0xFF000000)) drawSmoothRect(ctx, sx - 2, y - 2, 26, 22, 6, 0xFFFFFFFF);
drawSmoothRect(ctx, sx, y, 22, 18, 5, c);
}
}
private void drawSliderRow(DrawContext ctx, int x, int y, int w, String label, float ratio, int accent) {
int solidAccent = accent | 0xFF000000;
drawSmoothRect(ctx, x, y, w, 23, 11, 0xFF131620);
drawCleanText(ctx, this.client, label, x + 10, y + 8, 0xFFE2E8F0, false);
int barX = x + 115, barW = w - 122;
drawSmoothRect(ctx, barX, y + 8, barW, 6, 3, 0xFF1F2433);
drawSmoothRect(ctx, barX, y + 8, Math.max(6, (int) (barW * ratio)), 6, 3, solidAccent);
}
private void drawToggle(DrawContext ctx, int x, int y, int w, String label, boolean state, int accent) {
int solidAccent = accent | 0xFF000000;
drawSmoothRect(ctx, x, y, w, 23, 11, 0xFF131620);
drawCleanText(ctx, this.client, label, x + 10, y + 8, 0xFFE2E8F0, false);
int pillX = x + w - 36, pillY = y + 5;
drawSmoothRect(ctx, pillX, pillY, 28, 13, 6, state ? solidAccent : 0xFF232838);
drawSmoothRect(ctx, state ? pillX + 15 : pillX + 2, pillY + 2, 9, 9, 4, state ? 0xFF000000 : 0xFF94A3B8);
}
private void drawCycle(DrawContext ctx, int x, int y, int w, String label, String value, int accent) {
int solidAccent = accent | 0xFF000000;
drawSmoothRect(ctx, x, y, w, 23, 11, 0xFF131620);
drawCleanText(ctx, this.client, label, x + 10, y + 8, 0xFFE2E8F0, false);
drawCleanText(ctx, this.client, value, x + w - SunFont.getWidth(this.client, value) - 10, y + 8, solidAccent, false);
}
}
}
