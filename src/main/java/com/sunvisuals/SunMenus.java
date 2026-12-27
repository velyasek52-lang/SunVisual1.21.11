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
     * Кастомная загрузка (как на 5-м фото):
     * БЕЗ логотипа — атмосферный закатный пейзаж и золотая надпись «Здравствуйте, <Ник>».
     */
    public static void renderCustomSplash(DrawContext ctx, int width, int height, float progress, float alpha) {
        MinecraftClient client = MinecraftClient.getInstance();
        int a = MathHelper.clamp((int) (alpha * 255.0f), 0, 255);
        if (a <= 2) return;

        renderPresetBackground(ctx, width, height, 1, a);

        int centerX = width / 2;
        int centerY = height / 2;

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
     * Экран «PRESS ANY KEY» — БЕЗ надписи «Здравствуйте, Ник».
     */
    public static class PressAnyKeyScreen extends Screen {
        public PressAnyKeyScreen() {
            super(Text.literal("Press Any Key"));
        }

        @Override
        public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
            float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
            renderPresetBackground(ctx, this.width, this.height, VisualConfig.INSTANCE.mainMenuBackgroundId, 255);

            int cx = this.width / 2;
            int cy = this.height / 2;

            float pulse = 0.45f + 0.55f * Math.abs(MathHelper.sin(time * 3.0f));
            int alpha = MathHelper.clamp((int) (pulse * 255.0f), 85, 255);

            SunFont.drawScaledText(ctx, client, "PRESS ANY KEY", cx, cy - 8, 1.35f, (alpha << 24) | 0xFFFFE082, true);
            SunFont.drawScaledText(ctx, client, "Нажмите любую клавишу или кнопку мыши", cx, cy + 14, 0.82f, 0xCCCFD8DC, true);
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
     * Скруглённое Main Menu:
     * - Убрана кнопка «Визуалы (ClickGUI)»
     * - Добавлена кнопка «Customization» (превью и выбор кастомных фонов меню)
     * - Все кнопки со скруглениями (SunRender2D)
     */
    public static class SunMainMenuScreen extends Screen {
        private static final String[] TOP_BUTTONS = {
                "Одиночная игра",
                "Сетевая игра",
                "Customization"
        };

        public SunMainMenuScreen() {
            super(Text.literal("SunVisuals Main Menu"));
        }

        @Override
        public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
            float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
            int splitX = (int) (this.width * 0.64f);

            // Левая часть: выбранный кастомный фон из Customization + светящееся пиксельное солнце
            renderPresetBackground(ctx, splitX, this.height, VisualConfig.INSTANCE.mainMenuBackgroundId, 255);
            renderPixelMatrixSun(ctx, splitX / 2, this.height / 2, time);

            // Правая панель со скруглёнными кнопками
            ctx.fill(splitX, 0, this.width, this.height, 0xF20D0F14);
            ctx.fill(splitX, 0, splitX + 1, this.height, 0x22FFFFFF);

            int panelW = this.width - splitX;
            int panelCx = splitX + panelW / 2;
            int startY = this.height / 2 - 76;

            renderBrightSunLogo(ctx, panelCx - 64, startY - 22, 10.5f, time, 1.0f);
            SunFont.drawScaledText(ctx, client, "SUNVISUALS", panelCx + 12, startY - 28, 1.45f, 0xFFFFFFFF, true);

            int btnW = Math.min(200, panelW - 36);
            int btnH = 23;
            int bx = panelCx - btnW / 2;

            for (int i = 0; i < TOP_BUTTONS.length; i++) {
                int by = startY + i * 29;
                boolean hov = isHov(mouseX, mouseY, bx, by, btnW, btnH);
                SunRender2D.drawRoundedRect(ctx, bx, by, btnW, btnH, 7, hov ? 0xFF282E3D : 0xFF181C26);
                SunRender2D.drawRoundedOutline(ctx, bx, by, btnW, btnH, 7, hov ? VisualConfig.INSTANCE.accentColor : 0x33FFFFFF);
                SunFont.drawScaledText(ctx, client, TOP_BUTTONS[i], panelCx, by + 7, 0.90f, hov ? 0xFFFFD54F : 0xFFE6ECF5, true);
            }

            int rowY = startY + 3 * 29;
            int halfW = (btnW - 6) / 2;

            boolean hovSet = isHov(mouseX, mouseY, bx, rowY, halfW, btnH);
            SunRender2D.drawRoundedRect(ctx, bx, rowY, halfW, btnH, 7, hovSet ? 0xFF282E3D : 0xFF181C26);
            SunRender2D.drawRoundedOutline(ctx, bx, rowY, halfW, btnH, 7, hovSet ? VisualConfig.INSTANCE.accentColor : 0x33FFFFFF);
            SunFont.drawScaledText(ctx, client, "Настройки", bx + halfW / 2, rowY + 7, 0.85f, 0xFFE6ECF5, true);

            int quitX = bx + halfW + 6;
            boolean hovQuit = isHov(mouseX, mouseY, quitX, rowY, halfW, btnH);
            SunRender2D.drawRoundedRect(ctx, quitX, rowY, halfW, btnH, 7, hovQuit ? 0xFF3B1D22 : 0xFF181C26);
            SunRender2D.drawRoundedOutline(ctx, quitX, rowY, halfW, btnH, 7, hovQuit ? 0xFFFF5252 : 0x33FFFFFF);
            SunFont.drawScaledText(ctx, client, "Выйти из игры", quitX + halfW / 2, rowY + 7, 0.85f, 0xFFE6ECF5, true);

            String accText = "Текущий аккаунт: " + getDisplayNickname(client);
            SunFont.drawScaledText(ctx, client, accText, panelCx, rowY + 33, 0.82f, 0xFF9AA3B2, true);
        }

        @Override
        public boolean mouseClicked(Click click, boolean doubled) {
            if (click.button() != 0 || client == null) return super.mouseClicked(click, doubled);
            double mx = click.x(), my = click.y();

            int splitX = (int) (this.width * 0.64f);
            int panelW = this.width - splitX;
            int panelCx = splitX + panelW / 2;
            int startY = this.height / 2 - 76;
            int btnW = Math.min(200, panelW - 36);
            int btnH = 23;
            int bx = panelCx - btnW / 2;

            if (isHov(mx, my, bx, startY, btnW, btnH)) {
                client.setScreen(VisualConfig.INSTANCE.ps5MenusEnabled ? new Ps5SelectScreen(this, false) : new SelectWorldScreen(this));
                return true;
            }
            if (isHov(mx, my, bx, startY + 29, btnW, btnH)) {
                client.setScreen(VisualConfig.INSTANCE.ps5MenusEnabled ? new Ps5SelectScreen(this, true) : new MultiplayerScreen(this));
                return true;
            }
            if (isHov(mx, my, bx, startY + 58, btnW, btnH)) {
                client.setScreen(new BackgroundCustomizationScreen(this));
                return true;
            }

            int rowY = startY + 87;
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
/**
* Экран «Customization» — превью и выбор кастомного фона главного меню.
*/
public static class BackgroundCustomizationScreen extends Screen {
private final Screen parent;
private static final String[] BG_NAMES = {
"1. Солнечный Закат (Горы и Озеро)",
"2. Глубокий Космос",
"3. Киберпанк Неон",
"4. Изумрудное Сияние"
};
public BackgroundCustomizationScreen(Screen parent) {
super(Text.literal("Customization"));
this.parent = parent;
}
@Override
public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
int sel = VisualConfig.INSTANCE.mainMenuBackgroundId;
renderPresetBackground(ctx, this.width, this.height, sel, 255);
int boxW = 360, boxH = 220;
int bx = (this.width - boxW) / 2;
int by = (this.height - boxH) / 2;
SunRender2D.drawRoundedRect(ctx, bx, by, boxW, boxH, 12, 0xE60B0D14);
SunRender2D.drawRoundedOutline(ctx, bx, by, boxW, boxH, 12, VisualConfig.INSTANCE.accentColor);
SunFont.drawScaledText(ctx, client, "CUSTOMIZATION — КАСТОМНЫЙ ФОН", bx + boxW / 2, by + 14, 1.10f, 0xFFFFFFFF, true);
// Карточки 2x2 с живым превью каждого фона
int cardW = 160, cardH = 64;
for (int i = 0; i < 4; i++) {
int cx = bx + 14 + (i % 2) * (cardW + 12);
int cy = by + 40 + (i / 2) * (cardH + 10);
boolean active = (sel == i + 1);
// Мини-превью фона внутри карточки
ctx.enableScissor(cx + 2, cy + 2, cx + cardW - 2, cy + cardH - 2);
renderPresetBackground(ctx, cx + cardW, cy + cardH, i + 1, 255);
ctx.disableScissor();
SunRender2D.drawRoundedOutline(ctx, cx, cy, cardW, cardH, 8, active ? 0xFFFFD54F : 0x55FFFFFF);
SunRender2D.drawRoundedRect(ctx, cx + 4, cy + cardH - 18, cardW - 8, 14, 4, 0xCC0B0D14);
SunFont.drawScaledText(ctx, client, BG_NAMES[i], cx + cardW / 2, cy + cardH - 14, 0.72f, active ? 0xFFFFD54F : 0xFFFFFFFF, true);
}
// Кнопка «Готово»
int doneW = 120, doneH = 22;
int dx = bx + (boxW - doneW) / 2;
int dy = by + boxH - 30;
SunRender2D.drawRoundedRect(ctx, dx, dy, doneW, doneH, 7, 0xFF1F2536);
SunRender2D.drawRoundedOutline(ctx, dx, dy, doneW, doneH, 7, VisualConfig.INSTANCE.accentColor);
SunFont.drawScaledText(ctx, client, "Применить и назад", dx + doneW / 2, dy + 7, 0.85f, 0xFFFFFFFF, true);
}
@Override
public boolean mouseClicked(Click click, boolean doubled) {
if (click.button() != 0 || client == null) return super.mouseClicked(click, doubled);
double mx = click.x(), my = click.y();
int boxW = 360, boxH = 220;
int bx = (this.width - boxW) / 2;
int by = (this.height - boxH) / 2;
int cardW = 160, cardH = 64;
for (int i = 0; i < 4; i++) {
int cx = bx + 14 + (i % 2) * (cardW + 12);
int cy = by + 40 + (i / 2) * (cardH + 10);
if (isHov(mx, my, cx, cy, cardW, cardH)) {
VisualConfig.INSTANCE.mainMenuBackgroundId = i + 1;
VisualConfig.save();
return true;
}
}
int doneW = 120, doneH = 22;
int dx = bx + (boxW - doneW) / 2;
int dy = by + boxH - 30;
if (isHov(mx, my, dx, dy, doneW, doneH)) {
client.setScreen(parent);
return true;
}
return super.mouseClicked(click, doubled);
}
}
/**
* Рисует атмосферные фоны (1 = тёплый закат над горами и водой как на 5-м фото, 2..4 = другие темы).
*/
public static void renderPresetBackground(DrawContext ctx, int w, int h, int preset, int alpha) {
int top, bot, sunCol;
switch (preset) {
case 2 -> { top = 0x050714; bot = 0x24173D; sunCol = 0x90CAF9; }
case 3 -> { top = 0x120326; bot = 0x8E1454; sunCol = 0xFF4081; }
case 4 -> { top = 0x04161E; bot = 0x0D4D3B; sunCol = 0x69F0AE; }
default -> { top = 0x2B1538; bot = 0xD95B26; sunCol = 0xFFFFB300; } // Закат как на 5-м фото
}
ctx.fillGradient(0, 0, w, h, (alpha << 24) | top, (alpha << 24) | bot);
// Мягкое солнце на горизонте и силуэты гор
int sunX = (int) (w * 0.72f);
int sunY = (int) (h * 0.46f);
drawFilledCircle(ctx, sunX, sunY, 55.0f, (Math.min(alpha, 45) << 24) | sunCol);
drawFilledCircle(ctx, sunX, sunY, 26.0f, (Math.min(alpha, 160) << 24) | 0xFFF59D);
int horizon = (int) (h * 0.62f);
ctx.fillGradient(0, horizon, w, h, (alpha << 24) | 0x1E1218, (alpha << 24) | 0x0B080C);
}
public static void renderBrightSunLogo(DrawContext ctx, int cx, int cy, float radius, float timeSec, float alpha) {
int a = MathHelper.clamp((int) (alpha * 255.0f), 0, 255);
float pulse = 1.0f + MathHelper.sin(timeSec * 3.2f) * 0.06f;
drawFilledCircle(ctx, cx, cy, radius * 1.55f * pulse, (Math.min(a, 50) << 24) | 0xFF8F00);
drawFilledCircle(ctx, cx, cy, radius * 1.02f, (a << 24) | 0xFF6F00);
drawFilledCircle(ctx, cx, cy, radius * 0.85f, (a << 24) | 0xFFCA28);
drawFilledCircle(ctx, cx, cy, radius * 0.50f, (a << 24) | 0xFFF59D);
}
private static void drawFilledCircle(DrawContext ctx, int cx, int cy, float r, int color) {
int ir = (int) Math.ceil(r);
float rSq = r * r;
for (int dy = -ir; dy <= ir; dy++) {
int dx = (int) Math.sqrt(Math.max(0.0f, rSq - dy * dy));
if (dx > 0) ctx.fill(cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, color);
}
}
private static boolean isHov(double mx, double my, int x, int y, int w, int h) {
return mx >= x && mx <= x + w && my >= y && my <= y + h;
}
}
