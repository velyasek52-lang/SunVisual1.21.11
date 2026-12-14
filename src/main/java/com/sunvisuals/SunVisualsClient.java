package com.sunvisuals;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.Camera;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import java.awt.Color;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class SunVisualsClient implements ClientModInitializer {

    public static class ModConfig {
        public boolean watermark = true;
        public boolean watermarkMusic = true;
        public boolean targetHud = true;
        public boolean keystrokes = true;
        public boolean keystrokesCps = true;
        public boolean customCrosshair = true;
        public int crosshairSize = 5;
        public int crosshairGap = 3;
        public boolean nameBadge = true;
        public boolean jumpCircles = true;
        public int jumpCircleStyle = 0;
        public float jumpCircleRadius = 1.65f;
        public boolean playerTrails = true;
        public float trailLength = 0.95f;
        public boolean chinaHat = true;
        public int chinaHatStyle = 0;
        public boolean auraRings = true;
        public int targetEspStyle = 0;
        public boolean hitParticles = true;
        public int particleCount = 18;
        public boolean entityEsp = false;
        public boolean hitMarkers = true;
        public boolean damageIndicator = true;

        public boolean atmosphereEnabled = true;
        public int customSkyMode = 1;
        public int atmosphereWeatherMode = 1;
        public boolean snowOnBlocks = true;
        public boolean fogEnabled = true;
        public int fogColorMode = 0;
        public int fogCustomColor = 0xFF38BDF8;
        public float fogAlpha = 0.45f;
        public boolean fullbright = true;
        public int timePreset = 0;

        public boolean cosmeticsEnabled = true;
        public int wingType = 1;
        public int wingTexture = 0;
        public int wingColorMode = 0;
        public int wingCustomColor = 0xFFF59E0B;

        public int hatType = 1;
        public int hatTexture = 0;
        public int hatColorMode = 0;
        public int hatCustomColor = 0xFF65A30D;

        public int capeType = 1;
        public int capeTexture = 0;
        public int capeColorMode = 0;
        public int capeCustomColor = 0xFFF59E0B;

        public int petType = 1;
        public int petTexture = 0;
        public int petColorMode = 0;
        public int petCustomColor = 0xFFEA580C;

        public float cosmeticScale = 1.0f;

        public int killEffectType = 15;
        public float killEffectScale = 1.2f;
        public int killEffectColorMode = 0;
        public int killEffectCustomColor = 0xFFEF4444;
        public int shahedColorMode = 0;
        public boolean killEffectSounds = true;

        public boolean killSayEnabled = true;
        public int killSayPreset = 0;
        public String killSayCustom = "Короля не убить.";

        public int hitSoundType = 1;
        public int killSoundType = 1;
        public float soundVolume = 0.9f;
        public int aiPetType = 1;
        public boolean autoGgEnabled = true;
        public String autoGgText = "GG";
        public boolean autoSprint = true;
        public boolean lowFire = true;
        public boolean noHurtCam = true;
        public boolean optimizeVisuals = false;
        public boolean optimizeParticles = false;

        public boolean customMenu = true;
        public int bgIndex = 0;
        public int themeMode = 0;
        public int presetIndex = 0;
        public float customHue = 0.09f;

        public int hudX = 24;
        public int hudY = 64;
        public int keysX = 24;
        public int keysY = 122;
    }

    public static ModConfig cfg = new ModConfig();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File CONFIG_DIR = new File(FabricLoader.getInstance().getConfigDir().toFile(), "sunvisuals");
    private static final File PROFILES_DIR = new File(CONFIG_DIR, "profiles");
    private static final File SOUNDS_DIR = new File(CONFIG_DIR, "sounds");
    private static final File MAIN_CONFIG_FILE = new File(CONFIG_DIR, "default.json");

    public static String activeProfileName = "default";

    public static final String[] ATMO_WEATHER_NAMES = {
            "Выкл",
            "1. Метель 3D + Снег",
            "2. Дождь + Лужи (10с)",
            "3. Шейдерная Гроза",
            "4. Просто Дождь",
            "5. Солнечные Лучи"
    };
    public static final String[] TIME_NAMES = {"Закат", "Ночь", "День", "Рассвет"};
    public static final String[] COLOR_MODES = {"Палитра модели", "Свой цвет", "Rainbow RGB"};
    public static final String[] HIT_SOUNDS = {"Выкл", "Bell Ding", "XP Orb", "Crystal Note", "Pop Hit", "Custom WAV"};
    public static final String[] KILL_SOUNDS = {"Auto (По эффекту)", "Thunder Strike", "Level Up", "Anvil Smash", "Dragon Roar", "Custom WAV"};
    public static final String[] AI_PET_NAMES = {"Выкл", "Claude", "Gemini", "DeepSeek", "GPT-4o"};
    public static final String[] PRESET_NAMES = {"Sun Gold", "Rose Pink", "Royal Violet", "Cyber Cyan", "Emerald", "Snow White"};
    public static final String[] BG_NAMES = {
            "Нейросеть частиц", "Солнечный закат", "Неоновые волны",
            "Звёздный варп", "Кибер-сетка"
    };
    public static final String[] KILL_PHRASE_PRESETS = {
            "Короля не убить.",
            "Свет придаёт мне силу!",
            "Твоя тень даже не успела за мной.",
            "Слишком легко для SunVisuals.",
            "Абсолютное превосходство.",
            "Отдыхай, следующий."
    };
    public static final int[] SWATCH_COLORS = {
            0xFFF59E0B, 0xFFEF4444, 0xFFEC4899, 0xFFA855F7,
            0xFF3B82F6, 0xFF06B6D4, 0xFF10B981, 0xFFFFFFFF
    };

    private static final String[] CLAUDE_PHRASES = {
            "Claude: Блестящая работа, %s повержен!",
            "Claude: Чистейший контроль дистанции против %s.",
            "Claude: %s не оставил ни единого шанса."
    };
    private static final String[] GEMINI_PHRASES = {
            "Gemini: Отлично! %s отправлен на спавн.",
            "Gemini: Идеальный тайминг удара по %s!",
            "Gemini: +1 фраг в копилку — %s повержен."
    };
    private static final String[] DEEPSEEK_PHRASES = {
            "DeepSeek: Цель %s успешно нейтрализована.",
            "DeepSeek: Расчёт траектории завершён: %s устранён.",
            "DeepSeek: Эффективность 100%%. Противник %s пал."
    };
    private static final String[] GPT_PHRASES = {
            "GPT-4o: Хорош! Чистый килл по %s!",
            "GPT-4o: Мощный финиш! %s повержен.",
            "GPT-4o: Так держать, %s вообще без шансов."
    };

    public static LivingEntity currentTarget = null;
    public static long lastHitTime = 0;
    public static long lastHitMarkerTime = 0;
    public static float lastDamageDealt = 0f;
    public static volatile String currentTrack = "";
    private static float wmAnimWidth = 175f;
    private static boolean wasOnGround = true;

    private static long bootTime = 0;
    private static final Random phraseRand = new Random();
    private static String aiPetMessage = "";
    private static long aiPetMsgTime = 0;
    private static long lastAutoGgTime = 0;
    private static long lastStormBoltTime = 0;
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private static final List<Long> lmbClicks = new ArrayList<>();
    private static final List<Long> rmbClicks = new ArrayList<>();
    private static boolean lmbDown = false;
    private static boolean rmbDown = false;

    private static KeyBinding openGuiKey;
    private static boolean rightShiftWasDown = false;

    @Override
    public void onInitializeClient() {
        CONFIG_DIR.mkdirs();
        PROFILES_DIR.mkdirs();
        SOUNDS_DIR.mkdirs();
        loadConfig(MAIN_CONFIG_FILE);
        SunModels3D.initWorldRenderer();

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("sunvisuals", "main"));
        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Открыть CS-GUI SunVisuals",
                InputUtil.Type.KEYSYM,
GLFW.GLFW_KEY_RIGHT_SHIFT,
category
));
ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
if (cfg.customMenu && screen instanceof TitleScreen && !(screen instanceof ModernTitleScreen)) {
if (bootTime == 0) bootTime = System.currentTimeMillis();
client.setScreen(new ModernTitleScreen());
}
});
ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
if (!cfg.autoGgEnabled || overlay) return;
String raw = message.getString().toLowerCase();
if (raw.contains("победил") || raw.contains("победа") || raw.contains("winner") || raw.contains("victory") || raw.contains("game over")) {
sendChatSafe(MinecraftClient.getInstance(), (cfg.autoGgText == null || cfg.autoGgText.isBlank()) ? "GG" : cfg.autoGgText.trim());
}
});
ClientTickEvents.END_CLIENT_TICK.register(client -> {
if (client.player == null || client.world == null) return;
long now = System.currentTimeMillis();
boolean isRightShiftDown = InputUtil.isKeyPressed(client.getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT);
boolean keyPressed = openGuiKey.wasPressed() || (isRightShiftDown && !rightShiftWasDown);
rightShiftWasDown = isRightShiftDown;
if (keyPressed) {
if (client.currentScreen instanceof CsGuiScreen) {
client.setScreen(null);
saveConfig(MAIN_CONFIG_FILE);
} else if (client.currentScreen == null) {
client.setScreen(new CsGuiScreen());
}
}
if (cfg.autoSprint && client.options.forwardKey.isPressed() && !client.player.isSneaking() && !client.player.horizontalCollision) {
client.player.setSprinting(true);
}
boolean curLmb = client.options.attackKey.isPressed();
boolean curRmb = client.options.useKey.isPressed();
if (curLmb && !lmbDown) lmbClicks.add(now);
if (curRmb && !rmbDown) rmbClicks.add(now);
lmbDown = curLmb;
rmbDown = curRmb;
lmbClicks.removeIf(t -> now - t > 1000L);
rmbClicks.removeIf(t -> now - t > 1000L);
if (cfg.atmosphereEnabled && cfg.fullbright && client.options.getGamma().getValue() < 12.0) {
client.options.getGamma().setValue(12.0);
}
if (cfg.atmosphereEnabled && cfg.atmosphereWeatherMode > 0) {
int pCount = cfg.optimizeVisuals ? 8 : 16;
switch (cfg.atmosphereWeatherMode) {
case 1 -> { // 1. Метель 3D + Снег на блоках
for (int i = 0; i < pCount; i++) {
double px = client.player.getX() + (Math.random() - 0.5) * 24.0;
double py = client.player.getY() + 1.0 + Math.random() * 10.0;
double pz = client.player.getZ() + (Math.random() - 0.5) * 24.0;
client.world.addParticleClient(ParticleTypes.SNOWFLAKE, px, py, pz, 0.05, -0.08, 0.04);
if (i % 2 == 0) {
if (SunModels3D.snowFlakes3D.size() > 140) SunModels3D.snowFlakes3D.remove(0);
SunModels3D.snowFlakes3D.add(new SunModels3D.SnowFlake3D(
px, py + 2.0, pz,
0.04 + Math.random() * 0.02, -0.065 - Math.random() * 0.03, 0.03 + Math.random() * 0.02,
0.85f + (float) Math.random() * 0.65f, now));
}
}
if (cfg.snowOnBlocks && Math.random() < 0.35) {
double bx = Math.floor(client.player.getX() + (Math.random() - 0.5) * 16.0) + 0.5;
double bz = Math.floor(client.player.getZ() + (Math.random() - 0.5) * 16.0) + 0.5;
if (SunModels3D.snowPatches.size() > 55) SunModels3D.snowPatches.remove(0);
SunModels3D.snowPatches.add(new SunModels3D.SnowGroundPatch(bx, client.player.getY(), bz, now));
}
}
case 2 -> { // 2. Оптимизированный Дождь + Лужи (10с)
for (int i = 0; i < pCount; i++) {
double px = client.player.getX() + (Math.random() - 0.5) * 20.0;
double py = client.player.getY() + 2.0 + Math.random() * 9.0;
double pz = client.player.getZ() + (Math.random() - 0.5) * 20.0;
client.world.addParticleClient(ParticleTypes.FALLING_WATER, px, py, pz, 0.03, -0.48, 0.02);
if (i % 5 == 0 && Math.random() < 0.14) {
double gx = client.player.getX() + (Math.random() - 0.5) * 14.0;
double gz = client.player.getZ() + (Math.random() - 0.5) * 14.0;
if (SunModels3D.fullPuddles.size() > 24) SunModels3D.fullPuddles.remove(0);
SunModels3D.fullPuddles.add(new SunModels3D.PuddleSpot(gx, client.player.getY() + 0.03, gz, 0.65 + Math.random() * 0.65, now));
}
}
}
case 3 -> { // 3. Шейдерная Гроза (косой дождь + 3D-молнии + гром)
for (int i = 0; i < pCount; i++) {
double px = client.player.getX() + (Math.random() - 0.5) * 22.0;
double py = client.player.getY() + 2.0 + Math.random() * 10.0;
double pz = client.player.getZ() + (Math.random() - 0.5) * 22.0;
client.world.addParticleClient(ParticleTypes.FALLING_WATER, px, py, pz, 0.06, -0.55, 0.04);
}
if (now - lastStormBoltTime > 2600L && Math.random() < 0.08) {
lastStormBoltTime = now;
double lx = client.player.getX() + (Math.random() - 0.5) * 28.0;
double lz = client.player.getZ() + (Math.random() - 0.5) * 28.0;
SunModels3D.stormBolts.add(new SunModels3D.StormBolt3D(lx, client.player.getY(), lz, now, (int) now));
client.player.playSound(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, cfg.soundVolume * 0.45f, 1.15f);
}
}
case 4 -> { // 4. Просто Дождь
for (int i = 0; i < pCount; i++) {
double px = client.player.getX() + (Math.random() - 0.5) * 20.0;
double py = client.player.getY() + 2.0 + Math.random() * 9.0;
double pz = client.player.getZ() + (Math.random() - 0.5) * 20.0;
client.world.addParticleClient(ParticleTypes.FALLING_WATER, px, py, pz, 0.03, -0.48, 0.02);
}
}
case 5 -> { // 5. Солнечные лучи
int sCount = cfg.optimizeVisuals ? 4 : 8;
for (int i = 0; i < sCount; i++) {
double px = client.player.getX() + (Math.random() - 0.5) * 18.0;
double py = client.player.getY() + 0.5 + Math.random() * 6.0;
double pz = client.player.getZ() + (Math.random() - 0.5) * 18.0;
client.world.addParticleClient(ParticleTypes.END_ROD, px, py, pz, (Math.random() - 0.5) * 0.02, 0.02, (Math.random() - 0.5) * 0.02);
}
}
}
}
if (cfg.jumpCircles) {
boolean onGround = client.player.isOnGround();
if (wasOnGround && !onGround && client.player.getVelocity().y > 0.08) {
SunModels3D.jumpRings.add(new SunModels3D.JumpRing(
client.player.getX(), client.player.getY() + 0.04, client.player.getZ(), now, getAccentColor(), cfg.jumpCircleStyle));
}
wasOnGround = onGround;
}
if (cfg.playerTrails && (client.player.getVelocity().horizontalLengthSquared() > 0.0005 || !client.player.isOnGround())) {
SunModels3D.trailNodes.add(new SunModels3D.TrailNode(
client.player.getX(), client.player.getY() + 0.14, client.player.getZ(), now, getAccentColor()));
}
if (currentTarget != null) {
if (!currentTarget.isAlive() || currentTarget.getHealth() <= 0.0f) {
onEntityKilled(client, currentTarget);
currentTarget = null;
} else if (now - lastHitTime > 4500) {
currentTarget = null;
}
}
});
AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
if (world.isClient() && entity instanceof LivingEntity living) {
currentTarget = living;
lastHitTime = System.currentTimeMillis();
lastHitMarkerTime = lastHitTime;
lastDamageDealt = Math.max(1.0f, player.getMainHandStack().isEmpty() ? 1.0f : 6.0f);
playHitSound(MinecraftClient.getInstance());
if (cfg.hitParticles) {
int count = cfg.optimizeParticles ? Math.max(4, cfg.particleCount / 3) : cfg.particleCount;
for (int i = 0; i < count; i++) {
double ox = (Math.random() - 0.5) * 0.9;
double oy = Math.random() * living.getHeight();
double oz = (Math.random() - 0.5) * 0.9;
world.addParticleClient(ParticleTypes.END_ROD,
living.getX() + ox, living.getY() + oy, living.getZ() + oz,
0.0, 0.06, 0.0);
}
}
}
return ActionResult.PASS;
});
HudRenderCallback.EVENT.register((ctx, renderTickCounter) -> {
MinecraftClient client = MinecraftClient.getInstance();
if (client.player == null || client.world == null) return;
int accent = getAccentColor();
SunModels3D.renderCustomSky3D(ctx, client, cfg, accent);
SunModels3D.renderAll3D(ctx, client, cfg, accent);
if (cfg.nameBadge && !client.options.getPerspective().isFirstPerson()) {
renderSelfNameBadge(ctx, client, client.player, accent);
}
if (cfg.customCrosshair && client.options.getPerspective().isFirstPerson()) renderCustomCrosshair(ctx, client, accent);
if (cfg.watermark) renderDynamicIslandWatermark(ctx, client, accent);
if (cfg.keystrokes) renderCsKeystrokes(ctx, client, accent);
if (cfg.aiPetType > 0) renderAiMascotHud(ctx, client, accent);
if (cfg.targetHud) {
LivingEntity target = currentTarget != null ? currentTarget : (client.currentScreen instanceof CsGuiScreen ? client.player : null);
if (target != null) renderRoundedTargetHud(ctx, client, target, accent);
}
});
}
private void renderSelfNameBadge(DrawContext ctx, MinecraftClient client, PlayerEntity p, int accent) {
Camera camera = client.gameRenderer.getCamera();
Vec3d camPos = camera.getCameraPos();
Quaternionf invRot = new Quaternionf(camera.getRotation()).conjugate();
double fov = client.options.getFov().getValue();
float halfW = client.getWindow().getScaledWidth() * 0.5f;
float halfH = client.getWindow().getScaledHeight() * 0.5f;
float projScale = (float) (halfH / Math.tan(Math.toRadians(fov * 0.5)));
double px = MathHelper.lerp(0.5, p.lastRenderX, p.getX());
double py = MathHelper.lerp(0.5, p.lastRenderY, p.getY()) + p.getHeight() + 0.36;
double pz = MathHelper.lerp(0.5, p.lastRenderZ, p.getZ());
Vector3f rel = new Vector3f((float) (px - camPos.x), (float) (py - camPos.y), (float) (pz - camPos.z));
rel.rotate(invRot);
if (rel.z >= -0.1f) return;
int sx = (int) (halfW + (rel.x / -rel.z) * projScale);
int sy = (int) (halfH - (rel.y / -rel.z) * projScale);
String name = p.getName().getString();
int tw = SunFont.getWidth(client, name);
int pillW = tw + 22;
int bx = sx - pillW / 2;
int by = sy - 7;
drawSmoothRect(ctx, bx, by, pillW, 14, 7, 0xCC0D0E14);
SunModels3D.drawPlayerBadge2D(ctx, bx + 3, by + 2, 10, accent);
drawCleanText(ctx, client, name, bx + 16, by + 3, 0xFFFFFFFF, false);
}
private void renderDynamicIslandWatermark(DrawContext ctx, MinecraftClient client, int accent) {
String timeStr = LocalTime.now().format(TIME_FMT);
String brandStr = "SunVisuals";
String fpsStr = client.getCurrentFps() + " fps";
int timeW = SunFont.getWidth(client, timeStr);
int brandW = SunFont.getWidth(client, brandStr) + 14;
int fpsW = SunFont.getWidth(client, fpsStr);
float targetW = timeW + brandW + fpsW + 30;
wmAnimWidth += (targetW - wmAnimWidth) * 0.18f;
int w = (int) wmAnimWidth;
int h = 22;
int x = (client.getWindow().getScaledWidth() - w) / 2;
int y = 9;
drawSmoothRect(ctx, x, y, w, h, 11, 0xE60B0C12);
int curX = x + 10;
drawCleanText(ctx, client, timeStr, curX, y + 7, 0xFFE2E8F0, false);
curX += timeW + 7;
drawSmoothRect(ctx, curX, y + 3, brandW, 16, 8, 0xFF1E202C);
drawCleanText(ctx, client, brandStr, curX + brandW / 2, y + 7, 0xFFFFFFFF, true);
curX += brandW + 7;
drawCleanText(ctx, client, fpsStr, curX, y + 7, 0xFFE2E8F0, false);
}
private void renderCsKeystrokes(DrawContext ctx, MinecraftClient client, int accent) {
int bx = cfg.keysX, by = cfg.keysY, s = 23, g = 3;
drawCsKey(ctx, client, bx + s + g, by, s, s, "W", client.options.forwardKey.isPressed(), accent);
drawCsKey(ctx, client, bx, by + s + g, s, s, "A", client.options.leftKey.isPressed(), accent);
drawCsKey(ctx, client, bx + s + g, by + s + g, s, s, "S", client.options.backKey.isPressed(), accent);
drawCsKey(ctx, client, bx + (s + g) * 2, by + s + g, s, s, "D", client.options.rightKey.isPressed(), accent);
int nextY = by + (s + g) * 2;
if (cfg.keystrokesCps) {
int halfW = (s * 3 + g * 2 - g) / 2;
drawCsKey(ctx, client, bx, nextY, halfW, 18, "LMB " + lmbClicks.size(), client.options.attackKey.isPressed(), accent);
drawCsKey(ctx, client, bx + halfW + g, nextY, halfW, 18, "RMB " + rmbClicks.size(), client.options.useKey.isPressed(), accent);
nextY += 18 + g;
}
drawCsKey(ctx, client, bx, nextY, s * 3 + g * 2, 16, "SPACE", client.options.jumpKey.isPressed(), accent);
}
private void drawCsKey(DrawContext ctx, MinecraftClient client, int x, int y, int w, int h, String text, boolean pressed, int accent) {
int bg = pressed ? SunModels3D.withAlpha(85, accent) : 0xD20E0F16;
drawSmoothRect(ctx, x, y, w, h, Math.min(11, h / 2), bg);
drawCleanText(ctx, client, text, x + w / 2, y + (h - 7) / 2, pressed ? accent : 0xFFCBD5E1, true);
}
private void renderCustomCrosshair(DrawContext ctx, MinecraftClient client, int accent) {
int cx = client.getWindow().getScaledWidth() / 2;
int cy = client.getWindow().getScaledHeight() / 2;
int len = cfg.crosshairSize, gap = cfg.crosshairGap;
ctx.fill(cx - 1, cy - 1, cx + 1, cy + 1, 0xFFFFFFFF);
ctx.fill(cx - gap - len, cy - 1, cx - gap, cy + 1, accent);
ctx.fill(cx + gap, cy - 1, cx + gap + len, cy + 1, accent);
ctx.fill(cx - 1, cy - gap - len, cx + 1, cy - gap, accent);
ctx.fill(cx - 1, cy + gap, cx + 1, cy + gap + len, accent);
if (cfg.hitMarkers && System.currentTimeMillis() - lastHitMarkerTime < 220) {
for (int d = 3; d <= 7; d++) {
ctx.fill(cx - d, cy - d, cx - d + 1, cy - d + 1, 0xFFEF4444);
ctx.fill(cx + d, cy - d, cx + d + 1, cy - d + 1, 0xFFEF4444);
ctx.fill(cx - d, cy + d, cx - d + 1, cy + d + 1, 0xFFEF4444);
ctx.fill(cx + d, cy + d, cx + d + 1, cy + d + 1, 0xFFEF4444);
}
}
if (cfg.damageIndicator && System.currentTimeMillis() - lastHitMarkerTime < 650) {
drawCleanText(ctx, client, String.format("-%.1f", lastDamageDealt), cx + 12, cy - 10, 0xFFFCA5A5, false);
}
}
private void renderRoundedTargetHud(DrawContext ctx, MinecraftClient client, LivingEntity target, int accent) {
int w = 166, h = 46;
drawSmoothRect(ctx, cfg.hudX, cfg.hudY, w, h, 23, 0xEA0C0D14);
drawSmoothRect(ctx, cfg.hudX + 7, cfg.hudY + 7, 32, 32, 16, 0xFF181A26);
String name = target.getName().getString();
String ini = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
drawCleanText(ctx, client, ini, cfg.hudX + 23, cfg.hudY + 19, accent, true);
drawCleanText(ctx, client, client.textRenderer.trimToWidth(name, 102), cfg.hudX + 46, cfg.hudY + 9, 0xFFFFFFFF, false);
float hp = Math.max(0, target.getHealth());
float maxHp = Math.max(1, target.getMaxHealth());
float ratio = Math.min(1.0f, hp / maxHp);
int bx = cfg.hudX + 46, by = cfg.hudY + 24, bw = 106, bh = 13;
drawSmoothRect(ctx, bx, by, bw, bh, 6, 0xFF1E202E);
if (hp > 0) drawSmoothRect(ctx, bx, by, Math.max(12, (int) (bw * ratio)), bh, 6, accent);
drawCleanText(ctx, client, String.format("%.1f HP", hp), bx + bw / 2, by + 3, 0xFFFFFFFF, true);
}
private void renderAiMascotHud(DrawContext ctx, MinecraftClient client, int accent) {
int sw = client.getWindow().getScaledWidth();
int sh = client.getWindow().getScaledHeight();
int bob = (int) (Math.sin(System.currentTimeMillis() / 220.0) * 3);
int px = sw - 52, py = sh - 56 + bob;
int mascotPrimary = switch (cfg.aiPetType) {
case 1 -> 0xFFD97757;
case 2 -> 0xFF4285F4;
case 3 -> 0xFF4D6BFE;
default -> 0xFF10B981;
};
drawSmoothRect(ctx, px, py, 36, 36, 18, 0xEC101119);
switch (cfg.aiPetType) {
case 1 -> {
int cBody = 0xFFD97757;
ctx.fill(px + 9, py + 9, px + 27, py + 21, cBody);
ctx.fill(px + 6, py + 13, px + 9, py + 17, cBody);
ctx.fill(px + 27, py + 13, px + 30, py + 17, cBody);
ctx.fill(px + 13, py + 12, px + 15, py + 16, 0xFF0A0A0E);
ctx.fill(px + 21, py + 12, px + 23, py + 16, 0xFF0A0A0E);
ctx.fill(px + 10, py + 21, px + 12, py + 26, cBody);
ctx.fill(px + 14, py + 21, px + 16, py + 26, cBody);
ctx.fill(px + 20, py + 21, px + 22, py + 26, cBody);
ctx.fill(px + 24, py + 21, px + 26, py + 26, cBody);
}
case 2 -> {
int cx = px + 18, cy = py + 18;
for (int r = 0; r < 11; r++) {
int span = Math.max(1, (11 - r) / 3);
ctx.fill(cx - span, cy - r, cx + span, cy - r + 1, 0xFFD96570);
ctx.fill(cx - span, cy + r, cx + span, cy + r + 1, 0xFF34A853);
ctx.fill(cx - r, cy - span, cx - r + 1, cy + span, 0xFFFBBC05);
ctx.fill(cx + r, cy - span, cx + r + 1, cy + span, 0xFF4285F4);
}
ctx.fill(cx - 3, cy - 3, cx + 3, cy + 3, 0xFFFFFFFF);
}
case 3 -> {
int wCol = 0xFF4D6BFE;
drawSmoothRect(ctx, px + 8, py + 13, 18, 12, 6, wCol);
ctx.fill(px + 14, py + 9, px + 19, py + 13, wCol);
ctx.fill(px + 24, py + 10, px + 29, py + 16, wCol);
ctx.fill(px + 26, py + 7, px + 30, py + 11, wCol);
drawSmoothRect(ctx, px + 16, py + 16, 5, 4, 2, 0xFFFFFFFF);
ctx.fill(px + 17, py + 17, px + 19, py + 19, 0xFF0A0A0E);
}
default -> {
drawSmoothRect(ctx, px + 9, py + 9, 18, 18, 9, 0xFF10B981);
drawSmoothRect(ctx, px + 13, py + 13, 10, 10, 5, 0xFF101119);
ctx.fill(px + 17, py + 9, px + 19, py + 27, 0xFF10B981);
ctx.fill(px + 9, py + 17, px + 27, py + 19, 0xFF10B981);
}
}
drawCleanText(ctx, client, AI_PET_NAMES[cfg.aiPetType], px + 18, py + 38, mascotPrimary, true);
if (!aiPetMessage.isEmpty() && System.currentTimeMillis() - aiPetMsgTime < 4500) {
int msgW = SunFont.getWidth(client, aiPetMessage) + 20;
int bx = px - msgW - 8, by = py + 7;
drawSmoothRect(ctx, bx, by, msgW, 20, 10, 0xEA101119);
drawCleanText(ctx, client, aiPetMessage, bx + 10, by + 6, 0xFFFFFFFF, false);
}
}
private static void onEntityKilled(MinecraftClient client, LivingEntity dead) {
if (cfg.killEffectType > 0 && client.player != null) {
int keCol = SunModels3D.resolvePartColor(cfg.killEffectColorMode, cfg.killEffectCustomColor, getAccentColor(), 0.0f);
SunModels3D.killAnims.add(new SunModels3D.KillAnim(
dead.getX(), dead.getY(), dead.getZ(),
client.player.getX(), client.player.getY(), client.player.getZ(),
dead.getHeight(), dead.getWidth(), dead.getYaw(), dead,
cfg.killEffectType, System.currentTimeMillis(), keCol));
if (cfg.killEffectSounds) {
playEffectSpecificSound(client, cfg.killEffectType);
}
} else {
playKillSound(client);
}
if (cfg.aiPetType > 0) {
String targetName = dead.getName().getString();
String[] pool = switch (cfg.aiPetType) {
case 1 -> CLAUDE_PHRASES;
case 2 -> GEMINI_PHRASES;
case 3 -> DEEPSEEK_PHRASES;
default -> GPT_PHRASES;
};
aiPetMessage = String.format(pool[phraseRand.nextInt(pool.length)], targetName);
aiPetMsgTime = System.currentTimeMillis();
}
if (dead instanceof PlayerEntity) {
if (cfg.killSayEnabled) {
String phrase = (cfg.killSayCustom != null && !cfg.killSayCustom.isBlank())
? cfg.killSayCustom.trim()
: KILL_PHRASE_PRESETS[cfg.killSayPreset % KILL_PHRASE_PRESETS.length];
sendChatSafe(client, phrase);
} else if (cfg.autoGgEnabled) {
sendChatSafe(client, (cfg.autoGgText == null || cfg.autoGgText.isBlank()) ? "GG" : cfg.autoGgText.trim());
}
}
}
public static void playEffectSpecificSound(MinecraftClient client, int effectType) {
if (client == null || client.player == null) return;
float v = cfg.soundVolume;
switch (effectType) {
case 1 -> client.player.playSound(SoundEvents.ITEM_TRIDENT_THUNDER.value(), v * 0.85f, 1.35f);
case 2 -> client.player.playSound(SoundEvents.BLOCK_END_PORTAL_SPAWN, v * 0.55f, 1.5f);
case 3 -> client.player.playSound(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, v * 0.85f, 1.25f);
case 4 -> client.player.playSound(SoundEvents.ENTITY_GENERIC_EXPLODE.value(), v * 0.8f, 1.1f);
case 5 -> client.player.playSound(SoundEvents.BLOCK_BEACON_ACTIVATE, v * 0.9f, 1.4f);
case 6 -> client.player.playSound(SoundEvents.BLOCK_GLASS_BREAK, v * 0.9f, 1.3f);
case 7 -> client.player.playSound(SoundEvents.BLOCK_BEACON_POWER_SELECT, v * 0.95f, 1.6f);
case 8 -> client.player.playSound(SoundEvents.ENTITY_ENDER_DRAGON_FLAP, v * 0.9f, 1.4f);
case 9 -> client.player.playSound(SoundEvents.ENTITY_DRAGON_FIREBALL_EXPLODE, v * 0.85f, 0.95f);
case 10 -> client.player.playSound(SoundEvents.BLOCK_CHAIN_PLACE, v * 0.95f, 0.85f);
case 11 -> client.player.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, v * 0.95f, 1.35f);
case 12 -> client.player.playSound(SoundEvents.ENTITY_ENDERMAN_TELEPORT, v * 0.9f, 0.8f);
case 13 -> client.player.playSound(SoundEvents.BLOCK_ANVIL_LAND, v * 0.75f, 0.75f);
case 14 -> client.player.playSound(SoundEvents.ENTITY_ILLUSIONER_CAST_SPELL, v * 0.9f, 1.45f);
case 15 -> client.player.playSound(SoundEvents.ENTITY_WITHER_BREAK_BLOCK, v * 0.9f, 1.15f);
default -> playKillSound(client);
}
}
private static void sendChatSafe(MinecraftClient client, String msg) {
if (client == null || client.player == null || client.getNetworkHandler() == null) return;
if (System.currentTimeMillis() - lastAutoGgTime < 2200) return;
lastAutoGgTime = System.currentTimeMillis();
client.getNetworkHandler().sendChatMessage(msg);
}
private static void playCustomWav(String fileName) {
File f = new File(SOUNDS_DIR, fileName);
if (!f.exists()) return;
new Thread(() -> {
try (AudioInputStream ais = AudioSystem.getAudioInputStream(f)) {
Clip clip = AudioSystem.getClip();
clip.open(ais);
clip.start();
} catch (Exception ignored) {}
}, "SunVisuals-WavPlayer").start();
}
private static void playHitSound(MinecraftClient client) {
if (client.player == null || cfg.hitSoundType == 0) return;
if (cfg.hitSoundType == 5) { playCustomWav("hit.wav"); return; }
float v = cfg.soundVolume;
switch (cfg.hitSoundType) {
case 1 -> client.player.playSound(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), v, 1.45f);
case 2 -> client.player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, v, 1.25f);
case 3 -> client.player.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, v, 1.5f);
case 4 -> client.player.playSound(SoundEvents.ENTITY_ITEM_PICKUP, v, 1.6f);
}
}
private static void playKillSound(MinecraftClient client) {
if (client.player == null) return;
if (cfg.killSoundType == 5) { playCustomWav("kill.wav"); return; }
float v = cfg.soundVolume;
switch (cfg.killSoundType) {
case 1 -> client.player.playSound(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, v * 0.65f, 1.3f);
case 2 -> client.player.playSound(SoundEvents.ENTITY_PLAYER_LEVELUP, v, 1.15f);
case 3 -> client.player.playSound(SoundEvents.BLOCK_ANVIL_LAND, v * 0.7f, 1.4f);
case 4 -> client.player.playSound(SoundEvents.ENTITY_ENDER_DRAGON_GROWL, v * 0.6f, 1.35f);
}
}
public static int getAccentColor() {
if (cfg.themeMode == 2) return Color.HSBtoRGB((System.currentTimeMillis() % 4000L) / 4000.0f, 0.78f, 1.0f) | 0xFF000000;
if (cfg.themeMode == 1) return Color.HSBtoRGB(cfg.customHue, 0.80f, 1.0f) | 0xFF000000;
return switch (cfg.presetIndex) {
case 1 -> 0xFFF43F5E;
case 2 -> 0xFFA855F7;
case 3 -> 0xFF06B6D4;
case 4 -> 0xFF10B981;
case 5 -> 0xFFF8FAFC;
default -> 0xFFF59E0B;
};
}
public static void drawCleanText(DrawContext ctx, MinecraftClient client, String text, int x, int y, int color, boolean centered) {
SunFont.draw(ctx, client, text, x, y, color, centered);
}
public static void drawSmoothRect(DrawContext ctx, int x, int y, int w, int h, int radius, int color) {
if (w <= 0 || h <= 0) return;
radius = Math.min(radius, Math.min(w, h) / 2);
if (radius <= 0) { ctx.fill(x, y, x + w, y + h, color); return; }
int baseA = (color >>> 24) & 0xFF;
int rgb = color & 0x00FFFFFF;
ctx.fill(x + radius, y, x + w - radius, y + h, color);
ctx.fill(x, y + radius, x + radius, y + h - radius, color);
ctx.fill(x + w - radius, y + radius, x + w, y + h - radius, color);
for (int dy = 0; dy < radius; dy++) {
double ry = radius - dy - 0.5;
double exactX = radius - Math.sqrt(Math.max(0.0, radius * radius - ry * ry));
int ix = (int) Math.floor(exactX);
float frac = (float) (1.0 - (exactX - ix));
int edgeAlpha = (int) (baseA * frac);
int edgeCol = (edgeAlpha << 24) | rgb;
if (ix + 1 < radius) {
ctx.fill(x + ix + 1, y + dy, x + radius, y + dy + 1, color);
ctx.fill(x + w - radius, y + dy, x + w - ix - 1, y + dy + 1, color);
ctx.fill(x + ix + 1, y + h - dy - 1, x + radius, y + h - dy, color);
ctx.fill(x + w - radius, y + h - dy - 1, x + w - ix - 1, y + h - dy, color);
}
if (edgeAlpha > 2) {
ctx.fill(x + ix, y + dy, x + ix + 1, y + dy + 1, edgeCol);
ctx.fill(x + w - ix - 1, y + dy, x + w - ix, y + dy + 1, edgeCol);
ctx.fill(x + ix, y + h - dy - 1, x + ix + 1, y + h - dy, edgeCol);
ctx.fill(x + w - ix - 1, y + h - dy - 1, x + w - ix, y + h - dy, edgeCol);
}
}
}
public static void saveConfig(File file) {
try (FileWriter writer = new FileWriter(file)) { GSON.toJson(cfg, writer); } catch (Exception ignored) {}
}
public static void loadConfig(File file) {
if (!file.exists()) return;
try (FileReader reader = new FileReader(file)) {
ModConfig loaded = GSON.fromJson(reader, ModConfig.class);
if (loaded != null) cfg = loaded;
} catch (Exception ignored) {}
}
  public static class ModernTitleScreen extends Screen {
        private final Random rand = new Random();
        private float[] pX, pY, pVX, pVY;

        public ModernTitleScreen() {
            super(Text.literal("SunVisuals"));
        }

        @Override
        public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
            int w = this.width;
            int h = this.height;
            int accent = getAccentColor();

            renderAnimatedBackground(ctx, w, h, accent);

            long elapsed = System.currentTimeMillis() - bootTime;
            int cx = w / 2;
            int cy = h / 2;

            if (elapsed < 4000) {
                float fadeIn = Math.min(1.0f, elapsed / 450.0f);
                float fadeOut = elapsed > 3350 ? (1.0f - (elapsed - 3350) / 650.0f) : 1.0f;
                float alphaMul = Math.max(0.0f, Math.min(fadeIn, fadeOut));
                int textA = (int) (alphaMul * 255);

                int titleY = cy - 16 + (int) ((1.0f - fadeIn) * 10);
                drawCleanText(ctx, this.client, "Здравствуйте, юзер!", cx, titleY, SunModels3D.withAlpha(textA, 0xFFFFFFFF), true);

                int barW = 200, barH = 6;
                int bx = cx - barW / 2, by = cy + 12;
                drawSmoothRect(ctx, bx, by, barW, barH, 3, SunModels3D.withAlpha(textA, 0x1A1B26));
                float prog = Math.min(1.0f, elapsed / 3350.0f);
                int fillW = Math.max(8, (int) (barW * prog));
                drawSmoothRect(ctx, bx, by, fillW, barH, 3, SunModels3D.withAlpha(textA, accent));
                return;
            }

            int topY = cy - 98;
            SunModels3D.drawPlayerBadge2D(ctx, cx - 20, topY - 44, 40, accent);
            drawCleanText(ctx, this.client, "SUN VISUALS", cx, topY + 4, 0xFFFFFFFF, true);

            int btnW = 192, btnH = 25;
            int btnX = cx - btnW / 2, btnY = topY + 24;

            drawCsMenuBtn(ctx, btnX, btnY, btnW, btnH, "Одиночная игра", mouseX, mouseY, accent);
            drawCsMenuBtn(ctx, btnX, btnY + 30, btnW, btnH, "Сетевая игра", mouseX, mouseY, accent);
            drawCsMenuBtn(ctx, btnX, btnY + 60, btnW, btnH, "Настройки", mouseX, mouseY, accent);
            drawCsMenuBtn(ctx, btnX, btnY + 90, btnW, btnH, "Выйти из игры", mouseX, mouseY, accent);

            drawCsMenuBtn(ctx, 14, h - 34, 186, 22, "Фон: " + BG_NAMES[cfg.bgIndex], mouseX, mouseY, accent);
            drawCsMenuBtn(ctx, w - 200, h - 34, 186, 22, "Тема: " + (cfg.themeMode == 2 ? "Rainbow" : (cfg.themeMode == 1 ? "Custom" : PRESET_NAMES[cfg.presetIndex])), mouseX, mouseY, accent);
        }

        private void drawCsMenuBtn(DrawContext ctx, int x, int y, int w, int h, String text, int mx, int my, int accent) {
            boolean hovered = mx >= x && mx <= x + w && my >= y && my <= y + h;
            drawSmoothRect(ctx, x, y, w, h, h / 2, hovered ? 0xEA1C1D2A : 0xC80E0F16);
            drawCleanText(ctx, this.client, text, x + w / 2, y + (h - 7) / 2, hovered ? accent : 0xFFE2E8F0, true);
        }

        private void renderAnimatedBackground(DrawContext ctx, int w, int h, int accent) {
            ctx.fill(0, 0, w, h, 0xFF07080C);
            long t = System.currentTimeMillis();

            switch (cfg.bgIndex) {
                case 0 -> {
                    int count = 34;
                    if (pX == null || pX.length != count) {
                        pX = new float[count]; pY = new float[count];
                        pVX = new float[count]; pVY = new float[count];
                        for (int i = 0; i < count; i++) {
                            pX[i] = rand.nextFloat() * Math.max(1, w);
                            pY[i] = rand.nextFloat() * Math.max(1, h);
                            pVX[i] = (rand.nextFloat() - 0.5f) * 0.95f;
                            pVY[i] = (rand.nextFloat() - 0.5f) * 0.95f;
                        }
                    }
                    for (int i = 0; i < count; i++) {
                        pX[i] += pVX[i]; pY[i] += pVY[i];
                        if (pX[i] < 0 || pX[i] > w) pVX[i] = -pVX[i];
                        if (pY[i] < 0 || pY[i] > h) pVY[i] = -pVY[i];
                        int x1 = (int) pX[i], y1 = (int) pY[i];
                        ctx.fill(x1 - 1, y1 - 1, x1 + 1, y1 + 1, SunModels3D.withAlpha(155, accent));
                        for (int j = i + 1; j < count; j++) {
                            float dx = pX[i] - pX[j], dy = pY[i] - pY[j];
                            if (dx * dx + dy * dy < 4500) {
                                int steps = Math.max(Math.abs((int) pX[j] - x1), Math.abs((int) pY[j] - y1)) / 5;
                                for (int s = 0; s <= steps; s++) {
                                    int lx = x1 + ((int) pX[j] - x1) * s / Math.max(1, steps);
                                    int ly = y1 + ((int) pY[j] - y1) * s / Math.max(1, steps);
                                    ctx.fill(lx, ly, lx + 1, ly + 1, SunModels3D.withAlpha(45, accent));
                                }
                            }
                        }
                    }
                }
                case 1 -> {
                    for (int y = 0; y < h; y += 4) {
                        int alpha = (int) (((float) y / Math.max(1, h)) * 75);
                        ctx.fill(0, y, w, y + 4, SunModels3D.withAlpha(alpha, accent));
                    }
                }
                case 2 -> {
                    for (int x = 0; x < w; x += 6) {
                        int yBase = (int) (h * 0.55 + Math.sin(x * 0.012 + t * 0.002) * 35);
                        ctx.fill(x, yBase, x + 6, h, SunModels3D.withAlpha(34, accent));
                    }
                }
                case 3 -> {
                    int cx = w / 2, cy = h / 2;
                    for (int i = 0; i < 65; i++) {
                        double angle = i * 2.39996;
                        double progress = ((t * 0.04 + i * 19) % 260) / 260.0;
                        int sx = cx + (int) (Math.cos(angle) * progress * cx * 1.2);
                        int sy = cy + (int) (Math.sin(angle) * progress * cy * 1.2);
                        ctx.fill(sx, sy, sx + 2, sy + 2, (i % 4 == 0) ? accent : 0xAAFFFFFF);
                    }
                }
                default -> {
                    int gridColor = SunModels3D.withAlpha(34, accent);
                    int offset = (int) ((t / 35) % 28);
                    for (int x = offset; x < w; x += 28) ctx.fill(x, 0, x + 1, h, gridColor);
                    for (int y = offset; y < h; y += 28) ctx.fill(0, y, w, y + 1, gridColor);
                }
            }
        }

        @Override
        public boolean mouseClicked(Click click, boolean doubled) {
            if (click.button() != 0) return super.mouseClicked(click, doubled);
            if (System.currentTimeMillis() - bootTime < 3500) return true;
            double mx = click.x(), my = click.y();
            int w = this.width, h = this.height;
            int btnW = 192, btnH = 25, btnX = w / 2 - btnW / 2, btnY = h / 2 - 98 + 24;

            if (inBox(mx, my, btnX, btnY, btnW, btnH)) { this.client.setScreen(new SelectWorldScreen(this)); return true; }
            if (inBox(mx, my, btnX, btnY + 30, btnW, btnH)) { this.client.setScreen(new MultiplayerScreen(this)); return true; }
            if (inBox(mx, my, btnX, btnY + 60, btnW, btnH)) { this.client.setScreen(new OptionsScreen(this, this.client.options)); return true; }
            if (inBox(mx, my, btnX, btnY + 90, btnW, btnH)) { this.client.scheduleStop(); return true; }
            if (inBox(mx, my, 14, h - 34, 186, 22)) { cfg.bgIndex = (cfg.bgIndex + 1) % BG_NAMES.length; saveConfig(MAIN_CONFIG_FILE); return true; }
            if (inBox(mx, my, w - 200, h - 34, 186, 22)) {
                if (cfg.themeMode == 0) {
                    cfg.presetIndex++;
                    if (cfg.presetIndex >= PRESET_NAMES.length) { cfg.presetIndex = 0; cfg.themeMode = 2; }
                } else { cfg.themeMode = 0; }
                saveConfig(MAIN_CONFIG_FILE);
                return true;
            }
            return super.mouseClicked(click, doubled);
        }

        private boolean inBox(double mx, double my, int x, int y, int w, int h) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    public static class CsGuiScreen extends Screen {
        private int activeTab = 0;
        private static final String[] TABS = {
                "Visuals", "Atmosphere", "Misc", "Cosmetics", "Kill Effects", "Phrases", "Themes", "Configs"
        };
        private static final String[] TAB_GROUPS = {
                "ОСНОВНОЕ", "ОСНОВНОЕ", "ОСНОВНОЕ", "ПЕРСОНАЖ", "ПЕРСОНАЖ", "ПЕРСОНАЖ", "СИСТЕМА", "СИСТЕМА"
        };

        private String searchQuery = "";
        private boolean typingSearch = false;

        private boolean editingAutoGg = false;
        private boolean editingKillSay = false;
        private String newConfigName = "main";
        private boolean editingConfigName = false;

        private boolean draggingHud = false;
        private boolean draggingKeys = false;
        private int dragOffsetX = 0, dragOffsetY = 0;

        public CsGuiScreen() {
            super(Text.literal("SunVisuals CS-GUI"));
        }

        @Override
        public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
            int accent = getAccentColor();

            int w = 590;
            int h = 390;
            int x = (this.width - w) / 2;
            int y = (this.height - h) / 2;

            drawSmoothRect(ctx, x, y, w, h, 22, 0xF5101117);

            int sideW = 136;
            drawSmoothRect(ctx, x + 8, y + 8, sideW, h - 16, 17, 0xFF15161F);

            SunModels3D.drawPlayerBadge2D(ctx, x + 16, y + 16, 18, accent);
            drawCleanText(ctx, this.client, "SunVisuals", x + 40, y + 21, 0xFFFFFFFF, false);

int searchY = y + 40;
drawSmoothRect(ctx, x + 14, searchY, sideW - 12, 19, 9, typingSearch ? 0xFF232533 : 0xFF1B1D28);
String sText = searchQuery.isEmpty() ? (typingSearch ? "|" : "Поиск...") : (searchQuery + (typingSearch ? "|" : ""));
drawCleanText(ctx, this.client, sText, x + 22, searchY + 6, searchQuery.isEmpty() ? 0xFF64748B : 0xFFFFFFFF, false);
int curY = y + 64;
String lastGroup = "";
for (int i = 0; i < TABS.length; i++) {
if (!TAB_GROUPS[i].equals(lastGroup)) {
lastGroup = TAB_GROUPS[i];
drawCleanText(ctx, this.client, lastGroup, x + 16, curY, 0xFF475569, false);
curY += 11;
}
boolean selected = (activeTab == i);
boolean hovered = inBox(mouseX, mouseY, x + 13, curY, sideW - 10, 19);
if (selected || hovered) {
drawSmoothRect(ctx, x + 13, curY, sideW - 10, 19, 9, selected ? 0xFF222434 : 0xFF1A1B26);
}
if (selected) drawSmoothRect(ctx, x + 14, curY + 4, 2, 11, 1, accent);
drawCleanText(ctx, this.client, TABS[i], x + 22, curY + 6, selected ? accent : 0xFFCBD5E1, false);
curY += 21;
}
int profY = y + h - 38;
drawSmoothRect(ctx, x + 13, profY, sideW - 10, 26, 13, 0xFF1A1B26);
SunModels3D.drawPlayerBadge2D(ctx, x + 18, profY + 4, 18, accent);
String pName = (this.client != null && this.client.player != null) ? this.client.player.getName().getString() : "User";
drawCleanText(ctx, this.client, this.textRenderer.trimToWidth(pName, 72), x + 40, profY + 5, 0xFFFFFFFF, false);
drawCleanText(ctx, this.client, "Cfg: " + activeProfileName, x + 40, profY + 15, accent, false);
int contentX = x + sideW + 16;
int contentY = y + 16;
int contentW = w - sideW - 24;
drawCleanText(ctx, this.client, "Главная  >  " + TABS[activeTab], contentX, contentY + 2, 0xFFCBD5E1, false);
int pillW = 58;
int pillX = contentX + contentW - pillW;
drawSmoothRect(ctx, pillX, contentY - 2, pillW, 18, 9, 0xFF1D1E29);
drawSmoothRect(ctx, pillX + 4, contentY + 2, 10, 10, 5, 0xFFF59E0B);
drawSmoothRect(ctx, pillX + 17, contentY + 2, 10, 10, 5, 0xFFF43F5E);
drawSmoothRect(ctx, pillX + 30, contentY + 2, 10, 10, 5, 0xFFA855F7);
drawSmoothRect(ctx, pillX + 43, contentY + 2, 10, 10, 5, Color.HSBtoRGB((System.currentTimeMillis() % 3000L) / 3000f, 0.8f, 1f) | 0xFF000000);
int areaY = contentY + 24;
int areaH = h - 48;
switch (activeTab) {
case 0 -> renderVisualsColumns(ctx, contentX, areaY, contentW, areaH, mouseX, mouseY, accent);
case 1 -> renderAtmosphereColumns(ctx, contentX, areaY, contentW, areaH, mouseX, mouseY, accent);
case 2 -> renderMiscColumns(ctx, contentX, areaY, contentW, areaH, mouseX, mouseY, accent);
case 3 -> renderSingleCosmeticsModule(ctx, contentX, areaY, contentW, areaH, mouseX, mouseY, accent);
case 4 -> renderSingleKillEffectsModule(ctx, contentX, areaY, contentW, areaH, mouseX, mouseY, accent);
case 5 -> renderPhrasesModule(ctx, contentX, areaY, contentW, areaH, mouseX, mouseY, accent);
case 6 -> renderThemesColumns(ctx, contentX, areaY, contentW, areaH, mouseX, mouseY, accent);
case 7 -> renderConfigsColumns(ctx, contentX, areaY, contentW, areaH, mouseX, mouseY, accent);
}
super.render(ctx, mouseX, mouseY, delta);
}
private void renderVisualsColumns(DrawContext ctx, int x, int y, int w, int h, int mx, int my, int accent) {
int gap = 10;
int colW = (w - gap) / 2;
drawSmoothRect(ctx, x, y, colW, h, 15, 0xFF14151E);
drawSmoothRect(ctx, x + colW + gap, y, colW, h, 15, 0xFF14151E);
drawCleanText(ctx, this.client, "DYNAMIC ISLAND И HUD", x + 10, y + 9, accent, false);
drawCleanText(ctx, this.client, "3D ВИЗУАЛЫ (ШЕЙДЕР)", x + colW + gap + 10, y + 9, accent, false);
String[] leftNames = {"Dynamic Island (Пилюля)", "Target HUD (Круглый)", "Keystrokes + CPS", "Custom Crosshair", "Hit Markers"};
boolean[] leftVals = {cfg.watermark, cfg.targetHud, cfg.keystrokes, cfg.customCrosshair, cfg.hitMarkers};
String[] rightNames = {"NameTag Badge (Свой)", "3D Jump Circles", "Neon Trails", "3D China Hat", "Orbit Aura Rings"};
boolean[] rightVals = {cfg.nameBadge, cfg.jumpCircles, cfg.playerTrails, cfg.chinaHat, cfg.auraRings};
for (int i = 0; i < 5; i++) {
int ry = y + 26 + i * 25;
drawGridModuleCard(ctx, x + 8, ry, colW - 16, leftNames[i], leftVals[i], mx, my, accent);
drawGridModuleCard(ctx, x + colW + gap + 8, ry, colW - 16, rightNames[i], rightVals[i], mx, my, accent);
}
int botY = y + 156;
drawSubSlider(ctx, x + 8, botY, colW - 16, "Размер прицела", cfg.crosshairSize + " px", (cfg.crosshairSize - 2) / 10.0f, accent);
drawCycleRow(ctx, x + colW + gap + 8, botY, colW - 16, "Target ESP", SunModels3D.TARGET_ESP_NAMES[cfg.targetEspStyle], mx, my, accent);
drawCycleRow(ctx, x + 8, botY + 26, colW - 16, "Счётчик CPS", cfg.keystrokesCps ? "Вкл" : "Выкл", mx, my, accent);
drawCycleRow(ctx, x + colW + gap + 8, botY + 26, colW - 16, "China Hat", SunModels3D.CHINA_HAT_NAMES[cfg.chinaHatStyle], mx, my, accent);
drawSubSlider(ctx, x + 8, botY + 52, colW - 16, "Длина шлейфа", String.format("%.1f с", cfg.trailLength), (cfg.trailLength - 0.3f) / 1.5f, accent);
drawCycleRow(ctx, x + colW + gap + 8, botY + 52, colW - 16, "Jump Circles", SunModels3D.JUMP_CIRCLE_NAMES[cfg.jumpCircleStyle], mx, my, accent);
drawSubSlider(ctx, x + colW + gap + 8, botY + 78, colW - 16, "Радиус Jump Circles", String.format("%.1f м", cfg.jumpCircleRadius), (cfg.jumpCircleRadius - 0.8f) / 1.8f, accent);
}
private void renderAtmosphereColumns(DrawContext ctx, int x, int y, int w, int h, int mx, int my, int accent) {
int gap = 10;
int colW = (w - gap) / 2;
drawSmoothRect(ctx, x, y, colW, h, 15, 0xFF14151E);
drawSmoothRect(ctx, x + colW + gap, y, colW, h, 15, 0xFF14151E);
drawCleanText(ctx, this.client, "ВЫБОР 3D НЕБА (6 ВИДОВ)", x + 10, y + 9, accent, false);
drawCleanText(ctx, this.client, "ПОГОДА, ТУМАН И СНЕГ", x + colW + gap + 10, y + 9, accent, false);
drawGridModuleCard(ctx, x + 8, y + 25, colW - 16, "Atmosphere 3D Engine", cfg.atmosphereEnabled, mx, my, accent);
int btnW = (colW - 22) / 2;
for (int i = 1; i <= 6; i++) {
int colIdx = (i - 1) % 2;
int rowIdx = (i - 1) / 2;
int bx = x + 8 + colIdx * (btnW + 6);
int by = y + 53 + rowIdx * 25;
boolean active = (cfg.customSkyMode == i);
boolean hov = inBox(mx, my, bx, by, btnW, 21);
drawSmoothRect(ctx, bx, by, btnW, 21, 10, active ? accent : (hov ? 0xFF222434 : 0xFF191B26));
drawCleanText(ctx, this.client, this.textRenderer.trimToWidth(SunModels3D.CUSTOM_SKY_NAMES[i], btnW - 8),
bx + btnW / 2, by + 6, active ? 0xFF000000 : 0xFFE2E8F0, true);
}
drawGridModuleCard(ctx, x + 8, y + 132, colW - 16, "Отключить кастомное небо", cfg.customSkyMode == 0, mx, my, accent);
drawCycleRow(ctx, x + 8, y + 160, colW - 16, "Время суток", TIME_NAMES[cfg.timePreset], mx, my, accent);
int rx = x + colW + gap + 8;
int rw = colW - 16;
drawCycleRow(ctx, rx, y + 25, rw, "Погода", ATMO_WEATHER_NAMES[cfg.atmosphereWeatherMode], mx, my, accent);
drawGridModuleCard(ctx, rx, y + 52, rw, "Снег на блоках (Шейдер)", cfg.snowOnBlocks, mx, my, accent);
drawGridModuleCard(ctx, rx, y + 79, rw, "Реальный 3D-Туман", cfg.fogEnabled, mx, my, accent);
drawCycleRow(ctx, rx, y + 106, rw, "Цвет тумана", cfg.fogColorMode == 0 ? "Цвет темы (Визуалов)" : "Свой цвет", mx, my, accent);
drawSubSlider(ctx, rx, y + 132, rw, "Плотность тумана", (int) (cfg.fogAlpha * 100) + "%", cfg.fogAlpha, accent);
drawGridModuleCard(ctx, rx, y + 160, rw, "Fullbright (Светло)", cfg.fullbright, mx, my, accent);
}
private void renderMiscColumns(DrawContext ctx, int x, int y, int w, int h, int mx, int my, int accent) {
int gap = 10;
int colW = (w - gap) / 2;
drawSmoothRect(ctx, x, y, colW, h, 15, 0xFF14151E);
drawSmoothRect(ctx, x + colW + gap, y, colW, h, 15, 0xFF14151E);
drawCleanText(ctx, this.client, "ИГРОВЫЕ УТИЛИТЫ", x + 10, y + 9, accent, false);
drawCleanText(ctx, this.client, "ЗВУКИ И ОПТИМИЗАЦИЯ", x + colW + gap + 10, y + 9, accent, false);
String[] leftNames = {"AutoSprint", "AutoGG После Игры", "Damage Indicator", "Hit Particles", "Entity ESP"};
boolean[] leftVals = {cfg.autoSprint, cfg.autoGgEnabled, cfg.damageIndicator, cfg.hitParticles, cfg.entityEsp};
String[] rightNames = {"Оптимизация 3D (FPS+)", "Оптимизация частиц", "Low Fire", "No HurtCam", "Кастом Загрузка"};
boolean[] rightVals = {cfg.optimizeVisuals, cfg.optimizeParticles, cfg.lowFire, cfg.noHurtCam, cfg.customMenu};
for (int i = 0; i < 5; i++) {
int ry = y + 26 + i * 26;
drawGridModuleCard(ctx, x + 8, ry, colW - 16, leftNames[i], leftVals[i], mx, my, accent);
drawGridModuleCard(ctx, x + colW + gap + 8, ry, colW - 16, rightNames[i], rightVals[i], mx, my, accent);
}
int botY = y + 162;
drawCycleRow(ctx, x + 8, botY, colW - 16, "AI-Маскот", AI_PET_NAMES[cfg.aiPetType], mx, my, accent);
drawCycleRow(ctx, x + colW + gap + 8, botY, colW - 16, "Hit Sound", HIT_SOUNDS[cfg.hitSoundType], mx, my, accent);
drawCycleRow(ctx, x + 8, botY + 26, colW - 16, "Текст AutoGG", cfg.autoGgText + (editingAutoGg ? "|" : ""), mx, my, accent);
drawCycleRow(ctx, x + colW + gap + 8, botY + 26, colW - 16, "Kill Sound", KILL_SOUNDS[cfg.killSoundType], mx, my, accent);
drawSubSlider(ctx, x + 8, botY + 52, colW - 16, "Количество искр удара", String.valueOf(cfg.particleCount), (cfg.particleCount - 4) / 28.0f, accent);
drawSubSlider(ctx, x + colW + gap + 8, botY + 52, colW - 16, "Громкость звуков", (int) (cfg.soundVolume * 100) + "%", cfg.soundVolume, accent);
}
private void renderSingleCosmeticsModule(DrawContext ctx, int x, int y, int w, int h, int mx, int my, int accent) {
drawSmoothRect(ctx, x, y, w, h, 15, 0xFF14151E);
drawGridModuleCard(ctx, x + 10, y + 10, w - 20, "3D Cosmetics Studio (Единый модуль на игрока)", cfg.cosmeticsEnabled, mx, my, accent);
int ry = y + 40;
drawCycleRow(ctx, x + 12, ry, w - 24, "1. Модель Крыльев (15 шт)", SunModels3D.WING_NAMES[cfg.wingType], mx, my, accent);
drawTextureAndColorBar(ctx, x + 16, ry + 23, w - 32, cfg.wingTexture, cfg.wingColorMode, cfg.wingCustomColor, accent);
ry += 48;
drawCycleRow(ctx, x + 12, ry, w - 24, "2. Модель Шляпы (15 шт)", SunModels3D.HAT_NAMES[cfg.hatType], mx, my, accent);
drawTextureAndColorBar(ctx, x + 16, ry + 23, w - 32, cfg.hatTexture, cfg.hatColorMode, cfg.hatCustomColor, accent);
ry += 48;
drawCycleRow(ctx, x + 12, ry, w - 24, "3. Модель Плаща (15 шт)", SunModels3D.CAPE_NAMES[cfg.capeType], mx, my, accent);
drawTextureAndColorBar(ctx, x + 16, ry + 23, w - 32, cfg.capeTexture, cfg.capeColorMode, cfg.capeCustomColor, accent);
ry += 48;
drawCycleRow(ctx, x + 12, ry, w - 24, "4. Питомец на плечо (8 шт)", SunModels3D.PET_NAMES[cfg.petType], mx, my, accent);
drawTextureAndColorBar(ctx, x + 16, ry + 23, w - 32, cfg.petTexture, cfg.petColorMode, cfg.petCustomColor, accent);
drawSubSlider(ctx, x + 12, ry + 50, w - 24, "Общий размер 3D-моделей", String.format("%.1fx", cfg.cosmeticScale), (cfg.cosmeticScale - 0.6f) / 0.8f, accent);
}
private void renderSingleKillEffectsModule(DrawContext ctx, int x, int y, int w, int h, int mx, int my, int accent) {
drawSmoothRect(ctx, x, y, w, h, 15, 0xFF14151E);
drawGridModuleCard(ctx, x + 10, y + 10, w - 20, "Shader 3D Kill Effects (Реальная 3D-модель + Звуки)", cfg.killEffectType > 0, mx, my, accent);
drawCycleRow(ctx, x + 12, y + 38, w - 24, "Выбранный 3D-эффект (15 шт)", SunModels3D.KILL_EFFECT_NAMES[cfg.killEffectType], mx, my, accent);
drawTextureAndColorBar(ctx, x + 16, y + 62, w - 32, -1, cfg.killEffectColorMode, cfg.killEffectCustomColor, accent);
drawCycleRow(ctx, x + 12, y + 84, w - 24, "Корпус Шахеда (№15)", SunModels3D.SHAHED_COLORS[cfg.shahedColorMode], mx, my, accent);
drawGridModuleCard(ctx, x + 12, y + 110, w - 24, "Уникальные звуки для каждого Kill Effect", cfg.killEffectSounds, mx, my, accent);
drawSubSlider(ctx, x + 12, y + 136, w - 24, "Масштаб 3D-анимации и модельки", String.format("%.1fx", cfg.killEffectScale), (cfg.killEffectScale - 0.7f) / 1.1f, accent);
drawCycleRow(ctx, x + 12, y + 164, w - 24, "Предпросмотр в мире перед собой", "[Запустить 3D-тест + Звук]", mx, my, accent);
}
private void renderPhrasesModule(DrawContext ctx, int x, int y, int w, int h, int mx, int my, int accent) {
drawSmoothRect(ctx, x, y, w, h, 15, 0xFF14151E);
drawGridModuleCard(ctx, x + 12, y + 12, w - 24, "Kill Say (Фразы в чат после убийства игрока)", cfg.killSayEnabled, mx, my, accent);
drawCleanText(ctx, this.client, "Готовые фразы (нажми чтобы выбрать):", x + 16, y + 42, accent, false);
for (int i = 0; i < KILL_PHRASE_PRESETS.length; i++) {
int py = y + 58 + i * 24;
boolean selected = KILL_PHRASE_PRESETS[i].equals(cfg.killSayCustom);
drawSmoothRect(ctx, x + 12, py, w - 24, 21, 10, selected ? 0xFF222434 : 0xFF191B26);
drawCleanText(ctx, this.client, KILL_PHRASE_PRESETS[i], x + 20, py + 6, selected ? accent : 0xFFE2E8F0, false);
}
int customY = y + 212;
drawCleanText(ctx, this.client, "Своя фраза (нажми для ввода с клавиатуры):", x + 16, customY, 0xFF94A3B8, false);
drawSmoothRect(ctx, x + 12, customY + 14, w - 24, 24, 12, editingKillSay ? 0xFF232533 : 0xFF191B26);
drawCleanText(ctx, this.client, cfg.killSayCustom + (editingKillSay ? "|" : ""), x + 20, customY + 22, 0xFFFFFFFF, false);
}
private void renderThemesColumns(DrawContext ctx, int x, int y, int w, int h, int mx, int my, int accent) {
drawSmoothRect(ctx, x, y, w, h, 15, 0xFF14151E);
String modeLabel = cfg.themeMode == 2 ? "Rainbow RGB" : (cfg.themeMode == 1 ? "Custom Hue" : PRESET_NAMES[cfg.presetIndex]);
drawCycleRow(ctx, x + 12, y + 12, w - 24, "Палитра интерфейса", modeLabel, mx, my, accent);
drawSubSlider(ctx, x + 12, y + 40, w - 24, "Свой оттенок (Hue)", (int) (cfg.customHue * 360) + "°", cfg.customHue, accent);
drawCycleRow(ctx, x + 12, y + 72, w - 24, "Фон главного меню", BG_NAMES[cfg.bgIndex], mx, my, accent);
drawGridModuleCard(ctx, x + 12, y + 102, w - 24, "Кастомная загрузка (Здравствуйте, юзер!)", cfg.customMenu, mx, my, accent);
}
private void renderConfigsColumns(DrawContext ctx, int x, int y, int w, int h, int mx, int my, int accent) {
drawSmoothRect(ctx, x, y, w, h, 15, 0xFF14151E);
drawCleanText(ctx, this.client, "Активный конфиг: " + activeProfileName, x + 12, y + 12, accent, false);
drawSmoothRect(ctx, x + 12, y + 30, w - 112, 24, 12, editingConfigName ? 0xFF232533 : 0xFF191B26);
drawCleanText(ctx, this.client, "Имя: " + newConfigName + (editingConfigName ? "|" : ""), x + 20, y + 38, 0xFFFFFFFF, false);
drawSmoothRect(ctx, x + w - 94, y + 30, 82, 24, 12, accent);
drawCleanText(ctx, this.client, "Создать", x + w - 53, y + 38, 0xFF000000, true);
int listY = y + 62;
File[] files = PROFILES_DIR.listFiles((dir, name) -> name.endsWith(".json"));
if (files == null || files.length == 0) {
drawCleanText(ctx, this.client, "Нет сохранённых профилей. Нажми 'Создать'.", x + 12, listY + 6, 0xFF64748B, false);
} else {
for (int i = 0; i < Math.min(7, files.length); i++) {
String pName = files[i].getName().replace(".json", "");
drawSmoothRect(ctx, x + 12, listY, w - 24, 26, 13, 0xFF191B26);
drawCleanText(ctx, this.client, pName, x + 20, listY + 9, pName.equals(activeProfileName) ? accent : 0xFFFFFFFF, false);
drawSmoothRect(ctx, x + w - 126, listY + 4, 52, 18, 9, 0xFF232536);
drawCleanText(ctx, this.client, "Load", x + w - 100, listY + 9, 0xFF38BDF8, true);
drawSmoothRect(ctx, x + w - 68, listY + 4, 52, 18, 9, 0xFF232536);
drawCleanText(ctx, this.client, "Save", x + w - 42, listY + 9, 0xFF10B981, true);
listY += 30;
}
}
}
private void drawGridModuleCard(DrawContext ctx, int x, int y, int w, String label, boolean state, int mx, int my, int accent) {
boolean hov = inBox(mx, my, x, y, w, 22);
drawSmoothRect(ctx, x, y, w, 22, 11, hov ? 0xFF202230 : 0xFF191B26);
drawCleanText(ctx, this.client, this.textRenderer.trimToWidth(label, w - 28), x + 9, y + 7, state ? 0xFFFFFFFF : 0xFF94A3B8, false);
drawSmoothRect(ctx, x + w - 18, y + 5, 12, 12, 6, state ? accent : 0xFF262838);
}
private void drawCycleRow(DrawContext ctx, int x, int y, int w, String label, String val, int mx, int my, int accent) {
boolean hov = inBox(mx, my, x, y, w, 22);
if (hov) drawSmoothRect(ctx, x - 2, y - 1, w + 4, 23, 11, 0xFF1D1F2C);
drawCleanText(ctx, this.client, label, x + 4, y + 7, 0xFFE2E8F0, false);
int vw = SunFont.getWidth(this.client, val);
drawCleanText(ctx, this.client, val, x + w - vw - 4, y + 7, accent, false);
}
private void drawTextureAndColorBar(DrawContext ctx, int x, int y, int w, int texIdx, int colMode, int customCol, int accent) {
if (texIdx >= 0) {
drawCleanText(ctx, this.client, "Текстура: " + SunModels3D.TEXTURE_STYLES[texIdx], x, y + 4, 0xFF38BDF8, false);
} else {
drawCleanText(ctx, this.client, "Режим цвета:", x, y + 4, 0xFF94A3B8, false);
}
drawCleanText(ctx, this.client, COLOR_MODES[colMode], x + 135, y + 4, accent, false);
int sx = x + w - (SWATCH_COLORS.length * 14);
for (int i = 0; i < SWATCH_COLORS.length; i++) {
int c = SWATCH_COLORS[i];
drawSmoothRect(ctx, sx + i * 14, y + 2, 11, 11, 5, c);
if (colMode == 1 && customCol == c) drawSmoothRect(ctx, sx + i * 14 + 3, y + 5, 5, 5, 2, 0xFF000000);
}
}
private void drawSubSlider(DrawContext ctx, int x, int y, int w, String label, String val, float ratio, int accent) {
ratio = MathHelper.clamp(ratio, 0f, 1f);
drawCleanText(ctx, this.client, label, x + 4, y + 2, 0xFFCBD5E1, false);
int vw = SunFont.getWidth(this.client, val);
drawCleanText(ctx, this.client, val, x + w - vw - 4, y + 2, accent, false);
int by = y + 15, bw = w - 8;
drawSmoothRect(ctx, x + 4, by, bw, 4, 2, 0xFF252736);
int fw = Math.max(4, (int) (bw * ratio));
drawSmoothRect(ctx, x + 4, by, fw, 4, 2, accent);
drawSmoothRect(ctx, x + 4 + fw - 4, by - 2, 8, 8, 4, 0xFFFFFFFF);
}
@Override
public boolean mouseClicked(Click click, boolean doubled) {
if (click.button() != 0) return super.mouseClicked(click, doubled);
double mx = click.x(), my = click.y();
int w = 590, h = 390;
int x = (this.width - w) / 2, y = (this.height - h) / 2;
int sideW = 136;
int contentX = x + sideW + 16;
int contentY = y + 16;
int contentW = w - sideW - 24;
int areaY = contentY + 24;
int gap = 10;
int colW = (contentW - gap) / 2;
editingAutoGg = false;
editingKillSay = false;
editingConfigName = false;
if (cfg.targetHud && inBox(mx, my, cfg.hudX, cfg.hudY, 166, 46)) {
draggingHud = true; dragOffsetX = (int) mx - cfg.hudX; dragOffsetY = (int) my - cfg.hudY; return true;
}
if (cfg.keystrokes && inBox(mx, my, cfg.keysX, cfg.keysY, 75, 90)) {
draggingKeys = true; dragOffsetX = (int) mx - cfg.keysX; dragOffsetY = (int) my - cfg.keysY; return true;
}
typingSearch = inBox(mx, my, x + 14, y + 40, sideW - 12, 19);
int curY = y + 64;
String lastGroup = "";
for (int i = 0; i < TABS.length; i++) {
if (!TAB_GROUPS[i].equals(lastGroup)) { lastGroup = TAB_GROUPS[i]; curY += 11; }
if (inBox(mx, my, x + 13, curY, sideW - 10, 19)) {
activeTab = i; return true;
}
curY += 21;
}
int pillX = contentX + contentW - 58;
if (inBox(mx, my, pillX, contentY - 2, 58, 18)) {
if (mx < pillX + 15) { cfg.themeMode = 0; cfg.presetIndex = 0; }
else if (mx < pillX + 28) { cfg.themeMode = 0; cfg.presetIndex = 1; }
else if (mx < pillX + 41) { cfg.themeMode = 0; cfg.presetIndex = 2; }
else { cfg.themeMode = 2; }
saveConfig(MAIN_CONFIG_FILE); return true;
}
switch (activeTab) {
case 0 -> {
for (int i = 0; i < 5; i++) {
int ry = areaY + 26 + i * 25;
if (inBox(mx, my, contentX + 8, ry, colW - 16, 22)) {
switch (i) {
case 0 -> cfg.watermark = !cfg.watermark;
case 1 -> cfg.targetHud = !cfg.targetHud;
case 2 -> cfg.keystrokes = !cfg.keystrokes;
case 3 -> cfg.customCrosshair = !cfg.customCrosshair;
case 4 -> cfg.hitMarkers = !cfg.hitMarkers;
}
saveConfig(MAIN_CONFIG_FILE); return true;
}
if (inBox(mx, my, contentX + colW + gap + 8, ry, colW - 16, 22)) {
switch (i) {
case 0 -> cfg.nameBadge = !cfg.nameBadge;
case 1 -> cfg.jumpCircles = !cfg.jumpCircles;
case 2 -> cfg.playerTrails = !cfg.playerTrails;
case 3 -> cfg.chinaHat = !cfg.chinaHat;
case 4 -> cfg.auraRings = !cfg.auraRings;
}
saveConfig(MAIN_CONFIG_FILE); return true;
}
}
int botY = areaY + 156;
if (inBox(mx, my, contentX + 8, botY, colW - 16, 24)) {
float r = MathHelper.clamp((float) (mx - (contentX + 8)) / (colW - 16), 0f, 1f);
cfg.crosshairSize = 2 + Math.round(r * 10); saveConfig(MAIN_CONFIG_FILE); return true;
}
if (inBox(mx, my, contentX + colW + gap + 8, botY, colW - 16, 22)) {
cfg.targetEspStyle = (cfg.targetEspStyle + 1) % SunModels3D.TARGET_ESP_NAMES.length; saveConfig(MAIN_CONFIG_FILE); return true;
}
if (inBox(mx, my, contentX + 8, botY + 26, colW - 16, 22)) {
cfg.keystrokesCps = !cfg.keystrokesCps; saveConfig(MAIN_CONFIG_FILE); return true;
}
if (inBox(mx, my, contentX + colW + gap + 8, botY + 26, colW - 16, 22)) {
cfg.chinaHatStyle = (cfg.chinaHatStyle + 1) % SunModels3D.CHINA_HAT_NAMES.length; saveConfig(MAIN_CONFIG_FILE); return true;
}
if (inBox(mx, my, contentX + 8, botY + 52, colW - 16, 24)) {
float r = MathHelper.clamp((float) (mx - (contentX + 8)) / (colW - 16), 0f, 1f);
cfg.trailLength = 0.3f + r * 1.5f; saveConfig(MAIN_CONFIG_FILE); return true;
}
if (inBox(mx, my, contentX + colW + gap + 8, botY + 52, colW - 16, 22)) {
cfg.jumpCircleStyle = (cfg.jumpCircleStyle + 1) % SunModels3D.JUMP_CIRCLE_NAMES.length; saveConfig(MAIN_CONFIG_FILE); return true;
}
if (inBox(mx, my, contentX + colW + gap + 8, botY + 78, colW - 16, 24)) {
float r = MathHelper.clamp((float) (mx - (contentX + colW + gap + 8)) / (colW - 16), 0f, 1f);
cfg.jumpCircleRadius = 0.8f + r * 1.8f; saveConfig(MAIN_CONFIG_FILE); return true;
}
}
case 1 -> {
if (inBox(mx, my, contentX + 8, areaY + 25, colW - 16, 22)) { cfg.atmosphereEnabled = !cfg.atmosphereEnabled; saveConfig(MAIN_CONFIG_FILE); return true; }
int btnW = (colW - 22) / 2;
for (int i = 1; i <= 6; i++) {
int colIdx = (i - 1) % 2;
int rowIdx = (i - 1) / 2;
int bx = contentX + 8 + colIdx * (btnW + 6);
int by = areaY + 53 + rowIdx * 25;
if (inBox(mx, my, bx, by, btnW, 21)) {
cfg.customSkyMode = i; saveConfig(MAIN_CONFIG_FILE); return true;
}
}
if (inBox(mx, my, contentX + 8, areaY + 132, colW - 16, 22)) { cfg.customSkyMode = 0; saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, contentX + 8, areaY + 160, colW - 16, 22)) { cfg.timePreset = (cfg.timePreset + 1) % TIME_NAMES.length; saveConfig(MAIN_CONFIG_FILE); return true; }
int rx = contentX + colW + gap + 8;
int rw = colW - 16;
if (inBox(mx, my, rx, areaY + 25, rw, 22)) { cfg.atmosphereWeatherMode = (cfg.atmosphereWeatherMode + 1) % ATMO_WEATHER_NAMES.length; saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, rx, areaY + 52, rw, 22)) { cfg.snowOnBlocks = !cfg.snowOnBlocks; saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, rx, areaY + 79, rw, 22)) { cfg.fogEnabled = !cfg.fogEnabled; saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, rx, areaY + 106, rw, 22)) { cfg.fogColorMode = (cfg.fogColorMode + 1) % 2; saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, rx, areaY + 132, rw, 24)) {
cfg.fogAlpha = MathHelper.clamp((float) (mx - rx) / rw, 0.05f, 1.0f); saveConfig(MAIN_CONFIG_FILE); return true;
}
if (inBox(mx, my, rx, areaY + 160, rw, 22)) { cfg.fullbright = !cfg.fullbright; saveConfig(MAIN_CONFIG_FILE); return true; }
}
case 2 -> {
for (int i = 0; i < 5; i++) {
int ry = areaY + 26 + i * 26;
if (inBox(mx, my, contentX + 8, ry, colW - 16, 22)) {
switch (i) {
case 0 -> cfg.autoSprint = !cfg.autoSprint;
case 1 -> cfg.autoGgEnabled = !cfg.autoGgEnabled;
case 2 -> cfg.damageIndicator = !cfg.damageIndicator;
case 3 -> cfg.hitParticles = !cfg.hitParticles;
case 4 -> cfg.entityEsp = !cfg.entityEsp;
}
saveConfig(MAIN_CONFIG_FILE); return true;
}
if (inBox(mx, my, contentX + colW + gap + 8, ry, colW - 16, 22)) {
switch (i) {
case 0 -> cfg.optimizeVisuals = !cfg.optimizeVisuals;
case 1 -> cfg.optimizeParticles = !cfg.optimizeParticles;
case 2 -> cfg.lowFire = !cfg.lowFire;
case 3 -> cfg.noHurtCam = !cfg.noHurtCam;
case 4 -> cfg.customMenu = !cfg.customMenu;
}
saveConfig(MAIN_CONFIG_FILE); return true;
}
}
int botY = areaY + 162;
if (inBox(mx, my, contentX + 8, botY, colW - 16, 22)) { cfg.aiPetType = (cfg.aiPetType + 1) % AI_PET_NAMES.length; saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, contentX + colW + gap + 8, botY, colW - 16, 22)) { cfg.hitSoundType = (cfg.hitSoundType + 1) % HIT_SOUNDS.length; playHitSound(this.client); saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, contentX + 8, botY + 26, colW - 16, 22)) { editingAutoGg = true; return true; }
if (inBox(mx, my, contentX + colW + gap + 8, botY + 26, colW - 16, 22)) { cfg.killSoundType = (cfg.killSoundType + 1) % KILL_SOUNDS.length; playKillSound(this.client); saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, contentX + 8, botY + 52, colW - 16, 24)) {
float r = MathHelper.clamp((float) (mx - (contentX + 8)) / (colW - 16), 0f, 1f);
cfg.particleCount = 4 + Math.round(r * 28); saveConfig(MAIN_CONFIG_FILE); return true;
}
if (inBox(mx, my, contentX + colW + gap + 8, botY + 52, colW - 16, 24)) {
cfg.soundVolume = MathHelper.clamp((float) (mx - (contentX + colW + gap + 8)) / (colW - 16), 0f, 1f); saveConfig(MAIN_CONFIG_FILE); return true;
}
}
case 3 -> {
if (inBox(mx, my, contentX + 10, areaY + 10, contentW - 20, 22)) { cfg.cosmeticsEnabled = !cfg.cosmeticsEnabled; saveConfig(MAIN_CONFIG_FILE); return true; }
int ry = areaY + 40;
if (inBox(mx, my, contentX + 12, ry, contentW - 24, 22)) { cfg.wingType = (cfg.wingType + 1) % SunModels3D.WING_NAMES.length; saveConfig(MAIN_CONFIG_FILE); return true; }
if (handleTexAndColorClick(mx, my, contentX + 16, ry + 23, contentW - 32, 1)) { saveConfig(MAIN_CONFIG_FILE); return true; }
ry += 48;
if (inBox(mx, my, contentX + 12, ry, contentW - 24, 22)) { cfg.hatType = (cfg.hatType + 1) % SunModels3D.HAT_NAMES.length; saveConfig(MAIN_CONFIG_FILE); return true; }
if (handleTexAndColorClick(mx, my, contentX + 16, ry + 23, contentW - 32, 2)) { saveConfig(MAIN_CONFIG_FILE); return true; }
ry += 48;
if (inBox(mx, my, contentX + 12, ry, contentW - 24, 22)) { cfg.capeType = (cfg.capeType + 1) % SunModels3D.CAPE_NAMES.length; saveConfig(MAIN_CONFIG_FILE); return true; }
if (handleTexAndColorClick(mx, my, contentX + 16, ry + 23, contentW - 32, 3)) { saveConfig(MAIN_CONFIG_FILE); return true; }
ry += 48;
if (inBox(mx, my, contentX + 12, ry, contentW - 24, 22)) { cfg.petType = (cfg.petType + 1) % SunModels3D.PET_NAMES.length; saveConfig(MAIN_CONFIG_FILE); return true; }
if (handleTexAndColorClick(mx, my, contentX + 16, ry + 23, contentW - 32, 4)) { saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, contentX + 12, ry + 50, contentW - 24, 22)) {
float r = MathHelper.clamp((float) (mx - (contentX + 12)) / (contentW - 24), 0f, 1f);
cfg.cosmeticScale = 0.6f + r * 0.8f; saveConfig(MAIN_CONFIG_FILE); return true;
}
}
case 4 -> {
if (inBox(mx, my, contentX + 10, areaY + 10, contentW - 20, 22)) { cfg.killEffectType = cfg.killEffectType > 0 ? 0 : 15; saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, contentX + 12, areaY + 38, contentW - 24, 22)) { cfg.killEffectType = (cfg.killEffectType + 1) % SunModels3D.KILL_EFFECT_NAMES.length; saveConfig(MAIN_CONFIG_FILE); return true; }
if (handleTexAndColorClick(mx, my, contentX + 16, areaY + 62, contentW - 32, 5)) { saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, contentX + 12, areaY + 84, contentW - 24, 22)) { cfg.shahedColorMode = (cfg.shahedColorMode + 1) % 2; saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, contentX + 12, areaY + 110, contentW - 24, 22)) { cfg.killEffectSounds = !cfg.killEffectSounds; saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, contentX + 12, areaY + 136, contentW - 24, 22)) {
float r = MathHelper.clamp((float) (mx - (contentX + 12)) / (contentW - 24), 0f, 1f);
cfg.killEffectScale = 0.7f + r * 1.1f; saveConfig(MAIN_CONFIG_FILE); return true;
}
if (inBox(mx, my, contentX + 12, areaY + 164, contentW - 24, 22) && this.client != null && this.client.player != null) {
Vec3d pPos = new Vec3d(this.client.player.getX(), this.client.player.getY(), this.client.player.getZ());
Vec3d pos = pPos.add(this.client.player.getRotationVector().multiply(3.2));
int eff = Math.max(1, cfg.killEffectType);
int keCol = SunModels3D.resolvePartColor(cfg.killEffectColorMode, cfg.killEffectCustomColor, getAccentColor(), 0.0f);
SunModels3D.killAnims.add(new SunModels3D.KillAnim(
pos.x, this.client.player.getY(), pos.z,
this.client.player.getX(), this.client.player.getY(), this.client.player.getZ(),
1.8f, 0.6f, this.client.player.getYaw() + 90f, this.client.player,
eff, System.currentTimeMillis(), keCol));
if (cfg.killEffectSounds) playEffectSpecificSound(this.client, eff);
return true;
}
}
case 5 -> {
if (inBox(mx, my, contentX + 12, areaY + 12, contentW - 24, 22)) { cfg.killSayEnabled = !cfg.killSayEnabled; saveConfig(MAIN_CONFIG_FILE); return true; }
for (int i = 0; i < KILL_PHRASE_PRESETS.length; i++) {
int py = areaY + 58 + i * 24;
if (inBox(mx, my, contentX + 12, py, contentW - 24, 21)) {
cfg.killSayPreset = i;
cfg.killSayCustom = KILL_PHRASE_PRESETS[i];
saveConfig(MAIN_CONFIG_FILE);
return true;
}
}
if (inBox(mx, my, contentX + 12, areaY + 226, contentW - 24, 24)) {
editingKillSay = true; return true;
}
}
case 6 -> {
if (inBox(mx, my, contentX + 12, areaY + 12, contentW - 24, 22)) {
if (cfg.themeMode == 0) {
cfg.presetIndex++;
if (cfg.presetIndex >= PRESET_NAMES.length) { cfg.presetIndex = 0; cfg.themeMode = 1; }
} else if (cfg.themeMode == 1) cfg.themeMode = 2;
else cfg.themeMode = 0;
saveConfig(MAIN_CONFIG_FILE); return true;
}
if (inBox(mx, my, contentX + 12, areaY + 40, contentW - 24, 22)) {
cfg.themeMode = 1;
cfg.customHue = MathHelper.clamp((float) (mx - (contentX + 12)) / (contentW - 24), 0f, 1f);
saveConfig(MAIN_CONFIG_FILE); return true;
}
if (inBox(mx, my, contentX + 12, areaY + 72, contentW - 24, 22)) { cfg.bgIndex = (cfg.bgIndex + 1) % BG_NAMES.length; saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, contentX + 12, areaY + 102, contentW - 24, 22)) { cfg.customMenu = !cfg.customMenu; saveConfig(MAIN_CONFIG_FILE); return true; }
}
case 7 -> {
if (inBox(mx, my, contentX + 12, areaY + 30, contentW - 112, 24)) { editingConfigName = true; return true; }
if (inBox(mx, my, contentX + contentW - 94, areaY + 30, 82, 24)) {
String clean = newConfigName.replaceAll("[^a-zA-Z0-9_-]", "");
if (clean.isEmpty()) clean = "main";
activeProfileName = clean;
saveConfig(new File(PROFILES_DIR, clean + ".json"));
saveConfig(MAIN_CONFIG_FILE);
return true;
}
int listY = areaY + 62;
File[] files = PROFILES_DIR.listFiles((dir, name) -> name.endsWith(".json"));
if (files != null) {
for (int i = 0; i < Math.min(7, files.length); i++) {
if (inBox(mx, my, contentX + contentW - 126, listY + 4, 52, 18)) {
loadConfig(files[i]);
activeProfileName = files[i].getName().replace(".json", "");
saveConfig(MAIN_CONFIG_FILE);
return true;
}
if (inBox(mx, my, contentX + contentW - 68, listY + 4, 52, 18)) {
saveConfig(files[i]);
activeProfileName = files[i].getName().replace(".json", "");
return true;
}
listY += 30;
}
}
}
}
return super.mouseClicked(click, doubled);
}
private boolean handleTexAndColorClick(double mx, double my, int x, int y, int w, int part) {
if (!inBox(mx, my, x, y, w, 18)) return false;
int sx = x + w - (SWATCH_COLORS.length * 14);
if (mx >= sx) {
int idx = (int) ((mx - sx) / 14);
if (idx >= 0 && idx < SWATCH_COLORS.length) {
int chosen = SWATCH_COLORS[idx];
switch (part) {
case 1 -> { cfg.wingColorMode = 1; cfg.wingCustomColor = chosen; }
case 2 -> { cfg.hatColorMode = 1; cfg.hatCustomColor = chosen; }
case 3 -> { cfg.capeColorMode = 1; cfg.capeCustomColor = chosen; }
case 4 -> { cfg.petColorMode = 1; cfg.petCustomColor = chosen; }
case 5 -> { cfg.killEffectColorMode = 1; cfg.killEffectCustomColor = chosen; }
}
return true;
}
} else if (mx < x + 130 && part != 5) {
switch (part) {
case 1 -> cfg.wingTexture = (cfg.wingTexture + 1) % SunModels3D.TEXTURE_STYLES.length;
case 2 -> cfg.hatTexture = (cfg.hatTexture + 1) % SunModels3D.TEXTURE_STYLES.length;
case 3 -> cfg.capeTexture = (cfg.capeTexture + 1) % SunModels3D.TEXTURE_STYLES.length;
case 4 -> cfg.petTexture = (cfg.petTexture + 1) % SunModels3D.TEXTURE_STYLES.length;
}
return true;
} else {
switch (part) {
case 1 -> cfg.wingColorMode = (cfg.wingColorMode + 1) % 3;
case 2 -> cfg.hatColorMode = (cfg.hatColorMode + 1) % 3;
case 3 -> cfg.capeColorMode = (cfg.capeColorMode + 1) % 3;
case 4 -> cfg.petColorMode = (cfg.petColorMode + 1) % 3;
case 5 -> cfg.killEffectColorMode = (cfg.killEffectColorMode + 1) % 3;
}
return true;
}
return false;
}
@Override
public boolean charTyped(CharInput input) {
char chr = (char) input.codepoint();
if (typingSearch && !Character.isISOControl(chr) && searchQuery.length() < 16) { searchQuery += chr; return true; }
if (editingAutoGg && !Character.isISOControl(chr) && cfg.autoGgText.length() < 48) { cfg.autoGgText += chr; saveConfig(MAIN_CONFIG_FILE); return true; }
if (editingKillSay && !Character.isISOControl(chr) && cfg.killSayCustom.length() < 64) { cfg.killSayCustom += chr; saveConfig(MAIN_CONFIG_FILE); return true; }
if (editingConfigName && !Character.isISOControl(chr) && newConfigName.length() < 16) { newConfigName += chr; return true; }
return super.charTyped(input);
}
@Override
public boolean keyPressed(KeyInput input) {
int keyCode = input.key();
if (typingSearch) {
if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !searchQuery.isEmpty()) { searchQuery = searchQuery.substring(0, searchQuery.length() - 1); return true; }
if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_ENTER) { typingSearch = false; return true; }
}
if (editingAutoGg) {
if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !cfg.autoGgText.isEmpty()) { cfg.autoGgText = cfg.autoGgText.substring(0, cfg.autoGgText.length() - 1); saveConfig(MAIN_CONFIG_FILE); return true; }
if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_ENTER) { editingAutoGg = false; saveConfig(MAIN_CONFIG_FILE); return true; }
}
if (editingKillSay) {
if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !cfg.killSayCustom.isEmpty()) { cfg.killSayCustom = cfg.killSayCustom.substring(0, cfg.killSayCustom.length() - 1); saveConfig(MAIN_CONFIG_FILE); return true; }
if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_ENTER) { editingKillSay = false; saveConfig(MAIN_CONFIG_FILE); return true; }
}
if (editingConfigName) {
if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !newConfigName.isEmpty()) { newConfigName = newConfigName.substring(0, newConfigName.length() - 1); return true; }
if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_ENTER) { editingConfigName = false; return true; }
}
return super.keyPressed(input);
}
private boolean inBox(double mx, double my, int x, int y, int w, int h) {
return mx >= x && mx <= x + w && my >= y && my <= y + h;
}
@Override
public boolean mouseDragged(Click click, double deltaX, double deltaY) {
if (draggingHud) { cfg.hudX = (int) click.x() - dragOffsetX; cfg.hudY = (int) click.y() - dragOffsetY; return true; }
if (draggingKeys) { cfg.keysX = (int) click.x() - dragOffsetX; cfg.keysY = (int) click.y() - dragOffsetY; return true; }
return super.mouseDragged(click, deltaX, deltaY);
}
@Override
public boolean mouseReleased(Click click) {
if (draggingHud || draggingKeys) { draggingHud = false; draggingKeys = false; saveConfig(MAIN_CONFIG_FILE); }
return super.mouseReleased(click);
}
@Override
public boolean shouldPause() {
return false;
}
}
}
