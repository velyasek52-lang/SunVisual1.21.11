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
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.InputStreamReader;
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
        public float jumpCircleRadius = 1.65f;
        public boolean playerTrails = true;
        public float trailLength = 0.95f;
        public boolean chinaHat = true;
        public boolean auraRings = true;
        public boolean hitParticles = true;
        public int particleCount = 18;
        public boolean entityEsp = false;
        public boolean hitMarkers = true;
        public boolean damageIndicator = true;
        public int visualWeatherType = 1;

        public boolean atmosphereEnabled = true;
        public boolean skyTint = true;
        public float skyHue = 0.92f;
        public float skyAlpha = 0.24f;
        public boolean fogEnabled = true;
        public float fogHue = 0.78f;
        public float fogAlpha = 0.16f;
        public boolean realSnow = false;
        public boolean realGrassSpores = true;
        public boolean realRainSplashes = false;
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

        public int killEffectType = 10;
        public float killEffectScale = 1.25f;
        public int killEffectColorMode = 0;
        public int killEffectCustomColor = 0xFFEF4444;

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
        public int bgIndex = 5;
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

    public static final String[] VISUAL_WEATHER = {"Выкл", "Сакура", "Снег", "Дождь", "Звёзды", "Искры"};
    public static final String[] TIME_NAMES = {"Закат", "Ночь", "День", "Рассвет"};
    public static final String[] COLOR_MODES = {"Палитра модели", "Свой цвет", "Rainbow RGB"};
    public static final String[] HIT_SOUNDS = {"Выкл", "Bell Ding", "XP Orb", "Crystal Note", "Pop Hit", "Custom WAV"};
    public static final String[] KILL_SOUNDS = {"Выкл", "Thunder Strike", "Level Up", "Anvil Smash", "Dragon Roar", "Custom WAV"};
    public static final String[] AI_PET_NAMES = {"Выкл", "Claude", "Gemini", "DeepSeek", "GPT-4o"};
    public static final String[] PRESET_NAMES = {"Sun Gold", "Rose Pink", "Royal Violet", "Cyber Cyan", "Emerald", "Snow White"};
    public static final String[] BG_NAMES = {
            "Нейросеть частиц", "Солнечный закат", "Неоновые волны",
            "Звёздный варп", "Кибер-сетка", "Рука и 3D-Лого"
    };
    public static final int[] SWATCH_COLORS = {
            0xFFF59E0B, 0xFFEF4444, 0xFFEC4899, 0xFFA855F7,
            0xFF3B82F6, 0xFF06B6D4, 0xFF10B981, 0xFFFFFFFF
    };

    private static final String[] CLAUDE_PHRASES = {
            "Claude: Блестящая работа, %s повержен!",
            "Claude: Чистейший контроль дистанции против %s.",
            "Claude: %s не оставил ни единого шанса.",
            "Claude: Элегантный фраг! Продолжай в том же духе.",
            "Claude: Анализ боя: %s переигран по всем пунктам."
    };

    private static final String[] GEMINI_PHRASES = {
            "Gemini: Отлично! %s отправлен на спавн.",
            "Gemini: Идеальный тайминг удара по %s!",
            "Gemini: +1 фраг в копилку — %s повержен.",
            "Gemini: Молниеносная реакция против %s!",
            "Gemini: Красивое комбо, %s даже не успел среагировать."
    };

    private static final String[] DEEPSEEK_PHRASES = {
            "DeepSeek: Цель %s успешно нейтрализована.",
            "DeepSeek: Расчёт траектории завершён: %s устранён.",
            "DeepSeek: Эффективность 100%%. Противник %s пал.",
            "DeepSeek: %s исключён из текущего раунда.",
            "DeepSeek: Точное попадание — %s повержен."
    };

    private static final String[] GPT_PHRASES = {
            "GPT-4o: Хорош! Чистый килл по %s!",
            "GPT-4o: Мощный финиш! %s повержен.",
            "GPT-4o: Так держать, %s вообще без шансов.",
            "GPT-4o: Великолепная серия — %s отправлен отдыхать.",
            "GPT-4o: Топ-уровень игры против %s!"
    };

    public static LivingEntity currentTarget = null;
    public static long lastHitTime = 0;
    public static long lastHitMarkerTime = 0;
    public static float lastDamageDealt = 0f;
    public static volatile String currentTrack = "";
    private static float wmAnimWidth = 240f;
    private static boolean wasOnGround = true;

    private static final long bootTime = System.currentTimeMillis();
    private static final Random phraseRand = new Random();
    private static String aiPetMessage = "";
    private static long aiPetMsgTime = 0;
    private static long lastAutoGgTime = 0;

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

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("sunvisuals", "main"));
        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Открыть CS-GUI SunVisuals",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                category
        ));

        Thread mediaThread = new Thread(() -> {
            while (true) {
                try {
                    currentTrack = (cfg.watermark && cfg.watermarkMusic) ? fetchMediaTitleSafe() : "";
                    Thread.sleep(2000);
} catch (Exception ignored) {}
}
}, "SunVisuals-MediaWatcher");
mediaThread.setDaemon(true);
mediaThread.start();
ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
if (cfg.customMenu && screen instanceof TitleScreen && !(screen instanceof ModernTitleScreen)) {
client.setScreen(new ModernTitleScreen());
}
});
ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
if (!cfg.autoGgEnabled || overlay) return;
String raw = message.getString().toLowerCase();
if (raw.contains("победил") || raw.contains("победа") || raw.contains("winner") || raw.contains("victory") || raw.contains("game over")) {
sendAutoGg(MinecraftClient.getInstance());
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
if (cfg.visualWeatherType > 0) {
int pCount = cfg.optimizeVisuals ? 3 : 7;
for (int i = 0; i < pCount; i++) {
double px = client.player.getX() + (Math.random() - 0.5) * 18.0;
double py = client.player.getY() + 1.5 + Math.random() * 8.0;
double pz = client.player.getZ() + (Math.random() - 0.5) * 18.0;
var pt = switch (cfg.visualWeatherType) {
case 1 -> ParticleTypes.CHERRY_LEAVES;
case 2 -> ParticleTypes.SNOWFLAKE;
case 3 -> ParticleTypes.FALLING_WATER;
case 4 -> ParticleTypes.END_ROD;
default -> ParticleTypes.FLAME;
};
double vy = cfg.visualWeatherType == 3 ? -0.35 : -0.04;
client.world.addParticleClient(pt, px, py, pz, 0.0, vy, 0.0);
}
}
if (cfg.atmosphereEnabled) {
if (cfg.realSnow) {
int sCount = cfg.optimizeVisuals ? 5 : 12;
for (int i = 0; i < sCount; i++) {
double px = client.player.getX() + (Math.random() - 0.5) * 22.0;
double py = client.player.getY() + Math.random() * 10.0;
double pz = client.player.getZ() + (Math.random() - 0.5) * 22.0;
client.world.addParticleClient(ParticleTypes.SNOWFLAKE, px, py, pz, (Math.random() - 0.5) * 0.04, -0.05, (Math.random() - 0.5) * 0.04);
}
}
if (cfg.realGrassSpores) {
int gCount = cfg.optimizeVisuals ? 3 : 8;
for (int i = 0; i < gCount; i++) {
double px = client.player.getX() + (Math.random() - 0.5) * 16.0;
double py = client.player.getY() + Math.random() * 1.6;
double pz = client.player.getZ() + (Math.random() - 0.5) * 16.0;
client.world.addParticleClient(ParticleTypes.SPORE_BLOSSOM_AIR, px, py, pz, 0.0, 0.02, 0.0);
}
}
if (cfg.realRainSplashes) {
int rCount = cfg.optimizeVisuals ? 6 : 14;
for (int i = 0; i < rCount; i++) {
double px = client.player.getX() + (Math.random() - 0.5) * 20.0;
double py = client.player.getY() + 2.0 + Math.random() * 9.0;
double pz = client.player.getZ() + (Math.random() - 0.5) * 20.0;
client.world.addParticleClient(ParticleTypes.FALLING_WATER, px, py, pz, 0.0, -0.45, 0.0);
if (i % 3 == 0) {
client.world.addParticleClient(ParticleTypes.SPLASH, px, client.player.getY() + 0.1, pz, 0.0, 0.08, 0.0);
}
}
}
}
if (cfg.jumpCircles) {
boolean onGround = client.player.isOnGround();
if (wasOnGround && !onGround && client.player.getVelocity().y > 0.08) {
SunModels3D.jumpRings.add(new SunModels3D.JumpRing(
client.player.getX(), client.player.getY() + 0.04, client.player.getZ(), now, getAccentColor()));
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
if (cfg.atmosphereEnabled) {
int sh = client.getWindow().getScaledHeight();
int sw = client.getWindow().getScaledWidth();
if (cfg.skyTint) {
int skyRgb = Color.HSBtoRGB(cfg.skyHue, 0.72f, 0.95f) & 0x00FFFFFF;
int topAlpha = (int) (cfg.skyAlpha * 145);
for (int y = 0; y < sh / 2; y += 6) {
int a = (int) (topAlpha * (1.0f - (y / (float) (sh / 2))));
if (a > 1) ctx.fill(0, y, sw, y + 6, SunModels3D.withAlpha(a, skyRgb));
}
}
if (cfg.fogEnabled) {
int fogRgb = Color.HSBtoRGB(cfg.fogHue, 0.65f, 0.90f) & 0x00FFFFFF;
int botAlpha = (int) (cfg.fogAlpha * 130);
for (int y = sh / 2; y < sh; y += 6) {
int a = (int) (botAlpha * ((y - sh / 2.0f) / (sh / 2.0f)));
if (a > 1) ctx.fill(0, y, sw, y + 6, SunModels3D.withAlpha(a, fogRgb));
}
}
}
SunModels3D.renderAll3D(ctx, client, cfg, accent);
if (cfg.nameBadge && !client.options.getPerspective().isFirstPerson()) {
renderSelfNameBadge(ctx, client, client.player, accent);
}
if (cfg.customCrosshair && client.options.getPerspective().isFirstPerson()) renderCustomCrosshair(ctx, client, accent);
if (cfg.watermark) renderCenteredWatermark(ctx, client, accent);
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
int tw = (int) (client.textRenderer.getWidth(name) * 0.84f);
int pillW = tw + 22;
int bx = sx - pillW / 2;
int by = sy - 7;
drawSmoothRect(ctx, bx, by, pillW, 14, 7, 0xCC0D0E14);
SunModels3D.drawPlayerBadge2D(ctx, bx + 3, by + 2, 10, accent);
drawCleanText(ctx, client, name, bx + 16, by + 3, 0xFFFFFFFF, false);
}
private void renderCenteredWatermark(DrawContext ctx, MinecraftClient client, int accent) {
int fps = client.getCurrentFps();
int ping = 0;
if (client.getNetworkHandler() != null && client.player != null && client.getNetworkHandler().getPlayerListEntry(client.player.getUuid()) != null) {
ping = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid()).getLatency();
}
int activeCount = 0;
if (cfg.cosmeticsEnabled) activeCount++;
if (cfg.jumpCircles) activeCount++;
if (cfg.playerTrails) activeCount++;
if (cfg.chinaHat) activeCount++;
if (cfg.auraRings) activeCount++;
if (cfg.atmosphereEnabled) activeCount++;
String user = client.player.getName().getString();
boolean hasMusic = cfg.watermarkMusic && currentTrack != null && !currentTrack.isEmpty();
String info = hasMusic
? ("SunVisuals  •  " + currentTrack + "  •  " + fps + " fps")
: ("SunVisuals  •  " + user + "  •  " + fps + " fps  •  " + ping + " ms  •  " + activeCount + " active");
int textW = (int) (client.textRenderer.getWidth(info) * 0.84f);
float targetW = Math.min(390, Math.max(210, textW + 38));
wmAnimWidth += (targetW - wmAnimWidth) * 0.16f;
int w = (int) wmAnimWidth;
int h = 22;
int x = (client.getWindow().getScaledWidth() - w) / 2;
int y = 9;
drawSmoothRect(ctx, x - 1, y - 1, w + 2, h + 2, 11, SunModels3D.withAlpha(75, accent));
drawSmoothRect(ctx, x, y, w, h, 10, 0xE60D0E15);
SunModels3D.drawPlayerBadge2D(ctx, x + 5, y + 4, 14, accent);
int clipX = x + 24;
int clipW = w - (hasMusic ? 38 : 30);
ctx.enableScissor(clipX, y, clipX + clipW, y + h);
if (hasMusic && textW > clipW) {
String scroll = info + "   •   " + info;
int loopW = (int) (client.textRenderer.getWidth(info + "   •   ") * 0.84f);
int off = (int) ((System.currentTimeMillis() / 32L) % Math.max(1, loopW));
drawCleanText(ctx, client, scroll, clipX - off, y + 7, 0xFFFFFFFF, false);
} else {
drawCleanText(ctx, client, info, clipX, y + 7, 0xFFFFFFFF, false);
}
ctx.disableScissor();
if (hasMusic) {
int eqX = x + w - 14;
for (int b = 0; b < 3; b++) {
int bh = 3 + (int) ((Math.sin(System.currentTimeMillis() / 130.0 + b * 1.6) + 1.0) * 4.5);
ctx.fill(eqX + b * 3, y + 16 - bh, eqX + b * 3 + 2, y + 16, accent);
}
}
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
drawSmoothRect(ctx, x, y, w, h, 8, bg);
if (pressed) ctx.fill(x + 6, y + h - 1, x + w - 6, y + h, accent);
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
int w = 162, h = 46;
drawSmoothRect(ctx, cfg.hudX - 1, cfg.hudY - 1, w + 2, h + 2, 14, SunModels3D.withAlpha(78, accent));
drawSmoothRect(ctx, cfg.hudX, cfg.hudY, w, h, 13, 0xE80D0E15);
drawSmoothRect(ctx, cfg.hudX + 7, cfg.hudY + 7, 32, 32, 10, 0xFF181924);
String name = target.getName().getString();
String ini = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
drawCleanText(ctx, client, ini, cfg.hudX + 23, cfg.hudY + 19, accent, true);
drawCleanText(ctx, client, client.textRenderer.trimToWidth(name, 102), cfg.hudX + 46, cfg.hudY + 9, 0xFFFFFFFF, false);
float hp = Math.max(0, target.getHealth());
float maxHp = Math.max(1, target.getMaxHealth());
float ratio = Math.min(1.0f, hp / maxHp);
int bx = cfg.hudX + 46, by = cfg.hudY + 24, bw = 106, bh = 13;
drawSmoothRect(ctx, bx, by, bw, bh, 6, 0xFF1E202E);
if (hp > 0) drawSmoothRect(ctx, bx, by, Math.max(10, (int) (bw * ratio)), bh, 6, accent);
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
drawSmoothRect(ctx, px - 2, py - 2, 40, 40, 12, SunModels3D.withAlpha(80, mascotPrimary));
drawSmoothRect(ctx, px, py, 36, 36, 11, 0xEC101119);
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
drawSmoothRect(ctx, px + 9, py + 9, 18, 18, 8, 0xFF10B981);
drawSmoothRect(ctx, px + 13, py + 13, 10, 10, 4, 0xFF101119);
ctx.fill(px + 17, py + 9, px + 19, py + 27, 0xFF10B981);
ctx.fill(px + 9, py + 17, px + 27, py + 19, 0xFF10B981);
}
}
drawCleanText(ctx, client, AI_PET_NAMES[cfg.aiPetType], px + 18, py + 38, mascotPrimary, true);
if (!aiPetMessage.isEmpty() && System.currentTimeMillis() - aiPetMsgTime < 4500) {
int msgW = (int) (client.textRenderer.getWidth(aiPetMessage) * 0.84f) + 18;
int bx = px - msgW - 8, by = py + 7;
drawSmoothRect(ctx, bx, by, msgW, 20, 10, 0xEA101119);
drawCleanText(ctx, client, aiPetMessage, bx + 9, by + 6, 0xFFFFFFFF, false);
}
}
private static void onEntityKilled(MinecraftClient client, LivingEntity dead) {
playKillSound(client);
if (cfg.killEffectType > 0 && client.player != null) {
int keCol = SunModels3D.resolvePartColor(cfg.killEffectColorMode, cfg.killEffectCustomColor, getAccentColor(), 0.0f);
SunModels3D.killAnims.add(new SunModels3D.KillAnim(
dead.getX(), dead.getY(), dead.getZ(),
client.player.getX(), client.player.getY(), client.player.getZ(),
dead.getHeight(), dead.getYaw(), cfg.killEffectType, System.currentTimeMillis(), keCol));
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
if (cfg.autoGgEnabled && dead instanceof PlayerEntity) sendAutoGg(client);
}
private static void sendAutoGg(MinecraftClient client) {
if (client.player == null || client.getNetworkHandler() == null) return;
if (System.currentTimeMillis() - lastAutoGgTime < 2500) return;
lastAutoGgTime = System.currentTimeMillis();
String msg = (cfg.autoGgText == null || cfg.autoGgText.isBlank()) ? "GG" : cfg.autoGgText.trim();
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
if (client.player == null || cfg.killSoundType == 0) return;
if (cfg.killSoundType == 5) { playCustomWav("kill.wav"); return; }
float v = cfg.soundVolume;
switch (cfg.killSoundType) {
case 1 -> client.player.playSound(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, v * 0.65f, 1.3f);
case 2 -> client.player.playSound(SoundEvents.ENTITY_PLAYER_LEVELUP, v, 1.15f);
case 3 -> client.player.playSound(SoundEvents.BLOCK_ANVIL_LAND, v * 0.7f, 1.4f);
case 4 -> client.player.playSound(SoundEvents.ENTITY_ENDER_DRAGON_GROWL, v * 0.6f, 1.35f);
}
}
private static String fetchMediaTitleSafe() {
if (!System.getProperty("os.name", "").toLowerCase().contains("win")) return "";
try {
ProcessBuilder pb = new ProcessBuilder("tasklist", "/V", "/FO", "CSV", "/NH");
pb.redirectErrorStream(true);
Process p = pb.start();
String quote = String.valueOf((char) 34);
try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), "CP866"))) {
String line;
while ((line = br.readLine()) != null) {
String low = line.toLowerCase();
if (low.contains("spotify.exe") || low.contains("yandexmusic.exe") || low.contains("aimp.exe") || low.contains("chrome.exe") || low.contains("yandex.exe")) {
int lastComma = line.lastIndexOf(',');
if (lastComma > 0 && lastComma < line.length() - 2) {
String title = line.substring(lastComma + 1).replace(quote, "").trim();
if (!title.isEmpty() && !title.equalsIgnoreCase("N/A") && !title.equalsIgnoreCase("Н/Д")
&& !title.equalsIgnoreCase("Spotify") && !title.equalsIgnoreCase("Spotify Free")
&& !title.equalsIgnoreCase("Яндекс Музыка") && !title.contains("Minecraft")) {
return title.replace(" - YouTube", "").replace(" - Google Chrome", "").replace(" — Яндекс Музыка", "");
}
}
}
}
}
} catch (Exception ignored) {}
return "";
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
ctx.getMatrices().pushMatrix();
float scale = 0.82f;
ctx.getMatrices().translate((float) x, y + 0.5f);
ctx.getMatrices().scale(scale, scale);
int glowCol = SunModels3D.withAlpha(45, color);
if (centered) {
int w = client.textRenderer.getWidth(text);
ctx.drawText(client.textRenderer, text, -w / 2, 1, glowCol, false);
ctx.drawText(client.textRenderer, text, -w / 2, 0, color, false);
} else {
ctx.drawText(client.textRenderer, text, 0, 1, glowCol, false);
ctx.drawText(client.textRenderer, text, 0, 0, color, false);
}
ctx.getMatrices().popMatrix();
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

                renderRisingHandWithLogo(ctx, cx, cy + 28, elapsed, accent, alphaMul);

                int titleY = cy - 82 + (int) ((1.0f - fadeIn) * 14);
                drawCleanText(ctx, this.client, "Здравствуйте, юзер!", cx, titleY, SunModels3D.withAlpha(textA, 0xFFFFFFFF), true);

                int barW = 190, barH = 5;
                int bx = cx - barW / 2, by = cy + 82;
                drawSmoothRect(ctx, bx, by, barW, barH, 3, SunModels3D.withAlpha(textA, 0x1A1B26));
                float prog = Math.min(1.0f, elapsed / 3350.0f);
                int fillW = Math.max(8, (int) (barW * prog));
                drawSmoothRect(ctx, bx, by, fillW, barH, 3, SunModels3D.withAlpha(textA, accent));
                drawSmoothRect(ctx, bx + fillW - 4, by - 1, 8, barH + 2, 3, SunModels3D.withAlpha(textA, 0xFFFFFFFF));
                return;
            }

            if (cfg.bgIndex == 5) {
                renderRisingHandWithLogo(ctx, cx, cy + 52, elapsed, accent, 1.0f);
            }

            int topY = cy - 96;
            SunModels3D.drawPlayerBadge2D(ctx, cx - 18, topY - 40, 36, accent);
            drawCleanText(ctx, this.client, "SUN VISUALS", cx, topY + 4, 0xFFFFFFFF, true);

            int btnW = 186, btnH = 24;
            int btnX = cx - btnW / 2, btnY = topY + 24;

            drawCsMenuBtn(ctx, btnX, btnY, btnW, btnH, "Одиночная игра", mouseX, mouseY, accent);
            drawCsMenuBtn(ctx, btnX, btnY + 28, btnW, btnH, "Сетевая игра", mouseX, mouseY, accent);
            drawCsMenuBtn(ctx, btnX, btnY + 56, btnW, btnH, "Настройки", mouseX, mouseY, accent);
            drawCsMenuBtn(ctx, btnX, btnY + 84, btnW, btnH, "Выйти из игры", mouseX, mouseY, accent);

            drawCsMenuBtn(ctx, 14, h - 32, 182, 22, "Фон: " + BG_NAMES[cfg.bgIndex], mouseX, mouseY, accent);
            drawCsMenuBtn(ctx, w - 196, h - 32, 182, 22, "Тема: " + (cfg.themeMode == 2 ? "Rainbow" : (cfg.themeMode == 1 ? "Custom" : PRESET_NAMES[cfg.presetIndex])), mouseX, mouseY, accent);
        }

        private void renderRisingHandWithLogo(DrawContext ctx, int cx, int baseY, long elapsed, int accent, float alphaMul) {
            float rise = Math.min(1.0f, elapsed / 1400.0f);
            float ease = (1.0f - (float) Math.pow(1.0f - rise, 3.0)) * alphaMul;
            int liftOffset = (int) ((1.0f - Math.min(1.0f, elapsed / 1400.0f)) * 95);
            int hy = baseY + liftOffset;

            drawSmoothRect(ctx, cx - 44, hy - 44, 88, 88, 44, SunModels3D.withAlpha((int) (ease * 55), accent));

            int handFill = SunModels3D.withAlpha((int) (ease * 235), 0x161823);
            int handEdge = SunModels3D.withAlpha((int) (ease * 180), accent);

            drawSmoothRect(ctx, cx - 10, hy + 34, 20, 48, 8, handFill);
            drawSmoothRect(ctx, cx - 22, hy + 14, 44, 26, 11, handFill);
            ctx.fill(cx - 21, hy + 38, cx + 21, hy + 39, handEdge);

            drawSmoothRect(ctx, cx - 32, hy + 8, 12, 18, 6, handFill);
            drawSmoothRect(ctx, cx - 22, hy + 2, 9, 16, 4, handFill);
            drawSmoothRect(ctx, cx - 10, hy - 1, 9, 18, 4, handFill);
            drawSmoothRect(ctx, cx + 2, hy + 1, 9, 16, 4, handFill);
            drawSmoothRect(ctx, cx + 14, hy + 5, 9, 14, 4, handFill);

            double t = System.currentTimeMillis() / 1000.0;
            int logoY = hy - 22 + (int) (Math.sin(t * 2.4) * 4);
            double rot = t * 1.8;

            for (int i = 0; i < 24; i++) {
                double a = rot + (Math.PI * 2 * i) / 24.0;
                int ox = cx + (int) (Math.cos(a) * 28);
                int oy = logoY + (int) (Math.sin(a) * 9);
                ctx.fill(ox - 1, oy - 1, ox + 1, oy + 1, SunModels3D.withAlpha((int) (ease * 170), (i % 3 == 0) ? 0xFFFFFFFF : accent));
            }

            float spinScale = (float) Math.abs(Math.cos(rot * 0.85));
            int badgeW = Math.max(8, (int) (26 * spinScale));
            int badgeH = 26;
            drawSmoothRect(ctx, cx - badgeW / 2 - 2, logoY - badgeH / 2 - 2, badgeW + 4, badgeH + 4, 8, SunModels3D.withAlpha((int) (ease * 80), accent));
            drawSmoothRect(ctx, cx - badgeW / 2, logoY - badgeH / 2, badgeW, badgeH, 7, SunModels3D.withAlpha((int) (ease * 245), 0x0E1018));
            if (badgeW >= 12) {
                SunModels3D.drawPlayerBadge2D(ctx, cx - badgeW / 2 + 3, logoY - badgeH / 2 + 3, Math.min(badgeW - 6, 20), accent);
            }
        }

        private void drawCsMenuBtn(DrawContext ctx, int x, int y, int w, int h, String text, int mx, int my, int accent) {
            boolean hovered = mx >= x && mx <= x + w && my >= y && my <= y + h;
            drawSmoothRect(ctx, x, y, w, h, 10, hovered ? 0xEA1C1D2A : 0xC80E0F16);
            if (hovered) ctx.fill(x + 10, y + h - 1, x + w - 10, y + h, accent);
            drawCleanText(ctx, this.client, text, x + w / 2, y + (h - 7) / 2, hovered ? accent : 0xFFE2E8F0, true);
        }

        private void renderAnimatedBackground(DrawContext ctx, int w, int h, int accent) {
            ctx.fill(0, 0, w, h, 0xFF07080C);
            long t = System.currentTimeMillis();

            switch (cfg.bgIndex) {
                case 0, 5 -> {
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
            int btnW = 186, btnH = 24, btnX = w / 2 - btnW / 2, btnY = h / 2 - 96 + 24;

if (inBox(mx, my, btnX, btnY, btnW, btnH)) { this.client.setScreen(new SelectWorldScreen(this)); return true; }
if (inBox(mx, my, btnX, btnY + 28, btnW, btnH)) { this.client.setScreen(new MultiplayerScreen(this)); return true; }
if (inBox(mx, my, btnX, btnY + 56, btnW, btnH)) { this.client.setScreen(new OptionsScreen(this, this.client.options)); return true; }
if (inBox(mx, my, btnX, btnY + 84, btnW, btnH)) { this.client.scheduleStop(); return true; }
if (inBox(mx, my, 14, h - 32, 182, 22)) { cfg.bgIndex = (cfg.bgIndex + 1) % BG_NAMES.length; saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, w - 196, h - 32, 182, 22)) {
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
"Visuals", "Atmosphere", "Misc", "Cosmetics", "Kill Effects", "Themes", "Configs"
};
private static final String[] TAB_GROUPS = {
"ОСНОВНОЕ", "ОСНОВНОЕ", "ОСНОВНОЕ", "ПЕРСОНАЖ", "ПЕРСОНАЖ", "СИСТЕМА", "СИСТЕМА"
};
private String searchQuery = "";
private boolean typingSearch = false;
private boolean editingAutoGg = false;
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
int w = 516;
int h = 342;
int x = (this.width - w) / 2;
int y = (this.height - h) / 2;
drawSmoothRect(ctx, x - 2, y - 2, w + 4, h + 4, 16, SunModels3D.withAlpha(65, accent));
drawSmoothRect(ctx, x, y, w, h, 14, 0xF4101117);
int sideW = 124;
drawSmoothRect(ctx, x + 6, y + 6, sideW, h - 12, 11, 0xFF15161F);
SunModels3D.drawPlayerBadge2D(ctx, x + 14, y + 14, 16, accent);
drawCleanText(ctx, this.client, "SunVisuals", x + 36, y + 18, 0xFFFFFFFF, false);
int searchY = y + 38;
drawSmoothRect(ctx, x + 12, searchY, sideW - 12, 18, 7, typingSearch ? 0xFF232533 : 0xFF1B1D28);
String sText = searchQuery.isEmpty() ? (typingSearch ? "|" : "Поиск...") : (searchQuery + (typingSearch ? "|" : ""));
drawCleanText(ctx, this.client, sText, x + 18, searchY + 5, searchQuery.isEmpty() ? 0xFF64748B : 0xFFFFFFFF, false);
int curY = y + 62;
String lastGroup = "";
for (int i = 0; i < TABS.length; i++) {
if (!TAB_GROUPS[i].equals(lastGroup)) {
lastGroup = TAB_GROUPS[i];
drawCleanText(ctx, this.client, lastGroup, x + 14, curY, 0xFF475569, false);
curY += 10;
}
boolean selected = (activeTab == i);
boolean hovered = inBox(mouseX, mouseY, x + 11, curY, sideW - 10, 18);
if (selected || hovered) {
drawSmoothRect(ctx, x + 11, curY, sideW - 10, 18, 7, selected ? 0xFF222434 : 0xFF1A1B26);
}
if (selected) ctx.fill(x + 11, curY + 4, x + 13, curY + 14, accent);
drawCleanText(ctx, this.client, TABS[i], x + 19, curY + 5, selected ? accent : 0xFFCBD5E1, false);
curY += 20;
}
int profY = y + h - 36;
drawSmoothRect(ctx, x + 11, profY, sideW - 10, 26, 8, 0xFF1A1B26);
SunModels3D.drawPlayerBadge2D(ctx, x + 15, profY + 5, 16, accent);
String pName = (this.client != null && this.client.player != null) ? this.client.player.getName().getString() : "User";
drawCleanText(ctx, this.client, this.textRenderer.trimToWidth(pName, 64), x + 35, profY + 5, 0xFFFFFFFF, false);
drawCleanText(ctx, this.client, "Cfg: " + activeProfileName, x + 35, profY + 15, accent, false);
int contentX = x + sideW + 14;
int contentY = y + 14;
int contentW = w - sideW - 22;
drawCleanText(ctx, this.client, "Главная  >  " + TABS[activeTab], contentX, contentY + 2, 0xFFCBD5E1, false);
int pillW = 54;
int pillX = contentX + contentW - pillW;
drawSmoothRect(ctx, pillX, contentY - 2, pillW, 16, 8, 0xFF1D1E29);
drawSmoothRect(ctx, pillX + 3, contentY + 1, 10, 10, 5, 0xFFF59E0B);
drawSmoothRect(ctx, pillX + 16, contentY + 1, 10, 10, 5, 0xFFF43F5E);
drawSmoothRect(ctx, pillX + 29, contentY + 1, 10, 10, 5, 0xFFA855F7);
drawSmoothRect(ctx, pillX + 41, contentY + 1, 10, 10, 5, Color.HSBtoRGB((System.currentTimeMillis() % 3000L) / 3000f, 0.8f, 1f) | 0xFF000000);
ctx.fill(contentX, contentY + 18, contentX + contentW, contentY + 19, 0xFF1E202B);
int areaY = contentY + 24;
int areaH = h - 44;
switch (activeTab) {
case 0 -> renderVisualsColumns(ctx, contentX, areaY, contentW, areaH, mouseX, mouseY, accent);
case 1 -> renderAtmosphereColumns(ctx, contentX, areaY, contentW, areaH, mouseX, mouseY, accent);
case 2 -> renderMiscColumns(ctx, contentX, areaY, contentW, areaH, mouseX, mouseY, accent);
case 3 -> renderSingleCosmeticsModule(ctx, contentX, areaY, contentW, areaH, mouseX, mouseY, accent);
case 4 -> renderSingleKillEffectsModule(ctx, contentX, areaY, contentW, areaH, mouseX, mouseY, accent);
case 5 -> renderThemesColumns(ctx, contentX, areaY, contentW, areaH, mouseX, mouseY, accent);
case 6 -> renderConfigsColumns(ctx, contentX, areaY, contentW, areaH, mouseX, mouseY, accent);
}
super.render(ctx, mouseX, mouseY, delta);
}
private void renderVisualsColumns(DrawContext ctx, int x, int y, int w, int h, int mx, int my, int accent) {
int gap = 8;
int colW = (w - gap) / 2;
drawSmoothRect(ctx, x, y, colW, h, 10, 0xFF14151E);
drawSmoothRect(ctx, x + colW + gap, y, colW, h, 10, 0xFF14151E);
drawCleanText(ctx, this.client, "ИНТЕРФЕЙС (HUD)", x + 8, y + 7, accent, false);
drawCleanText(ctx, this.client, "МИР И ПОГОДА", x + colW + gap + 8, y + 7, accent, false);
String[] leftNames = {"Watermark (По центру)", "Target HUD", "Keystrokes + CPS", "Custom Crosshair", "Hit Markers"};
boolean[] leftVals = {cfg.watermark, cfg.targetHud, cfg.keystrokes, cfg.customCrosshair, cfg.hitMarkers};
String[] rightNames = {"NameTag Badge (Свой)", "3D Jump Circles", "Neon Trails", "3D China Hat", "Orbit Aura Rings"};
boolean[] rightVals = {cfg.nameBadge, cfg.jumpCircles, cfg.playerTrails, cfg.chinaHat, cfg.auraRings};
for (int i = 0; i < 5; i++) {
int ry = y + 22 + i * 23;
drawGridModuleCard(ctx, x + 6, ry, colW - 12, leftNames[i], leftVals[i], mx, my, accent);
drawGridModuleCard(ctx, x + colW + gap + 6, ry, colW - 12, rightNames[i], rightVals[i], mx, my, accent);
}
int botY = y + 142;
drawSubSlider(ctx, x + 6, botY, colW - 12, "Размер прицела", cfg.crosshairSize + " px", (cfg.crosshairSize - 2) / 10.0f, accent);
drawCycleRow(ctx, x + colW + gap + 6, botY, colW - 12, "Погода (Дождь/Снег/Сакура)", VISUAL_WEATHER[cfg.visualWeatherType], mx, my, accent);
drawCycleRow(ctx, x + 6, botY + 26, colW - 12, "Плеер в Watermark", cfg.watermarkMusic ? "Вкл" : "Выкл", mx, my, accent);
drawSubSlider(ctx, x + colW + gap + 6, botY + 26, colW - 12, "Радиус Jump Circles", String.format("%.1f м", cfg.jumpCircleRadius), (cfg.jumpCircleRadius - 0.8f) / 1.8f, accent);
drawCycleRow(ctx, x + 6, botY + 50, colW - 12, "Счётчик CPS", cfg.keystrokesCps ? "Вкл" : "Выкл", mx, my, accent);
drawSubSlider(ctx, x + colW + gap + 6, botY + 50, colW - 12, "Длина шлейфа (Trails)", String.format("%.1f с", cfg.trailLength), (cfg.trailLength - 0.3f) / 1.5f, accent);
}
private void renderAtmosphereColumns(DrawContext ctx, int x, int y, int w, int h, int mx, int my, int accent) {
int gap = 8;
int colW = (w - gap) / 2;
drawSmoothRect(ctx, x, y, colW, h, 10, 0xFF14151E);
drawSmoothRect(ctx, x + colW + gap, y, colW, h, 10, 0xFF14151E);
drawCleanText(ctx, this.client, "НЕБО И ТУМАН", x + 8, y + 7, accent, false);
drawCleanText(ctx, this.client, "НАСТОЯЩАЯ ПРИРОДА", x + colW + gap + 8, y + 7, accent, false);
drawGridModuleCard(ctx, x + 6, y + 22, colW - 12, "Atmosphere Engine", cfg.atmosphereEnabled, mx, my, accent);
drawGridModuleCard(ctx, x + 6, y + 46, colW - 12, "Цвет неба (Sky Tint)", cfg.skyTint, mx, my, accent);
drawSubSlider(ctx, x + 6, y + 72, colW - 12, "Оттенок неба", (int) (cfg.skyHue * 360) + "°", cfg.skyHue, Color.HSBtoRGB(cfg.skyHue, 0.8f, 1f) | 0xFF000000);
drawSubSlider(ctx, x + 6, y + 98, colW - 12, "Яркость неба", (int) (cfg.skyAlpha * 100) + "%", cfg.skyAlpha / 0.6f, accent);
drawGridModuleCard(ctx, x + 6, y + 126, colW - 12, "Атмосферный туман (Fog)", cfg.fogEnabled, mx, my, accent);
drawSubSlider(ctx, x + 6, y + 152, colW - 12, "Оттенок тумана", (int) (cfg.fogHue * 360) + "°", cfg.fogHue, Color.HSBtoRGB(cfg.fogHue, 0.7f, 1f) | 0xFF000000);
drawSubSlider(ctx, x + 6, y + 178, colW - 12, "Плотность тумана", (int) (cfg.fogAlpha * 100) + "%", cfg.fogAlpha / 0.5f, accent);
drawGridModuleCard(ctx, x + colW + gap + 6, y + 22, colW - 12, "Настоящий Снег (Снежинки)", cfg.realSnow, mx, my, accent);
drawGridModuleCard(ctx, x + colW + gap + 6, y + 46, colW - 12, "Живая Трава / Споры у земли", cfg.realGrassSpores, mx, my, accent);
drawGridModuleCard(ctx, x + colW + gap + 6, y + 70, colW - 12, "Ливень с брызгами от земли", cfg.realRainSplashes, mx, my, accent);
drawGridModuleCard(ctx, x + colW + gap + 6, y + 94, colW - 12, "Fullbright (Светло)", cfg.fullbright, mx, my, accent);
drawCycleRow(ctx, x + colW + gap + 6, y + 120, colW - 12, "Время суток", TIME_NAMES[cfg.timePreset], mx, my, accent);
}
private void renderMiscColumns(DrawContext ctx, int x, int y, int w, int h, int mx, int my, int accent) {
int gap = 8;
int colW = (w - gap) / 2;
drawSmoothRect(ctx, x, y, colW, h, 10, 0xFF14151E);
drawSmoothRect(ctx, x + colW + gap, y, colW, h, 10, 0xFF14151E);
drawCleanText(ctx, this.client, "ИГРОВЫЕ УТИЛИТЫ", x + 8, y + 7, accent, false);
drawCleanText(ctx, this.client, "ЗВУКИ И ОПТИМИЗАЦИЯ", x + colW + gap + 8, y + 7, accent, false);
String[] leftNames = {"AutoSprint", "AutoGG После Килла", "Damage Indicator", "Hit Particles", "Entity ESP"};
boolean[] leftVals = {cfg.autoSprint, cfg.autoGgEnabled, cfg.damageIndicator, cfg.hitParticles, cfg.entityEsp};
String[] rightNames = {"Оптимизация 3D (FPS+)", "Оптимизация частиц", "Low Fire", "No HurtCam", "Кастом Меню"};
boolean[] rightVals = {cfg.optimizeVisuals, cfg.optimizeParticles, cfg.lowFire, cfg.noHurtCam, cfg.customMenu};
for (int i = 0; i < 5; i++) {
int ry = y + 22 + i * 23;
drawGridModuleCard(ctx, x + 6, ry, colW - 12, leftNames[i], leftVals[i], mx, my, accent);
drawGridModuleCard(ctx, x + colW + gap + 6, ry, colW - 12, rightNames[i], rightVals[i], mx, my, accent);
}
int botY = y + 142;
drawCycleRow(ctx, x + 6, botY, colW - 12, "AI-Маскот", AI_PET_NAMES[cfg.aiPetType], mx, my, accent);
drawCycleRow(ctx, x + colW + gap + 6, botY, colW - 12, "Hit Sound", HIT_SOUNDS[cfg.hitSoundType], mx, my, accent);
drawCycleRow(ctx, x + 6, botY + 24, colW - 12, "Текст AutoGG", cfg.autoGgText + (editingAutoGg ? "|" : ""), mx, my, accent);
drawCycleRow(ctx, x + colW + gap + 6, botY + 24, colW - 12, "Kill Sound", KILL_SOUNDS[cfg.killSoundType], mx, my, accent);
drawSubSlider(ctx, x + 6, botY + 48, colW - 12, "Количество искр удара", String.valueOf(cfg.particleCount), (cfg.particleCount - 4) / 28.0f, accent);
drawSubSlider(ctx, x + colW + gap + 6, botY + 48, colW - 12, "Громкость звуков", (int) (cfg.soundVolume * 100) + "%", cfg.soundVolume, accent);
}
private void renderSingleCosmeticsModule(DrawContext ctx, int x, int y, int w, int h, int mx, int my, int accent) {
drawSmoothRect(ctx, x, y, w, h, 10, 0xFF14151E);
drawGridModuleCard(ctx, x + 8, y + 8, w - 16, "3D Cosmetics Studio (Единый модуль на игрока)", cfg.cosmeticsEnabled, mx, my, accent);
int ry = y + 36;
drawCycleRow(ctx, x + 10, ry, w - 20, "1. Модель Крыльев (15 шт)", SunModels3D.WING_NAMES[cfg.wingType], mx, my, accent);
drawTextureAndColorBar(ctx, x + 14, ry + 21, w - 28, cfg.wingTexture, cfg.wingColorMode, cfg.wingCustomColor, accent);
ry += 44;
drawCycleRow(ctx, x + 10, ry, w - 20, "2. Модель Шляпы (15 шт)", SunModels3D.HAT_NAMES[cfg.hatType], mx, my, accent);
drawTextureAndColorBar(ctx, x + 14, ry + 21, w - 28, cfg.hatTexture, cfg.hatColorMode, cfg.hatCustomColor, accent);
ry += 44;
drawCycleRow(ctx, x + 10, ry, w - 20, "3. Модель Плаща (15 шт)", SunModels3D.CAPE_NAMES[cfg.capeType], mx, my, accent);
drawTextureAndColorBar(ctx, x + 14, ry + 21, w - 28, cfg.capeTexture, cfg.capeColorMode, cfg.capeCustomColor, accent);
ry += 44;
drawCycleRow(ctx, x + 10, ry, w - 20, "4. Питомец на плечо (8 шт)", SunModels3D.PET_NAMES[cfg.petType], mx, my, accent);
drawTextureAndColorBar(ctx, x + 14, ry + 21, w - 28, cfg.petTexture, cfg.petColorMode, cfg.petCustomColor, accent);
drawSubSlider(ctx, x + 10, ry + 44, w - 20, "Общий размер 3D-моделей", String.format("%.1fx", cfg.cosmeticScale), (cfg.cosmeticScale - 0.6f) / 0.8f, accent);
}
private void renderSingleKillEffectsModule(DrawContext ctx, int x, int y, int w, int h, int mx, int my, int accent) {
drawSmoothRect(ctx, x, y, w, h, 10, 0xFF14151E);
drawGridModuleCard(ctx, x + 8, y + 8, w - 16, "Shader 3D Kill Effects (Единый модуль эффектов)", cfg.killEffectType > 0, mx, my, accent);
drawCycleRow(ctx, x + 10, y + 36, w - 20, "Выбранный 3D-эффект (14 шт)", SunModels3D.KILL_EFFECT_NAMES[cfg.killEffectType], mx, my, accent);
drawTextureAndColorBar(ctx, x + 14, y + 58, w - 28, -1, cfg.killEffectColorMode, cfg.killEffectCustomColor, accent);
drawSubSlider(ctx, x + 10, y + 80, w - 20, "Масштаб 3D-анимации", String.format("%.1fx", cfg.killEffectScale), (cfg.killEffectScale - 0.7f) / 1.1f, accent);
drawCycleRow(ctx, x + 10, y + 106, w - 20, "Предпросмотр в мире перед собой", "[Запустить 3D-тест]", mx, my, accent);
drawSmoothRect(ctx, x + 10, y + 132, w - 20, 72, 9, 0xFF101118);
drawCleanText(ctx, this.client, "Механика выбранного эффекта:", x + 18, y + 140, accent, false);
String desc = switch (cfg.killEffectType) {
case 1 -> "В силуэт противника летят 3 объёмных 3D-копья, пробивают его и выбивают кровь.";
case 2 -> "Открывается чёрная дыра с двойным диском, затягивающая частицы внутрь.";
case 3 -> "С неба бьют 4 молнии, и тело рассыпается в хлопья тлеющего пепла.";
case 7 -> "Лазер наведения и мощный орбитальный плазменный столб с неба.";
case 10 -> "Из разлома в полу вырываются 6 цепей бездны и утаскивают убитого под пол.";
case 11 -> "Противник уходит под пол, и на его месте вырастает цветущая сакура.";
default -> "Крупная 3D-анимация частиц и лучей на месте убийства противника.";
};
drawCleanText(ctx, this.client, this.textRenderer.trimToWidth(desc, w - 36), x + 18, y + 156, 0xFFE2E8F0, false);
drawCleanText(ctx, this.client, "Нажми [Запустить 3D-тест], чтобы увидеть анимацию прямо перед собой!", x + 18, y + 174, 0xFF64748B, false);
}
private void renderThemesColumns(DrawContext ctx, int x, int y, int w, int h, int mx, int my, int accent) {
drawSmoothRect(ctx, x, y, w, h, 10, 0xFF14151E);
String modeLabel = cfg.themeMode == 2 ? "Rainbow RGB" : (cfg.themeMode == 1 ? "Custom Hue" : PRESET_NAMES[cfg.presetIndex]);
drawCycleRow(ctx, x + 10, y + 10, w - 20, "Палитра интерфейса", modeLabel, mx, my, accent);
drawSubSlider(ctx, x + 10, y + 36, w - 20, "Свой оттенок (Hue)", (int) (cfg.customHue * 360) + "°", cfg.customHue, accent);
drawCycleRow(ctx, x + 10, y + 66, w - 20, "Фон главного меню", BG_NAMES[cfg.bgIndex], mx, my, accent);
drawGridModuleCard(ctx, x + 10, y + 94, w - 20, "Кастомная загрузка с рукой и лого (Здравствуйте, юзер!)", cfg.customMenu, mx, my, accent);
}
private void renderConfigsColumns(DrawContext ctx, int x, int y, int w, int h, int mx, int my, int accent) {
drawSmoothRect(ctx, x, y, w, h, 10, 0xFF14151E);
drawCleanText(ctx, this.client, "Активный конфиг: " + activeProfileName, x + 10, y + 10, accent, false);
drawSmoothRect(ctx, x + 10, y + 26, w - 105, 22, 7, editingConfigName ? 0xFF232533 : 0xFF191B26);
drawCleanText(ctx, this.client, "Имя: " + newConfigName + (editingConfigName ? "|" : ""), x + 18, y + 33, 0xFFFFFFFF, false);
drawSmoothRect(ctx, x + w - 90, y + 26, 80, 22, 7, accent);
drawCleanText(ctx, this.client, "Создать", x + w - 50, y + 33, 0xFF000000, true);
int listY = y + 56;
File[] files = PROFILES_DIR.listFiles((dir, name) -> name.endsWith(".json"));
if (files == null || files.length == 0) {
drawCleanText(ctx, this.client, "Нет сохранённых профилей. Нажми 'Создать'.", x + 10, listY + 6, 0xFF64748B, false);
} else {
for (int i = 0; i < Math.min(6, files.length); i++) {
String pName = files[i].getName().replace(".json", "");
drawSmoothRect(ctx, x + 10, listY, w - 20, 24, 7, 0xFF191B26);
drawCleanText(ctx, this.client, pName, x + 18, listY + 8, pName.equals(activeProfileName) ? accent : 0xFFFFFFFF, false);
drawSmoothRect(ctx, x + w - 120, listY + 3, 50, 18, 6, 0xFF232536);
drawCleanText(ctx, this.client, "Load", x + w - 95, listY + 8, 0xFF38BDF8, true);
drawSmoothRect(ctx, x + w - 65, listY + 3, 50, 18, 6, 0xFF232536);
drawCleanText(ctx, this.client, "Save", x + w - 40, listY + 8, 0xFF10B981, true);
listY += 28;
}
}
}
private void drawGridModuleCard(DrawContext ctx, int x, int y, int w, String label, boolean state, int mx, int my, int accent) {
boolean hov = inBox(mx, my, x, y, w, 20);
drawSmoothRect(ctx, x, y, w, 20, 7, hov ? 0xFF202230 : 0xFF191B26);
drawCleanText(ctx, this.client, this.textRenderer.trimToWidth(label, w - 26), x + 7, y + 6, state ? 0xFFFFFFFF : 0xFF94A3B8, false);
drawSmoothRect(ctx, x + w - 16, y + 4, 12, 12, 5, state ? accent : 0xFF262838);
}
private void drawCycleRow(DrawContext ctx, int x, int y, int w, String label, String val, int mx, int my, int accent) {
boolean hov = inBox(mx, my, x, y, w, 20);
if (hov) drawSmoothRect(ctx, x - 2, y - 1, w + 4, 21, 7, 0xFF1D1F2C);
drawCleanText(ctx, this.client, label, x + 2, y + 6, 0xFFE2E8F0, false);
int vw = (int) (this.textRenderer.getWidth(val) * 0.82f);
drawCleanText(ctx, this.client, val, x + w - vw - 2, y + 6, accent, false);
}
private void drawTextureAndColorBar(DrawContext ctx, int x, int y, int w, int texIdx, int colMode, int customCol, int accent) {
if (texIdx >= 0) {
drawCleanText(ctx, this.client, "Текстура: " + SunModels3D.TEXTURE_STYLES[texIdx], x, y + 4, 0xFF38BDF8, false);
} else {
drawCleanText(ctx, this.client, "Режим цвета:", x, y + 4, 0xFF94A3B8, false);
}
drawCleanText(ctx, this.client, COLOR_MODES[colMode], x + 115, y + 4, accent, false);
int sx = x + w - (SWATCH_COLORS.length * 13);
for (int i = 0; i < SWATCH_COLORS.length; i++) {
int c = SWATCH_COLORS[i];
drawSmoothRect(ctx, sx + i * 13, y + 2, 10, 10, 4, c);
if (colMode == 1 && customCol == c) ctx.fill(sx + i * 13 + 3, y + 5, sx + i * 13 + 7, y + 9, 0xFF000000);
}
}
private void drawSubSlider(DrawContext ctx, int x, int y, int w, String label, String val, float ratio, int accent) {
ratio = MathHelper.clamp(ratio, 0f, 1f);
drawCleanText(ctx, this.client, label, x + 2, y + 2, 0xFFCBD5E1, false);
int vw = (int) (this.textRenderer.getWidth(val) * 0.82f);
drawCleanText(ctx, this.client, val, x + w - vw - 2, y + 2, accent, false);
int by = y + 14, bw = w - 4;
drawSmoothRect(ctx, x + 2, by, bw, 4, 2, 0xFF252736);
int fw = Math.max(4, (int) (bw * ratio));
drawSmoothRect(ctx, x + 2, by, fw, 4, 2, accent);
drawSmoothRect(ctx, x + 2 + fw - 4, by - 2, 8, 8, 4, 0xFFFFFFFF);
}
@Override
public boolean mouseClicked(Click click, boolean doubled) {
if (click.button() != 0) return super.mouseClicked(click, doubled);
double mx = click.x(), my = click.y();
int w = 516, h = 342;
int x = (this.width - w) / 2, y = (this.height - h) / 2;
int sideW = 124;
int contentX = x + sideW + 14;
int contentY = y + 14;
int contentW = w - sideW - 22;
int areaY = contentY + 24;
int gap = 8;
int colW = (contentW - gap) / 2;
editingAutoGg = false;
editingConfigName = false;
if (cfg.targetHud && inBox(mx, my, cfg.hudX, cfg.hudY, 162, 46)) {
draggingHud = true; dragOffsetX = (int) mx - cfg.hudX; dragOffsetY = (int) my - cfg.hudY; return true;
}
if (cfg.keystrokes && inBox(mx, my, cfg.keysX, cfg.keysY, 75, 90)) {
draggingKeys = true; dragOffsetX = (int) mx - cfg.keysX; dragOffsetY = (int) my - cfg.keysY; return true;
}
typingSearch = inBox(mx, my, x + 12, y + 38, sideW - 12, 18);
int curY = y + 62;
String lastGroup = "";
for (int i = 0; i < TABS.length; i++) {
if (!TAB_GROUPS[i].equals(lastGroup)) { lastGroup = TAB_GROUPS[i]; curY += 10; }
if (inBox(mx, my, x + 11, curY, sideW - 10, 18)) {
activeTab = i; return true;
}
curY += 20;
}
int pillX = contentX + contentW - 54;
if (inBox(mx, my, pillX, contentY - 2, 54, 16)) {
if (mx < pillX + 14) { cfg.themeMode = 0; cfg.presetIndex = 0; }
else if (mx < pillX + 27) { cfg.themeMode = 0; cfg.presetIndex = 1; }
else if (mx < pillX + 40) { cfg.themeMode = 0; cfg.presetIndex = 2; }
else { cfg.themeMode = 2; }
saveConfig(MAIN_CONFIG_FILE); return true;
}
switch (activeTab) {
case 0 -> {
for (int i = 0; i < 5; i++) {
int ry = areaY + 22 + i * 23;
if (inBox(mx, my, contentX + 6, ry, colW - 12, 20)) {
switch (i) {
case 0 -> cfg.watermark = !cfg.watermark;
case 1 -> cfg.targetHud = !cfg.targetHud;
case 2 -> cfg.keystrokes = !cfg.keystrokes;
case 3 -> cfg.customCrosshair = !cfg.customCrosshair;
case 4 -> cfg.hitMarkers = !cfg.hitMarkers;
}
saveConfig(MAIN_CONFIG_FILE); return true;
}
if (inBox(mx, my, contentX + colW + gap + 6, ry, colW - 12, 20)) {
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
int botY = areaY + 142;
if (inBox(mx, my, contentX + 6, botY, colW - 12, 22)) {
float r = MathHelper.clamp((float) (mx - (contentX + 6)) / (colW - 12), 0f, 1f);
cfg.crosshairSize = 2 + Math.round(r * 10); saveConfig(MAIN_CONFIG_FILE); return true;
}
if (inBox(mx, my, contentX + colW + gap + 6, botY, colW - 12, 20)) {
cfg.visualWeatherType = (cfg.visualWeatherType + 1) % VISUAL_WEATHER.length; saveConfig(MAIN_CONFIG_FILE); return true;
}
if (inBox(mx, my, contentX + 6, botY + 26, colW - 12, 20)) {
cfg.watermarkMusic = !cfg.watermarkMusic; saveConfig(MAIN_CONFIG_FILE); return true;
}
if (inBox(mx, my, contentX + colW + gap + 6, botY + 26, colW - 12, 22)) {
float r = MathHelper.clamp((float) (mx - (contentX + colW + gap + 6)) / (colW - 12), 0f, 1f);
cfg.jumpCircleRadius = 0.8f + r * 1.8f; saveConfig(MAIN_CONFIG_FILE); return true;
}
if (inBox(mx, my, contentX + 6, botY + 50, colW - 12, 20)) {
cfg.keystrokesCps = !cfg.keystrokesCps; saveConfig(MAIN_CONFIG_FILE); return true;
}
if (inBox(mx, my, contentX + colW + gap + 6, botY + 50, colW - 12, 22)) {
float r = MathHelper.clamp((float) (mx - (contentX + colW + gap + 6)) / (colW - 12), 0f, 1f);
cfg.trailLength = 0.3f + r * 1.5f; saveConfig(MAIN_CONFIG_FILE); return true;
}
}
case 1 -> {
if (inBox(mx, my, contentX + 6, areaY + 22, colW - 12, 20)) { cfg.atmosphereEnabled = !cfg.atmosphereEnabled; saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, contentX + 6, areaY + 46, colW - 12, 20)) { cfg.skyTint = !cfg.skyTint; saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, contentX + 6, areaY + 72, colW - 12, 22)) {
cfg.skyHue = MathHelper.clamp((float) (mx - (contentX + 6)) / (colW - 12), 0f, 1f); saveConfig(MAIN_CONFIG_FILE); return true;
}
if (inBox(mx, my, contentX + 6, areaY + 98, colW - 12, 22)) {
cfg.skyAlpha = MathHelper.clamp((float) (mx - (contentX + 6)) / (colW - 12), 0f, 1f) * 0.6f; saveConfig(MAIN_CONFIG_FILE); return true;
}
if (inBox(mx, my, contentX + 6, areaY + 126, colW - 12, 20)) { cfg.fogEnabled = !cfg.fogEnabled; saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, contentX + 6, areaY + 152, colW - 12, 22)) {
cfg.fogHue = MathHelper.clamp((float) (mx - (contentX + 6)) / (colW - 12), 0f, 1f); saveConfig(MAIN_CONFIG_FILE); return true;
}
if (inBox(mx, my, contentX + 6, areaY + 178, colW - 12, 22)) {
cfg.fogAlpha = MathHelper.clamp((float) (mx - (contentX + 6)) / (colW - 12), 0f, 1f) * 0.5f; saveConfig(MAIN_CONFIG_FILE); return true;
}
if (inBox(mx, my, contentX + colW + gap + 6, areaY + 22, colW - 12, 20)) { cfg.realSnow = !cfg.realSnow; saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, contentX + colW + gap + 6, areaY + 46, colW - 12, 20)) { cfg.realGrassSpores = !cfg.realGrassSpores; saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, contentX + colW + gap + 6, areaY + 70, colW - 12, 20)) { cfg.realRainSplashes = !cfg.realRainSplashes; saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, contentX + colW + gap + 6, areaY + 94, colW - 12, 20)) { cfg.fullbright = !cfg.fullbright; saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, contentX + colW + gap + 6, areaY + 120, colW - 12, 20)) { cfg.timePreset = (cfg.timePreset + 1) % TIME_NAMES.length; saveConfig(MAIN_CONFIG_FILE); return true; }
}
case 2 -> {
for (int i = 0; i < 5; i++) {
int ry = areaY + 22 + i * 23;
if (inBox(mx, my, contentX + 6, ry, colW - 12, 20)) {
switch (i) {
case 0 -> cfg.autoSprint = !cfg.autoSprint;
case 1 -> cfg.autoGgEnabled = !cfg.autoGgEnabled;
case 2 -> cfg.damageIndicator = !cfg.damageIndicator;
case 3 -> cfg.hitParticles = !cfg.hitParticles;
case 4 -> cfg.entityEsp = !cfg.entityEsp;
}
saveConfig(MAIN_CONFIG_FILE); return true;
}
if (inBox(mx, my, contentX + colW + gap + 6, ry, colW - 12, 20)) {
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
int botY = areaY + 142;
if (inBox(mx, my, contentX + 6, botY, colW - 12, 20)) { cfg.aiPetType = (cfg.aiPetType + 1) % AI_PET_NAMES.length; saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, contentX + colW + gap + 6, botY, colW - 12, 20)) { cfg.hitSoundType = (cfg.hitSoundType + 1) % HIT_SOUNDS.length; playHitSound(this.client); saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, contentX + 6, botY + 24, colW - 12, 20)) { editingAutoGg = true; return true; }
if (inBox(mx, my, contentX + colW + gap + 6, botY + 24, colW - 12, 20)) { cfg.killSoundType = (cfg.killSoundType + 1) % KILL_SOUNDS.length; playKillSound(this.client); saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, contentX + 6, botY + 48, colW - 12, 22)) {
float r = MathHelper.clamp((float) (mx - (contentX + 6)) / (colW - 12), 0f, 1f);
cfg.particleCount = 4 + Math.round(r * 28); saveConfig(MAIN_CONFIG_FILE); return true;
}
if (inBox(mx, my, contentX + colW + gap + 6, botY + 48, colW - 12, 22)) {
cfg.soundVolume = MathHelper.clamp((float) (mx - (contentX + colW + gap + 6)) / (colW - 12), 0f, 1f); saveConfig(MAIN_CONFIG_FILE); return true;
}
}
case 3 -> {
if (inBox(mx, my, contentX + 8, areaY + 8, contentW - 16, 20)) { cfg.cosmeticsEnabled = !cfg.cosmeticsEnabled; saveConfig(MAIN_CONFIG_FILE); return true; }
int ry = areaY + 36;
if (inBox(mx, my, contentX + 10, ry, contentW - 20, 20)) { cfg.wingType = (cfg.wingType + 1) % SunModels3D.WING_NAMES.length; saveConfig(MAIN_CONFIG_FILE); return true; }
if (handleTexAndColorClick(mx, my, contentX + 14, ry + 21, contentW - 28, 1)) { saveConfig(MAIN_CONFIG_FILE); return true; }
ry += 44;
if (inBox(mx, my, contentX + 10, ry, contentW - 20, 20)) { cfg.hatType = (cfg.hatType + 1) % SunModels3D.HAT_NAMES.length; saveConfig(MAIN_CONFIG_FILE); return true; }
if (handleTexAndColorClick(mx, my, contentX + 14, ry + 21, contentW - 28, 2)) { saveConfig(MAIN_CONFIG_FILE); return true; }
ry += 44;
if (inBox(mx, my, contentX + 10, ry, contentW - 20, 20)) { cfg.capeType = (cfg.capeType + 1) % SunModels3D.CAPE_NAMES.length; saveConfig(MAIN_CONFIG_FILE); return true; }
if (handleTexAndColorClick(mx, my, contentX + 14, ry + 21, contentW - 28, 3)) { saveConfig(MAIN_CONFIG_FILE); return true; }
ry += 44;
if (inBox(mx, my, contentX + 10, ry, contentW - 20, 20)) { cfg.petType = (cfg.petType + 1) % SunModels3D.PET_NAMES.length; saveConfig(MAIN_CONFIG_FILE); return true; }
if (handleTexAndColorClick(mx, my, contentX + 14, ry + 21, contentW - 28, 4)) { saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, contentX + 10, ry + 44, contentW - 20, 20)) {
float r = MathHelper.clamp((float) (mx - (contentX + 10)) / (contentW - 20), 0f, 1f);
cfg.cosmeticScale = 0.6f + r * 0.8f; saveConfig(MAIN_CONFIG_FILE); return true;
}
}
case 4 -> {
if (inBox(mx, my, contentX + 8, areaY + 8, contentW - 16, 20)) { cfg.killEffectType = cfg.killEffectType > 0 ? 0 : 10; saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, contentX + 10, areaY + 36, contentW - 20, 20)) { cfg.killEffectType = (cfg.killEffectType + 1) % SunModels3D.KILL_EFFECT_NAMES.length; saveConfig(MAIN_CONFIG_FILE); return true; }
if (handleTexAndColorClick(mx, my, contentX + 14, areaY + 58, contentW - 28
, 5)) { saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, contentX + 10, areaY + 80, contentW - 20, 20)) {
float r = MathHelper.clamp((float) (mx - (contentX + 10)) / (contentW - 20), 0f, 1f);
cfg.killEffectScale = 0.7f + r * 1.1f; saveConfig(MAIN_CONFIG_FILE); return true;
}
if (inBox(mx, my, contentX + 10, areaY + 106, contentW - 20, 20) && this.client != null && this.client.player != null) {
Vec3d pPos = new Vec3d(this.client.player.getX(), this.client.player.getY(), this.client.player.getZ());
Vec3d pos = pPos.add(this.client.player.getRotationVector().multiply(3.2));
int keCol = SunModels3D.resolvePartColor(cfg.killEffectColorMode, cfg.killEffectCustomColor, getAccentColor(), 0.0f);
SunModels3D.killAnims.add(new SunModels3D.KillAnim(
pos.x, this.client.player.getY(), pos.z,
this.client.player.getX(), this.client.player.getY(), this.client.player.getZ(),
1.8f, this.client.player.getYaw(), Math.max(1, cfg.killEffectType), System.currentTimeMillis(), keCol));
return true;
}
}
case 5 -> {
if (inBox(mx, my, contentX + 10, areaY + 10, contentW - 20, 20)) {
if (cfg.themeMode == 0) {
cfg.presetIndex++;
if (cfg.presetIndex >= PRESET_NAMES.length) { cfg.presetIndex = 0; cfg.themeMode = 1; }
} else if (cfg.themeMode == 1) cfg.themeMode = 2;
else cfg.themeMode = 0;
saveConfig(MAIN_CONFIG_FILE); return true;
}
if (inBox(mx, my, contentX + 10, areaY + 36, contentW - 20, 20)) {
cfg.themeMode = 1;
cfg.customHue = MathHelper.clamp((float) (mx - (contentX + 10)) / (contentW - 20), 0f, 1f);
saveConfig(MAIN_CONFIG_FILE); return true;
}
if (inBox(mx, my, contentX + 10, areaY + 66, contentW - 20, 20)) { cfg.bgIndex = (cfg.bgIndex + 1) % BG_NAMES.length; saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, contentX + 10, areaY + 94, contentW - 20, 20)) { cfg.customMenu = !cfg.customMenu; saveConfig(MAIN_CONFIG_FILE); return true; }
}
case 6 -> {
if (inBox(mx, my, contentX + 10, areaY + 26, contentW - 105, 22)) { editingConfigName = true; return true; }
if (inBox(mx, my, contentX + contentW - 90, areaY + 26, 80, 22)) {
String clean = newConfigName.replaceAll("[^a-zA-Z0-9_-]", "");
if (clean.isEmpty()) clean = "main";
activeProfileName = clean;
saveConfig(new File(PROFILES_DIR, clean + ".json"));
saveConfig(MAIN_CONFIG_FILE);
return true;
}
int listY = areaY + 56;
File[] files = PROFILES_DIR.listFiles((dir, name) -> name.endsWith(".json"));
if (files != null) {
for (int i = 0; i < Math.min(6, files.length); i++) {
if (inBox(mx, my, contentX + contentW - 120, listY + 3, 50, 18)) {
loadConfig(files[i]);
activeProfileName = files[i].getName().replace(".json", "");
saveConfig(MAIN_CONFIG_FILE);
return true;
}
if (inBox(mx, my, contentX + contentW - 65, listY + 3, 50, 18)) {
saveConfig(files[i]);
activeProfileName = files[i].getName().replace(".json", "");
return true;
}
listY += 28;
}
}
}
}
return super.mouseClicked(click, doubled);
}
private boolean handleTexAndColorClick(double mx, double my, int x, int y, int w, int part) {
if (!inBox(mx, my, x, y, w, 16)) return false;
int sx = x + w - (SWATCH_COLORS.length * 13);
if (mx >= sx) {
int idx = (int) ((mx - sx) / 13);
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
} else if (mx < x + 110 && part != 5) {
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
