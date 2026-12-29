package com.sunvisuals.render;

import com.sunvisuals.SunFont;
import com.sunvisuals.SunRender2D;
import com.sunvisuals.core.VisualConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class CosmeticsRenderer {

    public static final String[] WINGS_NAMES = {
            "1. Ангельские крылья", "2. Крылья Демона", "3. Крылья Дракона", "4. Неоновые крылья", "5. Солнечные крылья",
            "6. Кристальные крылья", "7. Крылья Феникса", "8. Теневые крылья", "9. Крылья Сакуры", "10. Кибер-крылья",
            "11. Летучая мышь", "12. Крылья Бабочки", "13. Крылья Валькирии", "14. Плазменные крылья", "15. Золотые крылья"
    };

    public static final String[] HALO_NAMES = {
            "1. Классический нимб", "2. Двойной нимб", "3. Шипастый нимб", "4. Солнечный нимб", "5. Неоновый нимб",
            "6. Разбитый нимб", "7. Ангельское кольцо", "8. Демон-кольцо", "9. Звёздный нимб", "10. Нимб Сердце",
            "11. Императорский нимб", "12. Кибер-кольцо", "13. Орбитальный нимб", "14. Огненный нимб", "15. Кристальный нимб"
    };

    public static final String[] HAT_NAMES = {
            "1. Ушки Кота", "2. Ушки Лисы", "3. Ушки Зайца", "4. Рога Демона", "5. Рога Оленя",
            "6. Шапка-Пропеллер", "7. Корона Солнца", "8. Новогодняя шапка", "9. Шляпа Ведьмы", "10. Игровые наушники",
            "11. Теневой капюшон", "12. Цилиндр", "13. Кепка Sun", "14. Лавровый венок", "15. Астро-шлем"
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
            "11. Звёздный плащ", "12. Изумрудный плащ", "13. Плащ Валькирии", "14. Пустотный плащ", "15. Золотой плащ"
    };

    private static final Identifier TEX_WHITE_WOOL = Identifier.of("minecraft", "textures/block/white_wool.png");
    private static final Identifier TEX_GOLD = Identifier.of("minecraft", "textures/block/gold_block.png");
    private static final Identifier TEX_NETHERITE = Identifier.of("minecraft", "textures/block/netherite_block.png");
    private static final Identifier TEX_TERRACOTTA = Identifier.of("minecraft", "textures/block/orange_terracotta.png");
    private static final Identifier TEX_LAPIS = Identifier.of("minecraft", "textures/block/lapis_block.png");
    private static final Identifier TEX_EMERALD = Identifier.of("minecraft", "textures/block/emerald_block.png");
    private static final Identifier TEX_AMETHYST = Identifier.of("minecraft", "textures/block/amethyst_block.png");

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
            {0xFFFFB300, 0xFFFFF59D}
    };

    /**
     * Рендерит косметику ТОЛЬКО на самом владельце клиента (чужие игроки не копируют твою косметику).
     * ИИ-пет около головы убран — он живёт в правом нижнем углу экрана (HUD)!
     */
    public static void renderAllPlayersInWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d cameraPos, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.world == null || client.player == null) return;

        // В 1-м лице косметика над головой/за спиной не мешает обзору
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
        float headPitch = MathHelper.lerp(tickDelta, player.lastPitch, player.getPitch());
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
        float bodyHeightOffset = sneaking ? -0.22f : 0.0f;
        float bodyLeanPitch = sneaking ? 28.0f : 0.0f;

        // 1. СПИНА (КРЫЛЬЯ И ПЛАЩ)
        if ((cfg.selectedWings >= 1 && cfg.selectedWings <= 15) || (cfg.selectedCape >= 1 && cfg.selectedCape <= 15)) {
            matrices.push();
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-bodyYaw));
            matrices.translate(0.0f, 1.38f + bodyHeightOffset, -0.14f);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-bodyLeanPitch));

            if (cfg.selectedWings >= 1 && cfg.selectedWings <= 15) {
                renderWingsModel(matrices, consumers, cfg.selectedWings, time, flying, horizontalSpeed);
            }
            if (cfg.selectedCape >= 1 && cfg.selectedCape <= 15) {
                renderCapeModel(matrices, consumers, cfg.selectedCape, time, flying, horizontalSpeed);
            }
            matrices.pop();
        }

        // 2. ГОЛОВА (УШКИ И ШАПКИ РОВНО НА МАКУШКЕ + НИМБ + CHINA HAT)
        if ((cfg.selectedHalo >= 1 && cfg.selectedHalo <= 15) || (cfg.selectedHat >= 1 && cfg.selectedHat <= 15) || cfg.chinaHatEnabled) {
            matrices.push();
            matrices.translate(0.0f, 1.50f + bodyHeightOffset, 0.0f);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-headYaw));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(headPitch));

            if (cfg.autoFitHelmet && hasHelmet) {
                matrices.translate(0.0f, 0.055f, 0.0f);
            }

            if (cfg.selectedHalo >= 1 && cfg.selectedHalo <= 15) {
                renderHaloModel(matrices, consumers, cfg.selectedHalo, time);
            }
            if (cfg.selectedHat >= 1 && cfg.selectedHat <= 15) {
                renderHatModel(matrices, consumers, cfg.selectedHat, time);
            }
            if (cfg.chinaHatEnabled) {
                renderChinaHat(matrices, consumers, time);
            }
            matrices.pop();
        }
    }

    /**
     * Живой текстурированный ИИ-пет (ChatGPT, Claude, DeepSeek, Gemini) в ПРАВОМ НИЖНЕМ УГЛУ экрана (HUD).
     * Поддерживает перетаскивание мышкой при открытом чате!
     */
    public static void renderCornerAiPetHud(DrawContext ctx, MinecraftClient client) {
        int petId = VisualConfig.INSTANCE.selectedPet;
        if (petId < 1 || petId > 4 || client == null) return;

        int sw = ctx.getScaledWindowWidth();
        int sh = ctx.getScaledWindowHeight();
        int boxW = 54;
        int boxH = 54;

        int boxX = (VisualConfig.INSTANCE.cornerPetX >= 0) ? VisualConfig.INSTANCE.cornerPetX : (sw - boxW - 12);
        int boxY = (VisualConfig.INSTANCE.cornerPetY >= 0) ? VisualConfig.INSTANCE.cornerPetY : (sh - boxH - 12);

        SunRender2D.drawGlassPanel(ctx, boxX, boxY, boxW, boxH, 12, 0xCC0B0D14);

        float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
        float bob = MathHelper.sin(time * 3.5f) * 2.2f;

        MatrixStack ms = new MatrixStack();
        ms.push();
        ms.translate(boxX + boxW / 2.0f, boxY + 24.0f + bob, 160.0f);
        ms.scale(56.0f, -56.0f, 56.0f);
        ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(14.0f));

VertexConsumerProvider.Immediate imm = client.getBufferBuilders().getEntityVertexConsumers();
renderTexturedAiPetModel(ms, imm, petId, time);
imm.draw();
ms.pop();
String shortName = switch (petId) {
case 1 -> "ChatGPT";
case 2 -> "Claude";
case 3 -> "DeepSeek";
default -> "Gemini";
};
SunFont.drawScaledText(ctx, client, shortName, boxX + boxW / 2, boxY + boxH - 11, 0.68f, 0xFFFFD54F, true);
}
public static void renderCardPreview(MatrixStack matrices, VertexConsumerProvider consumers, int subTab, int styleIndex) {
if (subTab == 5) {
HandsAndWeaponsRenderer.renderWeaponCardPreview(matrices, consumers, false, styleIndex);
return;
}
if (subTab == 6) {
HandsAndWeaponsRenderer.renderWeaponCardPreview(matrices, consumers, true, styleIndex);
return;
}
float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
matrices.push();
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time * 45.0f));
switch (subTab) {
case 0 -> {
matrices.scale(0.85f, 0.85f, 0.85f);
renderWingsModel(matrices, consumers, styleIndex, time, false, 0.0f);
}
case 1 -> {
matrices.translate(0.0f, -0.55f, 0.0f);
matrices.scale(1.5f, 1.5f, 1.5f);
renderHaloModel(matrices, consumers, styleIndex, time);
}
case 2 -> {
matrices.translate(0.0f, -0.52f, 0.0f);
matrices.scale(1.5f, 1.5f, 1.5f);
renderHatModel(matrices, consumers, styleIndex, time);
}
case 3 -> {
matrices.scale(1.9f, 1.9f, 1.9f);
renderTexturedAiPetModel(matrices, consumers, styleIndex, time);
}
case 4 -> {
matrices.translate(0.0f, 0.45f, 0.0f);
matrices.scale(0.95f, 0.95f, 0.95f);
renderCapeModel(matrices, consumers, styleIndex, time, false, 0.1f);
}
}
matrices.pop();
}
// =========================================================================
// ТЕКСТУРИРОВАННЫЕ 3D ИИ-ПЕТЫ: 1=ChatGPT, 2=Claude, 3=DeepSeek, 4=Gemini
// =========================================================================
private static void renderTexturedAiPetModel(MatrixStack matrices, VertexConsumerProvider consumers, int style, float time) {
matrices.push();
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time * 48.0f));
VertexConsumer glowVc = consumers.getBuffer(RenderLayers.lightning());
if (style == 1) {
// 1. ChatGPT AI (изумрудный текстурированный узел + 6 вращающихся лепестков)
VertexConsumer bodyVc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(TEX_EMERALD));
drawTexturedBox(matrices, bodyVc, 0.0f, 0.0f, 0.0f, 0.085f, 0.085f, 0.085f, 0xFF10A37F);
for (int i = 0; i < 6; i++) {
float a = time * 2.6f + (i * MathHelper.TAU / 6.0f);
matrices.push();
matrices.translate(MathHelper.cos(a) * 0.145f, MathHelper.sin(a) * 0.145f, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Z.rotation(a));
drawShaderBox(matrices, glowVc, 0.0f, 0.0f, 0.0f, 0.055f, 0.022f, 0.04f, 0xFF69F0AE);
matrices.pop();
}
} else if (style == 2) {
// 2. Claude AI (текстурированный терракотовый маскот с глазками, ручками и 4 ножками)
VertexConsumer bodyVc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(TEX_TERRACOTTA));
VertexConsumer eyeVc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(TEX_NETHERITE));
drawTexturedBox(matrices, bodyVc, 0.0f, 0.02f, 0.0f, 0.125f, 0.095f, 0.085f, 0xFFFF9E7D);
drawTexturedBox(matrices, bodyVc, -0.15f, 0.02f, 0.0f, 0.025f, 0.04f, 0.05f, 0xFFFF9E7D);
drawTexturedBox(matrices, bodyVc, 0.15f, 0.02f, 0.0f, 0.025f, 0.04f, 0.05f, 0xFFFF9E7D);
drawTexturedBox(matrices, bodyVc, -0.08f, -0.10f, 0.03f, 0.02f, 0.03f, 0.02f, 0xFFE07A5F);
drawTexturedBox(matrices, bodyVc, 0.08f, -0.10f, 0.03f, 0.02f, 0.03f, 0.02f, 0xFFE07A5F);
drawTexturedBox(matrices, bodyVc, -0.08f, -0.10f, -0.03f, 0.02f, 0.03f, 0.02f, 0xFFE07A5F);
drawTexturedBox(matrices, bodyVc, 0.08f, -0.10f, -0.03f, 0.02f, 0.03f, 0.02f, 0xFFE07A5F);
drawTexturedBox(matrices, eyeVc, -0.05f, 0.03f, 0.088f, 0.016f, 0.025f, 0.006f, 0xFFFFFFFF);
drawTexturedBox(matrices, eyeVc, 0.05f, 0.03f, 0.088f, 0.016f, 0.025f, 0.006f, 0xFFFFFFFF);
} else if (style == 3) {
// 3. DeepSeek AI (текстурированный синий кит с плавниками, хвостом и белым глазом)
VertexConsumer whaleVc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(TEX_LAPIS));
VertexConsumer bellyVc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(TEX_WHITE_WOOL));
drawTexturedBox(matrices, whaleVc, 0.0f, 0.0f, 0.02f, 0.125f, 0.105f, 0.135f, 0xFF2979FF);
drawTexturedBox(matrices, bellyVc, 0.0f, -0.07f, 0.02f, 0.11f, 0.035f, 0.12f, 0xFFBBDEFB);
drawTexturedBox(matrices, whaleVc, -0.155f, -0.03f, 0.02f, 0.035f, 0.015f, 0.055f, 0xFF1565C0);
drawTexturedBox(matrices, whaleVc, 0.155f, -0.03f, 0.02f, 0.035f, 0.015f, 0.055f, 0xFF1565C0);
drawShaderBox(matrices, glowVc, 0.0f, 0.03f, -0.155f, 0.075f, 0.045f, 0.035f, 0xFF00E5FF);
drawTexturedBox(matrices, bellyVc, 0.08f, 0.02f, 0.158f, 0.022f, 0.022f, 0.006f, 0xFFFFFFFF);
} else {
// 4. Gemini AI (сияющая сине-фиолетовая звезда с аметистовым сердечником)
VertexConsumer coreVc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(TEX_AMETHYST));
matrices.push();
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(time * 28.0f));
drawShaderBox(matrices, glowVc, 0.0f, 0.0f, 0.0f, 0.038f, 0.19f, 0.038f, 0xFF4285F4);
drawShaderBox(matrices, glowVc, 0.0f, 0.0f, 0.0f, 0.19f, 0.038f, 0.038f, 0xFFD500F9);
drawTexturedBox(matrices, coreVc, 0.0f, 0.0f, 0.0f, 0.085f, 0.085f, 0.055f, 0xFFFFFFFF);
matrices.pop();
}
matrices.pop();
}
private static void renderChinaHat(MatrixStack matrices, VertexConsumerProvider consumers, float time) {
matrices.push();
matrices.translate(0.0f, 0.53f, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time * 30.0f));
VertexConsumer vc = consumers.getBuffer(RenderLayers.lightning());
Matrix4f mat = matrices.peek().getPositionMatrix();
int segs = 32;
float radius = 0.44f;
float height = 0.23f;
for (int i = 0; i < segs; i++) {
float a1 = (i / (float) segs) * MathHelper.TAU;
float a2 = ((i + 1) / (float) segs) * MathHelper.TAU;
int c1 = MathHelper.hsvToArgb((i / (float) segs + time * 0.15f) % 1.0f, 0.85f, 1.0f, 190);
int c2 = MathHelper.hsvToArgb(((i + 1) / (float) segs + time * 0.15f) % 1.0f, 0.85f, 1.0f, 190);
putQuad(vc, mat,
0.0f, height, 0.0f, 0xDDFFFFFF,
MathHelper.cos(a1) * radius, 0.0f, MathHelper.sin(a1) * radius, c1,
MathHelper.cos(a2) * radius, 0.0f, MathHelper.sin(a2) * radius, c2,
0.0f, height, 0.0f, 0xDDFFFFFF);
}
matrices.pop();
}
// =========================================================================
// ОБНОВЛЁННЫЕ МНОГОСУСТАВНЫЕ КРЫЛЬЯ С ШЕЙДЕРНЫМ СВЕЧЕНИЕМ
// =========================================================================
private static void renderWingsModel(MatrixStack matrices, VertexConsumerProvider consumers, int style, float time, boolean flying, float speed) {
int[] pal = STYLE_PALETTES[(style - 1) % 15];
float flapSpeed = flying ? 8.5f : (speed > 0.05f ? 4.8f : 2.3f);
float spread = flying ? 0.88f : (speed > 0.05f ? 0.56f : 0.36f);
float flap = MathHelper.sin(time * flapSpeed) * 0.28f;
int featherCount = (style % 3 == 0) ? 8 : 7;
boolean isBatOrDragon = (style == 2 || style == 3 || style == 8 || style == 11);
VertexConsumer boneVc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(isBatOrDragon ? TEX_NETHERITE : TEX_GOLD));
VertexConsumer glowVc = consumers.getBuffer(RenderLayers.lightning());
for (int side = -1; side <= 1; side += 2) {
matrices.push();
matrices.translate(side * 0.08f, -0.05f, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotation(side * (spread + flap)));
matrices.multiply(RotationAxis.POSITIVE_Z.rotation(side * (isBatOrDragon ? 0.25f : 0.12f)));
// Плечевая и локтевая кость крыла (текстурированный каркас)
drawTexturedBox(matrices, boneVc, side * 0.24f, 0.08f, 0.0f, 0.25f, 0.026f, 0.024f, pal[0]);
matrices.push();
matrices.translate(side * 0.48f, 0.14f, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Z.rotation(side * -0.22f));
drawTexturedBox(matrices, boneVc, side * 0.22f, 0.0f, 0.0f, 0.24f, 0.020f, 0.020f, pal[1]);
matrices.pop();
// Светящиеся шейдерные перья с плавным веерным раскрытием
for (int f = 0; f < featherCount; f++) {
float t = f / (float) (featherCount - 1);
int col = lerpColor(pal[0], pal[1], t);
float len = 0.88f - t * 0.42f;
float yOff = -0.04f - f * 0.095f;
matrices.push();
matrices.translate(side * (len * 0.52f), yOff, -f * 0.012f);
matrices.multiply(RotationAxis.POSITIVE_Z.rotation(side * (-0.16f + t * 0.48f)));
drawShaderBox(matrices, glowVc, 0.0f, 0.0f, 0.0f, len * 0.5f, 0.044f, 0.012f, col);
matrices.pop();
}
matrices.pop();
}
}
// =========================================================================
// ОБНОВЛЁННЫЕ ШЕЙДЕРНЫЕ НИМБЫ
// =========================================================================
private static void renderHaloModel(MatrixStack matrices, VertexConsumerProvider consumers, int style, float time) {
int[] pal = STYLE_PALETTES[(style - 1) % 15];
float hover = MathHelper.sin(time * 3.0f) * 0.018f;
matrices.push();
matrices.translate(0.0f, 0.62f + hover, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(7.0f));
VertexConsumer glowVc = consumers.getBuffer(RenderLayers.lightning());
int segs = (style == 9 || style == 12) ? 6 : 32;
float rIn = 0.22f;
float rOut = 0.27f;
for (int i = 0; i < segs; i++) {
if (style == 6 && (i % 7 == 0)) continue;
float a1 = (i / (float) segs) * MathHelper.TAU;
float a2 = ((i + 1) / (float) segs) * MathHelper.TAU;
int col = (i % 2 == 0) ? pal[0] : pal[1];
drawRingSegment(matrices, glowVc, a1, a2, rIn, rOut, 0.022f, col);
}
if (style == 2 || style == 13) {
matrices.push();
matrices.translate(0.0f, 0.07f, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(style == 13 ? 18.0f : 0.0f));
for (int i = 0; i < 24; i++) {
float a1 = (i / 24.0f) * MathHelper.TAU;
float a2 = ((i + 1) / 24.0f) * MathHelper.TAU;
drawRingSegment(matrices, glowVc, a1, a2, 0.14f, 0.18f, 0.016f, pal[1]);
}
matrices.pop();
} else if (style == 3 || style == 4 || style == 8 || style == 11 || style == 14) {
int spikes = (style == 4) ? 12 : 8;
for (int s = 0; s < spikes; s++) {
float ang = (s / (float) spikes) * MathHelper.TAU + time * 1.5f;
matrices.push();
matrices.multiply(RotationAxis.POSITIVE_Y.rotation(ang));
matrices.translate(0.0f, 0.02f, 0.29f);
drawShaderBox(matrices, glowVc, 0.0f, 0.02f, 0.03f, 0.018f, 0.048f, 0.04f, pal[1]);
matrices.pop();
}
} else if (style == 10 || style == 15) {
matrices.push();
matrices.translate(0.0f, 0.08f, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time * 110.0f));
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(45.0f));
drawShaderBox(matrices, glowVc, 0.0f, 0.0f, 0.0f, 0.058f, 0.058f, 0.058f, pal[1]);
matrices.pop();
}
matrices.pop();
}
// =========================================================================
// ОБНОВЛЁННЫЕ ТЕКСТУРИРОВАННЫЕ ШАПКИ И УШКИ СТРОГО НА МАКУШКЕ ГОЛОВЫ
// =========================================================================
private static void renderHatModel(MatrixStack matrices, VertexConsumerProvider consumers, int style, float time) {
int[] pal = STYLE_PALETTES[(style - 1) % 15];
matrices.push();
matrices.translate(0.0f, 0.50f, 0.0f);
VertexConsumer woolVc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(TEX_WHITE_WOOL));
VertexConsumer goldVc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(TEX_GOLD));
VertexConsumer glowVc = consumers.getBuffer(RenderLayers.lightning());
if (style <= 3) {
float earH = (style == 3) ? 0.24f : (style == 2 ? 0.16f : 0.13f);
for (int side = -1; side <= 1; side += 2) {
drawTexturedBox(matrices, woolVc, side * 0.16f, earH * 0.5f, 0.02f, 0.058f, earH * 0.5f, 0.025f, pal[0]);
drawShaderBox(matrices, glowVc, side * 0.16f, earH * 0.45f, 0.036f, 0.032f, earH * 0.35f, 0.015f, pal[1]);
}
} else if (style == 4 || style == 5) {
for (int side = -1; side <= 1; side += 2) {
matrices.push();
matrices.translate(side * 0.17f, 0.01f, 0.06f);
matrices.multiply(RotationAxis.POSITIVE_Z.rotation(side * -0.42f));
drawTexturedBox(matrices, woolVc, 0.0f, 0.09f, 0.0f, 0.034f, 0.10f, 0.034f, pal[0]);
matrices.translate(side * -0.03f, 0.17f, 0.02f);
matrices.multiply(RotationAxis.POSITIVE_Z.rotation(side * 0.52f));
drawShaderBox(matrices, glowVc, 0.0f, 0.07f, 0.0f, 0.024f, 0.08f, 0.024f, pal[1]);
matrices.pop();
}
} else if (style == 6) {
drawTexturedBox(matrices, woolVc, 0.0f, 0.03f, 0.0f, 0.258f, 0.035f, 0.258f, pal[0]);
drawTexturedBox(matrices, goldVc, 0.0f, 0.08f, 0.0f, 0.015f, 0.035f, 0.015f, 0xFFFFFFFF);
matrices.push();
matrices.translate(0.0f, 0.115f, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time * 720.0f));
drawShaderBox(matrices, glowVc, 0.0f, 0.0f, 0.0f, 0.22f, 0.008f, 0.025f, pal[1]);
matrices.pop();
} else if (style == 10) {
VertexConsumer darkVc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(TEX_NETHERITE));
drawTexturedBox(matrices, darkVc, 0.0f, 0.022f, 0.0f, 0.268f, 0.022f, 0.042f, 0xFFFFFFFF);
for (int side = -1; side <= 1; side += 2) {
drawTexturedBox(matrices, darkVc, side * 0.268f, -0.12f, 0.0f, 0.016f, 0.12f, 0.025f, 0xFFFFFFFF);
drawTexturedBox(matrices, darkVc, side * 0.275f, -0.25f, 0.0f, 0.038f, 0.10f, 0.095f, 0xFFFFFFFF);
drawShaderBox(matrices, glowVc, side * 0.305f, -0.25f, 0.0f, 0.014f, 0.065f, 0.065f, pal[0]);
}
} else {
drawTexturedBox(matrices, style == 7 ? goldVc : woolVc, 0.0f, 0.028f, 0.0f, 0.262f, 0.030f, 0.262f, pal[0]);
float topH = (style == 8 || style == 9 || style == 12) ? 0.15f : 0.065f;
float topW = (style == 9) ? 0.14f : 0.21f;
drawShaderBox(matrices, glowVc, 0.0f, 0.055f + topH * 0.5f, 0.0f, topW, topH * 0.5f, topW, pal[1]);
}
matrices.pop();
}
private static void renderCapeModel(MatrixStack matrices, VertexConsumerProvider consumers, int style, float time, boolean flying, float speed) {
int[] pal = STYLE_PALETTES[(style - 1) % 15];
int segments = 8;
Vector3f[] nodes = new Vector3f[segments + 1];
float segLen = 0.135f;
float baseAngle = flying ? 1.15f : MathHelper.clamp(0.12f + speed * 1.6f, 0.12f, 0.85f);
nodes[0] = new Vector3f(0.0f, 0.05f, 0.0f);
for (int i = 1; i <= segments; i++) {
float factor = i / (float) segments;
float wave = MathHelper.sin(time * 5.0f - i * 0.8f) * 0.045f * factor;
float ang = baseAngle * (0.65f + factor * 0.5f) + wave;
nodes[i] = new Vector3f(
0.0f,
nodes[i - 1].y - MathHelper.cos(ang) * segLen,
nodes[i - 1].z - MathHelper.sin(ang) * segLen
);
}
VertexConsumer vc = consumers.getBuffer(RenderLayers.lightning());
Matrix4f mat = matrices.peek().getPositionMatrix();
float halfW = 0.28f;
float thick = 0.020f;
for (int i = 0; i < segments; i++) {
float t1 = i / (float) segments;
float t2 = (i + 1) / (float) segments;
int col1 = lerpColor(pal[0], pal[1], t1);
int col2 = lerpColor(pal[0], pal[1], t2);
Vector3f p1 = nodes[i];
Vector3f p2 = nodes[i + 1];
putQuad(vc, mat, -halfW, p1.y, p1.z - thick, col1, halfW, p1.y, p1.z - thick, col1, halfW, p2.y, p2.z - thick, col2, -halfW, p2.y, p2.z - thick, col2);
putQuad(vc, mat, halfW, p1.y, p1.z, col1, -halfW, p1.y, p1.z, col1, -halfW, p2.y, p2.z, col2, halfW, p2.y, p2.z, col2);
}
}
private static boolean hasHelmetEquipped(ItemStack stack) {
if (stack == null || stack.isEmpty()) return false;
EquippableComponent eq = stack.get(DataComponentTypes.EQUIPPABLE);
return eq != null && eq.slot() == EquipmentSlot.HEAD && eq.assetId().isPresent();
}
private static void drawRingSegment(MatrixStack matrices, VertexConsumer vc, float a1, float a2, float rIn, float rOut, float h, int color) {
Matrix4f mat = matrices.peek().getPositionMatrix();
float c1 = MathHelper.cos(a1), s1 = MathHelper.sin(a1);
float c2 = MathHelper.cos(a2), s2 = MathHelper.sin(a2);
putQuad(vc, mat, c1 * rIn, h, s1 * rIn, color, c1 * rOut, h, s1 * rOut, color, c2 * rOut, h, s2 * rOut, color, c2 * rIn, h, s2 * rIn, color);
putQuad(vc, mat, c1 * rOut, h, s1 * rOut, color, c1 * rOut, 0, s1 * rOut, color, c2 * rOut, 0, s2 * rOut, color, c2 * rOut, h, s2 * rOut, color);
}
private static void drawTexturedBox(MatrixStack matrices, VertexConsumer vc, float cx, float cy, float cz, float hx, float hy, float hz, int argb) {
Matrix4f mat = matrices.peek().getPositionMatrix();
float x0 = cx - hx, x1 = cx + hx, y0 = cy - hy, y1 = cy + hy, z0 = cz - hz, z1 = cz + hz;
int a = (argb >>> 24) & 0xFF, r = (argb >>> 16) & 0xFF, g = (argb >>> 8) & 0xFF, b = argb & 0xFF;
quadTex(vc, mat, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, r, g, b, a, 0, 1, 0);
quadTex(vc, mat, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r, g, b, a, 0, -1, 0);
quadTex(vc, mat, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b, a, 0, 0, 1);
quadTex(vc, mat, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r, g, b, a, 0, 0, -1);
quadTex(vc, mat, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, b, a, -1, 0, 0);
quadTex(vc, mat, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r, g, b, a, 1, 0, 0);
}
private static void drawShaderBox(MatrixStack matrices, VertexConsumer vc, float cx, float cy, float cz, float hx, float hy, float hz, int color) {
Matrix4f mat = matrices.peek().getPositionMatrix();
float x0 = cx - hx, x1 = cx + hx, y0 = cy - hy, y1 = cy + hy, z0 = cz - hz, z1 = cz + hz;
putQuad(vc, mat, x0, y1, z0, color, x0, y1, z1, color, x1, y1, z1, color, x1, y1, z0, color);
putQuad(vc, mat, x0, y0, z0, color, x1, y0, z0, color, x1, y0, z1, color, x0, y0, z1, color);
putQuad(vc, mat, x0, y0, z1, color, x1, y0, z1, color, x1, y1, z1, color, x0, y1, z1, color);
putQuad(vc, mat, x1, y0, z0, color, x0, y0, z0, color, x0, y1, z0, color, x1, y1, z0, color);
putQuad(vc, mat, x0, y0, z0, color, x0, y0, z1, color, x0, y1, z1, color, x0, y1, z0, color);
putQuad(vc, mat, x1, y0, z1, color, x1, y0, z0, color, x1, y1, z0, color, x1, y1, z1, color);
}
private static void quadTex(VertexConsumer vc, Matrix4f mat,
float x1, float y1, float z1, float x2, float y2, float z2,
float x3, float y3, float z3, float x4, float y4, float z4,
int r, int g, int b, int a, float nx, float ny, float nz) {
vc.vertex(mat, x1, y1, z1).color(r, g, b, a).texture(0.0f, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nx, ny, nz);
vc.vertex(mat, x2, y2, z2).color(r, g, b, a).texture(0.0f, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nx, ny, nz);
vc.vertex(mat, x3, y3, z3).color(r, g, b, a).texture(1.0f, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nx, ny, nz);
vc.vertex(mat, x4, y4, z4).color(r, g, b, a).texture(1.0f, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nx, ny, nz);
}
private static void putQuad(VertexConsumer vc, Matrix4f mat,
float x1, float y1, float z1, int c1,
float x2, float y2, float z2, int c2,
float x3, float y3, float z3, int c3,
float x4, float y4, float z4, int c4) {
putV(vc, mat, x1, y1, z1, c1);
putV(vc, mat, x2, y2, z2, c2);
putV(vc, mat, x3, y3, z3, c3);
putV(vc, mat, x4, y4, z4, c4);
}
private static void putV(VertexConsumer vc, Matrix4f mat, float x, float y, float z, int argb) {
vc.vertex(mat, x, y, z).color((argb >>> 16) & 0xFF, (argb >>> 8) & 0xFF, argb & 0xFF, (argb >>> 24) & 0xFF);
}
private static int lerpColor(int c1, int c2, float t) {
int a = (int) MathHelper.lerp(t, (c1 >>> 24) & 0xFF, (c2 >>> 24) & 0xFF);
int r = (int) MathHelper.lerp(t, (c1 >>> 16) & 0xFF, (c2 >>> 16) & 0xFF);
int g = (int) MathHelper.lerp(t, (c1 >>> 8) & 0xFF, (c2 >>> 8) & 0xFF);
int b = (int) MathHelper.lerp(t, c1 & 0xFF, c2 & 0xFF);
return (a << 24) | (r << 16) | (g << 8) | b;
}
}
