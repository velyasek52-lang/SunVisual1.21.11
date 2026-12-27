package com.sunvisuals;

import com.sunvisuals.core.VisualConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;

public class SunMenus {

    /**
     * Кастомный экран загрузки с ярким солнцем («прям солнце»), лучами и прогресс-баром.
     * Вызывается из SplashOverlayMixin.
     */
    public static void renderCustomSplash(DrawContext ctx, int width, int height, float progress, float alpha) {
        MinecraftClient client = MinecraftClient.getInstance();
        int a = MathHelper.clamp((int) (alpha * 255.0f), 0, 255);
        if (a <= 2) return;

        // 1. Глубокий тёмно-космический фон с тёплым закатным оттенком снизу
        int topBg = (a << 24) | 0x090A10;
        int bottomBg = (a << 24) | 0x1B120C;
        ctx.fillGradient(0, 0, width, height, topBg, bottomBg);

        int centerX = width / 2;
        int centerY = height / 2 - 22;
        float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;

        // 2. РИСУЕМ НАСТОЯЩЕЕ ЯРКОЕ СОЛНЦЕ («ПРЯМ СОЛНЦЕ»)
        renderBrightSunLogo(ctx, centerX, centerY, 34.0f, time, alpha);

        // 3. Название клиента под солнцем
        int titleCol = (a << 24) | 0xFFFFFF;
        int subCol = (a << 24) | 0xFFD54F;
        SunFont.drawScaledText(ctx, client, "SUNVISUALS", centerX, centerY + 50, 1.55f, titleCol, true);
        SunFont.drawScaledText(ctx, client, "1.21.11 FABRIC EDITION", centerX, centerY + 68, 0.85f, subCol, true);

        // 4. Плавный солнечный прогресс-бар
        int barW = 210;
        int barH = 6;
        int barX = centerX - barW / 2;
        int barY = centerY + 88;

        int trackCol = (Math.min(a, 140) << 24) | 0x262936;
        ctx.fill(barX, barY, barX + barW, barY + barH, trackCol);

        int filledW = MathHelper.clamp((int) (barW * MathHelper.clamp(progress, 0.0f, 1.0f)), 0, barW);
        if (filledW > 0) {
            int gradLeft = (a << 24) | 0xFF6D00;
            int gradRight = (a << 24) | 0xFFEE58;
            ctx.fillGradient(barX, barY, barX + filledW, barY + barH, gradLeft, gradRight);
        }

        String pct = (int) (MathHelper.clamp(progress, 0.0f, 1.0f) * 100) + "%";
        SunFont.drawScaledText(ctx, client, pct, centerX, barY + 11, 0.85f, (a << 24) | 0xCFD8DC, true);
    }

    /**
     * Процедурный рендер яркого солнца: многослойное ядро, ореол короны и вращающиеся лучи.
     * Можно вызывать и на экране загрузки, и в углу главного/клик меню!
     */
    public static void renderBrightSunLogo(DrawContext ctx, int cx, int cy, float radius, float timeSec, float alpha) {
        int a = MathHelper.clamp((int) (alpha * 255.0f), 0, 255);
        float pulse = 1.0f + MathHelper.sin(timeSec * 3.2f) * 0.06f;

        // Внешний мягкий ореол (атмосфера солнца)
        drawFilledCircle(ctx, cx, cy, radius * 1.65f * pulse, (Math.min(a, 35) << 24) | 0xFF8F00);
        drawFilledCircle(ctx, cx, cy, radius * 1.32f * pulse, (Math.min(a, 75) << 24) | 0xFFB300);

        // 12 вращающихся солнечных лучей
        int rayCount = 12;
        for (int i = 0; i < rayCount; i++) {
            float angle = timeSec * 0.65f + (i * MathHelper.TAU / rayCount);
            float rayLen = radius * (i % 2 == 0 ? 1.55f : 1.28f) * pulse;
            float innerR = radius * 0.95f;

            int x1 = cx + (int) (MathHelper.cos(angle) * innerR);
            int y1 = cy + (int) (MathHelper.sin(angle) * innerR);
            int x2 = cx + (int) (MathHelper.cos(angle) * rayLen);
            int y2 = cy + (int) (MathHelper.sin(angle) * rayLen);

            int rayCol = (Math.min(a, 210) << 24) | 0xFFD54F;
            drawThickLine(ctx, x1, y1, x2, y2, 3, rayCol);
        }

        // Горячая оранжевая окантовка диска
        drawFilledCircle(ctx, cx, cy, radius * 1.02f, (a << 24) | 0xFF6F00);
        // Ярко-золотой диск солнца
        drawFilledCircle(ctx, cx, cy, radius * 0.90f, (a << 24) | 0xFFCA28);
        // Ослепительно-светлое внутреннее ядро
        drawFilledCircle(ctx, cx, cy, radius * 0.65f, (a << 24) | 0xFFF59D);
        drawFilledCircle(ctx, cx, cy, radius * 0.38f, (a << 24) | 0xFFFFFF);
    }

    private static void drawFilledCircle(DrawContext ctx, int cx, int cy, float r, int color) {
        int ir = (int) Math.ceil(r);
        float rSq = r * r;
        for (int dy = -ir; dy <= ir; dy++) {
            float dxFloat = (float) Math.sqrt(Math.max(0.0f, rSq - dy * dy));
            int dx = (int) dxFloat;
            if (dx > 0) {
                ctx.fill(cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, color);
            }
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
}
