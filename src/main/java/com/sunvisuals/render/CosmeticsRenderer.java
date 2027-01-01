package com.sunvisuals.render;

import com.sunvisuals.SunAiMascots;
import com.sunvisuals.SunRender2D;
import com.sunvisuals.core.VisualConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public class CosmeticsRenderer {

    public static final String[] WINGS_NAMES = {
            "1. Ангельские крылья", "2. Крылья Демона", "3. Крылья Дракона", "4. Неоновые крылья", "5. Солнечные крылья",
            "6. Кристальные крылья", "7. Крылья Феникса", "8. Теневые крылья", "9. Крылья Сакуры", "10. Кибер-крылья",
            "11. Летучая мышь", "12. Крылья Бабочки", "13. Крылья Валькирии", "14. Плазменные крылья", "15. Снежные крылья"
    };

    public static final String[] HALO_NAMES = {
            "1. Классический нимб", "2. Двойной нимб", "3. Шипастый нимб", "4. Солнечный нимб", "5. Неоновый нимб",
            "6. Разбитый нимб", "7. Ангельское кольцо", "8. Демон-кольцо", "9. Звёздный нимб", "10. Нимб Сердце",
            "11. Императорский нимб", "12. Кибер-кольцо", "13. Орбитальный нимб", "14. Огненный нимб", "15. Снежный нимб"
    };

    public static final String[] HAT_NAMES = {
            "1. Ушки Кота", "2. Ушки Лисы", "3. Ушки Зайца", "4. Рога Демона", "5. Рога Оленя",
            "6. Шапка-Пропеллер", "7. Корона Солнца", "8. Новогодняя шапка", "9. Шляпа Ведьмы", "10. Игровые наушники",
            "11. Теневой капюшон", "12. Цилиндр", "13. Кепка Sun", "14. Лавровый венок", "15. Ледяная корона"
    };

    public static final String[] AI_PET_NAMES = {
            "1. ChatGPT AI",
            "2. Claude AI",
            "3. DeepSeek AI",
            "4. Gemini AI"
    };

    public static final String[] CAPE_NAMES = {
            "1. Солнечный плащ", "2. Теневой плащ", "3. Императорский", "4. Неоновый шлейф", "5. Плащ Феникса",
            "6. Ледяной плащ", "7. Плащ Сакуры", "8. Кибер-плащ", "9. Плащ Дракона", "10. Кровавый плащ",
            "11. Звёздный плащ", "12. Изумрудный плащ", "13. Плащ Валькирии", "14. Пустотный плащ", "15. Новогодний плащ"
    };

    private static final int[][] STYLE_PALETTES = {
            {0xFFFFFFFF, 0xFFE0F7FA},
            {0xFF8E0000, 0xFFFF1744},
            {0xFF4A148C, 0xFFD500F9},
            {0xFF00E5FF, 0xFF2979FF},
            {0xFFFF9E00, 0xFFFFEA00},
            {0xFF80DEEA, 0xFFE0F7FA},
            {0xFFFF3D00, 0xFFFFC400},
            {0xFF14141F, 0xFF42425A},
            {0xFFFF80AB, 0xFFFCE4EC},
            {0xFF00E676, 0xFF00B0FF},
            {0xFF263238, 0xFF78909C},
            {0xFFFF4081, 0xFF7C4DFF},
            {0xFFFFD700, 0xFFFFFFFF},
            {0xFF651FFF, 0xFF00E5FF},
            {0xFF80D8FF, 0xFFFFFFFF}
    };

    public static void renderAllPlayersInWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d cameraPos, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.world == null || client.player == null) return;
        if (client.options.getPerspective().isFirstPerson()) return;

        VisualConfig cfg = VisualConfig.INSTANCE;
        if (cfg.selectedWings == 0 && cfg.selectedHalo == 0 && cfg.selectedHat == 0 && cfg.selectedCape == 0 && !cfg.chinaHatEnabled) {
            return;
        }

        AbstractClientPlayerEntity player = client.player;
        double px = MathHelper.lerp(tickDelta, player.lastRenderX, player.getX());
        double py = MathHelper.lerp(tickDelta, player.lastRenderY, player.getY());
        double pz = MathHelper.lerp(tickDelta, player.lastRenderZ, player.getZ());

        float bodyYaw = MathHelper.lerpAngleDegrees(tickDelta, player.lastBodyYaw, player.bodyYaw);
        float headYaw = MathHelper.lerpAngleDegrees(tickDelta, player.lastHeadYaw, player.headYaw);
        float headPitch = MathHelper.lerpAngleDegrees(tickDelta, player.lastPitch, player.getPitch());
        boolean sneaking = player.isInSneakingPose();
        boolean flying = player.isGliding() || player.getAbilities().flying;
        float speed = (float) player.getVelocity().horizontalLength();
        boolean hasHelmet = hasHelmetEquipped(player.getEquippedStack(EquipmentSlot.HEAD));

        matrices.push();
        matrices.translate(px - cameraPos.x, py - cameraPos.y, pz - cameraPos.z);

        renderFullCosmeticSet(matrices, consumers, cfg, bodyYaw, headYaw, headPitch, sneaking, flying, speed, hasHelmet);

        matrices.pop();
    }

    public static void renderFullCosmeticSet(
            MatrixStack matrices,
            VertexConsumerProvider consumers,
            VisualConfig cfg,
            float bodyYaw,
            float headYaw,
            float headPitch,
            boolean sneaking,
            boolean flying,
            float horizontalSpeed,
            boolean hasHelmet
    ) {
        float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
        float bodyHeightOffset = sneaking ? -0.24f : 0.0f;
        float bodyLeanPitch = sneaking ? 28.0f : 0.0f;
        float backZ = sneaking ? -0.18f : -0.145f;

        if ((cfg.selectedWings >= 1 && cfg.selectedWings <= 15) || (cfg.selectedCape >= 1 && cfg.selectedCape <= 15)) {
            matrices.push();
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-bodyYaw));
            matrices.translate(0.0f, 1.38f + bodyHeightOffset, backZ);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(bodyLeanPitch));

            if (cfg.selectedWings >= 1 && cfg.selectedWings <= 15) {
                renderLayeredFeatheredWings(matrices, consumers, cfg.selectedWings, time, flying, horizontalSpeed);
            }
            if (cfg.selectedCape >= 1 && cfg.selectedCape <= 15) {
                renderFlowingGradientCape(matrices, consumers, cfg.selectedCape, time, horizontalSpeed, sneaking);
            }
            matrices.pop();
        }

        if (cfg.selectedHat != 0 || cfg.selectedHalo != 0 || cfg.chinaHatEnabled) {
            matrices.push();
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-headYaw));
            matrices.translate(0.0f, 1.44f + bodyHeightOffset, sneaking ? -0.06f : 0.0f);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(headPitch));

            float helmetLift = (cfg.autoFitHelmet && hasHelmet) ? 0.068f : 0.0f;

            if (cfg.selectedHat >= 1 && cfg.selectedHat <= 15) {
                renderStyledHat(matrices, consumers, cfg.selectedHat, helmetLift, time);
            } else if (cfg.chinaHatEnabled) {
                renderStyledHat(matrices, consumers, 13, helmetLift, time);
            }

            if (cfg.selectedHalo >= 1 && cfg.selectedHalo <= 15) {
                renderStyledHalo(matrices, consumers, cfg.selectedHalo, helmetLift, time);
            }
            matrices.pop();
        }
    }

    public static void renderCardPreview(MatrixStack matrices, VertexConsumerProvider consumers, int subTab, int styleIndex) {
        float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time * 42.0f));
        if (subTab == 0) {
            matrices.scale(0.85f, 0.85f, 0.85f);
            renderLayeredFeatheredWings(matrices, consumers, styleIndex, time, true, 0.2f);
        } else if (subTab == 1) {
            matrices.translate(0.0f, -0.58f, 0.0f);
            matrices.scale(1.3f, 1.3f, 1.3f);
            renderStyledHalo(matrices, consumers, styleIndex, 0.0f, time);
        } else if (subTab == 2) {
            matrices.translate(0.0f, -0.52f, 0.0f);
            matrices.scale(1.3f, 1.3f, 1.3f);
            renderStyledHat(matrices, consumers, styleIndex, 0.0f, time);
        } else if (subTab == 4) {
            matrices.translate(0.0f, 0.35f, 0.0f);
            renderFlowingGradientCape(matrices, consumers, styleIndex, time, 0.15f, false);
        }
        matrices.pop();
    }

    public static void renderCornerAiPetHud(DrawContext ctx, MinecraftClient client) {
        VisualConfig cfg = VisualConfig.INSTANCE;
        if (cfg.selectedPet <= 0 || cfg.selectedPet > 4 || client == null) return;

        int sw = ctx.getScaledWindowWidth();
        int sh = ctx.getScaledWindowHeight();
        int x = (cfg.cornerPetX >= 0) ? cfg.cornerPetX : (sw - 56);
        int y = (cfg.cornerPetY >= 0) ? cfg.cornerPetY : (sh - 56);

        SunRender2D.drawGlassPanel(ctx, x, y, 48, 48, 12, 0xCC0B0D14);
        float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
        SunAiMascots.drawMascot(ctx, cfg.selectedPet, x + 24.0f, y + 22.0f, 32.0f, time);
    }

    private static final net.minecraft.util.Identifier WHITE_TEX = net.minecraft.util.Identifier.of("sunvisuals", "generated_cosmetic_white");
    private static boolean whiteReady = false;

    // плотный цветной четырёхугольник (не выцветает на снегу, в отличие от свечения)
    private static void solid(VertexConsumerProvider consumers, Matrix4f m, float[] p, int col, float shade) {
        if (!whiteReady) {
            net.minecraft.client.texture.NativeImage img = new net.minecraft.client.texture.NativeImage(net.minecraft.client.texture.NativeImage.Format.RGBA, 2, 2, false);
            for (int i = 0; i != 4; i++) img.setColorArgb(i % 2, i / 2, 0xFFFFFFFF);
            MinecraftClient.getInstance().getTextureManager().registerTexture(WHITE_TEX,
                    new net.minecraft.client.texture.NativeImageBackedTexture(() -> "cosmetic_white", img));
            whiteReady = true;
        }
        VertexConsumer vc = consumers.getBuffer(RenderLayers.entityTranslucent(WHITE_TEX));
        int a = col >>> 24;
        int r = (int) (((col >> 16) & 255) * shade), g = (int) (((col >> 8) & 255) * shade), b = (int) ((col & 255) * shade);
        for (int i = 0; i != 12; i += 3) {
            vc.vertex(m, p[i], p[i + 1], p[i + 2]).color(r, g, b, a).texture(0.5f, 0.5f)
                    .overlay(net.minecraft.client.render.OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0.0f, 1.0f, 0.0f);
        }
    }

    private static void box(VertexConsumerProvider c, Matrix4f m, float x, float y, float z, float hx, float hy, float hz, int col) {
        float a = x - hx, b = x + hx, d = y - hy, e = y + hy, f = z - hz, g = z + hz;
        solid(c, m, new float[]{a, e, f, a, e, g, b, e, g, b, e, f}, col, 1.0f);
        solid(c, m, new float[]{a, d, f, b, d, f, b, d, g, a, d, g}, col, 0.55f);
        solid(c, m, new float[]{a, d, g, b, d, g, b, e, g, a, e, g}, col, 0.85f);
        solid(c, m, new float[]{b, d, f, a, d, f, a, e, f, b, e, f}, col, 0.85f);
        solid(c, m, new float[]{a, d, f, a, d, g, a, e, g, a, e, f}, col, 0.7f);
        solid(c, m, new float[]{b, d, g, b, d, f, b, e, f, b, e, g}, col, 0.7f);
    }

    private static void glow(VertexConsumerProvider c, Matrix4f m, float x, float y, float z, float h, int col) {
        drawGlowBox(c.getBuffer(RenderLayers.lightning()), m, x, y, z, h, h, h, col);
    }

    // перо: широкое у основания, с острым кончиком и светящейся жилкой
    private static void feather(VertexConsumerProvider c, Matrix4f m, float x, float y, float z, float side, float len, float w, int top, int tip) {
        float lean = side * len * 0.22f;
        solid(c, m, new float[]{x - w, y, z, x + w, y, z, x + w + lean * 0.7f, y - len * 0.7f, z, x - w + lean * 0.7f, y - len * 0.7f, z}, top, 1.0f);
        solid(c, m, new float[]{x - w + lean * 0.7f, y - len * 0.7f, z, x + w + lean * 0.7f, y - len * 0.7f, z,
                x + lean, y - len, z, x + lean, y - len, z}, tip, 1.0f);
        drawGlowBox(c.getBuffer(RenderLayers.lightning()), m, x + lean * 0.3f, y - len * 0.3f, z, 0.006f, len * 0.25f, 0.006f, withAlpha(tip, 0.6f));
    }

    private static void renderLayeredFeatheredWings(MatrixStack matrices, VertexConsumerProvider consumers, int style, float time, boolean flying, float speed) {
        int[] pal = STYLE_PALETTES[(style - 1) % 15];
        boolean membrane = style == 2 || style == 3 || style == 11;
        boolean butterfly = style == 12;
        float flapSpeed = flying ? 6.8f : 2.4f + Math.min(speed, 0.3f) * 7.0f;
        float amp = flying ? 26.0f : 11.0f;
        float inner = MathHelper.sin(time * flapSpeed) * amp;
        float outer = MathHelper.sin(time * flapSpeed - 0.6f) * amp * 0.8f;

        for (int side = -1; side <= 1; side += 2) {
            matrices.push();
            matrices.translate(side * 0.07f, 0.0f, -0.03f);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * (22.0f + inner)));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 10.0f));
            Matrix4f m = matrices.peek().getPositionMatrix();

            if (butterfly) {
                for (int part = 0; part != 2; part++) {
                    float r = part == 0 ? 0.55f : 0.38f;
                    float cy = part == 0 ? 0.14f : -0.34f;
                    for (int i = 0; i != 14; i++) {
                        float a1 = i * MathHelper.TAU / 14, a2 = (i + 1) * MathHelper.TAU / 14;
                        float cx = side * r;
                        solid(consumers, m, new float[]{side * 0.02f, cy * 0.3f, 0,
                                cx + MathHelper.cos(a1) * r, cy + MathHelper.sin(a1) * r * 0.72f, 0,
                                cx + MathHelper.cos(a2) * r, cy + MathHelper.sin(a2) * r * 0.72f, 0,
                                side * 0.02f, cy * 0.3f, 0}, withAlpha(lerpColor(pal[0], pal[1], i / 14.0f), 0.85f), 1.0f);
                        glow(consumers, m, cx + MathHelper.cos(a1) * r, cy + MathHelper.sin(a1) * r * 0.72f, 0, 0.014f, pal[1]);
                    }
                }
            } else {
                // плечевая кость
                for (int i = 0; i != 8; i++) {
                    box(consumers, m, side * (0.03f + i * 0.062f), 0.08f + i * 0.026f, 0, 0.042f, 0.032f - i * 0.002f, 0.024f, pal[0]);
                }
                if (!membrane) {
                    for (int f = 0; f != 7; f++) {
                        float t = f / 7.0f;
                        feather(consumers, m, side * (0.05f + f * 0.068f), 0.09f + f * 0.023f, 0.012f, side, 0.34f + t * 0.3f, 0.04f,
                                pal[0], lerpColor(pal[0], pal[1], 0.5f));
                        feather(consumers, m, side * (0.05f + f * 0.068f), 0.10f + f * 0.023f, -0.006f, side, 0.2f + t * 0.14f, 0.038f,
                                lightenColor(pal[0], 35), pal[0]);
                    }
                }
            }

            if (!butterfly) {
                matrices.translate(side * 0.49f, 0.27f, 0.0f);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * (12.0f + outer)));
                Matrix4f o = matrices.peek().getPositionMatrix();
                if (membrane) {
                    float[][] tips = {{0.55f, 0.2f}, {0.6f, -0.22f}, {0.4f, -0.52f}, {0.1f, -0.62f}, {-0.28f, -0.5f}};
                    for (int i = 0; i != tips.length - 1; i++) {
                        float ax = side * tips[i][0], ay = tips[i][1], bx = side * tips[i + 1][0], by = tips[i + 1][1];
                        solid(consumers, o, new float[]{0, 0, 0, ax, ay, 0, (ax + bx) * 0.38f, (ay + by) * 0.38f, 0, bx, by, 0},
                                withAlpha(lerpColor(pal[0], pal[1], 0.25f + i * 0.15f), 0.92f), 0.9f);
                    }
                    for (int i = 0; i != tips.length - 1; i++) { // пальцы с когтями
                        for (int k = 1; k != 9; k++) {
                            box(consumers, o, side * tips[i][0] * k / 8, tips[i][1] * k / 8, 0.006f, 0.017f, 0.017f, 0.012f, pal[0]);
                        }
                        glow(consumers, o, side * tips[i][0], tips[i][1], 0.006f, 0.022f, pal[1]);
                    }
                } else {
                    for (int f = 0; f != 10; f++) {
                        float t = f / 10.0f;
                        feather(consumers, o, side * f * 0.06f, 0.0f - t * t * 0.1f, (f % 2) * 0.008f, side * (1.0f + t * 2.2f),
                                0.66f - t * 0.3f, 0.037f, lerpColor(pal[0], pal[1], t * 0.7f), pal[1]);
                    }
                }
            }
            matrices.pop();

            // искры вокруг крыла
            Matrix4f base = matrices.peek().getPositionMatrix();
            for (int i = 0; i != 6; i++) {
                float t = (time * 0.6f + i / 6.0f) % 1.0f;
                glow(consumers, base, side * (0.25f + i * 0.15f), 0.2f - t * 0.8f, -0.25f - t * 0.1f, 0.014f * (1 - t), pal[1]);
            }
        }
    }

    private static void renderFlowingGradientCape(MatrixStack matrices, VertexConsumerProvider consumers, int style, float time, float speed, boolean sneaking) {
        int[] pal = STYLE_PALETTES[(style - 1) % 15];
        int segs = 18;
        float segH = 0.96f / segs;
        matrices.push();
        matrices.translate(0.0f, 0.03f, -0.015f);
        float tilt = (sneaking ? 18.0f : 7.0f) + Math.min(48.0f, speed * 145.0f);
        for (int i = 0; i != segs; i++) {
            float t = i / (float) segs;
            float wave = MathHelper.sin(time * 3.8f - i * 0.4f) * (1.6f + speed * 8.0f);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(tilt / segs + wave * 0.25f));
            Matrix4f m = matrices.peek().getPositionMatrix();
            float w = 0.23f + t * 0.07f;
            int col = lerpColor(pal[0], pal[1], t * t);
            solid(consumers, m, new float[]{-w, 0, 0, w, 0, 0, w + 0.004f, -segH, 0, -w - 0.004f, -segH, 0}, col, 1.0f);
            int edge = lightenColor(pal[1], 60);
            glow(consumers, m, -w, -segH * 0.5f, 0, 0.013f, edge);
            glow(consumers, m, w, -segH * 0.5f, 0, 0.013f, edge);
            // эмблема-ромб посередине
            float d = 0.11f - Math.abs(i - 7) * 0.035f;
            if (d > 0) box(consumers, m, 0, -segH * 0.5f, -0.006f, d, segH * 0.5f, 0.002f, edge);
            matrices.translate(0.0f, -segH, 0.0f);
        }
        matrices.pop();
    }

    // кольцо из точек: r радиус, wave высота волны
    private static void dots(VertexConsumerProvider c, Matrix4f m, float y, float r, int n, float size, float spin, float wave, int[] pal) {
        for (int i = 0; i != n; i++) {
            float a = i * MathHelper.TAU / n + spin;
            glow(c, m, MathHelper.cos(a) * r, y + MathHelper.sin(a * 5) * wave, MathHelper.sin(a) * r, size,
                    lerpColor(pal[0], pal[1], (MathHelper.sin(a * 2) + 1) * 0.5f));
        }
    }

    private static void renderStyledHalo(MatrixStack matrices, VertexConsumerProvider c, int style, float helmetLift, float time) {
        int[] pal = STYLE_PALETTES[(style - 1) % 15];
        Matrix4f m = matrices.peek().getPositionMatrix();
        float y = 0.62f + helmetLift + MathHelper.sin(time * 3.0f) * 0.022f;
        float spin = time * 1.4f;
        if (style == 10) { // сердце
            for (int i = 0; i != 48; i++) {
                float a = i * MathHelper.TAU / 48;
                float s = MathHelper.sin(a);
                float x = 16 * s * s * s;
                float z = 13 * MathHelper.cos(a) - 5 * MathHelper.cos(2 * a) - 2 * MathHelper.cos(3 * a) - MathHelper.cos(4 * a);
                glow(c, m, x * 0.015f, y, z * 0.015f, 0.018f, pal[0]);
            }
            return;
        }
        int n = style == 6 ? 18 : 56;
        dots(c, m, y, 0.23f, n, 0.018f, spin, style == 14 ? 0.035f : 0.0f, pal);
        if (style == 2 || style == 11) dots(c, m, y + 0.09f, 0.16f, 40, 0.014f, -spin, 0, pal);
        if (style == 3 || style == 4 || style == 8 || style == 11 || style == 14) {
            for (int i = 0; i != 10; i++) { // лучи и шипы
                float a = i * MathHelper.TAU / 10 + spin;
                for (int k = 1; k != 4; k++) {
                    float r = style == 4 ? 0.23f + k * 0.035f : 0.23f;
                    float up = style == 4 ? 0 : k * 0.03f * (style == 8 ? -1 : 1);
                    glow(c, m, MathHelper.cos(a) * r, y + up, MathHelper.sin(a) * r, 0.016f - k * 0.003f, pal[1]);
                }
            }
        }
        if (style == 9 || style == 13 || style == 15 || style == 7) {
            for (int i = 0; i != 5; i++) { // звёзды и спутники на орбите
                float a = i * MathHelper.TAU / 5 - time * 2.2f;
                float sx = MathHelper.cos(a) * 0.34f, sz = MathHelper.sin(a) * 0.34f, sy = y + MathHelper.sin(a + time) * 0.07f;
                glow(c, m, sx, sy, sz, 0.024f, 0xFFFFFFFF);
                glow(c, m, sx, sy + 0.045f, sz, 0.009f, pal[0]);
                glow(c, m, sx, sy - 0.045f, sz, 0.009f, pal[0]);
            }
        }
    }

    private static void renderStyledHat(MatrixStack matrices, VertexConsumerProvider c, int style, float lift, float time) {
        int[] pal = STYLE_PALETTES[(style - 1) % 15];
        Matrix4f m = matrices.peek().getPositionMatrix();
        float y = 0.5f + lift;
        switch (style) {
            case 1, 2, 3 -> { // ушки
                float h = style == 3 ? 0.34f : 0.17f;
                for (int side = -1; side <= 1; side += 2) {
                    float x = side * 0.15f, w = style == 3 ? 0.055f : 0.085f;
                    solid(c, m, new float[]{x - w, y, 0.03f, x + w, y, 0.03f, x + side * 0.025f, y + h, 0.02f, x + side * 0.025f, y + h, 0.02f}, pal[0], 1.0f);
                    solid(c, m, new float[]{x - w * 0.5f, y + 0.015f, 0.036f, x + w * 0.5f, y + 0.015f, 0.036f,
                            x + side * 0.018f, y + h * 0.75f, 0.028f, x + side * 0.018f, y + h * 0.75f, 0.028f}, 0xFFFF9EC4, 1.0f);
                }
            }
            case 4, 5 -> { // рога
                for (int side = -1; side <= 1; side += 2) {
                    for (int i = 0; i != 7; i++) {
                        float x = side * (0.16f + i * 0.022f + (style == 4 ? i * i * 0.002f : 0));
                        box(c, m, x, y + i * 0.036f, 0.03f, 0.036f - i * 0.004f, 0.024f, 0.036f - i * 0.004f, lerpColor(pal[0], pal[1], i / 6.0f));
                        if (style == 5 && (i == 2 || i == 4)) {
                            box(c, m, x + side * 0.055f, y + i * 0.036f + 0.035f, 0.03f, 0.045f, 0.012f, 0.012f, pal[1]);
                        }
                    }
                }
            }
            case 6 -> { // пропеллер
                box(c, m, 0, y + 0.02f, 0, 0.26f, 0.025f, 0.26f, 0xFF2979FF);
                box(c, m, 0, y + 0.07f, 0, 0.18f, 0.035f, 0.18f, 0xFFFF1744);
                box(c, m, 0, y + 0.14f, 0, 0.014f, 0.05f, 0.014f, 0xFFCFD8DC);
                matrices.push();
                matrices.translate(0, y + 0.19f, 0);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotation(time * 14.0f));
                Matrix4f r = matrices.peek().getPositionMatrix();
                box(c, r, 0.11f, 0, 0, 0.1f, 0.006f, 0.035f, 0xFFFFEA00);
                box(c, r, -0.11f, 0, 0, 0.1f, 0.006f, 0.035f, 0xFF00E676);
                matrices.pop();
            }
            case 7, 15 -> { // короны
                int base = style == 7 ? 0xFFFFC928 : 0xFF9FE4FF;
                for (int i = 0; i != 24; i++) {
                    float a = i * MathHelper.TAU / 24;
                    float x = MathHelper.cos(a) * 0.23f, z = MathHelper.sin(a) * 0.23f;
                    box(c, m, x, y + 0.045f, z, 0.033f, 0.045f, 0.033f, base);
                    if (i % 3 == 0) {
                        box(c, m, x, y + 0.125f, z, 0.02f, 0.045f, 0.02f, base);
                        glow(c, m, x, y + 0.19f, z, 0.02f, style == 7 ? 0xFFFF3355 : 0xFFFFFFFF);
                    }
                }
            }
            case 8 -> {
                box(c, m, 0, y + 0.035f, 0, 0.28f, 0.04f, 0.28f, 0xFFFFFFFF);
                for (int i = 0; i != 7; i++) {
                    float t = i / 6.0f;
                    box(c, m, t * t * 0.2f, y + 0.09f + i * 0.045f - t * t * 0.08f, -t * 0.05f, 0.21f - i * 0.027f, 0.027f, 0.21f - i * 0.027f, 0xFFD50000);
                }
                box(c, m, 0.22f, y + 0.25f, -0.05f, 0.055f, 0.055f, 0.055f, 0xFFFFFFFF);
            }
            case 9, 12 -> { // шляпа ведьмы и цилиндр
                int body = style == 9 ? 0xFF3A1760 : 0xFF17171F;
                box(c, m, 0, y + 0.015f, 0, style == 9 ? 0.4f : 0.31f, 0.016f, style == 9 ? 0.4f : 0.31f, body);
                for (int i = 0; i != 8; i++) {
                    float w = style == 9 ? 0.21f - i * 0.025f : 0.19f;
                    box(c, m, 0, y + 0.06f + i * 0.045f, style == 9 ? -i * i * 0.003f : 0, w, 0.024f, w, i == 1 ? pal[1] : body);
                }
            }
            case 10 -> { // наушники
                for (int i = 0; i != 13; i++) {
                    float a = i * MathHelper.PI / 12;
                    box(c, m, MathHelper.cos(a) * 0.29f, y - 0.24f + MathHelper.sin(a) * 0.29f, 0, 0.038f, 0.026f, 0.04f, 0xFF20222C);
                }
                for (int side = -1; side <= 1; side += 2) {
                    box(c, m, side * 0.29f, y - 0.26f, 0, 0.045f, 0.1f, 0.085f, 0xFF20222C);
                    glow(c, m, side * 0.34f, y - 0.26f, 0, 0.035f, pal[0]);
                }
            }
            case 11 -> { // капюшон
                box(c, m, 0, y + 0.03f, -0.02f, 0.29f, 0.035f, 0.29f, 0xFF191923);
                box(c, m, 0, y - 0.22f, -0.29f, 0.29f, 0.25f, 0.025f, 0xFF191923);
                for (int side = -1; side <= 1; side += 2) {
                    box(c, m, side * 0.29f, y - 0.22f, -0.04f, 0.025f, 0.25f, 0.26f, 0xFF22222E);
                }
            }
            case 13 -> { // кепка
                box(c, m, 0, y + 0.03f, 0, 0.27f, 0.035f, 0.27f, 0xFFFF9E00);
                box(c, m, 0, y + 0.09f, -0.02f, 0.21f, 0.03f, 0.21f, 0xFFFF9E00);
                box(c, m, 0, y + 0.012f, 0.36f, 0.21f, 0.014f, 0.11f, 0xFF20222C);
                glow(c, m, 0, y + 0.06f, 0.275f, 0.03f, 0xFFFFEA00);
            }
            default -> { // лавровый венок
                for (int i = 0; i != 30; i++) {
                    float a = i * MathHelper.TAU / 30;
                    if (MathHelper.sin(a) > 0.93f) continue;
                    box(c, m, MathHelper.cos(a) * 0.27f, y - 0.05f + (i % 2) * 0.04f, MathHelper.sin(a) * 0.27f,
                            0.032f, 0.02f, 0.032f, i % 2 == 0 ? 0xFF7CB342 : 0xFFD4B83A);
                }
            }
        }
    }

private static boolean hasHelmetEquipped(ItemStack stack) {
if (stack == null || stack.isEmpty()) return false;
EquippableComponent eq = stack.get(DataComponentTypes.EQUIPPABLE);
return eq != null && eq.slot() == EquipmentSlot.HEAD;
}
private static void drawGlowBox(VertexConsumer vc, Matrix4f mat, float cx, float cy, float cz, float hx, float hy, float hz, int col) {
float x0 = cx - hx, x1 = cx + hx, y0 = cy - hy, y1 = cy + hy, z0 = cz - hz, z1 = cz + hz;
putGlowQuad(vc, mat, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, col);
putGlowQuad(vc, mat, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, col);
putGlowQuad(vc, mat, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, col);
putGlowQuad(vc, mat, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, col);
putGlowQuad(vc, mat, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, col);
putGlowQuad(vc, mat, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, col);
}
private static void putGlowQuad(VertexConsumer vc, Matrix4f mat,
float x1, float y1, float z1, float x2, float y2, float z2,
float x3, float y3, float z3, float x4, float y4, float z4, int col) {
int a = (col >>> 24) & 0xFF, r = (col >>> 16) & 0xFF, g = (col >>> 8) & 0xFF, b = col & 0xFF;
vc.vertex(mat, x1, y1, z1).color(r, g, b, a);
vc.vertex(mat, x2, y2, z2).color(r, g, b, a);
vc.vertex(mat, x3, y3, z3).color(r, g, b, a);
vc.vertex(mat, x4, y4, z4).color(r, g, b, a);
}
private static int lerpColor(int c1, int c2, float t) {
int a = (int) MathHelper.lerp(t, (c1 >>> 24) & 0xFF, (c2 >>> 24) & 0xFF);
int r = (int) MathHelper.lerp(t, (c1 >>> 16) & 0xFF, (c2 >>> 16) & 0xFF);
int g = (int) MathHelper.lerp(t, (c1 >>> 8) & 0xFF, (c2 >>> 8) & 0xFF);
int b = (int) MathHelper.lerp(t, c1 & 0xFF, c2 & 0xFF);
return (a << 24) | (r << 16) | (g << 8) | b;
}
private static int lightenColor(int argb, int add) {
int a = (argb >>> 24) & 0xFF;
int r = Math.min(255, ((argb >>> 16) & 0xFF) + add);
int g = Math.min(255, ((argb >>> 8) & 0xFF) + add);
int b = Math.min(255, (argb & 0xFF) + add);
return (a << 24) | (r << 16) | (g << 8) | b;
}
private static int withAlpha(int argb, float alpha) {
int a = MathHelper.clamp((int) (alpha * 255.0f), 0, 255);
return (a << 24) | (argb & 0x00FFFFFF);
}
}
