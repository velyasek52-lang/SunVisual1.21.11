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
        float x, y, vx, vy, sizeW, sizeH, angle, spin;
        int color;
        long spawnTimeMs, lifeMs;

        GuiShard(float x, float y, float vx, float vy, float sizeW, float sizeH, float angle, float spin, int color) {
            this.x = x; this.y = y; this.vx = vx; this.vy = vy;
            this.sizeW = sizeW; this.sizeH = sizeH;
            this.angle = angle; this.spin = spin;
            this.color = color;
            this.spawnTimeMs = System.currentTimeMillis();
            this.lifeMs = 950L + RNG.nextInt(250);
        }
    }

    public static void spawnGuiShatter(int guiX, int guiY, int guiW, int guiH, int accentColor) {
        ACTIVE_SHARDS.clear();
        float cx = guiX + guiW * 0.5f;
        float cy = guiY + guiH * 0.5f;

        int cols = 16;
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
                float speed = 120.0f + RNG.nextFloat() * 190.0f;

                float vx = (dx / dist) * speed + (RNG.nextFloat() - 0.5f) * 70.0f;
                float vy = (dy / dist) * speed - 60.0f + (RNG.nextFloat() - 0.5f) * 60.0f;

                float w = 10.0f + RNG.nextFloat() * 14.0f;
                float h = 7.0f + RNG.nextFloat() * 11.0f;
                float angle = RNG.nextFloat() * 360.0f;
                float spin = (RNG.nextFloat() - 0.5f) * 540.0f;

                boolean accent = (RNG.nextFloat() < 0.25f);
                int col = accent ? ((0xE8 << 24) | (accentColor & 0x00FFFFFF)) : 0xE80F121A;
                ACTIVE_SHARDS.add(new GuiShard(sx, sy, vx, vy, w, h, angle, spin, col));
            }
        }
    }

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

            s.x += s.vx * dt;
            s.y += s.vy * dt;
            s.vy += 430.0f * dt;
            s.angle += s.spin * dt;

            int drawCol = (a << 24) | (s.color & 0x00FFFFFF);
            int hw = (int) (s.sizeW * 0.5f * (1.0f - progress * 0.35f));
            int hh = (int) (s.sizeH * 0.5f * (1.0f - progress * 0.35f));

            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().translate(s.x, s.y);
            ctx.getMatrices().rotate((float) Math.toRadians(s.angle));
            ctx.fill(-hw, -hh, hw, hh, drawCol);
            ctx.getMatrices().popMatrix();
        }
    }

    public static void drawGlassPanel(DrawContext ctx, int x, int y, int w, int h, int radius, int bgColor) {
        drawRoundedRect(ctx, x, y, w, h, radius, bgColor);
    }

    public static void drawSwitchToggle(DrawContext ctx, int x, int y, boolean enabled, int accentColor) {
        int w = 26;
        int h = 14;
        int trackCol = enabled ? ((0x55 << 24) | (accentColor & 0x00FFFFFF)) : 0xFF232734;
        drawRoundedRect(ctx, x, y, w, h, 7, trackCol);

        int knobSize = 10;
        int knobX = enabled ? (x + w - knobSize - 2) : (x + 2);
        int knobY = y + 2;
        int knobCol = enabled ? accentColor : 0xFF8A94A6;
        drawRoundedRect(ctx, knobX, knobY, knobSize, knobSize, 5, knobCol);
    }

    // скругление в настоящих пикселях экрана со сглаженным краем
    public static void drawRoundedRect(DrawContext ctx, int x, int y, int w, int h, int radius, int color) {
        if (w <= 0 || h <= 0) return;
        float s = net.minecraft.client.MinecraftClient.getInstance().getWindow().getScaleFactor();
        int X = Math.round(x * s), Y = Math.round(y * s), W = Math.round(w * s), H = Math.round(h * s);
        int R = MathHelper.clamp(Math.round(radius * s), 0, Math.min(W, H) / 2);
        int alpha = color >>> 24, rgb = color & 0x00FFFFFF;
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().scale(1.0f / s, 1.0f / s);
        ctx.fill(X, Y + R, X + W, Y + H - R, color);
        for (int i = 0; i < R; i++) {
            float dy = R - i - 0.5f;
            float inset = R - MathHelper.sqrt(R * R - dy * dy);
            int full = (int) Math.ceil(inset);
            int edge = ((int) (alpha * (full - inset)) << 24) | rgb;
            for (int row : new int[]{Y + i, Y + H - 1 - i}) {
                ctx.fill(X + full, row, X + W - full, row + 1, color);
                if (full > 0 && (edge >>> 24) > 3) {
                    ctx.fill(X + full - 1, row, X + full, row + 1, edge);
                    ctx.fill(X + W - full, row, X + W - full + 1, row + 1, edge);
                }
            }
        }
        ctx.getMatrices().popMatrix();
    }
}
