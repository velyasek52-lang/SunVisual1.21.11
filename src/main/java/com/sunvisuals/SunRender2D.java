package com.sunvisuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class SunRender2D {

    private static final List<GuiShard> ACTIVE_SHARDS = new ArrayList<>();
    private static final Random RNG = new Random();

    private static class GuiShard {
        float x, y;
        float vx, vy;
        float sizeW, sizeH;
        float angle, spin;
        int color;
        boolean hasAccentDot;
        long spawnTimeMs;
        long lifeMs;

        GuiShard(float x, float y, float vx, float vy, float sizeW, float sizeH, float angle, float spin, int color, boolean hasAccentDot) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.sizeW = sizeW;
            this.sizeH = sizeH;
            this.angle = angle;
            this.spin = spin;
            this.color = color;
            this.hasAccentDot = hasAccentDot;
            this.spawnTimeMs = System.currentTimeMillis();
            this.lifeMs = 1050L + RNG.nextInt(250);
        }
    }

    /**
     * Запускает разлёт окна ClickGUI на ~150 осколков интерфейса с последующим плавным затуханием.
     */
    public static void spawnGuiShatter(int guiX, int guiY, int guiW, int guiH, int accentColor) {
        ACTIVE_SHARDS.clear();
        float cx = guiX + guiW * 0.5f;
        float cy = guiY + guiH * 0.5f;

        int cols = 15;
        int rows = 10;
        float cellW = guiW / (float) cols;
        float cellH = guiH / (float) rows;

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                float sx = guiX + (c + 0.5f) * cellW + (RNG.nextFloat() - 0.5f) * 8.0f;
                float sy = guiY + (r + 0.5f) * cellH + (RNG.nextFloat() - 0.5f) * 8.0f;

                float dx = sx - cx;
                float dy = sy - cy;
                float dist = Math.max(12.0f, MathHelper.sqrt(dx * dx + dy * dy));
                float speed = 110.0f + RNG.nextFloat() * 190.0f;

                float vx = (dx / dist) * speed + (RNG.nextFloat() - 0.5f) * 70.0f;
                float vy = (dy / dist) * speed - 60.0f + (RNG.nextFloat() - 0.5f) * 60.0f;

                float w = 10.0f + RNG.nextFloat() * 14.0f;
                float h = 7.0f + RNG.nextFloat() * 11.0f;
                float angle = RNG.nextFloat() * 360.0f;
                float spin = (RNG.nextFloat() - 0.5f) * 540.0f;

                boolean accent = (c == 0 || r == 0 || RNG.nextFloat() < 0.25f);
                int col = accent ? ((0xEE << 24) | (accentColor & 0x00FFFFFF)) : 0xEE11141C;
                ACTIVE_SHARDS.add(new GuiShard(sx, sy, vx, vy, w, h, angle, spin, col, !accent && RNG.nextFloat() < 0.35f));
            }
        }
    }

    /**
     * Рендерит разлетающиеся осколки ClickGUI поверх экрана (вызывается в InGameHudMixin).
     */
    public static void renderGuiShatter(DrawContext ctx, float deltaSec) {
        if (ACTIVE_SHARDS.isEmpty()) return;

        long now = System.currentTimeMillis();
        float dt = MathHelper.clamp(deltaSec, 0.001f, 0.05f);

        Iterator<GuiShard> it = ACTIVE_SHARDS.iterator();
        while (it.hasNext()) {
            GuiShard s = it.next();
            long age = now - s.spawnTimeMs;
            if (age >= s.lifeMs) {
                it.remove();
                continue;
            }

            float progress = age / (float) s.lifeMs;
            float alpha = 1.0f - (progress * progress);
            int a = MathHelper.clamp((int) (alpha * 255.0f), 0, 255);
            if (a <= 4) continue;

            // Физика полёта + гравитация
            s.x += s.vx * dt;
            s.y += s.vy * dt;
            s.vy += 420.0f * dt;
            s.angle += s.spin * dt;

            int drawCol = (a << 24) | (s.color & 0x00FFFFFF);
            int hw = (int) (s.sizeW * 0.5f * (1.0f - progress * 0.3f));
            int hh = (int) (s.sizeH * 0.5f * (1.0f - progress * 0.3f));

            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().translate(s.x, s.y);
            ctx.getMatrices().rotate((float) Math.toRadians(s.angle));

            // Острый осколок-треугольник/трапеция
            ctx.fill(-hw, -hh, hw, hh, drawCol);
            ctx.fill(-hw - 2, -hh / 2, -hw, hh / 2, drawCol);
            if (s.hasAccentDot) {
                ctx.fill(-2, -2, 3, 3, (a << 24) | 0xFF5722);
            }

            ctx.getMatrices().popMatrix();
        }
    }

    /**
     * Гладкий скруглённый прямоугольник (Rounded Rect) без квадратных углов.
     */
    public static void drawRoundedRect(DrawContext ctx, int x, int y, int w, int h, int radius, int color) {
        if (w <= 0 || h <= 0) return;
        int r = MathHelper.clamp(radius, 0, Math.min(w, h) / 2);
        if (r == 0) {
            ctx.fill(x, y, x + w, y + h, color);
            return;
        }

        ctx.fill(x + r, y, x + w - r, y + h, color);
        ctx.fill(x, y + r, x + r, y + h - r, color);
        ctx.fill(x + w - r, y + r, x + w, y + h - r, color);

        float rSq = (r - 0.35f) * (r - 0.35f);
        for (int dy = 0; dy < r; dy++) {
            float distY = (r - 0.5f) - dy;
            int dx = (int) Math.floor(Math.sqrt(Math.max(0.0f, rSq - distY * distY)));
            int inset = r - dx;

            ctx.fill(x + inset, y + dy, x + r, y + dy + 1, color);
            ctx.fill(x + w - r, y + dy, x + w - inset, y + dy + 1, color);
            ctx.fill(x + inset, y + h - 1 - dy, x + r, y + h - dy, color);
            ctx.fill(x + w - r, y + h - 1 - dy, x + w - inset, y + h - dy, color);
        }
    }

    /**
     * Гладкая скруглённая обводка толщиной 1px.
     */
    public static void drawRoundedOutline(DrawContext ctx, int x, int y, int w, int h, int radius, int color) {
        if (w <= 2 || h <= 2) return;
        int r = MathHelper.clamp(radius, 0, Math.min(w, h) / 2);

        ctx.fill(x + r, y, x + w - r, y + 1, color);
        ctx.fill(x + r, y + h - 1, x + w - r, y + h, color);
        ctx.fill(x, y + r, x + 1, y + h - r, color);
        ctx.fill(x + w - 1, y + r, x + w, y + h - r, color);

        float rSq = (r - 0.35f) * (r - 0.35f);
        int prevInset = r;
        for (int dy = 0; dy < r; dy++) {
            float distY = (r - 0.5f) - dy;
            int dx = (int) Math.floor(Math.sqrt(Math.max(0.0f, rSq - distY * distY)));
            int inset = r - dx;
            int span = Math.max(1, prevInset - inset);

            ctx.fill(x + inset, y + dy, x + inset + span, y + dy + 1, color);
            ctx.fill(x + w - inset - span, y + dy, x + w - inset, y + dy + 1, color);
            ctx.fill(x + inset, y + h - 1 - dy, x + inset + span, y + h - dy, color);
            ctx.fill(x + w - inset - span, y + h - 1 - dy, x + w - inset, y + h - dy, color);

            prevInset = inset;
        }
    }
}
