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
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.Heightmap;
import org.lwjgl.glfw.GLFW;

import java.awt.Color;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.time.LocalTime;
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
    public static final File CONFIG_DIR = new File(FabricLoader.getInstance().getConfigDir().toFile(), "sunvisuals");
    public static final File PROFILES_DIR = new File(CONFIG_DIR, "profiles");
    public static final File MAIN_CONFIG_FILE = new File(CONFIG_DIR, "active_config.json");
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

    public static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    public static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    public static final int[] PRESET_COLORS = {0xFFF59E0B, 0xFFF43F5E, 0xFFA855F7, 0xFF38BDF8, 0xFF10B981, 0xFFFFFFFF};
    public static final String[] PRESET_NAMES = {"Sun Gold", "Rose Neon", "Amethyst", "Cyber Blue", "Emerald", "Pure White"};
    public static final String[] BG_NAMES = {"1. Неон-Частицы", "2. Градиент", "3. Волны", "4. Космос", "5. Кибер-Сетка"};
    public static final String[] ATMO_WEATHER_NAMES = {"Обычная", "Снегопад", "Снег + Гроза", "Ливень (Лужи)"};
    public static final String[] TIME_NAMES = {"Обычное", "День", "Закат", "Ночь"};
    public static final String[] AI_PET_NAMES = {"Выкл", "Claude", "Gemini", "DeepSeek", "ChatGPT"};
    public static final String[] COLOR_MODES = {"Как тема", "Свой цвет", "RGB Перелив"};
    public static final int[] SWATCH_COLORS = {
            0xFFF59E0B, 0xFFEF4444, 0xFFEC4899, 0xFFA855F7, 0xFF38BDF8, 0xFF10B981, 0xFFFFFFFF, 0xFF18181B
    };
    public static final String[] KILL_PHRASE_PRESETS = {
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
                if (cur instanceof TitleScreen && !(cur instanceof SunMenus.ModernTitleScreen)) {
                    client.setScreen(new SunMenus.ModernTitleScreen());
                } else if (cur instanceof MultiplayerScreen) {
                    client.setScreen(new SunMenus.PS5MultiplayerScreen(new SunMenus.ModernTitleScreen()));
                } else if (cur instanceof SelectWorldScreen) {
                    client.setScreen(new SunMenus.PS5SingleplayerScreen(new SunMenus.ModernTitleScreen()));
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
int spawnCount = cfg.optimizeParticles ? 10 : 22;
for (int s = 0; spawnCount > s; s++) {
if (SunModels3D.snowFlakes3D.size() > (cfg.optimizeParticles ? 380 : 750)) break;
double sx = client.player.getX() + (rng.nextDouble() - 0.5) * 48.0;
double sy = client.player.getY() + 2.0 + rng.nextDouble() * 14.0;
double sz = client.player.getZ() + (rng.nextDouble() - 0.5) * 48.0;
float szFlake = 0.65f + rng.nextFloat() * 0.65f;
SunModels3D.snowFlakes3D.add(new SunModels3D.SnowFlake3D(
sx, sy, sz,
(rng.nextDouble() - 0.5) * 0.02,
-0.055 - rng.nextDouble() * 0.035,
(rng.nextDouble() - 0.5) * 0.02,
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
int pIdx = MathHelper.clamp(cfg.killSayPreset, 0, KILL_PHRASE_PRESETS.length - 1);
String phrase = (cfg.killSayCustom == null || cfg.killSayCustom.isBlank()) ? KILL_PHRASE_PRESETS[pIdx] : cfg.killSayCustom;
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
if (cfg.watermark) renderWatermark(drawContext, client, accent);
if (cfg.aiPetType > 0) renderAiMascot(drawContext, client, accent);
if (cfg.customCrosshair) renderCrosshair(drawContext, client, accent);
if (cfg.hitMarkers && 180L > System.currentTimeMillis() - hitMarkerTime) renderHitMarker(drawContext, client, accent);
if (cfg.keystrokes) renderKeystrokes(drawContext, client, accent);
if (cfg.targetHud) renderTargetHud(drawContext, client, accent);
if (cfg.damageIndicator) renderDamagePopups(drawContext, client, accent);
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
public static void drawAiPetAvatarLarge(DrawContext ctx, int x, int y, int petType) {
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
}
