package com.sunvisuals;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.world.CreateWorldScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.option.ServerList;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.level.storage.LevelSummary;
import org.lwjgl.glfw.GLFW;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Ps5SelectScreen extends Screen {

    private final Screen parent;
    private boolean isMultiplayerTab;
    private int selectedIndex = 0;
    private float smoothScrollX = 0.0f;

    // Кастомное окно добавления сервера (Имя + IP)
    private boolean showAddServerModal = false;
    private int activeInputField = 0; // 0 = Имя, 1 = IP
    private String inputServerName = "Сервер Minecraft";
    private String inputServerIp = "";

    private final List<LevelSummary> worlds = new ArrayList<>();
    private final List<ServerInfo> servers = new ArrayList<>();
    private final Map<String, Identifier> iconCache = new HashMap<>();

    public Ps5SelectScreen(Screen parent, boolean startMultiplayer) {
        super(Text.literal("PS5 Hub"));
        this.parent = parent;
        this.isMultiplayerTab = startMultiplayer;
    }

    @Override
    protected void init() {
        super.init();
        loadWorldsAndServers();
    }

    private void loadWorldsAndServers() {
        worlds.clear();
        servers.clear();
        if (client == null) return;

        try {
            var levelList = client.getLevelStorage().getLevelList();
            worlds.addAll(client.getLevelStorage().loadSummaries(levelList).join());
            for (int i = 0; i < worlds.size(); i++) {
                registerWorldIcon(worlds.get(i), i);
            }
        } catch (Exception ignored) {
        }

        try {
            ServerList list = new ServerList(client);
            list.loadFile();
            for (int i = 0; i < list.size(); i++) {
                ServerInfo srv = list.get(i);
                servers.add(srv);
                registerServerFavicon(srv, i);
            }
        } catch (Exception ignored) {
        }
    }

    private void registerWorldIcon(LevelSummary world, int idx) {
        if (client == null || world == null) return;
        String key = "world_" + world.getName();
        if (iconCache.containsKey(key)) return;

        try {
            Path iconPath = world.getIconPath();
            if (iconPath != null && Files.isRegularFile(iconPath)) {
                try (InputStream is = Files.newInputStream(iconPath)) {
                    NativeImage img = NativeImage.read(is);
                    Identifier id = Identifier.of("sunvisuals", "ps5_world_" + idx);
                    client.getTextureManager().registerTexture(id, new NativeImageBackedTexture(() -> key, img));
                    iconCache.put(key, id);
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void registerServerFavicon(ServerInfo srv, int idx) {
        if (client == null || srv == null) return;
        String key = "srv_" + srv.address + "_" + idx;
        if (iconCache.containsKey(key)) return;

                byte[] iconBytes = srv.getFavicon();
        if (iconBytes == null || iconBytes.length == 0) return;

        try (ByteArrayInputStream bais = new ByteArrayInputStream(iconBytes)) {
            NativeImage img = NativeImage.read(bais);
            Identifier id = Identifier.of("sunvisuals", "ps5_srv_" + idx);
            client.getTextureManager().registerTexture(id, new NativeImageBackedTexture(() -> key, img));
            iconCache.put(key, id);
        } catch (Exception ignored) {
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        SunAnimatedBg.render(ctx, this.width, this.height, 255);
        ctx.fill(0, 0, this.width, this.height, 0x88080A12);

        SunFont.drawScaledText(ctx, client, "Одиночная игра", 34, 18, 1.05f, !isMultiplayerTab ? 0xFFFFFFFF : 0xFF8C96A8, false);
        SunFont.drawScaledText(ctx, client, "Сетевая игра", 148, 18, 1.05f, isMultiplayerTab ? 0xFFFFFFFF : 0xFF8C96A8, false);

        String clock = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        String nick = SunMenus.getDisplayNickname(client);
        SunFont.drawScaledText(ctx, client, nick + "   " + clock, this.width - 34 - SunFont.getWidth(client, nick + "   " + clock), 18, 0.95f, 0xFFE6ECF5, false);

        int cardY = 48;
        int startX = 34;
        int totalItems = isMultiplayerTab ? (servers.size() + 1) : (worlds.size() + 1);
        selectedIndex = MathHelper.clamp(selectedIndex, 0, Math.max(0, totalItems - 1));

        float targetScroll = Math.max(0, selectedIndex - 2) * 70.0f;
        smoothScrollX = MathHelper.lerp(0.18f, smoothScrollX, targetScroll);

        for (int i = 0; i < totalItems; i++) {
            boolean sel = (i == selectedIndex);
            int size = sel ? 64 : 50;
            int cx = (int) (startX + i * 70 - smoothScrollX);
            if (cx + size < 16 || cx > this.width - 24) continue;

            int bg = sel ? 0xE6232A3D : 0xCC131722;
            SunRender2D.drawGlassPanel(ctx, cx, cardY, size, size, 12, bg);

            String label;
            if (i == 0) {
                label = isMultiplayerTab ? "+ Сервер" : "+ Мир";
                SunFont.drawScaledText(ctx, client, "+", cx + size / 2, cardY + size / 2 - 8, 1.4f, 0xFFFFD54F, true);
            } else if (isMultiplayerTab) {
                ServerInfo srv = servers.get(i - 1);
                label = srv.name;
                Identifier favId = iconCache.get("srv_" + srv.address + "_" + (i - 1));
                if (favId != null) {
                    int pad = 4;
                    ctx.drawTexture(RenderPipelines.GUI_TEXTURED, favId, cx + pad, cardY + pad, 0.0f, 0.0f, size - pad * 2, size - pad * 2, size - pad * 2, size - pad * 2);
                } else {
                    String initial = label.isEmpty() ? "S" : label.substring(0, 1).toUpperCase();
                    SunFont.drawScaledText(ctx, client, initial, cx + size / 2, cardY + size / 2 - 7, sel ? 1.55f : 1.25f, 0xFF90CAF9, true);
                }
            } else {
                LevelSummary w = worlds.get(i - 1);
                label = w.getDisplayName();
                Identifier worldIconId = iconCache.get("world_" + w.getName());
                if (worldIconId != null) {
                    int pad = 4;
                    ctx.drawTexture(RenderPipelines.GUI_TEXTURED, worldIconId, cx + pad, cardY + pad, 0.0f, 0.0f, size - pad * 2, size - pad * 2, size - pad * 2, size - pad * 2);
                } else {
                    String initial = label.isEmpty() ? "W" : label.substring(0, 1).toUpperCase();
                    SunFont.drawScaledText(ctx, client, initial, cx + size / 2, cardY + size / 2 - 7, sel ? 1.55f : 1.25f, 0xFFA5D6A7, true);
                }
            }

            if (sel) {
                SunFont.drawScaledText(ctx, client, label, cx + size + 12, cardY + size - 14, 0.95f, 0xFFE6ECF5, false);
            }
        }

        int heroY = this.height - 115;
        String heroTitle;
        String heroSub;

        if (selectedIndex == 0) {
            heroTitle = isMultiplayerTab ? "Добавить новый сервер" : "Создать новый игровой мир";
            heroSub = isMultiplayerTab ? "Быстрое добавление по имени и IP-адресу" : "Настройка и запуск нового мира";
        } else if (isMultiplayerTab) {
            ServerInfo srv = servers.get(selectedIndex - 1);
            heroTitle = srv.name;
            heroSub = "IP: " + srv.address;
        } else {
            LevelSummary w = worlds.get(selectedIndex - 1);
            heroTitle = w.getDisplayName();
            heroSub = "Папка: " + w.getName();
        }

        SunFont.drawScaledText(ctx, client, heroTitle, 38, heroY, 1.65f, 0xFFFFFFFF, false);
        SunFont.drawScaledText(ctx, client, heroSub, 38, heroY + 24, 0.90f, 0xFFB0B8C8, false);

        int playX = 38;
        int playY = heroY + 46;
        int playW = 140;
        int playH = 26;
        boolean hovPlay = mouseX >= playX && mouseX <= playX + playW && mouseY >= playY && mouseY <= playY + playH;

        SunRender2D.drawRoundedRect(ctx, playX, playY, playW, playH, 13, hovPlay ? 0xFFFFFFFF : 0xDDE6ECF5);
        SunFont.drawScaledText(ctx, client, selectedIndex == 0 && isMultiplayerTab ? "Добавить" : "Играть", playX + playW / 2, playY + 8, 1.05f, 0xFF0A0D18, true);

        int listX = playX + playW + 12;
        SunRender2D.drawRoundedRect(ctx, listX, playY, 130, playH, 13, 0x44FFFFFF);
        SunFont.drawScaledText(ctx, client, "Полный список", listX + 65, playY + 8, 0.90f, 0xFFFFFFFF, true);

        // Кастомное стеклянное окно добавления сервера (Имя + IP)
if (showAddServerModal) {
ctx.fill(0, 0, this.width, this.height, 0xAA05070C);
int mw = 260, mh = 152;
int mx = (this.width - mw) / 2;
int my = (this.height - mh) / 2;
boolean blink = (System.currentTimeMillis() / 500L) % 2 == 0;
SunRender2D.drawGlassPanel(ctx, mx, my, mw, mh, 14, 0xF50C0F17);
SunFont.drawScaledText(ctx, client, "Добавить сервер", mx + mw / 2, my + 14, 1.05f, 0xFFFFFFFF, true);
SunFont.drawScaledText(ctx, client, "Название сервера", mx + 16, my + 36, 0.75f, 0xFF8C96A8, false);
SunRender2D.drawRoundedRect(ctx, mx + 16, my + 48, mw - 32, 20, 6, activeInputField == 0 ? 0xFF1F2638 : 0xFF141824);
SunFont.drawScaledText(ctx, client, inputServerName + (activeInputField == 0 && blink ? "|" : ""), mx + 22, my + 54, 0.80f, 0xFFFFFFFF, false);
SunFont.drawScaledText(ctx, client, "Адрес сервера (IP)", mx + 16, my + 74, 0.75f, 0xFF8C96A8, false);
SunRender2D.drawRoundedRect(ctx, mx + 16, my + 86, mw - 32, 20, 6, activeInputField == 1 ? 0xFF1F2638 : 0xFF141824);
String ipShown = inputServerIp.isEmpty() && activeInputField != 1 ? "mc.hypixel.net" : (inputServerIp + (activeInputField == 1 && blink ? "|" : ""));
SunFont.drawScaledText(ctx, client, ipShown, mx + 22, my + 92, 0.80f, inputServerIp.isEmpty() && activeInputField != 1 ? 0xFF5D667A : 0xFFFFD54F, false);
int btnW2 = (mw - 40) / 2;
SunRender2D.drawRoundedRect(ctx, mx + 16, my + 118, btnW2, 22, 7, 0xFF00E5FF);
SunFont.drawScaledText(ctx, client, "Сохранить", mx + 16 + btnW2 / 2, my + 125, 0.85f, 0xFF0A0D18, true);
SunRender2D.drawRoundedRect(ctx, mx + 24 + btnW2, my + 118, btnW2, 22, 7, 0xFF1A1F2E);
SunFont.drawScaledText(ctx, client, "Отмена", mx + 24 + btnW2 + btnW2 / 2, my + 125, 0.85f, 0xFFE6ECF5, true);
}
}
@Override
public boolean charTyped(CharInput input) {
if (showAddServerModal) {
char chr = (char) input.codepoint();
if (chr >= 32) {
if (activeInputField == 0 && inputServerName.length() < 32) inputServerName += chr;
else if (activeInputField == 1 && inputServerIp.length() < 64) inputServerIp += chr;
}
return true;
}
return super.charTyped(input);
}
@Override
public boolean keyPressed(KeyInput input) {
if (showAddServerModal) {
if (input.key() == GLFW.GLFW_KEY_ESCAPE) {
showAddServerModal = false;
return true;
}
if (input.key() == GLFW.GLFW_KEY_TAB) {
activeInputField = (activeInputField + 1) % 2;
return true;
}
if (input.key() == GLFW.GLFW_KEY_ENTER) {
saveNewServerFromModal();
return true;
}
if (input.key() == GLFW.GLFW_KEY_BACKSPACE) {
if (activeInputField == 0 && !inputServerName.isEmpty()) {
inputServerName = inputServerName.substring(0, inputServerName.length() - 1);
} else if (activeInputField == 1 && !inputServerIp.isEmpty()) {
inputServerIp = inputServerIp.substring(0, inputServerIp.length() - 1);
}
return true;
}
return true;
}
int totalItems = isMultiplayerTab ? (servers.size() + 1) : (worlds.size() + 1);
if (input.key() == GLFW.GLFW_KEY_RIGHT) { selectedIndex = (selectedIndex + 1) % Math.max(1, totalItems); return true; }
if (input.key() == GLFW.GLFW_KEY_LEFT) { selectedIndex = (selectedIndex - 1 + Math.max(1, totalItems)) % Math.max(1, totalItems); return true; }
if (input.key() == GLFW.GLFW_KEY_ENTER) { launchSelected(); return true; }
if (input.key() == GLFW.GLFW_KEY_ESCAPE && client != null) { client.setScreen(parent); return true; }
return super.keyPressed(input);
}
@Override
public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
if (showAddServerModal) return true;
int totalItems = isMultiplayerTab ? (servers.size() + 1) : (worlds.size() + 1);
if (totalItems <= 1) return true;
int dir = verticalAmount < 0 ? 1 : -1;
selectedIndex = MathHelper.clamp(selectedIndex + dir, 0, totalItems - 1);
return true;
}
@Override
public boolean mouseClicked(Click click, boolean doubled) {
if (click.button() != 0 || client == null) return super.mouseClicked(click, doubled);
double mx = click.x(), my = click.y();
if (showAddServerModal) {
int mw = 260, mh = 152;
int boxX = (this.width - mw) / 2;
int boxY = (this.height - mh) / 2;
int btnW2 = (mw - 40) / 2;
if (mx >= boxX + 16 && mx <= boxX + mw - 16 && my >= boxY + 48 && my <= boxY + 68) {
activeInputField = 0; return true;
}
if (mx >= boxX + 16 && mx <= boxX + mw - 16 && my >= boxY + 86 && my <= boxY + 106) {
activeInputField = 1; return true;
}
if (mx >= boxX + 16 && mx <= boxX + 16 + btnW2 && my >= boxY + 118 && my <= boxY + 140) {
saveNewServerFromModal(); return true;
}
if (mx >= boxX + 24 + btnW2 && mx <= boxX + mw - 16 && my >= boxY + 118 && my <= boxY + 140) {
showAddServerModal = false; return true;
}
return true;
}
if (my >= 10 && my <= 36) {
if (mx >= 30 && mx <= 135) { isMultiplayerTab = false; selectedIndex = 0; return true; }
if (mx >= 145 && mx <= 250) { isMultiplayerTab = true; selectedIndex = 0; return true; }
}
int cardY = 48;
int startX = 34;
int totalItems = isMultiplayerTab ? (servers.size() + 1) : (worlds.size() + 1);
for (int i = 0; i < totalItems; i++) {
int size = (i == selectedIndex) ? 64 : 50;
int cx = (int) (startX + i * 70 - smoothScrollX);
if (mx >= cx && mx <= cx + size && my >= cardY && my <= cardY + size) {
if (selectedIndex == i) launchSelected();
else selectedIndex = i;
return true;
}
}
int playX = 38;
int playY = this.height - 69;
if (mx >= playX && mx <= playX + 140 && my >= playY && my <= playY + 26) { launchSelected(); return true; }
int listX = playX + 152;
if (mx >= listX && mx <= listX + 130 && my >= playY && my <= playY + 26) {
client.setScreen(isMultiplayerTab ? new MultiplayerScreen(parent) : new SelectWorldScreen(parent));
return true;
}
return super.mouseClicked(click, doubled);
}
private void saveNewServerFromModal() {
if (client == null || inputServerIp.trim().isEmpty()) {
showAddServerModal = false;
return;
}
String name = inputServerName.trim().isEmpty() ? "Сервер Minecraft" : inputServerName.trim();
String ip = inputServerIp.trim();
ServerList list = new ServerList(client);
list.loadFile();
list.add(new ServerInfo(name, ip, ServerInfo.ServerType.OTHER), false);
list.saveFile();
showAddServerModal = false;
loadWorldsAndServers();
selectedIndex = servers.size();
}
private void launchSelected() {
if (client == null) return;
if (selectedIndex == 0) {
if (isMultiplayerTab) {
inputServerName = "Сервер Minecraft";
inputServerIp = "";
activeInputField = 1;
showAddServerModal = true;
} else {
CreateWorldScreen.show(client, () -> client.setScreen(this));
}
return;
}
if (isMultiplayerTab && selectedIndex - 1 < servers.size()) {
ServerInfo srv = servers.get(selectedIndex - 1);
ConnectScreen.connect(this, client, ServerAddress.parse(srv.address), srv, false, null);
} else if (!isMultiplayerTab && selectedIndex - 1 < worlds.size()) {
LevelSummary w = worlds.get(selectedIndex - 1);
client.createIntegratedServerLoader().start(w.getName(), () -> client.setScreen(this));
}
}
}
