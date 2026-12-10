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
import net.minecraft.util.math.Box;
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
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class SunVisualsClient implements ClientModInitializer {
    public static class ModConfig {
        public boolean targetHud = true;
        public boolean targetHudGlass = true;
        public boolean dynamicIsland = true;
        public int islandMode = 0;
        public boolean keystrokes = true;
        public boolean keystrokesCps = true;
        public boolean customCrosshair = true;
        public int crosshairSize = 5;
        public boolean crosshairDot = true;

        public boolean jumpCircles = true;
        public int jumpCircleRings = 2;
        public boolean playerTrails = true;
        public int trailLength = 22;
        public boolean hitParticles = true;
        public int particleCount = 14;
        public boolean entityEsp = false;
        public boolean espHealthBar = true;
        public boolean fullbright = true;
        public boolean hurtCamOff = true;
        public boolean blockOverlay = true;
        public boolean totemCounter = true;
        public boolean armorHud = true;

        public int killEffectType = 2;
        public float killEffectScale = 1.0f;

        public boolean cosmeticsEnabled = true;
        public int hatType = 1;
        public int wingType = 1;
        public int capeType = 1;
        public float cosmeticScale = 1.0f;
        public int cosmeticColorMode = 0;
        public float cosmeticHue = 0.08f;

        public int hitSoundType = 1;
        public int killSoundType = 1;
        public float soundVolume = 1.0f;

        public int aiPetType = 2;
        public boolean aiPetQuotes = true;
        public boolean autoGgEnabled = true;
        public String autoGgText = "GG";
        public boolean autoSprint = true;

        public boolean optimizeParticles = false;
        public boolean optimizeFps = true;
        public boolean customFont = true;
        public boolean customMenu = true;
        public int bgIndex = 0;

        public int themeMode = 0;
        public int presetIndex = 0;
        public float customHue = 0.08f;

        public int hudX = 25;
        public int hudY = 55;
        public int keysX = 25;
        public int keysY = 115;
    }

    public static ModConfig cfg = new ModConfig();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File CONFIG_DIR = new File(FabricLoader.getInstance().getConfigDir().toFile(), "sunvisuals");
    private static final File SOUNDS_DIR = new File(CONFIG_DIR, "sounds");
    private static final File CONFIG_FILE = new File(CONFIG_DIR, "sunvisuals_v50.json");

    public static final String[] KILL_EFFECT_NAMES = {
            "Выкл",
            "1. Растворение",
            "2. Чёрная дыра",
            "3. Взрыв",
            "4. Пронзание",
            "5. Удар молнии",
            "6. Вознесение души",
            "7. Ледяной кристалл",
            "8. Кровавый фонтан",
            "9. Солнечная вспышка",
            "10. Смерч",
            "11. Матричный распад",
            "12. Фейерверк",
            "13. Ударная волна",
            "14. Звёздный дождь",
            "15. Тёмный портал"
    };

    public static final String[] HAT_NAMES = {
            "Выкл",
            "1. China Hat",
            "2. Neon Halo",
            "3. Sun Crown",
            "4. Cyber Horns",
            "5. Orbit Spheres",
            "6. Witch Hat",
            "7. Viking Helm",
            "8. Cat Ears",
            "9. Propeller Cap",
            "10. Astronaut Visor",
            "11. Samurai Crest",
            "12. Crystal Tiara",
            "13. Top Hat",
            "14. Angel Ring",
            "15. Void Prism"
    };

    public static final String[] WING_NAMES = {
            "Выкл",
            "1. Angel Wings",
            "2. Demon Wings",
            "3. Cyber Neon",
            "4. Butterfly",
            "5. Sun Blades",
            "6. Dragon Wings",
            "7. Fairy Glow",
            "8. Mecha Jet",
            "9. Phoenix Fire",
            "10. Void Tentacles",
            "11. Crystal Shards",
            "12. Bat Wings",
            "13. Astral Ribbons",
            "14. Laser Grid",
            "15. Valkyrie Feathers"
    };

    public static final String[] CAPE_NAMES = {
            "Выкл",
            "1. Sun Logo",
            "2. Crown Logo",
            "3. Cyber Cross",
            "4. Lightning Bolt",
            "5. Minimal Silk",
            "6. Yin Yang",
            "7. Star Emblem",
            "8. Diamond Core",
            "9. Heart Crest",
            "10. Skull Mark",
            "11. Wing Crest",
            "12. Infinity Loop",
            "13. Shield Emblem",
            "14. Eye of Void",
            "15. Matrix Wave"
    };

    public static final String[] HIT_SOUNDS = {"Выкл", "Bell Ding", "XP Orb", "Crystal Note", "Pop Hit", "Custom WAV"};
    public static final String[] KILL_SOUNDS = {"Выкл", "Thunder Strike", "Level Up", "Anvil Smash", "Dragon Roar", "Custom WAV"};
    public static final String[] AI_PET_NAMES = {"Выкл", "Claude", "Gemini", "DeepSeek", "GPT-4o"};
    public static final String[] ISLAND_MODES = {"Авто (Трек / Бой)", "Только Статус", "Координаты и FPS"};
    public static final String[] COSMETIC_COLOR_MODES = {"Цвет темы", "Свой цвет", "Rainbow RGB", "Белый неон"};
    public static final String[] PRESET_NAMES = {"Fantasy Pink", "Sun Gold", "Neon Purple", "Cyber Cyan", "Crimson", "Emerald"};
    public static final String[] BG_NAMES = {"Паутина частиц", "Солнечные искры", "Неоновые волны", "Звёздный варп", "Кибер-сетка"};

    public static LivingEntity currentTarget = null;
    public static long lastHitTime = 0;
    public static volatile String currentTrack = "";
    private static float islandAnimWidth = 165f;
    private static boolean wasOnGround = true;

    private static final long bootTime = System.currentTimeMillis();
    private static String aiPetMessage = "";
    private static long aiPetMsgTime = 0;
    private static long lastAutoGgTime = 0;
    private static int clickCounter = 0;
    private static long lastCpsReset = System.currentTimeMillis();
    private static int currentCps = 0;

    @SuppressWarnings("rawtypes")
    private static final List jumpCirclesList = new ArrayList();
    @SuppressWarnings("rawtypes")
    private static final List trailPoints = new ArrayList();
    @SuppressWarnings("rawtypes")
    private static final List activeKillEffects = new ArrayList();

    private static KeyBinding openGuiKey;
    private static boolean rightShiftWasDown = false;
    private static boolean wasAttackPressed = false;

    @Override
    @SuppressWarnings("unchecked")
    public void onInitializeClient() {
        CONFIG_DIR.mkdirs();
        SOUNDS_DIR.mkdirs();
        loadConfig();

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("sunvisuals", "main"));
        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Открыть меню SunVisuals",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                category
        ));

        Thread mediaThread = new Thread(() -> {
            while (true) {
                try {
                    currentTrack = fetchMediaTitleSafe();
                    Thread.sleep(2200);
                } catch (Exception ignored) {}
            }
        }, "SunVisuals-Media");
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
boolean isRightShiftDown = InputUtil.isKeyPressed(client.getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT);
boolean keyPressed = openGuiKey.wasPressed() || (isRightShiftDown && !rightShiftWasDown);
rightShiftWasDown = isRightShiftDown;
if (keyPressed) {
if (client.currentScreen instanceof ClickGuiScreen) {
client.setScreen(null);
saveConfig();
} else if (client.currentScreen == null) {
client.setScreen(new ClickGuiScreen());
}
}
boolean attackDown = client.options.attackKey.isPressed();
if (attackDown && !wasAttackPressed) {
clickCounter++;
}
wasAttackPressed = attackDown;
if (System.currentTimeMillis() - lastCpsReset >= 1000) {
currentCps = clickCounter;
clickCounter = 0;
lastCpsReset = System.currentTimeMillis();
}
if (cfg.autoSprint && client.options.forwardKey.isPressed() && !client.player.isSneaking() && !client.player.horizontalCollision) {
client.player.setSprinting(true);
}
if (cfg.fullbright && client.options.getGamma().getValue() < 12.0) {
client.options.getGamma().setValue(12.0);
}
if (cfg.hurtCamOff && client.player.hurtTime > 0) {
client.player.hurtTime = 0;
}
if (cfg.jumpCircles) {
boolean onGround = client.player.isOnGround();
if (wasOnGround && !onGround && client.player.getVelocity().y > 0.08) {
jumpCirclesList.add(new JumpCircle(client.player.getX(), client.player.getY() + 0.03, client.player.getZ(), System.currentTimeMillis()));
}
wasOnGround = onGround;
}
if (cfg.playerTrails && (client.player.getVelocity().horizontalLengthSquared() > 0.0004 || !client.player.isOnGround())) {
trailPoints.add(new TrailPoint(client.player.getX(), client.player.getY() + 0.12, client.player.getZ(), System.currentTimeMillis()));
while (trailPoints.size() > cfg.trailLength) {
trailPoints.remove(0);
}
}
if (currentTarget != null) {
if (!currentTarget.isAlive() || currentTarget.getHealth() <= 0.0f) {
onEntityKilled(client, currentTarget);
currentTarget = null;
} else if (System.currentTimeMillis() - lastHitTime > 5000) {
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
double offsetX = (Math.random() - 0.5) * 0.85;
double offsetY = Math.random() * living.getHeight();
double offsetZ = (Math.random() - 0.5) * 0.85;
world.addParticleClient(ParticleTypes.END_ROD,
living.getX() + offsetX,
living.getY() + offsetY,
living.getZ() + offsetZ,
0.0, 0.05, 0.0);
}
}
}
return ActionResult.PASS;
});
HudRenderCallback.EVENT.register((drawContext, renderTickCounter) -> {
MinecraftClient client = MinecraftClient.getInstance();
if (client.player == null || client.world == null) return;
renderProjected3DVisuals(drawContext, client);
if (cfg.customCrosshair && client.options.getPerspective().isFirstPerson()) {
renderCustomCrosshair(drawContext, client);
}
if (cfg.dynamicIsland) {
renderDynamicIsland(drawContext, client);
}
if (cfg.keystrokes) {
renderKeystrokes(drawContext, client);
}
if (cfg.armorHud) {
renderArmorAndTotemHud(drawContext, client);
}
if (cfg.aiPetType > 0) {
renderAiPetHud(drawContext, client);
}
if (cfg.targetHud) {
LivingEntity targetToRender = currentTarget;
if (targetToRender == null && client.currentScreen instanceof ClickGuiScreen) {
targetToRender = client.player;
}
if (targetToRender != null) {
renderTargetHud(drawContext, client, targetToRender);
}
}
});
}
@SuppressWarnings("unchecked")
private static void onEntityKilled(MinecraftClient client, LivingEntity dead) {
playKillSound(client);
if (cfg.killEffectType > 0) {
activeKillEffects.add(new ActiveKillEffect(dead.getX(), dead.getY(), dead.getZ(), dead.getHeight(), cfg.killEffectType, System.currentTimeMillis()));
spawnKillParticles(client, dead, cfg.killEffectType);
}
if (cfg.aiPetType > 0 && cfg.aiPetQuotes) {
String targetName = dead.getName().getString();
aiPetMessage = switch (cfg.aiPetType) {
case 1 -> "Claude: Превосходный килл по " + targetName + "!";
case 2 -> "Gemini: Отличная работа! " + targetName + " повержен ✨";
case 3 -> "DeepSeek: Цель " + targetName + " устранена. Точность 100%.";
default -> "GPT: Красиво сыграно против " + targetName + "!";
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
private static void spawnKillParticles(MinecraftClient client, LivingEntity dead, int type) {
if (client.world == null) return;
double x = dead.getX(), y = dead.getY() + dead.getHeight() * 0.5, z = dead.getZ();
int count = cfg.optimizeParticles ? 10 : 26;
for (int i = 0; i < count; i++) {
double rx = (Math.random() - 0.5) * 1.4;
double ry = (Math.random() - 0.5) * 1.4;
double rz = (Math.random() - 0.5) * 1.4;
var pType = switch (type) {
case 3, 9 -> ParticleTypes.FLAME;
case 6 -> ParticleTypes.SOUL;
case 7 -> ParticleTypes.SNOWFLAKE;
case 11 -> ParticleTypes.ENCHANT;
case 12 -> ParticleTypes.FIREWORK;
default -> ParticleTypes.END_ROD;
};
client.world.addParticleClient(pType, x + rx, y + ry, z + rz, rx * 0.14, 0.08, rz * 0.14);
}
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
}, "SunVisuals-WAV").start();
}
private static void playHitSound(MinecraftClient client) {
if (client.player == null || cfg.hitSoundType == 0) return;
if (cfg.hitSoundType == 5) {
playCustomWav("hit.wav");
return;
}
float vol = cfg.soundVolume;
switch (cfg.hitSoundType) {
case 1 -> client.player.playSound(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), 0.85f * vol, 1.45f);
case 2 -> client.player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f * vol, 1.25f);
case 3 -> client.player.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.0f * vol, 1.5f);
case 4 -> client.player.playSound(SoundEvents.ENTITY_ITEM_PICKUP, 0.9f * vol, 1.6f);
}
}
private static void playKillSound(MinecraftClient client) {
if (client.player == null || cfg.killSoundType == 0) return;
if (cfg.killSoundType == 5) {
playCustomWav("kill.wav");
return;
}
float vol = cfg.soundVolume;
switch (cfg.killSoundType) {
case 1 -> client.player.playSound(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 0.55f * vol, 1.3f);
case 2 -> client.player.playSound(SoundEvents.ENTITY_PLAYER_LEVELUP, 0.9f * vol, 1.15f);
case 3 -> client.player.playSound(SoundEvents.BLOCK_ANVIL_LAND, 0.6f * vol, 1.4f);
case 4 -> client.player.playSound(SoundEvents.ENTITY_ENDER_DRAGON_GROWL, 0.5f * vol, 1.35f);
}
}
public static int getAccentColor() {
if (cfg.themeMode == 2) {
return Color.HSBtoRGB((System.currentTimeMillis() % 4000L) / 4000.0f, 0.75f, 1.0f) | 0xFF000000;
}
if (cfg.themeMode == 1) {
return Color.HSBtoRGB(cfg.customHue, 0.78f, 1.0f) | 0xFF000000;
}
return switch (cfg.presetIndex) {
case 1 -> 0xFFFFAA00;
case 2 -> 0xFFA855F7;
case 3 -> 0xFF06B6D4;
case 4 -> 0xFFEF4444;
case 5 -> 0xFF10B981;
default -> 0xFFE5A9B8;
};
}
public static int getCosmeticColor() {
return switch (cfg.cosmeticColorMode) {
case 1 -> Color.HSBtoRGB(cfg.cosmeticHue, 0.85f, 1.0f) | 0xFF000000;
case 2 -> Color.HSBtoRGB((System.currentTimeMillis() % 3000L) / 3000.0f, 0.85f, 1.0f) | 0xFF000000;
case 3 -> 0xFFF8FAFC;
default -> getAccentColor();
};
}
public static void drawStyledText(DrawContext ctx, MinecraftClient client, String text, int x, int y, int color, boolean centered) {
if (cfg.customFont) {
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
} else {
if (centered) {
ctx.drawCenteredTextWithShadow(client.textRenderer, text, x, y, color);
} else {
ctx.drawTextWithShadow(client.textRenderer, text, x, y, color);
}
}
}
public static void drawRoundedBox(DrawContext ctx, int x, int y, int w, int h, int radius, int color) {
if (w <= 0 || h <= 0) return;
radius = Math.min(radius, Math.min(w / 2, h / 2));
if (radius <= 0) {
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
public static void drawSunLogo(DrawContext ctx, int x, int y, int size, int accent) {
drawRoundedBox(ctx, x, y, size, size, size / 2, (accent & 0x00FFFFFF) | 0x33000000);
int cx = x + size / 2;
int cy = y + size / 2;
int r = Math.max(2, size / 4);
drawRoundedBox(ctx, cx - r, cy - r, r * 2, r * 2, r, accent);
ctx.fill(cx - 1, y + 2, cx + 1, y + 4, accent);
ctx.fill(cx - 1, y + size - 4, cx + 1, y + size - 2, accent);
ctx.fill(x + 2, cy - 1, x + 4, cy + 1, accent);
ctx.fill(x + size - 4, cy - 1, x + size - 2, cy + 1, accent);
}
// ==================== ОТРИСОВКА МАСКОТОВ AI PETS ====================
public static void drawMascotAvatar(DrawContext ctx, int x, int y, int petType, int accent) {
switch (petType) {
case 1 -> { // Claude (Тёплый терракотовый маскот-искринка)
drawRoundedBox(ctx, x, y, 28, 28, 10, 0xFF2A1812);
drawRoundedBox(ctx, x + 5, y + 6, 18, 16, 7, 0xFFD97757);
ctx.fill(x + 9, y + 11, x + 12, y + 15, 0xFF1A100C);
ctx.fill(x + 16, y + 11, x + 19, y + 15, 0xFF1A100C);
ctx.fill(x + 12, y + 17, x + 16, y + 18, 0xFF1A100C);
}
case 2 -> { // Gemini (Сияющая звезда-близнец)
drawRoundedBox(ctx, x, y, 28, 28, 10, 0xFF131B2E);
drawRoundedBox(ctx, x + 5, y + 5, 18, 18, 9, 0xFF3B82F6);
ctx.fill(x + 13, y + 3, x + 15, y + 25, 0xFF93C5FD);
ctx.fill(x + 3, y + 13, x + 25, y + 15, 0xFF93C5FD);
ctx.fill(x + 10, y + 11, x + 12, y + 14, 0xFFFFFFFF);
ctx.fill(x + 16, y + 11, x + 18, y + 14, 0xFFFFFFFF);
}
case 3 -> { // DeepSeek (Синий китёнок)
drawRoundedBox(ctx, x, y, 28, 28, 10, 0xFF101D36);
drawRoundedBox(ctx, x + 4, y + 8, 20, 14, 7, 0xFF2563EB);
drawRoundedBox(ctx, x + 20, y + 6, 5, 7, 2, 0xFF60A5FA);
ctx.fill(x + 8, y + 12, x + 11, y + 15, 0xFFFFFFFF);
ctx.fill(x + 9, y + 13, x + 10, y + 14, 0xFF0F172A);
drawRoundedBox(ctx, x + 6, y + 17, 13, 4, 2, 0xFF93C5FD);
}
default -> { // GPT-4o (Изумрудный узел-робот)
drawRoundedBox(ctx, x, y, 28, 28, 10, 0xFF0F2620);
drawRoundedBox(ctx, x + 5, y + 5, 18, 18, 9, 0xFF10A37F);
drawRoundedBox(ctx, x + 8, y + 8, 12, 12, 6, 0xFF0F2620);
ctx.fill(x + 10, y + 12, x + 12, y + 15, 0xFF6EE7B7);
ctx.fill(x + 16, y + 12, x + 18, y + 15, 0xFF6EE7B7);
}
}
}
private void renderAiPetHud(DrawContext ctx, MinecraftClient client) {
int accent = getAccentColor();
int sw = client.getWindow().getScaledWidth();
int sh = client.getWindow().getScaledHeight();
int bob = (int) (Math.sin(System.currentTimeMillis() / 240.0) * 3);
int px = sw - 46;
int py = sh - 54 + bob;
drawRoundedBox(ctx, px - 1, py - 1, 30, 30, 11, (accent & 0x00FFFFFF) | 0x66000000);
drawMascotAvatar(ctx, px, py, cfg.aiPetType, accent);
String petTag = AI_PET_NAMES[cfg.aiPetType];
drawStyledText(ctx, client, petTag, px + 14, py + 31, accent, true);
if (!aiPetMessage.isEmpty() && System.currentTimeMillis() - aiPetMsgTime < 4500) {
int msgW = client.textRenderer.getWidth(aiPetMessage) + 16;
int bx = px - msgW - 8;
int by = py + 4;
drawRoundedBox(ctx, bx - 1, by - 1, msgW + 2, 22, 11, (accent & 0x00FFFFFF) | 0x55000000);
drawRoundedBox(ctx, bx, by, msgW, 20, 10, 0xEC101118);
drawStyledText(ctx, client, aiPetMessage, bx + 8, by + 6, 0xFFFFFFFF, false);
}
}
// ==================== ПРЕВЬЮ СТИВА С 15 ВИДАМИ КОСМЕТИКИ И ЦВЕТОМ ====================
public static void drawStevePreview(DrawContext ctx, int cx, int topY) {
double sc = cfg.cosmeticScale;
boolean on = cfg.cosmeticsEnabled;
int col = getCosmeticColor();
int colAlpha = (col & 0x00FFFFFF) | 0x99000000;
if (on && cfg.capeType > 0) {
int cw = (int) (24 * sc);
int ch = (int) (36 * sc);
drawRoundedBox(ctx, cx - cw / 2, topY + 18, cw, ch, 4, colAlpha);
if (cfg.capeType % 3 == 1) drawSunLogo(ctx, cx - 5, topY + 28, 10, 0xFFFFFFFF);
else if (cfg.capeType % 3 == 2) {
ctx.fill(cx - 5, topY + 33, cx + 5, topY + 35, 0xFFFFFFFF);
ctx.fill(cx - 1, topY + 28, cx + 1, topY + 40, 0xFFFFFFFF);
} else {
drawRoundedBox(ctx, cx - 4, topY + 30, 8, 8, 4, 0xFFFFFFFF);
}
}
if (on && cfg.wingType > 0) {
int span = (int) ((24 + (cfg.wingType % 5) * 2) * sc);
drawRoundedBox(ctx, cx - span, topY + 15, span - 5, 16, 6, colAlpha);
drawRoundedBox(ctx, cx + 5, topY + 15, span - 5, 16, 6, colAlpha);
}
// Классический скин Стива
ctx.fill(cx - 8, topY, cx + 8, topY + 16, 0xFFB88464);
ctx.fill(cx - 8, topY, cx + 8, topY + 4, 0xFF3B2718);
ctx.fill(cx - 8, topY + 4, cx - 6, topY + 6, 0xFF3B2718);
ctx.fill(cx + 6, topY + 4, cx + 8, topY + 6, 0xFF3B2718);
ctx.fill(cx - 6, topY + 7, cx - 4, topY + 9, 0xFFFFFFFF);
ctx.fill(cx - 4, topY + 7, cx - 2, topY + 9, 0xFF4338CA);
ctx.fill(cx + 4, topY + 7, cx + 6, topY + 9, 0xFFFFFFFF);
ctx.fill(cx + 2, topY + 7, cx + 4, topY + 9, 0xFF4338CA);
ctx.fill(cx - 4, topY + 12, cx + 4, topY + 15, 0xFF6B4228);
ctx.fill(cx - 8, topY + 16, cx + 8, topY + 38, 0xFF00A8A8);
ctx.fill(cx - 3, topY + 16, cx + 3, topY + 19, 0xFFB88464);
ctx.fill(cx - 13, topY + 16, cx - 8, topY + 23, 0xFF00A8A8);
ctx.fill(cx - 13, topY + 23, cx - 8, topY + 38, 0xFFB88464);
ctx.fill(cx + 8, topY + 16, cx + 13, topY + 23, 0xFF00A8A8);
ctx.fill(cx + 8, topY + 23, cx + 13, topY + 38, 0xFFB88464);
ctx.fill(cx - 8, topY + 38, cx - 1, topY + 56, 0xFF3B3F9E);
ctx.fill(cx + 1, topY + 38, cx + 8, topY + 56, 0xFF3B3F9E);
ctx.fill(cx - 8, topY + 56, cx - 1, topY + 60, 0xFF64748B);
ctx.fill(cx + 1, topY + 56, cx + 8, topY + 60, 0xFF64748B);
if (on && cfg.hatType > 0) {
int hw = (int) (26 * sc);
int style = (cfg.hatType - 1) % 5;
switch (style) {
case 0 -> {
drawRoundedBox(ctx, cx - hw / 2, topY - 3, hw, 4, 2, col);
drawRoundedBox(ctx, cx - hw / 3, topY - 6, (hw * 2) / 3, 4, 2, col);
drawRoundedBox(ctx, cx - hw / 6, topY - 9, hw / 3, 4, 1, col);
}
case 1 -> drawRoundedBox(ctx, cx - hw / 2 + 2, topY - 7, hw - 4, 3, 2, col);
case 2 -> {
drawRoundedBox(ctx, cx - 9, topY - 4, 18, 4, 1, col);
ctx.fill(cx - 8, topY - 7, cx - 6, topY - 4, col);
ctx.fill(cx - 1, topY - 8, cx + 1, topY - 4, col);
ctx.fill(cx + 6, topY - 7, cx + 8, topY - 4, col);
}
case 3 -> {
ctx.fill(cx - 11, topY - 5, cx - 8, topY + 1, col);
ctx.fill(cx + 8, topY - 5, cx + 11, topY + 1, col);
}
default -> {
drawRoundedBox(ctx, cx - 15, topY - 4, 4, 4, 2, col);
drawRoundedBox(ctx, cx + 11, topY - 4, 4, 4, 2, col);
}
}
}
}
// ==================== ТОЧНАЯ 3D-ПРИВЯЗКА КОСМЕТИКИ К ГОЛОВЕ И СПИНЕ ====================
private int[] worldToScreen(MinecraftClient client, Vec3d worldPos) {
Camera camera = client.gameRenderer.getCamera();
Vec3d camPos = camera.getCameraPos();
Vector3f rel = new Vector3f(
(float) (worldPos.x - camPos.x),
(float) (worldPos.y - camPos.y),
(float) (worldPos.z - camPos.z)
);
Quaternionf invRot = new Quaternionf(camera.getRotation()).conjugate();
rel.rotate(invRot);
if (rel.z >= -0.05f) return null;
double fov = client.options.getFov().getValue();
float halfH = client.getWindow().getScaledHeight() * 0.5f;
float halfW = client.getWindow().getScaledWidth() * 0.5f;
float scale = (float) (halfH / Math.tan(Math.toRadians(fov * 0.5)));
int sx = (int) (halfW + (rel.x / -rel.z) * scale);
int sy = (int) (halfH - (rel.y / -rel.z) * scale);
return new int[]{sx, sy};
}
private void drawProjectedLine(DrawContext ctx, MinecraftClient client, Vec3d p1, Vec3d p2, int color) {
int[] s1 = worldToScreen(client, p1);
int[] s2 = worldToScreen(client, p2);
if (s1 == null || s2 == null) return;
int dx = Math.abs(s2[0] - s1[0]);
int dy = Math.abs(s2[1] - s1[1]);
int steps = Math.max(dx, dy);
if (steps == 0) {
ctx.fill(s1[0], s1[1], s1[0] + 2, s1[1] + 2, color);
return;
}
int stepInc = Math.max(1, steps / (cfg.optimizeFps ? 26 : 42));
for (int i = 0; i <= steps; i += stepInc) {
int lx = s1[0] + (s2[0] - s1[0]) * i / steps;
int ly = s1[1] + (s2[1] - s1[1]) * i / steps;
ctx.fill(lx, ly, lx + 2, ly + 2, color);
}
}
private void drawProjectedCircle(DrawContext ctx, MinecraftClient client, Vec3d center, double radius, int color) {
int segs = cfg.optimizeFps ? 20 : 28;
Vec3d prev = null;
for (int i = 0; i <= segs; i++) {
double ang = (Math.PI * 2 * i) / segs;
Vec3d cur = center.add(Math.cos(ang) * radius, 0, Math.sin(ang) * radius);
if (prev != null) drawProjectedLine(ctx, client, prev, cur, color);
prev = cur;
}
}
private Vec3d rotateBodyOffset(double ox, double oy, double oz, float bodyYawDeg) {
double rad = Math.toRadians(-bodyYawDeg);
double cos = Math.cos(rad);
double sin = Math.sin(rad);
return new Vec3d(ox * cos - oz * sin, oy, ox * sin + oz * cos);
}
private Vec3d rotateHeadOffset(double ox, double oy, double oz, float headYawDeg, float pitchDeg) {
double pRad = Math.toRadians(pitchDeg);
double y1 = oy * Math.cos(pRad) - oz * Math.sin(pRad);
double z1 = oy * Math.sin(pRad) + oz * Math.cos(pRad);
double yRad = Math.toRadians(-headYawDeg);
return new Vec3d(ox * Math.cos(yRad) - z1 * Math.sin(yRad), y1, ox * Math.sin(yRad) + z1 * Math.cos(yRad));
}
@SuppressWarnings("rawtypes")
private void renderProjected3DVisuals(DrawContext ctx, MinecraftClient client) {
int accent = getAccentColor();
int rgbOnly = accent & 0x00FFFFFF;
long now = System.currentTimeMillis();
// 1. 15 Kill Effects
Iterator keIt = activeKillEffects.iterator();
while (keIt.hasNext()) {
ActiveKillEffect ke = (ActiveKillEffect) keIt.next();
float age = (now - ke.time) / 1450.0f;
if (age >= 1.0f) { keIt.remove(); continue; }
int alpha = (int) ((1.0f - age) * 245);
int col = (alpha << 24) | rgbOnly;
double sc = cfg.killEffectScale;
Vec3d base = new Vec3d(ke.x, ke.y, ke.z);
Vec3d mid = base.add(0, ke.height * 0.5, 0);
switch (ke.type) {
case 1 -> {
for (int k = 0; k < 5; k++) {
double ry = (k / 5.0) * ke.height + age * 0.7;
drawProjectedCircle(ctx, client, base.add(0, ry, 0), 0.45 * sc * (1.0 - age * 0.7), col);
}
}
case 2 -> {
drawProjectedCircle(ctx, client, mid, (0.25 + (1.0 - age) * 0.35) * sc, 0xFF050508);
for (int k = 0; k < 12; k++) {
double ang = age * 11.0 + k * (Math.PI * 2 / 12);
double r = (1.0 - age) * 1.55 * sc;
Vec3d outer = mid.add(Math.cos(ang) * r, Math.sin(ang * 0.5) * 0.5, Math.sin(ang) * r);
drawProjectedLine(ctx, client, outer, mid, col);
}
}
case 3 -> {
for (int k = 0; k < 16; k++) {
double a1 = k * 2.39996;
double dist = age * 2.2 * sc;
Vec3d end = mid.add(Math.cos(a1) * dist, Math.sin(k) * dist * 0.85, Math.sin(a1) * dist);
drawProjectedLine(ctx, client, mid, end, col);
}
}
case 4 -> {
for (int k = 0; k < 6; k++) {
double ang = k * (Math.PI / 3);
double startR = 1.9 * sc * (1.0 - Math.min(1.0f, age * 1.6f));
Vec3d p1 = mid.add(Math.cos(ang) * (startR + 0.9), 0.7 - k * 0.15, Math.sin(ang) * (startR + 0.9));
Vec3d p2 = mid.add(Math.cos(ang) * startR, -0.2, Math.sin(ang) * startR);
drawProjectedLine(ctx, client, p1, p2, col);
}
}
case 5 -> {
Vec3d top = base.add(0, 8.0, 0);
Vec3d z1 = base.add(0.28, 5.2, -0.2);
Vec3d z2 = base.add(-0.28, 2.6, 0.2);
drawProjectedLine(ctx, client, top, z1, (alpha << 24) | 0xFFFFFF);
drawProjectedLine(ctx, client, z1, z2, col);
drawProjectedLine(ctx, client, z2, base, (alpha << 24) | 0xFFFFFF);
drawProjectedCircle(ctx, client, base.add(0, 0.05, 0), age * 1.8 * sc, col);
}
case 6 -> {
Vec3d soul = base.add(0, age * 2.9, 0);
drawProjectedCircle(ctx, client, soul, 0.36 * sc, col);
drawProjectedLine(ctx, client, base, soul, (alpha / 2 << 24) | rgbOnly);
}
case 7 -> {
Vec3d top = base.add(0, ke.height + 0.55 * sc, 0);
for (int k = 0; k < 4; k++) {
double ang = k * Math.PI * 0.5 + age;
Vec3d side = mid.add(Math.cos(ang) * 0.58 * sc, 0, Math.sin(ang) * 0.58 * sc);
drawProjectedLine(ctx, client, top, side, col);
drawProjectedLine(ctx, client, base, side, col);
}
}
case 8 -> {
for (int k = 0; k < 10; k++) {
double ang = k * (Math.PI * 2 / 10);
double r = age * 1.25 * sc;
double hArc = Math.sin(age * Math.PI) * 1.65 * sc;
drawProjectedLine(ctx, client, base, base.add(Math.cos(ang) * r, hArc, Math.sin(ang) * r), (alpha << 24) | 0xEF4444);
}
}
case 9 -> {
drawProjectedCircle(ctx, client, mid, (0.3 + age * 1.9) * sc, col);
drawProjectedCircle(ctx, client, mid, (0.15 + age * 1.2) * sc, (alpha << 24) | 0xFFFFFF);
}
case 10 -> {
for (int k = 0; k < 8; k++) {
double hT = (k / 8.0) * 2.5 * sc;
double rT = (0.2 + (k / 8.0) * 0.85) * sc;
drawProjectedCircle(ctx, client, base.add(Math.sin(age * 12 + k) * 0.15, hT, Math.cos(age * 12 + k) * 0.15), rT, col);
}
}
case 11 -> {
for (int k = -2; k <= 2; k++) {
drawProjectedLine(ctx, client, base.add(k * 0.24 * sc, 0, 0), base.add(k * 0.24 * sc, (1.0 - age) * 2.1 * sc, 0), (alpha << 24) | 0x10B981);
}
}
case 12 -> {
Vec3d burst = base.add(0, 2.2, 0);
for (int k = 0; k < 14; k++) {
double ang = k * (Math.PI * 2 / 14);
drawProjectedLine(ctx, client, burst, burst.add(Math.cos(ang) * age * 1.5 * sc, Math.sin(k) * age, Math.sin(ang) * age * 1.5 * sc), col);
}
}
case 13 -> {
drawProjectedCircle(ctx, client, base.add(0, 0.05, 0), age * 2.5 * sc, col);
drawProjectedCircle(ctx, client, base.add(0, 0.12, 0), age * 2.0 * sc, col);
}
case 14 -> {
for (int k = 0; k < 6; k++) {
double ox = Math.cos(k) * 0.85 * sc, oz = Math.sin(k) * 0.85 * sc;
double dropY = (1.0 - age) * 3.1 + k * 0.3;
drawProjectedLine(ctx, client, base.add(ox, dropY + 0.6, oz), base.add(ox, dropY, oz), col);
}
}
case 15 -> {
drawProjectedCircle(ctx, client, base.add(0, 0.04, 0), 0.9 * sc * Math.sin(Math.min(1.0f, age * 1.5f) * Math.PI * 0.5), col);
drawProjectedLine(ctx, client, base, base.add(0, (1.0 - age) * 1.9, 0), (alpha << 24) | 0xA855F7);
}
}
}
// 2. Jump Circles
Iterator jcIt = jumpCirclesList.iterator();
while (jcIt.hasNext()) {
JumpCircle jc = (JumpCircle) jcIt.next();
float age = (now - jc.time) / 950.0f;
if (age >= 1.0f) { jcIt.remove(); continue; }
int alpha = (int) ((1.0f - age) * 235);
for (int r = 0; r < cfg.jumpCircleRings; r++) {
drawProjectedCircle(ctx, client, new Vec3d(jc.x, jc.y + r * 0.03, jc.z), 0.25 + age * (1.25 - r * 0.25), (alpha << 24) | rgbOnly);
}
}
// 3. Neon Trails
Iterator trIt = trailPoints.iterator();
TrailPoint prev = null;
while (trIt.hasNext()) {
TrailPoint tp = (TrailPoint) trIt.next();
float age = (now - tp.time) / 700.0f;
if (age >= 1.0f) { trIt.remove(); continue; }
if (prev != null) {
int alpha = (int) ((1.0f - age) * 220);
drawProjectedLine(ctx, client, new Vec3d(prev.x, prev.y, prev.z), new Vec3d(tp.x, tp.y, tp.z), (alpha << 24) | rgbOnly);
}
prev = tp;
}
// 4. Entity ESP
if (cfg.entityEsp) {
for (Entity e : client.world.getEntities()) {
if (e == client.player || !(e instanceof LivingEntity) || !e.isAlive()) continue;
if (e.squaredDistanceTo(client.player) > 1600) continue;
Box b = e.getBoundingBox();
Vec3d[] pts = {
new Vec3d(b.minX, b.minY, b.minZ), new Vec3d(b.maxX, b.minY, b.minZ),
new Vec3d(b.maxX, b.minY, b.maxZ), new Vec3d(b.minX, b.minY, b.maxZ),
new Vec3d(b.minX, b.maxY, b.minZ), new Vec3d(b.maxX, b.maxY, b.minZ),
new Vec3d(b.maxX, b.maxY, b.maxZ), new Vec3d(b.minX, b.maxY, b.maxZ)
};
int espCol = (0xCC << 24) | rgbOnly;
for (int i = 0; i < 4; i++) {
drawProjectedLine(ctx, client, pts[i], pts[(i + 1) % 4], espCol);
drawProjectedLine(ctx, client, pts[i + 4], pts[(i + 1) % 4 + 4], espCol);
drawProjectedLine(ctx, client, pts[i], pts[i + 4], espCol);
}
}
}
// 5. 3D Косметика с точной привязкой к голове (headYaw/pitch) и спине (bodyYaw)
if (cfg.cosmeticsEnabled && !client.options.getPerspective().isFirstPerson()) {
PlayerEntity p = client.player;
Vec3d base = new Vec3d(p.getX(), p.getY(), p.getZ());
float bodyYaw = p.bodyYaw;
float headYaw = p.getYaw();
float headPitch = p.getPitch();
double sc = cfg.cosmeticScale;
double t = now / 350.0;
int cosCol = getCosmeticColor();
int cosRgb = cosCol & 0x00FFFFFF;
// Шляпы (15 видов, привязаны к шее и повороту головы)
if (cfg.hatType > 0) {
Vec3d neck = base.add(0, p.isSneaking() ? 1.25 : 1.50, 0);
int hStyle = (cfg.hatType - 1) % 5;
int hVariant = (cfg.hatType - 1) / 5;
double radBase = (0.34 + hVariant * 0.06) * sc;
switch (hStyle) {
case 0 -> { // Конусные шляпы (China Hat / Witch / Samurai)
Vec3d top = neck.add(rotateHeadOffset(0, (0.68 + hVariant * 0.08) * sc, 0, headYaw, headPitch));
int segs = 18;
Vec3d prevPt = null;
for (int i = 0; i <= segs; i++) {
double a = (Math.PI * 2 * i) / segs;
Vec3d rim = neck.add(rotateHeadOffset(Math.cos(a) * radBase * 1.4, 0.36 * sc, Math.sin(a) * radBase * 1.4, headYaw, headPitch));
if (prevPt != null) drawProjectedLine(ctx, client, prevPt, rim, cosCol);
if (i % 2 == 0) drawProjectedLine(ctx, client, rim, top, (0xAA << 24) | cosRgb);
prevPt = rim;
}
}
case 1 -> { // Нимбы / Ореолы (Neon Halo / Angel Ring / Astronaut)
int segs = 20;
Vec3d prevPt = null;
double lift = 0.56 + Math.sin(t) * 0.025;
for (int i = 0; i <= segs; i++) {
double a = (Math.PI * 2 * i) / segs;
Vec3d pt = neck.add(rotateHeadOffset(Math.cos(a) * radBase, lift, Math.sin(a) * radBase, headYaw, headPitch));
if (prevPt != null) drawProjectedLine(ctx, client, prevPt, pt, cosCol);
prevPt = pt;
}
}
case 2 -> { // Короны и Тиары (Sun Crown / Crystal Tiara / Top Hat)
int spikes = 6 + hVariant * 2;
for (int i = 0; i < spikes; i++) {
double a1 = (Math.PI * 2 * i) / spikes + t * 0.2;
double a2 = (Math.PI * 2 * (i + 1)) / spikes + t * 0.2;
double aMid = (a1 + a2) * 0.5;
Vec3d p1 = neck.add(rotateHeadOffset(Math.cos(a1) * 0.28 * sc, 0.42, Math.sin(a1) * 0.28 * sc, headYaw, headPitch));
Vec3d p2 = neck.add(rotateHeadOffset(Math.cos(a2) * 0.28 * sc, 0.42, Math.sin(a2) * 0.28 * sc, headYaw, headPitch));
Vec3d pm = neck.add(rotateHeadOffset(Math.cos(aMid) * 0.31 * sc, (0.60 + hVariant * 0.05) * sc, Math.sin(aMid) * 0.31 * sc, headYaw, headPitch));
drawProjectedLine(ctx, client, p1, p2, cosCol);
drawProjectedLine(ctx, client, p1, pm, cosCol);
drawProjectedLine(ctx, client, p2, pm, cosCol);
}
}
case 3 -> { // Рожки и Ушки (Cyber Horns / Cat Ears / Viking)
for (int side = -1; side <= 1; side += 2) {
Vec3d h1 = neck.add(rotateHeadOffset(side * 0.19 * sc, 0.40, 0.02, headYaw, headPitch));
Vec3d h2 = neck.add(rotateHeadOffset(side * (0.32 + hVariant * 0.04) * sc, 0.62 * sc, 0.08, headYaw, headPitch));
Vec3d h3 = neck.add(rotateHeadOffset(side * 0.22 * sc, (0.76 - hVariant * 0.06) * sc, 0.14, headYaw, headPitch));
drawProjectedLine(ctx, client, h1, h2, cosCol);
drawProjectedLine(ctx, client, h2, h3, 0xFFFFFFFF);
}
}
default -> { // Орбиты и Пропеллер (Orbit Spheres / Propeller / Void Prism)
int orbs = 3 + hVariant;
for (int k = 0; k < orbs; k++) {
double ang = t * 1.5 + k * (Math.PI * 2 / orbs);
Vec3d orb = neck.add(rotateHeadOffset(Math.cos(ang) * 0.48 * sc, 0.48, Math.sin(ang) * 0.48 * sc, headYaw, headPitch));
drawProjectedCircle(ctx, client, orb, 0.06 * sc, cosCol);
}
}
}
}
// Крылья (15 видов, привязаны к центру спины bodyYaw)
if (cfg.wingType > 0) {
double flap = Math.sin(now / 170.0) * 0.28;
double backY = p.isSneaking() ? 1.12 : 1.32;
int wStyle = (cfg.wingType - 1) % 5;
int wVariant = (cfg.wingType - 1) / 5;
for (int side = -1; side <= 1; side += 2) {
double span = (0.78 + wVariant * 0.14) * sc;
double tx = side * (span * Math.cos(flap));
double tz = -0.16 - Math.abs(span * Math.sin(flap)) * 0.55;
Vec3d rootTop = base.add(rotateBodyOffset(side * 0.11, backY, -0.15, bodyYaw));
Vec3d rootBot = base.add(rotateBodyOffset(side * 0.11, backY - 0.24, -0.15, bodyYaw));
Vec3d tipTop = base.add(rotateBodyOffset(tx, backY + (0.42 + wVariant * 0.08) * sc, tz, bodyYaw));
Vec3d tipBot = base.add(rotateBodyOffset(tx * 0.85, backY - 0.34 * sc, tz - 0.05, bodyYaw));
if (wStyle == 0 || wStyle == 1) {
drawProjectedLine(ctx, client, rootTop, tipTop, cosCol);
drawProjectedLine(ctx, client, tipTop, tipBot, cosCol);
drawProjectedLine(ctx, client, rootBot, tipBot, (0xBB << 24) | cosRgb);
if (wVariant >= 1) {
Vec3d midTip = base.add(rotateBodyOffset(tx * 0.92, backY + 0.05 * sc, tz - 0.03, bodyYaw));
drawProjectedLine(ctx, client, rootTop, midTip, 0xCCFFFFFF);
}
} else if (wStyle == 2) {
int blades = 3 + wVariant;
for (int b = 0; b < blades; b++) {
Vec3d rB = base.add(rotateBodyOffset(side * 0.12, backY + 0.22 - b * 0.18, -0.16, bodyYaw));
Vec3d tB = base.add(rotateBodyOffset(tx * (1.0 - b * 0.12), backY + 0.34 - b * 0.18, tz, bodyYaw));
drawProjectedLine(ctx, client, rB, tB, cosCol);
}
} else if (wStyle == 3) {
drawProjectedCircle(ctx, client, base.add(rotateBodyOffset(tx * 0.55, backY + 0.18, tz, bodyYaw)), (0.24 + wVariant * 0.04) * sc, cosCol);
drawProjectedCircle(ctx, client, base.add(rotateBodyOffset(tx * 0.45, backY - 0.15, tz, bodyYaw)), 0.17 * sc, 0xCCFFFFFF);
} else {
drawProjectedLine(ctx, client, rootTop, tipTop, cosCol);
drawProjectedLine(ctx, client, rootTop, tipBot, 0xFFFFFFFF);
drawProjectedLine(ctx, client, rootBot, tipTop, cosCol);
}
}
}
// Плащи с логотипами (15 видов, привязаны к плечам спины bodyYaw)
if (cfg.capeType > 0) {
double topY = p.isSneaking() ? 1.24 : 1.44;
double speed = Math.min(1.0, p.getVelocity().horizontalLength() * 3.5);
double sway = 0.15 + speed * 0.44 + Math.sin(now / 220.0) * 0.035;
double w = 0.26 * sc;
double botY = topY - 0.88 * sc;
Vec3d tl = base.add(rotateBodyOffset(-w, topY, -0.16, bodyYaw));
Vec3d tr = base.add(rotateBodyOffset(w, topY, -0.16, bodyYaw));
Vec3d bl = base.add(rotateBodyOffset(-w, botY, -0.16 - sway, bodyYaw));
Vec3d br = base.add(rotateBodyOffset(w, botY, -0.16 - sway, bodyYaw));
drawProjectedLine(ctx, client, tl, tr, cosCol);
drawProjectedLine(ctx, client, tl, bl, cosCol);
drawProjectedLine(ctx, client, tr, br, cosCol);
drawProjectedLine(ctx, client, bl, br, cosCol);
double midY = (topY + botY) * 0.5;
double midZ = -0.16 - sway * 0.5;
int cLogo = (cfg.capeType - 1) % 5;
if (cLogo == 0) {
Vec3d cTop = base.add(rotateBodyOffset(0, midY + 0.18 * sc, midZ, bodyYaw));
Vec3d cBot = base.add(rotateBodyOffset(0, midY - 0.18 * sc, midZ, bodyYaw));
Vec3d cLeft = base.add(rotateBodyOffset(-0.14 * sc, midY, midZ, bodyYaw));
Vec3d cRight = base.add(rotateBodyOffset(0.14 * sc, midY, midZ, bodyYaw));
drawProjectedLine(ctx, client, cTop, cRight, cosCol);
drawProjectedLine(ctx, client, cRight, cBot, cosCol);
drawProjectedLine(ctx, client, cBot, cLeft, cosCol);
drawProjectedLine(ctx, client, cLeft, cTop, cosCol);
} else if (cLogo == 1) {
Vec3d p1 = base.add(rotateBodyOffset(-0.14 * sc, midY - 0.06 * sc, midZ, bodyYaw));
Vec3d p2 = base.add(rotateBodyOffset(0.14 * sc, midY - 0.06 * sc, midZ, bodyYaw));
Vec3d p3 = base.add(rotateBodyOffset(0, midY + 0.14 * sc, midZ, bodyYaw));
drawProjectedLine(ctx, client, p1, p2, cosCol);
drawProjectedLine(ctx, client, p1, p3, cosCol);
drawProjectedLine(ctx, client, p2, p3, cosCol);
} else if (cLogo == 2) {
drawProjectedLine(ctx, client, base.add(rotateBodyOffset(-0.14 * sc, midY + 0.14 * sc, midZ, bodyYaw)), base.add(rotateBodyOffset(0.14 * sc, midY - 0.14 * sc, midZ, bodyYaw)), cosCol);
drawProjectedLine(ctx, client, base.add(rotateBodyOffset(0.14 * sc, midY + 0.14 * sc, midZ, bodyYaw)), base.add(rotateBodyOffset(-0.14 * sc, midY - 0.14 * sc, midZ, bodyYaw)), cosCol);
} else if (cLogo == 3) {
Vec3d b1 = base.add(rotateBodyOffset(0.05 * sc, midY + 0.18 * sc, midZ, bodyYaw));
Vec3d b2 = base.add(rotateBodyOffset(-0.08 * sc, midY, midZ, bodyYaw));
Vec3d b3 = base.add(rotateBodyOffset(0.08 * sc, midY, midZ, bodyYaw));
Vec3d b4 = base.add(rotateBodyOffset(-0.05 * sc, midY - 0.18 * sc, midZ, bodyYaw));
drawProjectedLine(ctx, client, b1, b2, cosCol);
drawProjectedLine(ctx, client, b2, b3, cosCol);
drawProjectedLine(ctx, client, b3, b4, cosCol);
} else {
for (int k = 1; k <= 3; k++) {
double f = k / 4.0;
Vec3d l1 = base.add(rotateBodyOffset(-w, MathHelper.lerp(f, topY, botY), MathHelper.lerp(f, -0.16, -0.16 - sway), bodyYaw));
Vec3d l2 = base.add(rotateBodyOffset(w, MathHelper.lerp(f, topY, botY), MathHelper.lerp(f, -0.16, -0.16 - sway), bodyYaw));
drawProjectedLine(ctx, client, l1, l2, (0xAA << 24) | cosRgb);
}
}
}
}
}
// ==================== 2D ВИЗУАЛЫ (DYNAMIC ISLAND, KEYSTROKES, ARMOR/TOTEM, TARGET HUD) ====================
private void renderCustomCrosshair(DrawContext ctx, MinecraftClient client) {
int cx = client.getWindow().getScaledWidth() / 2;
int cy = client.getWindow().getScaledHeight() / 2;
int accent = getAccentColor();
int len = cfg.crosshairSize;
int gap = 3;
if (cfg.crosshairDot) {
ctx.fill(cx - 1, cy - 1, cx + 1, cy + 1, 0xFFFFFFFF);
}
ctx.fill(cx - gap - len, cy - 1, cx - gap, cy + 1, accent);
ctx.fill(cx + gap, cy - 1, cx + gap + len, cy + 1, accent);
ctx.fill(cx - 1, cy - gap - len, cx + 1, cy - gap, accent);
ctx.fill(cx - 1, cy + gap, cx + 1, cy + gap + len, accent);
}
private void renderKeystrokes(DrawContext ctx, MinecraftClient client) {
int accent = getAccentColor();
int bx = cfg.keysX, by = cfg.keysY, s = 23, g = 3;
drawKeyCap(ctx, client, bx + s + g, by, s, s, "W", client.options.forwardKey.isPressed(), accent);
drawKeyCap(ctx, client, bx, by + s + g, s, s, "A", client.options.leftKey.isPressed(), accent);
drawKeyCap(ctx, client, bx + s + g, by + s + g, s, s, "S", client.options.backKey.isPressed(), accent);
drawKeyCap(ctx, client, bx + (s + g) * 2, by + s + g, s, s, "D", client.options.rightKey.isPressed(), accent);
int row2Y = by + (s + g) * 2;
int totalW = s * 3 + g * 2;
if (cfg.keystrokesCps) {
int halfW = (totalW - g) / 2;
drawKeyCap(ctx, client, bx, row2Y, halfW, 17, "LMB " + currentCps, client.options.attackKey.isPressed(), accent);
drawKeyCap(ctx, client, bx + halfW + g, row2Y, halfW, 17, "RMB", client.options.useKey.isPressed(), accent);
drawKeyCap(ctx, client, bx, row2Y + 17 + g, totalW, 15, "SPACE", client.options.jumpKey.isPressed(), accent);
} else {
drawKeyCap(ctx, client, bx, row2Y, totalW, 16, "SPACE", client.options.jumpKey.isPressed(), accent);
}
}
private void drawKeyCap(DrawContext ctx, MinecraftClient client, int x, int y, int w, int h, String label, boolean pressed, int accent) {
drawRoundedBox(ctx, x, y, w, h, 7, pressed ? ((accent & 0x00FFFFFF) | 0x66000000) : 0xCC12131A);
if (pressed) ctx.fill(x + 6, y + h - 1, x + w - 6, y + h, accent);
drawStyledText(ctx, client, label, x + w / 2, y + (h - 7) / 2, pressed ? accent : 0xFFE2E8F0, true);
}
private void renderArmorAndTotemHud(DrawContext ctx, MinecraftClient client) {
int sw = client.getWindow().getScaledWidth();
int sh = client.getWindow().getScaledHeight();
int x = sw / 2 + 12;
int y = sh - 54;
int slot = 0;
for (int i = 3; i >= 0; i--) {
var stack = client.player.getInventory().getStack(36 + i);
if (!stack.isEmpty()) {
ctx.drawItem(stack, x + slot * 18, y);
ctx.drawStackOverlay(client.textRenderer, stack, x + slot * 18, y);
slot++;
}
}
}
private void renderDynamicIsland(DrawContext ctx, MinecraftClient client) {
int accent = getAccentColor();
int fps = client.getCurrentFps();
int ping = 0;
if (client.getNetworkHandler() != null && client.player != null && client.getNetworkHandler().getPlayerListEntry(client.player.getUuid()) != null) {
ping = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid()).getLatency();
}
boolean inCombat = currentTarget != null && (System.currentTimeMillis() - lastHitTime < 5000);
boolean hasMusic = currentTrack != null && !currentTrack.isEmpty() && cfg.islandMode == 0;
String label;
if (inCombat) {
long leftMs = Math.max(0, 5000 - (System.currentTimeMillis() - lastHitTime));
label = "§cCombat §7| §f" + String.format("%.1fs", leftMs / 1000.0) + " §7| §f" + currentTarget.getName().getString();
} else if (hasMusic) {
label = currentTrack;
} else if (cfg.islandMode == 2 && client.player != null) {
label = "XYZ: §f" + (int) client.player.getX() + " " + (int) client.player.getY() + " " + (int) client.player.getZ() + " §7| §f" + fps + " FPS";
} else {
label = "SunVisuals §7| §f" + fps + " FPS §7| §f" + ping + "ms";
}
int maxTextW = 175;
int textW = client.textRenderer.getWidth(label);
int visibleW = Math.min(maxTextW, textW);
float targetWidth = Math.max(150, visibleW + 46);
islandAnimWidth += (targetWidth - islandAnimWidth) * 0.16f;
int w = (int) islandAnimWidth, h = 24;
int x = (client.getWindow().getScaledWidth() - w) / 2, y = 8;
drawRoundedBox(ctx, x - 1, y - 1, w + 2, h + 2, 12, (accent & 0x00FFFFFF) | 0x55000000);
drawRoundedBox(ctx, x, y, w, h, 12, 0xE8101117);
drawSunLogo(ctx, x + 5, y + 3, 18, accent);
int textStartX = x + 27;
int textClipW = w - 44;
ctx.enableScissor(textStartX, y, textStartX + textClipW, y + h);
if (textW > textClipW) {
String scrollStr = label + "   •   " + label;
int loopW = client.textRenderer.getWidth(label + "   •   ");
int offset = (int) ((System.currentTimeMillis() / 32L) % Math.max(1, loopW));
drawStyledText(ctx, client, scrollStr, textStartX - offset, y + 8, hasMusic ? accent : 0xFFFFFFFF, false);
} else {
drawStyledText(ctx, client, label, textStartX, y + 8, hasMusic ? accent : 0xFFFFFFFF, false);
}
ctx.disableScissor();
if (hasMusic) {
int eqX = x + w - 14;
for (int b = 0; b < 3; b++) {
int barH = 3 + (int) ((Math.sin(System.currentTimeMillis() / 130.0 + b * 1.7) + 1.0) * 4.5);
ctx.fill(eqX + b * 3, y + 17 - barH, eqX + b * 3 + 2, y + 17, accent);
}
}
}
private void renderTargetHud(DrawContext ctx, MinecraftClient client, LivingEntity target) {
int accent = getAccentColor();
int width = 156, height = 48;
drawRoundedBox(ctx, cfg.hudX - 1, cfg.hudY - 1, width + 2, height + 2, 13, (accent & 0x00FFFFFF) | 0x55000000);
drawRoundedBox(ctx, cfg.hudX, cfg.hudY, width, height, 12, cfg.targetHudGlass ? 0xD8111219 : 0xF5111219);
drawRoundedBox(ctx, cfg.hudX + 7, cfg.hudY + 7, 34, 34, 10, 0xFF1B1C27);
String name = target.getName().getString();
String initial = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
drawStyledText(ctx, client, initial, cfg.hudX + 24, cfg.hudY + 20, accent, true);
String trimmedName = client.textRenderer.trimToWidth(name, 98);
drawStyledText(ctx, client, trimmedName, cfg.hudX + 47, cfg.hudY + 9, 0xFFFFFFFF, false);
float hp = Math.max(0, target.getHealth());
float maxHp = Math.max(1, target.getMaxHealth());
float ratio = Math.min(1.0f, hp / maxHp);
int barX = cfg.hudX + 47, barY = cfg.hudY + 25, barWidth = 100, barHeight = 14;
drawRoundedBox(ctx, barX, barY, barWidth, barHeight, 7, 0xFF212230);
int fillW = Math.max(8, (int) (barWidth * ratio));
if (hp > 0) drawRoundedBox(ctx, barX, barY, fillW, barHeight, 7, accent);
String hpText = String.format("%.1f HP", hp);
drawStyledText(ctx, client, hpText, barX + barWidth / 2, barY + 3, 0xFFFFFFFF, true);
}
// Безопасное чтение заголовка медиаплеера без спецсимволов
private static String fetchMediaTitleSafe() {
String os = System.getProperty("os.name", "").toLowerCase();
if (!os.contains("win")) return "";
try {
ProcessBuilder pb = new ProcessBuilder("tasklist", "/v", "/fo", "csv", "/nh");
pb.redirectErrorStream(true);
Process p = pb.start();
try (BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
String line;
while ((line = reader.readLine()) != null) {
String low = line.toLowerCase();
if (low.contains("spotify.exe") || low.contains("yandexmusic.exe") || low.contains("aimp.exe") || low.contains("vlc.exe")) {
String[] parts = line.split("","");
if (parts.length >= 9) {
String title = parts[parts.length - 1].replace(""", "").trim();
if (!title.isEmpty() && !title.equalsIgnoreCase("N/A") && !title.equalsIgnoreCase("Spotify") && !title.equalsIgnoreCase("Spotify Free")) {
return title;
}
}
}
}
}
} catch (Exception ignored) {}
return "";
}
public static void saveConfig() {
try (FileWriter writer = new FileWriter(CONFIG_FILE)) {
GSON.toJson(cfg, writer);
} catch (Exception ignored) {}
}
public static void loadConfig() {
if (!CONFIG_FILE.exists()) return;
try (FileReader reader = new FileReader(CONFIG_FILE)) {
ModConfig loaded = GSON.fromJson(reader, ModConfig.class);
if (loaded != null) cfg = loaded;
} catch (Exception ignored) {}
}
// ==================== КАСТОМНОЕ ГЛАВНОЕ МЕНЮ + ПРИВЕТСТВИЕ ====================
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
// Приветствие «Здравствуйте, [Юзер]!» с логотипом при загрузке
long elapsed = System.currentTimeMillis() - bootTime;
if (elapsed < 7000) {
String userName = (this.client != null && this.client.getSession() != null) ? this.client.getSession().getUsername() : "Юзер";
String greet = "Здравствуйте, §l" + userName + "§r!";
int gw = this.textRenderer.getWidth(greet) + 38;
int gx = (w - gw) / 2;
int gy = 16;
drawRoundedBox(ctx, gx - 1, gy - 1, gw + 2, 26, 13, (accent & 0x00FFFFFF) | 0x66000000);
drawRoundedBox(ctx, gx, gy, gw, 24, 12, 0xEA111218);
drawSunLogo(ctx, gx + 5, gy + 3, 18, accent);
drawStyledText(ctx, this.client, greet, gx + 28, gy + 8, 0xFFFFFFFF, false);
}
int centerX = w / 2;
int topY = h / 2 - 95;
drawSunLogo(ctx, centerX - 21, topY - 46, 42, accent);
drawStyledText(ctx, this.client, "§lSUN VISUALS", centerX, topY + 6, 0xFFFFFFFF, true);
drawStyledText(ctx, this.client, "§7v5.0 Recode • 1.21.11", centerX, topY + 19, accent, true);
int btnW = 190, btnH = 25;
int btnX = centerX - btnW / 2, btnY = topY + 42;
drawMenuButton(ctx, btnX, btnY, btnW, btnH, "Одиночная игра", mouseX, mouseY, accent);
drawMenuButton(ctx, btnX, btnY + 31, btnW, btnH, "Сетевая игра", mouseX, mouseY, accent);
drawMenuButton(ctx, btnX, btnY + 62, btnW, btnH, "Настройки", mouseX, mouseY, accent);
drawMenuButton(ctx, btnX, btnY + 93, btnW, btnH, "Выйти из игры", mouseX, mouseY, accent);
drawMenuButton(ctx, 14, h - 34, 180, 23, "Фон: " + BG_NAMES[cfg.bgIndex], mouseX, mouseY, accent);
drawMenuButton(ctx, w - 194, h - 34, 180, 23, "Тема: " + (cfg.themeMode == 2 ? "Rainbow" : (cfg.themeMode == 1 ? "Custom" : PRESET_NAMES[cfg.presetIndex])), mouseX, mouseY, accent);
}
private void drawMenuButton(DrawContext ctx, int x, int y, int w, int h, String text, int mx, int my, int accent) {
boolean hovered = mx >= x && mx <= x + w && my >= y && my <= y + h;
drawRoundedBox(ctx, x, y, w, h, 11, hovered ? 0xEC1B1C26 : 0xC4101118);
if (hovered) ctx.fill(x + 12, y + h - 1, x + w - 12, y + h, accent);
drawStyledText(ctx, this.client, text, x + w / 2, y + (h - 8) / 2, hovered ? accent : 0xFFE2E8F0, true);
}
private void renderAnimatedBackground(DrawContext ctx, int w, int h, int accent) {
ctx.fill(0, 0, w, h, 0xFF09090E);
long t = System.currentTimeMillis();
switch (cfg.bgIndex) {
case 0 -> {
int count = 38;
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
if (dx * dx + dy * dy < 5200) {
int steps = Math.max(Math.abs((int) pX[j] - x1), Math.abs((int) pY[j] - y1)) / 4;
for (int s = 0; s <= steps; s++) {
int lx = x1 + ((int) pX[j] - x1) * s / Math.max(1, steps);
int ly = y1 + ((int) pY[j] - y1) * s / Math.max(1, steps);
ctx.fill(lx, ly, lx + 1, ly + 1, (accent & 0x00FFFFFF) | 0x38000000);
}
}
}
}
}
case 1 -> {
for (int y = 0; y < h; y += 4) {
int alpha = (int) (((float) y / Math.max(1, h)) * 70);
ctx.fill(0, y, w, y + 4, (alpha << 24) | (accent & 0x00FFFFFF));
}
for (int i = 0; i < 45; i++) {
int ex = (i * 83 + (int) (Math.sin(t / 600.0 + i) * 18)) % Math.max(1, w);
if (ex < 0) ex += w;
int ey = h - ((i * 47 + (int) (t / 22)) % Math.max(1, h));
ctx.fill(ex, ey, ex + 2, ey + 2, accent);
}
}
case 2 -> {
for (int x = 0; x < w; x += 6) {
int yBase = (int) (h * 0.55 + Math.sin(x * 0.012 + t * 0.002) * 35 + Math.cos(x * 0.008 - t * 0.0015) * 45);
ctx.fill(x, yBase, x + 6, h, (accent & 0x00FFFFFF) | 0x22000000);
ctx.fill(x, yBase, x + 6, yBase + 2, (accent & 0x00FFFFFF) | 0x77000000);
}
}
case 3 -> {
int cx = w / 2, cy = h / 2;
for (int i = 0; i < 70; i++) {
double angle = i * 2.39996;
double progress = ((t * 0.04 + i * 19) % 260) / 260.0;
int sx = cx + (int) (Math.cos(angle) * progress * cx * 1.2);
int sy = cy + (int) (Math.sin(angle) * progress * cy * 1.2);
int size = progress > 0.65 ? 2 : 1;
ctx.fill(sx, sy, sx + size, sy + size, (i % 4 == 0) ? accent : 0xAAFFFFFF);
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
int btnW = 190, btnH = 25, btnX = w / 2 - btnW / 2, btnY = h / 2 - 95 + 42;
if (inBox(mx, my, btnX, btnY, btnW, btnH)) { this.client.setScreen(new SelectWorldScreen(this)); return true; }
if (inBox(mx, my, btnX, btnY + 31, btnW, btnH)) { this.client.setScreen(new MultiplayerScreen(this)); return true; }
if (inBox(mx, my, btnX, btnY + 62, btnW, btnH)) { this.client.setScreen(new OptionsScreen(this, this.client.options)); return true; }
if (inBox(mx, my, btnX, btnY + 93, btnW, btnH)) { this.client.scheduleStop(); return true; }
if (inBox(mx, my, 14, h - 34, 180, 23)) { cfg.bgIndex = (cfg.bgIndex + 1) % BG_NAMES.length; saveConfig(); return true; }
if (inBox(mx, my, w - 194, h - 34, 180, 23)) {
if (cfg.themeMode == 0) {
cfg.presetIndex++;
if (cfg.presetIndex >= PRESET_NAMES.length) { cfg.presetIndex = 0; cfg.themeMode = 2; }
} else { cfg.themeMode = 0; }
saveConfig();
return true;
}
return super.mouseClicked(click, doubled);
}
private boolean inBox(double mx, double my, int x, int y, int w, int h) {
return mx >= x && mx <= x + w && my >= y && my <= y + h;
}
}
// ==================== ПОЛНОСТЬЮ СКРУГЛЁННЫЙ CLICKGUI (С НАСТРОЙКАМИ ПО ПКМ И БЕЗ UID) ====================
public static class ClickGuiScreen extends Screen {
private int activeTab = 0;
private static final String[] TABS = {"Интерфейс", "Визуалы", "Косметика", "Звуки", "Misc / AI", "Оптимизация"};
private static final String[] TAB_GROUPS = {"ОСНОВНЫЕ", "ОСНОВНЫЕ", "ПЕРСОНАЖ", "ПЕРСОНАЖ", "ОСТАЛЬНОЕ", "ОСТАЛЬНОЕ"};
private int expandedSetting = -1;
private String searchQuery = "";
private boolean typingSearch = false;
private boolean editingAutoGg = false;
private boolean draggingHud = false;
private boolean draggingKeys = false;
private int dragOffsetX = 0;
private int dragOffsetY = 0;
public ClickGuiScreen() {
super(Text.literal("SunVisuals 5.0"));
}
@Override
public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
int accent = getAccentColor();
int w = 450;
int h = 315;
int x = (this.width - w) / 2;
int y = (this.height - h) / 2;
// Внешнее мягкое свечение и полностью скруглённый корпус (radius = 18)
drawRoundedBox(ctx, x - 2, y - 2, w + 4, h + 4, 20, (accent & 0x00FFFFFF) | 0x33000000);
drawRoundedBox(ctx, x, y, w, h, 18, 0xF4121216);
// Левая скруглённая панель навигации
int sideW = 122;
drawRoundedBox(ctx, x + 6, y + 6, sideW, h - 12, 14, 0xFF17171D);
drawSunLogo(ctx, x + 15, y + 14, 18, accent);
drawStyledText(ctx, this.client, "§lSunVisuals", x + 38, y + 18, 0xFFFFFFFF, false);
// Поиск (полностью скруглённый)
int searchY = y + 40;
drawRoundedBox(ctx, x + 12, searchY, sideW - 12, 20, 9, typingSearch ? 0xFF252530 : 0xFF1E1E26);
String sText = searchQuery.isEmpty() ? (typingSearch ? "§f|" : "§7Поиск...") : "§f" + searchQuery + (typingSearch ? "|" : "");
drawStyledText(ctx, this.client, sText, x + 19, searchY + 6, 0xFFCBD5E1, false);
// Вкладки навигации
int curY = y + 68;
String lastGroup = "";
for (int i = 0; i < TABS.length; i++) {
if (!TAB_GROUPS[i].equals(lastGroup)) {
lastGroup = TAB_GROUPS[i];
drawStyledText(ctx, this.client, "§8" + lastGroup, x + 16, curY, 0xFF64748B, false);
curY += 12;
}
boolean selected = (activeTab == i && searchQuery.isEmpty());
boolean hovered = inBox(mouseX, mouseY, x + 11, curY, sideW - 10, 21);
if (selected || hovered) {
drawRoundedBox(ctx, x + 11, curY, sideW - 10, 21, 9, selected ? 0xFF252530 : 0xFF1D1D25);
}
if (selected) {
drawRoundedBox(ctx, x + 11, curY + 5, 2, 11, 1, accent);
}
drawStyledText(ctx, this.client, TABS[i], x + 19, curY + 7, selected ? accent : 0xFFCBD5E1, false);
curY += 24;
}
// Профиль снизу (без UID, с иконкой темы справа как на скриншоте)
int profY = y + h - 38;
drawRoundedBox(ctx, x + 11, profY, sideW - 10, 27, 10, 0xFF1D1D25);
drawSunLogo(ctx, x + 15, profY + 4, 19, accent);
String pName = (this.client != null && this.client.player != null) ? this.client.player.getName().getString() : "Player";
String trimName = this.textRenderer.trimToWidth(pName, 58);
drawStyledText(ctx, this.client, "§f" + trimName, x + 38, profY + 5, 0xFFFFFFFF, false);
drawStyledText(ctx, this.client, "§7Recode 5.0", x + 38, profY + 15, accent, false);
// Правая область контента
int contentX = x + sideW + 18;
int contentY = y + 15;
int contentW = w - sideW - 28;
String crumb = searchQuery.isEmpty() ? ("Главная  §8>  §f" + TABS[activeTab]) : ("Поиск  §8>  §f" + searchQuery);
drawStyledText(ctx, this.client, crumb, contentX, contentY + 2, 0xFFCBD5E1, false);
// Скруглённая капсула палитры справа вверху (как на скриншоте)
int pillW = 58;
int pillX = contentX + contentW - pillW;
drawRoundedBox(ctx, pillX, contentY - 2, pillW, 18, 9, 0xFF1E1E26);
drawRoundedBox(ctx, pillX + 4, contentY + 2, 10, 10, 5, 0xFFE5A9B8);
drawRoundedBox(ctx, pillX + 17, contentY + 2, 10, 10, 5, 0xFFFFAA00);
drawRoundedBox(ctx, pillX + 30, contentY + 2, 10, 10, 5, 0xFF06B6D4);
drawRoundedBox(ctx, pillX + 43, contentY + 2, 10, 10, 5, Color.HSBtoRGB((System.currentTimeMillis() % 3000L) / 3000f, 0.8f, 1f) | 0xFF000000);
// Подсказка про ПКМ
drawStyledText(ctx, this.client, "§8ПКМ по функции — настройки", contentX, contentY + 15, 0xFF64748B, false);
int cardY = contentY + 28;
int cardH = h - 50;
drawRoundedBox(ctx, contentX, cardY, contentW, cardH, 13, 0xFF17171D);
int innerX = contentX + 10;
int innerW = contentW - 20;
int rowY = cardY + 10;
if (!searchQuery.isEmpty()) {
drawStyledText(ctx, this.client, "§7Результаты поиска:", innerX, rowY, 0xFF94A3B8, false);
rowY += 16;
String q = searchQuery.toLowerCase();
if ("target hud".contains(q)) { drawToggleRow(ctx, innerX, rowY, innerW, "Target HUD", cfg.targetHud, false, mouseX, mouseY, accent); rowY += 27; }
if ("dynamic island".contains(q)) { drawToggleRow(ctx, innerX, rowY, innerW, "Dynamic Island", cfg.dynamicIsland, false, mouseX, mouseY, accent); rowY += 27; }
if ("kill effect".contains(q)) { drawCycleRow(ctx, innerX, rowY, innerW, "Kill Effect", KILL_EFFECT_NAMES[cfg.killEffectType], false, mouseX, mouseY, accent); rowY += 27; }
if ("autogg".contains(q)) { drawToggleRow(ctx, innerX, rowY, innerW, "AutoGG", cfg.autoGgEnabled, false, mouseX, mouseY, accent); rowY += 27; }
} else {
switch (activeTab) {
case 0 -> { // Интерфейс (с раскрытием настроек по ПКМ!)
drawToggleRow(ctx, innerX, rowY, innerW, "Target HUD (Перетаскиваемый)", cfg.targetHud, expandedSetting == 0, mouseX, mouseY, accent);
rowY += 26;
if (expandedSetting == 0) {
drawSubToggle(ctx, innerX + 10, rowY, innerW - 10, "Стеклянный фон HUD", cfg.targetHudGlass, accent);
rowY += 22;
}
drawToggleRow(ctx, innerX, rowY, innerW, "Dynamic Island (Остров)", cfg.dynamicIsland, expandedSetting == 1, mouseX, mouseY, accent);
rowY += 26;
if (expandedSetting == 1) {
drawSubCycle(ctx, innerX + 10, rowY, innerW - 10, "Режим острова", ISLAND_MODES[cfg.islandMode], accent);
rowY += 22;
}
drawToggleRow(ctx, innerX, rowY, innerW, "Keystrokes (Клавиши)", cfg.keystrokes, expandedSetting == 2, mouseX, mouseY, accent);
rowY += 26;
if (expandedSetting == 2) {
drawSubToggle(ctx, innerX + 10, rowY, innerW - 10, "Показывать LMB / RMB и CPS", cfg.keystrokesCps, accent);
rowY += 22;
}
drawToggleRow(ctx, innerX, rowY, innerW, "Кастомный прицел", cfg.customCrosshair, expandedSetting == 3, mouseX, mouseY, accent);
rowY += 26;
if (expandedSetting == 3) {
drawSliderRow(ctx, innerX + 10, rowY, innerW - 10, "Длина линий прицела", cfg.crosshairSize + " px", (cfg.crosshairSize - 2) / 10.0f, accent);
rowY += 24;
drawSubToggle(ctx, innerX + 10, rowY, innerW - 10, "Точка в центре прицела", cfg.crosshairDot, accent);
rowY += 22;
}
drawToggleRow(ctx, innerX, rowY, innerW, "Броня над хотбаром", cfg.armorHud, false, mouseX, mouseY, accent);
}
case 1 -> { // Визуалы (очень много функций + настройки по ПКМ)
drawCycleRow(ctx, innerX, rowY, innerW, "Kill Effect (15 эффектов)", KILL_EFFECT_NAMES[cfg.killEffectType], expandedSetting == 10, mouseX, mouseY, accent);
rowY += 25;
if (expandedSetting == 10) {
drawSliderRow(ctx, innerX + 10, rowY, innerW - 10, "Масштаб Kill Effect", String.format("%.1fx", cfg.killEffectScale), (cfg.killEffectScale - 0.5f) / 1.5f, accent);
rowY += 24;
}
drawToggleRow(ctx, innerX, rowY, innerW, "Jump Circles (3D-кольца)", cfg.jumpCircles, expandedSetting == 11, mouseX, mouseY, accent);
rowY += 25;
if (expandedSetting == 11) {
drawSubCycle(ctx, innerX + 10, rowY, innerW - 10, "Количество колец", cfg.jumpCircleRings + " шт", accent);
rowY += 22;
}
drawToggleRow(ctx, innerX, rowY, innerW, "Neon Trails (Шлейф игрока)", cfg.playerTrails, expandedSetting == 12, mouseX, mouseY, accent);
rowY += 25;
if (expandedSetting == 12) {
drawSliderRow(ctx, innerX + 10, rowY, innerW - 10, "Длина шлейфа", cfg.trailLength + " точек", (cfg.trailLength - 8) / 32.0f, accent);
rowY += 24;
}
drawToggleRow(ctx, innerX, rowY, innerW, "Hit Particles (Частицы удара)", cfg.hitParticles, expandedSetting == 13, mouseX, mouseY, accent);
rowY += 25;
if (expandedSetting == 13) {
drawSliderRow(ctx, innerX + 10, rowY, innerW - 10, "Количество частиц", String.valueOf(cfg.particleCount), (cfg.particleCount - 4) / 28.0f, accent);
rowY += 24;
}
drawToggleRow(ctx, innerX, rowY, innerW, "Entity ESP (3D-рамки)", cfg.entityEsp, false, mouseX, mouseY, accent);
rowY += 25;
drawToggleRow(ctx, innerX, rowY, innerW, "Fullbright (Яркость 100%)", cfg.fullbright, false, mouseX, mouseY, accent);
rowY += 25;
drawToggleRow(ctx, innerX, rowY, innerW, "NoHurtCam (Без тряски камеры)", cfg.hurtCamOff, false, mouseX, mouseY, accent);
}
case 2 -> { // Косметика (15 видов на каждую + выбор цвета + Стив)
drawToggleRow(ctx, innerX, rowY, innerW, "Косметика на игроке (Вкл/Выкл)", cfg.cosmeticsEnabled, expandedSetting == 20, mouseX, mouseY, accent);
rowY += 24;
if (expandedSetting == 20) {
drawSliderRow(ctx, innerX + 10, rowY, innerW - 10, "Размер косметики", String.format("%.1fx", cfg.cosmeticScale), (cfg.cosmeticScale - 0.6f) / 0.8f, accent);
rowY += 23;
}
drawCycleRow(ctx, innerX, rowY, innerW, "Шляпы (15 видов)", HAT_NAMES[cfg.hatType], false, mouseX, mouseY, accent);
rowY += 24;
drawCycleRow(ctx, innerX, rowY, innerW, "Крылья (15 видов)", WING_NAMES[cfg.wingType], false, mouseX, mouseY, accent);
rowY += 24;
drawCycleRow(ctx, innerX, rowY, innerW, "Плащи с лого (15 видов)", CAPE_NAMES[cfg.capeType], false, mouseX, mouseY, accent);
rowY += 24;
drawCycleRow(ctx, innerX, rowY, innerW, "Цвет косметики", COSMETIC_COLOR_MODES[cfg.cosmeticColorMode], expandedSetting == 21, mouseX, mouseY, accent);
rowY += 24;
if (expandedSetting == 21 && cfg.cosmeticColorMode == 1) {
drawSliderRow(ctx, innerX + 10, rowY, innerW - 10, "Оттенок косметики", (int) (cfg.cosmeticHue * 360) + "°", cfg.cosmeticHue, accent);
rowY += 23;
}
if (expandedSetting == -1) {
int prevY = rowY + 4;
drawRoundedBox(ctx, innerX, prevY, innerW, 82, 11, 0xFF111116);
drawStyledText(ctx, this.client, "§7Стив (3D-привязка):", innerX + 8, prevY + 7, 0xFF94A3B8, false);
drawStyledText(ctx, this.client, cfg.cosmeticsEnabled ? "§aАктивно (F5)" : "§cВыключено", innerX + 8, prevY + 19, accent, false);
drawStyledText(ctx, this.client, "§8ПКМ — масштаб и цвет", innerX + 8, prevY + 66, 0xFF64748B, false);
drawStevePreview(ctx, innerX + innerW / 2 + 28, prevY + 12);
}
}
case 3 -> { // Звуки (Встроенные + свой WAV из папки)
drawCycleRow(ctx, innerX, rowY, innerW, "Звук попадания (Hit)", HIT_SOUNDS[cfg.hitSoundType], false, mouseX, mouseY, accent);
drawCycleRow(ctx, innerX, rowY + 26, innerW, "Звук убийства (Kill)", KILL_SOUNDS[cfg.killSoundType], false, mouseX, mouseY, accent);
drawSliderRow(ctx, innerX, rowY + 52, innerW, "Громкость звуков", (int) (cfg.soundVolume * 100) + "%", cfg.soundVolume / 1.5f, accent);
drawCycleRow(ctx, innerX, rowY + 80, innerW, "Тест звука удара", "§e[Проиграть]", false, mouseX, mouseY, accent);
drawCycleRow(ctx, innerX, rowY + 106, innerW, "Тест звука убийства", "§e[Проиграть]", false, mouseX, mouseY, accent);
drawCycleRow(ctx, innerX, rowY + 132, innerW, "Папка для hit.wav / kill.wav", "§b[Открыть папку]", false, mouseX, mouseY, accent);
}
case 4 -> { // Misc / AI Маскоты + AutoGG
drawCycleRow(ctx, innerX, rowY, innerW, "AI-Маскот на экране", AI_PET_NAMES[cfg.aiPetType], expandedSetting == 40, mouseX, mouseY, accent);
rowY += 26;
if (expandedSetting == 40) {
drawSubToggle(ctx, innerX + 10, rowY, innerW - 10, "Реплики маскота при киле", cfg.aiPetQuotes, accent);
rowY += 22;
}
drawToggleRow(ctx, innerX, rowY, innerW, "AutoGG в чат (ПКМ — текст)", cfg.autoGgEnabled, expandedSetting == 41 || editingAutoGg, mouseX, mouseY, accent);
rowY += 26;
if (expandedSetting == 41 || editingAutoGg) {
drawRoundedBox(ctx, innerX + 10, rowY, innerW - 10, 22, 8, editingAutoGg ? 0xFF252532 : 0xFF1C1C24);
String ggDisp = "§7Текст: §f" + cfg.autoGgText + (editingAutoGg ? "§a|" : " §8(Кликни для ввода)");
drawStyledText(ctx, this.client, ggDisp, innerX + 16, rowY + 7, 0xFFFFFFFF, false);
rowY += 25;
}
drawToggleRow(ctx, innerX, rowY, innerW, "AutoSprint (Авто-бег)", cfg.autoSprint, false, mouseX, mouseY, accent);
rowY += 26;
if (cfg.aiPetType > 0) {
int cardPetY = rowY + 6;
drawRoundedBox(ctx, innerX, cardPetY, innerW, 44, 11, 0xFF111116);
drawMascotAvatar(ctx, innerX + 8, cardPetY + 8, cfg.aiPetType, accent);
drawStyledText(ctx, this.client, "§lМаскот: " + AI_PET_NAMES[cfg.aiPetType], innerX + 44, cardPetY + 10, accent, false);
drawStyledText(ctx, this.client, "§7Реагирует на каждый твой килл в игре", innerX + 44, cardPetY + 23, 0xFF94A3B8, false);
}
}
case 5 -> { // Оптимизация и Темы
drawToggleRow(ctx, innerX, rowY, innerW, "FPS Boost (Оптимизация 3D-линий)", cfg.optimizeFps, false, mouseX, mouseY, accent);
drawToggleRow(ctx, innerX, rowY + 26, innerW, "Уменьшить спавн частиц", cfg.optimizeParticles, false, mouseX, mouseY, accent);
String modeLabel = cfg.themeMode == 2 ? "Rainbow RGB" : (cfg.themeMode == 1 ? "Свой цвет (Hue)" : PRESET_NAMES[cfg.presetIndex]);
drawCycleRow(ctx, innerX, rowY + 52, innerW, "Тема оформления", modeLabel, expandedSetting == 50, mouseX, mouseY, accent);
int curR = rowY + 78;
if (expandedSetting == 50) {
drawSliderRow(ctx, innerX + 10, curR, innerW - 10, "Свой оттенок темы", (int) (cfg.customHue * 360) + "°", cfg.customHue, accent);
curR += 24;
}
drawToggleRow(ctx, innerX, curR, innerW, "Кастомный сглаженный шрифт", cfg.customFont, false, mouseX, mouseY, accent);
drawToggleRow(ctx, innerX, curR + 26, innerW, "Кастомное главное меню", cfg.customMenu, false, mouseX, mouseY, accent);
drawCycleRow(ctx, innerX, curR + 52, innerW, "Очистить оперативную память", "§b[GC Clean]", false, mouseX, mouseY, accent);
}
}
}
super.render(ctx, mouseX, mouseY, delta);
}
private void drawToggleRow(DrawContext ctx, int x, int y, int w, String label, boolean state, boolean expanded, int mx, int my, int accent) {
boolean hovered = inBox(mx, my, x, y, w, 22);
if (hovered || expanded) drawRoundedBox(ctx, x - 4, y - 1, w + 8, 24, 9, expanded ? 0xFF21212B : 0xFF1D1D25);
drawStyledText(ctx, this.client, label, x + 3, y + 7, 0xFFE2E8F0, false);
int boxSize = 14;
int bx = x + w - boxSize - 2;
int by = y + 4;
drawRoundedBox(ctx, bx, by, boxSize, boxSize, 5, state ? accent : 0xFF282834);
if (state) drawStyledText(ctx, this.client, "§0✓", bx + 7, by + 2, 0xFF000000, true);
}
private void drawSubToggle(DrawContext ctx, int x, int y, int w, String label, boolean state, int accent) {
drawRoundedBox(ctx, x - 2, y, w + 4, 20, 7, 0xFF131319);
drawStyledText(ctx, this.client, "§7• " + label, x + 4, y + 6, 0xFFCBD5E1, false);
int bx = x + w - 14;
drawRoundedBox(ctx, bx, y + 4, 12, 12, 4, state ? accent : 0xFF282834);
}
private void drawSubCycle(DrawContext ctx, int x, int y, int w, String label, String val, int accent) {
drawRoundedBox(ctx, x - 2, y, w + 4, 20, 7, 0xFF131319);
drawStyledText(ctx, this.client, "§7• " + label, x + 4, y + 6, 0xFFCBD5E1, false);
int vw = this.textRenderer.getWidth(val);
drawStyledText(ctx, this.client, val, x + w - vw - 4, y + 6, accent, false);
}
private void drawCycleRow(DrawContext ctx, int x, int y, int w, String label, String val, boolean expanded, int mx, int my, int accent) {
boolean hovered = inBox(mx, my, x, y, w, 22);
if (hovered || expanded) drawRoundedBox(ctx, x - 4, y - 1, w + 8, 24, 9, expanded ? 0xFF21212B : 0xFF1D1D25);
drawStyledText(ctx, this.client, label, x + 3, y + 7, 0xFFE2E8F0, false);
int vw = this.textRenderer.getWidth(val);
drawStyledText(ctx, this.client, val, x + w - vw - 2, y + 7, accent, false);
}
private void drawSliderRow(DrawContext ctx, int x, int y, int w, String label, String valText, float ratio, int accent) {
ratio = MathHelper.clamp(ratio, 0.0f, 1.0f);
drawStyledText(ctx, this.client, label, x + 3, y + 2, 0xFFCBD5E1, false);
int vw = this.textRenderer.getWidth(valText);
drawStyledText(ctx, this.client, valText, x + w - vw - 2, y + 2, accent, false);
int barY = y + 15;
int barW = w - 4;
drawRoundedBox(ctx, x + 2, barY, barW, 4, 2, 0xFF282834);
int fillW = Math.max(4, (int) (barW * ratio));
drawRoundedBox(ctx, x + 2, barY, fillW, 4, 2, accent);
drawRoundedBox(ctx, x + 2 + fillW - 4, barY - 2, 8, 8, 4, 0xFFFFFFFF);
}
@Override
public boolean mouseClicked(Click click, boolean doubled) {
double mx = click.x(), my = click.y();
int btn = click.button();
int w = 450, h = 315;
int x = (this.width - w) / 2, y = (this.height - h) / 2;
int sideW = 122;
int contentX = x + sideW + 18;
int contentY = y + 15;
int contentW = w - sideW - 28;
int innerX = contentX + 10;
int innerW = contentW - 20;
int rowY = contentY + 28 + 10;
