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
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.Camera;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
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
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class SunVisualsClient implements ClientModInitializer {
    public static class ModConfig {
        // HUD Визуалы (10 функций)
        public boolean targetHud = true;
        public boolean targetHudArmor = true;
        public boolean dynamicIsland = true;
        public boolean islandShowPing = true;
        public boolean keystrokes = true;
        public boolean keystrokesCps = true;
        public boolean cpsCounter = true;
        public boolean fpsGraph = false;
        public boolean armorHud = true;
        public boolean potionHud = true;
        public boolean watermark = true;
        public boolean coordsHud = true;
        public boolean customCrosshair = true;
        public int crosshairSize = 5;
        public int crosshairGap = 3;

        // Мир и Бой (12 функций)
        public int killEffectType = 2;
        public float killEffectScale = 1.0f;
        public boolean jumpCircles = true;
        public float jumpCircleRadius = 1.3f;
        public boolean playerTrails = true;
        public int trailLengthMs = 750;
        public boolean hitParticles = true;
        public int particleCount = 12;
        public boolean entityEsp = false;
        public boolean itemEsp = false;
        public boolean blockOutline = true;
        public boolean damageFlash = true;
        public boolean motionLines = false;
        public boolean fullbright = true;

        // Косметика
        public boolean cosmeticsEnabled = true;
        public int hatType = 1;
        public int wingType = 1;
        public int capeType = 1;
        public float cosmeticScale = 1.0f;

        // Звуки
        public int hitSoundType = 1;
        public float hitSoundPitch = 1.45f;
        public int killSoundType = 1;
        public float killSoundPitch = 1.25f;

        // Misc и Автоматизация (+10 функций)
        public int aiPetType = 2;
        public boolean autoGgEnabled = true;
        public String autoGgText = "GG";
        public boolean autoSprint = true;
        public boolean autoRespawn = false;
        public boolean antiAfk = false;
        public boolean chatTimestamp = true;
        public boolean killChatLog = false;
        public boolean optimizeParticles = false;
        public boolean autoGc = false;

        // Интерфейс, Шрифт и Цвета
        public boolean sleekFont = true;
        public boolean customMenu = true;
        public int bgIndex = 0;
        public int themeMode = 0;
        public int presetIndex = 0;
        public float customHue = 0.11f;

        // Координаты элементов
        public int hudX = 25;
        public int hudY = 55;
        public int keysX = 25;
        public int keysY = 115;
        public int uid = 1;
    }

    public static ModConfig cfg = new ModConfig();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File CONFIG_DIR = new File(FabricLoader.getInstance().getConfigDir().toFile(), "sunvisuals");
    private static final File PROFILES_DIR = new File(CONFIG_DIR, "profiles");
    private static final File SOUNDS_DIR = new File(CONFIG_DIR, "sounds");

    public static final String[] PROFILE_NAMES = {"Default", "PvP", "HvH", "Legit", "Custom"};
    public static int activeProfile = 0;

    public static final String[] KILL_EFFECT_NAMES = {
            "Выкл",
            "1. Растворение",
            "2. Чёрная дыра",
            "3. Взрыв",
            "4. Пронзание",
            "5. Удар молнии",
            "6. Вознесение души",
            "7. Ледяной осколок",
            "8. Кровавый фонтан",
            "9. Солнечная вспышка",
            "10. Смерч",
            "11. Матричный распад",
            "12. Фейерверк",
            "13. Ударная волна",
            "14. Звёздный дождь",
            "15. Тёмный портал"
    };

    public static final String[] HAT_NAMES = {"Выкл", "China Hat", "Neon Halo", "Sun Crown", "Cyber Horns", "Orbit Spheres"};
    public static final String[] WING_NAMES = {"Выкл", "Angel Wings", "Demon Wings", "Cyber Neon", "Butterfly", "Sun Blades"};
    public static final String[] CAPE_NAMES = {"Выкл", "Sun Logo", "Crown Logo", "Cyber Cross", "Bolt Logo", "Minimal Silk"};
    public static final String[] HIT_SOUNDS = {"Выкл", "Bell Ding", "XP Orb", "Crystal Note", "Pop Hit", "Custom WAV"};
    public static final String[] KILL_SOUNDS = {"Выкл", "Thunder Strike", "Level Up", "Anvil Smash", "Dragon Roar", "Custom WAV"};
    public static final String[] AI_PET_NAMES = {"Выкл", "Claude", "Gemini", "DeepSeek", "GPT-4o"};
    public static final String[] PRESET_NAMES = {"Sun Gold", "Neon Purple", "Cyber Cyan", "Crimson", "Emerald", "Snow White"};
    public static final String[] BG_NAMES = {"Паутина частиц", "Солнечные искры", "Неоновые волны", "Звёздный варп", "Кибер-сетка"};

    public static LivingEntity currentTarget = null;
    public static long lastHitTime = 0;
    public static long lastDamageFlashTime = 0;
    public static volatile String currentTrack = "";
    private static float islandAnimWidth = 155f;
    private static boolean wasOnGround = true;

    private static final long bootTime = System.currentTimeMillis();
    private static String aiPetMessage = "";
    private static long aiPetMsgTime = 0;
    private static long lastAutoGgTime = 0;
    private static int sessionKills = 0;

    private static final List<Long> leftClicks = new ArrayList<>();
    private static final List<Long> rightClicks = new ArrayList<>();
    private static boolean lmbWasDown = false;
    private static boolean rmbWasDown = false;

    private static final int[] fpsHistory = new int[48];
    private static int fpsHistIdx = 0;

    private static final List<JumpCircle> jumpCirclesList = new ArrayList<>();
    private static final List<TrailPoint> trailPoints = new ArrayList<>();
    private static final List<ActiveKillEffect> activeKillEffects = new ArrayList<>();

    private static KeyBinding openGuiKey;
    private static boolean rightShiftWasDown = false;

    @Override
    public void onInitializeClient() {
        CONFIG_DIR.mkdirs();
        PROFILES_DIR.mkdirs();
        SOUNDS_DIR.mkdirs();
        loadConfig(activeProfile);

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
                    currentTrack = fetchAnyMediaTitle();
                    Thread.sleep(1800);
                } catch (Exception ignored) {}
            }
        }, "SunVisuals-UniversalMedia");
        mediaThread.setDaemon(true);
        mediaThread.start();

        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (cfg.customMenu && screen instanceof TitleScreen && !(screen instanceof ModernTitleScreen)) {
                client.setScreen(new ModernTitleScreen());
            }
            if (cfg.autoRespawn && screen instanceof DeathScreen && client.player != null) {
                client.player.requestRespawn();
                client.setScreen(null);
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
saveConfig(activeProfile);
} else if (client.currentScreen == null) {
client.setScreen(new ClickGuiScreen());
}
}
// CPS трекер
long now = System.currentTimeMillis();
boolean lmb = GLFW.glfwGetMouseButton(client.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
boolean rmb = GLFW.glfwGetMouseButton(client.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
if (lmb && !lmbWasDown) leftClicks.add(now);
if (rmb && !rmbWasDown) rightClicks.add(now);
lmbWasDown = lmb;
rmbWasDown = rmb;
leftClicks.removeIf(t -> now - t > 1000L);
rightClicks.removeIf(t -> now - t > 1000L);
if (client.player.age % 3 == 0) {
fpsHistory[fpsHistIdx % fpsHistory.length] = client.getCurrentFps();
fpsHistIdx++;
}
if (cfg.fullbright && client.options.getGamma().getValue() < 12.0) {
client.options.getGamma().setValue(12.0);
}
if (cfg.autoSprint && client.player.forwardSpeed > 0 && !client.player.isSneaking() && !client.player.horizontalCollision) {
client.player.setSprinting(true);
}
if (cfg.antiAfk && client.player.age % 200 == 0 && client.currentScreen == null) {
client.player.swingHand(client.player.getActiveHand());
}
if (cfg.autoGc && client.player.age % 1200 == 0) {
System.gc();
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
lastDamageFlashTime = lastHitTime;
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
if (cfg.motionLines && client.player.isSprinting()) {
renderMotionLines(drawContext, client);
}
if (cfg.damageFlash && System.currentTimeMillis() - lastDamageFlashTime < 180) {
int sw = client.getWindow().getScaledWidth();
int sh = client.getWindow().getScaledHeight();
int col = (getAccentColor() & 0x00FFFFFF) | 0x22000000;
drawContext.fill(0, 0, sw, 4, col);
drawContext.fill(0, sh - 4, sw, sh, col);
}
if (cfg.customCrosshair && client.options.getPerspective().isFirstPerson()) {
renderCustomCrosshair(drawContext, client);
}
if (cfg.watermark) {
renderWatermark(drawContext, client);
}
if (cfg.dynamicIsland) {
renderDynamicIsland(drawContext, client);
}
if (cfg.coordsHud) {
renderCoordsHud(drawContext, client);
}
if (cfg.cpsCounter) {
renderCpsHud(drawContext, client);
}
if (cfg.fpsGraph) {
renderFpsGraph(drawContext, client);
}
if (cfg.armorHud) {
renderArmorHud(drawContext, client);
}
if (cfg.potionHud) {
renderPotionHud(drawContext, client);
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
// ==================== ОБРАБОТКА КИЛЛОВ, AI-ПЕТ, AUTOGG ====================
private static void onEntityKilled(MinecraftClient client, LivingEntity dead) {
sessionKills++;
playKillSound(client);
if (cfg.killEffectType > 0) {
activeKillEffects.add(new ActiveKillEffect(dead.getX(), dead.getY(), dead.getZ(), dead.getHeight(), cfg.killEffectType, System.currentTimeMillis()));
spawnKillParticles(client, dead, cfg.killEffectType);
}
String targetName = dead.getName().getString();
if (cfg.killChatLog && client.player != null) {
String ts = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
client.player.sendMessage(Text.literal("§8[" + ts + "] §6[SunVisuals] §fУбит: §e" + targetName + " §7(Всего: " + sessionKills + ")"), false);
}
if (cfg.aiPetType > 0) {
aiPetMessage = switch (cfg.aiPetType) {
case 1 -> "Claude: Блестящий килл по " + targetName + "! Так держать!";
case 2 -> "Gemini: Отличный килл! " + targetName + " повержен ✨";
case 3 -> "DeepSeek: Цель " + targetName + " устранена. Эффективность 100%.";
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
int count = cfg.optimizeParticles ? 10 : 24;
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
client.world.addParticleClient(pType, x + rx, y + ry, z + rz, rx * 0.15, 0.08, rz * 0.15);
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
}, "SunVisuals-AudioPlayer").start();
}
private static void playHitSound(MinecraftClient client) {
if (client.player == null || cfg.hitSoundType == 0) return;
if (cfg.hitSoundType == 5) { playCustomWav("hit.wav"); return; }
switch (cfg.hitSoundType) {
case 1 -> client.player.playSound(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), 0.85f, cfg.hitSoundPitch);
case 2 -> client.player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, cfg.hitSoundPitch);
case 3 -> client.player.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.0f, cfg.hitSoundPitch);
case 4 -> client.player.playSound(SoundEvents.ENTITY_ITEM_PICKUP, 0.9f, cfg.hitSoundPitch);
}
}
private static void playKillSound(MinecraftClient client) {
if (client.player == null || cfg.killSoundType == 0) return;
if (cfg.killSoundType == 5) { playCustomWav("kill.wav"); return; }
switch (cfg.killSoundType) {
case 1 -> client.player.playSound(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 0.55f, cfg.killSoundPitch);
case 2 -> client.player.playSound(SoundEvents.ENTITY_PLAYER_LEVELUP, 0.9f, cfg.killSoundPitch);
case 3 -> client.player.playSound(SoundEvents.BLOCK_ANVIL_LAND, 0.6f, cfg.killSoundPitch);
case 4 -> client.player.playSound(SoundEvents.ENTITY_ENDER_DRAGON_GROWL, 0.5f, cfg.killSoundPitch);
}
}
// ==================== ДОПОЛНИТЕЛЬНЫЕ ВИЗУАЛЫ HUD ====================
private void renderWatermark(DrawContext ctx, MinecraftClient client) {
int accent = getAccentColor();
String text = "§lSunVisuals §7v4.5  |  §f" + PROFILE_NAMES[activeProfile] + "  |  §fKills: " + sessionKills;
int w = client.textRenderer.getWidth(text) + 26;
drawRoundedBox(ctx, 8, 8, w, 20, 8, 0xD80E0F15);
ctx.fill(14, 8, w + 2, 9, accent);
drawSunEmblem(ctx, 12, 10, 15, accent);
drawStyledText(ctx, client, text, 30, 14, 0xFFFFFFFF, false);
}
private void renderCoordsHud(DrawContext ctx, MinecraftClient client) {
int accent = getAccentColor();
int sh = client.getWindow().getScaledHeight();
BlockPos pos = client.player.getBlockPos();
String coords = String.format("XYZ: §f%d, %d, %d", pos.getX(), pos.getY(), pos.getZ());
int w = client.textRenderer.getWidth(coords) + 14;
drawRoundedBox(ctx, 8, sh - 24, w, 17, 6, 0xCC0E0F15);
drawStyledText(ctx, client, coords, 15, sh - 19, accent, false);
}
private void renderCpsHud(DrawContext ctx, MinecraftClient client) {
int accent = getAccentColor();
int sh = client.getWindow().getScaledHeight();
String cps = "CPS: §f" + leftClicks.size() + " §7| §f" + rightClicks.size();
int w = client.textRenderer.getWidth(cps) + 14;
drawRoundedBox(ctx, 8, sh - 44, w, 17, 6, 0xCC0E0F15);
drawStyledText(ctx, client, cps, 15, sh - 39, accent, false);
}
private void renderFpsGraph(DrawContext ctx, MinecraftClient client) {
int accent = getAccentColor();
int sw = client.getWindow().getScaledWidth();
int gx = sw - 108, gy = 34, gw = 100, gh = 30;
drawRoundedBox(ctx, gx, gy, gw, gh, 7, 0xCC0E0F15);
for (int i = 0; i < fpsHistory.length; i++) {
int val = fpsHistory[(fpsHistIdx + i) % fpsHistory.length];
int barH = MathHelper.clamp(val / 8, 2, gh - 6);
ctx.fill(gx + 3 + i * 2, gy + gh - 3 - barH, gx + 4 + i * 2, gy + gh - 3, accent);
}
}
private void renderArmorHud(DrawContext ctx, MinecraftClient client) {
int sw = client.getWindow().getScaledWidth();
int sh = client.getWindow().getScaledHeight();
EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
int startX = sw / 2 + 10;
int y = sh - 56;
for (int i = 0; i < slots.length; i++) {
ItemStack st = client.player.getEquippedStack(slots[i]);
if (!st.isEmpty()) {
ctx.drawItem(st, startX + i * 18, y);
}
}
}
private void renderPotionHud(DrawContext ctx, MinecraftClient client) {
int accent = getAccentColor();
int sw = client.getWindow().getScaledWidth();
int y = 72;
for (StatusEffectInstance eff : client.player.getStatusEffects()) {
String name = eff.getEffectType().value().getName().getString();
int sec = eff.getDuration() / 20;
String label = name + " §7" + (sec / 60) + ":" + String.format("%02d", sec % 60);
int w = client.textRenderer.getWidth(label) + 12;
drawRoundedBox(ctx, sw - w - 8, y, w, 16, 6, 0xCC0E0F15);
drawStyledText(ctx, client, label, sw - w - 2, y + 4, accent, false);
y += 19;
}
}
private void renderMotionLines(DrawContext ctx, MinecraftClient client) {
int sw = client.getWindow().getScaledWidth();
int sh = client.getWindow().getScaledHeight();
int accent = (getAccentColor() & 0x00FFFFFF) | 0x44000000;
long t = System.currentTimeMillis() / 40;
for (int i = 0; i < 12; i++) {
int y = (int) ((i * 53 + t * 7) % Math.max(1, sh));
ctx.fill(0, y, 18, y + 1, accent);
ctx.fill(sw - 18, y, sw, y + 1, accent);
}
}
private void renderAiPetHud(DrawContext ctx, MinecraftClient client) {
int accent = getAccentColor();
int sw = client.getWindow().getScaledWidth();
int sh = client.getWindow().getScaledHeight();
int bob = (int) (Math.sin(System.currentTimeMillis() / 240.0) * 3);
int px = sw - 46;
int py = sh - 52 + bob;
drawRoundedBox(ctx, px - 1, py - 1, 30, 30, 9, (accent & 0x00FFFFFF) | 0x66000000);
drawRoundedBox(ctx, px, py, 28, 28, 8, 0xE612131C);
drawRoundedBox(ctx, px + 6, py - 4, 4, 4, 2, accent);
drawRoundedBox(ctx, px + 18, py - 4, 4, 4, 2, accent);
ctx.fill(px + 7, py + 11, px + 11, py + 15, accent);
ctx.fill(px + 17, py + 11, px + 21, py + 15, accent);
drawStyledText(ctx, client, AI_PET_NAMES[cfg.aiPetType], px + 14, py + 31, accent, true);
if (!aiPetMessage.isEmpty() && System.currentTimeMillis() - aiPetMsgTime < 4500) {
int msgW = client.textRenderer.getWidth(aiPetMessage) + 16;
int bx = px - msgW - 6;
int by = py + 3;
drawRoundedBox(ctx, bx - 1, by - 1, msgW + 2, 22, 8, (accent & 0x00FFFFFF) | 0x55000000);
drawRoundedBox(ctx, bx, by, msgW, 20, 7, 0xEA101119);
drawStyledText(ctx, client, aiPetMessage, bx + 8, by + 6, 0xFFFFFFFF, false);
}
}
// ==================== 3D-ПРОЕКЦИЯ ====================
private int[] worldToScreen(MinecraftClient client, Vec3d worldPos) {
Camera camera = client.gameRenderer.getCamera();
Vec3d camPos = camera.getPos();
Vector3f rel = new Vector3f((float) (worldPos.x - camPos.x), (float) (worldPos.y - camPos.y), (float) (worldPos.z - camPos.z));
rel.rotate(new Quaternionf(camera.getRotation()).conjugate());
if (rel.z >= -0.05f) return null;
double fov = client.options.getFov().getValue();
float halfH = client.getWindow().getScaledHeight() * 0.5f;
float halfW = client.getWindow().getScaledWidth() * 0.5f;
float scale = (float) (halfH / Math.tan(Math.toRadians(fov * 0.5)));
return new int[]{(int) (halfW + (rel.x / -rel.z) * scale), (int) (halfH - (rel.y / -rel.z) * scale)};
}
private void drawProjectedLine(DrawContext ctx, MinecraftClient client, Vec3d p1, Vec3d p2, int color) {
int[] s1 = worldToScreen(client, p1);
int[] s2 = worldToScreen(client, p2);
if (s1 == null || s2 == null) return;
int steps = Math.max(Math.abs(s2[0] - s1[0]), Math.abs(s2[1] - s1[1]));
if (steps == 0) { ctx.fill(s1[0], s1[1], s1[0] + 2, s1[1] + 2, color); return; }
int stepInc = Math.max(1, steps / 42);
for (int i = 0; i <= steps; i += stepInc) {
ctx.fill(s1[0] + (s2[0] - s1[0]) * i / steps, s1[1] + (s2[1] - s1[1]) * i / steps,
s1[0] + (s2[0] - s1[0]) * i / steps + 2, s1[1] + (s2[1] - s1[1]) * i / steps + 2, color);
}
}
private void drawProjectedCircle(DrawContext ctx, MinecraftClient client, Vec3d center, double radius, int color) {
int segs = 28;
Vec3d prev = null;
for (int i = 0; i <= segs; i++) {
double ang = (Math.PI * 2 * i) / segs;
Vec3d cur = center.add(Math.cos(ang) * radius, 0, Math.sin(ang) * radius);
if (prev != null) drawProjectedLine(ctx, client, prev, cur, color);
prev = cur;
}
}
private void drawProjectedBox(DrawContext ctx, MinecraftClient client, Box b, int color) {
Vec3d[] pts = {
new Vec3d(b.minX, b.minY, b.minZ), new Vec3d(b.maxX, b.minY, b.minZ),
new Vec3d(b.maxX, b.minY, b.maxZ), new Vec3d(b.minX, b.minY, b.maxZ),
new Vec3d(b.minX, b.maxY, b.minZ), new Vec3d(b.maxX, b.maxY, b.minZ),
new Vec3d(b.maxX, b.maxY, b.maxZ), new Vec3d(b.minX, b.maxY, b.maxZ)
};
for (int i = 0; i < 4; i++) {
drawProjectedLine(ctx, client, pts[i], pts[(i + 1) % 4], color);
drawProjectedLine(ctx, client, pts[i + 4], pts[(i + 1) % 4 + 4], color);
drawProjectedLine(ctx, client, pts[i], pts[i + 4], color);
}
}
private Vec3d rotatePlayerOffset(double ox, double oy, double oz, float yawDeg) {
double rad = Math.toRadians(-yawDeg);
return new Vec3d(ox * Math.cos(rad) - oz * Math.sin(rad), oy, ox * Math.sin(rad) + oz * Math.cos(rad));
}
private void renderProjected3DVisuals(DrawContext ctx, MinecraftClient client) {
int accent = getAccentColor();
int rgbOnly = accent & 0x00FFFFFF;
long now = System.currentTimeMillis();
// 15 Kill Effects
Iterator keIt = activeKillEffects.iterator();
while (keIt.hasNext()) {
ActiveKillEffect ke = keIt.next();
float age = (now - ke.time) / 1400.0f;
if (age >= 1.0f) { keIt.remove(); continue; }
int alpha = (int) ((1.0f - age) * 245);
int col = (alpha << 24) | rgbOnly;
double sc = cfg.killEffectScale;
Vec3d base = new Vec3d(ke.x, ke.y, ke.z);
Vec3d mid = base.add(0, ke.height * 0.5, 0);
switch (ke.type) {
case 1 -> { for (int k = 0; k < 5; k++) drawProjectedCircle(ctx, client, base.add(0, (k / 5.0) * ke.height + age * 0.6, 0), 0.42 * sc * (1.0 - age * 0.7), col); }
case 2 -> {
drawProjectedCircle(ctx, client, mid, (0.25 + (1.0 - age) * 0.3) * sc, 0xFF050508);
for (int k = 0; k < 12; k++) {
double ang = age * 10.0 + k * (Math.PI * 2 / 12);
double r = (1.0 - age) * 1.45 * sc;
drawProjectedLine(ctx, client, mid.add(Math.cos(ang) * r, Math.sin(ang * 0.5) * 0.5, Math.sin(ang) * r), mid, col);
}
}
case 3 -> { for (int k = 0; k < 16; k++) drawProjectedLine(ctx, client, mid, mid.add(Math.cos(k * 2.39996) * age * 2.1 * sc, Math.sin(k) * age * 1.6 * sc, Math.sin(k * 2.39996) * age * 2.1 * sc), col); }
case 4 -> {
for (int k = 0; k < 6; k++) {
double ang = k * (Math.PI / 3);
double startR = 1.8 * sc * (1.0 - Math.min(1.0f, age * 1.6f));
drawProjectedLine(ctx, client, mid.add(Math.cos(ang) * (startR + 0.9), 0.7 - k * 0.15, Math.sin(ang) * (startR + 0.9)), mid.add(Math.cos(ang) * startR, -0.2, Math.sin(ang) * startR), col);
}
}
case 5 -> {
drawProjectedLine(ctx, client, base.add(0, 7.5, 0), base.add(0.25, 5.0, -0.2), (alpha << 24) | 0xFFFFFF);
drawProjectedLine(ctx, client, base.add(0.25, 5.0, -0.2), base.add(-0.25, 2.5, 0.2), col);
drawProjectedLine(ctx, client, base.add(-0.25, 2.5, 0.2), base, (alpha << 24) | 0xFFFFFF);
drawProjectedCircle(ctx, client, base.add(0, 0.05, 0), age * 1.6 * sc, col);
}
case 6 -> { Vec3d soul = base.add(0, age * 2.8, 0); drawProjectedCircle(ctx, client, soul, 0.35 * sc, col); drawProjectedLine(ctx, client, base, soul, (alpha / 2 << 24) | rgbOnly); }
case 7 -> {
Vec3d top = base.add(0, ke.height + 0.5, 0);
for (int k = 0; k < 4; k++) {
double ang = k * Math.PI * 0.5 + age;
Vec3d side = mid.add(Math.cos(ang) * 0.55 * sc, 0, Math.sin(ang) * 0.55 * sc);
drawProjectedLine(ctx, client, top, side, col);
drawProjectedLine(ctx, client, base, side, col);
}
}
case 8 -> { for (int k = 0; k < 10; k++) { double ang = k * (Math.PI * 2 / 10); drawProjectedLine(ctx, client, base, base.add(Math.cos(ang) * age * 1.2 * sc, Math.sin(age * Math.PI) * 1.6, Math.sin(ang) * age * 1.2 * sc), (alpha << 24) | 0xEF4444); } }
case 9 -> { drawProjectedCircle(ctx, client, mid, (0.3 + age * 1.8) * sc, col); drawProjectedCircle(ctx, client, mid, (0.15 + age * 1.1) * sc, (alpha << 24) | 0xFFFFFF); }
case 10 -> { for (int k = 0; k < 8; k++) drawProjectedCircle(ctx, client, base.add(Math.sin(age * 12 + k) * 0.15, (k / 8.0) * 2.4, Math.cos(age * 12 + k) * 0.15), (0.2 + (k / 8.0) * 0.8) * sc, col); }
case 11 -> { for (int k = -2; k <= 2; k++) drawProjectedLine(ctx, client, base.add(k * 0.22, 0, 0), base.add(k * 0.22, (1.0 - age) * 2.0, 0), (alpha << 24) | 0x10B981); }
case 12 -> { Vec3d burst = base.add(0, 2.2, 0); for (int k = 0; k < 14; k++) { double ang = k * (Math.PI * 2 / 14); drawProjectedLine(ctx, client, burst, burst.add(Math.cos(ang) * age * 1.4 * sc, Math.sin(k) * age, Math.sin(ang) * age * 1.4 * sc), col); } }
case 13 -> { drawProjectedCircle(ctx, client, base.add(0, 0.05, 0), age * 2.4 * sc, col); drawProjectedCircle(ctx, client, base.add(0, 0.12, 0), age * 1.9 * sc, col); }
case 14 -> { for (int k = 0; k < 6; k++) { double dropY = (1.0 - age) * 3.0 + k * 0.3; drawProjectedLine(ctx, client, base.add(Math.cos(k) * 0.8, dropY + 0.6, Math.sin(k) * 0.8), base.add(Math.cos(k) * 0.8, dropY, Math.sin(k) * 0.8), col); } }
case 15 -> { drawProjectedCircle(ctx, client, base.add(0, 0.04, 0), 0.85 * sc * Math.sin(Math.min(1.0f, age * 1.5f) * Math.PI * 0.5), col); drawProjectedLine(ctx, client, base, base.add(0, (1.0 - age) * 1.8, 0), (alpha << 24) | 0xA855F7); }
}
}
// Jump Circles
Iterator jcIt = jumpCirclesList.iterator();
while (jcIt.hasNext()) {
JumpCircle jc = jcIt.next();
float age = (now - jc.time) / 950.0f;
if (age >= 1.0f) { jcIt.remove(); continue; }
int alpha = (int) ((1.0f - age) * 235);
drawProjectedCircle(ctx, client, new Vec3d(jc.x, jc.y, jc.z), 0.25 + age * cfg.jumpCircleRadius, (alpha << 24) | rgbOnly);
}
// Neon Trails
Iterator trIt = trailPoints.iterator();
TrailPoint prev = null;
while (trIt.hasNext()) {
TrailPoint tp = trIt.next();
float age = (now - tp.time) / (float) Math.max(200, cfg.trailLengthMs);
if (age >= 1.0f) { trIt.remove(); continue; }
if (prev != null) {
int alpha = (int) ((1.0f - age) * 220);
drawProjectedLine(ctx, client, new Vec3d(prev.x, prev.y, prev.z), new Vec3d(tp.x, tp.y, tp.z), (alpha << 24) | rgbOnly);
}
prev = tp;
}
// Entity ESP & Item ESP
if (cfg.entityEsp || cfg.itemEsp) {
int espCol = (0xBB << 24) | rgbOnly;
for (Entity e : client.world.getEntities()) {
if (e == client.player || !e.isAlive() || e.squaredDistanceTo(client.player) > 1600) continue;
if (cfg.entityEsp && e instanceof LivingEntity) drawProjectedBox(ctx, client, e.getBoundingBox(), espCol);
if (cfg.itemEsp && e instanceof ItemEntity) drawProjectedBox(ctx, client, e.getBoundingBox(), 0xCCFFFFFF);
}
}
// Block Outline
if (cfg.blockOutline && client.crosshairTarget != null && client.crosshairTarget.getType() == HitResult.Type.BLOCK) {
BlockPos bp = ((BlockHitResult) client.crosshairTarget).getBlockPos();
drawProjectedBox(ctx, client, new Box(bp).expand(0.004), accent);
}
// Косметика от 3-го лица
if (cfg.cosmeticsEnabled && !client.options.getPerspective().isFirstPerson()) {
PlayerEntity p = client.player;
Vec3d base = new Vec3d(p.getX(), p.getY(), p.getZ());
float yaw = p.bodyYaw;
double sc = cfg.cosmeticScale;
double t = now / 350.0;
if (cfg.hatType > 0) {
double headY = p.isSneaking() ? 1.56 : 1.86;
switch (cfg.hatType) {
case 1 -> {
Vec3d top = base.add(0, headY + 0.34 * sc, 0);
Vec3d prevPt = null;
for (int i = 0; i <= 22; i++) {
double a = (Math.PI * 2 * i) / 22;
Vec3d rim = base.add(Math.cos(a) * 0.56 * sc, headY, Math.sin(a) * 0.56 * sc);
if (prevPt != null) drawProjectedLine(ctx, client, prevPt, rim, accent);
if (i % 2 == 0) drawProjectedLine(ctx, client, rim, top, (0xAA << 24) | rgbOnly);
prevPt = rim;
}
}
case 2 -> { drawProjectedCircle(ctx, client, base.add(0, headY + 0.22 + Math.sin(t) * 0.03, 0), 0.34 * sc, accent); }
case 3 -> {
for (int i = 0; i < 8; i++) {
double a1 = (Math.PI * 2 * i) / 8 + t * 0.25, a2 = (Math.PI * 2 * (i + 1)) / 8 + t * 0.25, aMid = (a1 + a2) * 0.5;
Vec3d p1 = base.add(Math.cos(a1) * 0.29 * sc, headY + 0.05, Math.sin(a1) * 0.29 * sc);
Vec3d p2 = base.add(Math.cos(a2) * 0.29 * sc, headY + 0.05, Math.sin(a2) * 0.29 * sc);
Vec3d pm = base.add(Math.cos(aMid) * 0.33 * sc, headY + 0.24 * sc, Math.sin(aMid) * 0.33 * sc);
drawProjectedLine(ctx, client, p1, p2, accent); drawProjectedLine(ctx, client, p1, pm, accent); drawProjectedLine(ctx, client, p2, pm, accent);
}
}
case 4 -> {
for (int side = -1; side <= 1; side += 2) {
Vec3d h1 = base.add(rotatePlayerOffset(side * 0.21 * sc, headY, 0.05, yaw));
Vec3d h2 = base.add(rotatePlayerOffset(side * 0.36 * sc, headY + 0.24 * sc, 0.14, yaw));
drawProjectedLine(ctx, client, h1, h2, accent);
}
}
case 5 -> { for (int k = 0; k < 3; k++) { double ang = t * 1.4 + k * (Math.PI * 2 / 3); drawProjectedCircle(ctx, client, base.add(Math.cos(ang) * 0.52 * sc, headY + 0.08, Math.sin(ang) * 0.52 * sc), 0.07 * sc, accent); } }
}
}
if (cfg.wingType > 0) {
double flap = Math.sin(now / 180.0) * 0.28;
double backY = p.isSneaking() ? 1.15 : 1.35;
for (int side = -1; side <= 1; side += 2) {
double span = (0.75 + cfg.wingType * 0.07) * sc;
double tx = side * (span * Math.cos(flap));
double tz = -0.18 - Math.abs(span * Math.sin(flap)) * 0.6;
Vec3d rootTop = base.add(rotatePlayerOffset(side * 0.12, backY, -0.15, yaw));
Vec3d rootBot = base.add(rotatePlayerOffset(side * 0.12, backY - 0.25, -0.15, yaw));
Vec3d tipTop = base.add(rotatePlayerOffset(tx, backY + 0.45 * sc, tz, yaw));
Vec3d tipBot = base.add(rotatePlayerOffset(tx * 0.85, backY - 0.35 * sc, tz - 0.05, yaw));
drawProjectedLine(ctx, client, rootTop, tipTop, accent);
drawProjectedLine(ctx, client, tipTop, tipBot, accent);
drawProjectedLine(ctx, client, rootBot, tipBot, (0xBB << 24) | rgbOnly);
}
}
if (cfg.capeType > 0) {
double topY = p.isSneaking() ? 1.25 : 1.45;
double sway = 0.16 + Math.min(1.0, p.getVelocity().horizontalLength() * 3.5) * 0.45 + Math.sin(now / 220.0) * 0.04;
double w = 0.26 * sc, botY = topY - 0.90 * sc;
Vec3d tl = base.add(rotatePlayerOffset(-w, topY, -0.16, yaw));
Vec3d tr = base.add(rotatePlayerOffset(w, topY, -0.16, yaw));
Vec3d bl = base.add(rotatePlayerOffset(-w, botY, -0.16 - sway, yaw));
Vec3d br = base.add(rotatePlayerOffset(w, botY, -0.16 - sway, yaw));
drawProjectedLine(ctx, client, tl, tr, accent); drawProjectedLine(ctx, client, tl, bl, accent);
drawProjectedLine(ctx, client, tr, br, accent); drawProjectedLine(ctx, client, bl, br, accent);
}
}
}
// ==================== 2D ИНТЕРФЕЙС, СТИВ И ЦВЕТА ====================
public static int getAccentColor() {
if (cfg.themeMode == 2) return Color.HSBtoRGB((System.currentTimeMillis() % 4000L) / 4000.0f, 0.78f, 1.0f) | 0xFF000000;
if (cfg.themeMode == 1) return Color.HSBtoRGB(cfg.customHue, 0.80f, 1.0f) | 0xFF000000;
return switch (cfg.presetIndex) {
case 1 -> 0xFFA855F7;
case 2 -> 0xFF06B6D4;
case 3 -> 0xFFEF4444;
case 4 -> 0xFF10B981;
case 5 -> 0xFFF8FAFC;
default -> 0xFFFFAA00;
};
}
public static void drawStyledText(DrawContext ctx, MinecraftClient client, String text, int x, int y, int color, boolean centered) {
if (cfg.sleekFont) {
ctx.getMatrices().pushMatrix();
float scale = 0.90f;
ctx.getMatrices().translate((float) x, y + 0.5f);
ctx.getMatrices().scale(scale, scale);
if (centered) ctx.drawCenteredTextWithShadow(client.textRenderer, text, 0, 0, color);
else ctx.drawTextWithShadow(client.textRenderer, text, 0, 0, color);
ctx.getMatrices().popMatrix();
} else {
if (centered) ctx.drawCenteredTextWithShadow(client.textRenderer, text, x, y, color);
else ctx.drawTextWithShadow(client.textRenderer, text, x, y, color);
}
}
public static void drawRoundedBox(DrawContext ctx, int x, int y, int w, int h, int radius, int color) {
if (w <= radius * 2 || h <= radius * 2) { ctx.fill(x, y, x + w, y + h, color); return; }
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
drawRoundedBox(ctx, x, y, size, size, Math.max(4, size / 3), (accent & 0x00FFFFFF) | 0x33000000);
int pad = Math.max(3, size / 4);
drawRoundedBox(ctx, x + pad, y + pad, size - pad * 2, size - pad * 2, 3, accent);
}
public static void drawStevePreview(DrawContext ctx, int cx, int topY, int accent) {
double sc = cfg.cosmeticScale;
boolean on = cfg.cosmeticsEnabled;
if (on && cfg.capeType > 0) {
int cw = (int) (24 * sc), ch = (int) (36 * sc);
drawRoundedBox(ctx, cx - cw / 2, topY + 18, cw, ch, 3, (accent & 0x00FFFFFF) | 0xAA000000);
if (cfg.capeType == 1) drawSunEmblem(ctx, cx - 5, topY + 28, 10, accent);
else if (cfg.capeType == 2) { ctx.fill(cx - 5, topY + 34, cx + 5, topY + 36, 0xFFFFFFFF); ctx.fill(cx - 1, topY + 30, cx + 1, topY + 34, 0xFFFFFFFF); }
else if (cfg.capeType == 3) { ctx.fill(cx - 1, topY + 26, cx + 1, topY + 40, 0xFFFFFFFF); ctx.fill(cx - 6, topY + 32, cx + 6, topY + 34, 0xFFFFFFFF); }
else if (cfg.capeType == 4) { ctx.fill(cx - 1, topY + 26, cx + 3, topY + 33, 0xFFFFFFFF); ctx.fill(cx - 3, topY + 33, cx + 1, topY + 40, 0xFFFFFFFF); }
}
if (on && cfg.wingType > 0) {
int span = (int) ((24 + cfg.wingType * 3) * sc);
drawRoundedBox(ctx, cx - span, topY + 15, span - 5, 16, 5, (accent & 0x00FFFFFF) | 0x77000000);
drawRoundedBox(ctx, cx + 5, topY + 15, span - 5, 16, 5, (accent & 0x00FFFFFF) | 0x77000000);
}
ctx.fill(cx - 8, topY, cx + 8, topY + 16, 0xFFB88464);
ctx.fill(cx - 8, topY, cx + 8, topY + 4, 0xFF3B2718);
ctx.fill(cx - 6, topY + 7, cx - 4, topY + 9, 0xFFFFFFFF);
ctx.fill(cx - 4, topY + 7, cx - 2, topY + 9, 0xFF4338CA);
ctx.fill(cx + 4, topY + 7, cx + 6, topY + 9, 0xFFFFFFFF);
ctx.fill(cx + 2, topY + 7, cx + 4, topY + 9, 0xFF4338CA);
ctx.fill(cx - 4, topY + 12, cx + 4, topY + 15, 0xFF6B4228);
ctx.fill(cx - 8, topY + 16, cx + 8, topY + 38, 0xFF00A8A8);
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
switch (cfg.hatType) {
case 1 -> { drawRoundedBox(ctx, cx - hw / 2, topY - 3, hw, 4, 2, accent); drawRoundedBox(ctx, cx - hw / 3, topY - 6, (hw * 2) / 3, 4, 2, accent); }
case 2 -> drawRoundedBox(ctx, cx - hw / 2 + 2, topY - 7, hw - 4, 3, 1, accent);
case 3 -> { drawRoundedBox(ctx, cx - 9, topY - 4, 18, 4, 1, accent); ctx.fill(cx - 1, topY - 8, cx + 1, topY - 4, accent); }
case 4 -> { ctx.fill(cx - 11, topY - 5, cx - 8, topY + 1, accent); ctx.fill(cx + 8, topY - 5, cx + 11, topY + 1, accent); }
case 5 -> { drawRoundedBox(ctx, cx - 15, topY - 4, 4, 4, 2, accent); drawRoundedBox(ctx, cx + 11, topY - 4, 4, 4, 2, accent); }
}
}
}
private void renderCustomCrosshair(DrawContext ctx, MinecraftClient client) {
int cx = client.getWindow().getScaledWidth() / 2, cy = client.getWindow().getScaledHeight() / 2;
int accent = getAccentColor(), len = cfg.crosshairSize, gap = cfg.crosshairGap;
ctx.fill(cx - 1, cy - 1, cx + 1, cy + 1, 0xFFFFFFFF);
ctx.fill(cx - gap - len, cy - 1, cx - gap, cy + 1, accent);
ctx.fill(cx + gap, cy - 1, cx + gap + len, cy + 1, accent);
ctx.fill(cx - 1, cy - gap - len, cx + 1, cy - gap, accent);
ctx.fill(cx - 1, cy + gap, cx + 1, cy + gap + len, accent);
}
private void renderKeystrokes(DrawContext ctx, MinecraftClient client) {
int accent = getAccentColor();
int bx = cfg.keysX, by = cfg.keysY, s = 22, g = 3;
drawKeyCap(ctx, client, bx + s + g, by, s, s, "W", client.options.forwardKey.isPressed(), accent);
drawKeyCap(ctx, client, bx, by + s + g, s, s, "A", client.options.leftKey.isPressed(), accent);
drawKeyCap(ctx, client, bx + s + g, by + s + g, s, s, "S", client.options.backKey.isPressed(), accent);
drawKeyCap(ctx, client, bx + (s + g) * 2, by + s + g, s, s, "D", client.options.rightKey.isPressed(), accent);
if (cfg.keystrokesCps) {
int halfW = (s * 3 + g * 2 - g) / 2;
drawKeyCap(ctx, client, bx, by + (s + g) * 2, halfW, 15, "LMB " + leftClicks.size(), lmbWasDown, accent);
drawKeyCap(ctx, client, bx + halfW + g, by + (s + g) * 2, halfW, 15, "RMB " + rightClicks.size(), rmbWasDown, accent);
drawKeyCap(ctx, client, bx, by + (s + g) * 2 + 18, s * 3 + g * 2, 14, "SPACE", client.options.jumpKey.isPressed(), accent);
} else {
drawKeyCap(ctx, client, bx, by + (s + g) * 2, s * 3 + g * 2, 16, "SPACE", client.options.jumpKey.isPressed(), accent);
}
}
private void drawKeyCap(DrawContext ctx, MinecraftClient client, int x, int y, int w, int h, String label, boolean pressed, int accent) {
drawRoundedBox(ctx, x, y, w, h, 5, pressed ? ((accent & 0x00FFFFFF) | 0x66000000) : 0xB80E0F15);
if (pressed) ctx.fill(x + 4, y + h - 1, x + w - 4, y + h, accent);
drawStyledText(ctx, client, label, x + w / 2, y + (h - 7) / 2, pressed ? accent : 0xFFE2E8F0, true);
}
private void renderDynamicIsland(DrawContext ctx, MinecraftClient client) {
int accent = getAccentColor();
int fps = client.getCurrentFps();
int ping = 0;
if (client.getNetworkHandler() != null && client.player != null && client.getNetworkHandler().getPlayerListEntry(client.player.getUuid()) != null) {
ping = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid()).getLatency();
}
boolean hasMusic = currentTrack != null && !currentTrack.isEmpty();
String baseLabel = hasMusic ? currentTrack : ("SunVisuals  §7|  §f" + fps + " FPS" + (cfg.islandShowPing ? "  §7|  §f" + ping + "ms" : ""));
int maxTextArea = 180;
int fullTextW = client.textRenderer.getWidth(baseLabel);
int displayAreaW = hasMusic ? Math.min(maxTextArea, Math.max(120, fullTextW + 6)) : fullTextW;
float targetWidth = Math.max(150, displayAreaW + 44);
islandAnimWidth += (targetWidth - islandAnimWidth) * 0.15f;
int w = (int) islandAnimWidth, h = 23;
int x = (client.getWindow().getScaledWidth() - w) / 2, y = 8;
drawRoundedBox(ctx, x - 1, y - 1, w + 2, h + 2, 11, (accent & 0x00FFFFFF) | 0x55000000);
drawRoundedBox(ctx, x, y, w, h, 10, 0xDF0D0E14);
ctx.fill(x + 12, y, x + w - 12, y + 1, accent);
drawSunEmblem(ctx, x + 5, y + 3, 17, accent);
int textStartX = x + 26, textClipW = w - 44;
if (hasMusic) {
ctx.enableScissor(textStartX, y, textStartX + textClipW, y + h);
if (fullTextW > textClipW) {
String scrollStr = baseLabel + "     •     " + baseLabel;
int loopW = client.textRenderer.getWidth(baseLabel + "     •     ");
int offset = (int) ((System.currentTimeMillis() / 30L) % Math.max(1, loopW));
drawStyledText(ctx, client, scrollStr, textStartX - offset, y + 7, accent, false);
} else {
drawStyledText(ctx, client, baseLabel, textStartX, y + 7, accent, false);
}
ctx.disableScissor();
int eqX = x + w - 14;
for (int b = 0; b < 3; b++) {
int barH = 3 + (int) ((Math.sin(System.currentTimeMillis() / 130.0 + b * 1.7) + 1.0) * 4.5);
ctx.fill(eqX + b * 3, y + 16 - barH, eqX + b * 3 + 2, y + 16, accent);
}
} else {
drawStyledText(ctx, client, baseLabel, textStartX, y + 7, 0xFFFFFFFF, false);
}
}
private void renderTargetHud(DrawContext ctx, MinecraftClient client, LivingEntity target) {
int accent = getAccentColor();
int width = 152, height = 46;
drawRoundedBox(ctx, cfg.hudX - 1, cfg.hudY - 1, width + 2, height + 2, 10, (accent & 0x00FFFFFF) | 0x66000000);
drawRoundedBox(ctx, cfg.hudX, cfg.hudY, width, height, 9, 0xDC101118);
drawRoundedBox(ctx, cfg.hudX + 6, cfg.hudY + 6, 34, 34, 7, 0xFF1D1E2C);
String name = target.getName().getString();
String initial = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
drawStyledText(ctx, client, initial, cfg.hudX + 23, cfg.hudY + 19, accent, true);
String trimmedName = client.textRenderer.trimToWidth(name, 96);
drawStyledText(ctx, client, trimmedName, cfg.hudX + 46, cfg.hudY + 8, 0xFFFFFFFF, false);
float hp = Math.max(0, target.getHealth());
float maxHp = Math.max(1, target.getMaxHealth());
float ratio = Math.min(1.0f, hp / maxHp);
int barX = cfg.hudX + 46, barY = cfg.hudY + 23, barWidth = 98, barHeight = 13;
drawRoundedBox(ctx, barX, barY, barWidth, barHeight, 5, 0xFF232433);
int fillW = Math.max(6, (int) (barWidth * ratio));
if (hp > 0) drawRoundedBox(ctx, barX, barY, fillW, barHeight, 5, accent);
String hpText = String.format("%.1f HP", hp) + (cfg.targetHudArmor ? " | " + target.getArmor() + " AP" : "");
drawStyledText(ctx, client, hpText, barX + barWidth / 2, barY + 3, 0xFFFFFFFF, true);
}
private static String fetchAnyMediaTitle() {
String os = System.getProperty("os.name", "").toLowerCase();
if (!os.contains("win")) return "";
try {
String psScript =
"[Console]::OutputEncoding = [System.Text.Encoding]::UTF8; " +
"$title = ''; " +
"try { " +
"  Add-Type -AssemblyName System.Runtime.WindowsRuntime; " +
"  $mgr = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime]::RequestAsync().GetAwaiter().GetResult(); " +
"  sess = mgr.GetCurrentSession(); " +
"  if (sess -ne null) { " +
"    info = sess.TryGetMediaPropertiesAsync().GetAwaiter().GetResult(); " +
"    if ($info.Title -ne '') { " +
"      $title = if (info.Artist -ne '') info.Artist + ' - ' + info.Title else info.Title }; " +
"    } " +
"  } " +
"} catch {}; " +
"if ($title -eq '') { " +
"  $p = Get-Process | Where-Object { \(_.MainWindowTitle -ne '' -and\)_.ProcessName -match 'Spotify|YandexMusic|AIMP|foobar2000|vlc|Music|chrome|msedge|opera|yandex|firefox|brave' } | Select-Object -First 1; " +
"  if (p -ne null) { title = p.MainWindowTitle; } " +
"}; " +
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
&& !line.contains("Exception")
&& !line.contains("Add-Type")) {
return line;
}
}
}
} catch (Exception ignored) {}
return "";
}
// ==================== СИСТЕМА ПРОФИЛЕЙ КОНФИГОВ ====================
private static File getProfileFile(int idx) {
return new File(PROFILES_DIR, PROFILE_NAMES[idx].toLowerCase() + ".json");
}
public static void saveConfig(int profileIdx) {
try (FileWriter writer = new FileWriter(getProfileFile(profileIdx))) {
GSON.toJson(cfg, writer);
} catch (Exception ignored) {}
}
public static void loadConfig(int profileIdx) {
File f = getProfileFile(profileIdx);
if (!f.exists()) {
saveConfig(profileIdx);
return;
}
try (FileReader reader = new FileReader(f)) {
ModConfig loaded = GSON.fromJson(reader, ModConfig.class);
if (loaded != null) cfg = loaded;
} catch (Exception ignored) {}
}
// ==================== ГЛАВНОЕ МЕНЮ + ПРИВЕТСТВИЕ ЮЗЕРА ====================
public static class ModernTitleScreen extends Screen {
private final Random rand = new Random();
private float[] pX, pY, pVX, pVY;
public ModernTitleScreen() {
super(Text.literal("SunVisuals 4.5"));
}
@Override
public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
int w = this.width, h = this.height, accent = getAccentColor();
renderAnimatedBackground(ctx, w, h, accent);
long elapsed = System.currentTimeMillis() - bootTime;
if (elapsed < 6000) {
String userName = (this.client != null && this.client.getSession() != null) ? this.client.getSession().getUsername() : "Юзер";
String greet = "Здравствуйте, §l" + userName + "§r!  §7•  Профиль: " + PROFILE_NAMES[activeProfile] + "  •  UID #" + String.format("%04d", cfg.uid);
int gw = this.textRenderer.getWidth(greet) + 24;
int gx = (w - gw) / 2, gy = 14;
drawRoundedBox(ctx, gx - 1, gy - 1, gw + 2, 24, 11, (accent & 0x00FFFFFF) | 0x66000000);
drawRoundedBox(ctx, gx, gy, gw, 22, 10, 0xE6101119);
drawStyledText(ctx, this.client, greet, w / 2, gy + 7, 0xFFFFFFFF, true);
}
int centerX = w / 2, topY = h / 2 - 95;
drawSunEmblem(ctx, centerX - 20, topY - 44, 40, accent);
drawStyledText(ctx, this.client, "§lSUN VISUALS", centerX, topY + 8, 0xFFFFFFFF, true);
drawStyledText(ctx, this.client, "§7v4.5 Ultimate • 1.21.11 Fabric", centerX, topY + 20, accent, true);
int btnW = 185, btnH = 24, btnX = centerX - btnW / 2, btnY = topY + 42;
drawMenuButton(ctx, btnX, btnY, btnW, btnH, "Одиночная игра", mouseX, mouseY, accent);
drawMenuButton(ctx, btnX, btnY + 30, btnW, btnH, "Сетевая игра", mouseX, mouseY, accent);
drawMenuButton(ctx, btnX, btnY + 60, btnW, btnH, "Настройки", mouseX, mouseY, accent);
drawMenuButton(ctx, btnX, btnY + 90, btnW, btnH, "Выйти из игры", mouseX, mouseY, accent);
drawMenuButton(ctx, 12, h - 32, 175, 22, "Фон: " + BG_NAMES[cfg.bgIndex], mouseX, mouseY, accent);
drawMenuButton(ctx, w - 187, h - 32, 175, 22, "Цвет: " + (cfg.themeMode == 2 ? "Rainbow" : (cfg.themeMode == 1 ? "Custom" : PRESET_NAMES[cfg.presetIndex])), mouseX, mouseY, accent);
}
private void drawMenuButton(DrawContext ctx, int x, int y, int w, int h, String text, int mx, int my, int accent) {
boolean hovered = mx >= x && mx <= x + w && my >= y && my <= y + h;
drawRoundedBox(ctx, x, y, w, h, 8, hovered ? 0xE81C1D2A : 0xB80E0F15);
if (hovered) ctx.fill(x + 8, y + h - 1, x + w - 8, y + h, accent);
drawStyledText(ctx, this.client, text, x + w / 2, y + (h - 8) / 2, hovered ? accent : 0xFFE2E8F0, true);
}
private void renderAnimatedBackground(DrawContext ctx, int w, int h, int accent) {
ctx.fill(0, 0, w, h, 0xFF08080D);
long t = System.currentTimeMillis();
switch (cfg.bgIndex) {
case 0 -> {
int count = 38;
if (pX == null || pX.length != count) {
pX = new float[count]; pY = new float[count]; pVX = new float[count]; pVY = new float[count];
for (int i = 0; i < count; i++) {
pX[i] = rand.nextFloat() * Math.max(1, w); pY[i] = rand.nextFloat() * Math.max(1, h);
pVX[i] = (rand.nextFloat() - 0.5f) * 1.1f; pVY[i] = (rand.nextFloat() - 0.5f) * 1.1f;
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
ctx.fill(x1 + ((int) pX[j] - x1) * s / Math.max(1, steps), y1 + ((int) pY[j] - y1) * s / Math.max(1, steps),
x1 + ((int) pX[j] - x1) * s / Math.max(1, steps) + 1, y1 + ((int) pY[j] - y1) * s / Math.max(1, steps) + 1, (accent & 0x00FFFFFF) | 0x38000000);
}
}
}
}
}
case 1 -> {
for (int y = 0; y < h; y += 4) ctx.fill(0, y, w, y + 4, ((int) (((float) y / Math.max(1, h)) * 70) << 24) | (accent & 0x00FFFFFF));
for (int i = 0; i < 45; i++) {
int ex = (i * 83 + (int) (Math.sin(t / 600.0 + i) * 18)) % Math.max(1, w);
if (ex < 0) ex += w;
ctx.fill(ex, h - ((i * 47 + (int) (t / 22)) % Math.max(1, h)), ex + 2, h - ((i * 47 + (int) (t / 22)) % Math.max(1, h)) + 2, accent);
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
double angle = i * 2.39996, progress = ((t * 0.04 + i * 19) % 260) / 260.0;
int sx = cx + (int) (Math.cos(angle) * progress * cx * 1.2), sy = cy + (int) (Math.sin(angle) * progress * cy * 1.2);
int size = progress > 0.65 ? 2 : 1;
ctx.fill(sx, sy, sx + size, sy + size, (i % 4 == 0) ? accent : 0xAAFFFFFF);
}
}
default -> {
int gridColor = (accent & 0x00FFFFFF) | 0x22000000, offset = (int) ((t / 35) % 28);
for (int x = offset; x < w; x += 28) ctx.fill(x, 0, x + 1, h, gridColor);
for (int y = offset; y < h; y += 28) ctx.fill(0, y, w, y + 1, gridColor);
}
}
}
@Override
public boolean mouseClicked(Click click, boolean doubled) {
if (click.button() != 0) return super.mouseClicked(click, doubled);
double mx = click.x(), my = click.y();
int w = this.width, h = this.height, btnW = 185, btnH = 24, btnX = w / 2 - btnW / 2, btnY = h / 2 - 95 + 42;
if (inBox(mx, my, btnX, btnY, btnW, btnH)) { this.client.setScreen(new SelectWorldScreen(this)); return true; }
if (inBox(mx, my, btnX, btnY + 30, btnW, btnH)) { this.client.setScreen(new MultiplayerScreen(this)); return true; }
if (inBox(mx, my, btnX, btnY + 60, btnW, btnH)) { this.client.setScreen(new OptionsScreen(this, this.client.options)); return true; }
if (inBox(mx, my, btnX, btnY + 90, btnW, btnH)) { this.client.scheduleStop(); return true; }
if (inBox(mx, my, 12, h - 32, 175, 22)) { cfg.bgIndex = (cfg.bgIndex + 1) % BG_NAMES.length; saveConfig(activeProfile); return true; }
if (inBox(mx, my, w - 187, h - 32, 175, 22)) {
if (cfg.themeMode == 0) { cfg.presetIndex++; if (cfg.presetIndex >= PRESET_NAMES.length) { cfg.presetIndex = 0; cfg.themeMode = 2; } }
else cfg.themeMode = 0;
saveConfig(activeProfile); return true;
}
return super.mouseClicked(click, doubled);
}
private boolean inBox(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx <= x + w && my >= y && my <= y + h; }
}
// ==================== КВАДРАТНЫЙ CLICKGUI 4.5 (С СИСТЕМОЙ КОНФИГОВ И ДЕТАЛЬНЫМИ НАСТРОЙКАМИ) ====================
public static class ClickGuiScreen extends Screen {
private int activeTab = 0;
private static final String[] TABS = {"Визуалы HUD", "Мир и Бой", "Косметика", "Звуки", "Misc & Боты", "Конфиги", "Темы и UI"};
private static final String[] TAB_GROUPS = {"ОСНОВНЫЕ", "ОСНОВНЫЕ", "ПЕРСОНАЖ", "ПЕРСОНАЖ", "АВТОМАТИЗАЦИЯ", "СИСТЕМА", "СИСТЕМА"};
private String searchQuery = "";
private boolean typingSearch = false;
private boolean editingAutoGg = false;
private int pageOffset = 0;
private boolean draggingHud = false;
private boolean draggingKeys = false;
private int dragOffsetX = 0;
private int dragOffsetY = 0;
public ClickGuiScreen() {
super(Text.literal("SunVisuals 4.5 ClickGUI"));
}
@Override
public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
int accent = getAccentColor();
int w = 445;
int h = 315;
int x = (this.width - w) / 2;
int y = (this.height - h) / 2;
drawRoundedBox(ctx, x - 2, y - 2, w + 4, h + 4, 15, (accent & 0x00FFFFFF) | 0x44000000);
drawRoundedBox(ctx, x, y, w, h, 13, 0xF2111218);
int sideW = 120;
drawRoundedBox(ctx, x + 5, y + 5, sideW, h - 10, 10, 0xFF16171F);
drawSunEmblem(ctx, x + 13, y + 13, 18, accent);
drawStyledText(ctx, this.client, "§lSunVisuals", x + 36, y + 17, 0xFFFFFFFF, false);
int searchY = y + 36;
drawRoundedBox(ctx, x + 11, searchY, sideW - 12, 18, 6, typingSearch ? 0xFF232533 : 0xFF1D1E28);
String sText = searchQuery.isEmpty() ? (typingSearch ? "§f|" : "§7Поиск...") : "§f" + searchQuery + (typingSearch ? "|" : "");
drawStyledText(ctx, this.client, sText, x + 17, searchY + 5, 0xFFCBD5E1, false);
int curY = y + 60;
String lastGroup = "";
for (int i = 0; i < TABS.length; i++) {
if (!TAB_GROUPS[i].equals(lastGroup)) {
lastGroup = TAB_GROUPS[i];
drawStyledText(ctx, this.client, "§8" + lastGroup, x + 14, curY, 0xFF64748B, false);
curY += 10;
}
boolean selected = (activeTab == i && searchQuery.isEmpty());
boolean hovered = inBox(mouseX, mouseY, x + 10, curY, sideW - 10, 18);
if (selected || hovered) {
drawRoundedBox(ctx, x + 10, curY, sideW - 10, 18, 6, selected ? 0xFF232533 : 0xFF1B1D27);
}
if (selected) ctx.fill(x + 10, curY + 3, x + 12, curY + 15, accent);
drawStyledText(ctx, this.client, TABS[i], x + 18, curY + 5, selected ? accent : 0xFFCBD5E1, false);
curY += 20;
}
int profY = y + h - 34;
drawRoundedBox(ctx, x + 10, profY, sideW - 10, 24, 7, 0xFF1B1C26);
drawSunEmblem(ctx, x + 14, profY + 3, 18, accent);
String pName = (this.client != null && this.client.player != null) ? this.client.player.getName().getString() : "Player";
drawStyledText(ctx, this.client, "§f" + this.textRenderer.trimToWidth(pName, 62), x + 36, profY + 4, 0xFFFFFFFF, false);
drawStyledText(ctx, this.client, "§7UID: §f#" + String.format("%04d", cfg.uid), x + 36, profY + 14, accent, false);
int contentX = x + sideW + 16;
int contentY = y + 14;
int contentW = w - sideW - 26;
String crumb = searchQuery.isEmpty() ? ("Главная  §8>  §f" + TABS[activeTab] + (pageOffset > 0 ? " §7(Стр. 2)" : "")) : ("Поиск  §8>  §f" + searchQuery);
drawStyledText(ctx, this.client, crumb, contentX, contentY + 2, 0xFFCBD5E1, false);
// Кнопка переключения страницы (Стр. 1 / Стр. 2) для вкладок с большим числом функций
if (searchQuery.isEmpty() && (activeTab == 0 || activeTab == 1 || activeTab == 4)) {
int pgX = contentX + contentW - 116;
drawRoundedBox(ctx, pgX, contentY - 2, 56, 16, 7, 0xFF1D1E29);
drawStyledText(ctx, this.client, pageOffset == 0 ? "§fСтр 1 ->" : "§f<- Стр 2", pgX + 28, contentY + 2, accent, true);
}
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
drawRoundedBox(ctx, contentX, cardY, contentW, cardH, 9, 0xFF15161E);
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
if ("armor".contains(q)) { drawToggleRow(ctx, innerX, rowY, innerW, "Armor HUD", cfg.armorHud, mouseX, mouseY, accent); rowY += 26; }
if ("potion".contains(q)) { drawToggleRow(ctx, innerX, rowY, innerW, "Potion HUD", cfg.potionHud, mouseX, mouseY, accent); rowY += 26; }
if ("esp".contains(q)) { drawToggleRow(ctx, innerX, rowY, innerW, "Entity ESP", cfg.entityEsp, mouseX, mouseY, accent); rowY += 26; }
if ("sprint".contains(q)) { drawToggleRow(ctx, innerX, rowY, innerW, "AutoSprint", cfg.autoSprint, mouseX, mouseY, accent); rowY += 26; }
} else {
switch (activeTab) {
case 0 -> { // Визуалы HUD (2 страницы настроек для всех функций)
if (pageOffset == 0) {
drawToggleRow(ctx, innerX, rowY, innerW, "Target HUD (Перетаскиваемый)", cfg.targetHud, mouseX, mouseY, accent);
drawToggleRow(ctx, innerX, rowY + 26, innerW, "Target HUD: Показывать броню (AP)", cfg.targetHudArmor, mouseX, mouseY, accent);
drawToggleRow(ctx, innerX, rowY + 52, innerW, "Dynamic Island (Универсальный плеер)", cfg.dynamicIsland, mouseX, mouseY, accent);
drawToggleRow(ctx, innerX, rowY + 78, innerW, "Dynamic Island: Показывать пинг", cfg.islandShowPing, mouseX, mouseY, accent);
drawToggleRow(ctx, innerX, rowY + 104, innerW, "Keystrokes (WASD + Space)", cfg.keystrokes, mouseX, mouseY, accent);
drawToggleRow(ctx, innerX, rowY + 130, innerW, "Keystrokes: Показывать LMB/RMB CPS", cfg.keystrokesCps, mouseX, mouseY, accent);
drawToggleRow(ctx, innerX, rowY + 156, innerW, "Watermark (Водяной знак сверху слева)", cfg.watermark, mouseX, mouseY, accent);
drawToggleRow(ctx, innerX, rowY + 182, innerW, "Координаты XYZ (Снизу слева)", cfg.coordsHud, mouseX, mouseY, accent);
} else {
drawToggleRow(ctx, innerX, rowY, innerW, "Счётчик CPS (Снизу слева)", cfg.cpsCounter, mouseX, mouseY, accent);
drawToggleRow(ctx, innerX, rowY + 26, innerW, "Живой график FPS (Справа сверху)", cfg.fpsGraph, mouseX, mouseY, accent);
drawToggleRow(ctx, innerX, rowY + 52, innerW, "Armor HUD (Броня над хотбаром)", cfg.armorHud, mouseX, mouseY, accent);
drawToggleRow(ctx, innerX, rowY + 78, innerW, "Potion HUD (Таймер зелий справа)", cfg.potionHud, mouseX, mouseY, accent);
drawToggleRow(ctx, innerX, rowY + 104, innerW, "Кастомный прицел", cfg.customCrosshair, mouseX, mouseY, accent);
drawSliderRow(ctx, innerX, rowY + 130, innerW, "Длина линий прицела", cfg.crosshairSize + " px", (cfg.crosshairSize - 2) / 10.0f, accent);
drawSliderRow(ctx, innerX, rowY + 162, innerW, "Отступ центра прицела (Gap)", cfg.crosshairGap + " px", (cfg.crosshairGap - 1) / 8.0f, accent);
}
}
case 1 -> { // Мир и Бой (2 страницы настроек для всех функций)
if (pageOffset == 0) {
drawCycleRow(ctx, innerX, rowY, innerW, "Kill Effect (15 видов)", KILL_EFFECT_NAMES[cfg.killEffectType], mouseX, mouseY, accent);
drawSliderRow(ctx, innerX, rowY + 26, innerW, "Размер Kill Effect", String.format("%.1fx", cfg.killEffectScale), (cfg.killEffectScale - 0.5f) / 1.5f, accent);
drawToggleRow(ctx, innerX, rowY + 58, innerW, "Jump Circles (3D-кольца прыжка)", cfg.jumpCircles, mouseX, mouseY, accent);
drawSliderRow(ctx, innerX, rowY + 84, innerW, "Радиус колец прыжка", String.format("%.1f м", cfg.jumpCircleRadius), (cfg.jumpCircleRadius - 0.6f) / 1.8f, accent);
drawToggleRow(ctx, innerX, rowY + 116, innerW, "Neon Trails (Неоновый шлейф)", cfg.playerTrails, mouseX, mouseY, accent);
drawSliderRow(ctx, innerX, rowY + 142, innerW, "Длина шлейфа (мс)", cfg.trailLengthMs + " ms", (cfg.trailLengthMs - 250) / 1250.0f, accent);
drawToggleRow(ctx, innerX, rowY + 174, innerW, "Fullbright (Максимальная яркость)", cfg.fullbright, mouseX, mouseY, accent);
} else {
drawToggleRow(ctx, innerX, rowY, innerW, "Hit Particles (Частицы при ударе)", cfg.hitParticles, mouseX, mouseY, accent);
drawSliderRow(ctx, innerX, rowY + 26, innerW, "Количество частиц удара", String.valueOf(cfg.particleCount), (cfg.particleCount - 4) / 28.0f, accent);
drawToggleRow(ctx, innerX, rowY + 58, innerW, "Entity ESP (Подсветка рамок мобов/игроков)", cfg.entityEsp, mouseX, mouseY, accent);
drawToggleRow(ctx, innerX, rowY + 84, innerW, "Item ESP (Подсветка выброшенных предметов)", cfg.itemEsp, mouseX, mouseY, accent);
drawToggleRow(ctx, innerX, rowY + 110, innerW, "Block Outline (Неоновая обводка блока)", cfg.blockOutline, mouseX, mouseY, accent);
drawToggleRow(ctx, innerX, rowY + 136, innerW, "Damage Flash (Вспышка рамок при ударе)", cfg.damageFlash, mouseX, mouseY, accent);
drawToggleRow(ctx, innerX, rowY + 162, innerW, "Motion Lines (Линии скорости при беге)", cfg.motionLines, mouseX, mouseY, accent);
}
}
case 2 -> { // Косметика + Стив
drawToggleRow(ctx, innerX, rowY, innerW, "Косметика на игроке (Вкл / Выкл)", cfg.cosmeticsEnabled, mouseX, mouseY, accent);
drawCycleRow(ctx, innerX, rowY + 26, innerW, "Шляпы (5 видов)", HAT_NAMES[cfg.hatType], mouseX, mouseY, accent);
drawCycleRow(ctx, innerX, rowY + 52, innerW, "Крылья (5 видов)", WING_NAMES[cfg.wingType], mouseX, mouseY, accent);
drawCycleRow(ctx, innerX, rowY + 78, innerW, "Плащи с лого (5 видов)", CAPE_NAMES[cfg.capeType], mouseX, mouseY, accent);
drawSliderRow(ctx, innerX, rowY + 104, innerW, "Масштаб косметики", String.format("%.1fx", cfg.cosmeticScale), (cfg.cosmeticScale - 0.6f) / 0.8f, accent);
int prevY = rowY + 134;
drawRoundedBox(ctx, innerX, prevY, innerW, 88, 8, 0xFF101118);
drawStyledText(ctx, this.client, "§7Стив (Превью):", innerX + 8, prevY + 7, 0xFF94A3B8, false);
drawStyledText(ctx, this.client, cfg.cosmeticsEnabled ? "§aАктивно" : "§cВыключено", innerX + 8, prevY + 19, accent, false);
drawStyledText(ctx, this.client, "§8Жми F5 в игре", innerX + 8, prevY + 72, 0xFF64748B, false);
drawStevePreview(ctx, innerX + innerW / 2 + 25, prevY + 15, accent);
}
case 3 -> { // Звуки (Встроенные + Custom WAV + настройка тона Pitch)
drawCycleRow(ctx, innerX, rowY, innerW, "Звук попадания", HIT_SOUNDS[cfg.hitSoundType], mouseX, mouseY, accent);
drawSliderRow(ctx, innerX, rowY + 26, innerW, "Тон звука удара (Pitch)", String.format("%.2f", cfg.hitSoundPitch), (cfg.hitSoundPitch - 0.5f) / 1.5f, accent);
drawCycleRow(ctx, innerX, rowY + 58, innerW, "Звук убийства", KILL_SOUNDS[cfg.killSoundType], mouseX, mouseY, accent);
drawSliderRow(ctx, innerX, rowY + 84, innerW, "Тон звука килла (Pitch)", String.format("%.2f", cfg.killSoundPitch), (cfg.killSoundPitch - 0.5f) / 1.5f, accent);
drawCycleRow(ctx, innerX, rowY + 116, innerW, "Тест звука удара / килла", "§e[ЛКМ Удар | ПКМ Килл]", mouseX, mouseY, accent);
drawCycleRow(ctx, innerX, rowY + 142, innerW, "Папка для hit.wav / kill.wav", "§b[Открыть папку]", mouseX, mouseY, accent);
}
case 4 -> { // Misc & Боты (2 страницы)
if (pageOffset == 0) {
drawCycleRow(ctx, innerX, rowY, innerW, "AI-Питомец при киле", AI_PET_NAMES[cfg.aiPetType], mouseX, mouseY, accent);
drawToggleRow(ctx, innerX, rowY + 26, innerW, "AutoGG (ЛКМ Вкл/Выкл, ПКМ Текст)", cfg.autoGgEnabled, mouseX, mouseY, accent);
int ggBoxY = rowY + 52;
drawRoundedBox(ctx, innerX, ggBoxY, innerW, 22, 6, editingAutoGg ? 0xFF232533 : 0xFF191B26);
String ggDisplay = "§7Текст AutoGG: §f" + cfg.autoGgText + (editingAutoGg ? "§a|" : " §8(ПКМ сверху)");
drawStyledText(ctx, this.client, ggDisplay, innerX + 8, ggBoxY + 7, 0xFFE2E8F0, false);
drawToggleRow(ctx, innerX, rowY + 80, innerW, "AutoSprint (Автоматический бег)", cfg.autoSprint, mouseX, mouseY, accent);
drawToggleRow(ctx, innerX, rowY + 106, innerW, "AutoRespawn (Мгновенное возрождение)", cfg.autoRespawn, mouseX, mouseY, accent);
drawToggleRow(ctx, innerX, rowY + 132, innerW, "AntiAFK (Авто-взмах рукой против кика)", cfg.antiAfk, mouseX, mouseY, accent);
drawToggleRow(ctx, innerX, rowY + 158, innerW, "Лог киллов в локальный чат", cfg.killChatLog, mouseX, mouseY, accent);
} else {
drawToggleRow(ctx, innerX, rowY, innerW, "Оптимизация частиц (FPS Boost)", cfg.optimizeParticles, mouseX, mouseY, accent);
drawToggleRow(ctx, innerX, rowY + 26, innerW, "Авто-очистка памяти (Auto GC)", cfg.autoGc, mouseX, mouseY, accent);
drawCycleRow(ctx, innerX, rowY + 52, innerW, "Очистить память JVM сейчас", "§b[GC Clean]", mouseX, mouseY, accent);
drawCycleRow(ctx, innerX, rowY + 78, innerW, "Сбросить позиции HUD на центр", "§e[Reset Pos]", mouseX, mouseY, accent);
}
}
case 5 -> { // Система конфигов (5 слотов профилей!)
drawStyledText(ctx, this.client, "§7Выбери слот профиля конфига:", innerX + 2, rowY, 0xFF94A3B8, false);
for (int p = 0; p < PROFILE_NAMES.length; p++) {
int py = rowY + 16 + p * 25;
boolean isCur = (activeProfile == p);
drawCycleRow(ctx, innerX, py, innerW, "Профиль #" + (p + 1) + ": " + PROFILE_NAMES[p], isCur ? "§a[Активен]" : "§7[Загрузить]", mouseX, mouseY, accent);
}
drawCycleRow(ctx, innerX, rowY + 148, innerW, "Сохранить текущий конфиг", "§a[Save JSON]", mouseX, mouseY, accent);
drawCycleRow(ctx, innerX, rowY + 174, innerW, "Открыть папку с конфигами", "§b[Open Folder]", mouseX, mouseY, accent);
}
case 6 -> { // Темы и UI
String modeLabel = cfg.themeMode == 2 ? "Rainbow RGB" : (cfg.themeMode == 1 ? "Свой цвет (Hue)" : PRESET_NAMES[cfg.presetIndex]);
drawCycleRow(ctx, innerX, rowY, innerW, "Режим цвета", modeLabel, mouseX, mouseY, accent);
drawSliderRow(ctx, innerX, rowY + 26, innerW, "Свой оттенок цвета (Hue)", (int) (cfg.customHue * 360) + "°", cfg.customHue, accent);
drawCycleRow(ctx, innerX, rowY + 58, innerW, "Фон главного меню", BG_NAMES[cfg.bgIndex], mouseX, mouseY, accent);
drawToggleRow(ctx, innerX, rowY + 84, innerW, "Кастомный сглаженный шрифт", cfg.sleekFont, mouseX, mouseY, accent);
drawToggleRow(ctx, innerX, rowY + 110, innerW, "Кастомное главное меню", cfg.customMenu, mouseX, mouseY, accent);
drawCycleRow(ctx, innerX, rowY + 136, innerW, "Сменить UID профиля", "#" + String.format("%04d", cfg.uid), mouseX, mouseY, accent);
}
}
}
super.render(ctx, mouseX, mouseY, delta);
}
private void drawToggleRow(DrawContext ctx, int x, int y, int w, String label, boolean state, int mx, int my, int accent) {
boolean hovered = inBox(mx, my, x, y, w, 21);
if (hovered) drawRoundedBox(ctx, x - 4, y - 1, w + 8, 23, 6, 0xFF1C1E29);
drawStyledText(ctx, this.client, label, x + 2, y + 6, 0xFFE2E8F0, false);
int boxSize = 13;
int bx = x + w - boxSize - 2;
int by = y + 4;
drawRoundedBox(ctx, bx, by, boxSize, boxSize, 4, state ? accent : 0xFF262837);
if (state) drawStyledText(ctx, this.client, "§0✓", bx + 6, by + 2, 0xFF000000, true);
}
private void drawCycleRow(DrawContext ctx, int x, int y, int w, String label, String val, int mx, int my, int accent) {
boolean hovered = inBox(mx, my, x, y, w, 21);
if (hovered) drawRoundedBox(ctx, x - 4, y - 1, w + 8, 23, 6, 0xFF1C1E29);
drawStyledText(ctx, this.client, label, x + 2, y + 6, 0xFFE2E8F0, false);
int vw = this.textRenderer.getWidth(val);
drawStyledText(ctx, this.client, val, x + w - vw - 2, y + 6, accent, false);
}
private void drawSliderRow(DrawContext ctx, int x, int y, int w, String label, String valText, float ratio, int accent) {
ratio = MathHelper.clamp(ratio, 0.0f, 1.0f);
drawStyledText(ctx, this.client, label, x + 2, y + 2, 0xFFE2E8F0, false);
int vw = this.textRenderer.getWidth(valText);
drawStyledText(ctx, this.client, valText, x + w - vw - 2, y + 2, 0xFFCBD5E1, false);
int barY = y + 16;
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
int w = 445, h = 315;
int x = (this.width - w) / 2, y = (this.height - h) / 2;
int sideW = 120;
int contentX = x + sideW + 16, contentY = y + 14, contentW = w - sideW - 26;
int innerX = contentX + 10, innerW = contentW - 20, rowY = contentY + 26 + 10;
if (btn == 1) {
if (activeTab == 3 && searchQuery.isEmpty() && inBox(mx, my, innerX, rowY + 116, innerW, 22)) {
playKillSound(this.client); return true;
}
if (activeTab == 4 && pageOffset == 0 && searchQuery.isEmpty()) {
if (inBox(mx, my, innerX, rowY + 26, innerW, 22) || inBox(mx, my, innerX, rowY + 52, innerW, 22)) {
editingAutoGg = true; typingSearch = false; return true;
}
}
}
if (btn == 0) {
editingAutoGg = false;
if (cfg.targetHud && inBox(mx, my, cfg.hudX, cfg.hudY, 152, 46)) {
draggingHud = true; dragOffsetX = (int) mx - cfg.hudX; dragOffsetY = (int) my - cfg.hudY; return true;
}
if (cfg.keystrokes && inBox(mx, my, cfg.keysX, cfg.keysY, 72, 82)) {
draggingKeys = true; dragOffsetX = (int) mx - cfg.keysX; dragOffsetY = (int) my - cfg.keysY; return true;
}
if (inBox(mx, my, x + 11, y + 36, sideW - 12, 18)) { typingSearch = true; return true; }
else typingSearch = false;
int curY = y + 60;
String lastGroup = "";
for (int i = 0; i < TABS.length; i++) {
if (!TAB_GROUPS[i].equals(lastGroup)) { lastGroup = TAB_GROUPS[i]; curY += 10; }
if (inBox(mx, my, x + 10, curY, sideW - 10, 18)) {
activeTab = i; searchQuery = ""; pageOffset = 0; return true;
}
curY += 20;
}
if (inBox(mx, my, x + 10, y + h - 34, sideW - 10, 24)) {
cfg.uid = (cfg.uid % 9999) + 1; saveConfig(activeProfile); return true;
}
// Кнопка Стр 1 / Стр 2
if (searchQuery.isEmpty() && (activeTab == 0 || activeTab == 1 || activeTab == 4)) {
int pgX = contentX + contentW - 116;
if (inBox(mx, my, pgX, contentY - 2, 56, 16)) {
pageOffset = (pageOffset == 0) ? 1 : 0; return true;
}
}
int pillX = contentX + contentW - 54;
if (inBox(mx, my, pillX, contentY - 2, 54, 16)) {
if (mx < pillX + 14) { cfg.themeMode = 0; cfg.presetIndex = 0; }
else if (mx < pillX + 27) { cfg.themeMode = 0; cfg.presetIndex = 1; }
else if (mx < pillX + 40) { cfg.themeMode = 0; cfg.presetIndex = 2; }
else cfg.themeMode = 2;
saveConfig(activeProfile); return true;
}
