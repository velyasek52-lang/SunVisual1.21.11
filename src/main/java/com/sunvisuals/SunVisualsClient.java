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
        // HUD
        public boolean targetHud = true;
        public boolean targetHudShowDistance = true;
        public boolean dynamicIsland = true;
        public boolean islandShowFps = true;
        public boolean keystrokes = true;
        public boolean keystrokesShowCps = true;
        public boolean customCrosshair = true;
        public int crosshairSize = 5;
        public int crosshairGap = 3;
        public boolean watermark = true;
        public boolean armorHud = false;

        // Мир и Бой
        public int killEffectType = 2;
        public float killEffectScale = 1.0f;
        public boolean jumpCircles = true;
        public float jumpCircleRadius = 1.3f;
        public boolean playerTrails = true;
        public int trailLength = 25;
        public boolean hitParticles = true;
        public int particleCount = 14;
        public boolean entityEsp = false;
        public boolean fullbright = true;
        public boolean chinaHat = false;
        public boolean damageFlash = true;
        public boolean lowFire = true;

        // Косметика (15 видов + цвет + масштаб)
        public boolean cosmeticsEnabled = true;
        public int hatType = 1;
        public int wingType = 1;
        public int capeType = 1;
        public int cosmeticColorMode = 0; // 0=Акцент темы, 1..6=Пресеты, 7=Custom Hue, 8=Rainbow
        public float cosmeticHue = 0.12f;
        public float cosmeticScale = 1.0f;
        public boolean cosmeticFirstPerson = false;

        // Звуки
        public int hitSoundType = 1;
        public float hitSoundVolume = 0.9f;
        public int killSoundType = 1;
        public float killSoundVolume = 0.9f;

        // Misc & Оптимизация
        public int aiPetType = 2; // 0=Выкл, 1=Claude, 2=Gemini, 3=DeepSeek, 4=GPT
        public boolean autoGgEnabled = true;
        public String autoGgText = "GG";
        public boolean optimizeParticles = false;
        public int entityRenderDist = 48;

        // Темы и UI
        public int themeMode = 0; // 0=Preset, 1=Custom Hue, 2=Rainbow
        public int presetIndex = 0;
        public float customHue = 0.11f;
        public int menuAlpha = 242;
        public boolean sleekFont = true;
        public boolean customMenu = true;
        public int bgIndex = 0;

        public int hudX = 25;
        public int hudY = 55;
        public int keysX = 25;
        public int keysY = 115;
    }

    public static ModConfig cfg = new ModConfig();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File CONFIG_DIR = new File(FabricLoader.getInstance().getConfigDir().toFile(), "sunvisuals");
    private static final File SOUNDS_DIR = new File(CONFIG_DIR, "sounds");
    private static final File CONFIG_FILE = new File(CONFIG_DIR, "sunvisuals_v5.json");

    public static final String[] KILL_EFFECT_NAMES = {
            "Выкл",
            "1. Растворение",
            "2. Чёрная дыра",
            "3. Взрыв",
            "4. Пронзание",
            "5. Гроза (Молния)",
            "6. Вознесение души",
            "7. Ледяной кристалл",
            "8. Кровавый фонтан",
            "9. Солнечная вспышка",
            "10. Неоновый смерч",
            "11. Матричный распад",
            "12. Фейерверк",
            "13. Ударная волна",
            "14. Звёздный дождь",
            "15. Тёмный портал"
    };

    public static final String[] HAT_NAMES = {
            "Выкл", "1. China Hat", "2. Neon Halo", "3. Sun Crown", "4. Cyber Horns",
            "5. Orbit Spheres", "6. Wizard Cone", "7. Cat Ears", "8. Devil Horns",
            "9. Angel Ring", "10. Samurai Kabuto", "11. Pixel TopHat", "12. Star Tiara",
            "13. Solar Disc", "14. Viking Helm", "15. Cyber Visor"
    };

    public static final String[] WING_NAMES = {
            "Выкл", "1. Angel Wings", "2. Demon Wings", "3. Cyber Neon", "4. Butterfly",
            "5. Sun Blades", "6. Phoenix Fire", "7. Dragon Wings", "8. Fairy Dust",
            "9. Mecha Jet", "10. Crystal Shards", "11. Bat Wings", "12. Valkyrie",
            "13. Astral Web", "14. Holo Feathers", "15. Void Rift"
    };

    public static final String[] CAPE_NAMES = {
            "Выкл", "1. Sun Logo", "2. Crown Crest", "3. Cyber Cross", "4. Lightning Bolt",
            "5. Minimal Silk", "6. Star Emblem", "7. Diamond Core", "8. Winged Shield",
            "9. Matrix Grid", "10. Sakura Wave", "11. Flame Tail", "12. Yin Yang",
            "13. Infinity Loop", "14. Trident Mark", "15. Royal Banner"
    };

    public static final String[] COSMETIC_COLORS = {
            "Цвет темы", "Золотой", "Неон Фиолет", "Кибер Циан", "Алый", "Изумруд", "Белый", "Свой Hue", "Rainbow RGB"
    };

    public static final String[] HIT_SOUNDS = {"Выкл", "Bell Ding", "XP Orb", "Crystal Note", "Pop Hit", "Custom WAV"};
    public static final String[] KILL_SOUNDS = {"Выкл", "Thunder Strike", "Level Up", "Anvil Smash", "Dragon Roar", "Custom WAV"};
    public static final String[] AI_PET_NAMES = {"Выкл", "Claude", "Gemini", "DeepSeek", "GPT-4o"};
    public static final String[] PRESET_NAMES = {"Sun Gold", "Neon Purple", "Cyber Cyan", "Crimson", "Emerald", "Snow White"};
    public static final String[] BG_NAMES = {"Паутина частиц", "Солнечные искры", "Неоновые волны", "Звёздный варп", "Кибер-сетка"};

    public static LivingEntity currentTarget = null;
    public static long lastHitTime = 0;
    public static volatile String currentTrack = "";
    private static float islandAnimWidth = 155f;
    private static boolean wasOnGround = true;
    private static final List<Long> leftClicks = new ArrayList<>();
    private static boolean lmbWasDown = false;

    private static final long bootTime = System.currentTimeMillis();
    private static String aiPetMessage = "";
    private static long aiPetMsgTime = 0;
    private static long lastAutoGgTime = 0;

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
        SOUNDS_DIR.mkdirs();
        loadConfig();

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
                    currentTrack = fetchCleanMediaTitle();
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
// CPS трекер
boolean lmb = GLFW.glfwGetMouseButton(client.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_1) == GLFW.GLFW_PRESS;
if (lmb && !lmbWasDown) {
leftClicks.add(System.currentTimeMillis());
}
lmbWasDown = lmb;
long now = System.currentTimeMillis();
leftClicks.removeIf(t -> now - t > 1000L);
if (cfg.fullbright && client.options.getGamma().getValue() < 12.0) {
client.options.getGamma().setValue(12.0);
}
if (cfg.jumpCircles) {
boolean onGround = client.player.isOnGround();
if (wasOnGround && !onGround && client.player.getVelocity().y > 0.08) {
jumpCirclesList.add(new JumpCircle(client.player.getX(), client.player.getY() + 0.04, client.player.getZ(), now));
}
wasOnGround = onGround;
}
if (cfg.playerTrails && (client.player.getVelocity().horizontalLengthSquared() > 0.0005 || !client.player.isOnGround())) {
trailPoints.add(new TrailPoint(client.player.getX(), client.player.getY() + 0.15, client.player.getZ(), now));
while (trailPoints.size() > cfg.trailLength) {
trailPoints.remove(0);
}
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
int count = cfg.optimizeParticles ? Math.max(2, cfg.particleCount / 3) : cfg.particleCount;
for (int i = 0; i < count; i++) {
double offsetX = (Math.random() - 0.5) * 0.9;
double offsetY = Math.random() * living.getHeight();
double offsetZ = (Math.random() - 0.5) * 0.9;
world.addParticleClient(ParticleTypes.END_ROD,
living.getX() + offsetX,
living.getY() + offsetY,
living.getZ() + offsetZ,
0.0, 0.06, 0.0);
}
}
}
return ActionResult.PASS;
});
HudRenderCallback.EVENT.register((drawContext, renderTickCounter) -> {
MinecraftClient client = MinecraftClient.getInstance();
if (client.player == null || client.world == null) return;
renderProjected3DVisuals(drawContext, client);
if (cfg.watermark) {
drawStyledText(drawContext, client, "§lSUN§fVISUALS §75.0", 10, 10, getAccentColor(), false);
}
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
// ==================== ЦВЕТА АКЦЕНТА И КОСМЕТИКИ ====================
public static int getAccentColor() {
if (cfg.themeMode == 2) {
return Color.HSBtoRGB((System.currentTimeMillis() % 4000L) / 4000.0f, 0.78f, 1.0f) | 0xFF000000;
}
if (cfg.themeMode == 1) {
return Color.HSBtoRGB(cfg.customHue, 0.80f, 1.0f) | 0xFF000000;
}
return switch (cfg.presetIndex) {
case 1 -> 0xFFA855F7;
case 2 -> 0xFF06B6D4;
case 3 -> 0xFFEF4444;
case 4 -> 0xFF10B981;
case 5 -> 0xFFF8FAFC;
default -> 0xFFFFAA00;
};
}
public static int getCosmeticColor() {
return switch (cfg.cosmeticColorMode) {
case 1 -> 0xFFFFAA00;
case 2 -> 0xFFA855F7;
case 3 -> 0xFF06B6D4;
case 4 -> 0xFFEF4444;
case 5 -> 0xFF10B981;
case 6 -> 0xFFFFFFFF;
case 7 -> Color.HSBtoRGB(cfg.cosmeticHue, 0.85f, 1.0f) | 0xFF000000;
case 8 -> Color.HSBtoRGB((System.currentTimeMillis() % 3500L) / 3500.0f, 0.82f, 1.0f) | 0xFF000000;
default -> getAccentColor();
};
}
// ==================== УБИЙСТВА, ЗВУКИ, AI ПИТОМЕЦ, AUTOGG ====================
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
case 1 -> "Claude: Блестящий килл по " + targetName + "! Идеально.";
case 2 -> "Gemini: Отличный килл! " + targetName + " повержен!";
case 3 -> "DeepSeek: Цель " + targetName + " устранена. Точность 100%.";
default -> "GPT-4o: Молодец! Чистая победа над " + targetName + "!";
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
int count = cfg.optimizeParticles ? 10 : 28;
for (int i = 0; i < count; i++) {
double rx = (Math.random() - 0.5) * 1.5;
double ry = (Math.random() - 0.5) * 1.5;
double rz = (Math.random() - 0.5) * 1.5;
var pType = switch (type) {
case 3, 9 -> ParticleTypes.FLAME;
case 6 -> ParticleTypes.SOUL;
case 7 -> ParticleTypes.SNOWFLAKE;
case 11 -> ParticleTypes.ENCHANT;
case 12 -> ParticleTypes.FIREWORK;
default -> ParticleTypes.END_ROD;
};
client.world.addParticleClient(pType, x + rx, y + ry, z + rz, rx * 0.16, 0.09, rz * 0.16);
}
}
private static boolean playCustomWav(String fileName) {
File f = new File(SOUNDS_DIR, fileName);
if (!f.exists() || !f.isFile()) return false;
new Thread(() -> {
try (AudioInputStream ais = AudioSystem.getAudioInputStream(f)) {
Clip clip = AudioSystem.getClip();
clip.open(ais);
clip.start();
} catch (Exception ignored) {}
}, "SunVisuals-Audio").start();
return true;
}
private static void playHitSound(MinecraftClient client) {
if (client.player == null || cfg.hitSoundType == 0) return;
if (cfg.hitSoundType == 5) {
if (playCustomWav("hit.wav")) return;
}
float v = cfg.hitSoundVolume;
switch (cfg.hitSoundType) {
case 1 -> client.player.playSound(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), v, 1.45f);
case 2 -> client.player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, v, 1.25f);
case 3 -> client.player.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, v, 1.5f);
default -> client.player.playSound(SoundEvents.ENTITY_ITEM_PICKUP, v, 1.6f);
}
}
private static void playKillSound(MinecraftClient client) {
if (client.player == null || cfg.killSoundType == 0) return;
if (cfg.killSoundType == 5) {
if (playCustomWav("kill.wav")) return;
}
float v = cfg.killSoundVolume;
switch (cfg.killSoundType) {
case 1 -> client.player.playSound(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, v * 0.7f, 1.3f);
case 2 -> client.player.playSound(SoundEvents.ENTITY_PLAYER_LEVELUP, v, 1.15f);
case 3 -> client.player.playSound(SoundEvents.BLOCK_ANVIL_LAND, v * 0.75f, 1.4f);
default -> client.player.playSound(SoundEvents.ENTITY_ENDER_DRAGON_GROWL, v * 0.65f, 1.35f);
}
}
// ==================== УНИКАЛЬНЫЕ МАСКОТЫ ДЛЯ AI PETS ====================
private void renderAiPetHud(DrawContext ctx, MinecraftClient client) {
int sw = client.getWindow().getScaledWidth();
int sh = client.getWindow().getScaledHeight();
int bob = (int) (Math.sin(System.currentTimeMillis() / 220.0) * 3);
int px = sw - 48;
int py = sh - 54 + bob;
int petColor = switch (cfg.aiPetType) {
case 1 -> 0xFFD97757; // Claude (терракотово-оранжевый)
case 2 -> 0xFF3B82F6; // Gemini (сине-голубой)
case 3 -> 0xFF6366F1; // DeepSeek (индиго)
default -> 0xFF10A37F; // GPT-4o (изумрудный)
};
// Свечение и база маскота
drawRoundedBox(ctx, px - 2, py - 2, 34, 34, 12, (petColor & 0x00FFFFFF) | 0x55000000);
drawRoundedBox(ctx, px, py, 30, 30, 10, 0xEC11121A);
// Индивидуальная внешность каждого маскота
switch (cfg.aiPetType) {
case 1 -> { // Claude: милый оранжевый котик-робот с ушками и лучами
ctx.fill(px + 4, py - 4, px + 9, py + 1, petColor);
ctx.fill(px + 21, py - 4, px + 26, py + 1, petColor);
drawRoundedBox(ctx, px + 6, py + 9, 5, 5, 2, petColor);
drawRoundedBox(ctx, px + 19, py + 9, 5, 5, 2, petColor);
ctx.fill(px + 12, py + 18, px + 18, py + 20, 0xFFFFFFFF);
}
case 2 -> { // Gemini: звёздный дух с 4-конечной искрой во лбу
ctx.fill(px + 14, py - 6, px + 16, py + 1, 0xFF60A5FA);
ctx.fill(px + 11, py - 3, px + 19, py - 1, 0xFF60A5FA);
drawRoundedBox(ctx, px + 7, py + 10, 4, 6, 2, 0xFF60A5FA);
drawRoundedBox(ctx, px + 19, py + 10, 4, 6, 2, 0xFFA855F7);
drawRoundedBox(ctx, px + 11, py + 19, 8, 3, 1, 0xFFFFFFFF);
}
case 3 -> { // DeepSeek: кибер-кит с плавником сверху и визором
drawRoundedBox(ctx, px + 11, py - 5, 8, 5, 2, petColor);
drawRoundedBox(ctx, px + 4, py + 8, 22, 7, 3, 0xFF1E293B);
ctx.fill(px + 7, py + 10, px + 12, py + 13, 0xFF38BDF8);
ctx.fill(px + 18, py + 10, px + 23, py + 13, 0xFF38BDF8);
}
default -> { // GPT-4o: круглый дрон с антенной-сферой
ctx.fill(px + 14, py - 5, px + 16, py, petColor);
drawRoundedBox(ctx, px + 12, py - 8, 6, 4, 2, 0xFFFFFFFF);
drawRoundedBox(ctx, px + 7, py + 10, 5, 5, 2, petColor);
drawRoundedBox(ctx, px + 18, py + 10, 5, 5, 2, petColor);
}
}
drawStyledText(ctx, client, AI_PET_NAMES[cfg.aiPetType], px + 15, py + 33, petColor, true);
if (!aiPetMessage.isEmpty() && System.currentTimeMillis() - aiPetMsgTime < 4500) {
int msgW = client.textRenderer.getWidth(aiPetMessage) + 18;
int bx = px - msgW - 8;
int by = py + 4;
drawRoundedBox(ctx, bx - 1, by - 1, msgW + 2, 22, 10, (petColor & 0x00FFFFFF) | 0x66000000);
drawRoundedBox(ctx, bx, by, msgW, 20, 9, 0xEE101119);
drawStyledText(ctx, client, aiPetMessage, bx + 9, by + 6, 0xFFFFFFFF, false);
}
}
// ==================== 3D ПРОЕКЦИЯ, КОСМЕТИКА (15 ВИДОВ), 15 KILL EFFECTS ====================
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
int stepInc = Math.max(1, steps / 34);
for (int i = 0; i <= steps; i += stepInc) {
int lx = s1[0] + (s2[0] - s1[0]) * i / steps;
int ly = s1[1] + (s2[1] - s1[1]) * i / steps;
ctx.fill(lx, ly, lx + 2, ly + 2, color);
}
}
private void drawProjectedCircle(DrawContext ctx, MinecraftClient client, Vec3d center, double radius, int color) {
int segs = 24;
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
@SuppressWarnings("rawtypes")
private void renderProjected3DVisuals(DrawContext ctx, MinecraftClient client) {
int accent = getAccentColor();
int rgbOnly = accent & 0x00FFFFFF;
long now = System.currentTimeMillis();
// 1. 15 Детальных Kill Effects
Iterator keIt = activeKillEffects.iterator();
while (keIt.hasNext()) {
ActiveKillEffect ke = (ActiveKillEffect) keIt.next();
float age = (now - ke.time) / 1450.0f;
if (age >= 1.0f) { keIt.remove(); continue; }
int alpha = (int) ((1.0f - age) * 245);
int col = (alpha << 24) | rgbOnly;
double ks = cfg.killEffectScale;
Vec3d base = new Vec3d(ke.x, ke.y, ke.z);
Vec3d mid = base.add(0, ke.height * 0.5, 0);
switch (ke.type) {
case 1 -> { // Растворение: поднимающиеся кольца силуэта
for (int k = 0; k < 6; k++) {
double ry = (k / 6.0) * ke.height + age * 0.85 * ks;
drawProjectedCircle(ctx, client, base.add(0, ry, 0), 0.45 * ks * (1.0 - age * 0.7), col);
}
}
case 2 -> { // Чёрная дыра: затягивающий вихрь + чёрное ядро
drawProjectedCircle(ctx, client, mid, (0.28 + (1.0 - age) * 0.35) * ks, 0xFF050508);
drawProjectedCircle(ctx, client, mid, (0.35 + (1.0 - age) * 0.4) * ks, col);
for (int k = 0; k < 14; k++) {
double ang = age * 11.0 + k * (Math.PI * 2 / 14);
double r = (1.0 - age) * 1.65 * ks;
Vec3d outer = mid.add(Math.cos(ang) * r, Math.sin(ang * 0.5) * 0.65, Math.sin(ang) * r);
drawProjectedLine(ctx, client, outer, mid, col);
}
}
case 3 -> { // Взрыв: двойная сфера + осколки
drawProjectedCircle(ctx, client, mid, age * 2.0 * ks, col);
for (int k = 0; k < 18; k++) {
double a1 = k * 2.39996;
double dist = age * 2.3 * ks;
Vec3d end = mid.add(Math.cos(a1) * dist, Math.sin(k) * dist * 0.85, Math.sin(a1) * dist);
drawProjectedLine(ctx, client, mid, end, col);
}
}
case 4 -> { // Пронзание: 8 энергетических копий со всех сторон
for (int k = 0; k < 8; k++) {
double ang = k * (Math.PI / 4);
double startR = 1.9 * ks * (1.0 - Math.min(1.0f, age * 1.6f));
Vec3d p1 = mid.add(Math.cos(ang) * (startR + 1.0 * ks), 0.8 - (k % 3) * 0.25, Math.sin(ang) * (startR + 1.0 * ks));
Vec3d p2 = mid.add(Math.cos(ang) * startR, -0.25, Math.sin(ang) * startR);
drawProjectedLine(ctx, client, p1, p2, col);
}
}
case 5 -> { // Гроза (Молния с зигзагом и ударным кольцом)
Vec3d top = base.add(0, 8.0 * ks, 0);
Vec3d z1 = base.add(0.32, 5.4 * ks, -0.24);
Vec3d z2 = base.add(-0.30, 2.7 * ks, 0.28);
drawProjectedLine(ctx, client, top, z1, (alpha << 24) | 0xFFFFFF);
drawProjectedLine(ctx, client, z1, z2, col);
drawProjectedLine(ctx, client, z2, base, (alpha << 24) | 0xFFFFFF);
drawProjectedCircle(ctx, client, base.add(0, 0.05, 0), age * 1.9 * ks, col);
}
case 6 -> { // Вознесение души
Vec3d soul = base.add(0, age * 3.0 * ks, 0);
drawProjectedCircle(ctx, client, soul, 0.38 * ks, col);
drawProjectedCircle(ctx, client, soul.add(0, 0.25, 0), 0.22 * ks, (alpha << 24) | 0xFFFFFF);
drawProjectedLine(ctx, client, base, soul, (alpha / 2 << 24) | rgbOnly);
}
case 7 -> { // Ледяной кристалл
Vec3d top = base.add(0, (ke.height + 0.7) * ks, 0);
for (int k = 0; k < 6; k++) {
double ang = k * (Math.PI / 3) + age;
Vec3d side = mid.add(Math.cos(ang) * 0.65 * ks, 0, Math.sin(ang) * 0.65 * ks);
drawProjectedLine(ctx, client, top, side, col);
drawProjectedLine(ctx, client, base, side, col);
}
}
case 8 -> { // Кровавый фонтан
for (int k = 0; k < 12; k++) {
double ang = k * (Math.PI * 2 / 12);
double r = age * 1.4 * ks;
double hArc = Math.sin(age * Math.PI) * 1.8 * ks;
drawProjectedLine(ctx, client, base, base.add(Math.cos(ang) * r, hArc, Math.sin(ang) * r), (alpha << 24) | 0xEF4444);
}
}
case 9 -> { // Солнечная вспышка
drawProjectedCircle(ctx, client, mid, (0.3 + age * 2.1) * ks, col);
drawProjectedCircle(ctx, client, mid, (0.15 + age * 1.3) * ks, (alpha << 24) | 0xFFFFFF);
}
case 10 -> { // Неоновый смерч
for (int k = 0; k < 10; k++) {
double hT = (k / 10.0) * 2.6 * ks;
double rT = (0.2 + (k / 10.0) * 0.9) * ks;
drawProjectedCircle(ctx, client, base.add(Math.sin(age * 14 + k) * 0.18, hT, Math.cos(age * 14 + k) * 0.18), rT, col);
}
}
case 11 -> { // Матричный распад
for (int k = -3; k <= 3; k++) {
drawProjectedLine(ctx, client, base.add(k * 0.22, 0, 0), base.add(k * 0.22, (1.0 - age) * 2.2 * ks, 0), (alpha << 24) | 0x10B981);
}
}
case 12 -> { // Фейерверк
Vec3d burst = base.add(0, 2.4 * ks, 0);
for (int k = 0; k < 16; k++) {
double ang = k * (Math.PI * 2 / 16);
drawProjectedLine(ctx, client, burst, burst.add(Math.cos(ang) * age * 1.6 * ks, Math.sin(k) * age * ks, Math.sin(ang) * age * 1.6 * ks), col);
}
}
case 13 -> { // Ударная волна
drawProjectedCircle(ctx, client, base.add(0, 0.05, 0), age * 2.6 * ks, col);
drawProjectedCircle(ctx, client, base.add(0, 0.14, 0), age * 2.0 * ks, col);
}
case 14 -> { // Звёздный дождь
for (int k = 0; k < 8; k++) {
double ox = Math.cos(k) * 0.9 * ks, oz = Math.sin(k) * 0.9 * ks;
double dropY = (1.0 - age) * 3.2 * ks + k * 0.25;
drawProjectedLine(ctx, client, base.add(ox, dropY + 0.7, oz), base.add(ox, dropY, oz), col);
}
}
case 15 -> { // Тёмный портал
drawProjectedCircle(ctx, client, base.add(0, 0.04, 0), 0.95 * ks * Math.sin(Math.min(1.0f, age * 1.5f) * Math.PI * 0.5), col);
drawProjectedLine(ctx, client, base, base.add(0, (1.0 - age) * 2.0 * ks, 0), (alpha << 24) | 0xA855F7);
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
float age = (now - tp.time) / 750.0f;
if (age >= 1.0f) { trIt.remove(); continue; }
if (prev != null) {
int alpha = (int) ((1.0f - age) * 220);
drawProjectedLine(ctx, client, new Vec3d(prev.x, prev.y, prev.z), new Vec3d(tp.x, tp.y, tp.z), (alpha << 24) | rgbOnly);
}
prev = tp;
}
// 4. Entity ESP (оптимизировано по дистанции)
if (cfg.entityEsp) {
double maxDistSq = cfg.entityRenderDist * cfg.entityRenderDist;
for (Entity e : client.world.getEntities()) {
if (e == client.player || !(e instanceof LivingEntity) || !e.isAlive()) continue;
if (e.squaredDistanceTo(client.player) > maxDistSq) continue;
Box b = e.getBoundingBox();
Vec3d[] pts = {
new Vec3d(b.minX, b.minY, b.minZ), new Vec3d(b.maxX, b.minY, b.minZ),
new Vec3d(b.maxX, b.minY, b.maxZ), new Vec3d(b.minX, b.minY, b.maxZ),
new Vec3d(b.minX, b.maxY, b.minZ), new Vec3d(b.maxX, b.maxY, b.minZ),
new Vec3d(b.maxX, b.maxY, b.maxZ), new Vec3d(b.minX, b.maxY, b.maxZ)
};
int espCol = (0xBB << 24) | rgbOnly;
for (int i = 0; i < 4; i++) {
drawProjectedLine(ctx, client, pts[i], pts[(i + 1) % 4], espCol);
drawProjectedLine(ctx, client, pts[i + 4], pts[(i + 1) % 4 + 4], espCol);
drawProjectedLine(ctx, client, pts[i], pts[i + 4], espCol);
}
}
}
// 5. Оптимизированная 3D-косметика (жёстко привязана к голове и спине игрока!)
if (cfg.cosmeticsEnabled && (cfg.cosmeticFirstPerson || !client.options.getPerspective().isFirstPerson())) {
PlayerEntity p = client.player;
Vec3d base = new Vec3d(p.getX(), p.getY(), p.getZ());
float bodyYaw = p.bodyYaw;
float headYaw = p.getHeadYaw();
double sc = cfg.cosmeticScale;
int cosCol = getCosmeticColor();
int cosRgb = cosCol & 0x00FFFFFF;
double t = now / 350.0;
// --- 15 ШЛЯП НА ГОЛОВЕ ИГРОКА (поворачиваются вместе с headYaw) ---
if (cfg.hatType > 0) {
double headBaseY = p.isSneaking() ? 1.54 : 1.84;
Vec3d headCenter = base.add(0, headBaseY, 0);
if (cfg.hatType == 1 || cfg.hatType == 6) { // China Hat / Wizard Cone
double height = (cfg.hatType == 6 ? 0.58 : 0.34) * sc;
double rad = (cfg.hatType == 6 ? 0.44 : 0.56) * sc;
Vec3d top = headCenter.add(0, height, 0);
int segs = 18;
Vec3d prevPt = null;
for (int i = 0; i <= segs; i++) {
double a = (Math.PI * 2 * i) / segs;
Vec3d rim = headCenter.add(Math.cos(a) * rad, 0, Math.sin(a) * rad);
if (prevPt != null) drawProjectedLine(ctx, client, prevPt, rim, cosCol);
if (i % 3 == 0) drawProjectedLine(ctx, client, rim, top, (0xAA << 24) | cosRgb);
prevPt = rim;
}
} else if (cfg.hatType == 2 || cfg.hatType == 9 || cfg.hatType == 13) { // Halo / Angel Ring / Solar Disc
double hy = 0.22 + Math.sin(t) * 0.025;
drawProjectedCircle(ctx, client, headCenter.add(0, hy, 0), 0.35 * sc, cosCol);
if (cfg.hatType == 13) drawProjectedCircle(ctx, client, headCenter.add(0, hy, 0), 0.48 * sc, (0x88 << 24) | cosRgb);
} else if (cfg.hatType == 3 || cfg.hatType == 12) { // Sun Crown / Star Tiara
int spikes = cfg.hatType == 3 ? 8 : 5;
for (int i = 0; i < spikes; i++) {
double a1 = (Math.PI * 2 * i) / spikes + Math.toRadians(-headYaw);
double a2 = (Math.PI * 2 * (i + 1)) / spikes + Math.toRadians(-headYaw);
double aMid = (a1 + a2) * 0.5;
Vec3d p1 = headCenter.add(Math.cos(a1) * 0.28 * sc, 0.04, Math.sin(a1) * 0.28 * sc);
Vec3d p2 = headCenter.add(Math.cos(a2) * 0.28 * sc, 0.04, Math.sin(a2) * 0.28 * sc);
Vec3d pm = headCenter.add(Math.cos(aMid) * 0.31 * sc, 0.24 * sc, Math.sin(aMid) * 0.31 * sc);
drawProjectedLine(ctx, client, p1, p2, cosCol);
drawProjectedLine(ctx, client, p1, pm, cosCol);
drawProjectedLine(ctx, client, p2, pm, cosCol);
}
} else if (cfg.hatType == 4 || cfg.hatType == 7 || cfg.hatType == 8 || cfg.hatType == 14) { // Рожки / Ушки кота / Шлем викинга
for (int side = -1; side <= 1; side += 2) {
Vec3d h1 = headCenter.add(rotatePlayerOffset(side * 0.20 * sc, 0, 0.02, headYaw));
Vec3d h2 = headCenter.add(rotatePlayerOffset(side * 0.34 * sc, 0.22 * sc, cfg.hatType == 7 ? 0.02 : 0.12, headYaw));
Vec3d h3 = headCenter.add(rotatePlayerOffset(side * (cfg.hatType == 7 ? 0.14 : 0.25) * sc, (cfg.hatType == 7 ? 0.04 : 0.40) * sc, cfg.hatType == 7 ? 0.02 : 0.18, headYaw));
drawProjectedLine(ctx, client, h1, h2, cosCol);
drawProjectedLine(ctx, client, h2, h3, cfg.hatType == 7 ? cosCol : 0xFFFFFFFF);
}
} else if (cfg.hatType == 5) { // Orbit Spheres
for (int k = 0; k < 3; k++) {
double ang = t * 1.4 + k * (Math.PI * 2 / 3);
Vec3d orb = headCenter.add(Math.cos(ang) * 0.48 * sc, 0.08, Math.sin(ang) * 0.48 * sc);
drawProjectedCircle(ctx, client, orb, 0.07 * sc, cosCol);
}
} else { // Kabuto / TopHat / Cyber Visor
drawProjectedCircle(ctx, client, headCenter.add(0, 0.04, 0), 0.34 * sc, cosCol);
drawProjectedCircle(ctx, client, headCenter.add(0, 0.24 * sc, 0), 0.24 * sc, cosCol);
}
}
// --- 15 ВИДОВ КРЫЛЬЕВ НА СПИНЕ ИГРОКА (жёстко привязаны к плечам и bodyYaw) ---
if (cfg.wingType > 0) {
double flap = Math.sin(now / 180.0) * 0.26;
double backY = p.isSneaking() ? 1.16 : 1.36;
for (int side = -1; side <= 1; side += 2) {
double span = (0.72 + (cfg.wingType % 5) * 0.08) * sc;
double tx = side * (span * Math.cos(flap));
double tz = -0.17 - Math.abs(span * Math.sin(flap)) * 0.55;
Vec3d rootTop = base.add(rotatePlayerOffset(side * 0.11, backY, -0.15, bodyYaw));
Vec3d rootBot = base.add(rotatePlayerOffset(side * 0.11, backY - 0.26, -0.15, bodyYaw));
Vec3d tipTop = base.add(rotatePlayerOffset(tx, backY + 0.44 * sc, tz, bodyYaw));
Vec3d tipBot = base.add(rotatePlayerOffset(tx * 0.85, backY - 0.34 * sc, tz - 0.04, bodyYaw));
if (cfg.wingType == 4 || cfg.wingType == 8) { // Butterfly / Fairy
drawProjectedCircle(ctx, client, base.add(rotatePlayerOffset(tx * 0.55, backY + 0.18, tz, bodyYaw)), 0.24 * sc, cosCol);
drawProjectedCircle(ctx, client, base.add(rotatePlayerOffset(tx * 0.45, backY - 0.14, tz, bodyYaw)), 0.17 * sc, 0xCCFFFFFF);
} else if (cfg.wingType == 3 || cfg.wingType == 9 || cfg.wingType == 14) { // Cyber / Mecha / Holo перья
for (int b = 0; b < 3; b++) {
Vec3d rB = base.add(rotatePlayerOffset(side * 0.12, backY + 0.20 - b * 0.19, -0.15, bodyYaw));
Vec3d tB = base.add(rotatePlayerOffset(tx * (1.0 - b * 0.14), backY + 0.34 - b * 0.19, tz, bodyYaw));
drawProjectedLine(ctx, client, rB, tB, cosCol);
}
} else { // Angel / Demon / Dragon / Phoenix / Valkyrie
drawProjectedLine(ctx, client, rootTop, tipTop, cosCol);
drawProjectedLine(ctx, client, tipTop, tipBot, cosCol);
drawProjectedLine(ctx, client, rootBot, tipBot, (0xBB << 24) | cosRgb);
if (cfg.wingType >= 6) {
Vec3d midWing = base.add(rotatePlayerOffset(tx * 0.55, backY + 0.12 * sc, tz * 0.7, bodyYaw));
drawProjectedLine(ctx, client, rootBot, midWing, 0xCCFFFFFF);
}
}
}
}
// --- 15 ПЛАЩЕЙ НА СПИНЕ ИГРОКА (крепятся ровно к плечам -0.155) ---
if (cfg.capeType > 0) {
double topY = p.isSneaking() ? 1.24 : 1.44;
double speed = Math.min(1.0, p.getVelocity().horizontalLength() * 3.5);
double sway = 0.12 + speed * 0.44 + Math.sin(now / 220.0) * 0.035;
double w = 0.25 * sc;
double botY = topY - 0.88 * sc;
Vec3d tl = base.add(rotatePlayerOffset(-w, topY, -0.155, bodyYaw));
Vec3d tr = base.add(rotatePlayerOffset(w, topY, -0.155, bodyYaw));
Vec3d bl = base.add(rotatePlayerOffset(-w, botY, -0.155 - sway, bodyYaw));
Vec3d br = base.add(rotatePlayerOffset(w, botY, -0.155 - sway, bodyYaw));
drawProjectedLine(ctx, client, tl, tr, cosCol);
drawProjectedLine(ctx, client, tl, bl, cosCol);
drawProjectedLine(ctx, client, tr, br, cosCol);
drawProjectedLine(ctx, client, bl, br, cosCol);
double midY = (topY + botY) * 0.5;
double midZ = -0.155 - sway * 0.5;
int logoGroup = cfg.capeType % 5;
if (logoGroup == 1) { // Ромб / Солнце
Vec3d cTop = base.add(rotatePlayerOffset(0, midY + 0.17 * sc, midZ, bodyYaw));
Vec3d cBot = base.add(rotatePlayerOffset(0, midY - 0.17 * sc, midZ, bodyYaw));
Vec3d cLeft = base.add(rotatePlayerOffset(-0.13 * sc, midY, midZ, bodyYaw));
Vec3d cRight = base.add(rotatePlayerOffset(0.13 * sc, midY, midZ, bodyYaw));
drawProjectedLine(ctx, client, cTop, cRight, cosCol);
drawProjectedLine(ctx, client, cRight, cBot, cosCol);
drawProjectedLine(ctx, client, cBot, cLeft, cosCol);
drawProjectedLine(ctx, client, cLeft, cTop, cosCol);
} else if (logoGroup == 2) { // Корона / Треугольник
Vec3d p1 = base.add(rotatePlayerOffset(-0.13 * sc, midY - 0.06 * sc, midZ, bodyYaw));
Vec3d p2 = base.add(rotatePlayerOffset(0.13 * sc, midY - 0.06 * sc, midZ, bodyYaw));
Vec3d p3 = base.add(rotatePlayerOffset(0, midY + 0.13 * sc, midZ, bodyYaw));
drawProjectedLine(ctx, client, p1, p2, cosCol);
drawProjectedLine(ctx, client, p1, p3, cosCol);
drawProjectedLine(ctx, client, p2, p3, cosCol);
} else if (logoGroup == 3) { // Крест
drawProjectedLine(ctx, client, base.add(rotatePlayerOffset(-0.13 * sc, midY + 0.13 * sc, midZ, bodyYaw)), base.add(rotatePlayerOffset(0.13 * sc, midY - 0.13 * sc, midZ, bodyYaw)), cosCol);
drawProjectedLine(ctx, client, base.add(rotatePlayerOffset(0.13 * sc, midY + 0.13 * sc, midZ, bodyYaw)), base.add(rotatePlayerOffset(-0.13 * sc, midY - 0.13 * sc, midZ, bodyYaw)), cosCol);
} else if (logoGroup == 4) { // Молния
Vec3d b1 = base.add(rotatePlayerOffset(0.05 * sc, midY + 0.17 * sc, midZ, bodyYaw));
Vec3d b2 = base.add(rotatePlayerOffset(-0.07 * sc, midY, midZ, bodyYaw));
Vec3d b3 = base.add(rotatePlayerOffset(0.07 * sc, midY, midZ, bodyYaw));
Vec3d b4 = base.add(rotatePlayerOffset(-0.05 * sc, midY - 0.17 * sc, midZ, bodyYaw));
drawProjectedLine(ctx, client, b1, b2, cosCol);
drawProjectedLine(ctx, client, b2, b3, cosCol);
drawProjectedLine(ctx, client, b3, b4, cosCol);
} else { // Полосы
drawProjectedLine(ctx, client, base.add(rotatePlayerOffset(-w, midY, midZ, bodyYaw)), base.add(rotatePlayerOffset(w, midY, midZ, bodyYaw)), (0xAA << 24) | cosRgb);
}
}
}
}
// ==================== ОТРИСОВКА СТИВА В ПРЕВЬЮ ====================
public static void drawStevePreview(DrawContext ctx, int cx, int topY) {
double sc = cfg.cosmeticScale;
boolean on = cfg.cosmeticsEnabled;
int cosCol = getCosmeticColor();
if (on && cfg.capeType > 0) {
int cw = (int) (24 * sc);
int ch = (int) (36 * sc);
drawRoundedBox(ctx, cx - cw / 2, topY + 18, cw, ch, 4, (cosCol & 0x00FFFFFF) | 0xAA000000);
drawSunEmblem(ctx, cx - 5, topY + 28, 10, 0xFFFFFFFF);
}
if (on && cfg.wingType > 0) {
int span = (int) ((24 + (cfg.wingType % 5) * 3) * sc);
int wingCol = (cosCol & 0x00FFFFFF) | 0x77000000;
drawRoundedBox(ctx, cx - span, topY + 15, span - 5, 16, 6, wingCol);
drawRoundedBox(ctx, cx + 5, topY + 15, span - 5, 16, 6, wingCol);
}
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
drawRoundedBox(ctx, cx - hw / 2, topY - 4, hw, 4, 2, cosCol);
drawRoundedBox(ctx, cx - hw / 3, topY - 7, (hw * 2) / 3, 4, 2, cosCol);
}
}
// ==================== 2D ВИЗУАЛЫ: KEYSTROKES, DYNAMIC ISLAND, TARGET HUD ====================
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
drawRoundedBox(ctx, x, y, size, size, Math.max(4, size / 2), (accent & 0x00FFFFFF) | 0x33000000);
int pad = Math.max(3, size / 4);
drawRoundedBox(ctx, x + pad, y + pad, size - pad * 2, size - pad * 2, Math.max(2, (size - pad * 2) / 2), accent);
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
private void renderKeystrokes(DrawContext ctx, MinecraftClient client) {
int accent = getAccentColor();
int bx = cfg.keysX, by = cfg.keysY, s = 23, g = 3;
drawKeyCap(ctx, client, bx + s + g, by, s, s, "W", "", client.options.forwardKey.isPressed(), accent);
drawKeyCap(ctx, client, bx, by + s + g, s, s, "A", "", client.options.leftKey.isPressed(), accent);
drawKeyCap(ctx, client, bx + s + g, by + s + g, s, s, "S", "", client.options.backKey.isPressed(), accent);
drawKeyCap(ctx, client, bx + (s + g) * 2, by + s + g, s, s, "D", "", client.options.rightKey.isPressed(), accent);
int row3Y = by + (s + g) * 2;
if (cfg.keystrokesShowCps) {
int halfW = (s * 3 + g) / 2;
String cpsStr = leftClicks.size() + " CPS";
drawKeyCap(ctx, client, bx, row3Y, halfW, 19, "LMB", cpsStr, client.options.attackKey.isPressed(), accent);
drawKeyCap(ctx, client, bx + halfW + g, row3Y, halfW, 19, "RMB", "", client.options.useKey.isPressed(), accent);
drawKeyCap(ctx, client, bx, row3Y + 22, s * 3 + g * 2, 16, "SPACE", "", client.options.jumpKey.isPressed(), accent);
} else {
drawKeyCap(ctx, client, bx, row3Y, s * 3 + g * 2, 17, "SPACE", "", client.options.jumpKey.isPressed(), accent);
}
}
private void drawKeyCap(DrawContext ctx, MinecraftClient client, int x, int y, int w, int h, String label, String sub, boolean pressed, int accent) {
drawRoundedBox(ctx, x - 1, y - 1, w + 2, h + 2, 7, pressed ? ((accent & 0x00FFFFFF) | 0x55000000) : 0x44000000);
drawRoundedBox(ctx, x, y, w, h, 6, pressed ? ((accent & 0x00FFFFFF) | 0x66000000) : 0xCE0D0E14);
if (pressed) ctx.fill(x + 5, y + h - 1, x + w - 5, y + h, accent);
if (sub.isEmpty()) {
drawStyledText(ctx, client, label, x + w / 2, y + (h - 7) / 2, pressed ? accent : 0xFFE2E8F0, true);
} else {
drawStyledText(ctx, client, label, x + w / 2, y + 3, pressed ? accent : 0xFFE2E8F0, true);
drawStyledText(ctx, client, "§7" + sub, x + w / 2, y + 11, 0xFF94A3B8, true);
}
}
private void renderDynamicIsland(DrawContext ctx, MinecraftClient client) {
int accent = getAccentColor();
int fps = client.getCurrentFps();
int ping = 0;
if (client.getNetworkHandler() != null && client.player != null && client.getNetworkHandler().getPlayerListEntry(client.player.getUuid()) != null) {
ping = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid()).getLatency();
}
boolean hasMusic = currentTrack != null && !currentTrack.isEmpty();
String baseLabel = hasMusic
? currentTrack
: (cfg.islandShowFps ? ("SunVisuals  §7•  §f" + fps + " FPS  §7•  §f" + ping + "ms") : "SunVisuals 5.0");
int maxTextArea = 185;
int fullTextW = client.textRenderer.getWidth(baseLabel);
int displayAreaW = hasMusic ? Math.min(maxTextArea, Math.max(120, fullTextW + 6)) : fullTextW;
float targetWidth = Math.max(150, displayAreaW + 46);
islandAnimWidth += (targetWidth - islandAnimWidth) * 0.15f;
int w = (int) islandAnimWidth, h = 24;
int x = (client.getWindow().getScaledWidth() - w) / 2, y = 8;
// Полное капсульное скругление Dynamic Island (радиус 12 при высоте 24)
drawRoundedBox(ctx, x - 1, y - 1, w + 2, h + 2, 13, (accent & 0x00FFFFFF) | 0x55000000);
drawRoundedBox(ctx, x, y, w, h, 12, 0xE60C0D13);
drawSunEmblem(ctx, x + 5, y + 3, 18, accent);
int textStartX = x + 27, textClipW = w - 46;
if (hasMusic) {
ctx.enableScissor(textStartX, y, textStartX + textClipW, y + h);
if (fullTextW > textClipW) {
String scrollStr = baseLabel + "     •     " + baseLabel;
int loopW = client.textRenderer.getWidth(baseLabel + "     •     ");
int offset = (int) ((System.currentTimeMillis() / 30L) % Math.max(1, loopW));
drawStyledText(ctx, client, scrollStr, textStartX - offset, y + 8, accent, false);
} else {
drawStyledText(ctx, client, baseLabel, textStartX, y + 8, accent, false);
}
ctx.disableScissor();
int eqX = x + w - 15;
for (int b = 0; b < 3; b++) {
int barH = 3 + (int) ((Math.sin(System.currentTimeMillis() / 130.0 + b * 1.7) + 1.0) * 4.5);
ctx.fill(eqX + b * 3, y + 17 - barH, eqX + b * 3 + 2, y + 17, accent);
}
} else {
drawStyledText(ctx, client, baseLabel, textStartX, y + 8, 0xFFFFFFFF, false);
}
}
private void renderTargetHud(DrawContext ctx, MinecraftClient client, LivingEntity target) {
int accent = getAccentColor();
int width = 156, height = 46;
drawRoundedBox(ctx, cfg.hudX - 1, cfg.hudY - 1, width + 2, height + 2, 12, (accent & 0x00FFFFFF) | 0x66000000);
drawRoundedBox(ctx, cfg.hudX, cfg.hudY, width, height, 11, 0xE2101118);
drawRoundedBox(ctx, cfg.hudX + 6, cfg.hudY + 6, 34, 34, 9, 0xFF1D1E2C);
String name = target.getName().getString();
String initial = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
drawStyledText(ctx, client, initial, cfg.hudX + 23, cfg.hudY + 19, accent, true);
String trimmedName = client.textRenderer.trimToWidth(name, 76);
drawStyledText(ctx, client, trimmedName, cfg.hudX + 46, cfg.hudY + 8, 0xFFFFFFFF, false);
if (cfg.targetHudShowDistance && client.player != null) {
String dist = String.format("%.1fm", client.player.distanceTo(target));
drawStyledText(ctx, client, "§7" + dist, cfg.hudX + width - 26, cfg.hudY + 8, 0xFF94A3B8, false);
}
float hp = Math.max(0, target.getHealth());
float maxHp = Math.max(1, target.getMaxHealth());
float ratio = Math.min(1.0f, hp / maxHp);
int barX = cfg.hudX + 46, barY = cfg.hudY + 23, barWidth = 102, barHeight = 13;
drawRoundedBox(ctx, barX, barY, barWidth, barHeight, 6, 0xFF232433);
int fillW = Math.max(6, (int) (barWidth * ratio));
if (hp > 0) drawRoundedBox(ctx, barX, barY, fillW, barHeight, 6, accent);
String hpText = String.format("%.1f HP", hp);
drawStyledText(ctx, client, hpText, barX + barWidth / 2, barY + 3, 0xFFFFFFFF, true);
}
// ==================== ОЧИСТКА НАЗВАНИЯ ТРЕКА БЕЗ ЗНАКОВ ВОПРОСА ====================
private static String fetchCleanMediaTitle() {
String os = System.getProperty("os.name", "").toLowerCase();
if (!os.contains("win")) return "";
try {
ProcessBuilder pb = new ProcessBuilder("cmd.exe", "/c", "chcp 65001 > nul && tasklist /V /FO CSV /NH");
pb.redirectErrorStream(true);
Process p = pb.start();
try (BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
String line;
String fallback = "";
while ((line = reader.readLine()) != null) {
String lower = line.toLowerCase();
boolean isMediaApp = lower.contains("spotify") || lower.contains("yandex") || lower.contains("aimp")
|| lower.contains("foobar") || lower.contains("vlc") || lower.contains("music");
boolean isBrowser = lower.contains("chrome") || lower.contains("msedge") || lower.contains("opera")
|| lower.contains("firefox") || lower.contains("brave");
if (!isMediaApp && !isBrowser) continue;
String[] parts = line.split("","");
if (parts.length > 0) {
String rawTitle = parts[parts.length - 1];
StringBuilder clean = new StringBuilder();
for (int i = 0; i < rawTitle.length(); i++) {
char c = rawTitle.charAt(i);
if (c != '"' && c != '\uFFFD') clean.append(c);
}
String title = clean.toString().trim()
.replace(" - YouTube", "")
.replace(" - Google Chrome", "")
.replace(" - Яндекс Браузер", "")
.replace(" — Яндекс Музыка", "")
.replace(" - Microsoft Edge", "");
if (!title.isEmpty()
&& !title.equalsIgnoreCase("N/A")
&& !title.equalsIgnoreCase("Spotify")
&& !title.equalsIgnoreCase("Spotify Free")
&& !title.equalsIgnoreCase("Яндекс Музыка")
&& !title.equalsIgnoreCase("Новая вкладка")
&& !title.contains("???")) {
if (isMediaApp) return title;
if (fallback.isEmpty()) fallback = title;
}
}
}
p.waitFor();
return fallback;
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
// ==================== КАСТОМНОЕ ГЛАВНОЕ МЕНЮ + ПРИВЕТСТВИЕ ЮЗЕРА И ЛОГО ====================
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
// Приветствие «Здравствуйте, юзер!» с логотипом сверху при загрузке (первые 7 сек)
long elapsed = System.currentTimeMillis() - bootTime;
if (elapsed < 7000) {
String userName = (this.client != null && this.client.getSession() != null) ? this.client.getSession().getUsername() : "Юзер";
String greet = "Здравствуйте, §l" + userName + "§r!";
int gw = this.textRenderer.getWidth(greet) + 38;
int gx = (w - gw) / 2;
int gy = 14;
drawRoundedBox(ctx, gx - 1, gy - 1, gw + 2, 26, 13, (accent & 0x00FFFFFF) | 0x66000000);
drawRoundedBox(ctx, gx, gy, gw, 24, 12, 0xEA101119);
drawSunEmblem(ctx, gx + 5, gy + 3, 18, accent);
drawStyledText(ctx, this.client, greet, gx + 28, gy + 8, 0xFFFFFFFF, false);
}
int centerX = w / 2;
int topY = h / 2 - 95;
drawSunEmblem(ctx, centerX - 22, topY - 46, 44, accent);
drawStyledText(ctx, this.client, "§lSUN VISUALS", centerX, topY + 8, 0xFFFFFFFF, true);
drawStyledText(ctx, this.client, "§7v5.0 • 1.21.11 Fabric", centerX, topY + 20, accent, true);
int btnW = 190, btnH = 25;
int btnX = centerX - btnW / 2, btnY = topY + 42;
drawMenuButton(ctx, btnX, btnY, btnW, btnH, "Одиночная игра", mouseX, mouseY, accent);
drawMenuButton(ctx, btnX, btnY + 31, btnW, btnH, "Сетевая игра", mouseX, mouseY, accent);
drawMenuButton(ctx, btnX, btnY + 62, btnW, btnH, "Настройки", mouseX, mouseY, accent);
drawMenuButton(ctx, btnX, btnY + 93, btnW, btnH, "Выйти из игры", mouseX, mouseY, accent);
drawMenuButton(ctx, 12, h - 34, 178, 24, "Фон: " + BG_NAMES[cfg.bgIndex], mouseX, mouseY, accent);
drawMenuButton(ctx, w - 190, h - 34, 178, 24, "Цвет: " + (cfg.themeMode == 2 ? "Rainbow" : (cfg.themeMode == 1 ? "Custom" : PRESET_NAMES[cfg.presetIndex])), mouseX, mouseY, accent);
}
private void drawMenuButton(DrawContext ctx, int x, int y, int w, int h, String text, int mx, int my, int accent) {
boolean hovered = mx >= x && mx <= x + w && my >= y && my <= y + h;
drawRoundedBox(ctx, x, y, w, h, 11, hovered ? 0xEC1C1D2A : 0xC40E0F15);
if (hovered) ctx.fill(x + 12, y + h - 1, x + w - 12, y + h, accent);
drawStyledText(ctx, this.client, text, x + w / 2, y + (h - 8) / 2, hovered ? accent : 0xFFE2E8F0, true);
}
private void renderAnimatedBackground(DrawContext ctx, int w, int h, int accent) {
ctx.fill(0, 0, w, h, 0xFF08080D);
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
if (inBox(mx, my, 12, h - 34, 178, 24)) { cfg.bgIndex = (cfg.bgIndex + 1) % BG_NAMES.length; saveConfig(); return true; }
if (inBox(mx, my, w - 190, h - 34, 178, 24)) {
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
// ==================== ПОЛНОСТЬЮ СКРУГЛЁННОЕ CLICKGUI 5.0 + НАСТРОЙКИ НА ПКМ ====================
public static class ClickGuiScreen extends Screen {
private int activeTab = 0;
private static final String[] TABS = {"Визуалы HUD", "Мир и Бой", "Косметика", "Звуки", "Misc & Опт.", "Темы и UI"};
private static final String[] TAB_GROUPS = {"ОСНОВНЫЕ", "ОСНОВНЫЕ", "ПЕРСОНАЖ", "ПЕРСОНАЖ", "ОСТАЛЬНЫЕ", "СИСТЕМА"};
private String searchQuery = "";
private boolean typingSearch = false;
private boolean editingAutoGg = false;
// Открытые подменю настроек по ПКМ
private String expandedModule = "";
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
int w = 450;
int h = 320;
int x = (this.width - w) / 2;
int y = (this.height - h) / 2;
int bgMain = (cfg.menuAlpha << 24) | 0x0E0F15;
// Полное скругление всего окна (радиус 18) как на референсе
drawRoundedBox(ctx, x - 2, y - 2, w + 4, h + 4, 20, (accent & 0x00FFFFFF) | 0x44000000);
drawRoundedBox(ctx, x, y, w, h, 18, bgMain);
int sideW = 122;
drawRoundedBox(ctx, x + 6, y + 6, sideW, h - 12, 14, 0xFF14151D);
drawSunEmblem(ctx, x + 14, y + 14, 18, accent);
drawStyledText(ctx, this.client, "§lSunVisuals", x + 37, y + 18, 0xFFFFFFFF, false);
int searchY = y + 40;
drawRoundedBox(ctx, x + 12, searchY, sideW - 12, 20, 8, typingSearch ? 0xFF232533 : 0xFF1B1C26);
String sText = searchQuery.isEmpty() ? (typingSearch ? "§f|" : "§7Поиск...") : "§f" + searchQuery + (typingSearch ? "|" : "");
drawStyledText(ctx, this.client, sText, x + 18, searchY + 6, 0xFFCBD5E1, false);
int curY = y + 68;
String lastGroup = "";
for (int i = 0; i < TABS.length; i++) {
if (!TAB_GROUPS[i].equals(lastGroup)) {
lastGroup = TAB_GROUPS[i];
drawStyledText(ctx, this.client, "§8" + lastGroup, x + 15, curY, 0xFF64748B, false);
curY += 11;
}
boolean selected = (activeTab == i && searchQuery.isEmpty());
boolean hovered = inBox(mouseX, mouseY, x + 11, curY, sideW - 10, 21);
if (selected || hovered) {
drawRoundedBox(ctx, x + 11, curY, sideW - 10, 21, 8, selected ? 0xFF222432 : 0xFF191B24);
}
if (selected) ctx.fill(x + 11, curY + 5, x + 13, curY + 16, accent);
drawStyledText(ctx, this.client, TABS[i], x + 19, curY + 7, selected ? accent : 0xFFCBD5E1, false);
curY += 24;
}
// Профиль снизу БЕЗ UID
int profY = y + h - 38;
drawRoundedBox(ctx, x + 11, profY, sideW - 10, 26, 9, 0xFF191A24);
drawSunEmblem(ctx, x + 15, profY + 4, 18, accent);
String pName = (this.client != null && this.client.player != null) ? this.client.player.getName().getString() : "Player";
String trimName = this.textRenderer.trimToWidth(pName, 66);
drawStyledText(ctx, this.client, "§f" + trimName, x + 37, profY + 5, 0xFFFFFFFF, false);
drawStyledText(ctx, this.client, "§aOnline", x + 37, profY + 15, 0xFF10B981, false);
int contentX = x + sideW + 16;
int contentY = y + 14;
int contentW = w - sideW - 26;
String crumb = searchQuery.isEmpty() ? ("Главная  §8>  §f" + TABS[activeTab] + " §8(ПКМ - доп. настройки)") : ("Поиск  §8>  §f" + searchQuery);
drawStyledText(ctx, this.client, crumb, contentX, contentY + 2, 0xFFCBD5E1, false);
int pillW = 54;
int pillX = contentX + contentW - pillW;
drawRoundedBox(ctx, pillX, contentY - 2, pillW, 16, 8, 0xFF1D1E29);
drawRoundedBox(ctx, pillX + 3, contentY + 1, 10, 10, 5, 0xFFFFAA00);
drawRoundedBox(ctx, pillX + 16, contentY + 1, 10, 10, 5, 0xFFA855F7);
drawRoundedBox(ctx, pillX + 29, contentY + 1, 10, 10, 5, 0xFF06B6D4);
drawRoundedBox(ctx, pillX + 41, contentY + 1, 10, 10, 5, Color.HSBtoRGB((System.currentTimeMillis() % 3000L) / 3000f, 0.8f, 1f) | 0xFF000000);
ctx.fill(contentX, contentY + 18, contentX + contentW, contentY + 19, 0xFF1E202B);
int cardY = contentY + 26;
int cardH = h - 48;
drawRoundedBox(ctx, contentX, cardY, contentW, cardH, 13, 0xFF13141C);
int innerX = contentX + 10;
int innerW = contentW - 20;
int rowY = cardY + 10;
if (!searchQuery.isEmpty()) {
drawStyledText(ctx, this.client, "§7Результаты поиска:", innerX, rowY, 0xFF94A3B8, false);
rowY += 16;
String q = searchQuery.toLowerCase();
if ("target hud".contains(q)) { drawToggleRow(ctx, innerX, rowY, innerW, "Target HUD", cfg.targetHud, mouseX, mouseY, accent); rowY += 26; }
if ("dynamic island".contains(q)) { drawToggleRow(ctx, innerX, rowY, innerW, "Dynamic Island", cfg.dynamicIsland, mouseX, mouseY, accent); rowY += 26; }
if ("keystrokes".contains(q)) { drawToggleRow(ctx, innerX, rowY, innerW, "Keystrokes", cfg.keystrokes, mouseX, mouseY, accent); rowY += 26; }
if ("kill effect".contains(q)) { drawCycleRow(ctx, innerX, rowY, innerW, "Kill Effect (15 шт)", KILL_EFFECT_NAMES[cfg.killEffectType], mouseX, mouseY, accent); rowY += 26; }
if ("autogg".contains(q)) { drawToggleRow(ctx, innerX, rowY, innerW, "AutoGG", cfg.autoGgEnabled, mouseX, mouseY, accent); rowY += 26; }
} else {
switch (activeTab) {
case 0 -> { // Визуалы HUD (ПКМ на любом пункте открывает поднастройки!)
drawToggleRow(ctx, innerX, rowY, innerW, "Target HUD §8[ПКМ]", cfg.targetHud, mouseX, mouseY, accent);
rowY += 26;
if ("targethud".equals(expandedModule)) {
drawToggleRow(ctx, innerX + 10, rowY, innerW - 10, "↳ Показывать дистанцию", cfg.targetHudShowDistance, mouseX, mouseY, accent);
rowY += 25;
}
drawToggleRow(ctx, innerX, rowY, innerW, "Dynamic Island §8[ПКМ]", cfg.dynamicIsland, mouseX, mouseY, accent);
rowY += 26;
if ("island".equals(expandedModule)) {
drawToggleRow(ctx, innerX + 10, rowY, innerW - 10, "↳ Показывать FPS и Ping", cfg.islandShowFps, mouseX, mouseY, accent);
rowY += 25;
}
drawToggleRow(ctx, innerX, rowY, innerW, "Keystrokes §8[ПКМ]", cfg.keystrokes, mouseX, mouseY, accent);
rowY += 26;
if ("keystrokes".equals(expandedModule)) {
drawToggleRow(ctx, innerX + 10, rowY, innerW - 10, "↳ Счётчик CPS (LMB/RMB)", cfg.keystrokesShowCps, mouseX, mouseY, accent);
rowY += 25;
}
drawToggleRow(ctx, innerX, rowY, innerW, "Кастомный прицел §8[ПКМ]", cfg.customCrosshair, mouseX, mouseY, accent);
rowY += 26;
if ("crosshair".equals(expandedModule)) {
drawSliderRow(ctx, innerX + 10, rowY, innerW - 10, "↳ Размер прицела", cfg.crosshairSize + " px", (cfg.crosshairSize - 2) / 10.0f, accent);
rowY += 26;
drawSliderRow(ctx, innerX + 10, rowY, innerW - 10, "↳ Зазор прицела", cfg.crosshairGap + " px", cfg.crosshairGap / 8.0f, accent);
rowY += 26;
}
drawToggleRow(ctx, innerX, rowY, innerW, "Водяной знак (Watermark)", cfg.watermark, mouseX, mouseY, accent);
}
case 1 -> { // Мир и Бой
drawCycleRow(ctx, innerX, rowY, innerW, "Kill Effect (15 видов) §8[ПКМ]", KILL_EFFECT_NAMES[cfg.killEffectType], mouseX, mouseY, accent);
rowY += 26;
if ("killeffect".equals(expandedModule)) {
drawSliderRow(ctx, innerX + 10, rowY, innerW - 10, "↳ Масштаб эффекта", String.format("%.1fx", cfg.killEffectScale), (cfg.killEffectScale - 0.5f) / 1.5f, accent);
rowY += 26;
}
drawToggleRow(ctx, innerX, rowY, innerW, "Jump Circles §8[ПКМ]", cfg.jumpCircles, mouseX, mouseY, accent);
rowY += 26;
if ("jump".equals(expandedModule)) {
drawSliderRow(ctx, innerX + 10, rowY, innerW - 10, "↳ Радиус колец", String.format("%.1fм", cfg.jumpCircleRadius), (cfg.jumpCircleRadius - 0.6f) / 1.8f, accent);
rowY += 26;
}
drawToggleRow(ctx, innerX, rowY, innerW, "Neon Trails §8[ПКМ]", cfg.playerTrails, mouseX, mouseY, accent);
rowY += 26;
if ("trails".equals(expandedModule)) {
drawSliderRow(ctx, innerX + 10, rowY, innerW - 10, "↳ Длина шлейфа", String.valueOf(cfg.trailLength), (cfg.trailLength - 8) / 42.0f, accent);
rowY += 26;
}
drawToggleRow(ctx, innerX, rowY, innerW, "Entity ESP §8[ПКМ]", cfg.entityEsp, mouseX, mouseY, accent);
rowY += 26;
if ("esp".equals(expandedModule)) {
drawSliderRow(ctx, innerX + 10, rowY, innerW - 10, "↳ Дистанция ESP", cfg.entityRenderDist + "м", (cfg.entityRenderDist - 16) / 64.0f, accent);
rowY += 26;
}
drawToggleRow(ctx, innerX, rowY, innerW, "Hit Particles §8[ПКМ]", cfg.hitParticles, mouseX, mouseY, accent);
rowY += 26;
if ("particles".equals(expandedModule)) {
drawSliderRow(ctx, innerX + 10, rowY, innerW - 10, "↳ Кол-во частиц", String.valueOf(cfg.particleCount), (cfg.particleCount - 4) / 28.0f, accent);
rowY += 26;
}
drawToggleRow(ctx, innerX, rowY, innerW, "Fullbright (Максимальный свет)", cfg.fullbright, mouseX, mouseY, accent);
}
case 2 -> { // Косметика (15 видов + Цвет косметики + Стив)
drawToggleRow(ctx, innerX, rowY, innerW, "Косметика (Вкл / Выкл) §8[ПКМ]", cfg.cosmeticsEnabled, mouseX, mouseY, accent);
rowY += 25;
if ("cosmetics".equals(expandedModule)) {
drawToggleRow(ctx, innerX + 10, rowY, innerW - 10, "↳ Показывать от 1-го лица", cfg.cosmeticFirstPerson, mouseX, mouseY, accent);
rowY += 24;
}
drawCycleRow(ctx, innerX, rowY, innerW, "Шляпы (15 видов)", HAT_NAMES[cfg.hatType], mouseX, mouseY, getCosmeticColor());
drawCycleRow(ctx, innerX, rowY + 24, innerW, "Крылья (15 видов)", WING_NAMES[cfg.wingType], mouseX, mouseY, getCosmeticColor());
drawCycleRow(ctx, innerX, rowY + 48, innerW, "Плащи (15 видов)", CAPE_NAMES[cfg.capeType], mouseX, mouseY, getCosmeticColor());
drawCycleRow(ctx, innerX, rowY + 72, innerW, "Цвет косметики", COSMETIC_COLORS[cfg.cosmeticColorMode], mouseX, mouseY, getCosmeticColor());
int nextY = rowY + 96;
if (cfg.cosmeticColorMode == 7) {
drawSliderRow(ctx, innerX, nextY, innerW, "Оттенок косметики (Hue)", (int) (cfg.cosmeticHue * 360) + "°", cfg.cosmeticHue, getCosmeticColor());
nextY += 26;
} else {
drawSliderRow(ctx, innerX, nextY, innerW, "Масштаб косметики", String.format("%.1fx", cfg.cosmeticScale), (cfg.cosmeticScale - 0.6f) / 0.8f, getCosmeticColor());
nextY += 26;
}
drawRoundedBox(ctx, innerX, nextY, innerW, 76, 10, 0xFF0F1017);
drawStyledText(ctx, this.client, "§7Стив (Превью):", innerX + 8, nextY + 7, 0xFF94A3B8, false);
drawStyledText(ctx, this.client, cfg.cosmeticsEnabled ? "§aАктивно" : "§cВыключено", innerX + 8, nextY + 19, getCosmeticColor(), false);
drawStyledText(ctx, this.client, "§8Жми F5 в игре", innerX + 8, nextY + 60, 0xFF64748B, false);
drawStevePreview(ctx, innerX + innerW / 2 + 28, nextY + 10);
}
case 3 -> { // Звуки (Custom WAV + громкость по ПКМ)
drawCycleRow(ctx, innerX, rowY, innerW, "Звук попадания §8[ПКМ]", HIT_SOUNDS[cfg.hitSoundType], mouseX, mouseY, accent);
rowY += 26;
if ("hitsound".equals(expandedModule)) {
drawSliderRow(ctx, innerX + 10, rowY, innerW - 10, "↳ Громкость удара", (int) (cfg.hitSoundVolume * 100) + "%", cfg.hitSoundVolume, accent);
rowY += 26;
}
drawCycleRow(ctx, innerX, rowY, innerW, "Звук убийства §8[ПКМ]", KILL_SOUNDS[cfg.killSoundType], mouseX, mouseY, accent);
rowY += 26;
if ("killsound".equals(expandedModule)) {
drawSliderRow(ctx, innerX + 10, rowY, innerW - 10, "↳ Громкость килла", (int) (cfg.killSoundVolume * 100) + "%", cfg.killSoundVolume, accent);
rowY += 26;
}
drawCycleRow(ctx, innerX, rowY, innerW, "Проверить звук удара", "§e[Тест]", mouseX, mouseY, accent);
drawCycleRow(ctx, innerX, rowY + 26, innerW, "Проверить звук килла", "§e[Тест]", mouseX, mouseY, accent);
drawCycleRow(ctx, innerX, rowY + 52, innerW, "Папка для hit.wav / kill.wav", "§b[Открыть папку]", mouseX, mouseY, accent);
drawStyledText(ctx, this.client, "§7Кинь hit.wav и kill.wav (PCM WAV) в папку", innerX + 2, rowY + 84, 0xFF64748B, false);
drawStyledText(ctx, this.client, "§7и выбери режим 'Custom WAV' сверху.", innerX + 2, rowY + 95, 0xFF64748B, false);
}
case 4 -> { // Misc & Оптимизация
drawCycleRow(ctx, innerX, rowY, innerW, "AI-Питомец (Маскот)", AI_PET_NAMES[cfg.aiPetType], mouseX, mouseY, accent);
drawToggleRow(ctx, innerX, rowY + 26, innerW, "AutoGG (ЛКМ Вкл, ПКМ Текст)", cfg.autoGgEnabled, mouseX, mouseY, accent);
int ggBoxY = rowY + 53;
drawRoundedBox(ctx, innerX, ggBoxY, innerW, 24, 8, editingAutoGg ? 0xFF232533 : 0xFF191B26);
String ggDisplay = "§7Текст AutoGG: §f" + cfg.autoGgText + (editingAutoGg ? "§a|" : " §8(ПКМ сверху)");
drawStyledText(ctx, this.client, ggDisplay, innerX + 8, ggBoxY + 8, 0xFFE2E8F0, false);
drawToggleRow(ctx, innerX, rowY + 84, innerW, "Оптимизация частиц (FPS Boost)", cfg.optimizeParticles, mouseX, mouseY, accent);
drawCycleRow(ctx, innerX, rowY + 110, innerW, "Очистить память JVM", "§b[GC Clean]", mouseX, mouseY, accent);
drawCycleRow(ctx, innerX, rowY + 136, innerW, "Сохранить конфиг в JSON", "§a[Save]", mouseX, mouseY, accent);
}
case 5 -> { // Темы и UI
String modeLabel = cfg.themeMode == 2 ? "Rainbow RGB" : (cfg.themeMode == 1 ? "Свой цвет (Hue)" : PRESET_NAMES[cfg.presetIndex]);
drawCycleRow(ctx, innerX, rowY, innerW, "Режим цвета", modeLabel, mouseX, mouseY, accent);
drawSliderRow(ctx, innerX, rowY + 26, innerW, "Свой оттенок цвета (Hue)", (int) (cfg.customHue * 360) + "°", cfg.customHue, accent);
drawSliderRow(ctx, innerX, rowY + 56, innerW, "Прозрачность меню", (int) ((cfg.menuAlpha / 255f) * 100) + "%", (cfg.menuAlpha - 150) / 105.0f, accent);
drawCycleRow(ctx, innerX, rowY + 86, innerW, "Фон главного меню", BG_NAMES[cfg.bgIndex], mouseX, mouseY, accent);
drawToggleRow(ctx, innerX, rowY + 112, innerW, "Кастомный сглаженный шрифт", cfg.sleekFont, mouseX, mouseY, accent);
drawToggleRow(ctx, innerX, rowY + 138, innerW, "Кастомное главное меню", cfg.customMenu, mouseX, mouseY, accent);
}
}
}
super.render(ctx, mouseX, mouseY, delta);
}
private void drawToggleRow(DrawContext ctx, int x, int y, int w, String label, boolean state, int mx, int my, int accent) {
boolean hovered = inBox(mx, my, x, y, w, 22);
if (hovered) drawRoundedBox(ctx, x - 4, y - 1, w + 8, 24, 7, 0xFF1C1E29);
drawStyledText(ctx, this.client, label, x + 2, y + 7, 0xFFE2E8F0, false);
int boxSize = 13;
int bx = x + w - boxSize - 2;
int by = y + 4;
drawRoundedBox(ctx, bx, by, boxSize, boxSize, 4, state ? accent : 0xFF262837);
if (state) drawStyledText(ctx, this.client, "§0✓", bx + 6, by + 2, 0xFF000000, true);
}
private void drawCycleRow(DrawContext ctx, int x, int y, int w, String label, String val, int mx, int my, int accent) {
boolean hovered = inBox(mx, my, x, y, w, 22);
if (hovered) drawRoundedBox(ctx, x - 4, y - 1, w + 8, 24, 7, 0xFF1C1E29);
drawStyledText(ctx, this.client, label, x + 2, y + 7, 0xFFE2E8F0, false);
int vw = this.textRenderer.getWidth(val);
drawStyledText(ctx, this.client, val, x + w - vw - 2, y + 7, accent, false);
}
private void drawSliderRow(DrawContext ctx, int x, int y, int w, String label, String valText, float ratio, int accent) {
ratio = MathHelper.clamp(ratio, 0.0f, 1.0f);
drawStyledText(ctx, this.client, label, x + 2, y + 3, 0xFFE2E8F0, false);
int vw = this.textRenderer.getWidth(valText);
drawStyledText(ctx, this.client, valText, x + w - vw - 2, y + 3, 0xFFCBD5E1, false);
int barY = y + 17;
int barW = w - 4;
drawRoundedBox(ctx, x + 2, barY, barW, 4, 2, 0xFF262837);
int fillW = Math.max(4, (int) (barW * ratio));
drawRoundedBox(ctx, x + 2, barY, fillW, 4, 2, accent);
drawRoundedBox(ctx, x + 2 + fillW - 4, barY - 2, 8, 8, 4, 0xFFFFFFFF);
}
@Override
public boolean mouseClicked(Click click, boolean doubled) {
double mx = click.x(), my = click.y();
int btn = click.button();
int w = 450, h = 320;
int x = (this.width - w) / 2, y = (this.height - h) / 2;
int sideW = 122;
int contentX = x + sideW + 16;
int contentY = y + 14;
int contentW = w - sideW - 26;
int innerX = contentX + 10;
int innerW = contentW - 20;
int rowY = contentY + 26 + 10;
// Обработка ПКМ (button == 1): раскрытие настроек для ЛЮБОЙ функции!
if (btn == 1 && searchQuery.isEmpty()) {
if (activeTab == 0) {
if (inBox(mx, my, innerX, rowY, innerW, 22)) { expandedModule = expandedModule.equals("targethud") ? "" : "targethud"; return true; }
int y2 = rowY + 26 + ("targethud".equals(expandedModule) ? 25 : 0);
if (inBox(mx, my, innerX, y2, innerW, 22)) { expandedModule = expandedModule.equals("island") ? "" : "island"; return true; }
int y3 = y2 + 26 + ("island".equals(expandedModule) ? 25 : 0);
if (inBox(mx, my, innerX, y3, innerW, 22)) { expandedModule = expandedModule.equals("keystrokes") ? "" : "keystrokes"; return true; }
int y4 = y3 + 26 + ("keystrokes".equals(expandedModule) ? 25 : 0);
if (inBox(mx, my, innerX, y4, innerW, 22)) { expandedModule = expandedModule.equals("crosshair") ? "" : "crosshair"; return true; }
} else if (activeTab == 1) {
if (inBox(mx, my, innerX, rowY, innerW, 22)) { expandedModule = expandedModule.equals("killeffect") ? "" : "killeffect"; return true; }
int y2 = rowY + 26 + ("killeffect".equals(expandedModule) ? 26 : 0);
if (inBox(mx, my, innerX, y2, innerW, 22)) { expandedModule = expandedModule.equals("jump") ? "" : "jump"; return true; }
int y3 = y2 + 26 + ("jump".equals(expandedModule) ? 26 : 0);
if (inBox(mx, my, innerX, y3, innerW, 22)) { expandedModule = expandedModule.equals("trails") ? "" : "trails"; return true; }
int y4 = y3 + 26 + ("trails".equals(expandedModule) ? 26 : 0);
if (inBox(mx, my, innerX, y4, innerW, 22)) { expandedModule = expandedModule.equals("esp") ? "" : "esp"; return true; }
int y5 = y4 + 26 + ("esp".equals(expandedModule) ? 26 : 0);
if (inBox(mx, my, innerX, y5, innerW, 22)) { expandedModule = expandedModule.equals("particles") ? "" : "particles"; return true; }
} else if (activeTab == 2) {
if (inBox(mx, my, innerX, rowY, innerW, 22)) { expandedModule = expandedModule.equals("cosmetics") ? "" : "cosmetics"; return true; }
} else if (activeTab == 3) {
if (inBox(mx, my, innerX, rowY, innerW, 22)) { expandedModule = expandedModule.equals("hitsound") ? "" : "hitsound"; return true; }
int y2 = rowY + 26 + ("hitsound".equals(expandedModule) ? 26 : 0);
if (inBox(mx, my, innerX, y2, innerW, 22)) { expandedModule = expandedModule.equals("killsound") ? "" : "killsound"; return true; }
} else if (activeTab == 4) {
if (inBox(mx, my, innerX, rowY + 26, innerW, 24) || inBox(mx, my, innerX, rowY + 53, innerW, 24)) {
editingAutoGg = true;
typingSearch = false;
return true;
}
}
}
if (btn == 0) {
editingAutoGg = false;
if (cfg.targetHud && inBox(mx, my, cfg.hudX, cfg.hudY, 156, 46)) {
draggingHud = true; dragOffsetX = (int) mx - cfg.hudX; dragOffsetY = (int) my - cfg.hudY; return true;
}
if (cfg.keystrokes && inBox(mx, my, cfg.keysX, cfg.keysY, 75, 90)) {
draggingKeys = true; dragOffsetX = (int) mx - cfg.keysX; dragOffsetY = (int) my - cfg.keysY; return true;
}
if (inBox(mx, my, x + 12, y + 40, sideW - 12, 20)) {
typingSearch = true; return true;
} else {
typingSearch = false;
}
int curY = y + 68;
String lastGroup = "";
for (int i = 0; i < TABS.length; i++) {
if (!TAB_GROUPS[i].equals(lastGroup)) { lastGroup = TAB_GROUPS[i]; curY += 11; }
if (inBox(mx, my, x + 11, curY, sideW - 10, 21)) {
activeTab = i; searchQuery = ""; expandedModule = ""; return true;
}
curY += 24;
}
int pillX = contentX + contentW - 54;
if (inBox(mx, my, pillX, contentY - 2, 54, 16)) {
if (mx < pillX + 14) { cfg.themeMode = 0; cfg.presetIndex = 0; }
else if (mx < pillX + 27) { cfg.themeMode = 0; cfg.presetIndex = 1; }
else if (mx < pillX + 40) { cfg.themeMode = 0; cfg.presetIndex = 2; }
else { cfg.themeMode = 2; }
saveConfig(); return true;
}
                if (searchQuery.isEmpty()) {
                    switch (activeTab) {
                        case 0 -> {
                            if (inBox(mx, my, innerX, rowY, innerW, 22)) { cfg.targetHud = !cfg.targetHud; saveConfig(); return true; }
                            if (inBox(mx, my, innerX, rowY + 27, innerW, 22)) { cfg.dynamicIsland = !cfg.dynamicIsland; saveConfig(); return true; }
                            if (inBox(mx, my, innerX, rowY + 54, innerW, 22)) { cfg.keystrokes = !cfg.keystrokes; saveConfig(); return true; }
                            if (inBox(mx, my, innerX, rowY + 81, innerW, 22)) { cfg.customCrosshair = !cfg.customCrosshair; saveConfig(); return true; }
                            if (inBox(mx, my, innerX, rowY + 108, innerW, 24)) {
                                float r = MathHelper.clamp((float) (mx - innerX) / innerW, 0f, 1f);
                                cfg.crosshairSize = 2 + Math.round(r * 10); saveConfig(); return true;
                            }
                        }
                        case 1 -> {
                            if (inBox(mx, my, innerX, rowY, innerW, 22)) { cfg.killEffectType = (cfg.killEffectType + 1) % KILL_EFFECT_NAMES.length; saveConfig(); return true; }
                            if (inBox(mx, my, innerX, rowY + 26, innerW, 22)) { cfg.jumpCircles = !cfg.jumpCircles; saveConfig(); return true; }
                            if (inBox(mx, my, innerX, rowY + 52, innerW, 22)) { cfg.playerTrails = !cfg.playerTrails; saveConfig(); return true; }
                            if (inBox(mx, my, innerX, rowY + 78, innerW, 22)) { cfg.entityEsp = !cfg.entityEsp; saveConfig(); return true; }
                            if (inBox(mx, my, innerX, rowY + 104, innerW, 22)) { cfg.hitParticles = !cfg.hitParticles; saveConfig(); return true; }
                            if (inBox(mx, my, innerX, rowY + 130, innerW, 24)) {
                                float r = MathHelper.clamp((float) (mx - innerX) / innerW, 0f, 1f);
                                cfg.particleCount = 4 + Math.round(r * 28); saveConfig(); return true;
                            }
                            if (inBox(mx, my, innerX, rowY + 160, innerW, 22)) { cfg.fullbright = !cfg.fullbright; saveConfig(); return true; }
                        }
                        case 2 -> {
                            if (inBox(mx, my, innerX, rowY, innerW, 22)) { cfg.cosmeticsEnabled = !cfg.cosmeticsEnabled; saveConfig(); return true; }
                            if (inBox(mx, my, innerX, rowY + 26, innerW, 22)) { cfg.hatType = (cfg.hatType + 1) % HAT_NAMES.length; saveConfig(); return true; }
                            if (inBox(mx, my, innerX, rowY + 52, innerW, 22)) { cfg.wingType = (cfg.wingType + 1) % WING_NAMES.length; saveConfig(); return true; }
                            if (inBox(mx, my, innerX, rowY + 78, innerW, 22)) { cfg.capeType = (cfg.capeType + 1) % CAPE_NAMES.length; saveConfig(); return true; }
                            if (inBox(mx, my, innerX, rowY + 104, innerW, 24)) {
                                float r = MathHelper.clamp((float) (mx - innerX) / innerW, 0f, 1f);
                                cfg.cosmeticScale = 0.6f + r * 0.8f; saveConfig(); return true;
                            }
                        }
                        case 3 -> {
                            if (inBox(mx, my, innerX, rowY, innerW, 22)) { cfg.hitSoundType = (cfg.hitSoundType + 1) % HIT_SOUNDS.length; playHitSound(this.client); saveConfig(); return true; }
                            if (inBox(mx, my, innerX, rowY + 27, innerW, 22)) { cfg.killSoundType = (cfg.killSoundType + 1) % KILL_SOUNDS.length; playKillSound(this.client); saveConfig(); return true; }
                            if (inBox(mx, my, innerX, rowY + 54, innerW, 22)) { playHitSound(this.client); return true; }
                            if (inBox(mx, my, innerX, rowY + 81, innerW, 22)) { playKillSound(this.client); return true; }
                            if (inBox(mx, my, innerX, rowY + 108, innerW, 22)) { Util.getOperatingSystem().open(SOUNDS_DIR); return true; }
                        }
                        case 4 -> {
                            if (inBox(mx, my, innerX, rowY, innerW, 22)) { cfg.aiPetType = (cfg.aiPetType + 1) % AI_PET_NAMES.length; saveConfig(); return true; }
                            if (inBox(mx, my, innerX, rowY + 27, innerW, 22)) { cfg.autoGgEnabled = !cfg.autoGgEnabled; saveConfig(); return true; }
                            if (inBox(mx, my, innerX, rowY + 54, innerW, 24)) { editingAutoGg = true; return true; }
                            if (inBox(mx, my, innerX, rowY + 85, innerW, 22)) { cfg.optimizeParticles = !cfg.optimizeParticles; saveConfig(); return true; }
                            if (inBox(mx, my, innerX, rowY + 112, innerW, 22)) { System.gc(); return true; }
                            if (inBox(mx, my, innerX, rowY + 139, innerW, 22)) { saveConfig(); return true; }
                        }
                        case 5 -> {
                            if (inBox(mx, my, innerX, rowY, innerW, 22)) {
                                if (cfg.themeMode == 0) {
                                    cfg.presetIndex++;
                                    if (cfg.presetIndex >= PRESET_NAMES.length) { cfg.presetIndex = 0; cfg.themeMode = 1; }
                                } else if (cfg.themeMode == 1) { cfg.themeMode = 2; }
                                else { cfg.themeMode = 0; }
                                saveConfig(); return true;
                            }
                            if (inBox(mx, my, innerX, rowY + 27, innerW, 24)) {
                                cfg.themeMode = 1;
                                cfg.customHue = MathHelper.clamp((float) (mx - innerX) / innerW, 0f, 1f);
                                saveConfig(); return true;
                            }
                            if (inBox(mx, my, innerX, rowY + 60, innerW, 22)) { cfg.bgIndex = (cfg.bgIndex + 1) % BG_NAMES.length; saveConfig(); return true; }
                            if (inBox(mx, my, innerX, rowY + 87, innerW, 22)) { cfg.sleekFont = !cfg.sleekFont; saveConfig(); return true; }
                            if (inBox(mx, my, innerX, rowY + 114, innerW, 22)) { cfg.customMenu = !cfg.customMenu; saveConfig(); return true; }
                        }
                    }
                }
            }
            return super.mouseClicked(click, doubled);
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
                saveConfig();
                return true;
            }
            return super.charTyped(input);
        }

        @Override
        public boolean keyPressed(KeyInput input) {
            int keyCode = input.key();
            if (typingSearch) {
                if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !searchQuery.isEmpty()) {
                    searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
                    return true;
                }
                if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_ENTER) {
                    typingSearch = false;
                    return true;
                }
            }
            if (editingAutoGg) {
                if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !cfg.autoGgText.isEmpty()) {
                    cfg.autoGgText = cfg.autoGgText.substring(0, cfg.autoGgText.length() - 1);
                    saveConfig();
                    return true;
                }
                if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_ENTER) {
                    editingAutoGg = false;
                    saveConfig();
                    return true;
                }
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
            if (draggingHud || draggingKeys) { draggingHud = false; draggingKeys = false; saveConfig(); }
            return super.mouseReleased(click);
        }

        @Override
        public boolean shouldPause() {
            return false;
        }
    }

    private record JumpCircle(double x, double y, double z, long time) {}
    private record TrailPoint(double x, double y, double z, long time) {}
    private record ActiveKillEffect(double x, double y, double z, float height, int type, long time) {}
}
