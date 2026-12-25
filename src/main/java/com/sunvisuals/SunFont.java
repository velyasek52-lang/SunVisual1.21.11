package com.sunvisuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class SunFont {

    public static final Identifier CUSTOM_FONT_ID = Identifier.of("sunvisuals", "modern");
    private static final Style CUSTOM_STYLE = Style.EMPTY.withFont(new StyleSpriteSource.Font(CUSTOM_FONT_ID));
    private static Boolean hasFontResource = null;

    private static boolean isCustomFontAvailable() {
        if (hasFontResource == null) {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client != null && client.getResourceManager() != null) {
                hasFontResource = client.getResourceManager().getResource(Identifier.of("sunvisuals", "font/modern.ttf")).isPresent();
            } else {
                return false;
            }
        }
        return hasFontResource;
    }

    public static Text styled(String text) {
        if (text == null || text.isEmpty()) return Text.empty();
        if (isCustomFontAvailable()) {
            return Text.literal(text).setStyle(CUSTOM_STYLE);
        }
        return Text.literal(text);
    }

    public static int getWidth(MinecraftClient client, String text) {
        if (client == null || client.textRenderer == null || text == null || text.isEmpty()) return 0;
        return client.textRenderer.getWidth(styled(text));
    }

    public static void drawText(DrawContext ctx, MinecraftClient client, String text, int x, int y, int color) {
        if (ctx == null || client == null || client.textRenderer == null || text == null) return;
        int col = ((color >>> 24) == 0) ? (color | 0xFF000000) : color;
        ctx.drawText(client.textRenderer, styled(text), x, y, col, false);
    }

    public static void drawTextAlpha(DrawContext ctx, MinecraftClient client, String text, int x, int y, int color) {
        if (ctx == null || client == null || client.textRenderer == null || text == null) return;
        ctx.drawText(client.textRenderer, styled(text), x, y, color, false);
    }

    public static void drawScaledText(DrawContext ctx, MinecraftClient client, String text, int x, int y, float scale, int color, boolean centered) {
        if (ctx == null || client == null || client.textRenderer == null || text == null) return;
        int col = ((color >>> 24) == 0) ? (color | 0xFF000000) : color;
        Text t = styled(text);
        int w = (int) (client.textRenderer.getWidth(t) * scale);
        int drawX = centered ? (x - w / 2) : x;
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(drawX, y);
        ctx.getMatrices().scale(scale, scale);
        ctx.drawText(client.textRenderer, t, 0, 0, col, false);
        ctx.getMatrices().popMatrix();
    }

    public static void drawString(DrawContext ctx, MinecraftClient client, String text, int x, int y, int color) {
        drawText(ctx, client, text, x, y, color);
    }
}
