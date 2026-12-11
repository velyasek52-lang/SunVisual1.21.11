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
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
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
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class SunVisualsClient implements ClientModInitializer {

    public static class ModConfig {
        public boolean watermark = true;
        public boolean watermarkMusic = true;
        public boolean dynamicIsland = true;
        public boolean targetHud = true;
        public boolean keystrokes = true;
        public boolean keystrokesCps = true;
        public boolean customCrosshair = true;
        public int crosshairSize = 5;
        public int crosshairGap = 3;

        public boolean nameBadge = true;
        public boolean jumpCircles = true;
        public boolean playerTrails = true;
        public boolean hitParticles = true;
        public int particleCount = 14;
        public boolean entityEsp = false;
        public boolean chinaHatFirstPerson = false;

        public boolean atmosphereEnabled = true;
        public boolean skyTint = true;
        public float skyHue = 0.88f;
        public float skyAlpha = 0.22f;
        public int worldParticlesType = 1; // 0=Выкл, 1=Сакура, 2=Снег, 3=Искры, 4=Звёзды, 5=Матрица
        public boolean fullbright = true;
        public boolean customTime = false;
        public int timePreset = 0; // 0=Закат, 1=Ночь, 2=День, 3=Рассвет

        public boolean cosmeticsEnabled = true;
        public int wingType = 2;
        public int wingColorMode = 0; // 0=Стиль модели, 1=Свой цвет, 2=Rainbow
        public int wingCustomColor = 0xFFF59E0B;

        public int hatType = 1;
        public int hatColorMode = 0;
        public int hatCustomColor = 0xFF4ADE80;

        public int capeType = 1;
        public int capeColorMode = 0;
        public int capeCustomColor = 0xFFA855F7;

        public int petType = 1;
        public int petColorMode = 0;
        public int petCustomColor = 0xFFEF4444;

        public float cosmeticScale = 1.0f;

        public int killEffectType = 1;
        public int killEffectColorMode = 0;
        public int killEffectCustomColor = 0xFFFFAA00;

        public int hitSoundType = 1;
        public int killSoundType = 1;
        public float soundVolume = 0.9f;

        public int aiPetType = 2; // 0=Выкл, 1=Claude, 2=Gemini, 3=DeepSeek, 4=GPT
        public boolean autoGgEnabled = true;
        public String autoGgText = "GG";

        public boolean optimizeVisuals = false;
        public boolean optimizeParticles = false;

        public boolean customMenu = true;
        public int bgIndex = 0;
        public int themeMode = 0; // 0=Пресет, 1=Custom Hue, 2=Rainbow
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

    public static final String[] WORLD_PARTICLES = {"Выкл", "Сакура", "Снег", "Искры", "Звёзды", "Матрица"};
    public static final String[] TIME_NAMES = {"Закат", "Ночь", "День", "Рассвет"};
    public static final String[] COLOR_MODES = {"Палитра модели", "Свой цвет", "Rainbow RGB"};
    public static final String[] HIT_SOUNDS = {"Выкл", "Bell Ding", "XP Orb", "Crystal Note", "Pop Hit", "Custom WAV (hit.wav)"};
    public static final String[] KILL_SOUNDS = {"Выкл", "Thunder Strike", "Level Up", "Anvil Smash", "Dragon Roar", "Custom WAV (kill.wav)"};
    public static final String[] AI_PET_NAMES = {"Выкл", "Claude", "Gemini", "DeepSeek", "GPT-4o"};
    public static final String[] PRESET_NAMES = {"Sun Gold", "Aura Rose", "Pulse Violet", "Cyber Cyan", "Emerald", "Snow White"};
    public static final String[] BG_NAMES = {"Нейросеть частиц", "Солнечный закат", "Неоновые волны", "Звёздный варп", "Кибер-сетка"};
    public static final int[] SWATCH_COLORS = {
            0xFFFFAA00, 0xFFEF4444, 0xFFEC4899, 0xFFA855F7,
            0xFF3B82F6, 0xFF06B6D4, 0xFF10B981, 0xFFFFFFFF
    };

    public static LivingEntity currentTarget = null;
    public static long lastHitTime = 0;
    public static volatile String currentTrack = "";
    private static float wmAnimWidth = 220f;
    private static boolean wasOnGround = true;

    private static final long bootTime = System.currentTimeMillis();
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
                    if (cfg.watermark && cfg.watermarkMusic) {
                        currentTrack = fetchMediaTitleSafe();
                    } else {
                        currentTrack = "";
                    }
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
if (cfg.atmosphereEnabled && cfg.worldParticlesType > 0) {
int pCount = cfg.optimizeVisuals ? 2 : 5;
for (int i = 0; i < pCount; i++) {
double px = client.player.getX() + (Math.random() - 0.5) * 18.0;
double py = client.player.getY() + Math.random() * 8.0;
double pz = client.player.getZ() + (Math.random() - 0.5) * 18.0;
var pt = switch (cfg.worldParticlesType) {
case 1 -> ParticleTypes.CHERRY_LEAVES;
case 2 -> ParticleTypes.SNOWFLAKE;
case 3 -> ParticleTypes.FLAME;
case 4 -> ParticleTypes.END_ROD;
default -> ParticleTypes.ENCHANT;
};
client.world.addParticleClient(pt, px, py, pz, 0.0, -0.03, 0.0);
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
playHitSound(MinecraftClient.getInstance());
if (cfg.hitParticles) {
int count = cfg.optimizeParticles ? Math.max(3, cfg.particleCount / 3) : cfg.particleCount;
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
if (cfg.atmosphereEnabled && cfg.skyTint) {
int sh = client.getWindow().getScaledHeight();
int sw = client.getWindow().getScaledWidth();
int skyRgb = Color.HSBtoRGB(cfg.skyHue, 0.75f, 0.95f) & 0x00FFFFFF;
int topAlpha = (int) (cfg.skyAlpha * 140);
for (int y = 0; y < sh / 2; y += 6) {
int a = (int) (topAlpha * (1.0f - (y / (float) (sh / 2))));
if (a > 1) ctx.fill(0, y, sw, y + 6, (a << 24) | skyRgb);
}
}
SunModels3D.renderAll3D(ctx, client, cfg, accent);
if (cfg.nameBadge) {
renderNameBadges(ctx, client, accent);
}
if (cfg.customCrosshair && client.options.getPerspective().isFirstPerson()) {
renderCustomCrosshair(ctx, client, accent);
}
if (cfg.watermark) {
renderAuraWatermark(ctx, client, accent);
}
if (cfg.dynamicIsland) {
renderCleanDynamicIsland(ctx, client, accent);
}
if (cfg.keystrokes) {
renderCsKeystrokes(ctx, client, accent);
}
if (cfg.aiPetType > 0) {
renderAiMascotHud(ctx, client, accent);
}
if (cfg.targetHud) {
LivingEntity target = currentTarget;
if (target == null && client.currentScreen instanceof CsGuiScreen) {
target = client.player;
}
if (target != null) {
renderCsTargetHud(ctx, client, target, accent);
}
}
});
}
private void renderNameBadges(DrawContext ctx, MinecraftClient client, int accent) {
Camera camera = client.gameRenderer.getCamera();
Vec3d camPos = camera.getCameraPos();
Quaternionf invRot = new Quaternionf(camera.getRotation()).conjugate();
double fov = client.options.getFov().getValue();
float halfW = client.getWindow().getScaledWidth() * 0.5f;
float halfH = client.getWindow().getScaledHeight() * 0.5f;
float projScale = (float) (halfH / Math.tan(Math.toRadians(fov * 0.5)));
for (PlayerEntity p : client.world.getPlayers()) {
if (p == client.player && client.options.getPerspective().isFirstPerson()) continue;
if (p.squaredDistanceTo(client.player) > 1024) continue;
double px = MathHelper.lerp(0.5, p.lastRenderX, p.getX());
double py = MathHelper.lerp(0.5, p.lastRenderY, p.getY()) + p.getHeight() + 0.36;
double pz = MathHelper.lerp(0.5, p.lastRenderZ, p.getZ());
Vector3f rel = new Vector3f((float) (px - camPos.x), (float) (py - camPos.y), (float) (pz - camPos.z));
rel.rotate(invRot);
if (rel.z >= -0.1f) continue;
int sx = (int) (halfW + (rel.x / -rel.z) * projScale);
int sy = (int) (halfH - (rel.y / -rel.z) * projScale);
String name = p.getName().getString();
int tw = (int) (client.textRenderer.getWidth(name) * 0.88f);
int pillW = tw + 22;
int bx = sx - pillW / 2;
int by = sy - 7;
drawSmoothRect(ctx, bx, by, pillW, 14, 5, 0xC80D0E14);
SunModels3D.drawPlayerBadge2D(ctx, bx + 3, by + 2, 10, accent);
drawCleanText(ctx, client, name, bx + 16, by + 3, 0xFFFFFFFF, false);
}
}
private void renderAuraWatermark(DrawContext ctx, MinecraftClient client, int accent) {
int fps = client.getCurrentFps();
int ping = 0;
if (client.getNetworkHandler() != null && client.player != null && client.getNetworkHandler().getPlayerListEntry(client.player.getUuid()) != null) {
ping = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid()).getLatency();
}
String user = client.player.getName().getString();
boolean hasMusic = cfg.watermarkMusic && currentTrack != null && !currentTrack.isEmpty();
String info = hasMusic
? ("SunVisuals  |  " + currentTrack)
: ("SunVisuals  |  " + user + "  |  " + fps + " fps  |  " + ping + " ms");
int textW = (int) (client.textRenderer.getWidth(info) * 0.88f);
float targetW = Math.min(340, Math.max(185, textW + 34));
wmAnimWidth += (targetW - wmAnimWidth) * 0.16f;
int w = (int) wmAnimWidth;
int h = 22;
int x = 12;
int y = 10;
drawSmoothRect(ctx, x - 1, y - 1, w + 2, h + 2, 8, (accent & 0x00FFFFFF) | 0x44000000);
drawSmoothRect(ctx, x, y, w, h, 7, 0xE20E0F16);
SunModels3D.drawPlayerBadge2D(ctx, x + 4, y + 4, 14, accent);
int clipX = x + 22;
int clipW = w - (hasMusic ? 36 : 26);
ctx.enableScissor(clipX, y, clipX + clipW, y + h);
if (hasMusic && textW > clipW) {
String scroll = info + "   •   " + info;
int loopW = (int) (client.textRenderer.getWidth(info + "   •   ") * 0.88f);
int off = (int) ((System.currentTimeMillis() / 32L) % Math.max(1, loopW));
drawCleanText(ctx, client, scroll, clipX - off, y + 7, 0xFFFFFFFF, false);
} else {
drawCleanText(ctx, client, info, clipX, y + 7, 0xFFFFFFFF, false);
}
ctx.disableScissor();
if (hasMusic) {
int eqX = x + w - 13;
for (int b = 0; b < 3; b++) {
int bh = 3 + (int) ((Math.sin(System.currentTimeMillis() / 130.0 + b * 1.6) + 1.0) * 4.5);
ctx.fill(eqX + b * 3, y + 16 - bh, eqX + b * 3 + 2, y + 16, accent);
}
}
}
private void renderCleanDynamicIsland(DrawContext ctx, MinecraftClient client, int accent) {
int activeCount = 0;
if (cfg.cosmeticsEnabled) activeCount++;
if (cfg.jumpCircles) activeCount++;
if (cfg.playerTrails) activeCount++;
if (cfg.atmosphereEnabled) activeCount++;
if (cfg.entityEsp) activeCount++;
String label = "Evo Visuals  •  " + activeCount + " active";
int w = 132;
int h = 18;
int x = (client.getWindow().getScaledWidth() - w) / 2;
int y = 10;
drawSmoothRect(ctx, x, y, w, h, 9, 0xDC0D0E14);
ctx.fill(x + 14, y, x + w - 14, y + 1, accent);
drawCleanText(ctx, client, label, x + w / 2, y + 5, 0xFFE2E8F0, true);
}
private void renderCsKeystrokes(DrawContext ctx, MinecraftClient client, int accent) {
int bx = cfg.keysX;
int by = cfg.keysY;
int s = 23;
int g = 3;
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
int bg = pressed ? ((accent & 0x00FFFFFF) | 0x55000000) : 0xD20E0F16;
drawSmoothRect(ctx, x, y, w, h, 5, bg);
if (pressed) ctx.fill(x + 4, y + h - 1, x + w - 4, y + h, accent);
drawCleanText(ctx, client, text, x + w / 2, y + (h - 7) / 2, pressed ? accent : 0xFFCBD5E1, true);
}
private void renderCustomCrosshair(DrawContext ctx, MinecraftClient client, int accent) {
int cx = client.getWindow().getScaledWidth() / 2;
int cy = client.getWindow().getScaledHeight() / 2;
int len = cfg.crosshairSize;
int gap = cfg.crosshairGap;
ctx.fill(cx - 1, cy - 1, cx + 1, cy + 1, 0xFFFFFFFF);
ctx.fill(cx - gap - len, cy - 1, cx - gap, cy + 1, accent);
ctx.fill(cx + gap, cy - 1, cx + gap + len, cy + 1, accent);
ctx.fill(cx - 1, cy - gap - len, cx + 1, cy - gap, accent);
ctx.fill(cx - 1, cy + gap, cx + 1, cy + gap + len, accent);
}
private void renderCsTargetHud(DrawContext ctx, MinecraftClient client, LivingEntity target, int accent) {
int w = 156;
int h = 44;
drawSmoothRect(ctx, cfg.hudX - 1, cfg.hudY - 1, w + 2, h + 2, 8, (accent & 0x00FFFFFF) | 0x44000000);
drawSmoothRect(ctx, cfg.hudX, cfg.hudY, w, h, 7, 0xE20E0F16);
drawSmoothRect(ctx, cfg.hudX + 6, cfg.hudY + 6, 32, 32, 6, 0xFF181924);
String name = target.getName().getString();
String ini = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
drawCleanText(ctx, client, ini, cfg.hudX + 22, cfg.hudY + 18, accent, true);
drawCleanText(ctx, client, client.textRenderer.trimToWidth(name, 98), cfg.hudX + 44, cfg.hudY + 8, 0xFFFFFFFF, false);
float hp = Math.max(0, target.getHealth());
float maxHp = Math.max(1, target.getMaxHealth());
float ratio = Math.min(1.0f, hp / maxHp);
int bx = cfg.hudX + 44, by = cfg.hudY + 23, bw = 104, bh = 12;
drawSmoothRect(ctx, bx, by, bw, bh, 4, 0xFF1E202E);
if (hp > 0) drawSmoothRect(ctx, bx, by, Math.max(6, (int) (bw * ratio)), bh, 4, accent);
drawCleanText(ctx, client, String.format("%.1f HP", hp), bx + bw / 2, by + 2, 0xFFFFFFFF, true);
}
private void renderAiMascotHud(DrawContext ctx, MinecraftClient client, int accent) {
int sw = client.getWindow().getScaledWidth();
int sh = client.getWindow().getScaledHeight();
int bob = (int) (Math.sin(System.currentTimeMillis() / 220.0) * 3);
int px = sw - 48;
int py = sh - 54 + bob;
int mascotPrimary = switch (cfg.aiPetType) {
case 1 -> 0xFFD97757; // Claude terracotta
case 2 -> 0xFF3B82F6; // Gemini blue-violet
case 3 -> 0xFF06B6D4; // DeepSeek cyan
default -> 0xFF10B981; // GPT emerald
};
drawSmoothRect(ctx, px - 2, py - 2, 36, 36, 10, (mascotPrimary & 0x00FFFFFF) | 0x55000000);
drawSmoothRect(ctx, px, py, 32, 32, 9, 0xEA11121A);
// Индивидуальный маскот каждой нейросети
switch (cfg.aiPetType) {
case 1 -> { // Claude: солнечный звёздный маскот
drawSmoothRect(ctx, px + 7, py + 7, 18, 18, 6, mascotPrimary);
ctx.fill(px + 11, py + 12, px + 13, py + 16, 0xFF11121A);
ctx.fill(px + 19, py + 12, px + 21, py + 16, 0xFF11121A);
ctx.fill(px + 13, py + 19, px + 19, py + 21, 0xFF11121A);
}
case 2 -> { // Gemini: четырёхлучевая звезда-маскот
drawSmoothRect(ctx, px + 9, py + 6, 14, 20, 6, mascotPrimary);
drawSmoothRect(ctx, px + 6, py + 9, 20, 14, 6, 0xFF8B5CF6);
ctx.fill(px + 11, py + 13, px + 13, py + 16, 0xFFFFFFFF);
ctx.fill(px + 19, py + 13, px + 21, py + 16, 0xFFFFFFFF);
}
case 3 -> { // DeepSeek: синий кит-маскот
drawSmoothRect(ctx, px + 6, py + 10, 20, 14, 6, mascotPrimary);
drawSmoothRect(ctx, px + 13, py + 5, 4, 5, 2, 0xFFBAE6FD);
ctx.fill(px + 10, py + 14, px + 12, py + 17, 0xFFFFFFFF);
ctx.fill(px + 18, py + 14, px + 20, py + 17, 0xFFFFFFFF);
}
default -> { // GPT: кибер-бот
drawSmoothRect(ctx, px + 7, py + 8, 18, 16, 5, mascotPrimary);
ctx.fill(px + 10, py + 13, px + 13, py + 16, 0xFFFFFFFF);
ctx.fill(px + 19, py + 13, px + 22, py + 16, 0xFFFFFFFF);
}
}
drawCleanText(ctx, client, AI_PET_NAMES[cfg.aiPetType], px + 16, py + 34, mascotPrimary, true);
if (!aiPetMessage.isEmpty() && System.currentTimeMillis() - aiPetMsgTime < 4500) {
int msgW = (int) (client.textRenderer.getWidth(aiPetMessage) * 0.88f) + 16;
int bx = px - msgW - 8;
int by = py + 5;
drawSmoothRect(ctx, bx, by, msgW, 20, 7, 0xEA101119);
drawCleanText(ctx, client, aiPetMessage, bx + 8, by + 6, 0xFFFFFFFF, false);
}
}
private static void onEntityKilled(MinecraftClient client, LivingEntity dead) {
playKillSound(client);
if (cfg.killEffectType > 0) {
int keCol = SunModels3D.resolvePartColor(cfg.killEffectColorMode, cfg.killEffectCustomColor, getAccentColor(), 0.0f);
SunModels3D.killAnims.add(new SunModels3D.KillAnim(
dead.getX(), dead.getY(), dead.getZ(), dead.getHeight(), cfg.killEffectType, System.currentTimeMillis(), keCol));
}
if (cfg.aiPetType > 0) {
String targetName = dead.getName().getString();
aiPetMessage = switch (cfg.aiPetType) {
case 1 -> "Claude: Блестящий килл по " + targetName + "!";
case 2 -> "Gemini: Отлично! " + targetName + " повержен ✨";
case 3 -> "DeepSeek: Цель " + targetName + " устранена.";
default -> "GPT: Молодец! Чистый фраг по " + targetName + "!";
};
aiPetMsgTime = System.currentTimeMillis();
}
if (cfg.autoGgEnabled && dead instanceof PlayerEntity) {
sendAutoGg(client);
}
}
private static void sendAutoGg(MinecraftClient client) {
if (client.player == null || client.getNetworkHandler() == null) return;
if (System.currentTimeMillis() - lastAutoGgTime < 2500) return;
lastAutoGgTime = System.currentTimeMillis();
String msg = (cfg.autoGgText == null || cfg.autoGgText.isBlank()) ? "GG" : cfg.autoGgText.trim();
client.getNetworkHandler().sendChatMessage(msg);
}
private static void playCustomWav(String fileName, float volume) {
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
if (cfg.hitSoundType == 5) {
playCustomWav("hit.wav", cfg.soundVolume);
return;
}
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
if (cfg.killSoundType == 5) {
playCustomWav("kill.wav", cfg.soundVolume);
return;
}
float v = cfg.soundVolume;
switch (cfg.killSoundType) {
case 1 -> client.player.playSound(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, v * 0.65f, 1.3f);
case 2 -> client.player.playSound(SoundEvents.ENTITY_PLAYER_LEVELUP, v, 1.15f);
case 3 -> client.player.playSound(SoundEvents.BLOCK_ANVIL_LAND, v * 0.7f, 1.4f);
case 4 -> client.player.playSound(SoundEvents.ENTITY_ENDER_DRAGON_GROWL, v * 0.6f, 1.35f);
}
}
private static String fetchMediaTitleSafe() {
String os = System.getProperty("os.name", "").toLowerCase();
if (!os.contains("win")) return "";
try {
ProcessBuilder pb = new ProcessBuilder("tasklist", "/V", "/FO", "CSV", "/NH");
pb.redirectErrorStream(true);
Process p = pb.start();
try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), "CP866"))) {
String line;
while ((line = br.readLine()) != null) {
String low = line.toLowerCase();
if (low.contains("spotify.exe") || low.contains("yandexmusic.exe") || low.contains("aimp.exe") || low.contains("chrome.exe") || low.contains("yandex.exe") || low.contains("msedge.exe")) {
int lastComma = line.lastIndexOf(',');
if (lastComma > 0 && lastComma < line.length() - 2) {
String title = line.substring(lastComma + 1).replace(""", "").trim();
if (!title.isEmpty()
&& !title.equalsIgnoreCase("N/A")
&& !title.equalsIgnoreCase("Н/Д")
&& !title.equalsIgnoreCase("Spotify")
&& !title.equalsIgnoreCase("Spotify Free")
&& !title.equalsIgnoreCase("Яндекс Музыка")
&& !title.equalsIgnoreCase("Новая вкладка")
&& !title.contains("Minecraft")) {
return title.replace(" - YouTube", "")
.replace(" - Google Chrome", "")
.replace(" - Яндекс Браузер", "")
.replace(" — Яндекс Музыка", "");
}
}
}
}
}
} catch (Exception ignored) {}
return "";
}
public static int getAccentColor() {
if (cfg.themeMode == 2) {
return Color.HSBtoRGB((System.currentTimeMillis() % 4000L) / 4000.0f, 0.78f, 1.0f) | 0xFF000000;
}
if (cfg.themeMode == 1) {
return Color.HSBtoRGB(cfg.customHue, 0.80f, 1.0f) | 0xFF000000;
}
return switch (cfg.presetIndex) {
case 1 -> 0xFFF43F5E; // Aura Rose
case 2 -> 0xFFA855F7; // Pulse Violet
case 3 -> 0xFF06B6D4; // Cyber Cyan
case 4 -> 0xFF10B981; // Emerald
case 5 -> 0xFFF8FAFC; // Snow White
default -> 0xFFFFAA00; // Sun Gold
};
}
public static void drawCleanText(DrawContext ctx, MinecraftClient client, String text, int x, int y, int color, boolean centered) {
ctx.getMatrices().pushMatrix();
float scale = 0.88f;
ctx.getMatrices().translate((float) x, y + 0.5f);
ctx.getMatrices().scale(scale, scale);
if (centered) {
ctx.drawCenteredTextWithShadow(client.textRenderer, text, 0, 0, color);
} else {
ctx.drawTextWithShadow(client.textRenderer, text, 0, 0, color);
}
ctx.getMatrices().popMatrix();
}
public static void drawSmoothRect(DrawContext ctx, int x, int y, int w, int h, int radius, int color) {
if (w <= radius * 2 || h <= radius * 2) {
ctx.fill(x, y, x + w, y + h, color);
return;
}
ctx.fill(x + radius, y, x + w - radius, y + h, color);
ctx.fill(x, y + radius, x + radius, y + h - radius, color);
ctx.fill(x + w - radius, y + radius, x + w, y + h - radius, color);
for (int dy = 0; dy < radius; dy++) {
double dist = Math.sqrt(radius * radius - (radius - dy - 0.5) * (radius - dy - 0.5));
int dx = (int) Math.round(radius - dist);
ctx.fill(x + dx, y + dy, x + radius, y + dy + 1, color);
ctx.fill(x + w - radius, y + dy, x + w - dx, y + dy + 1, color);
ctx.fill(x + dx, y + h - dy - 1, x + radius, y + h - dy, color);
ctx.fill(x + w - radius, y + h - dy - 1, x + w - dx, y + h - dy, color);
}
}
public static void saveConfig(File file) {
try (FileWriter writer = new FileWriter(file)) {
GSON.toJson(cfg, writer);
} catch (Exception ignored) {}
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
super(Text.literal("SunVisuals 5.0"));
}
@Override
public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
int w = this.width;
int h = this.height;
int accent = getAccentColor();
renderAnimatedBackground(ctx, w, h, accent);
long elapsed = System.currentTimeMillis() - bootTime;
if (elapsed < 7000) {
String userName = (this.client != null && this.client.getSession() != null) ? this.client.getSession().getUsername() : "Юзер";
String greet = "Здравствуйте, " + userName + "!  •  SunVisuals 5.0";
int gw = (int) (this.textRenderer.getWidth(greet) * 0.88f) + 32;
int gx = (w - gw) / 2;
int gy = 14;
drawSmoothRect(ctx, gx - 1, gy - 1, gw + 2, 24, 9, (accent & 0x00FFFFFF) | 0x55000000);
drawSmoothRect(ctx, gx, gy, gw, 22, 8, 0xE6101119);
SunModels3D.drawPlayerBadge2D(ctx, gx + 6, gy + 5, 12, accent);
drawCleanText(ctx, this.client, greet, gx + 23, gy + 7, 0xFFFFFFFF, false);
}
int centerX = w / 2;
int topY = h / 2 - 96;
SunModels3D.drawPlayerBadge2D(ctx, centerX - 20, topY - 46, 40, accent);
drawCleanText(ctx, this.client, "SUN VISUALS", centerX, topY + 6, 0xFFFFFFFF, true);
drawCleanText(ctx, this.client, "Evo Edition 5.0  •  1.21.11", centerX, topY + 18, accent, true);
int btnW = 190, btnH = 24;
int btnX = centerX - btnW / 2, btnY = topY + 40;
drawCsMenuBtn(ctx, btnX, btnY, btnW, btnH, "Одиночная игра", mouseX, mouseY, accent);
drawCsMenuBtn(ctx, btnX, btnY + 29, btnW, btnH, "Сетевая игра", mouseX, mouseY, accent);
drawCsMenuBtn(ctx, btnX, btnY + 58, btnW, btnH, "Настройки", mouseX, mouseY, accent);
drawCsMenuBtn(ctx, btnX, btnY + 87, btnW, btnH, "Выйти из игры", mouseX, mouseY, accent);
drawCsMenuBtn(ctx, 14, h - 32, 175, 22, "Фон: " + BG_NAMES[cfg.bgIndex], mouseX, mouseY, accent);
drawCsMenuBtn(ctx, w - 189, h - 32, 175, 22, "Тема: " + (cfg.themeMode == 2 ? "Rainbow" : (cfg.themeMode == 1 ? "Custom" : PRESET_NAMES[cfg.presetIndex])), mouseX, mouseY, accent);
}
private void drawCsMenuBtn(DrawContext ctx, int x, int y, int w, int h, String text, int mx, int my, int accent) {
boolean hovered = mx >= x && mx <= x + w && my >= y && my <= y + h;
drawSmoothRect(ctx, x, y, w, h, 7, hovered ? 0xEA1C1D2A : 0xC80E0F16);
if (hovered) ctx.fill(x + 8, y + h - 1, x + w - 8, y + h, accent);
drawCleanText(ctx, this.client, text, x + w / 2, y + (h - 7) / 2, hovered ? accent : 0xFFE2E8F0, true);
}
private void renderAnimatedBackground(DrawContext ctx, int w, int h, int accent) {
ctx.fill(0, 0, w, h, 0xFF08080D);
long t = System.currentTimeMillis();
switch (cfg.bgIndex) {
case 0 -> {
int count = 36;
if (pX == null || pX.length != count) {
pX = new float[count]; pY = new float[count];
pVX = new float[count]; pVY = new float[count];
for (int i = 0; i < count; i++) {
pX[i] = rand.nextFloat() * Math.max(1, w);
pY[i] = rand.nextFloat() * Math.max(1, h);
pVX[i] = (rand.nextFloat() - 0.5f) * 1.1f;
pVY[i] = (rand.nextFloat() - 0.5f) * 1.1f;
}
}
for (int i = 0; i < count; i++) {
pX[i] += pVX[i]; pY[i] += pVY[i];
if (pX[i] < 0 || pX[i] > w) pVX[i] = -pVX[i];
if (pY[i] < 0 || pY[i] > h) pVY[i] = -pVY[i];
int x1 = (int) pX[i], y1 = (int) pY[i];
ctx.fill(x1 - 1, y1 - 1, x1 + 2, y1 + 2, accent);
for (int j = i + 1; j < count; j++) {
float dx = pX[i] - pX[j], dy = pY[i] - pY[j];
if (dx * dx + dy * dy < 5000) {
int steps = Math.max(Math.abs((int) pX[j] - x1), Math.abs((int) pY[j] - y1)) / 4;
for (int s = 0; s <= steps; s++) {
int lx = x1 + ((int) pX[j] - x1) * s / Math.max(1, steps);
int ly = y1 + ((int) pY[j] - y1) * s / Math.max(1, steps);
ctx.fill(lx, ly, lx + 1, ly + 1, (accent & 0x00FFFFFF) | 0x35000000);
}
}
}
}
}
case 1 -> {
for (int y = 0; y < h; y += 4) {
int alpha = (int) (((float) y / Math.max(1, h)) * 75);
ctx.fill(0, y, w, y + 4, (alpha << 24) | (accent & 0x00FFFFFF));
}
}
case 2 -> {
for (int x = 0; x < w; x += 6) {
int yBase = (int) (h * 0.55 + Math.sin(x * 0.012 + t * 0.002) * 35);
ctx.fill(x, yBase, x + 6, h, (accent & 0x00FFFFFF) | 0x22000000);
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
int gridColor = (accent & 0x00FFFFFF) | 0x22000000;
int offset = (int) ((t / 35) % 28);
for (int x = offset; x < w; x += 28) ctx.fill(x, 0, x + 1, h, gridColor);
for (int y = offset; y < h; y += 28) ctx.fill(0, y, w, y + 1, gridColor);
}
}
}
@Override
public boolean mouseClicked(Click click, boolean doubled) {
if (click.button() != 0) return super.mouseClicked(click, doubled);
double mx = click.x(), my = click.y();
int w = this.width, h = this.height;
int btnW = 190, btnH = 24, btnX = w / 2 - btnW / 2, btnY = h / 2 - 96 + 40;
if (inBox(mx, my, btnX, btnY, btnW, btnH)) { this.client.setScreen(new SelectWorldScreen(this)); return true; }
if (inBox(mx, my, btnX, btnY + 29, btnW, btnH)) { this.client.setScreen(new MultiplayerScreen(this)); return true; }
if (inBox(mx, my, btnX, btnY + 58, btnW, btnH)) { this.client.setScreen(new OptionsScreen(this, this.client.options)); return true; }
if (inBox(mx, my, btnX, btnY + 87, btnW, btnH)) { this.client.scheduleStop(); return true; }
if (inBox(mx, my, 14, h - 32, 175, 22)) { cfg.bgIndex = (cfg.bgIndex + 1) % BG_NAMES.length; saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, w - 189, h - 32, 175, 22)) {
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
"Visuals", "Atmosphere", "Cosmetics", "Kill Effects",
"Misc", "Configs", "Themes", "Optimization", "Help"
};
private static final String[] TAB_GROUPS = {
"ОСНОВНОЕ", "ОСНОВНОЕ", "ПЕРСОНАЖ", "ПЕРСОНАЖ",
"УТИЛИТЫ", "ОСТАЛЬНОЕ", "ОСТАЛЬНОЕ", "ОСТАЛЬНОЕ", "ОСТАЛЬНОЕ"
};
private String searchQuery = "";
private boolean typingSearch = false;
private String expandedModule = "";
private boolean editingAutoGg = false;
private String newConfigName = "pvp";
private boolean editingConfigName = false;
private boolean draggingHud = false;
private boolean draggingKeys = false;
private int dragOffsetX = 0;
private int dragOffsetY = 0;
public CsGuiScreen() {
super(Text.literal("SunVisuals 5.0 CS-GUI"));
}
@Override
public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
int accent = getAccentColor();
int w = 480;
int h = 330;
int x = (this.width - w) / 2;
int y = (this.height - h) / 2;
drawSmoothRect(ctx, x - 2, y - 2, w + 4, h + 4, 14, (accent & 0x00FFFFFF) | 0x3A000000);
drawSmoothRect(ctx, x, y, w, h, 12, 0xF2101116);
int sideW = 122;
drawSmoothRect(ctx, x + 6, y + 6, sideW, h - 12, 9, 0xFF15161E);
SunModels3D.drawPlayerBadge2D(ctx, x + 14, y + 14, 16, accent);
drawCleanText(ctx, this.client, "SunVisuals", x + 36, y + 18, 0xFFFFFFFF, false);
int searchY = y + 38;
drawSmoothRect(ctx, x + 12, searchY, sideW - 12, 18, 6, typingSearch ? 0xFF232533 : 0xFF1B1D27);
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
boolean selected = (activeTab == i && searchQuery.isEmpty());
boolean hovered = inBox(mouseX, mouseY, x + 11, curY, sideW - 10, 18);
if (selected || hovered) {
drawSmoothRect(ctx, x + 11, curY, sideW - 10, 18, 5, selected ? 0xFF222432 : 0xFF1A1B25);
}
if (selected) ctx.fill(x + 11, curY + 3, x + 13, curY + 15, accent);
drawCleanText(ctx, this.client, TABS[i], x + 19, curY + 5, selected ? accent : 0xFFCBD5E1, false);
curY += 20;
}
int profY = y + h - 34;
drawSmoothRect(ctx, x + 11, profY, sideW - 10, 24, 6, 0xFF1A1B25);
SunModels3D.drawPlayerBadge2D(ctx, x + 15, profY + 4, 16, accent);
String pName = (this.client != null && this.client.player != null) ? this.client.player.getName().getString() : "User";
drawCleanText(ctx, this.client, this.textRenderer.trimToWidth(pName, 64), x + 35, profY + 4, 0xFFFFFFFF, false);
drawCleanText(ctx, this.client, "Cfg: " + activeProfileName, x + 35, profY + 14, accent, false);
int contentX = x + sideW + 16;
int contentY = y + 14;
int contentW = w - sideW - 26;
String crumb = searchQuery.isEmpty() ? ("Главная  >  " + TABS[activeTab]) : ("Поиск  >  " + searchQuery);
drawCleanText(ctx, this.client, crumb, contentX, contentY + 2, 0xFFCBD5E1, false);
int pillW = 54;
int pillX = contentX + contentW - pillW;
drawSmoothRect(ctx, pillX, contentY - 2, pillW, 16, 8, 0xFF1D1E29);
drawSmoothRect(ctx, pillX + 3, contentY + 1, 10, 10, 5, 0xFFFFAA00);
drawSmoothRect(ctx, pillX + 16, contentY + 1, 10, 10, 5, 0xFFF43F5E);
drawSmoothRect(ctx, pillX + 29, contentY + 1, 10, 10, 5, 0xFFA855F7);
drawSmoothRect(ctx, pillX + 41, contentY + 1, 10, 10, 5, Color.HSBtoRGB((System.currentTimeMillis() % 3000L) / 3000f, 0.8f, 1f) | 0xFF000000);
ctx.fill(contentX, contentY + 18, contentX + contentW, contentY + 19, 0xFF1E202B);
int cardY = contentY + 25;
int cardH = h - 46;
drawSmoothRect(ctx, contentX, cardY, contentW, cardH, 8, 0xFF14151D);
int innerX = contentX + 10;
int innerW = contentW - 20;
int rowY = cardY + 9;
switch (activeTab) {
case 0 -> renderVisualsTab(ctx, innerX, rowY, innerW, mouseX, mouseY, accent);
case 1 -> renderAtmosphereTab(ctx, innerX, rowY, innerW, mouseX, mouseY, accent);
case 2 -> renderCosmeticsTab(ctx, innerX, rowY, innerW, mouseX, mouseY, accent);
case 3 -> renderKillEffectsTab(ctx, innerX, rowY, innerW, mouseX, mouseY, accent);
case 4 -> renderMiscTab(ctx, innerX, rowY, innerW, mouseX, mouseY, accent);
case 5 -> renderConfigsTab(ctx, innerX, rowY, innerW, mouseX, mouseY, accent);
case 6 -> renderThemesTab(ctx, innerX, rowY, innerW, mouseX, mouseY, accent);
case 7 -> renderOptimizationTab(ctx, innerX, rowY, innerW, mouseX, mouseY, accent);
case 8 -> renderHelpTab(ctx, innerX, rowY, innerW, accent);
}
super.render(ctx, mouseX, mouseY, delta);
}
private void renderVisualsTab(DrawContext ctx, int x, int y, int w, int mx, int my, int accent) {
drawCleanText(ctx, this.client, "ЛКМ — Вкл/Выкл  |  ПКМ — Настройки модуля", x, y, 0xFF64748B, false);
y += 14;
drawModuleRow(ctx, x, y, w, "Watermark (Aura + Плеер)", cfg.watermark, expandedModule.equals("wm"), mx, my, accent);
y += 23;
if (expandedModule.equals("wm")) {
drawSubToggle(ctx, x, y, w, "Показывать трек из плеера", cfg.watermarkMusic, accent);
y += 21;
}
drawModuleRow(ctx, x, y, w, "Dynamic Island (Статус)", cfg.dynamicIsland, false, mx, my, accent);
y += 23;
drawModuleRow(ctx, x, y, w, "Target HUD (Перетаскиваемый)", cfg.targetHud, false, mx, my, accent);
y += 23;
drawModuleRow(ctx, x, y, w, "Keystrokes (WASD + CPS)", cfg.keystrokes, expandedModule.equals("keys"), mx, my, accent);
y += 23;
if (expandedModule.equals("keys")) {
drawSubToggle(ctx, x, y, w, "Счётчик LMB / RMB CPS", cfg.keystrokesCps, accent);
y += 21;
}
drawModuleRow(ctx, x, y, w, "Custom Crosshair (Прицел)", cfg.customCrosshair, expandedModule.equals("xhair"), mx, my, accent);
y += 23;
if (expandedModule.equals("xhair")) {
drawSubSlider(ctx, x, y, w, "Длина линий", cfg.crosshairSize + " px", (cfg.crosshairSize - 2) / 10.0f, accent);
y += 23;
}
drawModuleRow(ctx, x, y, w, "NameTag Badge (Лого перед ником)", cfg.nameBadge, false, mx, my, accent);
y += 23;
drawModuleRow(ctx, x, y, w, "Jump Circles (3D-кольца)", cfg.jumpCircles, false, mx, my, accent);
y += 23;
drawModuleRow(ctx, x, y, w, "Neon Trails (Шлейф за игроком)", cfg.playerTrails, false, mx, my, accent);
y += 23;
drawModuleRow(ctx, x, y, w, "Hit Particles (Искры удара)", cfg.hitParticles, expandedModule.equals("hitp"), mx, my, accent);
y += 23;
if (expandedModule.equals("hitp")) {
drawSubSlider(ctx, x, y, w, "Кол-во частиц", String.valueOf(cfg.particleCount), (cfg.particleCount - 4) / 28.0f, accent);
y += 23;
}
drawModuleRow(ctx, x, y, w, "Entity ESP (Подсветка целей)", cfg.entityEsp, false, mx, my, accent);
}
private void renderAtmosphereTab(DrawContext ctx, int x, int y, int w, int mx, int my, int accent) {
drawModuleRow(ctx, x, y, w, "Atmosphere Engine (Вкл/Выкл)", cfg.atmosphereEnabled, false, mx, my, accent);
drawModuleRow(ctx, x, y + 25, w, "Цветной градиент неба (Sky Tint)", cfg.skyTint, false, mx, my, accent);
drawSubSlider(ctx, x, y + 50, w, "Оттенок неба (Hue)", (int) (cfg.skyHue * 360) + "°", cfg.skyHue, Color.HSBtoRGB(cfg.skyHue, 0.8f, 1f) | 0xFF000000);
drawSubSlider(ctx, x, y + 76, w, "Насыщенность неба", (int) (cfg.skyAlpha * 100) + "%", cfg.skyAlpha / 0.6f, accent);
drawCycleRow(ctx, x, y + 104, w, "Частицы в мире (Погода)", WORLD_PARTICLES[cfg.worldParticlesType], mx, my, accent);
drawModuleRow(ctx, x, y + 129, w, "Fullbright (Максимальная яркость)", cfg.fullbright, false, mx, my, accent);
drawCycleRow(ctx, x, y + 154, w, "Пресет времени суток", TIME_NAMES[cfg.timePreset], mx, my, accent);
}
private void renderCosmeticsTab(DrawContext ctx, int x, int y, int w, int mx, int my, int accent) {
drawModuleRow(ctx, x, y, w, "Косметика на игроке (Вкл / Выкл)", cfg.cosmeticsEnabled, false, mx, my, accent);
drawCycleRow(ctx, x, y + 24, w, "Крылья (15 3D-моделей)", SunModels3D.WING_NAMES[cfg.wingType], mx, my, accent);
drawColorPickerRow(ctx, x + 8, y + 46, w - 8, "Цвет крыльев:", cfg.wingColorMode, cfg.wingCustomColor, accent);
drawCycleRow(ctx, x, y + 68, w, "Шляпы (15 3D-моделей)", SunModels3D.HAT_NAMES[cfg.hatType], mx, my, accent);
drawColorPickerRow(ctx, x + 8, y + 90, w - 8, "Цвет шляпы:", cfg.hatColorMode, cfg.hatCustomColor, accent);
drawCycleRow(ctx, x, y + 112, w, "Плащи (15 текстур)", SunModels3D.CAPE_NAMES[cfg.capeType], mx, my, accent);
drawColorPickerRow(ctx, x + 8, y + 134, w - 8, "Цвет плаща:", cfg.capeColorMode, cfg.capeCustomColor, accent);
drawCycleRow(ctx, x, y + 156, w, "Маскот на плечо (8 моделей)", SunModels3D.PET_NAMES[cfg.petType], mx, my, accent);
drawColorPickerRow(ctx, x + 8, y + 178, w - 8, "Цвет маскота:", cfg.petColorMode, cfg.petCustomColor, accent);
drawSubSlider(ctx, x, y + 202, w, "Общий размер 3D-моделей", String.format("%.1fx", cfg.cosmeticScale), (cfg.cosmeticScale - 0.6f) / 0.8f, accent);
drawCleanText(ctx, this.client, "Жми F5 в игре — модели закреплены на спине и голове!", x + 2, y + 228, 0xFF64748B, false);
}
private void renderKillEffectsTab(DrawContext ctx, int x, int y, int w, int mx, int my, int accent) {
drawCycleRow(ctx, x, y, w, "3D Kill Effect (15 моделей)", SunModels3D.KILL_EFFECT_NAMES[cfg.killEffectType], mx, my, accent);
drawColorPickerRow(ctx, x + 8, y + 24, w - 8, "Цвет эффекта:", cfg.killEffectColorMode, cfg.killEffectCustomColor, accent);
drawCycleRow(ctx, x, y + 50, w, "Тест 3D-эффекта перед собой", "[Запустить эффект]", mx, my, accent);
int boxY = y + 80;
drawSmoothRect(ctx, x, boxY, w, 95, 7, 0xFF101118);
drawCleanText(ctx, this.client, "Описание активного эффекта:", x + 8, boxY + 8, accent, false);
String desc = switch (cfg.killEffectType) {
case 1 -> "В убитого сверху летит объёмное копьё с брызгами крови.";
case 2 -> "Открывается чёрная дыра и засасывает частицы внутрь.";
case 3 -> "Мощный 3D-взрыв сверхновой во все стороны.";
case 4 -> "Душа умершего поднимается вверх по спирали.";
case 5 -> "С неба бьёт зигзагообразный разряд молнии.";
case 6 -> "Умершего окружают ледяные кристаллы.";
default -> "Объёмная 3D-анимация частиц на месте убийства.";
};
drawCleanText(ctx, this.client, desc, x + 8, boxY + 24, 0xFFCBD5E1, false);
drawCleanText(ctx, this.client, "Все эффекты рендерятся в 3D-пространстве мира.", x + 8, boxY + 42, 0xFF64748B, false);
}
private void renderMiscTab(DrawContext ctx, int x, int y, int w, int mx, int my, int accent) {
drawCycleRow(ctx, x, y, w, "AI-Маскот в углу экрана", AI_PET_NAMES[cfg.aiPetType], mx, my, accent);
drawModuleRow(ctx, x, y + 25, w, "AutoGG (ЛКМ Вкл/Выкл, ПКМ Текст)", cfg.autoGgEnabled, false, mx, my, accent);
drawSmoothRect(ctx, x, y + 50, w, 22, 6, editingAutoGg ? 0xFF232533 : 0xFF191B26);
drawCleanText(ctx, this.client, "Текст AutoGG: " + cfg.autoGgText + (editingAutoGg ? "|" : "  (ПКМ чтобы изменить)"), x + 8, y + 57, 0xFFE2E8F0, false);
drawCycleRow(ctx, x, y + 78, w, "Звук попадания (Hit Sound)", HIT_SOUNDS[cfg.hitSoundType], mx, my, accent);
drawCycleRow(ctx, x, y + 103, w, "Звук убийства (Kill Sound)", KILL_SOUNDS[cfg.killSoundType], mx, my, accent);
drawSubSlider(ctx, x, y + 128, w, "Громкость звуков", (int) (cfg.soundVolume * 100) + "%", cfg.soundVolume, accent);
drawCycleRow(ctx, x, y + 156, w, "Тест Hit Sound", "[Проверить]", mx, my, accent);
drawCycleRow(ctx, x, y + 181, w, "Тест Kill Sound", "[Проверить]", mx, my, accent);
drawCycleRow(ctx, x, y + 206, w, "Папка для hit.wav / kill.wav", "[Открыть папку]", mx, my, accent);
}
private void renderConfigsTab(DrawContext ctx, int x, int y, int w, int mx, int my, int accent) {
drawCleanText(ctx, this.client, "Активный конфиг: " + activeProfileName, x, y, accent, false);
drawSmoothRect(ctx, x, y + 16, w - 85, 22, 6, editingConfigName ? 0xFF232533 : 0xFF191B26);
drawCleanText(ctx, this.client, "Имя: " + newConfigName + (editingConfigName ? "|" : ""), x + 8, y + 23, 0xFFFFFFFF, false);
drawSmoothRect(ctx, x + w - 80, y + 16, 80, 22, 6, accent);
drawCleanText(ctx, this.client, "Создать", x + w - 40, y + 23, 0xFF000000, true);
int listY = y + 46;
File[] files = PROFILES_DIR.listFiles((dir, name) -> name.endsWith(".json"));
if (files == null || files.length == 0) {
drawCleanText(ctx, this.client, "Нет сохранённых профилей. Нажми 'Создать'.", x, listY + 6, 0xFF64748B, false);
} else {
for (int i = 0; i < Math.min(6, files.length); i++) {
String pName = files[i].getName().replace(".json", "");
drawSmoothRect(ctx, x, listY, w, 24, 6, 0xFF191B26);
drawCleanText(ctx, this.client, pName, x + 8, listY + 8, pName.equals(activeProfileName) ? accent : 0xFFFFFFFF, false);
drawSmoothRect(ctx, x + w - 110, listY + 3, 50, 18, 5, 0xFF232536);
drawCleanText(ctx, this.client, "Load", x + w - 85, listY + 8, 0xFF38BDF8, true);
drawSmoothRect(ctx, x + w - 55, listY + 3, 50, 18, 5, 0xFF232536);
drawCleanText(ctx, this.client, "Save", x + w - 30, listY + 8, 0xFF10B981, true);
listY += 28;
}
}
}
private void renderThemesTab(DrawContext ctx, int x, int y, int w, int mx, int my, int accent) {
String modeLabel = cfg.themeMode == 2 ? "Rainbow RGB" : (cfg.themeMode == 1 ? "Custom Hue" : PRESET_NAMES[cfg.presetIndex]);
drawCycleRow(ctx, x, y, w, "Палитра интерфейса", modeLabel, mx, my, accent);
drawSubSlider(ctx, x, y + 26, w, "Свой оттенок цвета (Hue)", (int) (cfg.customHue * 360) + "°", cfg.customHue, accent);
drawCycleRow(ctx, x, y + 56, w, "Фон главного меню", BG_NAMES[cfg.bgIndex], mx, my, accent);
drawModuleRow(ctx, x, y + 82, w, "Кастомное главное меню", cfg.customMenu, false, mx, my, accent);
}
private void renderOptimizationTab(DrawContext ctx, int x, int y, int w, int mx, int my, int accent) {
drawModuleRow(ctx, x, y, w, "Оптимизация 3D-моделей и колец (FPS+)", cfg.optimizeVisuals, false, mx, my, accent);
drawModuleRow(ctx, x, y + 26, w, "Уменьшить количество частиц удара", cfg.optimizeParticles, false, mx, my, accent);
drawCycleRow(ctx, x, y + 52, w, "Очистка оперативной памяти (RAM)", "[Очистить GC]", mx, my, accent);
}
private void renderHelpTab(DrawContext ctx, int x, int y, int w, int accent) {
drawCleanText(ctx, this.client, "SunVisuals 5.0 Evo Reborn — Справка", x, y, accent, false);
drawCleanText(ctx, this.client, "• Right Shift — Открыть / закрыть это меню", x, y + 20, 0xFFE2E8F0, false);
drawCleanText(ctx, this.client, "• ПКМ по функции — Открыть её настройки / ввод текста", x, y + 36, 0xFFE2E8F0, false);
drawCleanText(ctx, this.client, "• ЛКМ по TargetHUD / Keystrokes — Перетащить по экрану", x, y + 52, 0xFFE2E8F0, false);
drawCleanText(ctx, this.client, "• F5 в игре — Посмотреть 3D-крылья, шляпу, плащ и пета", x, y + 68, 0xFFE2E8F0, false);
drawCleanText(ctx, this.client, "• Свои звуки: кинь hit.wav и kill.wav в папку sounds", x, y + 84, 0xFF94A3B8, false);
}
private void drawModuleRow(DrawContext ctx, int x, int y, int w, String label, boolean state, boolean expanded, int mx, int my, int accent) {
boolean hovered = inBox(mx, my, x, y, w, 20);
if (hovered || expanded) drawSmoothRect(ctx, x - 3, y - 1, w + 6, 22, 6, 0xFF1B1D28);
drawCleanText(ctx, this.client, label, x + 2, y + 6, 0xFFE2E8F0, false);
int bx = x + w - 15;
int by = y + 3;
drawSmoothRect(ctx, bx, by, 13, 13, 4, state ? accent : 0xFF252736);
if (state) drawCleanText(ctx, this.client, "✓", bx + 6, by + 2, 0xFF000000, true);
}
private void drawCycleRow(DrawContext ctx, int x, int y, int w, String label, String val, int mx, int my, int accent) {
boolean hovered = inBox(mx, my, x, y, w, 20);
if (hovered) drawSmoothRect(ctx, x - 3, y - 1, w + 6, 22, 6, 0xFF1B1D28);
drawCleanText(ctx, this.client, label, x + 2, y + 6, 0xFFE2E8F0, false);
int vw = (int) (this.textRenderer.getWidth(val) * 0.88f);
drawCleanText(ctx, this.client, val, x + w - vw - 2, y + 6, accent, false);
}
private void drawSubToggle(DrawContext ctx, int x, int y, int w, String label, boolean state, int accent) {
drawSmoothRect(ctx, x + 6, y, w - 6, 18, 5, 0xFF181A24);
drawCleanText(ctx, this.client, label, x + 12, y + 5, 0xFF94A3B8, false);
drawSmoothRect(ctx, x + w - 16, y + 3, 11, 11, 3, state ? accent : 0xFF272938);
}
private void drawSubSlider(DrawContext ctx, int x, int y, int w, String label, String val, float ratio, int accent) {
ratio = MathHelper.clamp(ratio, 0f, 1f);
drawCleanText(ctx, this.client, label, x + 2, y + 2, 0xFFCBD5E1, false);
int vw = (int) (this.textRenderer.getWidth(val) * 0.88f);
drawCleanText(ctx, this.client, val, x + w - vw - 2, y + 2, accent, false);
int by = y + 14;
int bw = w - 4;
drawSmoothRect(ctx, x + 2, by, bw, 4, 2, 0xFF252736);
int fw = Math.max(4, (int) (bw * ratio));
drawSmoothRect(ctx, x + 2, by, fw, 4, 2, accent);
drawSmoothRect(ctx, x + 2 + fw - 4, by - 2, 8, 8, 4, 0xFFFFFFFF);
}
private void drawColorPickerRow(DrawContext ctx, int x, int y, int w, String label, int mode, int customCol, int accent) {
drawCleanText(ctx, this.client, label, x, y + 4, 0xFF94A3B8, false);
String mName = COLOR_MODES[mode];
drawCleanText(ctx, this.client, mName, x + 78, y + 4, accent, false);
int sx = x + w - (SWATCH_COLORS.length * 14);
for (int i = 0; i < SWATCH_COLORS.length; i++) {
int c = SWATCH_COLORS[i];
drawSmoothRect(ctx, sx + i * 14, y + 2, 11, 11, 3, c);
if (mode == 1 && customCol == c) {
ctx.fill(sx + i * 14 + 3, y + 5, sx + i * 14 + 8, y + 10, 0xFF000000);
}
}
}
@Override
public boolean mouseClicked(Click click, boolean doubled) {
double mx = click.x(), my = click.y();
int btn = click.button();
int w = 480, h = 330;
int x = (this.width - w) / 2, y = (this.height - h) / 2;
int sideW = 122;
int contentX = x + sideW + 16;
int contentY = y + 14;
int contentW = w - sideW - 26;
int innerX = contentX + 10;
int innerW = contentW - 20;
int rowY = contentY + 25 + 9;
if (btn == 1) {
if (activeTab == 0) {
int ry = rowY + 14;
if (inBox(mx, my, innerX, ry, innerW, 20)) { expandedModule = expandedModule.equals("wm") ? "" : "wm"; return true; }
ry += 23 + (expandedModule.equals("wm") ? 21 : 0);
ry += 46;
if (inBox(mx, my, innerX, ry, innerW, 20)) { expandedModule = expandedModule.equals("keys") ? "" : "keys"; return true; }
ry += 23 + (expandedModule.equals("keys") ? 21 : 0);
if (inBox(mx, my, innerX, ry, innerW, 20)) { expandedModule = expandedModule.equals("xhair") ? "" : "xhair"; return true; }
ry += 23 + (expandedModule.equals("xhair") ? 23 : 0);
ry += 69;
if (inBox(mx, my, innerX, ry, innerW, 20)) { expandedModule = expandedModule.equals("hitp") ? "" : "hitp"; return true; }
} else if (activeTab == 4) {
if (inBox(mx, my, innerX, rowY + 25, innerW, 22) || inBox(mx, my, innerX, rowY + 50, innerW, 22)) {
editingAutoGg = true;
typingSearch = false;
editingConfigName = false;
return true;
}
}
}
if (btn == 0) {
editingAutoGg = false;
editingConfigName = false;
if (cfg.targetHud && inBox(mx, my, cfg.hudX, cfg.hudY, 156, 44)) {
draggingHud = true; dragOffsetX = (int) mx - cfg.hudX; dragOffsetY = (int) my - cfg.hudY; return true;
}
if (cfg.keystrokes && inBox(mx, my, cfg.keysX, cfg.keysY, 75, 90)) {
draggingKeys = true; dragOffsetX = (int) mx - cfg.keysX; dragOffsetY = (int) my - cfg.keysY; return true;
}
if (inBox(mx, my, x + 12, y + 38, sideW - 12, 18)) {
typingSearch = true; return true;
} else {
typingSearch = false;
}
int curY = y + 62;
String lastGroup = "";
for (int i = 0; i < TABS.length; i++) {
if (!TAB_GROUPS[i].equals(lastGroup)) { lastGroup = TAB_GROUPS[i]; curY += 10; }
if (inBox(mx, my, x + 11, curY, sideW - 10, 18)) {
activeTab = i; searchQuery = ""; expandedModule = ""; return true;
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
int ry = rowY + 14;
if (inBox(mx, my, innerX, ry, innerW, 20)) { cfg.watermark = !cfg.watermark; saveConfig(MAIN_CONFIG_FILE); return true; }
ry += 23;
if (expandedModule.equals("wm")) {
if (inBox(mx, my, innerX, ry, innerW, 18)) { cfg.watermarkMusic = !cfg.watermarkMusic; saveConfig(MAIN_CONFIG_FILE); return true; }
ry += 21;
}
if (inBox(mx, my, innerX, ry, innerW, 20)) { cfg.dynamicIsland = !cfg.dynamicIsland; saveConfig(MAIN_CONFIG_FILE); return true; }
ry += 23;
if (inBox(mx, my, innerX, ry, innerW, 20)) { cfg.targetHud = !cfg.targetHud; saveConfig(MAIN_CONFIG_FILE); return true; }
ry += 23;
if (inBox(mx, my, innerX, ry, innerW, 20)) { cfg.keystrokes = !cfg.keystrokes; saveConfig(MAIN_CONFIG_FILE); return true; }
ry += 23;
if (expandedModule.equals("keys")) {
if (inBox(mx, my, innerX, ry, innerW, 18)) { cfg.keystrokesCps = !cfg.keystrokesCps; saveConfig(MAIN_CONFIG_FILE); return true; }
ry += 21;
}
if (inBox(mx, my, innerX, ry, innerW, 20)) { cfg.customCrosshair = !cfg.customCrosshair; saveConfig(MAIN_CONFIG_FILE); return true; }
ry += 23;
if (expandedModule.equals("xhair")) {
if (inBox(mx, my, innerX, ry, innerW, 20)) {
float r = MathHelper.clamp((float) (mx - innerX) / innerW, 0f, 1f);
cfg.crosshairSize = 2 + Math.round(r * 10); saveConfig(MAIN_CONFIG_FILE); return true;
}
ry += 23;
}
if (inBox(mx, my, innerX, ry, innerW, 20)) { cfg.nameBadge = !cfg.nameBadge; saveConfig(MAIN_CONFIG_FILE); return true; }
ry += 23;
if (inBox(mx, my, innerX, ry, innerW, 20)) { cfg.jumpCircles = !cfg.jumpCircles; saveConfig(MAIN_CONFIG_FILE); return true; }
ry += 23;
if (inBox(mx, my, innerX, ry, innerW, 20)) { cfg.playerTrails = !cfg.playerTrails; saveConfig(MAIN_CONFIG_FILE); return true; }
ry += 23;
if (inBox(mx, my, innerX, ry, innerW, 20)) { cfg.hitParticles = !cfg.hitParticles; saveConfig(MAIN_CONFIG_FILE); return true; }
ry += 23;
if (expandedModule.equals("hitp")) {
if (inBox(mx, my, innerX, ry, innerW, 20)) {
float r = MathHelper.clamp((float) (mx - innerX) / innerW, 0f, 1f);
cfg.particleCount = 4 + Math.round(r * 28); saveConfig(MAIN_CONFIG_FILE); return true;
}
ry += 23;
}
if (inBox(mx, my, innerX, ry, innerW, 20)) { cfg.entityEsp = !cfg.entityEsp; saveConfig(MAIN_CONFIG_FILE); return true; }
}
case 1 -> {
if (inBox(mx, my, innerX, rowY, innerW, 20)) { cfg.atmosphereEnabled = !cfg.atmosphereEnabled; saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, innerX, rowY + 25, innerW, 20)) { cfg.skyTint = !cfg.skyTint; saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, innerX, rowY + 50, innerW, 20)) { cfg.skyHue = MathHelper.clamp((float) (mx - innerX) / innerW, 0f, 1f); saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, innerX, rowY + 76, innerW, 20)) { cfg.skyAlpha = MathHelper.clamp((float) (mx - innerX) / innerW, 0f, 1f) * 0.6f; saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, innerX, rowY + 104, innerW, 20)) { cfg.worldParticlesType = (cfg.worldParticlesType + 1) % WORLD_PARTICLES.length; saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, innerX, rowY + 129, innerW, 20)) { cfg.fullbright = !cfg.fullbright; saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, innerX, rowY + 154, innerW, 20)) { cfg.timePreset = (cfg.timePreset + 1) % TIME_NAMES.length; saveConfig(MAIN_CONFIG_FILE); return true; }
}
case 2 -> {
if (inBox(mx, my, innerX, rowY, innerW, 20)) { cfg.cosmeticsEnabled = !cfg.cosmeticsEnabled; saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, innerX, rowY + 24, innerW, 20)) { cfg.wingType = (cfg.wingType + 1) % SunModels3D.WING_NAMES.length; saveConfig(MAIN_CONFIG_FILE); return true; }
if (handleColorPickerClick(mx, my, innerX + 8, rowY + 46, innerW - 8, 1)) { saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, innerX, rowY + 68, innerW, 20)) { cfg.hatType = (cfg.hatType + 1) % SunModels3D.HAT_NAMES.length; saveConfig(MAIN_CONFIG_FILE); return true; }
if (handleColorPickerClick(mx, my, innerX + 8, rowY + 90, innerW - 8, 2)) { saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, innerX, rowY + 112, innerW, 20)) { cfg.capeType = (cfg.capeType + 1) % SunModels3D.CAPE_NAMES.length; saveConfig(MAIN_CONFIG_FILE); return true; }
if (handleColorPickerClick(mx, my, innerX + 8, rowY + 134, innerW - 8, 3)) { saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, innerX, rowY + 156, innerW, 20)) { cfg.petType = (cfg.petType + 1) % SunModels3D.PET_NAMES.length; saveConfig(MAIN_CONFIG_FILE); return true; }
if (handleColorPickerClick(mx, my, innerX + 8, rowY + 178, innerW - 8, 4)) { saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, innerX, rowY + 202, innerW, 20)) {
float r = MathHelper.clamp((float) (mx - innerX) / innerW, 0f, 1f);
cfg.cosmeticScale = 0.6f + r * 0.8f; saveConfig(MAIN_CONFIG_FILE); return true;
}
}
case 3 -> {
if (inBox(mx, my, innerX, rowY, innerW, 20)) { cfg.killEffectType = (cfg.killEffectType + 1) % SunModels3D.KILL_EFFECT_NAMES.length; saveConfig(MAIN_CONFIG_FILE); return true; }
if (handleColorPickerClick(mx, my, innerX + 8, rowY + 24, innerW - 8, 5)) { saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, innerX, rowY + 50, innerW, 20) && this.client != null && this.client.player != null) {
Vec3d pos = this.client.player.getPos().add(this.client.player.getRotationVector().multiply(2.5));
int keCol = SunModels3D.resolvePartColor(cfg.killEffectColorMode, cfg.killEffectCustomColor, getAccentColor(), 0.0f);
SunModels3D.killAnims.add(new SunModels3D.KillAnim(pos.x, this.client.player.getY(), pos.z, 1.8f, Math.max(1, cfg.killEffectType), System.currentTimeMillis(), keCol));
return true;
}
}
case 4 -> {
if (inBox(mx, my, innerX, rowY, innerW, 20)) { cfg.aiPetType = (cfg.aiPetType + 1) % AI_PET_NAMES.length; saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, innerX, rowY + 25, innerW, 20)) { cfg.autoGgEnabled = !cfg.autoGgEnabled; saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, innerX, rowY + 50, innerW, 22)) { editingAutoGg = true; return true; }
if (inBox(mx, my, innerX, rowY + 78, innerW, 20)) { cfg.hitSoundType = (cfg.hitSoundType + 1) % HIT_SOUNDS.length; playHitSound(this.client); saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, innerX, rowY + 103, innerW, 20)) { cfg.killSoundType = (cfg.killSoundType + 1) % KILL_SOUNDS.length; playKillSound(this.client); saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, innerX, rowY + 128, innerW, 20)) { cfg.soundVolume = MathHelper.clamp((float) (mx - innerX) / innerW, 0f, 1f); saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, innerX, rowY + 156, innerW, 20)) { playHitSound(this.client); return true; }
if (inBox(mx, my, innerX, rowY + 181, innerW, 20)) { playKillSound(this.client); return true; }
if (inBox(mx, my, innerX, rowY + 206, innerW, 20)) { Util.getOperatingSystem().open(SOUNDS_DIR); return true; }
}
case 5 -> {
if (inBox(mx, my, innerX, rowY + 16, innerW - 85, 22)) { editingConfigName = true; return true; }
if (inBox(mx, my, innerX + innerW - 80, rowY + 16, 80, 22)) {
String clean = newConfigName.replaceAll("[^a-zA-Z0-9_-]", "");
if (clean.isEmpty()) clean = "profile";
activeProfileName = clean;
saveConfig(new File(PROFILES_DIR, clean + ".json"));
saveConfig(MAIN_CONFIG_FILE);
return true;
}
int listY = rowY + 46;
File[] files = PROFILES_DIR.listFiles((dir, name) -> name.endsWith(".json"));
if (files != null) {
for (int i = 0; i < Math.min(6, files.length); i++) {
if (inBox(mx, my, innerX + innerW - 110, listY + 3, 50, 18)) {
loadConfig(files[i]);
activeProfileName = files[i].getName().replace(".json", "");
saveConfig(MAIN_CONFIG_FILE);
return true;
}
if (inBox(mx, my, innerX + innerW - 55, listY + 3, 50, 18)) {
saveConfig(files[i]);
activeProfileName = files[i].getName().replace(".json", "");
return true;
}
listY += 28;
}
}
}
case 6 -> {
if (inBox(mx, my, innerX, rowY, innerW, 20)) {
if (cfg.themeMode == 0) {
cfg.presetIndex++;
if (cfg.presetIndex >= PRESET_NAMES.length) { cfg.presetIndex = 0; cfg.themeMode = 1; }
} else if (cfg.themeMode == 1) { cfg.themeMode = 2; }
else { cfg.themeMode = 0; }
saveConfig(MAIN_CONFIG_FILE); return true;
}
if (inBox(mx, my, innerX, rowY + 26, innerW, 20)) {
cfg.themeMode = 1;
cfg.customHue = MathHelper.clamp((float) (mx - innerX) / innerW, 0f, 1f);
saveConfig(MAIN_CONFIG_FILE); return true;
}
if (inBox(mx, my, innerX, rowY + 56, innerW, 20)) { cfg.bgIndex = (cfg.bgIndex + 1) % BG_NAMES.length; saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, innerX, rowY + 82, innerW, 20)) { cfg.customMenu = !cfg.customMenu; saveConfig(MAIN_CONFIG_FILE); return true; }
}
case 7 -> {
if (inBox(mx, my, innerX, rowY, innerW, 20)) { cfg.optimizeVisuals = !cfg.optimizeVisuals; saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, innerX, rowY + 26, innerW, 20)) { cfg.optimizeParticles = !cfg.optimizeParticles; saveConfig(MAIN_CONFIG_FILE); return true; }
if (inBox(mx, my, innerX, rowY + 52, innerW, 20)) { System.gc(); return true; }
}
}
}
return super.mouseClicked(click, doubled);
}
private boolean handleColorPickerClick(double mx, double my, int x, int y, int w, int targetPart) {
if (!inBox(mx, my, x, y, w, 16)) return false;
int sx = x + w - (SWATCH_COLORS.length * 14);
if (mx >= sx) {
int idx = (int) ((mx - sx) / 14);
if (idx >= 0 && idx < SWATCH_COLORS.length) {
int chosen = SWATCH_COLORS[idx];
switch (targetPart) {
case 1 -> { cfg.wingColorMode = 1; cfg.wingCustomColor = chosen; }
case 2 -> { cfg.hatColorMode = 1; cfg.hatCustomColor = chosen; }
case 3 -> { cfg.capeColorMode = 1; cfg.capeCustomColor = chosen; }
case 4 -> { cfg.petColorMode = 1; cfg.petCustomColor = chosen; }
case 5 -> { cfg.killEffectColorMode = 1; cfg.killEffectCustomColor = chosen; }
}
return true;
}
} else {
switch (targetPart) {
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
if (typingSearch && !Character.isISOControl(chr) && searchQuery.length() < 16) {
searchQuery += chr;
return true;
}
if (editingAutoGg && !Character.isISOControl(chr) && cfg.autoGgText.length() < 48) {
cfg.autoGgText += chr;
saveConfig(MAIN_CONFIG_FILE);
return true;
}
if (editingConfigName && !Character.isISOControl(chr) && newConfigName.length() < 16) {
newConfigName += chr;
return true;
}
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
