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

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.DataLine;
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
        // 1. Интерфейс (HUD) + детальные настройки на ПКМ
        public boolean targetHud = true;
        public int targetHudStyle = 0; // 0=Modern, 1=Compact, 2=NeonBar
        public boolean dynamicIsland = true;
        public boolean islandShowMedia = true;
        public boolean keystrokes = true;
        public boolean keystrokesShowCps = true;
        public boolean customCrosshair = true;
        public int crosshairSize = 5;
        public int crosshairGap = 3;
        public boolean watermark = true;
        public boolean armorHud = false;

        // 2. Визуалы и Бой (30+ опций и настроек)
        public int killEffectType = 2; // 0..15
        public float killEffectScale = 1.0f;
        public boolean jumpCircles = true;
        public float jumpCircleRadius = 1.35f;
        public boolean playerTrails = true;
        public int trailLength = 750;
        public boolean entityEsp = false;
        public boolean espTracers = false;
        public boolean hitParticles = true;
        public int particleCount = 14;
        public int hitParticleStyle = 0; // 0=EndRod, 1=Flame, 2=Heart, 3=Spark
        public boolean fullbright = true;
        public boolean noHurtCam = true;
        public boolean lowFire = true;
        public boolean customFog = false;
        public float fogDistance = 80f;
        public boolean swingAnimation = true;
        public float swingSpeed = 1.0f;

        // 3. Косметика (15 видов каждого + цвет + оптимизация)
        public boolean cosmeticsEnabled = true;
        public int hatType = 1;  // 0..15
        public int wingType = 1; // 0..15
        public int capeType = 1; // 0..15
        public float cosmeticScale = 1.0f;
        public float cosmeticHeightOffset = 0.0f;
        public int cosmeticColorMode = 0; // 0=Sync Theme, 1=Custom Hue, 2=Rainbow, 3=Pure White, 4=Gold, 5=Crimson
        public float cosmeticHue = 0.11f;

        // 4. Звуки
        public int hitSoundType = 1;
        public float hitSoundPitch = 1.45f;
        public int killSoundType = 1;
        public float killSoundPitch = 1.25f;

        // 5. Хелперы / Misc
        public int aiPetType = 2; // 0=Выкл, 1=Claude, 2=Gemini, 3=DeepSeek, 4=GPT
        public boolean aiPetParticles = true;
        public boolean autoGgEnabled = true;
        public String autoGgText = "GG";
        public boolean autoSprint = true;
        public boolean chatTimestamps = false;

        // 6. Оптимизация и Темы
        public boolean optimizeParticles = false;
        public boolean optimizeCosmetics = true;
        public boolean sleekFont = true;
        public boolean customMenu = true;
        public int bgIndex = 0;
        public int themeMode = 0; // 0=Preset, 1=Custom Hue, 2=Rainbow
        public int presetIndex = 0;
        public float customHue = 0.11f;

        public int hudX = 24;
        public int hudY = 58;
        public int keysX = 24;
        public int keysY = 118;
    }

    public static ModConfig cfg = new ModConfig();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File CONFIG_DIR = new File(FabricLoader.getInstance().getConfigDir().toFile(), "sunvisuals");
    private static final File PROFILES_DIR = new File(CONFIG_DIR, "profiles");
    private static final File SOUNDS_DIR = new File(CONFIG_DIR, "sounds");
    private static final File DEFAULT_CONFIG_FILE = new File(CONFIG_DIR, "default.json");
    public static String activeProfileName = "default";

    public static final String[] KILL_EFFECT_NAMES = {
            "Выкл",
            "1. Растворение",
            "2. Чёрная дыра",
            "3. Взрыв сверхновой",
            "4. Неоновое пронзание",
            "5. Удар молнии",
            "6. Вознесение души",
            "7. Ледяной кристалл",
            "8. Кровавый вихрь",
            "9. Солнечная вспышка",
            "10. Торнадо",
            "11. Матричный распад",
            "12. Салют",
            "13. Двойная волна",
            "14. Звёздный дождь",
            "15. Разлом бездны"
    };

    public static final String[] HAT_NAMES = {
            "Выкл", "1. China Hat", "2. Neon Halo", "3. Sun Crown", "4. Cyber Horns", "5. Orbit Spheres",
            "6. Witch Hat", "7. Cat Ears", "8. Devil Horns", "9. Angel Double", "10. Samurai Crest",
            "11. Top Hat", "12. Viking Helm", "13. Crystal Tiara", "14. Astro Visor", "15. Flame Crown"
    };

    public static final String[] WING_NAMES = {
            "Выкл", "1. Angel Wings", "2. Demon Wings", "3. Cyber Neon", "4. Butterfly", "5. Sun Blades",
            "6. Dragon Wings", "7. Mecha Jet", "8. Fairy Dust", "9. Phoenix Fire", "10. Void Bat",
            "11. Crystal Ribbons", "12. Laser Grid", "13. Valkyrie", "14. Steampunk", "15. Astral Rings"
    };

    public static final String[] CAPE_NAMES = {
            "Выкл", "1. Sun Logo", "2. Crown Logo", "3. Cyber Cross", "4. Bolt Logo", "5. Minimal Silk",
            "6. Wave Lines", "7. Starfield", "8. Matrix Stream", "9. Dragon Scale", "10. Heart Core",
            "11. Diamond Frame", "12. Flame Trim", "13. Ice Shard", "14. Royal Border", "15. Glitch Bars"
    };

    public static final String[] HIT_SOUNDS = {"Выкл", "Bell Ding", "XP Orb", "Crystal Note", "Pop Hit", "Custom WAV"};
    public static final String[] KILL_SOUNDS = {"Выкл", "Thunder Strike", "Level Up", "Anvil Smash", "Dragon Roar", "Custom WAV"};
    public static final String[] AI_PET_NAMES = {"Выкл", "Claude", "Gemini", "DeepSeek", "GPT-4o"};
    public static final String[] PRESET_NAMES = {"Sun Gold", "Neon Purple", "Cyber Cyan", "Crimson", "Emerald", "Snow White"};
    public static final String[] COSM_COLOR_NAMES = {"Как тема", "Свой цвет", "Rainbow", "Белый", "Золотой", "Алый"};
    public static final String[] BG_NAMES = {"Паутина частиц", "Солнечные искры", "Неоновые волны", "Звёздный варп", "Кибер-сетка"};

    public static LivingEntity currentTarget = null;
    public static long lastHitTime = 0;
    public static volatile String currentTrack = "";
    private static float islandAnimWidth = 175f;
    private static boolean wasOnGround = true;

    private static final long bootTime = System.currentTimeMillis();
    private static String aiPetMessage = "";
    private static long aiPetMsgTime = 0;
    private static long lastAutoGgTime = 0;
    private static int cpsClicks = 0;
    private static long cpsWindowStart = System.currentTimeMillis();
    private static int currentCps = 0;

    @SuppressWarnings("rawtypes")
    private static final List jumpCirclesList = new ArrayList();
    @SuppressWarnings("rawtypes")
    private static final List trailPoints = new ArrayList();
    @SuppressWarnings("rawtypes")
    private static final List activeKillEffects = new ArrayList();

    private static KeyBinding openGuiKey;
    private static boolean rightShiftWasDown = false;

    @Override
    @SuppressWarnings("unchecked")
    public void onInitializeClient() {
        CONFIG_DIR.mkdirs();
        PROFILES_DIR.mkdirs();
        SOUNDS_DIR.mkdirs();
        loadConfig(DEFAULT_CONFIG_FILE);

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("sunvisuals", "main"));
        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Открыть ClickGUI SunVisuals",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                category
        ));

        Thread mediaThread = new Thread(() -> {
            while (true) {
                try {
if (cfg.islandShowMedia) {
currentTrack = fetchAnyMediaTitle();
} else {
currentTrack = "";
}
Thread.sleep(2000);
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
if (raw.contains("победил") || raw.contains("победа") || raw.contains("winner") || raw.contains("victory") || raw.contains("game over") || raw.contains("игра окончена")) {
sendAutoGg(MinecraftClient.getInstance());
}
});
ClientTickEvents.END_CLIENT_TICK.register(client -> {
if (client.player == null || client.world == null) return;
if (System.currentTimeMillis() - cpsWindowStart >= 1000) {
currentCps = cpsClicks;
cpsClicks = 0;
cpsWindowStart = System.currentTimeMillis();
}
boolean isRightShiftDown = InputUtil.isKeyPressed(client.getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT);
boolean keyPressed = openGuiKey.wasPressed() || (isRightShiftDown && !rightShiftWasDown);
rightShiftWasDown = isRightShiftDown;
if (keyPressed) {
if (client.currentScreen instanceof ClickGuiScreen) {
client.setScreen(null);
saveConfig(DEFAULT_CONFIG_FILE);
} else if (client.currentScreen == null) {
client.setScreen(new ClickGuiScreen());
}
}
if (cfg.autoSprint && client.options.forwardKey.isPressed() && !client.player.isSneaking() && !client.player.horizontalCollision) {
client.player.setSprinting(true);
}
if (cfg.fullbright && client.options.getGamma().getValue() < 12.0) {
client.options.getGamma().setValue(12.0);
}
if (cfg.jumpCircles) {
boolean onGround = client.player.isOnGround();
if (wasOnGround && !onGround && client.player.getVelocity().y > 0.08) {
jumpCirclesList.add(new JumpCircle(client.player.getX(), client.player.getY() + 0.04, client.player.getZ(), System.currentTimeMillis()));
}
wasOnGround = onGround;
}
if (cfg.playerTrails && (client.player.getVelocity().horizontalLengthSquared() > 0.0005 || !client.player.isOnGround())) {
trailPoints.add(new TrailPoint(client.player.getX(), client.player.getY() + 0.15, client.player.getZ(), System.currentTimeMillis()));
}
if (currentTarget != null) {
if (!currentTarget.isAlive() || currentTarget.getHealth() <= 0.0f) {
onEntityKilled(client, currentTarget);
currentTarget = null;
} else if (System.currentTimeMillis() - lastHitTime > 4500) {
currentTarget = null;
}
}
});
AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
if (world.isClient()) {
cpsClicks++;
if (entity instanceof LivingEntity living) {
currentTarget = living;
lastHitTime = System.currentTimeMillis();
playHitSound(MinecraftClient.getInstance());
if (cfg.hitParticles) {
int count = cfg.optimizeParticles ? Math.max(3, cfg.particleCount / 3) : cfg.particleCount;
var pType = switch (cfg.hitParticleStyle) {
case 1 -> ParticleTypes.FLAME;
case 2 -> ParticleTypes.HEART;
case 3 -> ParticleTypes.FIREWORK;
default -> ParticleTypes.END_ROD;
};
for (int i = 0; i < count; i++) {
double offsetX = (Math.random() - 0.5) * 0.9;
double offsetY = Math.random() * living.getHeight();
double offsetZ = (Math.random() - 0.5) * 0.9;
world.addParticleClient(pType,
living.getX() + offsetX,
living.getY() + offsetY,
living.getZ() + offsetZ,
0.0, 0.06, 0.0);
}
}
}
}
return ActionResult.PASS;
});
HudRenderCallback.EVENT.register((drawContext, renderTickCounter) -> {
MinecraftClient client = MinecraftClient.getInstance();
if (client.player == null || client.world == null) return;
float tickDelta = renderTickCounter.getTickProgress(true);
renderProjected3DVisuals(drawContext, client, tickDelta);
if (cfg.customCrosshair && client.options.getPerspective().isFirstPerson()) {
renderCustomCrosshair(drawContext, client);
}
if (cfg.dynamicIsland) {
renderDynamicIsland(drawContext, client);
}
if (cfg.keystrokes) {
renderKeystrokes(drawContext, client);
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
if (cfg.aiPetType > 0) {
String targetName = dead.getName().getString();
aiPetMessage = switch (cfg.aiPetType) {
case 1 -> "Claude: Блестящий килл по " + targetName + "!";
case 2 -> "Gemini: Отличный килл! " + targetName + " повержен";
case 3 -> "DeepSeek: Цель " + targetName + " устранена [100%]";
default -> "GPT: Молодец! Чистая победа над " + targetName + "!";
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
double rx = (Math.random() - 0.5) * 1.5;
double ry = (Math.random() - 0.5) * 1.5;
double rz = (Math.random() - 0.5) * 1.5;
var pType = switch (type) {
case 3, 9, 12 -> ParticleTypes.FLAME;
case 6 -> ParticleTypes.SOUL;
case 7 -> ParticleTypes.SNOWFLAKE;
case 11 -> ParticleTypes.ENCHANT;
default -> ParticleTypes.END_ROD;
};
client.world.addParticleClient(pType, x + rx, y + ry, z + rz, rx * 0.16, 0.09, rz * 0.16);
}
}
// ==================== ФИКС CUSTOM WAV (С КОНВЕРТАЦИЕЙ ФОРМАТА) ====================
private static void playCustomWav(String fileName) {
File f = new File(SOUNDS_DIR, fileName);
if (!f.exists()) return;
new Thread(() -> {
try (AudioInputStream rawStream = AudioSystem.getAudioInputStream(f)) {
AudioFormat baseFormat = rawStream.getFormat();
AudioFormat decodedFormat = new AudioFormat(
AudioFormat.Encoding.PCM_SIGNED,
baseFormat.getSampleRate(),
16,
baseFormat.getChannels(),
baseFormat.getChannels() * 2,
baseFormat.getSampleRate(),
false
);
try (AudioInputStream decodedStream = AudioSystem.getAudioInputStream(decodedFormat, rawStream)) {
DataLine.Info info = new DataLine.Info(Clip.class, decodedFormat);
Clip clip = (Clip) AudioSystem.getLine(info);
clip.open(decodedStream);
clip.start();
}
} catch (Exception ignored) {}
}, "SunVisuals-WavPlayer").start();
}
private static void playHitSound(MinecraftClient client) {
if (client.player == null || cfg.hitSoundType == 0) return;
if (cfg.hitSoundType == 5) {
playCustomWav("hit.wav");
return;
}
float p = cfg.hitSoundPitch;
switch (cfg.hitSoundType) {
case 1 -> client.player.playSound(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), 0.85f, p);
case 2 -> client.player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, p);
case 3 -> client.player.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.0f, p);
case 4 -> client.player.playSound(SoundEvents.ENTITY_ITEM_PICKUP, 0.9f, p);
}
}
private static void playKillSound(MinecraftClient client) {
if (client.player == null || cfg.killSoundType == 0) return;
if (cfg.killSoundType == 5) {
playCustomWav("kill.wav");
return;
}
float p = cfg.killSoundPitch;
switch (cfg.killSoundType) {
case 1 -> client.player.playSound(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 0.55f, p);
case 2 -> client.player.playSound(SoundEvents.ENTITY_PLAYER_LEVELUP, 0.9f, p);
case 3 -> client.player.playSound(SoundEvents.BLOCK_ANVIL_LAND, 0.6f, p);
case 4 -> client.player.playSound(SoundEvents.ENTITY_ENDER_DRAGON_GROWL, 0.5f, p);
}
}
// ==================== AI PETS С УНИКАЛЬНЫМИ МАСКОТАМИ ====================
public static void drawAiMascot(DrawContext ctx, int x, int y, int type) {
drawRoundedBox(ctx, x - 1, y - 1, 30, 30, 9, 0x66000000);
drawRoundedBox(ctx, x, y, 28, 28, 8, 0xEB13141D);
switch (type) {
case 1 -> { // Claude (оранжево-терракотовый кристалл/солнышко с лучами)
int col = 0xFFD97757;
drawRoundedBox(ctx, x + 8, y + 8, 12, 12, 4, col);
ctx.fill(x + 13, y + 4, x + 15, y + 24, col);
ctx.fill(x + 4, y + 13, x + 24, y + 15, col);
ctx.fill(x + 10, y + 11, x + 12, y + 14, 0xFF13141D);
ctx.fill(x + 16, y + 11, x + 18, y + 14, 0xFF13141D);
}
case 2 -> { // Gemini (голубо-фиолетовая четырёхконечная звезда)
int c1 = 0xFF38BDF8;
int c2 = 0xFFA855F7;
ctx.fill(x + 13, y + 4, x + 15, y + 24, c1);
ctx.fill(x + 4, y + 13, x + 24, y + 15, c2);
drawRoundedBox(ctx, x + 9, y + 9, 10, 10, 4, c1);
drawRoundedBox(ctx, x + 11, y + 11, 6, 6, 2, 0xFFFFFFFF);
}
case 3 -> { // DeepSeek (синий кит)
int whale = 0xFF3B82F6;
drawRoundedBox(ctx, x + 6, y + 10, 16, 11, 5, whale);
drawRoundedBox(ctx, x + 18, y + 7, 5, 6, 2, whale); // хвост
ctx.fill(x + 11, y + 6, x + 13, y + 10, 0xFF93C5FD); // фонтанчик
ctx.fill(x + 9, y + 13, x + 11, y + 15, 0xFFFFFFFF);  // глаз
}
default -> { // GPT (изумрудный шестиугольный узел)
int gpt = 0xFF10B981;
drawRoundedBox(ctx, x + 7, y + 7, 14, 14, 6, gpt);
drawRoundedBox(ctx, x + 10, y + 10, 8, 8, 3, 0xFF13141D);
ctx.fill(x + 13, y + 5, x + 15, y + 23, gpt);
ctx.fill(x + 5, y + 13, x + 23, y + 15, gpt);
}
}
}
private void renderAiPetHud(DrawContext ctx, MinecraftClient client) {
int accent = getAccentColor();
int sw = client.getWindow().getScaledWidth();
int sh = client.getWindow().getScaledHeight();
int bob = (int) (Math.sin(System.currentTimeMillis() / 240.0) * 3);
int px = sw - 46;
int py = sh - 52 + bob;
drawAiMascot(ctx, px, py, cfg.aiPetType);
drawStyledText(ctx, client, AI_PET_NAMES[cfg.aiPetType], px + 14, py + 31, accent, true);
if (!aiPetMessage.isEmpty() && System.currentTimeMillis() - aiPetMsgTime < 4500) {
int msgW = client.textRenderer.getWidth(aiPetMessage) + 16;
int bx = px - msgW - 8;
int by = py + 4;
drawRoundedBox(ctx, bx - 1, by - 1, msgW + 2, 22, 10, (accent & 0x00FFFFFF) | 0x55000000);
drawRoundedBox(ctx, bx, by, msgW, 20, 9, 0xEB11121A);
drawStyledText(ctx, client, aiPetMessage, bx + 8, by + 6, 0xFFFFFFFF, false);
}
}
// ==================== 3D-ПРОЕКЦИЯ (КОСМЕТИКА НА ИГРОКЕ + 15 KILL EFFECTS) ====================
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
int stepInc = cfg.optimizeCosmetics ? Math.max(2, steps / 26) : Math.max(1, steps / 42);
for (int i = 0; i <= steps; i += stepInc) {
int lx = s1[0] + (s2[0] - s1[0]) * i / steps;
int ly = s1[1] + (s2[1] - s1[1]) * i / steps;
ctx.fill(lx, ly, lx + 2, ly + 2, color);
}
}
private void drawProjectedCircle(DrawContext ctx, MinecraftClient client, Vec3d center, double radius, int color) {
int segs = cfg.optimizeCosmetics ? 20 : 28;
Vec3d prev = null;
for (int i = 0; i <= segs; i++) {
double ang = (Math.PI * 2 * i) / segs;
Vec3d cur = center.add(Math.cos(ang) * radius, 0, Math.sin(ang) * radius);
if (prev != null) drawProjectedLine(ctx, client, prev, cur, color);
prev = cur;
}
}
private Vec3d rotatePlayerOffset(double ox, double oy, double oz, float yawDeg) {
double rad = Math.toRadians(-yawDeg);
double cos = Math.cos(rad);
double sin = Math.sin(rad);
return new Vec3d(ox * cos - oz * sin, oy, ox * sin + oz * cos);
}
public static int getCosmeticColor() {
return switch (cfg.cosmeticColorMode) {
case 1 -> Color.HSBtoRGB(cfg.cosmeticHue, 0.85f, 1.0f) | 0xFF000000;
case 2 -> Color.HSBtoRGB((System.currentTimeMillis() % 3500L) / 3500.0f, 0.80f, 1.0f) | 0xFF000000;
case 3 -> 0xFFF8FAFC;
case 4 -> 0xFFFFB703;
case 5 -> 0xFFEF4444;
default -> getAccentColor();
};
}
@SuppressWarnings("rawtypes")
private void renderProjected3DVisuals(DrawContext ctx, MinecraftClient client, float tickDelta) {
int accent = getAccentColor();
int rgbOnly = accent & 0x00FFFFFF;
long now = System.currentTimeMillis();
// 1. Рендер всех 15 Kill Effects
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
case 1 -> { // Растворение
for (int k = 0; k < 6; k++) {
double ry = (k / 6.0) * ke.height + age * 0.7;
drawProjectedCircle(ctx, client, base.add(0, ry, 0), 0.45 * sc * (1.0 - age * 0.75), col);
}
}
case 2 -> { // Чёрная дыра
drawProjectedCircle(ctx, client, mid, (0.28 + (1.0 - age) * 0.35) * sc, 0xFF06060A);
for (int k = 0; k < 14; k++) {
double ang = age * 11.0 + k * (Math.PI * 2 / 14);
double r = (1.0 - age) * 1.55 * sc;
Vec3d outer = mid.add(Math.cos(ang) * r, Math.sin(ang * 0.5) * 0.5, Math.sin(ang) * r);
drawProjectedLine(ctx, client, outer, mid, col);
}
}
case 3 -> { // Взрыв сверхновой
for (int k = 0; k < 18; k++) {
double a1 = k * 2.39996;
double dist = age * 2.2 * sc;
Vec3d end = mid.add(Math.cos(a1) * dist, Math.sin(k) * dist * 0.85, Math.sin(a1) * dist);
drawProjectedLine(ctx, client, mid, end, col);
}
}
case 4 -> { // Неоновое пронзание
for (int k = 0; k < 6; k++) {
double ang = k * (Math.PI / 3);
double startR = 1.9 * sc * (1.0 - Math.min(1.0f, age * 1.6f));
Vec3d p1 = mid.add(Math.cos(ang) * (startR + 1.0), 0.8 - k * 0.15, Math.sin(ang) * (startR + 1.0));
Vec3d p2 = mid.add(Math.cos(ang) * startR, -0.25, Math.sin(ang) * startR);
drawProjectedLine(ctx, client, p1, p2, col);
}
}
case 5 -> { // Удар молнии
Vec3d top = base.add(0, 8.0 * sc, 0);
Vec3d z1 = base.add(0.28, 5.2, -0.22);
Vec3d z2 = base.add(-0.28, 2.6, 0.22);
drawProjectedLine(ctx, client, top, z1, (alpha << 24) | 0xFFFFFF);
drawProjectedLine(ctx, client, z1, z2, col);
drawProjectedLine(ctx, client, z2, base, (alpha << 24) | 0xFFFFFF);
drawProjectedCircle(ctx, client, base.add(0, 0.05, 0), age * 1.7 * sc, col);
}
case 6 -> { // Вознесение души
Vec3d soul = base.add(0, age * 3.0 * sc, 0);
drawProjectedCircle(ctx, client, soul, 0.38 * sc, col);
drawProjectedLine(ctx, client, base, soul, (alpha / 2 << 24) | rgbOnly);
}
case 7 -> { // Ледяной кристалл
Vec3d top = base.add(0, (ke.height + 0.6) * sc, 0);
for (int k = 0; k < 4; k++) {
double ang = k * Math.PI * 0.5 + age;
Vec3d side = mid.add(Math.cos(ang) * 0.6 * sc, 0, Math.sin(ang) * 0.6 * sc);
drawProjectedLine(ctx, client, top, side, col);
drawProjectedLine(ctx, client, base, side, col);
}
}
case 8 -> { // Кровавый вихрь
for (int k = 0; k < 12; k++) {
double ang = k * (Math.PI * 2 / 12) + age * 4;
double r = age * 1.3 * sc;
double hArc = Math.sin(age * Math.PI) * 1.7 * sc;
drawProjectedLine(ctx, client, base, base.add(Math.cos(ang) * r, hArc, Math.sin(ang) * r), (alpha << 24) | 0xEF4444);
}
}
case 9 -> { // Солнечная вспышка
drawProjectedCircle(ctx, client, mid, (0.3 + age * 1.9) * sc, col);
drawProjectedCircle(ctx, client, mid, (0.15 + age * 1.2) * sc, (alpha << 24) | 0xFFFFFF);
}
case 10 -> { // Торнадо
for (int k = 0; k < 9; k++) {
double hT = (k / 9.0) * 2.5 * sc;
double rT = (0.2 + (k / 9.0) * 0.85) * sc;
drawProjectedCircle(ctx, client, base.add(Math.sin(age * 12 + k) * 0.16, hT, Math.cos(age * 12 + k) * 0.16), rT, col);
}
}
case 11 -> { // Матричный распад
for (int k = -2; k <= 2; k++) {
drawProjectedLine(ctx, client, base.add(k * 0.24, 0, 0), base.add(k * 0.24, (1.0 - age) * 2.1 * sc, 0), (alpha << 24) | 0x10B981);
}
}
case 12 -> { // Салют
Vec3d burst = base.add(0, 2.3 * sc, 0);
for (int k = 0; k < 16; k++) {
double ang = k * (Math.PI * 2 / 16);
drawProjectedLine(ctx, client, burst, burst.add(Math.cos(ang) * age * 1.5 * sc, Math.sin(k) * age, Math.sin(ang) * age * 1.5 * sc), col);
}
}
case 13 -> { // Двойная волна
drawProjectedCircle(ctx, client, base.add(0, 0.05, 0), age * 2.5 * sc, col);
drawProjectedCircle(ctx, client, base.add(0, 0.14, 0), age * 1.9 * sc, col);
}
case 14 -> { // Звёздный дождь
for (int k = 0; k < 7; k++) {
double ox = Math.cos(k) * 0.85 * sc, oz = Math.sin(k) * 0.85 * sc;
double dropY = (1.0 - age) * 3.1 + k * 0.3;
drawProjectedLine(ctx, client, base.add(ox, dropY + 0.65, oz), base.add(ox, dropY, oz), col);
}
}
case 15 -> { // Разлом бездны
drawProjectedCircle(ctx, client, base.add(0, 0.04, 0), 0.9 * sc * Math.sin(Math.min(1.0f, age * 1.5f) * Math.PI * 0.5), col);
drawProjectedLine(ctx, client, base, base.add(0, (1.0 - age) * 1.9 * sc, 0), (alpha << 24) | 0xA855F7);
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
drawProjectedCircle(ctx, client, new Vec3d(jc.x, jc.y, jc.z), 0.25 + age * cfg.jumpCircleRadius, (alpha << 24) | rgbOnly);
}
// 3. Neon Trails
Iterator trIt = trailPoints.iterator();
TrailPoint prev = null;
while (trIt.hasNext()) {
TrailPoint tp = (TrailPoint) trIt.next();
float age = (now - tp.time) / (float) cfg.trailLength;
if (age >= 1.0f) { trIt.remove(); continue; }
if (prev != null) {
int alpha = (int) ((1.0f - age) * 220);
drawProjectedLine(ctx, client, new Vec3d(prev.x, prev.y, prev.z), new Vec3d(tp.x, tp.y, tp.z), (alpha << 24) | rgbOnly);
}
prev = tp;
}
// 4. Entity ESP & Tracers
if (cfg.entityEsp || cfg.espTracers) {
Vec3d camForward = client.player.getCameraPosVec(tickDelta).add(client.player.getRotationVec(tickDelta).multiply(0.5));
for (Entity e : client.world.getEntities()) {
if (e == client.player || !(e instanceof LivingEntity) || !e.isAlive()) continue;
if (e.squaredDistanceTo(client.player) > 1600) continue;
int espCol = (0xBB << 24) | rgbOnly;
if (cfg.entityEsp) {
Box b = e.getBoundingBox();
Vec3d[] pts = {
new Vec3d(b.minX, b.minY, b.minZ), new Vec3d(b.maxX, b.minY, b.minZ),
new Vec3d(b.maxX, b.minY, b.maxZ), new Vec3d(b.minX, b.minY, b.maxZ),
new Vec3d(b.minX, b.maxY, b.minZ), new Vec3d(b.maxX, b.maxY, b.minZ),
new Vec3d(b.maxX, b.maxY, b.maxZ), new Vec3d(b.minX, b.maxY, b.maxZ)
};
for (int i = 0; i < 4; i++) {
drawProjectedLine(ctx, client, pts[i], pts[(i + 1) % 4], espCol);
drawProjectedLine(ctx, client, pts[i + 4], pts[(i + 1) % 4 + 4], espCol);
drawProjectedLine(ctx, client, pts[i], pts[i + 4], espCol);
}
}
if (cfg.espTracers) {
drawProjectedLine(ctx, client, camForward, new Vec3d(e.getX(), e.getY() + e.getHeight() * 0.5, e.getZ()), espCol);
}
}
}
// 5. ПЛАВНАЯ 3D-КОСМЕТИКА (15 ШЛЯП, 15 КРЫЛЬЕВ, 15 ПЛАЩЕЙ + СВОЙ ЦВЕТ)
if (cfg.cosmeticsEnabled && !client.options.getPerspective().isFirstPerson()) {
PlayerEntity p = client.player;
double ix = MathHelper.lerp(tickDelta, p.lastRenderX, p.getX());
double iy = MathHelper.lerp(tickDelta, p.lastRenderY, p.getY());
double iz = MathHelper.lerp(tickDelta, p.lastRenderZ, p.getZ());
Vec3d base = new Vec3d(ix, iy, iz);
float bodyYaw = MathHelper.lerpAngleDegrees(tickDelta, p.lastBodyYaw, p.bodyYaw);
float headYaw = MathHelper.lerpAngleDegrees(tickDelta, p.lastHeadYaw, p.headYaw);
int cCol = getCosmeticColor();
int cRgb = cCol & 0x00FFFFFF;
double sc = cfg.cosmeticScale;
double yOff = cfg.cosmeticHeightOffset;
double t = now / 350.0;
// --- 15 ШЛЯП (привязаны к голове и headYaw) ---
if (cfg.hatType > 0) {
double headY = (p.isSneaking() ? 1.54 : 1.84) + yOff;
int style = ((cfg.hatType - 1) % 5) + 1;
int tier = (cfg.hatType - 1) / 5; // 0, 1, 2
double tierScale = sc * (1.0 + tier * 0.12);
switch (style) {
case 1 -> { // Конусные шляпы (China Hat / Witch / Samurai)
Vec3d top = base.add(0, headY + (0.35 + tier * 0.12) * tierScale, 0);
int segs = 20;
Vec3d prevPt = null;
for (int i = 0; i <= segs; i++) {
double a = (Math.PI * 2 * i) / segs;
Vec3d rim = base.add(Math.cos(a) * 0.56 * tierScale, headY, Math.sin(a) * 0.56 * tierScale);
if (prevPt != null) drawProjectedLine(ctx, client, prevPt, rim, cCol);
if (i % 2 == 0) drawProjectedLine(ctx, client, rim, top, (0xAA << 24) | cRgb);
prevPt = rim;
}
}
case 2 -> { // Нимбы (Neon Halo / Angel Double / Astral)
double hy = headY + 0.22 + Math.sin(t) * 0.03;
drawProjectedCircle(ctx, client, base.add(0, hy, 0), 0.34 * tierScale, cCol);
if (tier >= 1) drawProjectedCircle(ctx, client, base.add(0, hy + 0.08, 0), 0.24 * tierScale, 0xDDFFFFFF);
}
case 3 -> { // Короны и Тиары
int spikes = 6 + tier * 2;
for (int i = 0; i < spikes; i++) {
double a1 = (Math.PI * 2 * i) / spikes + t * 0.25;
double a2 = (Math.PI * 2 * (i + 1)) / spikes + t * 0.25;
double aMid = (a1 + a2) * 0.5;
Vec3d p1 = base.add(Math.cos(a1) * 0.29 * tierScale, headY + 0.04, Math.sin(a1) * 0.29 * tierScale);
Vec3d p2 = base.add(Math.cos(a2) * 0.29 * tierScale, headY + 0.04, Math.sin(a2) * 0.29 * tierScale);
Vec3d pm = base.add(Math.cos(aMid) * 0.33 * tierScale, headY + (0.22 + tier * 0.05) * tierScale, Math.sin(aMid) * 0.33 * tierScale);
drawProjectedLine(ctx, client, p1, p2, cCol);
drawProjectedLine(ctx, client, p1, pm, cCol);
drawProjectedLine(ctx, client, p2, pm, cCol);
}
}
case 4 -> { // Рожки и Ушки (поворот по headYaw)
for (int side = -1; side <= 1; side += 2) {
Vec3d h1 = base.add(rotatePlayerOffset(side * 0.20 * tierScale, headY, 0.04, headYaw));
Vec3d h2 = base.add(rotatePlayerOffset(side * (0.34 + tier * 0.05) * tierScale, headY + 0.24 * tierScale, 0.12, headYaw));
Vec3d h3 = base.add(rotatePlayerOffset(side * 0.25 * tierScale, headY + 0.42 * tierScale, 0.18, headYaw));
drawProjectedLine(ctx, client, h1, h2, cCol);
drawProjectedLine(ctx, client, h2, h3, 0xFFFFFFFF);
}
}
case 5 -> { // Орбитальные сферы / козырьки
int orbs = 3 + tier;
for (int k = 0; k < orbs; k++) {
double ang = t * 1.5 + k * (Math.PI * 2 / orbs);
Vec3d orb = base.add(Math.cos(ang) * 0.52 * tierScale, headY + 0.08, Math.sin(ang) * 0.52 * tierScale);
drawProjectedCircle(ctx, client, orb, 0.07 * tierScale, cCol);
}
}
}
}
// --- 15 КРЫЛЬЕВ (привязаны к спине и bodyYaw) ---
if (cfg.wingType > 0) {
double flap = Math.sin(now / 180.0) * 0.28;
double backY = (p.isSneaking() ? 1.15 : 1.35) + yOff;
int style = ((cfg.wingType - 1) % 5) + 1;
int tier = (cfg.wingType - 1) / 5;
for (int side = -1; side <= 1; side += 2) {
double span = (0.78 + tier * 0.14) * sc;
double tx = side * (span * Math.cos(flap));
double tz = -0.18 - Math.abs(span * Math.sin(flap)) * 0.6;
Vec3d rootTop = base.add(rotatePlayerOffset(side * 0.12, backY, -0.16, bodyYaw));
Vec3d rootBot = base.add(rotatePlayerOffset(side * 0.12, backY - 0.25, -0.16, bodyYaw));
Vec3d tipTop = base.add(rotatePlayerOffset(tx, backY + 0.46 * sc, tz, bodyYaw));
Vec3d tipBot = base.add(rotatePlayerOffset(tx * 0.85, backY - 0.36 * sc, tz - 0.05, bodyYaw));
switch (style) {
case 1, 2 -> {
drawProjectedLine(ctx, client, rootTop, tipTop, cCol);
drawProjectedLine(ctx, client, tipTop, tipBot, cCol);
drawProjectedLine(ctx, client, rootBot, tipBot, (0xBB << 24) | cRgb);
if (tier >= 1) drawProjectedLine(ctx, client, rootTop, tipBot, 0xCCFFFFFF);
}
case 3 -> {
int blades = 3 + tier;
for (int b = 0; b < blades; b++) {
Vec3d rB = base.add(rotatePlayerOffset(side * 0.14, backY + 0.24 - b * 0.18, -0.16, bodyYaw));
Vec3d tB = base.add(rotatePlayerOffset(tx * (1.0 - b * 0.12), backY + 0.36 - b * 0.18, tz, bodyYaw));
drawProjectedLine(ctx, client, rB, tB, cCol);
}
}
case 4 -> {
drawProjectedCircle(ctx, client, base.add(rotatePlayerOffset(tx * 0.55, backY + 0.2, tz, bodyYaw)), (0.25 + tier * 0.04) * sc, cCol);
drawProjectedCircle(ctx, client, base.add(rotatePlayerOffset(tx * 0.45, backY - 0.15, tz, bodyYaw)), 0.18 * sc, 0xCCFFFFFF);
}
default -> {
drawProjectedLine(ctx, client, rootTop, tipTop, cCol);
drawProjectedLine(ctx, client, rootTop, tipBot, 0xFFFFFFFF);
drawProjectedCircle(ctx, client, tipTop, 0.08 * sc, cCol);
}
}
}
}
// --- 15 ПЛАЩЕЙ (привязаны к спине и bodyYaw) ---
if (cfg.capeType > 0) {
double topY = (p.isSneaking() ? 1.25 : 1.45) + yOff;
double speed = Math.min(1.0, p.getVelocity().horizontalLength() * 3.5);
double sway = 0.16 + speed * 0.45 + Math.sin(now / 220.0) * 0.04;
double w = 0.27 * sc;
double botY = topY - 0.92 * sc;
Vec3d tl = base.add(rotatePlayerOffset(-w, topY, -0.16, bodyYaw));
Vec3d tr = base.add(rotatePlayerOffset(w, topY, -0.16, bodyYaw));
Vec3d bl = base.add(rotatePlayerOffset(-w, botY, -0.16 - sway, bodyYaw));
Vec3d br = base.add(rotatePlayerOffset(w, botY, -0.16 - sway, bodyYaw));
drawProjectedLine(ctx, client, tl, tr, cCol);
drawProjectedLine(ctx, client, tl, bl, cCol);
drawProjectedLine(ctx, client, tr, br, cCol);
drawProjectedLine(ctx, client, bl, br, cCol);
double midY = (topY + botY) * 0.5;
double midZ = -0.16 - sway * 0.5;
int pattern = ((cfg.capeType - 1) % 5) + 1;
if (pattern == 1) { // Sun Diamond
Vec3d cTop = base.add(rotatePlayerOffset(0, midY + 0.18 * sc, midZ, bodyYaw));
Vec3d cBot = base.add(rotatePlayerOffset(0, midY - 0.18 * sc, midZ, bodyYaw));
Vec3d cLeft = base.add(rotatePlayerOffset(-0.14 * sc, midY, midZ, bodyYaw));
Vec3d cRight = base.add(rotatePlayerOffset(0.14 * sc, midY, midZ, bodyYaw));
drawProjectedLine(ctx, client, cTop, cRight, cCol);
drawProjectedLine(ctx, client, cRight, cBot, cCol);
drawProjectedLine(ctx, client, cBot, cLeft, cCol);
drawProjectedLine(ctx, client, cLeft, cTop, cCol);
} else if (pattern == 2) { // Crown
Vec3d p1 = base.add(rotatePlayerOffset(-0.14 * sc, midY - 0.06 * sc, midZ, bodyYaw));
Vec3d p2 = base.add(rotatePlayerOffset(0.14 * sc, midY - 0.06 * sc, midZ, bodyYaw));
Vec3d p3 = base.add(rotatePlayerOffset(0, midY + 0.14 * sc, midZ, bodyYaw));
drawProjectedLine(ctx, client, p1, p2, cCol);
drawProjectedLine(ctx, client, p1, p3, cCol);
drawProjectedLine(ctx, client, p2, p3, cCol);
} else if (pattern == 3) { // Cross
drawProjectedLine(ctx, client, base.add(rotatePlayerOffset(-0.14 * sc, midY + 0.14 * sc, midZ, bodyYaw)), base.add(rotatePlayerOffset(0.14 * sc, midY - 0.14 * sc, midZ, bodyYaw)), cCol);
drawProjectedLine(ctx, client, base.add(rotatePlayerOffset(0.14 * sc, midY + 0.14 * sc, midZ, bodyYaw)), base.add(rotatePlayerOffset(-0.14 * sc, midY - 0.14 * sc, midZ, bodyYaw)), cCol);
} else if (pattern == 4) { // Bolt
Vec3d b1 = base.add(rotatePlayerOffset(0.05 * sc, midY + 0.18 * sc, midZ, bodyYaw));
Vec3d b2 = base.add(rotatePlayerOffset(-0.08 * sc, midY, midZ, bodyYaw));
Vec3d b3 = base.add(rotatePlayerOffset(0.08 * sc, midY, midZ, bodyYaw));
Vec3d b4 = base.add(rotatePlayerOffset(-0.05 * sc, midY - 0.18 * sc, midZ, bodyYaw));
drawProjectedLine(ctx, client, b1, b2, cCol);
drawProjectedLine(ctx, client, b2, b3, cCol);
drawProjectedLine(ctx, client, b3, b4, cCol);
} else { // Stripes
for (int k = 1; k <= 3; k++) {
double f = k / 4.0;
Vec3d l1 = base.add(rotatePlayerOffset(-w, MathHelper.lerp(f, topY, botY), MathHelper.lerp(f, -0.16, -0.16 - sway), bodyYaw));
Vec3d l2 = base.add(rotatePlayerOffset(w, MathHelper.lerp(f, topY, botY), MathHelper.lerp(f, -0.16, -0.16 - sway), bodyYaw));
drawProjectedLine(ctx, client, l1, l2, (0xBB << 24) | cRgb);
}
}
}
}
}
// ==================== 2D ВИЗУАЛЫ, DYNAMIC ISLAND (БЕЗ ???) И ШРИФТ ====================
public static int getAccentColor() {
if (cfg.themeMode == 2) {
return Color.HSBtoRGB((System.currentTimeMillis() % 4000L) / 4000.0f, 0.75f, 1.0f) | 0xFF000000;
}
if (cfg.themeMode == 1) {
return Color.HSBtoRGB(cfg.customHue, 0.78f, 1.0f) | 0xFF000000;
}
return switch (cfg.presetIndex) {
case 1 -> 0xFFB794F4; // Лавандовый как на скрине
case 2 -> 0xFF38BDF8;
case 3 -> 0xFFF87171;
case 4 -> 0xFF34D399;
case 5 -> 0xFFF8FAFC;
default -> 0xFFFBBF24;
};
}
public static void drawStyledText(DrawContext ctx, MinecraftClient client, String text, int x, int y, int color, boolean centered) {
if (cfg.sleekFont) {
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
public static void drawSunEmblem(DrawContext ctx, int x, int y, int size, int accent) {
drawRoundedBox(ctx, x, y, size, size, size / 2, (accent & 0x00FFFFFF) | 0x33000000);
int pad = Math.max(3, size / 4);
drawRoundedBox(ctx, x + pad, y + pad, size - pad * 2, size - pad * 2, (size - pad * 2) / 2, accent);
}
public static void drawStevePreview(DrawContext ctx, int cx, int topY, int accent) {
double sc = cfg.cosmeticScale;
boolean on = cfg.cosmeticsEnabled;
int cCol = getCosmeticColor();
if (on && cfg.capeType > 0) {
int cw = (int) (24 * sc);
int ch = (int) (36 * sc);
drawRoundedBox(ctx, cx - cw / 2, topY + 18, cw, ch, 4, (cCol & 0x00FFFFFF) | 0xAA000000);
drawSunEmblem(ctx, cx - 5, topY + 28, 10, cCol);
}
if (on && cfg.wingType > 0) {
int span = (int) ((24 + ((cfg.wingType - 1) % 5) * 3) * sc);
int wingCol = (cCol & 0x00FFFFFF) | 0x77000000;
drawRoundedBox(ctx, cx - span, topY + 15, span - 5, 16, 6, wingCol);
drawRoundedBox(ctx, cx + 5, topY + 15, span - 5, 16, 6, wingCol);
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
drawRoundedBox(ctx, cx - hw / 2, topY - 4, hw, 4, 2, cCol);
drawRoundedBox(ctx, cx - hw / 4, topY - 8, hw / 2, 4, 2, cCol);
}
}
private void renderCustomCrosshair(DrawContext ctx, MinecraftClient client) {
int cx = client.getWindow().getScaledWidth() / 2;
int cy = client.getWindow().getScaledHeight() / 2;
int accent = getAccentColor();
int len = cfg.crosshairSize;
int gap = cfg.crosshairGap;
ctx.fill(cx - 1, cy - 1, cx + 1, cy + 1, 0xFFFFFFFF);
ctx.fill(cx - gap - len, cy - 1, cx - gap, cy + 1, accent);
ctx.fill(cx + gap, cy - 1, cx + gap + len, cy + 1, accent);
ctx.fill(cx - 1, cy - gap - len, cx + 1, cy - gap, accent);
ctx.fill(cx - 1, cy + gap, cx + 1, cy + gap + len, accent);
}
// ==================== ПЕРЕРАБОТАННЫЕ KEYSTROKES (С ПОЛНЫМ СКРУГЛЕНИЕМ И CPS) ====================
private void renderKeystrokes(DrawContext ctx, MinecraftClient client) {
int accent = getAccentColor();
int bx = cfg.keysX, by = cfg.keysY, s = 23, g = 3;
drawKeyCap(ctx, client, bx + s + g, by, s, s, "W", client.options.forwardKey.isPressed(), accent);
drawKeyCap(ctx, client, bx, by + s + g, s, s, "A", client.options.leftKey.isPressed(), accent);
drawKeyCap(ctx, client, bx + s + g, by + s + g, s, s, "S", client.options.backKey.isPressed(), accent);
drawKeyCap(ctx, client, bx + (s + g) * 2, by + s + g, s, s, "D", client.options.rightKey.isPressed(), accent);
int fullW = s * 3 + g * 2;
drawKeyCap(ctx, client, bx, by + (s + g) * 2, fullW, 17, "SPACE", client.options.jumpKey.isPressed(), accent);
if (cfg.keystrokesShowCps) {
int lmbW = (fullW - g) / 2;
drawKeyCap(ctx, client, bx, by + (s + g) * 2 + 20, lmbW, 17, "LMB " + currentCps, client.options.attackKey.isPressed(), accent);
drawKeyCap(ctx, client, bx + lmbW + g, by + (s + g) * 2 + 20, fullW - lmbW - g, 17, "RMB", client.options.useKey.isPressed(), accent);
}
}
private void drawKeyCap(DrawContext ctx, MinecraftClient client, int x, int y, int w, int h, String label, boolean pressed, int accent) {
drawRoundedBox(ctx, x - 1, y - 1, w + 2, h + 2, 7, pressed ? ((accent & 0x00FFFFFF) | 0x88000000) : 0x44000000);
drawRoundedBox(ctx, x, y, w, h, 6, pressed ? ((accent & 0x00FFFFFF) | 0x55000000) : 0xD8111218);
drawStyledText(ctx, client, label, x + w / 2, y + (h - 7) / 2, pressed ? 0xFFFFFFFF : 0xFFCBD5E1, true);
}
// ==================== ПОЛНОСТЬЮ ПЕРЕРАБОТАННЫЙ DYNAMIC ISLAND (БЕЗ ЗНАКОВ ВОПРОСА) ====================
private void renderDynamicIsland(DrawContext ctx, MinecraftClient client) {
int accent = getAccentColor();
int fps = client.getCurrentFps();
int ping = 0;
if (client.getNetworkHandler() != null && client.player != null && client.getNetworkHandler().getPlayerListEntry(client.player.getUuid()) != null) {
ping = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid()).getLatency();
}
String cleanTrack = sanitizeDisplayString(currentTrack);
boolean hasMusic = cfg.islandShowMedia && !cleanTrack.isEmpty();
String infoText = hasMusic
? cleanTrack
: "SunVisuals  |  " + fps + " FPS  |  " + ping + " ms";
int maxTextArea = 185;
int fullTextW = client.textRenderer.getWidth(infoText);
int displayAreaW = hasMusic ? Math.min(maxTextArea, Math.max(125, fullTextW + 6)) : fullTextW;
float targetWidth = Math.max(165, displayAreaW + 48);
islandAnimWidth += (targetWidth - islandAnimWidth) * 0.16f;
int w = (int) islandAnimWidth;
int h = 24;
int x = (client.getWindow().getScaledWidth() - w) / 2;
int y = 8;
// Полное скругление (pill shape: radius = h / 2 = 12)
drawRoundedBox(ctx, x - 1, y - 1, w + 2, h + 2, 12, (accent & 0x00FFFFFF) | 0x66000000);
drawRoundedBox(ctx, x, y, w, h, 11, 0xEA0E0F15);
drawSunEmblem(ctx, x + 4, y + 3, 18, accent);
int textStartX = x + 27;
int textClipW = w - 48;
if (hasMusic) {
ctx.enableScissor(textStartX, y, textStartX + textClipW, y + h);
if (fullTextW > textClipW) {
String scrollStr = infoText + "   -   " + infoText;
int loopW = client.textRenderer.getWidth(infoText + "   -   ");
int offset = (int) ((System.currentTimeMillis() / 32L) % Math.max(1, loopW));
drawStyledText(ctx, client, scrollStr, textStartX - offset, y + 8, accent, false);
} else {
drawStyledText(ctx, client, infoText, textStartX, y + 8, accent, false);
}
ctx.disableScissor();
int eqX = x + w - 16;
for (int b = 0; b < 3; b++) {
int barH = 3 + (int) ((Math.sin(System.currentTimeMillis() / 130.0 + b * 1.7) + 1.0) * 4.5);
drawRoundedBox(ctx, eqX + b * 3, y + 17 - barH, 2, barH, 1, accent);
}
} else {
drawStyledText(ctx, client, infoText, textStartX, y + 8, 0xFFF1F5F9, false);
}
}
private static String sanitizeDisplayString(String s) {
if (s == null) return "";
StringBuilder sb = new StringBuilder();
for (int i = 0; i < s.length(); i++) {
char c = s.charAt(i);
if (c >= 32 && c != 127 && c != '\uFFFD') {
sb.append(c);
}
}
return sb.toString().trim();
}
private void renderTargetHud(DrawContext ctx, MinecraftClient client, LivingEntity target) {
int accent = getAccentColor();
int width = cfg.targetHudStyle == 1 ? 132 : 156;
int height = cfg.targetHudStyle == 1 ? 38 : 48;
drawRoundedBox(ctx, cfg.hudX - 1, cfg.hudY - 1, width + 2, height + 2, 12, (accent & 0x00FFFFFF) | 0x66000000);
drawRoundedBox(ctx, cfg.hudX, cfg.hudY, width, height, 11, 0xE6111218);
int avSize = height - 12;
drawRoundedBox(ctx, cfg.hudX + 6, cfg.hudY + 6, avSize, avSize, 9, 0xFF1C1D2A);
String name = target.getName().getString();
String initial = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
drawStyledText(ctx, client, initial, cfg.hudX + 6 + avSize / 2, cfg.hudY + height / 2 - 4, accent, true);
int textX = cfg.hudX + avSize + 12;
String trimmedName = client.textRenderer.trimToWidth(name, width - avSize - 18);
drawStyledText(ctx, client, trimmedName, textX, cfg.hudY + 8, 0xFFFFFFFF, false);
float hp = Math.max(0, target.getHealth());
float maxHp = Math.max(1, target.getMaxHealth());
float ratio = Math.min(1.0f, hp / maxHp);
int barY = cfg.hudY + height - 20;
int barWidth = width - avSize - 18;
int barHeight = 13;
drawRoundedBox(ctx, textX, barY, barWidth, barHeight, 6, 0xFF222332);
int fillW = Math.max(8, (int) (barWidth * ratio));
if (hp > 0) drawRoundedBox(ctx, textX, barY, fillW, barHeight, 6, accent);
String hpText = String.format("%.1f HP", hp);
drawStyledText(ctx, client, hpText, textX + barWidth / 2, barY + 3, 0xFFFFFFFF, true);
}
private static String fetchAnyMediaTitle() {
String os = System.getProperty("os.name", "").toLowerCase();
if (!os.contains("win")) return "";
try {
String psScript =
"chcp 65001 > $null; [Console]::OutputEncoding = [System.Text.Encoding]::UTF8; " +
"$title = ''; " +
"$apps = @('Spotify','YandexMusic','AIMP','foobar2000','vlc','Music','chrome','msedge','opera','yandex','firefox','brave'); " +
"p = Get-Process \vert{} Where-Object {apps -contains _.ProcessName } \vert{} Where-Object {_.MainWindowTitle -ne '' } | Select-Object -First 1; " +
"if (\(p -ne\)null) { \(title =\)p.MainWindowTitle; } " +
"Write-Output $title";
ProcessBuilder pb = new ProcessBuilder("powershell", "-NoProfile", "-Command", psScript);
pb.redirectErrorStream(true);
Process p = pb.start();
try (BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
String line = reader.readLine();
p.waitFor();
if (line != null) {
line = line.trim()
.replace(" - YouTube", "")
.replace(" - Google Chrome", "")
.replace(" - Яндекс Браузер", "")
.replace(" — Яндекс Музыка", "")
.replace(" - Microsoft Edge", "");
if (!line.isEmpty()
&& !line.equalsIgnoreCase("Spotify")
&& !line.equalsIgnoreCase("Spotify Free")
&& !line.equalsIgnoreCase("Яндекс Музыка")
&& !line.equalsIgnoreCase("Новая вкладка")
&& !line.contains("???")) {
return line;
}
}
}
} catch (Exception ignored) {}
return "";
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
// ==================== КАСТОМНОЕ ГЛАВНОЕ МЕНЮ + ПРИВЕТСТВИЕ ЮЗЕРА И ЛОГОТИП ====================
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
// Приветствие «Здравствуйте, юзер!» и логотип сверху при запуске
String userName = (this.client != null && this.client.getSession() != null) ? this.client.getSession().getUsername() : "Юзер";
String greet = "Здравствуйте, " + userName + "!";
int gw = this.textRenderer.getWidth(greet) + 38;
int gx = (w - gw) / 2;
int gy = 16;
drawRoundedBox(ctx, gx - 1, gy - 1, gw + 2, 26, 13, (accent & 0x00FFFFFF) | 0x66000000);
drawRoundedBox(ctx, gx, gy, gw, 24, 12, 0xEA101118);
drawSunEmblem(ctx, gx + 4, gy + 3, 18, accent);
drawStyledText(ctx, this.client, greet, gx + 28, gy + 8, 0xFFFFFFFF, false);
int centerX = w / 2;
int topY = h / 2 - 96;
drawSunEmblem(ctx, centerX - 22, topY - 48, 44, accent);
drawStyledText(ctx, this.client, "SUN VISUALS", centerX, topY + 6, 0xFFFFFFFF, true);
drawStyledText(ctx, this.client, "v5.0 Recode  |  1.21.11", centerX, topY + 19, accent, true);
int btnW = 190, btnH = 25;
int btnX = centerX - btnW / 2, btnY = topY + 42;
drawMenuButton(ctx, btnX, btnY, btnW, btnH, "Одиночная игра", mouseX, mouseY, accent);
drawMenuButton(ctx, btnX, btnY + 31, btnW, btnH, "Сетевая игра", mouseX, mouseY, accent);
drawMenuButton(ctx, btnX, btnY + 62, btnW, btnH, "Настройки", mouseX, mouseY, accent);
drawMenuButton(ctx, btnX, btnY + 93, btnW, btnH, "Выйти из игры", mouseX, mouseY, accent);
drawMenuButton(ctx, 14, h - 34, 175, 24, "Фон: " + BG_NAMES[cfg.bgIndex], mouseX, mouseY, accent);
drawMenuButton(ctx, w - 189, h - 34, 175, 24, "Цвет: " + (cfg.themeMode == 2 ? "Rainbow" : (cfg.themeMode == 1 ? "Custom" : PRESET_NAMES[cfg.presetIndex])), mouseX, mouseY, accent);
}
private void drawMenuButton(DrawContext ctx, int x, int y, int w, int h, String text, int mx, int my, int accent) {
boolean hovered = mx >= x && mx <= x + w && my >= y && my <= y + h;
drawRoundedBox(ctx, x - 1, y - 1, w + 2, h + 2, 12, hovered ? ((accent & 0x00FFFFFF) | 0x77000000) : 0x33000000);
drawRoundedBox(ctx, x, y, w, h, 11, hovered ? 0xEB1A1B26 : 0xC80F1017);
drawStyledText(ctx, this.client, text, x + w / 2, y + (h - 7) / 2, hovered ? accent : 0xFFE2E8F0, true);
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
int btnW = 190, btnH = 25, btnX = w / 2 - btnW / 2, btnY = h / 2 - 96 + 42;
if (inBox(mx, my, btnX, btnY, btnW, btnH)) { this.client.setScreen(new SelectWorldScreen(this)); return true; }
if (inBox(mx, my, btnX, btnY + 31, btnW, btnH)) { this.client.setScreen(new MultiplayerScreen(this)); return true; }
if (inBox(mx, my, btnX, btnY + 62, btnW, btnH)) { this.client.setScreen(new OptionsScreen(this, this.client.options)); return true; }
if (inBox(mx, my, btnX, btnY + 93, btnW, btnH)) { this.client.scheduleStop(); return true; }
if (inBox(mx, my, 14, h - 34, 175, 24)) { cfg.bgIndex = (cfg.bgIndex + 1) % BG_NAMES.length; saveConfig(DEFAULT_CONFIG_FILE); return true; }
if (inBox(mx, my, w - 189, h - 34, 175, 24)) {
if (cfg.themeMode == 0) {
cfg.presetIndex++;
if (cfg.presetIndex >= PRESET_NAMES.length) { cfg.presetIndex = 0; cfg.themeMode = 2; }
} else { cfg.themeMode = 0; }
saveConfig(DEFAULT_CONFIG_FILE);
return true;
}
return super.mouseClicked(click, doubled);
}
private boolean inBox(double mx, double my, int x, int y, int w, int h) {
return mx >= x && mx <= x + w && my >= y && my <= y + h;
}
}
// ==================== НОВОЕ ПОЛНОСТЬЮ СКРУГЛЁННОЕ CLICKGUI (СТИЛЬ FANTASY + НАСТРОЙКИ НА ПКМ) ====================
public static class ClickGuiScreen extends Screen {
private int activeTab = 0;
private static final String[] TABS = {"Интерфейс", "Визуалы", "Косметика", "Звуки", "Хелперы", "Конфиги", "Оптимизация"};
private static final String[] TAB_GROUPS = {"ОСНОВНЫЕ", "ОСНОВНЫЕ", "ПЕРСОНАЖ", "ПЕРСОНАЖ", "ОСТАЛЬНЫЕ", "ОСТАЛЬНЫЕ", "ОСТАЛЬНЫЕ"};
private static final String[] TAB_BADGES = {"", "Updated", "New", "", "", "", ""};
private String searchQuery = "";
private boolean typingSearch = false;
private boolean editingAutoGg = false;
// Номер функции, открытой на ПКМ для детальной настройки (-1 = закрыто)
private int rmbConfigIndex = -1;
private boolean draggingHud = false;
private boolean draggingKeys = false;
private int dragOffsetX = 0;
private int dragOffsetY = 0;
public ClickGuiScreen() {
super(Text.literal("SunVisuals 5.0 ClickGUI"));
}
@Override
public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
int accent = getAccentColor();
int w = 465;
int h = 320;
int x = (this.width - w) / 2;
int y = (this.height - h) / 2;
// Внешнее полное скругление окна (radius = 18)
drawRoundedBox(ctx, x - 1, y - 1, w + 2, h + 2, 18, 0xFF22222C);
drawRoundedBox(ctx, x, y, w, h, 17, 0xF5111116);
// Левая панель со скруглением (radius = 14)
int sideW = 128;
drawRoundedBox(ctx, x + 6, y + 6, sideW, h - 12, 14, 0xFF16161D);
// Логотип + название
drawSunEmblem(ctx, x + 14, y + 14, 18, accent);
drawStyledText(ctx, this.client, "SunVisuals", x + 37, y + 18, 0xFFFFFFFF, false);
// Поле поиска (полное скругление)
int searchY = y + 39;
drawRoundedBox(ctx, x + 12, searchY, sideW - 12, 20, 9, typingSearch ? 0xFF242530 : 0xFF1D1D26);
String sText = searchQuery.isEmpty() ? (typingSearch ? "|" : "Поиск...") : searchQuery + (typingSearch ? "|" : "");
drawStyledText(ctx, this.client, sText, x + 20, searchY + 6, typingSearch ? 0xFFFFFFFF : 0xFF64748B, false);
// Вкладки по группам с бейджами Updated / New
int curY = y + 66;
String lastGroup = "";
for (int i = 0; i < TABS.length; i++) {
if (!TAB_GROUPS[i].equals(lastGroup)) {
lastGroup = TAB_GROUPS[i];
drawStyledText(ctx, this.client, lastGroup, x + 15, curY, 0xFF475569, false);
curY += 11;
}
boolean selected = (activeTab == i && searchQuery.isEmpty());
boolean hovered = inBox(mouseX, mouseY, x + 11, curY, sideW - 10, 20);
if (selected || hovered) {
drawRoundedBox(ctx, x + 11, curY, sideW - 10, 20, 8, selected ? 0xFF23242E : 0xFF1B1C24);
}
drawStyledText(ctx, this.client, TABS[i], x + 19, curY + 6, selected ? accent : 0xFFCBD5E1, false);
if (!TAB_BADGES[i].isEmpty()) {
int bw = this.textRenderer.getWidth(TAB_BADGES[i]) + 8;
int bx = x + sideW - bw - 3;
drawRoundedBox(ctx, bx, curY + 4, bw, 12, 6, 0xFF252632);
drawStyledText(ctx, this.client, TAB_BADGES[i], bx + 4, curY + 6, 0xFF94A3B8, false);
}
curY += 22;
}
// Нижний блок профиля (БЕЗ UID, только ник, аватарка и шестерёнка тем)
int profY = y + h - 38;
drawRoundedBox(ctx, x + 11, profY, sideW - 10, 26, 10, 0xFF1B1C24);
drawSunEmblem(ctx, x + 15, profY + 4, 18, accent);
String pName = (this.client != null && this.client.player != null) ? this.client.player.getName().getString() : "Player";
String trimName = this.textRenderer.trimToWidth(pName, 64);
drawStyledText(ctx, this.client, trimName, x + 37, profY + 9, 0xFFF1F5F9, false);
drawStyledText(ctx, this.client, "*", x + sideW - 10, profY + 9, 0xFF94A3B8, true);
// Правая рабочая область
int contentX = x + sideW + 16;
int contentY = y + 14;
int contentW = w - sideW - 26;
String crumb = searchQuery.isEmpty() ? ("Главная  >  " + TABS[activeTab]) : ("Поиск  >  " + searchQuery);
drawStyledText(ctx, this.client, crumb, contentX, contentY + 3, 0xFFCBD5E1, false);
// Верхняя правая таблетка с 4 цветовыми кружками (как на скрине)
int pillW = 58;
int pillX = contentX + contentW - pillW;
drawRoundedBox(ctx, pillX, contentY - 1, pillW, 17, 8, 0xFF1D1E28);
drawRoundedBox(ctx, pillX + 3, contentY + 2, 11, 11, 5, 0xFFFBBF24);
drawRoundedBox(ctx, pillX + 16, contentY + 2, 11, 11, 5, 0xFFB794F4);
drawRoundedBox(ctx, pillX + 29, contentY + 2, 11, 11, 5, 0xFF38BDF8);
drawRoundedBox(ctx, pillX + 42, contentY + 2, 11, 11, 5, Color.HSBtoRGB((System.currentTimeMillis() % 3000L) / 3000f, 0.8f, 1f) | 0xFF000000);
// Капсула заголовка категории + подсказка про ПКМ
int badgeY = contentY + 22;
String titleBadge = TABS[activeTab];
int tbW = this.textRenderer.getWidth(titleBadge) + 18;
drawRoundedBox(ctx, contentX, badgeY, tbW, 18, 9, 0xFF1A1B23);
drawStyledText(ctx, this.client, titleBadge, contentX + 9, badgeY + 5, 0xFFE2E8F0, false);
drawStyledText(ctx, this.client, "ПКМ по функции = настройки", contentX + contentW - 135, badgeY + 5, 0xFF64748B, false);
// Основная скруглённая карточка функций
int cardY = badgeY + 24;
int cardH = h - 70;
drawRoundedBox(ctx, contentX, cardY, contentW, cardH, 13, 0xFF15161D);
int innerX = contentX + 10;
int innerW = contentW - 20;
int rowY = cardY + 9;
if (!searchQuery.isEmpty()) {
drawStyledText(ctx, this.client, "Результаты поиска (ПКМ - настройки):", innerX, rowY, 0xFF94A3B8, false);
rowY += 16;
String q = searchQuery.toLowerCase();
if ("target hud".contains(q)) { drawToggleRow(ctx, innerX, rowY, innerW, "Target HUD", cfg.targetHud, mouseX, mouseY, accent); rowY += 25; }
if ("dynamic island".contains(q)) { drawToggleRow(ctx, innerX, rowY, innerW, "Dynamic Island", cfg.dynamicIsland, mouseX, mouseY, accent); rowY += 25; }
if ("kill effect".contains(q)) { drawCycleRow(ctx, innerX, rowY, innerW, "Kill Effects (15 шт)", KILL_EFFECT_NAMES[cfg.killEffectType], mouseX, mouseY, accent); rowY += 25; }
if ("косметика".contains(q)) { drawToggleRow(ctx, innerX, rowY, innerW, "Косметика (15x3)", cfg.cosmeticsEnabled, mouseX, mouseY, accent); rowY += 25; }
if ("autogg".contains(q)) { drawToggleRow(ctx, innerX, rowY, innerW, "AutoGG", cfg.autoGgEnabled, mouseX, mouseY, accent); rowY += 25; }
} else {
switch (activeTab) {
case 0 -> { // Интерфейс (HUD) + настройки на ПКМ
drawToggleRow(ctx, innerX, rowY, innerW, "Target HUD (ПКМ - стиль)", cfg.targetHud, mouseX, mouseY, accent);
if (rmbConfigIndex == 0) {
drawCycleRow(ctx, innerX + 8, rowY + 23, innerW - 8, "  Стиль Target HUD", cfg.targetHudStyle == 1 ? "Compact" : "Modern", mouseX, mouseY, accent);
rowY += 22;
}
drawToggleRow(ctx, innerX, rowY + 25, innerW, "Dynamic Island (ПКМ - медиа)", cfg.dynamicIsland, mouseX, mouseY, accent);
if (rmbConfigIndex == 1) {
drawToggleRow(ctx, innerX + 8, rowY + 48, innerW - 8, "  Показывать трек с ПК", cfg.islandShowMedia, mouseX, mouseY, accent);
rowY += 22;
}
drawToggleRow(ctx, innerX, rowY + 50, innerW, "Keystrokes (ПКМ - CPS)", cfg.keystrokes, mouseX, mouseY, accent);
if (rmbConfigIndex == 2) {
drawToggleRow(ctx, innerX + 8, rowY + 73, innerW - 8, "  Счётчик LMB CPS / RMB", cfg.keystrokesShowCps, mouseX, mouseY, accent);
rowY += 22;
}
drawToggleRow(ctx, innerX, rowY + 75, innerW, "Кастомный прицел (ПКМ - размер)", cfg.customCrosshair, mouseX, mouseY, accent);
if (rmbConfigIndex == 3) {
drawSliderRow(ctx, innerX + 8, rowY + 98, innerW - 8, "  Длина линий прицела", cfg.crosshairSize + " px", (cfg.crosshairSize - 2) / 10.0f, accent);
rowY += 24;
}
drawToggleRow(ctx, innerX, rowY + 100, innerW, "AutoSprint (Авто-бег)", cfg.autoSprint, mouseX, mouseY, accent);
}
case 1 -> { // Визуалы и Бой (+ПКМ настройки для каждой)
drawCycleRow(ctx, innerX, rowY, innerW, "Kill Effects (15 видов / ПКМ)", KILL_EFFECT_NAMES[cfg.killEffectType], mouseX, mouseY, accent);
if (rmbConfigIndex == 0) {
drawSliderRow(ctx, innerX + 8, rowY + 23, innerW - 8, "  Масштаб эффекта убийства", String.format("%.1fx", cfg.killEffectScale), (cfg.killEffectScale - 0.5f) / 1.5f, accent);
rowY += 24;
}
drawToggleRow(ctx, innerX, rowY + 25, innerW, "Jump Circles (ПКМ - радиус)", cfg.jumpCircles, mouseX, mouseY, accent);
if (rmbConfigIndex == 1) {
drawSliderRow(ctx, innerX + 8, rowY + 48, innerW - 8, "  Радиус кольца прыжка", String.format("%.1fm", cfg.jumpCircleRadius), (cfg.jumpCircleRadius - 0.6f) / 1.8f, accent);
rowY += 24;
}
drawToggleRow(ctx, innerX, rowY + 50, innerW, "Neon Trails (ПКМ - длина)", cfg.playerTrails, mouseX, mouseY, accent);
if (rmbConfigIndex == 2) {
drawSliderRow(ctx, innerX + 8, rowY + 73, innerW - 8, "  Длина шлейфа (мс)", cfg.trailLength + " ms", (cfg.trailLength - 200) / 1300.0f, accent);
rowY += 24;
}
drawToggleRow(ctx, innerX, rowY + 75, innerW, "Entity ESP (ПКМ - трейсеры)", cfg.entityEsp, mouseX, mouseY, accent);
if (rmbConfigIndex == 3) {
drawToggleRow(ctx, innerX + 8, rowY + 98, innerW - 8, "  Линии до целей (Tracers)", cfg.espTracers, mouseX, mouseY, accent);
rowY += 22;
}
drawToggleRow(ctx, innerX, rowY + 100, innerW, "Hit Particles (ПКМ - вид и кол-во)", cfg.hitParticles, mouseX, mouseY, accent);
if (rmbConfigIndex == 4) {
String[] pNames = {"EndRod", "Flame", "Heart", "Spark"};
drawCycleRow(ctx, innerX + 8, rowY + 123, innerW - 8, "  Тип частиц удара", pNames[cfg.hitParticleStyle], mouseX, mouseY, accent);
rowY += 22;
}
drawToggleRow(ctx, innerX, rowY + 125, innerW, "Fullbright (Макс. яркость)", cfg.fullbright, mouseX, mouseY, accent);
drawToggleRow(ctx, innerX, rowY + 150, innerW, "NoHurtCam (Без тряски урона)", cfg.noHurtCam, mouseX, mouseY, accent);
}
case 2 -> { // Косметика (15x3 + цвет + оптимизация + Стив)
drawToggleRow(ctx, innerX, rowY, innerW, "Косметика на игроке (ПКМ - высота)", cfg.cosmeticsEnabled, mouseX, mouseY, accent);
drawCycleRow(ctx, innerX, rowY + 24, innerW, "Шляпы (15 видов)", HAT_NAMES[cfg.hatType], mouseX, mouseY, accent);
drawCycleRow(ctx, innerX, rowY + 48, innerW, "Крылья (15 видов)", WING_NAMES[cfg.wingType], mouseX, mouseY, accent);
drawCycleRow(ctx, innerX, rowY + 72, innerW, "Плащи (15 видов)", CAPE_NAMES[cfg.capeType], mouseX, mouseY, accent);
drawCycleRow(ctx, innerX, rowY + 96, innerW, "Цвет косметики (ПКМ - оттенок)", COSM_COLOR_NAMES[cfg.cosmeticColorMode], mouseX, mouseY, getCosmeticColor());
if (rmbConfigIndex == 4) {
drawSliderRow(ctx, innerX + 8, rowY + 118, innerW - 8, "  Свой оттенок косметики", (int) (cfg.cosmeticHue * 360) + " deg", cfg.cosmeticHue, getCosmeticColor());
} else {
drawSliderRow(ctx, innerX, rowY + 118, innerW, "Размер косметики", String.format("%.1fx", cfg.cosmeticScale), (cfg.cosmeticScale - 0.6f) / 0.8f, getCosmeticColor());
}
// Стив-превью с косметикой внизу
int prevY = rowY + 144;
drawRoundedBox(ctx, innerX, prevY, innerW, 74, 10, 0xFF101117);
drawStyledText(ctx, this.client, "Стив (Превью):", innerX + 10, prevY + 8, 0xFF94A3B8, false);
drawStyledText(ctx, this.client, cfg.cosmeticsEnabled ? "Надето (жми F5)" : "Выключено", innerX + 10, prevY + 21, getCosmeticColor(), false);
drawStevePreview(ctx, innerX + innerW / 2 + 30, prevY + 10, accent);
}
case 3 -> { // Звуки (Фикс WAV + Pitch на ПКМ)
drawCycleRow(ctx, innerX, rowY, innerW, "Звук удара (ПКМ - тон)", HIT_SOUNDS[cfg.hitSoundType], mouseX, mouseY, accent);
if (rmbConfigIndex == 0) {
drawSliderRow(ctx, innerX + 8, rowY + 23, innerW - 8, "  Тон звука удара", String.format("%.2fx", cfg.hitSoundPitch), (cfg.hitSoundPitch - 0.5f) / 1.5f, accent);
rowY += 24;
}
drawCycleRow(ctx, innerX, rowY + 25, innerW, "Звук убийства (ПКМ - тон)", KILL_SOUNDS[cfg.killSoundType], mouseX, mouseY, accent);
if (rmbConfigIndex == 1) {
drawSliderRow(ctx, innerX + 8, rowY + 48, innerW - 8, "  Тон звука килла", String.format("%.2fx", cfg.killSoundPitch), (cfg.killSoundPitch - 0.5f) / 1.5f, accent);
rowY += 24;
}
drawCycleRow(ctx, innerX, rowY + 50, innerW, "Проверить звук удара", "[Тест]", mouseX, mouseY, accent);
drawCycleRow(ctx, innerX, rowY + 75, innerW, "Проверить звук убийства", "[Тест]", mouseX, mouseY, accent);
drawCycleRow(ctx, innerX, rowY + 100, innerW, "Папка для hit.wav / kill.wav", "[Открыть]", mouseX, mouseY, accent);
drawStyledText(ctx, this.client, "Поддержка любых 16/24/32-bit WAV файлов!", innerX + 2, rowY + 132, 0xFF64748B, false);
}
case 4 -> { // Хелперы / Misc (AI Pets с маскотами + AutoGG на ПКМ)
drawCycleRow(ctx, innerX, rowY, innerW, "AI-Питомец (Маскот)", AI_PET_NAMES[cfg.aiPetType], mouseX, mouseY, accent);
if (cfg.aiPetType > 0) {
drawAiMascot(ctx, innerX + innerW - 95, rowY - 3, cfg.aiPetType);
}
drawToggleRow(ctx, innerX, rowY + 30, innerW, "AutoGG (ЛКМ Вкл, ПКМ Текст)", cfg.autoGgEnabled, mouseX, mouseY, accent);
int ggBoxY = rowY + 56;
drawRoundedBox(ctx, innerX, ggBoxY, innerW, 24, 8, editingAutoGg ? 0xFF242532 : 0xFF191A23);
String ggDisplay = "Текст AutoGG: " + cfg.autoGgText + (editingAutoGg ? "|" : " (ПКМ сверху)");
drawStyledText(ctx, this.client, ggDisplay, innerX + 8, ggBoxY + 8, 0xFFE2E8F0, false);
drawToggleRow(ctx, innerX, rowY + 86, innerW, "Кастомный сглаженный шрифт", cfg.sleekFont, mouseX, mouseY, accent);
drawToggleRow(ctx, innerX, rowY + 111, innerW, "Кастомное главное меню", cfg.customMenu, mouseX, mouseY, accent);
drawCycleRow(ctx, innerX, rowY + 136, innerW, "Фон главного меню", BG_NAMES[cfg.bgIndex], mouseX, mouseY, accent);
}
case 5 -> { // Система Конфигов
drawStyledText(ctx, this.client, "Активный профиль: " + activeProfileName + ".json", innerX + 2, rowY + 4, accent, false);
drawCycleRow(ctx, innerX, rowY + 24, innerW, "Сохранить текущий конфиг", "[Save]", mouseX, mouseY, accent);
drawCycleRow(ctx, innerX, rowY + 49, innerW, "Загрузить PvP Пресет (Max FPS)", "[Load PvP]", mouseX, mouseY, accent);
drawCycleRow(ctx, innerX, rowY + 74, innerW, "Загрузить Beauty Пресет (Ultra)", "[Load Ultra]", mouseX, mouseY, accent);
drawCycleRow(ctx, innerX, rowY + 99, innerW, "Сбросить настройки по умолчанию", "[Reset]", mouseX, mouseY, 0xFFEF4444);
drawCycleRow(ctx, innerX, rowY + 124, innerW, "Открыть папку с конфигами", "[Открыть]", mouseX, mouseY, accent);
}
case 6 -> { // Оптимизация
drawToggleRow(ctx, innerX, rowY, innerW, "Оптимизация 3D-косметики (FPS+)", cfg.optimizeCosmetics, mouseX, mouseY, accent);
drawToggleRow(ctx, innerX, rowY + 25, innerW, "Уменьшить количество частиц", cfg.optimizeParticles, mouseX, mouseY, accent);
drawToggleRow(ctx, innerX, rowY + 50, innerW, "Fullbright Boost", cfg.fullbright, mouseX, mouseY, accent);
drawCycleRow(ctx, innerX, rowY + 75, innerW, "Очистить оперативную память", "[GC Clean]", mouseX, mouseY, accent);
String modeLabel = cfg.themeMode == 2 ? "Rainbow RGB" : (cfg.themeMode == 1 ? "Custom Hue" : PRESET_NAMES[cfg.presetIndex]);
drawCycleRow(ctx, innerX, rowY + 100, innerW, "Тема интерфейса", modeLabel, mouseX, mouseY, accent);
drawSliderRow(ctx, innerX, rowY + 125, innerW, "Свой оттенок темы", (int) (cfg.customHue * 360) + " deg", cfg.customHue, accent);
}
}
}
super.render(ctx, mouseX, mouseY, delta);
}
private void drawToggleRow(DrawContext ctx, int x, int y, int w, String label, boolean state, int mx, int my, int accent) {
boolean hovered = inBox(mx, my, x, y, w, 21);
if (hovered) drawRoundedBox(ctx, x - 4, y - 1, w + 8, 23, 8, 0xFF1C1D27);
drawStyledText(ctx, this.client, label, x + 2, y + 6, 0xFFE2E8F0, false);
int boxSize = 13;
int bx = x + w - boxSize - 2;
int by = y + 4;
drawRoundedBox(ctx, bx, by, boxSize, boxSize, 4, state ? accent : 0xFF262734);
if (state) drawStyledText(ctx, this.client, "v", bx + 6, by + 2, 0xFF0E0F14, true);
}
private void drawCycleRow(DrawContext ctx, int x, int y, int w, String label, String val, int mx, int my, int accent) {
boolean hovered = inBox(mx, my, x, y, w, 21);
if (hovered) drawRoundedBox(ctx, x - 4, y - 1, w + 8, 23, 8, 0xFF1C1D27);
drawStyledText(ctx, this.client, label, x + 2, y + 6, 0xFFE2E8F0, false);
int vw = this.textRenderer.getWidth(val);
drawStyledText(ctx, this.client, val, x + w - vw - 2, y + 6, accent, false);
}
private void drawSliderRow(DrawContext ctx, int x, int y, int w, String label, String valText, float ratio, int accent) {
ratio = MathHelper.clamp(ratio, 0.0f, 1.0f);
drawStyledText(ctx, this.client, label, x + 2, y + 2, 0xFFE2E8F0, false);
int vw = this.textRenderer.getWidth(valText);
drawStyledText(ctx, this.client, valText, x + w - vw - 2, y + 2, 0xFF94A3B8, false);
int barY = y + 15;
int barW = w - 4;
drawRoundedBox(ctx, x + 2, barY, barW, 4, 2, 0xFF262734);
int fillW = Math.max(4, (int) (barW * ratio));
drawRoundedBox(ctx, x + 2, barY, fillW, 4, 2, accent);
drawRoundedBox(ctx, x + 2 + fillW - 4, barY - 2, 8, 8, 4, 0xFFFFFFFF);
}
