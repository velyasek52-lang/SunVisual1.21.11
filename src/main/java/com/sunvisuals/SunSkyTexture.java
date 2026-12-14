package com.sunvisuals;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.util.Random;

public class SunSkyTexture {

    private static final Identifier[] SKY_IDS = {
            Identifier.of("sunvisuals", "custom_sky_1"),
            Identifier.of("sunvisuals", "custom_sky_2"),
            Identifier.of("sunvisuals", "custom_sky_3"),
            Identifier.of("sunvisuals", "custom_sky_4"),
            Identifier.of("sunvisuals", "custom_sky_5"),
            Identifier.of("sunvisuals", "custom_sky_6")
    };

    private static final boolean[] LOADED = new boolean[6];
    private static final File SKY_DIR = new File(FabricLoader.getInstance().getConfigDir().toFile(), "sunvisuals/sky");

    public static Identifier getSkyTexture(MinecraftClient client, int mode) {
        int idx = Math.max(0, Math.min(5, mode - 1));
        if (!LOADED[idx] && client != null) {
            LOADED[idx] = true;
            SKY_DIR.mkdirs();
            try {
                File customPng = new File(SKY_DIR, "sky" + (idx + 1) + ".png");
                BufferedImage img = null;
                if (customPng.exists()) {
                    img = ImageIO.read(customPng);
                } else {
                    try (InputStream is = SunSkyTexture.class.getResourceAsStream("/assets/sunvisuals/textures/sky/sky" + (idx + 1) + ".png")) {
                        if (is != null) img = ImageIO.read(is);
                    }
                }
                if (img == null) {
                    img = generateProceduralSky(idx, 512, 256);
                }
                int w = img.getWidth();
                int h = img.getHeight();
                NativeImage ni = new NativeImage(NativeImage.Format.RGBA, w, h, false);
                for (int y = 0; y < h; y++) {
                    for (int x = 0; x < w; x++) {
                        int argb = img.getRGB(x, y);
                        int a = (argb >>> 24) & 0xFF;
                        if (a == 0) a = 215;
                        ni.setColorArgb(x, y, (a << 24) | (argb & 0x00FFFFFF));
                    }
                }
                NativeImageBackedTexture tex = new NativeImageBackedTexture(() -> "sunvisuals_sky_" + idx, ni);
                client.getTextureManager().registerTexture(SKY_IDS[idx], tex);
            } catch (Throwable ignored) {}
        }
        return SKY_IDS[idx];
    }

    private static BufferedImage generateProceduralSky(int style, int w, int h) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Random rand = new Random(1337L + style * 999L);

        int topCol, midCol, horCol, cloudCol, starCol;
        switch (style) {
            case 0 -> { // 1. [Аним] Неон-Ночь
                topCol = 0xFF020617; midCol = 0xFF0F172A; horCol = 0xFF1D4ED8; cloudCol = 0xFF38BDF8; starCol = 0xFFBAE6FD;
            }
            case 1 -> { // 2. [Аним] Закат
                topCol = 0xFF240B36; midCol = 0xFFC31432; horCol = 0xFFF59E0B; cloudCol = 0xFFFDE047; starCol = 0xFFFEF08A;
            }
            case 2 -> { // 3. [Аним] Голубое Небо
                topCol = 0xFF0284C7; midCol = 0xFF38BDF8; horCol = 0xFFBAE6FD; cloudCol = 0xFFFFFFFF; starCol = 0xFFE0F2FE;
            }
            case 3 -> { // 4. Космос (Без аним)
                topCol = 0xFF090318; midCol = 0xFF3B0764; horCol = 0xFF6B21A8; cloudCol = 0xFFD8B4FE; starCol = 0xFFFFFFFF;
            }
            case 4 -> { // 5. Синий Рассвет (Без аним)
                topCol = 0xFF0C4A6E; midCol = 0xFF0369A1; horCol = 0xFF7DD3FC; cloudCol = 0xFFFDE68A; starCol = 0xFFE0F2FE;
            }
            default -> { // 6. Кровавый Закат (Без аним)
                topCol = 0xFF140406; midCol = 0xFF7F1D1D; horCol = 0xFFDC2626; cloudCol = 0xFFF87171; starCol = 0xFFFCA5A5;
            }
        }

        for (int y = 0; y < h; y++) {
            float t = y / (float) h;
            int baseRow = t < 0.55f
                    ? SunModels3D.blendColor(topCol, midCol, t / 0.55f)
                    : SunModels3D.blendColor(midCol, horCol, (t - 0.55f) / 0.45f);

            for (int x = 0; x < w; x++) {
                double nx = (x / (double) w) * Math.PI * 2.0;
                double ny = (y / (double) h) * Math.PI;
                double wave = Math.sin(nx * 3.0 + Math.cos(ny * 4.0) * 1.6) * 0.5
                        + Math.cos(nx * 7.0 - ny * 5.0) * 0.3
                        + Math.sin(nx * 13.0 + ny * 9.0) * 0.2;

                int pixel = baseRow;
                if (wave > 0.26 && t > 0.14f && t < 0.88f) {
                    float cRatio = Math.min(0.68f, (float) ((wave - 0.26) * 0.95));
                    pixel = SunModels3D.blendColor(pixel, cloudCol, cRatio);
                }
                int alpha = (int) ((1.0f - Math.pow(t, 1.8)) * 185);
                img.setRGB(x, y, (Math.max(20, alpha) << 24) | (pixel & 0x00FFFFFF));
            }
        }

        if (style != 2) {
            for (int s = 0; s < 160; s++) {
                int sx = rand.nextInt(w);
                int sy = rand.nextInt((int) (h * 0.72));
                img.setRGB(sx, sy, 0xEEFFFFFF);
                if (s % 4 == 0 && sx + 1 < w && sy + 1 < h) {
                    int glow = (0x77 << 24) | (starCol & 0x00FFFFFF);
                    img.setRGB(sx + 1, sy, glow);
                    img.setRGB(sx, sy + 1, glow);
                }
            }
        }
        return img;
    }
}
