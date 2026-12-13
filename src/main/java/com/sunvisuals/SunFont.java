package com.sunvisuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

public class SunFont {

    private static class Glyph {
        final int u, v, w, h;
        Glyph(int u, int v, int w, int h) {
            this.u = u; this.v = v; this.w = w; this.h = h;
        }
    }

    private static final Identifier ATLAS_ID = Identifier.of("sunvisuals", "jetbrains_mono_atlas");
    private static final int ATLAS_SIZE = 1024;
    private static final Map<Character, Glyph> GLYPHS = new HashMap<>();
    private static boolean initialized = false;
    private static boolean failed = false;
    private static int lineHeight = 24;

    private static void init(MinecraftClient client) {
        if (initialized || failed || client == null) return;
        try {
            Font font = new Font("JetBrains Mono", Font.BOLD, 21);
            if (!font.getFamily().toLowerCase().contains("jetbrains")) {
                font = new Font("Consolas", Font.BOLD, 21);
            }
            if (!font.getFamily().toLowerCase().contains("jetbrains") && !font.getFamily().toLowerCase().contains("consolas")) {
                font = new Font(Font.MONOSPACED, Font.BOLD, 21);
            }

            BufferedImage img = new BufferedImage(ATLAS_SIZE, ATLAS_SIZE, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.setFont(font);

            FontMetrics fm = g.getFontMetrics();
            lineHeight = fm.getHeight();
            int ascent = fm.getAscent();

            StringBuilder chars = new StringBuilder();
            for (char c = 32; c <= 126; c++) chars.append(c);
            for (char c = 0x0400; c <= 0x045F; c++) chars.append(c);
            chars.append("•♪°—–«»№");

            int penX = 4, penY = 4;
            for (int i = 0; i < chars.length(); i++) {
                char c = chars.charAt(i);
                int cw = Math.max(4, fm.charWidth(c));
                if (penX + cw + 6 >= ATLAS_SIZE) {
                    penX = 4;
                    penY += lineHeight + 6;
                }
                if (penY + lineHeight + 6 >= ATLAS_SIZE) break;

                g.setColor(new Color(0, 0, 0, 115));
                g.drawString(String.valueOf(c), penX + 1, penY + ascent + 1);
                g.setColor(Color.WHITE);
                g.drawString(String.valueOf(c), penX, penY + ascent);

                GLYPHS.put(c, new Glyph(penX, penY, cw, lineHeight));
                penX += cw + 6;
            }
            g.dispose();

            NativeImage nativeImg = new NativeImage(NativeImage.Format.RGBA, ATLAS_SIZE, ATLAS_SIZE, false);
            for (int y = 0; y < ATLAS_SIZE; y++) {
                for (int x = 0; x < ATLAS_SIZE; x++) {
                    nativeImg.setColorArgb(x, y, img.getRGB(x, y));
                }
            }

            NativeImageBackedTexture tex = new NativeImageBackedTexture(() -> "sunvisuals_jbmono", nativeImg);
            client.getTextureManager().registerTexture(ATLAS_ID, tex);
            initialized = true;
        } catch (Throwable t) {
            failed = true;
        }
    }

    public static int getWidth(MinecraftClient client, String text) {
        if (text == null || text.isEmpty()) return 0;
        init(client);
        if (!initialized) return (int) (client.textRenderer.getWidth(text) * 0.84f);
        float scale = 0.44f;
        float w = 0;
        for (int i = 0; i < text.length(); i++) {
            Glyph gl = GLYPHS.get(text.charAt(i));
            w += (gl != null ? gl.w : 10) * scale;
        }
        return (int) w;
    }

    public static void draw(DrawContext ctx, MinecraftClient client, String text, int x, int y, int color, boolean centered) {
        if (text == null || text.isEmpty()) return;
        init(client);
        if (!initialized) {
            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().translate((float) x, y + 0.5f);
            ctx.getMatrices().scale(0.84f, 0.84f);
            int w = centered ? client.textRenderer.getWidth(text) : 0;
            ctx.drawText(client.textRenderer, text, -w / 2, 0, color, false);
            ctx.getMatrices().popMatrix();
            return;
        }

        float scale = 0.44f;
        int totalW = getWidth(client, text);
        float curX = centered ? (x - totalW * 0.5f) : x;
        float drawY = y - 1.5f;

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            Glyph gl = GLYPHS.get(c);
            if (gl == null) {
                curX += 6 * scale;
                continue;
            }
            int gw = Math.max(1, Math.round(gl.w * scale));
            int gh = Math.max(1, Math.round(gl.h * scale));
            try {
                ctx.drawTexture(
                        net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED,
                        ATLAS_ID,
                        Math.round(curX), Math.round(drawY),
                        (float) gl.u, (float) gl.v,
                        gw, gh,
                        gl.w, gl.h,
                        ATLAS_SIZE, ATLAS_SIZE,
                        color
                );
            } catch (Throwable t) {
                failed = true;
                return;
            }
            curX += gl.w * scale;
        }
    }
}
