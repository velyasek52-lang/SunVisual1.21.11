package com.sunvisuals;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.world.CreateWorldScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.network.MultiplayerServerListPinger;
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

    private final List<LevelSummary> worlds = new ArrayList<>();
    private final List<ServerInfo> servers = new ArrayList<>();
    private final Map<String, Identifier> iconCache = new HashMap<>();
    private final MultiplayerServerListPinger pinger = new MultiplayerServerListPinger();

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

    @Override
    public void tick() {
        super.tick();
        pinger.tick();
        // Подхватываем иконки серверов, как только фоновый пинг их скачал
        for (int i = 0; i < servers.size(); i++) {
            registerServerFavicon(servers.get(i), i);
        }
    }

    @Override
    public void removed() {
        pinger.cancel();
        super.removed();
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
                if (srv.getFavicon() == null) {
                    new Thread(() -> {
                        try {
                            pinger.add(srv, () -> {}, () -> {});
                        } catch (Exception ignored) {
                        }
                    }, "SunVisuals-Ping-" + i).start();
                }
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
        // Твой кастомный фон sunvisuals_bg.gif с мягким затемнением для читаемости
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

        // Плавная 60+ FPS интерполяция горизонтальной прокрутки ленты PS5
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
            heroTitle = isMultiplayerTab ? "Добавить или открыть список серверов" : "Создать новый игровой мир";
            heroSub = isMultiplayerTab ? "Управление серверами Minecraft" : "Настройка и запуск нового мира";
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
SunFont.drawScaledText(ctx, client, "Играть", playX + playW / 2, playY + 8, 1.05f, 0xFF0A0D18, true);
int listX = playX + playW + 12;
SunRender2D.drawRoundedRect(ctx, listX, playY, 130, playH, 13, 0x44FFFFFF);
SunFont.drawScaledText(ctx, client, "Полный список", listX + 65, playY + 8, 0.90f, 0xFFFFFFFF, true);
}
@Override
public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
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
@Override
public boolean keyPressed(KeyInput input) {
int totalItems = isMultiplayerTab ? (servers.size() + 1) : (worlds.size() + 1);
if (input.key() == GLFW.GLFW_KEY_RIGHT) { selectedIndex = (selectedIndex + 1) % Math.max(1, totalItems); return true; }
if (input.key() == GLFW.GLFW_KEY_LEFT) { selectedIndex = (selectedIndex - 1 + Math.max(1, totalItems)) % Math.max(1, totalItems); return true; }
if (input.key() == GLFW.GLFW_KEY_ENTER) { launchSelected(); return true; }
if (input.key() == GLFW.GLFW_KEY_ESCAPE && client != null) { client.setScreen(parent); return true; }
return super.keyPressed(input);
}
private void launchSelected() {
if (client == null) return;
if (selectedIndex == 0) {
if (isMultiplayerTab) client.setScreen(new MultiplayerScreen(this));
else CreateWorldScreen.show(client, () -> client.setScreen(this));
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
