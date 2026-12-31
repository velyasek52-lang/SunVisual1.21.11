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

    private static void renderLayeredFeatheredWings(MatrixStack matrices, VertexConsumerProvider consumers, int style, float time, boolean flying, float speed) {
        int[] pal = STYLE_PALETTES[(style - 1) % 15];
        VertexConsumer vc = consumers.getBuffer(RenderLayers.lightning());

        float flapSpeed = flying ? 6.8f : (2.4f + speed * 7.0f);
        float flapAmp = flying ? 26.0f : (10.0f + speed * 14.0f);
        float innerFlap = MathHelper.sin(time * flapSpeed) * flapAmp;
        float outerFlap = MathHelper.sin(time * flapSpeed - 0.55f) * (flapAmp * 0.65f);

        for (int side = -1; side <= 1; side += 2) {
            matrices.push();
matrices.translate(side * 0.06f, -0.02f, -0.01f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * (24.0f + innerFlap)));
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * -8.0f));
Matrix4f m1 = matrices.peek().getPositionMatrix();
int innerFeathers = 7;
for (int f = 0; f != innerFeathers; f++) {
float t = f / (float) innerFeathers;
float fx = side * (0.04f + f * 0.068f);
float fy = 0.14f - f * 0.012f;
float fLen = 0.56f + MathHelper.sin(t * MathHelper.PI) * 0.18f;
int col = lerpColor(pal[0], pal[1], t * 0.55f);
drawGlowBox(vc, m1, fx, fy - fLen * 0.5f, (f % 2) * 0.008f, 0.036f, fLen * 0.5f, 0.010f, withAlpha(col, 0.94f));
}
matrices.translate(side * 0.48f, 0.02f, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * (14.0f + outerFlap)));
Matrix4f m2 = matrices.peek().getPositionMatrix();
int outerFeathers = 8;
for (int f = 0; f != outerFeathers; f++) {
float t = f / (float) outerFeathers;
float fx = side * (0.03f + f * 0.072f);
float fy = 0.10f - f * 0.032f;
float fLen = 0.66f * (1.0f - t * 0.42f);
int col = lerpColor(pal[0], pal[1], 0.50f + t * 0.50f);
drawGlowBox(vc, m2, fx, fy - fLen * 0.5f, (f % 2) * 0.008f, 0.034f, fLen * 0.5f, 0.009f, withAlpha(col, 0.90f));
}
matrices.pop();
}
}
private static void renderFlowingGradientCape(MatrixStack matrices, VertexConsumerProvider consumers, int style, float time, float speed, boolean sneaking) {
int[] pal = STYLE_PALETTES[(style - 1) % 15];
VertexConsumer vc = consumers.getBuffer(RenderLayers.lightning());
int segs = 10;
float totalLen = 0.96f;
float segH = totalLen / segs;
float halfW = 0.25f;
matrices.push();
matrices.translate(0.0f, 0.03f, -0.015f);
float baseTilt = (sneaking ? 18.0f : 7.0f) + Math.min(48.0f, speed * 145.0f);
for (int i = 0; i != segs; i++) {
float t = i / (float) segs;
float wave = MathHelper.sin(time * 3.8f - i * 0.55f) * (2.2f + speed * 11.0f);
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees((baseTilt / segs) + wave * 0.25f));
Matrix4f mat = matrices.peek().getPositionMatrix();
int col = lerpColor(pal[0], pal[1], t);
int borderCol = lightenColor(pal[1], 45);
drawGlowBox(vc, mat, 0.0f, -segH * 0.5f, 0.0f, halfW, segH * 0.52f, 0.010f, withAlpha(col, 0.94f));
drawGlowBox(vc, mat, -halfW, -segH * 0.5f, 0.0f, 0.014f, segH * 0.52f, 0.013f, withAlpha(borderCol, 0.95f));
drawGlowBox(vc, mat, halfW, -segH * 0.5f, 0.0f, 0.014f, segH * 0.52f, 0.013f, withAlpha(borderCol, 0.95f));
matrices.translate(0.0f, -segH, 0.0f);
}
matrices.pop();
}
private static void renderStyledHalo(MatrixStack matrices, VertexConsumerProvider consumers, int style, float helmetLift, float time) {
int[] pal = STYLE_PALETTES[(style - 1) % 15];
VertexConsumer vc = consumers.getBuffer(RenderLayers.lightning());
Matrix4f mat = matrices.peek().getPositionMatrix();
float y = 0.58f + helmetLift + MathHelper.sin(time * 3.0f) * 0.022f;
int segs = 36;
float rIn = 0.20f;
float rOut = 0.245f;
for (int i = 0; i != segs; i++) {
float a1 = (i / (float) segs) * MathHelper.TAU + time * 1.4f;
float a2 = ((i + 1) / (float) segs) * MathHelper.TAU + time * 1.4f;
int col = lerpColor(pal[0], pal[1], (MathHelper.sin(a1 * 2.0f) + 1.0f) * 0.5f);
float c1 = MathHelper.cos(a1), s1 = MathHelper.sin(a1);
float c2 = MathHelper.cos(a2), s2 = MathHelper.sin(a2);
putGlowQuad(vc, mat, c1 * rIn, y, s1 * rIn, c1 * rOut, y, s1 * rOut, c2 * rOut, y, s2 * rOut, c2 * rIn, y, s2 * rIn, col);
}
}
private static void renderStyledHat(MatrixStack matrices, VertexConsumerProvider consumers, int style, float helmetLift, float time) {
int[] pal = STYLE_PALETTES[(style - 1) % 15];
VertexConsumer vc = consumers.getBuffer(RenderLayers.lightning());
Matrix4f mat = matrices.peek().getPositionMatrix();
float topY = 0.49f + helmetLift;
if (style <= 3) {
for (int side = -1; side <= 1; side += 2) {
float ex = side * 0.16f;
float h = (style == 3) ? 0.28f : 0.16f;
drawGlowBox(vc, mat, ex, topY + h * 0.5f, 0.02f, 0.045f, h * 0.5f, 0.025f, pal[0]);
drawGlowBox(vc, mat, ex, topY + h * 0.45f, 0.028f, 0.025f, h * 0.35f, 0.012f, pal[1]);
}
} else if (style == 4 || style == 5) {
for (int side = -1; side <= 1; side += 2) {
matrices.push();
matrices.translate(side * 0.18f, topY + 0.06f, 0.04f);
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * -22.0f));
Matrix4f hm = matrices.peek().getPositionMatrix();
drawGlowBox(vc, hm, 0.0f, 0.08f, 0.0f, 0.025f, 0.09f, 0.025f, pal[0]);
drawGlowBox(vc, hm, side * 0.03f, 0.17f, 0.02f, 0.018f, 0.06f, 0.018f, pal[1]);
matrices.pop();
}
} else if (style == 8) {
drawGlowBox(vc, mat, 0.0f, topY + 0.03f, 0.0f, 0.27f, 0.035f, 0.27f, 0xFFFFFFFF);
drawGlowBox(vc, mat, 0.0f, topY + 0.11f, 0.0f, 0.21f, 0.065f, 0.21f, 0xFFD50000);
drawGlowBox(vc, mat, 0.0f, topY + 0.21f, -0.03f, 0.13f, 0.055f, 0.13f, 0xFFD50000);
drawGlowBox(vc, mat, 0.0f, topY + 0.29f, -0.07f, 0.055f, 0.055f, 0.055f, 0xFFFFFFFF);
} else {
int segs = 28;
float rBase = 0.44f;
float peakY = topY + 0.22f;
for (int i = 0; i != segs; i++) {
float a1 = (i / (float) segs) * MathHelper.TAU + time * 0.4f;
float a2 = ((i + 1) / (float) segs) * MathHelper.TAU + time * 0.4f;
int col = lerpColor(pal[0], pal[1], (i % 2 == 0) ? 0.2f : 0.8f);
putGlowQuad(vc, mat,
0.0f, peakY, 0.0f,
MathHelper.cos(a1) * rBase, topY + 0.02f, MathHelper.sin(a1) * rBase,
MathHelper.cos(a2) * rBase, topY + 0.02f, MathHelper.sin(a2) * rBase,
0.0f, peakY, 0.0f, col);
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
