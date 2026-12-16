package com.sunvisuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class SunFont {

    private static final StyleSpriteSource.Font CUSTOM_FONT =
            new StyleSpriteSource.Font(Identifier.of("sunvisuals", "inter"));

    public static Text styled(String text) {
        return Text.literal(text).styled(style -> style.withFont(CUSTOM_FONT));
    }

    public static int getWidth(MinecraftClient client, String text) {
        if (client == null || client.textRenderer == null || text == null) return 0;
        return client.textRenderer.getWidth(styled(text));
    }

    public static void drawText(DrawContext ctx, MinecraftClient client, String text, int x, int y, int color) {
        if (ctx == null || client == null || client.textRenderer == null || text == null) return;
        ctx.drawText(client.textRenderer, styled(text), x, y, color, false);
    }

    public static void drawString(DrawContext ctx, MinecraftClient client, String text, int x, int y, int color) {
        drawText(ctx, client, text, x, y, color);
    }
}
