package com.sunvisuals;

import com.sunvisuals.core.VisualConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class SunMenus {

    public static boolean splashCompletedOnce = false;
    public static boolean pressAnyKeyPassed = false;

    public static String getDisplayNickname(MinecraftClient client) {
        if (VisualConfig.INSTANCE.customAccountName != null && !VisualConfig.INSTANCE.customAccountName.isBlank()) {
            return VisualConfig.INSTANCE.customAccountName.trim();
        }
        if (client != null && client.getSession() != null) {
            return client.getSession().getUsername();
        }
        return "Player";
    }

    /**
     * Первый запуск игры -> «Здравствуйте, <Ник>».
     * Заход на сервер / перезагрузка ресурсов -> тёмное полупрозрачное стекло + гладкая полоска (никакого красного экрана Mojang!).
     */
    public static void renderCustomSplash(DrawContext ctx, int width, int height, float progress, float alpha) {
        MinecraftClient client = MinecraftClient.getInstance();
        int a = MathHelper.clamp((int) (alpha * 255.0f), 0, 255);
        if (a <= 2) return;

        int centerX = width / 2;
        int centerY = height / 2;

        if (splashCompletedOnce) {
            ctx.fill(0, 0, width, height, (Math.min(a, 185) << 24) | 0x090B10);
            int barW = 200;
            int barH = 5;
            int barX = centerX - barW / 2;
            int barY = centerY;

            SunRender2D.drawRoundedRect(ctx, barX, barY, barW, barH, 3, (Math.min(a, 180) << 24) | 0x1A1E29);
            int filledW = MathHelper.clamp((int) (barW * MathHelper.clamp(progress, 0.0f, 1.0f)), 0, barW);
            if (filledW > 2) {
                SunRender2D.drawRoundedRect(ctx, barX, barY, filledW, barH, 3, (a << 24) | (VisualConfig.INSTANCE.accentColor & 0x00FFFFFF));
            }
            return;
        }

        ctx.fillGradient(0, 0, width, height, (a << 24) | 0x1E1226, (a << 24) | 0x7A371C);
        String nick = getDisplayNickname(client);
        SunFont.drawScaledText(ctx, client, "Здравствуйте, " + nick, centerX, centerY - 6, 1.35f, (a << 24) | 0xFFFFD54F, true);

        int barW = 190;
        int barH = 4;
        int barX = centerX - barW / 2;
        int barY = centerY + 18;

        SunRender2D.drawRoundedRect(ctx, barX, barY, barW, barH, 2, (Math.min(a, 120) << 24) | 0x1A1412);
        int filledW = MathHelper.clamp((int) (barW * MathHelper.clamp(progress, 0.0f, 1.0f)), 0, barW);
        if (filledW > 2) {
            SunRender2D.drawRoundedRect(ctx, barX, barY, filledW, barH, 2, (a << 24) | 0xFFFF9E00);
        }

        if (progress >= 0.99f) {
            splashCompletedOnce = true;
        }
    }

    /**
     * Экран часов + живой обратный отсчёт до Нового 2027 года!
     */
    public static class PressAnyKeyScreen extends Screen {
        private long openTimeMs = System.currentTimeMillis();

        public PressAnyKeyScreen() {
            super(Text.literal("Welcome Clock"));
        }

        @Override
        protected void init() {
            super.init();
            openTimeMs = System.currentTimeMillis();
        }

        @Override
        public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
            float fade = MathHelper.clamp((System.currentTimeMillis() - openTimeMs) / 450.0f, 0.0f, 1.0f);
            int a = (int) (fade * 255.0f);

            SunAnimatedBg.render(ctx, this.width, this.height, a);
            ctx.fill(0, 0, this.width, this.height, (Math.min(a, 110) << 24) | 0x07090F);

            int cx = this.width / 2;
            int cy = this.height / 2;

            LocalDateTime now = LocalDateTime.now();
            String timeStr = now.format(DateTimeFormatter.ofPattern("HH:mm"));
            String dateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.forLanguageTag("ru")));

            SunFont.drawScaledText(ctx, client, timeStr, cx, cy - 34, 3.1f, (a << 24) | 0xFFFFFFFF, true);
            SunFont.drawScaledText(ctx, client, dateStr, cx, cy + 4, 0.95f, (Math.min(a, 210) << 24) | 0xFFB8C2D4, true);

            LocalDateTime nextNewYear = LocalDateTime.of(now.getYear() + 1, 1, 1, 0, 0, 0);
            Duration rem = Duration.between(now, nextNewYear);
            long days = rem.toDays();
            long hours = rem.toHoursPart();
            long mins = rem.toMinutesPart();
            long secs = rem.toSecondsPart();
            String countdown = String.format("До %d года: %d дн. %02d:%02d:%02d", now.getYear() + 1, days, hours, mins, secs);
            SunFont.drawScaledText(ctx, client, countdown, cx, cy + 24, 0.86f, (a << 24) | 0xFF80D8FF, true);
        }

        @Override
        public boolean keyPressed(KeyInput input) {
            pressAnyKeyPassed = true;
            if (client != null) client.setScreen(new SunMainMenuScreen());
            return true;
        }

        @Override
        public boolean mouseClicked(Click click, boolean doubled) {
            pressAnyKeyPassed = true;
            if (client != null) client.setScreen(new SunMainMenuScreen());
            return true;
        }
    }

    /**
     * Главное меню с чётким sunvisuals_bg.gif на фоне и гладкими кнопками без обводок.
     */
    public static class SunMainMenuScreen extends Screen {
        private long openTimeMs = System.currentTimeMillis();

                private static final String[] MAIN_BUTTONS = {
                "Одиночная игра",
                "Сетевая игра",
                "Визуалы"
        };

        public SunMainMenuScreen() {
            super(Text.literal("SunVisuals Main Menu"));
        }

        @Override
        protected void init() {
            super.init();
            openTimeMs = System.currentTimeMillis();
        }

        @Override
        public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
            float fade = MathHelper.clamp((System.currentTimeMillis() - openTimeMs) / 400.0f, 0.0f, 1.0f);
            int a = (int) (fade * 255.0f);

            SunAnimatedBg.render(ctx, this.width, this.height, a);

            int splitX = (int) (this.width * 0.68f);
            ctx.fill(splitX, 0, this.width, this.height, (Math.min(a, 238) << 24) | 0x0B0D14);

            int panelW = this.width - splitX;
            int panelCx = splitX + panelW / 2;
            int startY = this.height / 2 - 58;

            SunFont.drawScaledText(ctx, client, "SUNVISUALS", panelCx, startY - 26, 1.30f, (a << 24) | 0xFFFFFFFF, true);

            int btnW = Math.min(168, panelW - 32);
            int btnH = 20;
            int bx = panelCx - btnW / 2;

            for (int i = 0; i < MAIN_BUTTONS.length; i++) {
                int by = startY + i * 25;
                boolean hov = isHov(mouseX, mouseY, bx, by, btnW, btnH);
                int bg = hov ? ((a << 24) | 0x242A3B) : ((Math.min(a, 220) << 24) | 0x151924);
                int txtCol = hov ? ((a << 24) | 0xFFFFD54F) : ((a << 24) | 0xFFE6ECF5);
                SunRender2D.drawRoundedRect(ctx, bx, by, btnW, btnH, 6, bg);
                SunFont.drawScaledText(ctx, client, MAIN_BUTTONS[i], panelCx, by + 6, 0.84f, txtCol, true);
            }

            int rowY = startY + 3 * 25;
            int halfW = (btnW - 6) / 2;

            boolean hovSet = isHov(mouseX, mouseY, bx, rowY, halfW, btnH);
            SunRender2D.drawRoundedRect(ctx, bx, rowY, halfW, btnH, 6, hovSet ? ((a << 24) | 0x242A3B) : ((Math.min(a, 220) << 24) | 0x151924));
            SunFont.drawScaledText(ctx, client, "Настройки", bx + halfW / 2, rowY + 6, 0.80f, (a << 24) | 0xFFE6ECF5, true);

            int quitX = bx + halfW + 6;
            boolean hovQuit = isHov(mouseX, mouseY, quitX, rowY, halfW, btnH);
            SunRender2D.drawRoundedRect(ctx, quitX, rowY, halfW, btnH, 6, hovQuit ? ((a << 24) | 0x3A1E24) : ((Math.min(a, 220) << 24) | 0x151924));
            SunFont.drawScaledText(ctx, client, "Выйти", quitX + halfW / 2, rowY + 6, 0.80f, (a << 24) | 0xFFE6ECF5, true);

            String accText = getDisplayNickname(client);
            SunFont.drawScaledText(ctx, client, accText, panelCx, rowY + 28, 0.78f, (Math.min(a, 180) << 24) | 0xFF8C96A8, true);
        }

        @Override
        public boolean mouseClicked(Click click, boolean doubled) {
            if (click.button() != 0 || client == null) return super.mouseClicked(click, doubled);
            double mx = click.x(), my = click.y();

            int splitX = (int) (this.width * 0.68f);
            int panelW = this.width - splitX;
            int panelCx = splitX + panelW / 2;
            int startY = this.height / 2 - 58;
            int btnW = Math.min(168, panelW - 32);
            int btnH = 20;
            int bx = panelCx - btnW / 2;

            if (isHov(mx, my, bx, startY, btnW, btnH)) {
                client.setScreen(VisualConfig.INSTANCE.ps5MenusEnabled ? new Ps5SelectScreen(this, false) : new SelectWorldScreen(this));
                return true;
            }
if (isHov(mx, my, bx, startY + 25, btnW, btnH)) {
client.setScreen(VisualConfig.INSTANCE.ps5MenusEnabled ? new Ps5SelectScreen(this, true) : new MultiplayerScreen(this));
return true;
}
if (isHov(mx, my, bx, startY + 50, btnW, btnH)) {
client.setScreen(new CsGuiScreen());
return true;
}
int rowY = startY + 75;
int halfW = (btnW - 6) / 2;
if (isHov(mx, my, bx, rowY, halfW, btnH)) {
client.setScreen(new OptionsScreen(this, client.options));
return true;
}
if (isHov(mx, my, bx + halfW + 6, rowY, halfW, btnH)) {
client.scheduleStop();
return true;
}
return super.mouseClicked(click, doubled);
}
}
private static boolean isHov(double mx, double my, int x, int y, int w, int h) {
return mx >= x && mx <= x + w && my >= y && my <= y + h;
}
}
