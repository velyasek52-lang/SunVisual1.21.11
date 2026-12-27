package com.sunvisuals;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.world.CreateWorldScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.option.ServerList;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.level.storage.LevelSummary;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class Ps5SelectScreen extends Screen {

    private final Screen parent;
    private boolean isMultiplayerTab;
    private int selectedIndex = 0;

    private final List<LevelSummary> worlds = new ArrayList<>();
    private final List<ServerInfo> servers = new ArrayList<>();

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
        } catch (Exception ignored) {
        }

        try {
            ServerList list = new ServerList(client);
            list.loadFile();
            for (int i = 0; i < list.size(); i++) {
                servers.add(list.get(i));
            }
        } catch (Exception ignored) {
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;

        // Атмосферный фон в стиле PS5 (глубокий космос + фиолетово-золотое сияние)
        ctx.fillGradient(0, 0, this.width, this.height, 0xFF0A0D18, 0xFF1F122B);

        // Верхняя панель PS5: Вкладки «Одиночная игра | Сетевая игра» слева, время и профиль справа
        SunFont.drawScaledText(ctx, client, "Одиночная игра", 34, 18, 1.05f, !isMultiplayerTab ? 0xFFFFFFFF : 0xFF7A8599, false);
        SunFont.drawScaledText(ctx, client, "Сетевая игра", 148, 18, 1.05f, isMultiplayerTab ? 0xFFFFFFFF : 0xFF7A8599, false);

        String clock = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        String nick = SunMenus.getDisplayNickname(client);
        SunFont.drawScaledText(ctx, client, nick + "   " + clock, this.width - 34 - SunFont.getWidth(client, nick + "   " + clock), 18, 0.95f, 0xFFE6ECF5, false);

        // Горизонтальная лента карточек PS5 сверху (как на 3-м фото)
        int cardY = 46;
        int startX = 34;
        int totalItems = isMultiplayerTab ? (servers.size() + 1) : (worlds.size() + 1);
        selectedIndex = MathHelper.clamp(selectedIndex, 0, Math.max(0, totalItems - 1));

        for (int i = 0; i < totalItems; i++) {
            boolean sel = (i == selectedIndex);
            int size = sel ? 62 : 48;
            int cx = startX + i * 68;
            if (cx > this.width - 50) break;

            int bg = sel ? 0xFF232A3D : 0xCC131722;
            ctx.fill(cx, cardY, cx + size, cardY + size, bg);
            if (sel) {
                // Белая рамка выделения PS5
                ctx.fill(cx - 2, cardY - 2, cx + size + 2, cardY, 0xFFFFFFFF);
                ctx.fill(cx - 2, cardY + size, cx + size + 2, cardY + size + 2, 0xFFFFFFFF);
                ctx.fill(cx - 2, cardY, cx, cardY + size, 0xFFFFFFFF);
                ctx.fill(cx + size, cardY, cx + size + 2, cardY + size, 0xFFFFFFFF);
            }

            String label;
            if (i == 0) {
                label = isMultiplayerTab ? "+ Сервер" : "+ Мир";
                SunFont.drawScaledText(ctx, client, "+", cx + size / 2, cardY + size / 2 - 8, 1.4f, 0xFFFFD54F, true);
            } else {
                label = isMultiplayerTab ? servers.get(i - 1).name : worlds.get(i - 1).getDisplayName();
                SunMenus.renderBrightSunLogo(ctx, cx + size / 2, cardY + size / 2, sel ? 14.0f : 10.0f, time + i, 1.0f);
            }

            if (sel) {
                SunFont.drawScaledText(ctx, client, label, cx + size + 12, cardY + size - 14, 0.95f, 0xFFE6ECF5, false);
            }
        }

        // Нижняя герой-карточка выбранного мира/сервера (крупный заголовок + кнопка «Играть» в стиле PS5)
        int heroY = this.height - 115;
        String heroTitle;
        String heroSub;

        if (selectedIndex == 0) {
            heroTitle = isMultiplayerTab ? "Добавить или открыть список серверов" : "Создать новый игровой мир";
            heroSub = isMultiplayerTab ? "Перейти к полному управлению серверами Minecraft" : "Настроить генерацию, режим игры и запустить мир";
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

        // Кнопка «Играть» в стиле PS5 (овальная светлая капсула)
        int playX = 38;
        int playY = heroY + 46;
        int playW = 140;
        int playH = 26;
        boolean hovPlay = mouseX >= playX && mouseX <= playX + playW && mouseY >= playY && mouseY <= playY + playH;

        ctx.fill(playX, playY, playX + playW, playY + playH, hovPlay ? 0xFFFFFFFF : 0xDDE6ECF5);
        SunFont.drawScaledText(ctx, client, "Играть", playX + playW / 2, playY + 8, 1.05f, 0xFF0A0D18, true);

        // Кнопка «Ванильный список» рядом
        int listX = playX + playW + 12;
        ctx.fill(listX, playY, listX + 130, playY + playH, 0x66FFFFFF);
        SunFont.drawScaledText(ctx, client, "Полный список", listX + 65, playY + 8, 0.90f, 0xFFFFFFFF, true);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() != 0 || client == null) return super.mouseClicked(click, doubled);
        double mx = click.x(), my = click.y();

        // Переключение вкладок сверху
        if (my >= 10 && my <= 36) {
            if (mx >= 30 && mx <= 135) {
                isMultiplayerTab = false;
                selectedIndex = 0;
                return true;
            }
            if (mx >= 145 && mx <= 250) {
                isMultiplayerTab = true;
                selectedIndex = 0;
                return true;
            }
        }

        // Клик по карточкам в ленте PS5
        int cardY = 46;
        int startX = 34;
        int totalItems = isMultiplayerTab ? (servers.size() + 1) : (worlds.size() + 1);
        for (int i = 0; i < totalItems; i++) {
            int size = (i == selectedIndex) ? 62 : 48;
            int cx = startX + i * 68;
            if (mx >= cx && mx <= cx + size && my >= cardY && my <= cardY + size) {
                if (selectedIndex == i) {
                    launchSelected();
                } else {
                    selectedIndex = i;
                }
                return true;
            }
        }

        // Кнопка «Играть» и «Полный список»
        int playX = 38;
        int playY = this.height - 69;
        if (mx >= playX && mx <= playX + 140 && my >= playY && my <= playY + 26) {
            launchSelected();
            return true;
        }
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
        if (input.key() == GLFW.GLFW_KEY_RIGHT) {
            selectedIndex = (selectedIndex + 1) % Math.max(1, totalItems);
            return true;
        }
        if (input.key() == GLFW.GLFW_KEY_LEFT) {
            selectedIndex = (selectedIndex - 1 + Math.max(1, totalItems)) % Math.max(1, totalItems);
            return true;
        }
        if (input.key() == GLFW.GLFW_KEY_ENTER) {
            launchSelected();
            return true;
        }
        if (input.key() == GLFW.GLFW_KEY_ESCAPE && client != null) {
            client.setScreen(parent);
            return true;
        }
        return super.keyPressed(input);
    }

    private void launchSelected() {
        if (client == null) return;
        if (selectedIndex == 0) {
            if (isMultiplayerTab) {
                client.setScreen(new MultiplayerScreen(this));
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
