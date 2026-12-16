package com.sunvisuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public class SunFont {

    public static int getWidth(MinecraftClient client, String text) {
        if (client == null || client.textRenderer == null || text == null) return 0;
        return client.textRenderer.getWidth(text);
    }

    public static void drawText(DrawContext ctx, MinecraftClient client, String text, int x, int y, int color) {
        if (ctx == null || client == null || client.textRenderer == null || text == null) return;
        ctx.drawText(client.textRenderer, text, x, y, color, false);
    }

    public static void drawScaledText(DrawContext ctx, MinecraftClient client, String text, int x, int y, float scale, int color, boolean centered) {
        if (ctx == null || client == null || client.textRenderer == null || text == null) return;
        int w = (int) (client.textRenderer.getWidth(text) * scale);
        int drawX = centered ? (x - w / 2) : x;
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(drawX, y);
        ctx.getMatrices().scale(scale, scale);
        ctx.drawText(client.textRenderer, text, 0, 0, color, false);
        ctx.getMatrices().popMatrix();
    }

    public static void drawString(DrawContext ctx, MinecraftClient client, String text, int x, int y, int color) {
        drawText(ctx, client, text, x, y, color);
    }
}
