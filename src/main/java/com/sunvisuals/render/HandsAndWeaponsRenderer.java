package com.sunvisuals.render;

import com.sunvisuals.core.VisualConfig;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

public class HandsAndWeaponsRenderer {

    public static final String[] SWORD_NAMES = {
            "1. Императорский", "2. Плазменный", "3. Кровавый", "4. Теневой", "5. Ангельский",
            "6. Изумрудный", "7. Неоновый", "8. Солнечный", "9. Пустотный", "10. Огненный",
            "11. Ледяной", "12. Золотой", "13. Рубиновый", "14. Сапфировый", "15. Аметистовый",
            "16. Кибер-катана", "17. Клинок Дракона", "18. Коса Смерти", "19. Звёздный", "20. Радужный",
            "21. Ледяной Экскалибур", "22. Карамельный Клинок"
    };

    public static final String[] MACE_NAMES = {
            "1. Молот Тора", "2. Солнечная Булава", "3. Пустотный Молот", "4. Огненная Булава", "5. Кибер-Молот"
    };

    private static final int[][] SWORD_PALETTES = {
            {0xFFFFD700, 0xFFFF6F00}, {0xFF00E5FF, 0xFF2979FF}, {0xFFD50000, 0xFFFF1744}, {0xFF1A1A2E, 0xFF6200EA},
            {0xFFFFFFFF, 0xFFE0F7FA}, {0xFF00E676, 0xFF1B5E20}, {0xFFD500F9, 0xFF00E5FF}, {0xFFFF9100, 0xFFFFEA00},
            {0xFF311B92, 0xFFAA00FF}, {0xFFFF3D00, 0xFFFFAB00}, {0xFF80DEEA, 0xFF00B0FF}, {0xFFFFC107, 0xFFFFECB3},
            {0xFFC62828, 0xFFFF5252}, {0xFF1565C0, 0xFF448AFF}, {0xFF6A1B9A, 0xFFE040FB}, {0xFF00BFA5, 0xFF64FFDA},
            {0xFF4A148C, 0xFFFF0055}, {0xFF212121, 0xFFB71C1C}, {0xFF1A237E, 0xFFFFD54F}, {0xFFFF4081, 0xFF00E5FF},
            {0xFFE0F7FA, 0xFF00B0FF}, {0xFFFF1744, 0xFFFFFFFF}
    };

    private static final int[][] MACE_PALETTES = {
            {0xFF00E5FF, 0xFFECEFF1}, {0xFFFF9100, 0xFFFFEA00}, {0xFF651FFF, 0xFFD500F9},
            {0xFFFF3D00, 0xFFFFC400}, {0xFF00E676, 0xFF00B0FF}
    };

    private static final Identifier TEX_GOLD = Identifier.of("minecraft", "textures/block/gold_block.png");
    private static final Identifier TEX_NETHERITE = Identifier.of("minecraft", "textures/block/netherite_block.png");

    private static float lastYaw = 0.0f;
    private static float lastPitch = 0.0f;
    private static float swayYaw = 0.0f;
    private static float swayPitch = 0.0f;
    private static boolean swayInitialized = false;

    private static void updateCameraSway(AbstractClientPlayerEntity player) {
        if (player == null) return;
        float yaw = player.getYaw();
        float pitch = player.getPitch();
        if (!swayInitialized) {
            swayInitialized = true;
            lastYaw = yaw;
            lastPitch = pitch;
            return;
        }
        float dYaw = MathHelper.wrapDegrees(yaw - lastYaw);
        float dPitch = pitch - lastPitch;
        lastYaw = yaw;
        lastPitch = pitch;

        swayYaw = MathHelper.clamp(swayYaw * 0.84f - dYaw * 0.28f, -14.0f, 14.0f);
        swayPitch = MathHelper.clamp(swayPitch * 0.84f - dPitch * 0.25f, -12.0f, 12.0f);
    }

    public static boolean handleFirstPersonItem(
            HeldItemRenderer renderer,
            AbstractClientPlayerEntity player,
            float tickDelta,
            float pitch,
            Hand hand,
            float swingProgress,
            ItemStack item,
            float equipProgress,
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            int light
    ) {
        VisualConfig cfg = VisualConfig.INSTANCE;
        boolean isMainHand = (hand == Hand.MAIN_HAND);
        Arm arm = isMainHand ? player.getMainArm() : player.getMainArm().getOpposite();
        int side = (arm == Arm.RIGHT) ? 1 : -1;

        if (isMainHand) {
            updateCameraSway(player);
        }

        if (item.isEmpty()) {
            if (!cfg.punchyHandsEnabled || !isMainHand) return false;
            renderPunchy3DArm(player, swingProgress, equipProgress, arm, matrices, vertexConsumers, light, cfg);
            return true;
        }

        boolean isSword = item.isIn(ItemTags.SWORDS);
        boolean isMace = item.isOf(Items.MACE);
        boolean customWeapon = (isSword && cfg.customSwordStyle != 0) || (isMace && cfg.customMaceStyle != 0);

        if (!customWeapon && !cfg.punchyHandsEnabled) {
            return false;
        }

        matrices.push();

        matrices.translate(
                side * (0.56f + cfg.viewModelOffsetX),
                -0.52f + equipProgress * -0.45f + cfg.viewModelOffsetY,
                -0.72f + cfg.viewModelOffsetZ
        );

        if (cfg.handCameraSway) {
            float velY = MathHelper.clamp((float) player.getVelocity().y * 0.08f, -0.06f, 0.06f);
            matrices.translate(swayYaw * 0.004f, swayPitch * 0.004f - velY, 0.0f);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(swayYaw * 0.9f));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(swayPitch * 0.8f));
        }

        if (cfg.punchyHandsEnabled) {
            applyPunchySwingTransform(matrices, swingProgress, side, cfg);
        } else {
            float f = MathHelper.sin(swingProgress * swingProgress * MathHelper.PI);
            float g = MathHelper.sin(MathHelper.sqrt(swingProgress) * MathHelper.PI);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * (45.0f - f * 20.0f)));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * g * -20.0f));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(g * -80.0f));
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * -45.0f));
        }

        if (customWeapon) {
            matrices.translate(0.0f, 0.14f, 0.0f);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-12.0f));
            matrices.scale(0.85f, 0.85f, 0.85f);

            if (isSword) {
                render3DSwordModel(matrices, vertexConsumers, cfg.customSwordStyle);
            } else {
                render3DMaceModel(matrices, vertexConsumers, cfg.customMaceStyle);
            }
        } else {
            renderer.renderItem(
                    player,
                    item,
                    isMainHand ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND,
                    matrices,
                    vertexConsumers,
                    light
            );
        }

        matrices.pop();
        return true;
    }

    private static void renderPunchy3DArm(
            AbstractClientPlayerEntity player,
            float swingProgress,
            float equipProgress,
            Arm arm,
            MatrixStack matrices,
            VertexConsumerProvider consumers,
            int light,
            VisualConfig cfg
    ) {
        int side = (arm == Arm.RIGHT) ? 1 : -1;
        matrices.push();

        matrices.translate(
                side * (0.60f + cfg.viewModelOffsetX),
                -0.58f + equipProgress * -0.45f + cfg.viewModelOffsetY,
                -0.76f + cfg.viewModelOffsetZ
        );

        if (cfg.handCameraSway) {
            float velY = MathHelper.clamp((float) player.getVelocity().y * 0.08f, -0.06f, 0.06f);
            matrices.translate(swayYaw * 0.0045f, swayPitch * 0.0045f - velY, 0.0f);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(swayYaw));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(swayPitch));
        }

        applyPunchySwingTransform(matrices, swingProgress, side, cfg);

        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-62.0f));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * 16.0f));

        Identifier skinTex = player.getSkin().body().texturePath();
        VertexConsumer skinVc = consumers.getBuffer(RenderLayers.entityTranslucent(skinTex));
        Matrix4f mat = matrices.peek().getPositionMatrix();

        float w = 0.115f;
        float len = 0.62f;

        drawSkinBox(skinVc, mat, -w, 0.0f, -w, w, len, w, 0.6875f, 0.3125f, 0.75f, 0.50f, light);

        if (!cfg.punchyHideSleeve) {
            float sw = w + 0.014f;
            drawSkinBox(skinVc, mat, -sw, 0.0f, -sw, sw, len * 0.62f, sw, 0.6875f, 0.5625f, 0.75f, 0.75f, light);
        }

        matrices.pop();
    }

    private static void applyPunchySwingTransform(MatrixStack matrices, float swing, int side, VisualConfig cfg) {
        float stiff = cfg.punchySpringStiffness;
        float impact = MathHelper.sin(MathHelper.sqrt(swing) * MathHelper.PI);
        float recoil = MathHelper.sin(swing * MathHelper.TAU) * 0.18f * stiff;

        switch (cfg.swingAnimationMode) {
            case 2 -> {
                matrices.translate(-side * impact * 0.28f, -impact * 0.14f, -impact * 0.24f);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * (42.0f + impact * 35.0f)));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * (-28.0f - impact * 42.0f)));
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-58.0f - impact * 35.0f + recoil * 40.0f));
            }
            case 3 -> {
                float spin = swing * 360.0f;
                matrices.translate(0.0f, impact * 0.08f, -impact * 0.32f);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * 38.0f));
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-65.0f - spin));
}
case 4 -> {
matrices.translate(0.0f, impact * 0.16f - swing * 0.22f, -impact * 0.35f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * 32.0f));
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-35.0f - impact * 78.0f));
}
default -> {
matrices.translate(-side * impact * 0.22f, impact * 0.08f + recoil * 0.15f, -impact * 0.44f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * (40.0f - impact * 22.0f)));
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * (-14.0f - impact * 26.0f)));
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-52.0f - impact * 48.0f + recoil * 55.0f));
}
}
}
public static void renderWeaponCardPreview(MatrixStack matrices, VertexConsumerProvider consumers, boolean isMace, int style) {
float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
matrices.push();
matrices.translate(0.0f, -0.45f, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time * 55.0f));
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-25.0f));
matrices.scale(1.1f, 1.1f, 1.1f);
if (isMace) {
render3DMaceModel(matrices, consumers, style);
} else {
render3DSwordModel(matrices, consumers, style);
}
matrices.pop();
}
public static void render3DSwordModel(MatrixStack matrices, VertexConsumerProvider consumers, int style) {
int[] pal = SWORD_PALETTES[(style - 1) % 22];
float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
VertexConsumer hiltVc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(TEX_NETHERITE));
VertexConsumer goldVc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(TEX_GOLD));
VertexConsumer glowVc = consumers.getBuffer(RenderLayers.lightning());
drawTexBox(matrices, goldVc, 0.0f, -0.02f, 0.0f, 0.032f, 0.032f, 0.032f, pal[0]);
drawTexBox(matrices, hiltVc, 0.0f, 0.08f, 0.0f, 0.020f, 0.085f, 0.020f, 0xFFFFFFFF);
drawTexBox(matrices, goldVc, 0.0f, 0.18f, 0.0f, 0.165f, 0.022f, 0.032f, pal[0]);
for (int side = -1; side <= 1; side += 2) {
matrices.push();
matrices.translate(side * 0.16f, 0.19f, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 28.0f));
drawGlowBox(matrices, glowVc, 0.0f, 0.025f, 0.0f, 0.042f, 0.018f, 0.025f, pal[1]);
matrices.pop();
}
float bladeLen = 0.84f;
int bladeSegments = 6;
for (int i = 0; i != bladeSegments; i++) {
float t = i / (float) bladeSegments;
int segCol = lerpColor(pal[0], pal[1], t);
float y0 = 0.20f + t * bladeLen;
float segH = (bladeLen / bladeSegments) * 0.52f;
float w = 0.052f * (1.0f - t * 0.24f);
drawTexBox(matrices, goldVc, 0.0f, y0 + segH, 0.0f, w * 0.55f, segH, 0.015f, 0xFFFFFFFF);
drawGlowBox(matrices, glowVc, 0.0f, y0 + segH, 0.0f, w, segH, 0.008f, segCol);
if (style == 21) {
float orbit = time * 4.5f + i * 1.1f;
drawGlowBox(matrices, glowVc, MathHelper.cos(orbit) * 0.09f, y0 + segH, MathHelper.sin(orbit) * 0.09f, 0.015f, 0.015f, 0.015f, 0xFFE0F7FA);
} else if (style == 22) {
int candyCol = (i % 2 == 0) ? 0xFFFF1744 : 0xFFFFFFFF;
drawGlowBox(matrices, glowVc, 0.0f, y0 + segH, 0.0f, w * 1.08f, segH * 0.85f, 0.011f, candyCol);
}
}
drawGlowBox(matrices, glowVc, 0.0f, 0.20f + bladeLen + 0.045f, 0.0f, 0.026f, 0.048f, 0.008f, pal[1]);
if (style == 18) {
matrices.push();
matrices.translate(0.18f, 0.96f, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-24.0f));
drawGlowBox(matrices, glowVc, 0.14f, 0.0f, 0.0f, 0.24f, 0.038f, 0.010f, pal[1]);
matrices.pop();
}
}
public static void render3DMaceModel(MatrixStack matrices, VertexConsumerProvider consumers, int style) {
int[] pal = MACE_PALETTES[(style - 1) % 5];
float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
VertexConsumer shaftVc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(TEX_NETHERITE));
VertexConsumer goldVc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(TEX_GOLD));
VertexConsumer glowVc = consumers.getBuffer(RenderLayers.lightning());
drawTexBox(matrices, shaftVc, 0.0f, 0.36f, 0.0f, 0.025f, 0.38f, 0.025f, 0xFFFFFFFF);
drawTexBox(matrices, goldVc, 0.0f, -0.02f, 0.0f, 0.036f, 0.032f, 0.036f, pal[0]);
float headY = 0.78f;
drawTexBox(matrices, shaftVc, 0.0f, headY, 0.0f, 0.145f, 0.135f, 0.145f, 0xFFFFFFFF);
drawGlowBox(matrices, glowVc, 0.0f, headY, 0.0f, 0.165f, 0.032f, 0.165f, pal[0]);
for (int i = 0; i != 4; i++) {
float ang = i * MathHelper.HALF_PI + time * 1.2f;
matrices.push();
matrices.translate(0.0f, headY, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotation(ang));
drawGlowBox(matrices, glowVc, 0.18f, 0.0f, 0.0f, 0.048f, 0.028f, 0.028f, pal[1]);
matrices.pop();
}
}
private static void drawSkinBox(VertexConsumer vc, Matrix4f mat, float x0, float y0, float z0, float x1, float y1, float z1, float u0, float v0, float u1, float v1, int light) {
skinQuad(vc, mat, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, u0, v0, u1, v1, light, 0, 1, 0);
skinQuad(vc, mat, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, u0, v0, u1, v1, light, 0, -1, 0);
skinQuad(vc, mat, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, u0, v0, u1, v1, light, 0, 0, 1);
skinQuad(vc, mat, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, u0, v0, u1, v1, light, 0, 0, -1);
skinQuad(vc, mat, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, u0, v0, u1, v1, light, -1, 0, 0);
skinQuad(vc, mat, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, u0, v0, u1, v1, light, 1, 0, 0);
}
private static void skinQuad(VertexConsumer vc, Matrix4f mat,
float x1, float y1, float z1, float x2, float y2, float z2,
float x3, float y3, float z3, float x4, float y4, float z4,
float u0, float v0, float u1, float v1, int light, float nx, float ny, float nz) {
vc.vertex(mat, x1, y1, z1).color(255, 255, 255, 255).texture(u0, v0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(nx, ny, nz);
vc.vertex(mat, x2, y2, z2).color(255, 255, 255, 255).texture(u0, v1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(nx, ny, nz);
vc.vertex(mat, x3, y3, z3).color(255, 255, 255, 255).texture(u1, v1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(nx, ny, nz);
vc.vertex(mat, x4, y4, z4).color(255, 255, 255, 255).texture(u1, v0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(nx, ny, nz);
}
private static void drawTexBox(MatrixStack matrices, VertexConsumer vc, float cx, float cy, float cz, float hx, float hy, float hz, int argb) {
Matrix4f mat = matrices.peek().getPositionMatrix();
float x0 = cx - hx, x1 = cx + hx, y0 = cy - hy, y1 = cy + hy, z0 = cz - hz, z1 = cz + hz;
int a = (argb >>> 24) & 0xFF, r = (argb >>> 16) & 0xFF, g = (argb >>> 8) & 0xFF, b = argb & 0xFF;
texQuad(vc, mat, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, r, g, b, a, 0, 1, 0);
texQuad(vc, mat, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r, g, b, a, 0, -1, 0);
texQuad(vc, mat, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b, a, 0, 0, 1);
texQuad(vc, mat, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r, g, b, a, 0, 0, -1);
texQuad(vc, mat, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, b, a, -1, 0, 0);
texQuad(vc, mat, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r, g, b, a, 1, 0, 0);
}
private static void texQuad(VertexConsumer vc, Matrix4f mat,
float x1, float y1, float z1, float x2, float y2, float z2,
float x3, float y3, float z3, float x4, float y4, float z4,
int r, int g, int b, int a, float nx, float ny, float nz) {
vc.vertex(mat, x1, y1, z1).color(r, g, b, a).texture(0.0f, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nx, ny, nz);
vc.vertex(mat, x2, y2, z2).color(r, g, b, a).texture(0.0f, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nx, ny, nz);
vc.vertex(mat, x3, y3, z3).color(r, g, b, a).texture(1.0f, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nx, ny, nz);
vc.vertex(mat, x4, y4, z4).color(r, g, b, a).texture(1.0f, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nx, ny, nz);
}
private static void drawGlowBox(MatrixStack matrices, VertexConsumer vc, float cx, float cy, float cz, float hx, float hy, float hz, int col) {
Matrix4f mat = matrices.peek().getPositionMatrix();
float x0 = cx - hx, x1 = cx + hx, y0 = cy - hy, y1 = cy + hy, z0 = cz - hz, z1 = cz + hz;
int a = (col >>> 24) & 0xFF, r = (col >>> 16) & 0xFF, g = (col >>> 8) & 0xFF, b = col & 0xFF;
glowQuad(vc, mat, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, r, g, b, a);
glowQuad(vc, mat, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r, g, b, a);
glowQuad(vc, mat, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b, a);
glowQuad(vc, mat, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r, g, b, a);
glowQuad(vc, mat, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, b, a);
glowQuad(vc, mat, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r, g, b, a);
}
private static void glowQuad(VertexConsumer vc, Matrix4f mat,
float x1, float y1, float z1, float x2, float y2, float z2,
float x3, float y3, float z3, float x4, float y4, float z4,
int r, int g, int b, int a) {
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
}
