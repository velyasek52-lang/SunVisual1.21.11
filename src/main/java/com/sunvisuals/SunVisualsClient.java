package com.sunvisuals;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.SplashOverlay;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.awt.Color;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Random;

public class SunVisualsClient implements ClientModInitializer {
    public static boolean targetHudEnabled = true;
    public static boolean islandEnabled = true;
    public static boolean hitParticlesEnabled = true;
    public static boolean customMenuEnabled = true;
    public static boolean customLoadingEnabled = true;

    public static int guiStyle = 0;
    public static int themeIndex = 0;
    public static final String[] THEME_NAMES = {"Sun Gold", "Neon Purple", "Cyber Cyan", "Crimson", "Snow White", "Rainbow RGB"};

    public static int bgIndex = 0;
    public static final String[] BG_NAMES = {"Паутина частиц", "Солнечные искры", "Неоновые волны", "Звёздный варп", "Тёмный неон"};

    public static int hudX = 25;
    public static int hudY = 55;

    public static LivingEntity currentTarget = null;
    public static long lastHitTime = 0;
    public static String currentTrack = "";
    private static float islandAnimWidth = 155f;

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
                    Thread.sleep(2500);
                } catch (Exception ignored) {}
            }
        }, "SunVisuals-MediaPoller");
        mediaThread.setDaemon(true);
        mediaThread.start();

        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (customMenuEnabled && screen instanceof TitleScreen && !(screen instanceof ModernTitleScreen)) {
                client.setScreen(new ModernTitleScreen());
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;

            boolean isRightShiftDown = InputUtil.isKeyPressed(client.getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT);
            boolean keyPressed = openGuiKey.wasPressed() || (isRightShiftDown && !rightShiftWasDown);
            rightShiftWasDown = isRightShiftDown;

            if (keyPressed) {
                if (client.currentScreen instanceof VisualsGuiScreen) {
                    client.setScreen(null);
                } else if (client.currentScreen == null) {
                    client.setScreen(new VisualsGuiScreen());
                }
            }

            if (currentTarget != null && (!currentTarget.isAlive() || System.currentTimeMillis() - lastHitTime > 4000)) {
                currentTarget = null;
            }
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient() && entity instanceof LivingEntity living) {
                currentTarget = living;
                lastHitTime = System.currentTimeMillis();

                if (hitParticlesEnabled) {
                    for (int i = 0; i < 10; i++) {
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

            if (customLoadingEnabled && client.getOverlay() instanceof SplashOverlay) {
                renderCustomLoadingOverlay(drawContext, client);
                return;
            }

            if (client.player == null) return;

            if (islandEnabled) {
                renderDynamicIsland(drawContext, client);
            }

            if (targetHudEnabled) {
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

    private void renderCustomLoadingOverlay(DrawContext ctx, MinecraftClient client) {
        int w = client.getWindow().getScaledWidth();
        int h = client.getWindow().getScaledHeight();
        int accent = getAccentColor();

        ctx.fill(0, 0, w, h, 0xFF08080C);

        int centerX = w / 2;
        int startY = h / 2 - 115;

        for (int i = 0; i < LOADING_ASCII_SUN.length; i++) {
            ctx.drawCenteredTextWithShadow(client.textRenderer, LOADING_ASCII_SUN[i], centerX, startY + i * 7, accent);
        }

        int barW = 180;
        int barH = 6;
        int barX = centerX - barW / 2;
        int barY = startY + LOADING_ASCII_SUN.length * 7 + 16;

        ctx.drawCenteredTextWithShadow(client.textRenderer, "§lSUN VISUALS §7• Загрузка...", centerX, barY - 14, 0xFFFFFFFF);
        drawRoundedBox(ctx, barX, barY, barW, barH, 3, 0xFF1E1F2B);

        float anim = (float) ((Math.sin(System.currentTimeMillis() / 260.0) + 1.0) * 0.5);
        int sliderW = 65;
        int sliderX = barX + (int) ((barW - sliderW) * anim);
        drawRoundedBox(ctx, sliderX, barY, sliderW, barH, 3, accent);
    }

    public static int getAccentColor() {
        return switch (themeIndex) {
            case 1 -> 0xFFA855F7;
            case 2 -> 0xFF06B6D4;
            case 3 -> 0xFFEF4444;
            case 4 -> 0xFFF8FAFC;
            case 5 -> Color.HSBtoRGB((System.currentTimeMillis() % 4000L) / 4000.0f, 0.78f, 1.0f) | 0xFF000000;
            default -> 0xFFFFAA00;
        };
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
            int dx = (int) Math.round(radius - Math.sqrt(radius * radius - (radius - dy) * (radius - dy)));
            ctx.fill(x + dx, y + dy, x + radius, y + dy + 1, color);
            ctx.fill(x + w - radius, y + dy, x + w - dx, y + dy + 1, color);
Используйте код с осторожностью.
ctx.fill(x + dx, y + h - dy - 1, x + radius, y + h - dy, color);
ctx.fill(x + w - radius, y + h - dy - 1, x + w - dx, y + h - dy, color);
}
}
public static void drawSunEmblem(DrawContext ctx, int x, int y, int size, int accent) {
drawRoundedBox(ctx, x, y, size, size, Math.max(3, size / 4), (accent & 0x00FFFFFF) | 0x33000000);
int pad = Math.max(3, size / 4);
drawRoundedBox(ctx, x + pad, y + pad, size - pad * 2, size - pad * 2, 2, accent);
}
private void renderDynamicIsland(DrawContext ctx, MinecraftClient client) {
int accent = getAccentColor();
int fps = client.getCurrentFps();
int ping = 0;
if (client.getNetworkHandler() != null && client.player != null && client.getNetworkHandler().getPlayerListEntry(client.player.getUuid()) != null) {
ping = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid()).getLatency();
}
boolean hasMusic = currentTrack != null && !currentTrack.isEmpty();
String label = hasMusic
? "♪ " + currentTrack
: "SunVisuals  §7|  §f" + fps + " FPS  §7|  §f" + ping + "ms";
int textW = client.textRenderer.getWidth(label);
float targetWidth = Math.max(145, textW + 34);
islandAnimWidth += (targetWidth - islandAnimWidth) * 0.15f;
int w = (int) islandAnimWidth;
int h = 22;
int x = (client.getWindow().getScaledWidth() - w) / 2;
int y = 8;
drawRoundedBox(ctx, x - 1, y - 1, w + 2, h + 2, 9, (accent & 0x00FFFFFF) | 0x55000000);
drawRoundedBox(ctx, x, y, w, h, 8, 0xD80E0E14);
ctx.fill(x + 10, y, x + w - 10, y + 1, accent);
drawSunEmblem(ctx, x + 5, y + 3, 16, accent);
ctx.drawTextWithShadow(client.textRenderer, label, x + 25, y + 7, hasMusic ? accent : 0xFFFFFFFF);
}
private void renderTargetHud(DrawContext ctx, MinecraftClient client, LivingEntity target) {
int accent = getAccentColor();
int width = 148;
int height = 46;
drawRoundedBox(ctx, hudX - 1, hudY - 1, width + 2, height + 2, 8, (accent & 0x00FFFFFF) | 0x66000000);
drawRoundedBox(ctx, hudX, hudY, width, height, 7, 0xD4101018);
drawRoundedBox(ctx, hudX + 6, hudY + 6, 34, 34, 6, 0xFF1D1E2C);
String name = target.getName().getString();
String initial = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
ctx.drawCenteredTextWithShadow(client.textRenderer, initial, hudX + 23, hudY + 19, accent);
String trimmedName = client.textRenderer.trimToWidth(name, 94);
ctx.drawTextWithShadow(client.textRenderer, trimmedName, hudX + 46, hudY + 8, 0xFFFFFFFF);
float hp = Math.max(0, target.getHealth());
float maxHp = Math.max(1, target.getMaxHealth());
float ratio = Math.min(1.0f, hp / maxHp);
int barX = hudX + 46;
int barY = hudY + 23;
int barWidth = 94;
int barHeight = 13;
drawRoundedBox(ctx, barX, barY, barWidth, barHeight, 4, 0xFF232433);
int fillW = Math.max(6, (int) (barWidth * ratio));
if (hp > 0) {
drawRoundedBox(ctx, barX, barY, fillW, barHeight, 4, accent);
}
String hpText = String.format("%.1f HP", hp);
ctx.drawCenteredTextWithShadow(client.textRenderer, hpText, barX + barWidth / 2, barY + 3, 0xFFFFFFFF);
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
return line.length() > 36 ? line.substring(0, 33) + "..." : line;
}
}
}
} catch (Exception ignored) {}
return "";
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
ctx.drawCenteredTextWithShadow(this.textRenderer, "§lSUN VISUALS", centerX, topY + 8, 0xFFFFFFFF);
ctx.drawCenteredTextWithShadow(this.textRenderer, "§7v2.0 • 1.21.11 Fabric", centerX, topY + 20, accent);
int btnW = 185;
int btnH = 24;
int btnX = centerX - btnW / 2;
int btnY = topY + 42;
drawMenuButton(ctx, btnX, btnY, btnW, btnH, "Одиночная игра", mouseX, mouseY, accent);
drawMenuButton(ctx, btnX, btnY + 30, btnW, btnH, "Сетевая игра", mouseX, mouseY, accent);
drawMenuButton(ctx, btnX, btnY + 60, btnW, btnH, "Настройки", mouseX, mouseY, accent);
drawMenuButton(ctx, btnX, btnY + 90, btnW, btnH, "Выйти из игры", mouseX, mouseY, accent);
drawMenuButton(ctx, 12, h - 32, 175, 22, "Фон: " + BG_NAMES[bgIndex], mouseX, mouseY, accent);
drawMenuButton(ctx, w - 187, h - 32, 175, 22, "Тема: " + THEME_NAMES[themeIndex], mouseX, mouseY, accent);
}
private void drawMenuButton(DrawContext ctx, int x, int y, int w, int h, String text, int mx, int my, int accent) {
boolean hovered = mx >= x && mx <= x + w && my >= y && my <= y + h;
drawRoundedBox(ctx, x, y, w, h, 7, hovered ? 0xE81C1D2A : 0xB80E0F15);
if (hovered) {
ctx.fill(x + 8, y + h - 1, x + w - 8, y + h, accent);
}
ctx.drawCenteredTextWithShadow(this.textRenderer, text, x + w / 2, y + (h - 8) / 2, hovered ? accent : 0xFFE2E8F0);
}
private void renderAnimatedBackground(DrawContext ctx, int w, int h, int accent) {
ctx.fill(0, 0, w, h, 0xFF08080D);
long t = System.currentTimeMillis();
switch (bgIndex) {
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
if (inBox(mx, my, btnX, btnY, btnW, btnH)) {
this.client.setScreen(new SelectWorldScreen(this));
return true;
}
if (inBox(mx, my, btnX, btnY + 30, btnW, btnH)) {
this.client.setScreen(new MultiplayerScreen(this));
return true;
}
if (inBox(mx, my, btnX, btnY + 60, btnW, btnH)) {
this.client.setScreen(new OptionsScreen(this, this.client.options));
return true;
}
if (inBox(mx, my, btnX, btnY + 90, btnW, btnH)) {
this.client.scheduleStop();
return true;
}
if (inBox(mx, my, 12, h - 32, 175, 22)) {
bgIndex = (bgIndex + 1) % BG_NAMES.length;
return true;
}
if (inBox(mx, my, w - 187, h - 32, 175, 22)) {
themeIndex = (themeIndex + 1) % THEME_NAMES.length;
return true;
}
return super.mouseClicked(click, doubled);
}
private boolean inBox(double mx, double my, int x, int y, int w, int h) {
return mx >= x && mx <= x + w && my >= y && my <= y + h;
}
}
public static class VisualsGuiScreen extends Screen {
private boolean draggingHud = false;
private int dragOffsetX = 0;
private int dragOffsetY = 0;
public VisualsGuiScreen() {
super(Text.literal("SunVisuals GUI"));
}
@Override
public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
int accent = getAccentColor();
if (guiStyle == 0) {
renderModernWindow(ctx, mouseX, mouseY, accent);
} else {
renderDropDownGui(ctx, mouseX, mouseY, accent);
}
super.render(ctx, mouseX, mouseY, delta);
}
private void renderModernWindow(DrawContext ctx, int mx, int my, int accent) {
int w = 245;
int h = 221;
int x = (this.width - w) / 2;
int y = (this.height - h) / 2;
drawRoundedBox(ctx, x - 1, y - 1, w + 2, h + 2, 10, (accent & 0x00FFFFFF) | 0x66000000);
drawRoundedBox(ctx, x, y, w, h, 9, 0xE2101018);
drawSunEmblem(ctx, x + 12, y + 10, 18, accent);
ctx.drawTextWithShadow(this.textRenderer, "§lSunVisuals v2.0", x + 36, y + 15, accent);
int itemX = x + 14;
int itemY = y + 38;
int itemW = w - 28;
int itemH = 22;
drawOptionRow(ctx, itemX, itemY, itemW, itemH, "Target HUD", targetHudEnabled ? "§aON" : "§cOFF", mx, my, accent);
drawOptionRow(ctx, itemX, itemY + 26, itemW, itemH, "Dynamic Island", islandEnabled ? "§aON" : "§cOFF", mx, my, accent);
drawOptionRow(ctx, itemX, itemY + 52, itemW, itemH, "Hit Particles", hitParticlesEnabled ? "§aON" : "§cOFF", mx, my, accent);
drawOptionRow(ctx, itemX, itemY + 78, itemW, itemH, "Кастомное меню", customMenuEnabled ? "§aON" : "§cOFF", mx, my, accent);
drawOptionRow(ctx, itemX, itemY + 104, itemW, itemH, "ASCII загрузка", customLoadingEnabled ? "§aON" : "§cOFF", mx, my, accent);
drawOptionRow(ctx, itemX, itemY + 130, itemW, itemH, "Цвет темы", THEME_NAMES[themeIndex], mx, my, accent);
drawOptionRow(ctx, itemX, itemY + 156, itemW, itemH, "Стиль GUI", "Modern Window", mx, my, accent);
}
private void renderDropDownGui(DrawContext ctx, int mx, int my, int accent) {
int colW = 128;
int startX = this.width / 2 - 200;
int startY = this.height / 2 - 75;
drawRoundedBox(ctx, startX, startY, colW, 112, 7, 0xDE101018);
ctx.fill(startX, startY + 20, startX + colW, startY + 21, accent);
ctx.drawCenteredTextWithShadow(this.textRenderer, "§lVISUALS", startX + colW / 2, startY + 7, accent);
drawOptionRow(ctx, startX + 6, startY + 26, colW - 12, 22, "Target HUD", targetHudEnabled ? "§aON" : "§cOFF", mx, my, accent);
drawOptionRow(ctx, startX + 6, startY + 52, colW - 12, 22, "Island", islandEnabled ? "§aON" : "§cOFF", mx, my, accent);
drawOptionRow(ctx, startX + 6, startY + 78, colW - 12, 22, "Particles", hitParticlesEnabled ? "§aON" : "§cOFF", mx, my, accent);
int col2X = startX + 138;
drawRoundedBox(ctx, col2X, startY, colW, 112, 7, 0xDE101018);
ctx.fill(col2X, startY + 20, col2X + colW, startY + 21, accent);
ctx.drawCenteredTextWithShadow(this.textRenderer, "§lINTERFACE", col2X + colW / 2, startY + 7, accent);
drawOptionRow(ctx, col2X + 6, startY + 26, colW - 12, 22, "Main Menu", customMenuEnabled ? "§aON" : "§cOFF", mx, my, accent);
drawOptionRow(ctx, col2X + 6, startY + 52, colW - 12, 22, "ASCII Load", customLoadingEnabled ? "§aON" : "§cOFF", mx, my, accent);
drawOptionRow(ctx, col2X + 6, startY + 78, colW - 12, 22, "GUI", "DropDown", mx, my, accent);
int col3X = startX + 276;
drawRoundedBox(ctx, col3X, startY, colW, 86, 7, 0xDE101018);
ctx.fill(col3X, startY + 20, col3X + colW, startY + 21, accent);
ctx.drawCenteredTextWithShadow(this.textRenderer, "§lTHEME", col3X + colW / 2, startY + 7, accent);
drawOptionRow(ctx, col3X + 6, startY + 26, colW - 12, 22, "Color", THEME_NAMES[themeIndex], mx, my, accent);
drawOptionRow(ctx, col3X + 6, startY + 52, colW - 12, 22, "Menu BG", BG_NAMES[bgIndex], mx, my, accent);
}
private void drawOptionRow(DrawContext ctx, int x, int y, int w, int h, String name, String val, int mx, int my, int accent) {
boolean hovered = mx >= x && mx <= x + w && my >= y && my <= y + h;
drawRoundedBox(ctx, x, y, w, h, 5, hovered ? 0xFF232436 : 0xFF181924);
ctx.drawTextWithShadow(this.textRenderer, name, x + 7, y + 7, 0xFFE2E8F0);
int valW = this.textRenderer.getWidth(val);
ctx.drawTextWithShadow(this.textRenderer, val, x + w - valW - 7, y + 7, accent);
}
@Override
public boolean mouseClicked(Click click, boolean doubled) {
double mx = click.x();
double my = click.y();
if (click.button() == 0 && targetHudEnabled) {
if (mx >= hudX && mx <= hudX + 148 && my >= hudY && my <= hudY + 46) {
draggingHud = true;
dragOffsetX = (int) mx - hudX;
dragOffsetY = (int) my - hudY;
return true;
}
}
if (click.button() == 0) {
if (guiStyle == 0) {
int w = 245;
int h = 221;
int x = (this.width - w) / 2;
int y = (this.height - h) / 2;
int itemX = x + 14;
int itemY = y + 38;
int itemW = w - 28;
int itemH = 22;
if (inBox(mx, my, itemX, itemY, itemW, itemH)) { targetHudEnabled = !targetHudEnabled; return true; }
if (inBox(mx, my, itemX, itemY + 26, itemW, itemH)) { islandEnabled = !islandEnabled; return true; }
if (inBox(mx, my, itemX, itemY + 52, itemW, itemH)) { hitParticlesEnabled = !hitParticlesEnabled; return true; }
if (inBox(mx, my, itemX, itemY + 78, itemW, itemH)) { customMenuEnabled = !customMenuEnabled; return true; }
if (inBox(mx, my, itemX, itemY + 104, itemW, itemH)) { customLoadingEnabled = !customLoadingEnabled; return true; }
if (inBox(mx, my, itemX, itemY + 130, itemW, itemH)) { themeIndex = (themeIndex + 1) % THEME_NAMES.length; return true; }
if (inBox(mx, my, itemX, itemY + 156, itemW, itemH)) { guiStyle = (guiStyle + 1) % 2; return true; }
} else {
int colW = 128;
int startX = this.width / 2 - 200;
int startY = this.height / 2 - 75;
int col2X = startX + 138;
int col3X = startX + 276;
if (inBox(mx, my, startX + 6, startY + 26, colW - 12, 22)) { targetHudEnabled = !targetHudEnabled; return true; }
if (inBox(mx, my, startX + 6, startY + 52, colW - 12, 22)) { islandEnabled = !islandEnabled; return true; }
if (inBox(mx, my, startX + 6, startY + 78, colW - 12, 22)) { hitParticlesEnabled = !hitParticlesEnabled; return true; }
if (inBox(mx, my, col2X + 6, startY + 26, colW - 12, 22)) { customMenuEnabled = !customMenuEnabled; return true; }
if (inBox(mx, my, col2X + 6, startY + 52, colW - 12, 22)) { customLoadingEnabled = !customLoadingEnabled; return true; }
if (inBox(mx, my, col2X + 6, startY + 78, colW - 12, 22)) { guiStyle = (guiStyle + 1) % 2; return true; }
if (inBox(mx, my, col3X + 6, startY + 26, colW - 12, 22)) { themeIndex = (themeIndex + 1) % THEME_NAMES.length; return true; }
if (inBox(mx, my, col3X + 6, startY + 52, colW - 12, 22)) { bgIndex = (bgIndex + 1) % BG_NAMES.length; return true; }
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
hudX = (int) click.x() - dragOffsetX;
hudY = (int) click.y() - dragOffsetY;
return true;
}
return super.mouseDragged(click, deltaX, deltaY);
}
@Override
public boolean mouseReleased(Click click) {
draggingHud = false;
return super.mouseReleased(click);
}
@Override
public boolean shouldPause() {
return false;
}
}
}
