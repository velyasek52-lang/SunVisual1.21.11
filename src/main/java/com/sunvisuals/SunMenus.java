package com.sunvisuals;

import com.sunvisuals.core.VisualConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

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
     * Кастомная загрузка с ярким солнцем и приветствием «Здравствуйте, <Ник>».
     */
    public static void renderCustomSplash(DrawContext ctx, int width, int height, float progress, float alpha) {
        MinecraftClient client = MinecraftClient.getInstance();
        int a = MathHelper.clamp((int) (alpha * 255.0f), 0, 255);
        if (a <= 2) return;

        ctx.fillGradient(0, 0, width, height, (a << 24) | 0x07080C, (a << 24) | 0x160E09);

        int centerX = width / 2;
        int centerY = height / 2 - 24;
        float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;

        renderBrightSunLogo(ctx, centerX, centerY, 36.0f, time, alpha);

        String nick = getDisplayNickname(client);
        SunFont.drawScaledText(ctx, client, "Здравствуйте, " + nick + "!", centerX, centerY + 52, 1.35f, (a << 24) | 0xFFFFFFFF, true);
        SunFont.drawScaledText(ctx, client, "SUNVISUALS 1.21.11", centerX, centerY + 72, 0.85f, (a << 24) | 0xFFFFD54F, true);

        int barW = 220;
        int barH = 5;
        int barX = centerX - barW / 2;
        int barY = centerY + 92;

        ctx.fill(barX, barY, barX + barW, barY + barH, (Math.min(a, 150) << 24) | 0x222633);
        int filledW = MathHelper.clamp((int) (barW * MathHelper.clamp(progress, 0.0f, 1.0f)), 0, barW);
        if (filledW > 0) {
            ctx.fillGradient(barX, barY, barX + filledW, barY + barH, (a << 24) | 0xFF6D00, (a << 24) | 0xFFEE58);
        }

        if (progress >= 0.99f) {
            splashCompletedOnce = true;
        }
    }

    /**
     * Экран «PRESS ANY KEY» сразу после загрузки.
     */
    public static class PressAnyKeyScreen extends Screen {
        public PressAnyKeyScreen() {
            super(Text.literal("Press Any Key"));
        }

        @Override
        public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
            float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
            ctx.fillGradient(0, 0, this.width, this.height, 0xFF07080C, 0xFF170F0A);

            int cx = this.width / 2;
            int cy = this.height / 2 - 20;
            renderBrightSunLogo(ctx, cx, cy, 40.0f, time, 1.0f);

            String nick = getDisplayNickname(client);
            SunFont.drawScaledText(ctx, client, "Здравствуйте, " + nick, cx, cy + 56, 1.25f, 0xFFFFFFFF, true);

            float pulse = 0.45f + 0.55f * Math.abs(MathHelper.sin(time * 3.0f));
            int alpha = MathHelper.clamp((int) (pulse * 255.0f), 80, 255);
            SunFont.drawScaledText(ctx, client, "PRESS ANY KEY", cx, cy + 86, 1.15f, (alpha << 24) | 0xFFFFD54F, true);
            SunFont.drawScaledText(ctx, client, "Нажмите любую клавишу или кнопку мыши", cx, cy + 104, 0.80f, 0xFF8C96A8, true);
        }

        @Override
        public boolean keyPressed(KeyInput input) {
            pressAnyKeyPassed = true;
            if (client != null) client.setScreen(new SunMainMenuScreen());
            return true;
        }

        @Override
        public boolean mouseClicked(net.minecraft.client.gui.Click click, boolean doubled) {
            pressAnyKeyPassed = true;
            if (client != null) client.setScreen(new SunMainMenuScreen());
            return true;
        }
    }

    /**
     * Главное меню как на 2-м фото:
     * Слева — тёмная сцена со светящимся пиксельно-лучевым солнцем.
     * Справа — панель с логотипом SUNVISUALS, кнопками и «Текущий аккаунт: <Ник>».
     */
    public static class SunMainMenuScreen extends Screen {
        private static final String[] BUTTONS = {
                "Одиночная игра",
                "Сетевая игра",
                "Визуалы (ClickGUI)",
                "Настройки",
                "Выйти из игры"
        };

        public SunMainMenuScreen() {
            super(Text.literal("SunVisuals Main Menu"));
        }

        @Override
        public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
            float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;

            // Разделение экрана: левая арт-часть (64%) и правая панель меню (36%)
            int splitX = (int) (this.width * 0.64f);

            // Левая часть: глубокий тёмно-синий/чёрный фон с мягким солнечным свечением в центре
            ctx.fillGradient(0, 0, splitX, this.height, 0xFF0A0D14, 0xFF141118);
            int artCx = splitX / 2;
            int artCy = this.height / 2;

            // Пиксельно-матричное светящееся солнце слева (в стиле 2-го фото)
            renderPixelMatrixSun(ctx, artCx, artCy, time);

            // Вертикальный разделитель
            ctx.fill(splitX, 0, splitX + 1, this.height, 0x22FFFFFF);

            // Правая панель управления
            ctx.fill(splitX + 1, 0, this.width, this.height, 0xFF0D0F14);

            int panelW = this.width - splitX;
            int panelCx = splitX + panelW / 2;
            int startY = this.height / 2 - 78;

            // Крупный пиксельный заголовок «☀ SUNVISUALS» над кнопками
            renderBrightSunLogo(ctx, panelCx - 66, startY - 22, 11.0f, time, 1.0f);
            SunFont.drawScaledText(ctx, client, "SUNVISUALS", panelCx + 12, startY - 28, 1.45f, 0xFFFFFFFF, true);

            // Кнопки (Одиночная, Сетевая, Визуалы, Настройки + Выход в один ряд)
            int btnW = Math.min(200, panelW - 36);
            int btnH = 22;
            int bx = panelCx - btnW / 2;

            for (int i = 0; i < 3; i++) {
                int by = startY + i * 28;
                boolean hov = isHov(mouseX, mouseY, bx, by, btnW, btnH);
                ctx.fill(bx, by, bx + btnW, by + btnH, hov ? 0xFF282D3B : 0xFF191C24);
                drawThinBorder(ctx, bx, by, btnW, btnH, hov ? 0xFFFF9E00 : 0x33FFFFFF);
                SunFont.drawScaledText(ctx, client, BUTTONS[i], panelCx, by + 7, 0.90f, hov ? 0xFFFFD54F : 0xFFE6ECF5, true);
            }

            // Нижний ряд из двух кнопок: «Настройки» и «Выйти из игры» (1-в-1 как на 2-м фото)
            int rowY = startY + 3 * 28;
            int halfW = (btnW - 6) / 2;

            boolean hovSet = isHov(mouseX, mouseY, bx, rowY, halfW, btnH);
            ctx.fill(bx, rowY, bx + halfW, rowY + btnH, hovSet ? 0xFF282D3B : 0xFF191C24);
            drawThinBorder(ctx, bx, rowY, halfW, btnH, hovSet ? 0xFFFF9E00 : 0x33FFFFFF);
            SunFont.drawScaledText(ctx, client, "Настройки", bx + halfW / 2, rowY + 7, 0.85f, 0xFFE6ECF5, true);

            int quitX = bx + halfW + 6;
            boolean hovQuit = isHov(mouseX, mouseY, quitX, rowY, halfW, btnH);
            ctx.fill(quitX, rowY, quitX + halfW, rowY + btnH, hovQuit ? 0xFF3B1D22 : 0xFF191C24);
            drawThinBorder(ctx, quitX, rowY, halfW, btnH, hovQuit ? 0xFFFF5252 : 0x33FFFFFF);
            SunFont.drawScaledText(ctx, client, "Выйти из игры", quitX + halfW / 2, rowY + 7, 0.85f, 0xFFE6ECF5, true);

            // Строка снизу: «Текущий аккаунт: <Ник>»
            String accText = "Текущий аккаунт: " + getDisplayNickname(client);
            SunFont.drawScaledText(ctx, client, accText, panelCx, rowY + 32, 0.82f, 0xFF9AA3B2, true);
        }

        @Override
        public boolean mouseClicked(net.minecraft.client.gui.Click click, boolean doubled) {
            if (click.button() != 0 || client == null) return super.mouseClicked(click, doubled);
            double mx = click.x(), my = click.y();

            int splitX = (int) (this.width * 0.64f);
            int panelW = this.width - splitX;
            int panelCx = splitX + panelW / 2;
            int startY = this.height / 2 - 78;
            int btnW = Math.min(200, panelW - 36);
            int btnH = 22;
            int bx = panelCx - btnW / 2;

            // 0: Одиночная игра (PS5-меню или ваниль)
            if (isHov(mx, my, bx, startY, btnW, btnH)) {
                client.setScreen(VisualConfig.INSTANCE.ps5MenusEnabled ? new Ps5SelectScreen(this, false) : new net.minecraft.client.gui.screen.world.SelectWorldScreen(this));
                return true;
            }
            // 1: Сетевая игра (PS5-меню или ваниль)
            if (isHov(mx, my, bx, startY + 28, btnW, btnH)) {
                client.setScreen(VisualConfig.INSTANCE.ps5MenusEnabled ? new Ps5SelectScreen(this, true) : new net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen(this));
                return true;
            }
            // 2: Визуалы (ClickGUI)
            if (isHov(mx, my, bx, startY + 56, btnW, btnH)) {
                client.setScreen(new CsGuiScreen());
                return true;
            }

            int rowY = startY + 84;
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
private void renderPixelMatrixSun(DrawContext ctx, int cx, int cy, float time) {
// Светящаяся пиксельная матрица в виде солнца / звезды (в стиле 2-го скрина)
int grid = 15;
int step = 7;
float pulse = 0.85f + 0.15f * MathHelper.sin(time * 2.5f);
for (int gx = -grid; gx <= grid; gx++) {
for (int gy = -grid; gy <= grid; gy++) {
float dist = MathHelper.sqrt(gx * gx + gy * gy);
boolean onCross = (Math.abs(gx) <= 1 && Math.abs(gy) <= 13) || (Math.abs(gy) <= 1 && Math.abs(gx) <= 13);
boolean onDiag = (Math.abs(Math.abs(gx) - Math.abs(gy)) <= 1 && dist <= 10.5f);
boolean onCore = dist <= 5.5f;
if (onCore || onCross || onDiag) {
float glow = MathHelper.clamp(1.0f - dist / 15.0f, 0.2f, 1.0f) * pulse;
int alpha = (int) (glow * 240);
int col = (alpha << 24) | (dist < 5.0f ? 0xFFFFF59D : 0xFFFF9E00);
int px = cx + gx * step;
int py = cy + gy * step;
ctx.fill(px - 2, py - 2, px + 3, py + 3, col);
}
}
}
}
}
public static void renderBrightSunLogo(DrawContext ctx, int cx, int cy, float radius, float timeSec, float alpha) {
int a = MathHelper.clamp((int) (alpha * 255.0f), 0, 255);
float pulse = 1.0f + MathHelper.sin(timeSec * 3.2f) * 0.06f;
drawFilledCircle(ctx, cx, cy, radius * 1.65f * pulse, (Math.min(a, 35) << 24) | 0xFF8F00);
drawFilledCircle(ctx, cx, cy, radius * 1.32f * pulse, (Math.min(a, 75) << 24) | 0xFFB300);
int rayCount = 12;
for (int i = 0; i < rayCount; i++) {
float angle = timeSec * 0.65f + (i * MathHelper.TAU / rayCount);
float rayLen = radius * (i % 2 == 0 ? 1.55f : 1.28f) * pulse;
float innerR = radius * 0.95f;
int x1 = cx + (int) (MathHelper.cos(angle) * innerR);
int y1 = cy + (int) (MathHelper.sin(angle) * innerR);
int x2 = cx + (int) (MathHelper.cos(angle) * rayLen);
int y2 = cy + (int) (MathHelper.sin(angle) * rayLen);
drawThickLine(ctx, x1, y1, x2, y2, 3, (Math.min(a, 210) << 24) | 0xFFD54F);
}
drawFilledCircle(ctx, cx, cy, radius * 1.02f, (a << 24) | 0xFF6F00);
drawFilledCircle(ctx, cx, cy, radius * 0.90f, (a << 24) | 0xFFCA28);
drawFilledCircle(ctx, cx, cy, radius * 0.65f, (a << 24) | 0xFFF59D);
drawFilledCircle(ctx, cx, cy, radius * 0.38f, (a << 24) | 0xFFFFFF);
}
private static void drawFilledCircle(DrawContext ctx, int cx, int cy, float r, int color) {
int ir = (int) Math.ceil(r);
float rSq = r * r;
for (int dy = -ir; dy <= ir; dy++) {
int dx = (int) Math.sqrt(Math.max(0.0f, rSq - dy * dy));
if (dx > 0) ctx.fill(cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, color);
}
}
private static void drawThickLine(DrawContext ctx, int x1, int y1, int x2, int y2, int thickness, int color) {
int steps = Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
if (steps == 0) return;
int half = thickness / 2;
for (int i = 0; i <= steps; i++) {
float t = i / (float) steps;
int px = (int) MathHelper.lerp(t, x1, x2);
int py = (int) MathHelper.lerp(t, y1, y2);
ctx.fill(px - half, py - half, px - half + thickness, py - half + thickness, color);
}
}
private static void drawThinBorder(DrawContext ctx, int x, int y, int w, int h, int col) {
ctx.fill(x, y, x + w, y + 1, col);
ctx.fill(x, y + h - 1, x + w, y + h, col);
ctx.fill(x, y, x + 1, y + h, col);
ctx.fill(x + w - 1, y, x + w, y + h, col);
}
private static boolean isHov(double mx, double my, int x, int y, int w, int h) {
return mx >= x && mx <= x + w && my >= y && my <= y + h;
}
}
