package com.sunvisuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class SunFont {

    private static final Identifier CUSTOM_FONT_ID = Identifier.of("sunvisuals", "custom");
    private static final Identifier CUSTOM_TTF_FILE = Identifier.of("sunvisuals", "font/custom.ttf");
    private static Boolean hasCustomFont = null;

    private static Style getActiveStyle() {
        if (hasCustomFont == null) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc != null && mc.getResourceManager() != null) {
                hasCustomFont = mc.getResourceManager().getResource(CUSTOM_TTF_FILE).isPresent();
            } else {
                return Style.EMPTY;
            }
        }
        return hasCustomFont
                ? Style.EMPTY.withFont(new StyleSpriteSource.Font(CUSTOM_FONT_ID))
                : Style.EMPTY;
    }

    public static Text styled(String text) {
        if (text == null || text.isEmpty()) return Text.empty();
        return Text.literal(text).setStyle(getActiveStyle());
    }

    public static int getWidth(MinecraftClient client, String text) {
        if (client == null || client.textRenderer == null || text == null) return 0;
        return client.textRenderer.getWidth(styled(text));
    }

    public static void drawText(DrawContext ctx, MinecraftClient client, String text, int x, int y, int color) {
        if (client == null || client.textRenderer == null || text == null) return;
        ctx.drawText(client.textRenderer, styled(text), x, y, color, false);
    }

    public static void drawCenteredText(DrawContext ctx, MinecraftClient client, String text, int centerX, int y, int color) {
        if (client == null || client.textRenderer == null || text == null) return;
        Text t = styled(text);
        int w = client.textRenderer.getWidth(t);
        ctx.drawText(client.textRenderer, t, centerX - w / 2, y, color, false);
    }

    public static void drawScaledText(DrawContext ctx, MinecraftClient client, String text, int x, int y, float scale, int color, boolean centered) {
        if (client == null || client.textRenderer == null || text == null) return;
        Text t = styled(text);
        int w = client.textRenderer.getWidth(t);

        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(x, y);
        ctx.getMatrices().scale(scale, scale);
        int drawX = centered ? (-w / 2) : 0;
        ctx.drawText(client.textRenderer, t, drawX, 0, color, false);
        ctx.getMatrices().popMatrix();
    }
}
