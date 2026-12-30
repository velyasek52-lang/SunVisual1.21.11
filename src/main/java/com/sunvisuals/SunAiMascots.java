package com.sunvisuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;

public class SunAiMascots {

    public static void drawMascot(DrawContext ctx, int petId, float cx, float cy, float size, float timeSec) {
        if (petId < 1 || petId > 4) return;

        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(cx, cy);

        switch (petId) {
            case 1 -> drawChatGptNode(ctx, size, timeSec);
            case 2 -> drawClaudeCrab(ctx, size, timeSec);
            case 3 -> drawDeepSeekWhale(ctx, size, timeSec);
            case 4 -> drawGeminiSpark(ctx, size, timeSec);
        }

        ctx.getMatrices().popMatrix();
    }

    // 2. Claude AI (1-е фото: терракотовый пиксельный крабик #D97757 с чёрными глазками, ушками и 4 ножками)
    private static void drawClaudeCrab(DrawContext ctx, float size, float timeSec) {
        float s = size / 24.0f;
        float tilt = MathHelper.sin(timeSec * 3.0f) * 0.14f;
        ctx.getMatrices().rotate(tilt);

        int body = 0xFFD97757;
        int eye = 0xFF111111;

        fillScaled(ctx, -7, -5, 7, 3, s, body);
        fillScaled(ctx, -9, -3, -7, 0, s, body);
        fillScaled(ctx, 7, -3, 9, 0, s, body);
        fillScaled(ctx, -6, 3, -4, 6, s, body);
        fillScaled(ctx, -3, 3, -1, 6, s, body);
        fillScaled(ctx, 1, 3, 3, 6, s, body);
        fillScaled(ctx, 4, 3, 6, 6, s, body);
        fillScaled(ctx, -4, -3, -2.5f, 0, s, eye);
        fillScaled(ctx, 2.5f, -3, 4, 0, s, eye);
    }

    // 1. ChatGPT AI (2-е фото: плетёный 6-лепестковый белый цветок-узел с чёрным контуром)
    private static void drawChatGptNode(DrawContext ctx, float size, float timeSec) {
        ctx.getMatrices().rotate(timeSec * 0.85f);
        float r = size * 0.25f;

        for (int i = 0; i < 6; i++) {
            float ang = i * (MathHelper.TAU / 6.0f);
            float px = MathHelper.cos(ang) * r;
            float py = MathHelper.sin(ang) * r;

            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().translate(px, py);
            ctx.getMatrices().rotate(ang + 0.52f);

            int hw = (int) (size * 0.22f);
            int hh = (int) (size * 0.13f);
            SunRender2D.drawRoundedRect(ctx, -hw - 1, -hh - 1, hw * 2 + 2, hh * 2 + 2, 4, 0xFF111318);
            SunRender2D.drawRoundedRect(ctx, -hw, -hh, hw * 2, hh * 2, 3, 0xFFFFFFFF);
            ctx.getMatrices().popMatrix();
        }
        int cSize = (int) (size * 0.18f);
        SunRender2D.drawRoundedRect(ctx, -cSize, -cSize, cSize * 2, cSize * 2, 3, 0xFF111318);
    }

    // 3. DeepSeek AI (3-е фото: синий кит #4D6BFE с хвостом, плавником, белым брюшком и глазком)
    private static void drawDeepSeekWhale(DrawContext ctx, float size, float timeSec) {
        float s = size / 24.0f;
        float bob = MathHelper.sin(timeSec * 3.2f) * 1.2f;
        ctx.getMatrices().translate(0.0f, bob);

        int blue = 0xFF4D6BFE;
        int belly = 0xFFF4F7FF;

        SunRender2D.drawRoundedRect(ctx, (int) (-8 * s), (int) (-6 * s), (int) (14 * s), (int) (12 * s), (int) (6 * s), blue);
        SunRender2D.drawRoundedRect(ctx, (int) (-7 * s), (int) (0 * s), (int) (10 * s), (int) (5 * s), (int) (3 * s), belly);
        fillScaled(ctx, -2, -8, 1, -6, s, blue);
        fillScaled(ctx, 5, -3, 9, 1, s, blue);
        fillScaled(ctx, 7, -7, 11, -3, s, blue);
        fillScaled(ctx, 9, -5, 12, -2, s, blue);
        fillScaled(ctx, -1, 4, 3, 7, s, blue);
        fillScaled(ctx, 1, -2, 3.5f, 0.5f, s, 0xFFFFFFFF);
        fillScaled(ctx, 2, -1.5f, 3, -0.5f, s, 0xFF1A237E);
    }

    // 4. Gemini AI (4-е фото: 4-лучевая вогнутая искра с 4-цветным градиентом жёлтый/красный/синий/зелёный)
    private static void drawGeminiSpark(DrawContext ctx, float size, float timeSec) {
        float pulse = 1.0f + MathHelper.sin(timeSec * 3.0f) * 0.08f;
        float half = size * 0.48f * pulse;
        int steps = 16;

        for (int i = 0; i < steps; i++) {
            float t = i / (float) steps;
            float w = MathHelper.lerp(t, half * 0.34f, 1.0f);
            float dist = t * half;

            int topCol = lerpColor(0xFF8AB4F8, 0xFFEA4335, t);
            ctx.fill((int) -w, (int) (-dist - 1), (int) w, (int) (-dist + 1), topCol);

            int botCol = lerpColor(0xFF4285F4, 0xFF34A853, t);
            ctx.fill((int) -w, (int) (dist - 1), (int) w, (int) (dist + 1), botCol);

            int leftCol = lerpColor(0xFF8AB4F8, 0xFFFBBC05, t);
            ctx.fill((int) (-dist - 1), (int) -w, (int) (-dist + 1), (int) w, leftCol);

            int rightCol = lerpColor(0xFF8AB4F8, 0xFF4285F4, t);
            ctx.fill((int) (dist - 1), (int) -w, (int) (dist + 1), (int) w, rightCol);
        }
    }

    private static void fillScaled(DrawContext ctx, float x1, float y1, float x2, float y2, float s, int col) {
        ctx.fill(Math.round(x1 * s), Math.round(y1 * s), Math.round(x2 * s), Math.round(y2 * s), col);
    }

    private static int lerpColor(int c1, int c2, float t) {
        int a = (int) MathHelper.lerp(t, (c1 >>> 24) & 0xFF, (c2 >>> 24) & 0xFF);
        int r = (int) MathHelper.lerp(t, (c1 >>> 16) & 0xFF, (c2 >>> 16) & 0xFF);
        int g = (int) MathHelper.lerp(t, (c1 >>> 8) & 0xFF, (c2 >>> 8) & 0xFF);
        int b = (int) MathHelper.lerp(t, c1 & 0xFF, c2 & 0xFF);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
