package com.sunvisuals;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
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
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.awt.Color;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Random;

public class SunVisualsClient implements ClientModInitializer {
    public static class ModConfig {
        public boolean targetHud = true;
        public boolean dynamicIsland = true;
        public boolean jumpParticles = true;
        public boolean playerTrails = true;
        public boolean hitParticles = true;
        public boolean fullbright = false;
        public boolean customMenu = true;
        public boolean customLoading = true;
        public boolean sleekFont = true;
        public boolean optimizeParticles = false;

        public int hatType = 1;
        public int wingType = 1;
        public int capeType = 1;

        public int hitSoundType = 1;
        public int killSoundType = 1;

        public int themeIndex = 0;
        public int bgIndex = 0;
        public int hudX = 25;
        public int hudY = 55;
    }

    public static ModConfig cfg = new ModConfig();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File CONFIG_FILE = new File(FabricLoader.getInstance().getConfigDir().toFile(), "sunvisuals.json");

    public static final String[] HAT_NAMES = {"Выкл", "China Hat", "Neon Halo", "Sun Crown", "Cyber Horns", "Orbit Spheres"};
    public static final String[] WING_NAMES = {"Выкл", "Angel Wings", "Demon Wings", "Cyber Neon", "Butterfly", "Sun Blades"};
    public static final String[] CAPE_NAMES = {"Выкл", "Sun Logo Cape", "Sunset Grad", "Matrix Stream", "Cyber Grid", "Minimal Silk"};
    public static final String[] HIT_SOUNDS = {"Выкл", "Bell Ding", "XP Orb", "Crystal Note", "Pop Hit"};
    public static final String[] KILL_SOUNDS = {"Выкл", "Thunder Strike", "Level Up", "Anvil Smash", "Dragon Roar"};
    public static final String[] THEME_NAMES = {"Sun Gold", "Neon Purple", "Cyber Cyan", "Crimson", "Snow White", "Rainbow RGB"};
    public static final String[] BG_NAMES = {"Паутина частиц", "Солнечные искры", "Неоновые волны", "Звёздный варп", "Тёмный неон"};

    public static LivingEntity currentTarget = null;
    public static long lastHitTime = 0;
    public static String currentTrack = "";
    private static float islandAnimWidth = 155f;
    private static boolean wasOnGround = true;

    private static KeyBinding openGuiKey;
    private static boolean rightShiftWasDown = false;

    private static final String[] LOADING_ASCII_SUN = {
            "                    X:+                    ",
            "           :;      +X:+;    :;             ",
            "            ;x    XXx;xx   :+:             ",
            "     x++     ::   X;::;+  :::      X+X     ",
            "     x:;x;X  :+;  X;::;+  +;   XXXx:;x     ",
            "      :+:;;+X :::         :  X+;::;X;      ",
            "      X;;:::x                Xx::;;X       ",
            "::     XX;+X   X++++xxx+++xxxX X+X    ::;: ",
            "::+;:::     X+;+++;::::::.:x+;X   :;+:;;   ",
            "     :;;:  X+::::::::.::::;;;;$  :;:       ",
            "    x      X+:::::::::::: +;;;X      XX    ",
            "XXXXXX;;;;X  Xx:::::::::::::+;;+X  X;;;;;XXXXX",
            "X++++;:::;X  $X:::::::::::::+;;+X  X;::;;;;;:X",
            "   Xxxx+X  X+.::::::::::::+;;+x  ++xx+X :: ",
            "           X+:::::::::::::+;;;X  ::        ",
            "    ::x+:  X+.::::::::;;;;+;+X   ::;+: :   ",
            ":+X; :   X  x:;;;;;;:::;;:+$   X+X     ;x;:",
            "::    Xx;;:XX                X+::;+X       ",
            "     ;++;::;+  :          :: X;;::+X       ",
            "    +x;:+:;X  :+: X;::;x  ;+: X+x+:+X      ",
            "    x:X+     :+:  x;::;x  :::    ;x;;$     ",
            "             ;    Xx;:+X    ;;             ",
            "            ++:   :x;x+     :+:            ",
            "            ::     +:x                     "
    };

    @Override
    public void onInitializeClient() {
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
                    currentTrack = fetchWindowsMediaTitle();
                    Thread.sleep(2000);
                } catch (Exception ignored) {}
            }
        }, "SunVisuals-MediaPoller");
        mediaThread.setDaemon(true);
        mediaThread.start();

        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (cfg.customMenu && screen instanceof TitleScreen && !(screen instanceof ModernTitleScreen)) {
                client.setScreen(new ModernTitleScreen());
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.world == null) return;

            boolean isRightShiftDown = InputUtil.isKeyPressed(client.getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT);
            boolean keyPressed = openGuiKey.wasPressed() || (isRightShiftDown && !rightShiftWasDown);
            rightShiftWasDown = isRightShiftDown;

            if (keyPressed) {
                if (client.currentScreen instanceof VisualsGuiScreen) {
                    client.setScreen(null);
                    saveConfig();
                } else if (client.currentScreen == null) {
                    client.setScreen(new VisualsGuiScreen());
                }
            }

            if (cfg.fullbright && client.options.getGamma().getValue() < 12.0) {
                client.options.getGamma().setValue(12.0);
            }

            if (cfg.jumpParticles) {
                boolean onGround = client.player.isOnGround();
                if (wasOnGround && !onGround && client.player.getVelocity().y > 0.08) {
                    int pts = cfg.optimizeParticles ? 14 : 28;
                    for (int i = 0; i < pts; i++) {
                        double ang = (Math.PI * 2 * i) / pts;
                        client.world.addParticleClient(ParticleTypes.END_ROD,
                                client.player.getX() + Math.cos(ang) * 0.55,
                                client.player.getY() + 0.08,
                                client.player.getZ() + Math.sin(ang) * 0.55,
                                Math.cos(ang) * 0.06, 0.01, Math.sin(ang) * 0.06);
                    }
                }
                wasOnGround = onGround;
            }

            if (cfg.playerTrails && client.player.getVelocity().horizontalLengthSquared() > 0.0005) {
                client.world.addParticleClient(ParticleTypes.END_ROD,
                        client.player.getX(), client.player.getY() + 0.15, client.player.getZ(),
                        0.0, 0.01, 0.0);
            }
            if (cfg.hatType > 0 && client.player.age % 3 == 0) {
                double ang = client.player.age * 0.35;
                client.world.addParticleClient(ParticleTypes.END_ROD,
                        client.player.getX() + Math.cos(ang) * 0.42,
                        client.player.getY() + 1.95,
                        client.player.getZ() + Math.sin(ang) * 0.42,
                        0.0, 0.0, 0.0);
            }

            if (currentTarget != null) {
                if (!currentTarget.isAlive() || currentTarget.getHealth() <= 0.0f) {
                    playKillSound(client);
                    currentTarget = null;
                } else if (System.currentTimeMillis() - lastHitTime > 4500) {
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
                    int count = cfg.optimizeParticles ? 4 : 12;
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
if (client.player == null) return;
if (cfg.dynamicIsland) {
renderDynamicIsland(drawContext, client);
}
if (cfg.targetHud) {
LivingEntity targetToRender = currentTarget;
if (targetToRender == null && client.currentScreen instanceof VisualsGuiScreen) {
targetToRender = client.player;
}
if (targetToRender != null) {
renderTargetHud(drawContext, client, targetToRender);
}
}
});
}
// Метод для SplashOverlayMixin (настоящий экран загрузки ресурсов)
public static void renderCustomLoadingOverlay(DrawContext ctx, MinecraftClient client) {
if (client == null || client.textRenderer == null) return;
int w = client.getWindow().getScaledWidth();
int h = client.getWindow().getScaledHeight();
int accent = getAccentColor();
ctx.fill(0, 0, w, h, 0xFF08080C);
int centerX = w / 2;
int startY = h / 2 - 115;
for (int i = 0; i < LOADING_ASCII_SUN.length; i++) {
ctx.drawCenteredTextWithShadow(client.textRenderer, LOADING_ASCII_SUN[i], centerX, startY + i * 7, accent);
}
int barW = 190;
int barH = 6;
int barX = centerX - barW / 2;
int barY = startY + LOADING_ASCII_SUN.length * 7 + 16;
ctx.drawCenteredTextWithShadow(client.textRenderer, "§lSUN VISUALS v3.0 §7• Загрузка...", centerX, barY - 14, 0xFFFFFFFF);
drawRoundedBox(ctx, barX, barY, barW, barH, 3, 0xFF1E1F2B);
float anim = (float) ((Math.sin(System.currentTimeMillis() / 240.0) + 1.0) * 0.5);
int sliderW = 70;
int sliderX = barX + (int) ((barW - sliderW) * anim);
drawRoundedBox(ctx, sliderX, barY, sliderW, barH, 3, accent);
}
private static void playHitSound(MinecraftClient client) {
if (client.player == null || cfg.hitSoundType == 0) return;
switch (cfg.hitSoundType) {
case 1 -> client.player.playSound(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), 0.85f, 1.45f);
case 2 -> client.player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.25f);
case 3 -> client.player.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.0f, 1.5f);
case 4 -> client.player.playSound(SoundEvents.ENTITY_ITEM_PICKUP, 0.9f, 1.6f);
}
}
private static void playKillSound(MinecraftClient client) {
if (client.player == null || cfg.killSoundType == 0) return;
switch (cfg.killSoundType) {
case 1 -> client.player.playSound(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 0.55f, 1.3f);
case 2 -> client.player.playSound(SoundEvents.ENTITY_PLAYER_LEVELUP, 0.9f, 1.15f);
case 3 -> client.player.playSound(SoundEvents.BLOCK_ANVIL_LAND, 0.6f, 1.4f);
case 4 -> client.player.playSound(SoundEvents.ENTITY_ENDER_DRAGON_GROWL, 0.5f, 1.35f);
}
}
public static int getAccentColor() {
return switch (cfg.themeIndex) {
case 1 -> 0xFFA855F7;
case 2 -> 0xFF06B6D4;
case 3 -> 0xFFEF4444;
case 4 -> 0xFFF8FAFC;
case 5 -> Color.HSBtoRGB((System.currentTimeMillis() % 4000L) / 4000.0f, 0.78f, 1.0f) | 0xFF000000;
default -> 0xFFFFAA00;
};
}
public static void drawStyledText(DrawContext ctx, MinecraftClient client, String text, int x, int y, int color, boolean centered) {
if (cfg.sleekFont) {
ctx.getMatrices().pushMatrix();
float scale = 0.92f;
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
drawRoundedBox(ctx, x, y, size, size, Math.max(4, size / 4), (accent & 0x00FFFFFF) | 0x33000000);
int pad = Math.max(3, size / 4);
drawRoundedBox(ctx, x + pad, y + pad, size - pad * 2, size - pad * 2, 3, accent);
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
: "SunVisuals  §7|  §f" + fps + " FPS  §7|  §f" + ping + "ms";
int maxTextArea = 175;
int fullTextW = client.textRenderer.getWidth(baseLabel);
int displayAreaW = hasMusic ? Math.min(maxTextArea, Math.max(115, fullTextW + 6)) : fullTextW;
float targetWidth = Math.max(148, displayAreaW + 42);
islandAnimWidth += (targetWidth - islandAnimWidth) * 0.15f;
int w = (int) islandAnimWidth;
int h = 23;
int x = (client.getWindow().getScaledWidth() - w) / 2;
int y = 8;
drawRoundedBox(ctx, x - 1, y - 1, w + 2, h + 2, 10, (accent & 0x00FFFFFF) | 0x55000000);
drawRoundedBox(ctx, x, y, w, h, 9, 0xDC0D0D14);
ctx.fill(x + 12, y, x + w - 12, y + 1, accent);
drawSunEmblem(ctx, x + 5, y + 3, 17, accent);
int textStartX = x + 26;
int textClipW = w - 44;
if (hasMusic) {
ctx.enableScissor(textStartX, y, textStartX + textClipW, y + h);
if (fullTextW > textClipW) {
String scrollStr = baseLabel + "     •     " + baseLabel;
int loopW = client.textRenderer.getWidth(baseLabel + "     •     ");
int offset = (int) ((System.currentTimeMillis() / 32L) % Math.max(1, loopW));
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
int width = 152;
int height = 46;
drawRoundedBox(ctx, cfg.hudX - 1, cfg.hudY - 1, width + 2, height + 2, 9, (accent & 0x00FFFFFF) | 0x66000000);
drawRoundedBox(ctx, cfg.hudX, cfg.hudY, width, height, 8, 0xD8101018);
drawRoundedBox(ctx, cfg.hudX + 6, cfg.hudY + 6, 34, 34, 7, 0xFF1D1E2C);
String name = target.getName().getString();
String initial = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
drawStyledText(ctx, client, initial, cfg.hudX + 23, cfg.hudY + 19, accent, true);
String trimmedName = client.textRenderer.trimToWidth(name, 96);
drawStyledText(ctx, client, trimmedName, cfg.hudX + 46, cfg.hudY + 8, 0xFFFFFFFF, false);
float hp = Math.max(0, target.getHealth());
float maxHp = Math.max(1, target.getMaxHealth());
float ratio = Math.min(1.0f, hp / maxHp);
int barX = cfg.hudX + 46;
int barY = cfg.hudY + 23;
int barWidth = 98;
int barHeight = 13;
drawRoundedBox(ctx, barX, barY, barWidth, barHeight, 5, 0xFF232433);
int fillW = Math.max(6, (int) (barWidth * ratio));
if (hp > 0) {
drawRoundedBox(ctx, barX, barY, fillW, barHeight, 5, accent);
}
String hpText = String.format("%.1f HP", hp);
drawStyledText(ctx, client, hpText, barX + barWidth / 2, barY + 3, 0xFFFFFFFF, true);
}
private static String fetchWindowsMediaTitle() {
String os = System.getProperty("os.name", "").toLowerCase();
if (!os.contains("win")) return "";
try {
ProcessBuilder pb = new ProcessBuilder("powershell", "-NoProfile", "-Command",
"[Console]::OutputEncoding = [System.Text.Encoding]::UTF8; " +
"Get-Process | Where-Object {$.MainWindowTitle -ne ''} | ForEach-Object { " +
"if ($.ProcessName -match 'Spotify|YandexMusic|AIMP|foobar2000|vlc|Music') { $_.MainWindowTitle } " +
"} | Select-Object -First 1");
pb.redirectErrorStream(true);
Process p = pb.start();
try (BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
String line = reader.readLine();
p.waitFor();
if (line != null) {
line = line.trim();
if (!line.isEmpty() && !line.equalsIgnoreCase("Spotify") && !line.equalsIgnoreCase("Spotify Free") && !line.equalsIgnoreCase("Яндекс Музыка")) {
return line;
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
public static class ModernTitleScreen extends Screen {
private final Random rand = new Random();
private float[] pX, pY, pVX, pVY;
public ModernTitleScreen() {
super(Text.literal("SunVisuals Menu"));
}
@Override
public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
int w = this.width;
int h = this.height;
int accent = getAccentColor();
renderAnimatedBackground(ctx, w, h, accent);
int centerX = w / 2;
int topY = h / 2 - 95;
drawSunEmblem(ctx, centerX - 20, topY - 44, 40, accent);
drawStyledText(ctx, this.client, "§lSUN VISUALS", centerX, topY + 8, 0xFFFFFFFF, true);
drawStyledText(ctx, this.client, "§7v3.0 • 1.21.11 Fabric", centerX, topY + 20, accent, true);
int btnW = 185;
int btnH = 24;
int btnX = centerX - btnW / 2;
int btnY = topY + 42;
drawMenuButton(ctx, btnX, btnY, btnW, btnH, "Одиночная игра", mouseX, mouseY, accent);
drawMenuButton(ctx, btnX, btnY + 30, btnW, btnH, "Сетевая игра", mouseX, mouseY, accent);
drawMenuButton(ctx, btnX, btnY + 60, btnW, btnH, "Настройки", mouseX, mouseY, accent);
drawMenuButton(ctx, btnX, btnY + 90, btnW, btnH, "Выйти из игры", mouseX, mouseY, accent);
drawMenuButton(ctx, 12, h - 32, 175, 22, "Фон: " + BG_NAMES[cfg.bgIndex], mouseX, mouseY, accent);
drawMenuButton(ctx, w - 187, h - 32, 175, 22, "Тема: " + THEME_NAMES[cfg.themeIndex], mouseX, mouseY, accent);
}
private void drawMenuButton(DrawContext ctx, int x, int y, int w, int h, String text, int mx, int my, int accent) {
boolean hovered = mx >= x && mx <= x + w && my >= y && my <= y + h;
drawRoundedBox(ctx, x, y, w, h, 8, hovered ? 0xE81C1D2A : 0xB80E0F15);
if (hovered) {
ctx.fill(x + 8, y + h - 1, x + w - 8, y + h, accent);
}
drawStyledText(ctx, this.client, text, x + w / 2, y + (h - 8) / 2, hovered ? accent : 0xFFE2E8F0, true);
}
private void renderAnimatedBackground(DrawContext ctx, int w, int h, int accent) {
ctx.fill(0, 0, w, h, 0xFF08080D);
long t = System.currentTimeMillis();
switch (cfg.bgIndex) {
case 0 -> {
int count = 38;
if (pX == null || pX.length != count) {
pX = new float[count];
pY = new float[count];
pVX = new float[count];
pVY = new float[count];
for (int i = 0; i < count; i++) {
pX[i] = rand.nextFloat() * Math.max(1, w);
pY[i] = rand.nextFloat() * Math.max(1, h);
pVX[i] = (rand.nextFloat() - 0.5f) * 1.1f;
pVY[i] = (rand.nextFloat() - 0.5f) * 1.1f;
}
}
for (int i = 0; i < count; i++) {
pX[i] += pVX[i];
pY[i] += pVY[i];
if (pX[i] < 0 || pX[i] > w) pVX[i] = -pVX[i];
if (pY[i] < 0 || pY[i] > h) pVY[i] = -pVY[i];
int x1 = (int) pX[i];
int y1 = (int) pY[i];
ctx.fill(x1 - 1, y1 - 1, x1 + 2, y1 + 2, accent);
for (int j = i + 1; j < count; j++) {
float dx = pX[i] - pX[j];
float dy = pY[i] - pY[j];
if (dx * dx + dy * dy < 5200) {
drawLineApprox(ctx, x1, y1, (int) pX[j], (int) pY[j], (accent & 0x00FFFFFF) | 0x38000000);
}
}
}
}
case 1 -> {
for (int y = 0; y < h; y += 4) {
float ratio = (float) y / Math.max(1, h);
int alpha = (int) (ratio * 70);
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
double wave1 = Math.sin(x * 0.012 + t * 0.002) * 35;
double wave2 = Math.cos(x * 0.008 - t * 0.0015) * 45;
int yBase = (int) (h * 0.55 + wave1 + wave2);
ctx.fill(x, yBase, x + 6, h, (accent & 0x00FFFFFF) | 0x22000000);
ctx.fill(x, yBase, x + 6, yBase + 2, (accent & 0x00FFFFFF) | 0x77000000);
}
}
case 3 -> {
int cx = w / 2;
int cy = h / 2;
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
private void drawLineApprox(DrawContext ctx, int x1, int y1, int x2, int y2, int color) {
int steps = Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1)) / 4;
if (steps <= 0) return;
for (int s = 0; s <= steps; s++) {
int lx = x1 + (x2 - x1) * s / steps;
int ly = y1 + (y2 - y1) * s / steps;
ctx.fill(lx, ly, lx + 1, ly + 1, color);
}
}
@Override
public boolean mouseClicked(Click click, boolean doubled) {
if (click.button() != 0) return super.mouseClicked(click, doubled);
double mx = click.x();
double my = click.y();
int w = this.width;
int h = this.height;
int btnW = 185;
int btnH = 24;
int btnX = w / 2 - btnW / 2;
int btnY = h / 2 - 95 + 42;
if (inBox(mx, my, btnX, btnY, btnW, btnH)) { this.client.setScreen(new SelectWorldScreen(this)); return true; }
if (inBox(mx, my, btnX, btnY + 30, btnW, btnH)) { this.client.setScreen(new MultiplayerScreen(this)); return true; }
if (inBox(mx, my, btnX, btnY + 60, btnW, btnH)) { this.client.setScreen(new OptionsScreen(this, this.client.options)); return true; }
if (inBox(mx, my, btnX, btnY + 90, btnW, btnH)) { this.client.scheduleStop(); return true; }
if (inBox(mx, my, 12, h - 32, 175, 22)) { cfg.bgIndex = (cfg.bgIndex + 1) % BG_NAMES.length; saveConfig(); return true; }
if (inBox(mx, my, w - 187, h - 32, 175, 22)) { cfg.themeIndex = (cfg.themeIndex + 1) % THEME_NAMES.length; saveConfig(); return true; }
return super.mouseClicked(click, doubled);
}
private boolean inBox(double mx, double my, int x, int y, int w, int h) {
return mx >= x && mx <= x + w && my >= y && my <= y + h;
}
}
public static class VisualsGuiScreen extends Screen {
private int activeTab = 0;
private static final String[] TABS = {"Visuals", "Cosmetics", "Sounds", "Optimize", "Theme & UI"};
private boolean draggingHud = false;
private int dragOffsetX = 0;
private int dragOffsetY = 0;
public VisualsGuiScreen() {
super(Text.literal("SunVisuals v3.0"));
}
@Override
public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
int accent = getAccentColor();
int w = 340;
int h = 275;
int x = (this.width - w) / 2;
int y = (this.height - h) / 2;
drawRoundedBox(ctx, x - 2, y - 2, w + 4, h + 4, 14, (accent & 0x00FFFFFF) | 0x55000000);
drawRoundedBox(ctx, x, y, w, h, 12, 0xEA0D0E14);
int sideW = 96;
drawRoundedBox(ctx, x + 6, y + 6, sideW, h - 12, 9, 0xFF13141E);
drawSunEmblem(ctx, x + 14, y + 14, 20, accent);
drawStyledText(ctx, this.client, "§lSunVisuals", x + 39, y + 16, 0xFFFFFFFF, false);
drawStyledText(ctx, this.client, "§7v3.0 Pro", x + 39, y + 26, accent, false);
for (int i = 0; i < TABS.length; i++) {
int ty = y + 48 + i * 28;
boolean selected = activeTab == i;
boolean hovered = inBox(mouseX, mouseY, x + 10, ty, sideW - 8, 22);
if (selected || hovered) {
drawRoundedBox(ctx, x + 10, ty, sideW - 8, 22, 6, selected ? ((accent & 0x00FFFFFF) | 0x33000000) : 0xFF1B1C29);
}
if (selected) {
ctx.fill(x + 10, ty + 4, x + 12, ty + 18, accent);
}
drawStyledText(ctx, this.client, TABS[i], x + 18, ty + 7, selected ? accent : 0xFFCBD5E1, false);
}
int contentX = x + sideW + 14;
int contentY = y + 14;
int contentW = w - sideW - 22;
drawStyledText(ctx, this.client, "§l" + TABS[activeTab].toUpperCase(), contentX, contentY, accent, false);
ctx.fill(contentX, contentY + 13, contentX + contentW, contentY + 14, 0xFF222433);
int rowY = contentY + 22;
int rowH = 24;
switch (activeTab) {
case 0 -> {
drawSettingCard(ctx, contentX, rowY, contentW, rowH, "Target HUD", cfg.targetHud ? "§aON" : "§cOFF", mouseX, mouseY, accent);
drawSettingCard(ctx, contentX, rowY + 29, contentW, rowH, "Dynamic Island", cfg.dynamicIsland ? "§aON" : "§cOFF", mouseX, mouseY, accent);
drawSettingCard(ctx, contentX, rowY + 58, contentW, rowH, "Jump Ring", cfg.jumpParticles ? "§aON" : "§cOFF", mouseX, mouseY, accent);
drawSettingCard(ctx, contentX, rowY + 87, contentW, rowH, "Neon Trails", cfg.playerTrails ? "§aON" : "§cOFF", mouseX, mouseY, accent);
drawSettingCard(ctx, contentX, rowY + 116, contentW, rowH, "Hit Particles", cfg.hitParticles ? "§aON" : "§cOFF", mouseX, mouseY, accent);
drawSettingCard(ctx, contentX, rowY + 145, contentW, rowH, "Fullbright", cfg.fullbright ? "§aON" : "§cOFF", mouseX, mouseY, accent);
}
case 1 -> {
drawSettingCard(ctx, contentX, rowY, contentW, rowH, "Шляпы (5 видов)", HAT_NAMES[cfg.hatType], mouseX, mouseY, accent);
drawSettingCard(ctx, contentX, rowY + 29, contentW, rowH, "Крылья (5 видов)", WING_NAMES[cfg.wingType], mouseX, mouseY, accent);
drawSettingCard(ctx, contentX, rowY + 58, contentW, rowH, "Плащи (5 видов)", CAPE_NAMES[cfg.capeType], mouseX, mouseY, accent);
int prevY = rowY + 92;
drawRoundedBox(ctx, contentX, prevY, contentW, 88, 8, 0xFF13141E);
drawStyledText(ctx, this.client, "§7Превью комплекта:", contentX + 10, prevY + 8, 0xFF94A3B8, false);
int cx = contentX + contentW / 2;
int cy = prevY + 48;
if (cfg.wingType > 0) {
int span = 22 + cfg.wingType * 3;
drawRoundedBox(ctx, cx - span, cy - 8, span * 2, 14, 5, (accent & 0x00FFFFFF) | 0x55000000);
}
if (cfg.capeType > 0) {
drawRoundedBox(ctx, cx - 10, cy - 6, 20, 28, 3, (accent & 0x00FFFFFF) | 0x88000000);
}
drawRoundedBox(ctx, cx - 7, cy - 18, 14, 14, 3, 0xFFE2E8F0);
drawRoundedBox(ctx, cx - 8, cy - 3, 16, 20, 3, 0xFF64748B);
if (cfg.hatType > 0) {
drawRoundedBox(ctx, cx - 13, cy - 23, 26, 5, 2, accent);
}
}
case 2 -> {
drawSettingCard(ctx, contentX, rowY, contentW, rowH, "Звук попадания", HIT_SOUNDS[cfg.hitSoundType], mouseX, mouseY, accent);
drawSettingCard(ctx, contentX, rowY + 29, contentW, rowH, "Звук убийства", KILL_SOUNDS[cfg.killSoundType], mouseX, mouseY, accent);
drawSettingCard(ctx, contentX, rowY + 58, contentW, rowH, "Тест звука удара", "§e[Нажми]", mouseX, mouseY, accent);
drawSettingCard(ctx, contentX, rowY + 87, contentW, rowH, "Тест звука килла", "§e[Нажми]", mouseX, mouseY, accent);
}
case 3 -> {
drawSettingCard(ctx, contentX, rowY, contentW, rowH, "Меньше частиц", cfg.optimizeParticles ? "§aON" : "§cOFF", mouseX, mouseY, accent);
drawSettingCard(ctx, contentX, rowY + 29, contentW, rowH, "Fullbright Boost", cfg.fullbright ? "§aON" : "§cOFF", mouseX, mouseY, accent);
drawSettingCard(ctx, contentX, rowY + 58, contentW, rowH, "Очистить память", "§b[GC Clean]", mouseX, mouseY, accent);
drawSettingCard(ctx, contentX, rowY + 87, contentW, rowH, "Сохранить конфиг", "§a[Save]", mouseX, mouseY, accent);
}
case 4 -> {
drawSettingCard(ctx, contentX, rowY, contentW, rowH, "Цвет акцента", THEME_NAMES[cfg.themeIndex], mouseX, mouseY, accent);
drawSettingCard(ctx, contentX, rowY + 29, contentW, rowH, "Фон меню (5 шт)", BG_NAMES[cfg.bgIndex], mouseX, mouseY, accent);
drawSettingCard(ctx, contentX, rowY + 58, contentW, rowH, "Сглаженный шрифт", cfg.sleekFont ? "§aON" : "§cOFF", mouseX, mouseY, accent);
drawSettingCard(ctx, contentX, rowY + 87, contentW, rowH, "Кастом меню", cfg.customMenu ? "§aON" : "§cOFF", mouseX, mouseY, accent);
drawSettingCard(ctx, contentX, rowY + 116, contentW, rowH, "Кастом загрузка", cfg.customLoading ? "§aON" : "§cOFF", mouseX, mouseY, accent);
}
}
super.render(ctx, mouseX, mouseY, delta);
}
private void drawSettingCard(DrawContext ctx, int x, int y, int w, int h, String title, String value, int mx, int my, int accent) {
boolean hovered = inBox(mx, my, x, y, w, h);
drawRoundedBox(ctx, x, y, w, h, 7, hovered ? 0xFF1F2130 : 0xFF161722);
drawStyledText(ctx, this.client, title, x + 9, y + 8, 0xFFE2E8F0, false);
int vw = this.textRenderer.getWidth(value);
drawStyledText(ctx, this.client, value, x + w - vw - 9, y + 8, accent, false);
}
@Override
public boolean mouseClicked(Click click, boolean doubled) {
double mx = click.x();
double my = click.y();
if (click.button() == 0 && cfg.targetHud) {
if (inBox(mx, my, cfg.hudX, cfg.hudY, 152, 46)) {
draggingHud = true;
dragOffsetX = (int) mx - cfg.hudX;
dragOffsetY = (int) my - cfg.hudY;
return true;
}
}
if (click.button() == 0) {
int w = 340;
int h = 275;
int x = (this.width - w) / 2;
int y = (this.height - h) / 2;
int sideW = 96;
for (int i = 0; i < TABS.length; i++) {
int ty = y + 48 + i * 28;
if (inBox(mx, my, x + 10, ty, sideW - 8, 22)) {
activeTab = i;
return true;
}
}
int contentX = x + sideW + 14;
int contentW = w - sideW - 22;
int rowY = y + 14 + 22;
int rowH = 24;
switch (activeTab) {
case 0 -> {
if (inBox(mx, my, contentX, rowY, contentW, rowH)) { cfg.targetHud = !cfg.targetHud; saveConfig(); return true; }
if (inBox(mx, my, contentX, rowY + 29, contentW, rowH)) { cfg.dynamicIsland = !cfg.dynamicIsland; saveConfig(); return true; }
if (inBox(mx, my, contentX, rowY + 58, contentW, rowH)) { cfg.jumpParticles = !cfg.jumpParticles; saveConfig(); return true; }
if (inBox(mx, my, contentX, rowY + 87, contentW, rowH)) { cfg.playerTrails = !cfg.playerTrails; saveConfig(); return true; }
if (inBox(mx, my, contentX, rowY + 116, contentW, rowH)) { cfg.hitParticles = !cfg.hitParticles; saveConfig(); return true; }
if (inBox(mx, my, contentX, rowY + 145, contentW, rowH)) { cfg.fullbright = !cfg.fullbright; saveConfig(); return true; }
}
case 1 -> {
if (inBox(mx, my, contentX, rowY, contentW, rowH)) { cfg.hatType = (cfg.hatType + 1) % HAT_NAMES.length; saveConfig(); return true; }
if (inBox(mx, my, contentX, rowY + 29, contentW, rowH)) { cfg.wingType = (cfg.wingType + 1) % WING_NAMES.length; saveConfig(); return true; }
if (inBox(mx, my, contentX, rowY + 58, contentW, rowH)) { cfg.capeType = (cfg.capeType + 1) % CAPE_NAMES.length; saveConfig(); return true; }
}
case 2 -> {
if (inBox(mx, my, contentX, rowY, contentW, rowH)) { cfg.hitSoundType = (cfg.hitSoundType + 1) % HIT_SOUNDS.length; playHitSound(this.client); saveConfig(); return true; }
if (inBox(mx, my, contentX, rowY + 29, contentW, rowH)) { cfg.killSoundType = (cfg.killSoundType + 1) % KILL_SOUNDS.length; playKillSound(this.client); saveConfig(); return true; }
if (inBox(mx, my, contentX, rowY + 58, contentW, rowH)) { playHitSound(this.client); return true; }
if (inBox(mx, my, contentX, rowY + 87, contentW, rowH)) { playKillSound(this.client); return true; }
}
case 3 -> {
if (inBox(mx, my, contentX, rowY, contentW, rowH)) { cfg.optimizeParticles = !cfg.optimizeParticles; saveConfig(); return true; }
if (inBox(mx, my, contentX, rowY + 29, contentW, rowH)) { cfg.fullbright = !cfg.fullbright; saveConfig(); return true; }
if (inBox(mx, my, contentX, rowY + 58, contentW, rowH)) { System.gc(); return true; }
if (inBox(mx, my, contentX, rowY + 87, contentW, rowH)) { saveConfig(); return true; }
}
case 4 -> {
if (inBox(mx, my, contentX, rowY, contentW, rowH)) { cfg.themeIndex = (cfg.themeIndex + 1) % THEME_NAMES.length; saveConfig(); return true; }
if (inBox(mx, my, contentX, rowY + 29, contentW, rowH)) { cfg.bgIndex = (cfg.bgIndex + 1) % BG_NAMES.length; saveConfig(); return true; }
if (inBox(mx, my, contentX, rowY + 58, contentW, rowH)) { cfg.sleekFont = !cfg.sleekFont; saveConfig(); return true; }
if (inBox(mx, my, contentX, rowY + 87, contentW, rowH)) { cfg.customMenu = !cfg.customMenu; saveConfig(); return true; }
if (inBox(mx, my, contentX, rowY + 116, contentW, rowH)) { cfg.customLoading = !cfg.customLoading; saveConfig(); return true; }
}
}
}
return super.mouseClicked(click, doubled);
}
private boolean inBox(double mx, double my, int x, int y, int w, int h) {
return mx >= x && mx <= x + w && my >= y && my <= y + h;
}
@Override
public boolean mouseDragged(Click click, double deltaX, double deltaY) {
if (draggingHud) {
cfg.hudX = (int) click.x() - dragOffsetX;
cfg.hudY = (int) click.y() - dragOffsetY;
return true;
}
return super.mouseDragged(click, deltaX, deltaY);
}
@Override
public boolean mouseReleased(Click click) {
if (draggingHud) {
draggingHud = false;
saveConfig();
}
return super.mouseReleased(click);
}
@Override
public boolean shouldPause() {
return false;
}
}
}
