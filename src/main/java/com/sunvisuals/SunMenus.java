package com.sunvisuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.CreateWorldScreen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.network.MultiplayerServerListPinger;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.option.ServerList;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.network.NetworkingBackend;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.level.storage.LevelSummary;
import org.lwjgl.glfw.GLFW;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.sunvisuals.SunVisualsClient.*;

public class SunMenus {

    private static Identifier customBgTex = null;
    private static boolean customBgChecked = false;

    private static Identifier getCustomMenuBg(MinecraftClient client) {
        if (!customBgChecked && client != null) {
            customBgChecked = true;
            File bgFile = new File(CONFIG_DIR, "menu_bg.png");
            if (bgFile.exists()) {
                try (FileInputStream fis = new FileInputStream(bgFile)) {
                    NativeImage img = NativeImage.read(fis);
                    Identifier id = Identifier.of("sunvisuals", "custom_menu_bg");
                    client.getTextureManager().registerTexture(id, new NativeImageBackedTexture(() -> "menu_bg", img));
                    customBgTex = id;
                } catch (Exception ignored) {}
            }
        }
        return customBgTex;
    }

    public static class ModernTitleScreen extends Screen {
        private boolean showThemePopup = false;
        private long revealStartTime = 0L;

        public ModernTitleScreen() {
            super(Text.literal("SunVisuals Menu"));
        }

        private void triggerReveal() {
            if (!introDismissed) {
                introDismissed = true;
                revealStartTime = System.currentTimeMillis();
            }
        }

        @Override
        public boolean keyPressed(KeyInput input) {
            if (!introDismissed) {
                if (System.currentTimeMillis() - bootTime >= 2200L) triggerReveal();
                return true;
            }
            if (input.key() == GLFW.GLFW_KEY_ESCAPE && showThemePopup) {
                showThemePopup = false;
                return true;
            }
            return super.keyPressed(input);
        }

        @Override
        public boolean mouseClicked(Click click, boolean doubled) {
            int mx = (int) click.x(), my = (int) click.y();
            if (!introDismissed) {
                if (System.currentTimeMillis() - bootTime >= 2200L) triggerReveal();
                return true;
            }

            int splitX = (int) (this.width * 0.62f);
            int panelW = this.width - splitX;
            int btnW = Math.min(196, panelW - 36);
            int btnX = splitX + (panelW - btnW) / 2;
            int btnY = this.height / 2 - 14;

            if (inside(mx, my, btnX, btnY, btnW, 24)) {
                this.client.setScreen(new PS5SingleplayerScreen(this));
                return true;
            }
            if (inside(mx, my, btnX, btnY + 30, btnW, 24)) {
                this.client.setScreen(new PS5MultiplayerScreen(this));
                return true;
            }
            if (inside(mx, my, btnX, btnY + 60, btnW, 24)) {
                showThemePopup = !showThemePopup;
                return true;
            }

            int halfW = (btnW - 6) / 2;
            int row4Y = btnY + 90;
            if (inside(mx, my, btnX, row4Y, halfW, 24)) {
                this.client.setScreen(new OptionsScreen(this, this.client.options));
                return true;
            }
            if (inside(mx, my, btnX + halfW + 6, row4Y, halfW, 24)) {
                this.client.scheduleStop();
                return true;
            }

            if (showThemePopup) {
                int popW = 204, popX = splitX - popW - 14, popY = btnY + 20;
                if (inside(mx, my, popX + 12, popY + 30, popW - 24, 24)) {
                    cfg.bgIndex = (cfg.bgIndex + 1) % BG_NAMES.length;
                    saveConfig(MAIN_CONFIG_FILE);
                    return true;
                }
                if (inside(mx, my, popX + 12, popY + 60, popW - 24, 24)) {
                    if (cfg.themeMode == 0) {
                        cfg.presetIndex++;
                        if (cfg.presetIndex >= PRESET_COLORS.length) {
                            cfg.presetIndex = 0;
                            cfg.themeMode = 2;
                        }
                    } else {
                        cfg.themeMode = 0;
                        cfg.presetIndex = 0;
                    }
                    saveConfig(MAIN_CONFIG_FILE);
                    return true;
                }
                if (inside(mx, my, popX + popW - 22, popY + 8, 16, 16)) {
                    showThemePopup = false;
                    return true;
                }
            }

            return super.mouseClicked(click, doubled);
        }

        private boolean inside(int mx, int my, int x, int y, int w, int h) {
            return mx >= x && x + w >= mx && my >= y && y + h >= my;
        }

        @Override
        public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
            int accent = getAccentColor() | 0xFF000000;
            long now = System.currentTimeMillis();
            long elapsed = now - bootTime;

            if (!introDismissed) {
                ctx.fill(0, 0, this.width, this.height, 0xFF050609);
                if (2400L > elapsed) {
                    float fadeIn = Math.min(1.0f, elapsed / 600.0f);
                    float fadeOut = elapsed > 1800L ? Math.max(0.0f, 1.0f - (elapsed - 1800L) / 600.0f) : 1.0f;
                    int alphaHello = (int) (fadeIn * fadeOut * 255.0f);
                    if (alphaHello > 5) {
                        String user = this.client.getSession().getUsername();
                        SunFont.drawScaledText(ctx, this.client, "Здравствуйте, " + user + "!",
                                this.width / 2, this.height / 2 - 10 + (int) ((1.0f - fadeIn) * 12.0f),
                                2.1f, SunModels3D.withAlpha(alphaHello, 0xFFFFFFFF), true);
                    }
                } else {
                    float promptIn = Math.min(1.0f, (elapsed - 2400L) / 450.0f);
                    int pulseAlpha = (int) (promptIn * (140 + Math.abs(SunModels3D.fastSin(now * 0.0035)) * 115));
                    SunFont.drawScaledText(ctx, this.client, "Press any key...",
                            this.width / 2, this.height / 2 - 8, 1.45f,
                            SunModels3D.withAlpha(pulseAlpha, 0xFFFFFFFF), true);
                }
                return;
            }

            int splitX = (int) (this.width * 0.62f);
            int panelW = this.width - splitX;

            Identifier bgTex = getCustomMenuBg(this.client);
            if (bgTex != null) {
                ctx.drawTexture(RenderPipelines.GUI_TEXTURED, bgTex, 0, 0, 0f, 0f, splitX, this.height, splitX, this.height);
            } else {
                renderReferenceLeftArt(ctx, splitX, this.height, accent, now);
            }

            ctx.fill(splitX, 0, this.width, this.height, 0xFF08090D);
            ctx.fill(splitX, 0, splitX + 1, this.height, 0xFF1A1D26);

            int btnW = Math.min(196, panelW - 36);
            int btnX = splitX + (panelW - btnW) / 2;
            int btnY = this.height / 2 - 14;

            drawDottedBrandHeader(ctx, splitX + panelW / 2, btnY - 48, accent, now);

            drawRefButton(ctx, btnX, btnY, btnW, 24, "Одиночная игра", mouseX, mouseY, accent, false);
            drawRefButton(ctx, btnX, btnY + 30, btnW, 24, "Сетевая игра", mouseX, mouseY, accent, false);
            drawRefButton(ctx, btnX, btnY + 60, btnW, 24, "Фон и тема", mouseX, mouseY, accent, showThemePopup);

            int halfW = (btnW - 6) / 2;
            int row4Y = btnY + 90;
            drawRefButton(ctx, btnX, row4Y, halfW, 24, "Настройки", mouseX, mouseY, accent, false);
            drawRefButton(ctx, btnX + halfW + 6, row4Y, halfW, 24, "Выйти из игры", mouseX, mouseY, accent, false);

            String accText = "Текущий аккаунт: " + this.client.getSession().getUsername();
            drawCleanText(ctx, this.client, accText, splitX + panelW / 2, row4Y + 34, 0xFF94A3B8, true);

            if (showThemePopup) {
                int popW = 204, popH = 98, popX = splitX - popW - 14, popY = btnY + 20;
                drawSmoothRect(ctx, popX, popY, popW, popH, 10, 0xF20B0C12);
                ctx.fill(popX, popY, popX + popW, popY + 1, 0xFF272B38);
                drawCleanText(ctx, this.client, "Оформление", popX + 12, popY + 10, 0xFFFFFFFF, false);
                drawCleanText(ctx, this.client, "✕", popX + popW - 18, popY + 10, 0xFF94A3B8, false);
                drawRefButton(ctx, popX + 12, popY + 30, popW - 24, 24, "Фон: " + BG_NAMES[cfg.bgIndex], mouseX, mouseY, accent, false);
drawRefButton(ctx, popX + 12, popY + 60, popW - 24, 24, "Тема: " + (cfg.themeMode == 2 ? "RGB" : PRESET_NAMES[cfg.presetIndex]), mouseX, mouseY, accent, false);
}
if (revealStartTime > 0L) {
float fade = Math.min(1.0f, (now - revealStartTime) / 450.0f);
if (1.0f > fade) {
int blackA = (int) ((1.0f - fade) * 255.0f);
ctx.fill(0, 0, this.width, this.height, (blackA << 24));
}
}
}
private void renderReferenceLeftArt(DrawContext ctx, int w, int h, int accent, long now) {
renderCustomBackground(ctx, w, h, accent, cfg.bgIndex);
int cx = (int) (w * 0.46f);
int cy = (int) (h * 0.48f);
for (int r = 110; r >= 15; r -= 15) {
int a = (int) ((1.0f - r / 120.0f) * 26);
drawSmoothRect(ctx, cx - r, cy - r, r * 2, r * 2, r, SunModels3D.withAlpha(a, 0xFFFFFFFF));
}
float pulse = 0.85f + 0.15f * SunModels3D.fastSin(now * 0.003);
int step = 5;
int radius = 11;
for (int gx = -radius; radius >= gx; gx++) {
for (int gy = -radius; radius >= gy; gy++) {
boolean onCross = (Math.abs(gx) <= 1 && Math.abs(gy) <= radius)
|| (Math.abs(gy) <= 1 && Math.abs(gx) <= radius)
|| (Math.abs(Math.abs(gx) - Math.abs(gy)) <= 1 && Math.abs(gx) <= radius - 2);
if (!onCross) continue;
double dist = Math.sqrt(gx * gx + gy * gy) / radius;
int alpha = (int) (MathHelper.clamp((1.0 - dist * 0.55) * pulse, 0.15, 1.0) * 245);
int px = cx + gx * step;
int py = cy + gy * step;
ctx.fill(px - 1, py - 1, px + 2, py + 2, SunModels3D.withAlpha(alpha, 0xFFFFFFFF));
}
}
}
private void drawDottedBrandHeader(DrawContext ctx, int centerX, int y, int accent, long now) {
int iconX = centerX - 78;
int iconY = y + 3;
for (int gx = -3; 3 >= gx; gx++) {
for (int gy = -3; 3 >= gy; gy++) {
if (gx == 0 || gy == 0 || Math.abs(gx) == Math.abs(gy)) {
ctx.fill(iconX + gx * 3, iconY + gy * 3, iconX + gx * 3 + 2, iconY + gy * 3 + 2, 0xFFCBD5E1);
}
}
}
SunFont.drawScaledText(ctx, this.client, "SUN VISUALS", centerX + 10, y - 3, 1.55f, 0xFFE2E8F0, true);
}
private void drawRefButton(DrawContext ctx, int x, int y, int w, int h, String label, int mx, int my, int accent, boolean active) {
boolean hover = inside(mx, my, x, y, w, h);
int bg = active ? 0xFF232734 : (hover ? 0xFF1A1D26 : 0xFF12141B);
int border = active ? accent : (hover ? 0xFF3A3F50 : 0xFF222632);
ctx.fill(x, y, x + w, y + h, bg);
ctx.fill(x, y, x + w, y + 1, border);
ctx.fill(x, y + h - 1, x + w, y + h, border);
ctx.fill(x, y, x + 1, y + h, border);
ctx.fill(x + w - 1, y, x + w, y + h, border);
drawCleanText(ctx, this.client, label, x + w / 2, y + (h - 7) / 2, hover || active ? 0xFFFFFFFF : 0xFFCBD5E1, true);
}
}
public static class PS5MultiplayerScreen extends Screen {
private final Screen parent;
private ServerList serverList;
private final MultiplayerServerListPinger pinger = new MultiplayerServerListPinger();
private final Map<String, Identifier> iconCache = new HashMap<>();
private int selectedIndex = 0, modalMode = 0, activeField = 1;
private float smoothScrollIndex = 0f;
private String inputName = "Sun Server", inputIp = "";
public PS5MultiplayerScreen(Screen parent) { super(Text.literal("PS5 Multiplayer")); this.parent = parent; }
@Override protected void init() { this.serverList = new ServerList(this.client); this.serverList.loadFile(); pingAllServers(); }
private void pingAllServers() {
if (this.serverList == null) return;
for (int i = 0; this.serverList.size() > i; i++) {
try { this.pinger.add(this.serverList.get(i), () -> this.serverList.saveFile(), () -> {}, NetworkingBackend.remote(this.client.options.shouldUseNativeTransport())); } catch (Exception ignored) {}
}
}
@Override public void tick() { this.pinger.tick(); }
@Override public void removed() { this.pinger.cancel(); }
private Identifier getServerIcon(ServerInfo info, int idx) {
String key = info.address + "" + idx;
if (iconCache.containsKey(key)) return iconCache.get(key);
byte[] fav = info.getFavicon();
if (fav != null && fav.length > 0) {
try {
Identifier id = Identifier.of("sunvisuals", "srv_icon" + Math.abs(key.hashCode()));
this.client.getTextureManager().registerTexture(id, new NativeImageBackedTexture(() -> key, NativeImage.read(new ByteArrayInputStream(fav))));
iconCache.put(key, id);
return id;
} catch (Exception ignored) {}
}
iconCache.put(key, null);
return null;
}
@Override public boolean mouseScrolled(double mx, double my, double h, double v) {
if (modalMode == 0 && serverList != null && serverList.size() > 0) {
selectedIndex = MathHelper.clamp(selectedIndex + (0 > v ? 1 : -1), 0, serverList.size() - 1);
return true;
}
return super.mouseScrolled(mx, my, h, v);
}
@Override public boolean charTyped(CharInput input) {
if (modalMode > 0) {
char c = (char) input.codepoint();
if (c >= 32) {
if (activeField == 0 && 28 > inputName.length()) inputName += c;
else if (activeField == 1 && 48 > inputIp.length()) inputIp += c;
}
return true;
}
return super.charTyped(input);
}
@Override public boolean keyPressed(KeyInput input) {
int k = input.key();
if (modalMode > 0) {
if (k == GLFW.GLFW_KEY_ESCAPE) { modalMode = 0; return true; }
if (k == GLFW.GLFW_KEY_TAB && modalMode == 2) { activeField = 1 - activeField; return true; }
if (k == GLFW.GLFW_KEY_BACKSPACE) {
if (activeField == 0 && !inputName.isEmpty()) inputName = inputName.substring(0, inputName.length() - 1);
else if (activeField == 1 && !inputIp.isEmpty()) inputIp = inputIp.substring(0, inputIp.length() - 1);
return true;
}
if (k == GLFW.GLFW_KEY_ENTER && !inputIp.isBlank()) { confirmModal(); return true; }
return true;
}
if (k == GLFW.GLFW_KEY_ESCAPE) { this.client.setScreen(this.parent); return true; }
if (serverList != null && serverList.size() > 0) {
if (k == GLFW.GLFW_KEY_RIGHT || k == GLFW.GLFW_KEY_D) { selectedIndex = Math.min(serverList.size() - 1, selectedIndex + 1); return true; }
if (k == GLFW.GLFW_KEY_LEFT || k == GLFW.GLFW_KEY_A) { selectedIndex = Math.max(0, selectedIndex - 1); return true; }
if (k == GLFW.GLFW_KEY_ENTER) { connectToSelected(); return true; }
}
return super.keyPressed(input);
}
private void confirmModal() {
if (inputIp.isBlank()) return;
if (modalMode == 1) {
ServerInfo d = new ServerInfo("Direct Connect", inputIp.trim(), ServerInfo.ServerType.OTHER);
ConnectScreen.connect(this, this.client, ServerAddress.parse(d.address), d, false, null);
} else if (modalMode == 2) {
serverList.add(new ServerInfo(inputName.isBlank() ? "Minecraft Server" : inputName.trim(), inputIp.trim(), ServerInfo.ServerType.OTHER), false);
serverList.saveFile();
selectedIndex = serverList.size() - 1;
pingAllServers();
}
modalMode = 0;
}
private void connectToSelected() {
if (serverList == null || 0 >= serverList.size()) return;
ServerInfo info = serverList.get(MathHelper.clamp(selectedIndex, 0, serverList.size() - 1));
ConnectScreen.connect(this, this.client, ServerAddress.parse(info.address), info, false, null);
}
@Override public boolean mouseClicked(Click click, boolean doubled) {
int mx = (int) click.x(), my = (int) click.y();
if (modalMode > 0) {
int mw = 280, mh = modalMode == 2 ? 148 : 112, mx0 = this.width / 2 - mw / 2, my0 = this.height / 2 - mh / 2;
if (modalMode == 2 && inside(mx, my, mx0 + 16, my0 + 36, mw - 32, 24)) { activeField = 0; return true; }
int ipY = modalMode == 2 ? my0 + 68 : my0 + 38;
if (inside(mx, my, mx0 + 16, ipY, mw - 32, 24)) { activeField = 1; return true; }
int btnY = my0 + mh - 34;
if (inside(mx, my, mx0 + 16, btnY, 118, 22)) { confirmModal(); return true; }
if (inside(mx, my, mx0 + mw - 134, btnY, 118, 22)) { modalMode = 0; return true; }
return true;
}
int count = serverList != null ? serverList.size() : 0;
for (int i = 0; count > i; i++) {
boolean sel = (i == selectedIndex);
int cw = sel ? 104 : 78, cx = (int) (56 + (i - smoothScrollIndex) * 94), cy = sel ? 56 : 70;
if (inside(mx, my, cx, cy, cw, cw)) {
if (sel && doubled) connectToSelected(); else selectedIndex = i;
return true;
}
}
int bottomY = this.height - 46;
if (inside(mx, my, 56, bottomY, 128, 28)) { connectToSelected(); return true; }
if (inside(mx, my, 194, bottomY, 92, 28)) { modalMode = 1; inputIp = ""; activeField = 1; return true; }
if (inside(mx, my, 294, bottomY, 92, 28)) { modalMode = 2; inputName = "Сервер #" + (count + 1); inputIp = ""; activeField = 1; return true; }
if (inside(mx, my, 394, bottomY, 84, 28)) { this.pinger.cancel(); iconCache.clear(); this.serverList.loadFile(); pingAllServers(); return true; }
if (inside(mx, my, 486, bottomY, 82, 28) && count > 0) { serverList.remove(serverList.get(selectedIndex)); serverList.saveFile(); selectedIndex = Math.max(0, Math.min(selectedIndex, serverList.size() - 1)); return true; }
if (inside(mx, my, this.width - 116, bottomY, 76, 28)) { this.client.setScreen(this.parent); return true; }
return super.mouseClicked(click, doubled);
}
private boolean inside(int mx, int my, int x, int y, int w, int h) { return mx >= x && x + w >= mx && my >= y && y + h >= my; }
@Override public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
int accent = getAccentColor() | 0xFF000000;
renderCustomBackground(ctx, this.width, this.height, accent, cfg.bgIndex);
SunFont.drawScaledText(ctx, this.client, "Сетевая игра", 56, 22, 1.35f, 0xFFFFFFFF, false);
String topRight = this.client.getSession().getUsername() + "   •   " + LocalTime.now().format(TIME_FMT);
drawCleanText(ctx, this.client, topRight, this.width - SunFont.getWidth(this.client, topRight) - 42, 25, 0xFFCBD5E1, false);
int count = serverList != null ? serverList.size() : 0;
smoothScrollIndex = MathHelper.lerp(0.18f, smoothScrollIndex, Math.max(0, selectedIndex - 2));
if (count == 0) {
drawSmoothRect(ctx, 56, 64, 104, 104, 20, 0xE611131C);
drawCleanText(ctx, this.client, "Нет серверов", 108, 112, 0xFF94A3B8, true);
} else {
for (int i = 0; count > i; i++) {
ServerInfo info = serverList.get(i);
boolean sel = (i == selectedIndex);
int cw = sel ? 104 : 78, cx = (int) (56 + (i - smoothScrollIndex) * 94), cy = sel ? 56 : 70;
if (-120 > cx || cx > this.width + 40) continue;
drawSmoothRect(ctx, cx, cy, cw, cw, 20, sel ? 0xFF1A1E2E : 0xDC11131C);
Identifier icon = getServerIcon(info, i);
int pad = sel ? 8 : 6, iconSz = cw - pad * 2;
if (icon != null) ctx.drawTexture(RenderPipelines.GUI_TEXTURED, icon, cx + pad, cy + pad, 0f, 0f, iconSz, iconSz, iconSz, iconSz);
else SunModels3D.drawPlayerBadge2D(ctx, cx + cw / 2 - 18, cy + cw / 2 - 18, 36, accent);
if (sel) drawCleanText(ctx, this.client, this.client.textRenderer.trimToWidth(info.name, 140), cx + cw + 14, cy + 84, 0xFFFFFFFF, false);
}
ServerInfo cur = serverList.get(MathHelper.clamp(selectedIndex, 0, count - 1));
drawSmoothRect(ctx, 56, 188, this.width - 96, this.height - 246, 18, 0xE60D0E14);
SunFont.drawScaledText(ctx, this.client, cur.name, 74, 202, 1.55f, 0xFFFFFFFF, false);
drawCleanText(ctx, this.client, cur.playerCountLabel != null ? "Онлайн: " + cur.playerCountLabel.getString() : "IP: " + cur.address, 74, 224, accent, false);
if (cur.label != null) {
List<OrderedText> lines = this.client.textRenderer.wrapLines(cur.label, this.width - 140);
for (int l = 0; Math.min(3, lines.size()) > l; l++) ctx.drawText(this.client.textRenderer, lines.get(l), 74, 242 + l * 12, 0xFFCBD5E1, false);
}
}
int bottomY = this.height - 46;
drawSmoothRect(ctx, 56, bottomY, 128, 28, 14, accent);
drawCleanText(ctx, this.client, "Играть", 120, bottomY + 10, 0xFF000000, true);
drawPs5SubBtn(ctx, 194, bottomY, 92, 28, "По адресу", mouseX, mouseY);
drawPs5SubBtn(ctx, 294, bottomY, 92, 28, "Добавить", mouseX, mouseY);
drawPs5SubBtn(ctx, 394, bottomY, 84, 28, "Обновить", mouseX, mouseY);
drawPs5SubBtn(ctx, 486, bottomY, 82, 28, "Удалить", mouseX, mouseY);
drawPs5SubBtn(ctx, this.width - 116, bottomY, 76, 28, "Назад", mouseX, mouseY);
if (modalMode > 0) {
ctx.fill(0, 0, this.width, this.height, 0xC8050609);
int mw = 280, mh = modalMode == 2 ? 148 : 112, mx0 = this.width / 2 - mw / 2, my0 = this.height / 2 - mh / 2;
drawSmoothRect(ctx, mx0, my0, mw, mh, 17, 0xF50B0C11);
drawCleanText(ctx, this.client, modalMode == 2 ? "Добавить сервер" : "Подключение по адресу", mx0 + 16, my0 + 14, 0xFFFFFFFF, false);
if (modalMode == 2) {
drawSmoothRect(ctx, mx0 + 16, my0 + 36, mw - 32, 24, 10, activeField == 0 ? 0xFF1E2233 : 0xFF131620);
drawCleanText(ctx, this.client, "Имя: " + inputName, mx0 + 24, my0 + 44, 0xFFFFFFFF, false);
}
int ipY = modalMode == 2 ? my0 + 68 : my0 + 38;
drawSmoothRect(ctx, mx0 + 16, ipY, mw - 32, 24, 10, activeField == 1 ? 0xFF1E2233 : 0xFF131620);
drawCleanText(ctx, this.client, "IP: " + inputIp, mx0 + 24, ipY + 8, 0xFFFFFFFF, false);
int btnY = my0 + mh - 34;
drawSmoothRect(ctx, mx0 + 16, btnY, 118, 22, 11, accent);
drawCleanText(ctx, this.client, "Готово", mx0 + 75, btnY + 7, 0xFF000000, true);
drawPs5SubBtn(ctx, mx0 + mw - 134, btnY, 118, 22, "Отмена", mouseX, mouseY);
}
}
private void drawPs5SubBtn(DrawContext ctx, int x, int y, int w, int h, String txt, int mx, int my) {
boolean hov = inside(mx, my, x, y, w, h);
drawSmoothRect(ctx, x, y, w, h, h / 2, hov ? 0xF0222634 : 0xDC131620);
drawCleanText(ctx, this.client, txt, x + w / 2, y + (h - 7) / 2, hov ? 0xFFFFFFFF : 0xFFCBD5E1, true);
}
}
public static class PS5SingleplayerScreen extends Screen {
private final Screen parent;
private List<LevelSummary> worlds = new ArrayList<>();
private final Map<String, Identifier> worldIcons = new HashMap<>();
private int selectedIndex = 0;
private float smoothScrollIndex = 0f;
public PS5SingleplayerScreen(Screen parent) { super(Text.literal("PS5 Singleplayer")); this.parent = parent; }
@Override protected void init() { loadWorlds(); }
private void loadWorlds() {
try { this.worlds = this.client.getLevelStorage().loadSummaries(this.client.getLevelStorage().getLevelList()).join(); }
catch (Exception e) { this.worlds = new ArrayList<>(); }
}
private Identifier getWorldIcon(LevelSummary sum) {
String key = sum.getName();
if (worldIcons.containsKey(key)) return worldIcons.get(key);
Path ip = sum.getIconPath();
if (ip != null && ip.toFile().exists()) {
try (FileInputStream fis = new FileInputStream(ip.toFile())) {
Identifier id = Identifier.of("sunvisuals", "wld_icon_" + Math.abs(key.hashCode()));
this.client.getTextureManager().registerTexture(id, new NativeImageBackedTexture(() -> key, NativeImage.read(fis)));
worldIcons.put(key, id);
return id;
} catch (Exception ignored) {}
}
worldIcons.put(key, null);
return null;
}
@Override public boolean mouseScrolled(double mx, double my, double h, double v) {
if (!worlds.isEmpty()) { selectedIndex = MathHelper.clamp(selectedIndex + (0 > v ? 1 : -1), 0, worlds.size() - 1); return true; }
return super.mouseScrolled(mx, my, h, v);
}
@Override public boolean keyPressed(KeyInput input) {
int k = input.key();
if (k == GLFW.GLFW_KEY_ESCAPE) { this.client.setScreen(this.parent); return true; }
if (!worlds.isEmpty()) {
if (k == GLFW.GLFW_KEY_RIGHT || k == GLFW.GLFW_KEY_D) { selectedIndex = Math.min(worlds.size() - 1, selectedIndex + 1); return true; }
if (k == GLFW.GLFW_KEY_LEFT || k == GLFW.GLFW_KEY_A) { selectedIndex = Math.max(0, selectedIndex - 1); return true; }
if (k == GLFW.GLFW_KEY_ENTER) { playSelectedWorld(); return true; }
}
return super.keyPressed(input);
}
private void playSelectedWorld() {
if (worlds.isEmpty()) return;
this.client.createIntegratedServerLoader().start(worlds.get(MathHelper.clamp(selectedIndex, 0, worlds.size() - 1)).getName(), () -> this.client.setScreen(this));
}
@Override public boolean mouseClicked(Click click, boolean doubled) {
int mx = (int) click.x(), my = (int) click.y();
for (int i = 0; worlds.size() > i; i++) {
boolean sel = (i == selectedIndex);
int cw = sel ? 104 : 78, cx = (int) (56 + (i - smoothScrollIndex) * 94), cy = sel ? 56 : 70;
if (inside(mx, my, cx, cy, cw, cw)) { if (sel && doubled) playSelectedWorld(); else selectedIndex = i; return true; }
}
int bottomY = this.height - 46;
if (inside(mx, my, 56, bottomY, 128, 28)) { playSelectedWorld(); return true; }
if (inside(mx, my, 194, bottomY, 134, 28)) { CreateWorldScreen.show(this.client, () -> this.client.setScreen(this)); return true; }
if (inside(mx, my, 336, bottomY, 84, 28) && !worlds.isEmpty()) {
try (var session = this.client.getLevelStorage().createSessionWithoutSymlinkCheck(worlds.get(selectedIndex).getName())) { session.deleteSessionLock(); loadWorlds(); selectedIndex = Math.max(0, Math.min(selectedIndex, worlds.size() - 1)); } catch (Exception ignored) {}
return true;
}
if (inside(mx, my, this.width - 116, bottomY, 76, 28)) { this.client.setScreen(this.parent); return true; }
return super.mouseClicked(click, doubled);
}
private boolean inside(int mx, int my, int x, int y, int w, int h) { return mx >= x && x + w >= mx && my >= y && y + h >= my; }
@Override public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
int accent = getAccentColor() | 0xFF000000;
renderCustomBackground(ctx, this.width, this.height, accent, cfg.bgIndex);
SunFont.drawScaledText(ctx, this.client, "Одиночная игра", 56, 22, 1.35f, 0xFFFFFFFF, false);
String topRight = this.client.getSession().getUsername() + "   •   " + LocalTime.now().format(TIME_FMT);
drawCleanText(ctx, this.client, topRight, this.width - SunFont.getWidth(this.client, topRight) - 42, 25, 0xFFCBD5E1, false);
smoothScrollIndex = MathHelper.lerp(0.18f, smoothScrollIndex, Math.max(0, selectedIndex - 2));
if (worlds.isEmpty()) {
drawSmoothRect(ctx, 56, 64, 104, 104, 20, 0xE611131C);
drawCleanText(ctx, this.client, "Нет миров", 108, 112, 0xFF94A3B8, true);
} else {
for (int i = 0; worlds.size() > i; i++) {
LevelSummary sum = worlds.get(i);
boolean sel = (i == selectedIndex);
int cw = sel ? 104 : 78, cx = (int) (56 + (i - smoothScrollIndex) * 94), cy = sel ? 56 : 70;
if (-120 > cx || cx > this.width + 40) continue;
drawSmoothRect(ctx, cx, cy, cw, cw, 20, sel ? 0xFF1A1E2E : 0xDC11131C);
Identifier icon = getWorldIcon(sum);
int pad = sel ? 8 : 6, iconSz = cw - pad * 2;
if (icon != null) ctx.drawTexture(RenderPipelines.GUI_TEXTURED, icon, cx + pad, cy + pad, 0f, 0f, iconSz, iconSz, iconSz, iconSz);
else SunModels3D.drawPlayerBadge2D(ctx, cx + cw / 2 - 18, cy + cw / 2 - 18, 36, accent);
if (sel) drawCleanText(ctx, this.client, this.client.textRenderer.trimToWidth(sum.getDisplayName(), 150), cx + cw + 14, cy + 84, 0xFFFFFFFF, false);
}
LevelSummary cur = worlds.get(MathHelper.clamp(selectedIndex, 0, worlds.size() - 1));
drawSmoothRect(ctx, 56, 188, this.width - 96, this.height - 246, 18, 0xE60D0E14);
SunFont.drawScaledText(ctx, this.client, cur.getDisplayName(), 74, 202, 1.55f, 0xFFFFFFFF, false);
drawCleanText(ctx, this.client, "Режим: " + cur.getGameMode().getTranslatableName().getString() + "   •   Версия: " + cur.getVersion().getString(), 74, 224, accent, false);
drawCleanText(ctx, this.client, "Последний запуск: " + DATE_FMT.format(Instant.ofEpochMilli(cur.getLastPlayed()).atZone(ZoneId.systemDefault())), 74, 242, 0xFFCBD5E1, false);
}
int bottomY = this.height - 46;
drawSmoothRect(ctx, 56, bottomY, 128, 28, 14, accent);
drawCleanText(ctx, this.client, "Играть", 120, bottomY + 10, 0xFF000000, true);
drawPs5SubBtn(ctx, 194, bottomY, 134, 28, "Создать новый мир", mouseX, mouseY);
drawPs5SubBtn(ctx, 336, bottomY, 84, 28, "Удалить", mouseX, mouseY);
drawPs5SubBtn(ctx, this.width - 116, bottomY, 76, 28, "Назад", mouseX, mouseY);
}
private void drawPs5SubBtn(DrawContext ctx, int x, int y, int w, int h, String txt, int mx, int my) {
boolean hov = inside(mx, my, x, y, w, h);
drawSmoothRect(ctx, x, y, w, h, h / 2, hov ? 0xF0222634 : 0xDC131620);
drawCleanText(ctx, this.client, txt, x + w / 2, y + (h - 7) / 2, hov ? 0xFFFFFFFF : 0xFFCBD5E1, true);
}
}
}
