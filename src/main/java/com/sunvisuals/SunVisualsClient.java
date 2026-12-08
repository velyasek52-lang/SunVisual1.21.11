package com.sunvisuals;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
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
    public static final Identifier LOGO_TEX = Identifier.of("sunvisuals", "logo.png");

    // Настройки модулей
    public static boolean targetHudEnabled = true;
    public static boolean islandEnabled = true;
    public static boolean hitParticlesEnabled = true;
    public static boolean asciiMenuEnabled = true;

    // 0 = Modern Window, 1 = DropDown ClickGUI
    public static int guiStyle = 0;

    // Темы: 0=Gold, 1=Purple, 2=Cyan, 3=Crimson, 4=Snow, 5=RGB
    public static int themeIndex = 0;
    public static final String[] THEME_NAMES = {"Sun Gold", "Neon Purple", "Cyber Cyan", "Crimson", "Snow White", "Rainbow RGB"};

    // Фоны ASCII меню (5 штук)
    public static int bgIndex = 0;
    public static final String[] BG_NAMES = {"Dark Matrix", "Sun Horizon", "Cyber Grid", "Starfield", "Minimal Void"};

    // Позиция Target HUD
    public static int hudX = 25;
    public static int hudY = 55;

    // Таргет и трек
    public static LivingEntity currentTarget = null;
    public static long lastHitTime = 0;
    public static String currentTrack = "";
    private static float islandAnimWidth = 155f;

    private static KeyBinding openGuiKey;
    private static boolean rightShiftWasDown = false;

    @Override
    public void onInitializeClient() {
        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("sunvisuals", "main"));
        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Открыть меню SunVisuals",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                category
        ));

        // Поток опроса музыки на Windows (раз в 2.5 сек без лагов FPS)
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

        // Подмена главного меню на ASCII Main Menu
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (asciiMenuEnabled && screen instanceof TitleScreen && !(screen instanceof AsciiTitleScreen)) {
                client.setScreen(new AsciiTitleScreen());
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

    public static int getAccentColor() {
        return switch (themeIndex) {
            case 1 -> 0xFFA855F7; // Neon Purple
            case 2 -> 0xFF06B6D4; // Cyber Cyan
            case 3 -> 0xFFEF4444; // Crimson
            case 4 -> 0xFFF8FAFC; // Snow White
            case 5 -> Color.HSBtoRGB((System.currentTimeMillis() % 4000L) / 4000.0f, 0.78f, 1.0f) | 0xFF000000;
            default -> 0xFFFFAA00; // Sun Gold
        };
    }

    // Отрисовка плашки со скруглёнными углами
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
            ctx.fill(x + dx, y + h - dy - 1, x + radius, y + h - dy, color);
            ctx.fill(x + w - radius, y + h - dy - 1, x + w - dx, y + h - dy, color);
        }
    }

    public static void drawLogoIcon(DrawContext ctx, int x, int y, int size) {
        try {
            ctx.drawTexture(RenderPipelines.GUI_TEXTURED, LOGO_TEX, x, y, 0.0f, 0.0f, size, size, size, size);
        } catch (Exception e) {
            drawRoundedBox(ctx, x, y, size, size, 3, getAccentColor());
        }
    }

    // Dynamic Island (ватермарка + музыкальный плеер)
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

        drawLogoIcon(ctx, x + 5, y + 3, 16);
        ctx.drawTextWithShadow(client.textRenderer, label, x + 25, y + 7, hasMusic ? accent : 0xFFFFFFFF);
    }

    // Обновлённый скруглённый Target HUD
    private void renderTargetHud(DrawContext ctx, MinecraftClient client, LivingEntity target) {
        int accent = getAccentColor();
        int width = 148;
        int height = 46;

        drawRoundedBox(ctx, hudX - 1, hudY - 1, width + 2, height + 2, 8, (accent & 0x00FFFFFF) | 0x66000000);
        drawRoundedBox(ctx, hudX, hudY, width, height, 7, 0xD4101018);

Используйте код с осторожностью.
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
// ==================== ASCII ГЛАВНОЕ МЕНЮ (5 ФОНОВ) ====================
public static class AsciiTitleScreen extends Screen {
private final Random rand = new Random();
private int[] matrixDrops;
private static final String[] ASCII_LOGO = {
"  ____  _   _ _   _  __     _____ ____  _   _   _    _     ____  ",
" / || | | | \ | | \ \   / / / || | | | / \  | |   / | ",
" \ \| | | |  \| |  \ \ / / | |\ \| | | |/ _ \ | |   \ \ ",
"  ) | || | |\  |   \ V /  | | ) | || / ___ \| | ) |",
" |/ \/|| \|    \/  ||/ \//   \\_____|____/ "
};
public AsciiTitleScreen() {
super(Text.literal("SunVisuals Menu"));
}
@Override
public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
int w = this.width;
int h = this.height;
int accent = getAccentColor();
renderAnimatedBackground(ctx, w, h, accent);
int centerX = w / 2;
int topY = h / 2 - 105;
drawLogoIcon(ctx, centerX - 18, topY - 40, 36);
for (int i = 0; i < ASCII_LOGO.length; i++) {
ctx.drawCenteredTextWithShadow(this.textRenderer, ASCII_LOGO[i], centerX, topY + i * 10, accent);
}
ctx.drawCenteredTextWithShadow(this.textRenderer, "§7[ v2.0 • 1.21.11 FABRIC • ASCII EDITION ]", centerX, topY + 56, 0xFFAAAAAA);
int btnW = 180;
int btnH = 24;
int btnX = centerX - btnW / 2;
int btnY = topY + 78;
drawAsciiButton(ctx, btnX, btnY, btnW, btnH, "> Одиночная игра", mouseX, mouseY, accent);
drawAsciiButton(ctx, btnX, btnY + 30, btnW, btnH, "> Сетевая игра", mouseX, mouseY, accent);
drawAsciiButton(ctx, btnX, btnY + 60, btnW, btnH, "> Настройки", mouseX, mouseY, accent);
drawAsciiButton(ctx, btnX, btnY + 90, btnW, btnH, "> Выйти из игры", mouseX, mouseY, accent);
drawAsciiButton(ctx, 12, h - 32, 165, 22, "Фон: " + BG_NAMES[bgIndex], mouseX, mouseY, accent);
drawAsciiButton(ctx, w - 177, h - 32, 165, 22, "Тема: " + THEME_NAMES[themeIndex], mouseX, mouseY, accent);
}
private void drawAsciiButton(DrawContext ctx, int x, int y, int w, int h, String text, int mx, int my, int accent) {
boolean hovered = mx >= x && mx <= x + w && my >= y && my <= y + h;
drawRoundedBox(ctx, x, y, w, h, 6, hovered ? 0xE61E1E2A : 0xB8101016);
if (hovered) {
ctx.fill(x + 6, y + h - 1, x + w - 6, y + h, accent);
}
ctx.drawCenteredTextWithShadow(this.textRenderer, text, x + w / 2, y + (h - 8) / 2, hovered ? accent : 0xFFE2E8F0);
}
private void renderAnimatedBackground(DrawContext ctx, int w, int h, int accent) {
ctx.fill(0, 0, w, h, 0xFF09090D);
long t = System.currentTimeMillis();
switch (bgIndex) {
case 0 -> { // Dark Matrix
int cols = Math.max(1, w / 14);
if (matrixDrops == null || matrixDrops.length != cols) {
matrixDrops = new int[cols];
for (int i = 0; i < cols; i++) matrixDrops[i] = rand.nextInt(Math.max(1, h));
}
String chars = "01SUNVISUALS#$%*+";
for (int i = 0; i < cols; i++) {
int yPos = (matrixDrops[i] + (int) (t / 35)) % Math.max(1, h);
char c = chars.charAt((i + yPos / 12) % chars.length());
ctx.drawTextWithShadow(this.textRenderer, String.valueOf(c), i * 14, yPos, (accent & 0x00FFFFFF) | 0x55000000);
}
}
case 1 -> { // Sun Horizon
for (int y = 0; y < h; y += 4) {
float ratio = (float) y / h;
int alpha = (int) (ratio * 95);
ctx.fill(0, y, w, y + 4, (alpha << 24) | (accent & 0x00FFFFFF));
}
}
case 2 -> { // Cyber Grid
int gridColor = (accent & 0x00FFFFFF) | 0x26000000;
int offset = (int) ((t / 30) % 32);
for (int x = offset; x < w; x += 32) ctx.fill(x, 0, x + 1, h, gridColor);
for (int y = offset; y < h; y += 32) ctx.fill(0, y, w, y + 1, gridColor);
}
case 3 -> { // Starfield
for (int i = 0; i < 65; i++) {
int sx = (i * 97 + (int) (t / 40)) % Math.max(1, w);
int sy = (i * 53) % Math.max(1, h);
ctx.fill(sx, sy, sx + 2, sy + 2, (i % 3 == 0) ? accent : 0x88FFFFFF);
}
}
default -> { // Minimal Void
ctx.fill(0, h - 3, w, h, accent);
}
}
}
@Override
public boolean mouseClicked(Click click, boolean doubled) {
if (click.button() != 0) return super.mouseClicked(click, doubled);
double mx = click.x();
double my = click.y();
int w = this.width;
int h = this.height;
int btnW = 180;
int btnH = 24;
int btnX = w / 2 - btnW / 2;
int btnY = h / 2 - 105 + 78;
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
if (inBox(mx, my, 12, h - 32, 165, 22)) {
bgIndex = (bgIndex + 1) % BG_NAMES.length;
return true;
}
if (inBox(mx, my, w - 177, h - 32, 165, 22)) {
themeIndex = (themeIndex + 1) % THEME_NAMES.length;
return true;
}
return super.mouseClicked(click, doubled);
}
private boolean inBox(double mx, double my, int x, int y, int w, int h) {
return mx >= x && mx <= x + w && my >= y && my <= y + h;
}
}
// ==================== 2 ВИДА GUI (MODERN WINDOW + DROPDOWN) ====================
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
int w = 240;
int h = 195;
int x = (this.width - w) / 2;
int y = (this.height - h) / 2;
drawRoundedBox(ctx, x - 1, y - 1, w + 2, h + 2, 10, (accent & 0x00FFFFFF) | 0x66000000);
drawRoundedBox(ctx, x, y, w, h, 9, 0xE2101018);
drawLogoIcon(ctx, x + 12, y + 10, 18);
ctx.drawTextWithShadow(this.textRenderer, "§lSunVisuals v2.0", x + 36, y + 15, accent);
int itemX = x + 14;
int itemY = y + 38;
int itemW = w - 28;
int itemH = 22;
drawOptionRow(ctx, itemX, itemY, itemW, itemH, "Target HUD", targetHudEnabled ? "§aON" : "§cOFF", mx, my, accent);
drawOptionRow(ctx, itemX, itemY + 26, itemW, itemH, "Dynamic Island", islandEnabled ? "§aON" : "§cOFF", mx, my, accent);
drawOptionRow(ctx, itemX, itemY + 52, itemW, itemH, "Hit Particles", hitParticlesEnabled ? "§aON" : "§cOFF", mx, my, accent);
drawOptionRow(ctx, itemX, itemY + 78, itemW, itemH, "ASCII Главное меню", asciiMenuEnabled ? "§aON" : "§cOFF", mx, my, accent);
drawOptionRow(ctx, itemX, itemY + 104, itemW, itemH, "Цвет темы", THEME_NAMES[themeIndex], mx, my, accent);
drawOptionRow(ctx, itemX, itemY + 130, itemW, itemH, "Стиль GUI", "Modern Window", mx, my, accent);
}
private void renderDropDownGui(DrawContext ctx, int mx, int my, int accent) {
int colW = 125;
int startX = this.width / 2 - 195;
int startY = this.height / 2 - 75;
drawRoundedBox(ctx, startX, startY, colW, 112, 7, 0xDE101018);
ctx.fill(startX, startY + 20, startX + colW, startY + 21, accent);
ctx.drawCenteredTextWithShadow(this.textRenderer, "§lVISUALS", startX + colW / 2, startY + 7, accent);
drawOptionRow(ctx, startX + 6, startY + 26, colW - 12, 22, "Target HUD", targetHudEnabled ? "§aON" : "§cOFF", mx, my, accent);
drawOptionRow(ctx, startX + 6, startY + 52, colW - 12, 22, "Island", islandEnabled ? "§aON" : "§cOFF", mx, my, accent);
drawOptionRow(ctx, startX + 6, startY + 78, colW - 12, 22, "Particles", hitParticlesEnabled ? "§aON" : "§cOFF", mx, my, accent);
int col2X = startX + 135;
drawRoundedBox(ctx, col2X, startY, colW, 86, 7, 0xDE101018);
ctx.fill(col2X, startY + 20, col2X + colW, startY + 21, accent);
ctx.drawCenteredTextWithShadow(this.textRenderer, "§lINTERFACE", col2X + colW / 2, startY + 7, accent);
drawOptionRow(ctx, col2X + 6, startY + 26, colW - 12, 22, "ASCII Menu", asciiMenuEnabled ? "§aON" : "§cOFF", mx, my, accent);
drawOptionRow(ctx, col2X + 6, startY + 52, colW - 12, 22, "GUI", "DropDown", mx, my, accent);
int col3X = startX + 270;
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
int w = 240;
int h = 195;
int x = (this.width - w) / 2;
int y = (this.height - h) / 2;
int itemX = x + 14;
int itemY = y + 38;
int itemW = w - 28;
int itemH = 22;
if (inBox(mx, my, itemX, itemY, itemW, itemH)) { targetHudEnabled = !targetHudEnabled; return true; }
if (inBox(mx, my, itemX, itemY + 26, itemW, itemH)) { islandEnabled = !islandEnabled; return true; }
if (inBox(mx, my, itemX, itemY + 52, itemW, itemH)) { hitParticlesEnabled = !hitParticlesEnabled; return true; }
if (inBox(mx, my, itemX, itemY + 78, itemW, itemH)) { asciiMenuEnabled = !asciiMenuEnabled; return true; }
if (inBox(mx, my, itemX, itemY + 104, itemW, itemH)) { themeIndex = (themeIndex + 1) % THEME_NAMES.length; return true; }
if (inBox(mx, my, itemX, itemY + 130, itemW, itemH)) { guiStyle = (guiStyle + 1) % 2; return true; }
} else {
int colW = 125;
int startX = this.width / 2 - 195;
int startY = this.height / 2 - 75;
int col2X = startX + 135;
int col3X = startX + 270;
if (inBox(mx, my, startX + 6, startY + 26, colW - 12, 22)) { targetHudEnabled = !targetHudEnabled; return true; }
if (inBox(mx, my, startX + 6, startY + 52, colW - 12, 22)) { islandEnabled = !islandEnabled; return true; }
if (inBox(mx, my, startX + 6, startY + 78, colW - 12, 22)) { hitParticlesEnabled = !hitParticlesEnabled; return true; }
if (inBox(mx, my, col2X + 6, startY + 26, colW - 12, 22)) { asciiMenuEnabled = !asciiMenuEnabled; return true; }
if (inBox(mx, my, col2X + 6, startY + 52, colW - 12, 22)) { guiStyle = (guiStyle + 1) % 2; return true; }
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
