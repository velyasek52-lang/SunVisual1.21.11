package com.sunvisuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class SunFont {

    private static final StyleSpriteSource.Font CLEAN_FONT =
            new StyleSpriteSource.Font(Identifier.of("sunvisuals", "clean"));

    public static Text styled(String text) {
        return Text.literal(text).styled(style -> style.withFont(CLEAN_FONT));
    }

    public static int getWidth(MinecraftClient client, String text) {
        if (client == null || client.textRenderer == null || text == null) return 0;
        return client.textRenderer.getWidth(styled(text));
    }

    public static void drawText(DrawContext ctx, MinecraftClient client, String text, int x, int y, int color) {
        if (ctx == null || client == null || client.textRenderer == null || text == null) return;
        ctx.drawText(client.textRenderer, styled(text), x, y, color | 0xFF000000, false);
    }

    public static void drawTextAlpha(DrawContext ctx, MinecraftClient client, String text, int x, int y, int color) {
        if (ctx == null || client == null || client.textRenderer == null || text == null) return;
        ctx.drawText(client.textRenderer, styled(text), x, y, color, false);
    }

    public static void drawScaledText(DrawContext ctx, MinecraftClient client, String text, int x, int y, float scale, int color, boolean centered) {
        if (ctx == null || client == null || client.textRenderer == null || text == null) return;
        Text t = styled(text);
        int w = (int) (client.textRenderer.getWidth(t) * scale);
        int drawX = centered ? (x - w / 2) : x;
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(drawX, y);
        ctx.getMatrices().scale(scale, scale);
        ctx.drawText(client.textRenderer, t, 0, 0, color, false);
        ctx.getMatrices().popMatrix();
    }

    public static void drawString(DrawContext ctx, MinecraftClient client, String text, int x, int y, int color) {
        drawText(ctx, client, text, x, y, color);
    }
}
