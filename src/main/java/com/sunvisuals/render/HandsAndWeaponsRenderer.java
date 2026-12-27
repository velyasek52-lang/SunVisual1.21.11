package com.sunvisuals.render;

import com.sunvisuals.core.VisualConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Arm;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public class HandsAndWeaponsRenderer {

    // Ванильные текстуры материалов с высокой детализацией для объёмного 3D-оружия
    private static final Identifier TEX_NETHERITE = Identifier.of("minecraft", "textures/block/netherite_block.png");
    private static final Identifier TEX_GOLD = Identifier.of("minecraft", "textures/block/gold_block.png");
    private static final Identifier TEX_IRON = Identifier.of("minecraft", "textures/block/iron_block.png");
    private static final Identifier TEX_DIAMOND = Identifier.of("minecraft", "textures/block/diamond_block.png");
    private static final Identifier TEX_AMETHYST = Identifier.of("minecraft", "textures/block/amethyst_block.png");
    private static final Identifier TEX_SEA_LANTERN = Identifier.of("minecraft", "textures/block/sea_lantern.png");
    private static final Identifier TEX_OBSIDIAN = Identifier.of("minecraft", "textures/block/obsidian.png");
    private static final Identifier TEX_MAGMA = Identifier.of("minecraft", "textures/block/magma.png");

    // Пружинный осциллятор Punchy!
    private static float prevYaw = 0.0f;
    private static float prevPitch = 0.0f;
    private static float springYaw = 0.0f, velYaw = 0.0f;
    private static float springPitch = 0.0f, velPitch = 0.0f;
    private static float springRoll = 0.0f, velRoll = 0.0f;
    private static float springY = 0.0f, velY = 0.0f;
    private static long lastFrameNs = System.nanoTime();

    public static void applyPunchyHandTransform(MatrixStack matrices, Arm arm, float swingProgress) {
        VisualConfig cfg = VisualConfig.INSTANCE;
        if (!cfg.punchyHandsEnabled) return;

        MinecraftClient client = MinecraftClient.getInstance();
        long now = System.nanoTime();
        float dt = MathHelper.clamp((now - lastFrameNs) / 1_000_000_000.0f, 0.001f, 0.05f);
        lastFrameNs = now;

        float stiffness = 140.0f * MathHelper.clamp(cfg.punchySpringStiffness, 0.4f, 2.0f);
        float damping = 14.0f;

        if (client != null && client.player != null) {
            float curYaw = client.player.getYaw();
            float curPitch = client.player.getPitch();
            float dYaw = MathHelper.wrapDegrees(curYaw - prevYaw);
            float dPitch = curPitch - prevPitch;
            prevYaw = curYaw;
            prevPitch = curPitch;

            Vec3d vel = client.player.getVelocity();
            float yawRad = (float) Math.toRadians(curYaw);
            double strafeSpeed = vel.x * Math.cos(yawRad) + vel.z * Math.sin(yawRad);

            velYaw += MathHelper.clamp(dYaw * 24.0f, -260.0f, 260.0f) * dt;
            velPitch += MathHelper.clamp(dPitch * 24.0f, -240.0f, 240.0f) * dt;
            velRoll += (float) MathHelper.clamp(strafeSpeed * 45.0, -90.0, 90.0) * dt;
            velY += (float) MathHelper.clamp(-vel.y * 1.8, -4.0, 4.0) * dt;
        }

        velYaw += (-stiffness * springYaw - damping * velYaw) * dt;
        springYaw = MathHelper.clamp(springYaw + velYaw * dt, -18.0f, 18.0f);

        velPitch += (-stiffness * springPitch - damping * velPitch) * dt;
        springPitch = MathHelper.clamp(springPitch + velPitch * dt, -16.0f, 16.0f);

        velRoll += (-stiffness * springRoll - damping * velRoll) * dt;
        springRoll = MathHelper.clamp(springRoll + velRoll * dt, -15.0f, 15.0f);

        velY += (-stiffness * springY - damping * velY) * dt;
        springY = MathHelper.clamp(springY + velY * dt, -0.14f, 0.14f);

        int side = (arm == Arm.RIGHT) ? 1 : -1;
        matrices.translate(side * cfg.handOffsetX, cfg.handOffsetY + springY, cfg.handOffsetZ);
        matrices.scale(cfg.handScale, cfg.handScale, cfg.handScale);

        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-springYaw));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-springPitch));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * springRoll));

        if (swingProgress > 0.0f) {
            float ease = 1.0f - (float) Math.pow(1.0f - swingProgress, 2.6);
            float punchArc = MathHelper.sin(ease * MathHelper.PI);
            float snap = MathHelper.sin(MathHelper.sqrt(swingProgress) * MathHelper.PI);

            matrices.translate(side * -0.16f * snap, 0.09f * punchArc, -0.24f * snap);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * -44.0f * snap));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-64.0f * snap));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 26.0f * punchArc));
        }
    }

    public static boolean shouldRenderCustomWeapon(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        VisualConfig cfg = VisualConfig.INSTANCE;
        if (stack.isIn(ItemTags.SWORDS) && cfg.customSwordStyle > 0) return true;
        return stack.isOf(Items.MACE) && cfg.customMaceStyle > 0;
    }

    /**
     * Рендер текстурированных 3D-Мечей и 3D-Булав в 1-м лице с плавной анимацией дыхания, ходьбы и удара!
     */
    public static void renderCustomWeapon(MatrixStack matrices, VertexConsumerProvider consumers, ItemStack stack, Arm arm, float swingProgress) {
        VisualConfig cfg = VisualConfig.INSTANCE;
        MinecraftClient client = MinecraftClient.getInstance();
        int side = (arm == Arm.RIGHT) ? 1 : -1;
        float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;

        matrices.push();

        // 1. Базовая точка хвата рукояти в руке
        float idleBobY = MathHelper.sin(time * 2.6f) * 0.012f;
        float idleTiltZ = MathHelper.cos(time * 2.0f) * 2.0f;
        float walkSway = 0.0f;
        if (client != null && client.player != null) {
            float speed = (float) client.player.getVelocity().horizontalLength();
            walkSway = MathHelper.sin(time * 9.0f) * MathHelper.clamp(speed * 18.0f, 0.0f, 4.5f);
        }

        matrices.translate(side * 0.48f, -0.44f + idleBobY, -0.72f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * (-14.0f + walkSway)));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-22.0f));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * (idleTiltZ + walkSway * 0.7f)));

        boolean isMace = stack.isOf(Items.MACE);

        // 2. Плавная боевая анимация при ударе (отдельная для Меча/Катаны и для Булавы!)
        if (swingProgress > 0.0f) {
            float easeOut = 1.0f - (float) Math.pow(1.0f - swingProgress, 2.4);
            float arc = MathHelper.sin(easeOut * MathHelper.PI);
            float snap = MathHelper.sin(MathHelper.sqrt(swingProgress) * MathHelper.PI);

            if (isMace) {
                // Тяжёлый сокрушительный замах Булавой сверху вниз с отдачей
                float windup = (swingProgress < 0.28f) ? (swingProgress / 0.28f) : (1.0f - (swingProgress - 0.28f) / 0.72f);
                matrices.translate(side * -0.10f * snap, 0.16f * windup - 0.14f * snap, -0.25f * snap);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(32.0f * windup - 95.0f * snap));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * -22.0f * snap));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 15.0f * arc));
            } else {
                // Быстрый диагональный рубящий разрез Мечом / Катаной / Косой
                matrices.translate(side * -0.22f * snap, 0.06f * arc, -0.26f * snap);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * -56.0f * snap));
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-68.0f * snap));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 42.0f * arc));
            }
        }

        if (!isMace && stack.isIn(ItemTags.SWORDS) && cfg.customSwordStyle > 0) {
            drawTexturedSword3D(matrices, consumers, cfg.customSwordStyle, time);
        } else if (isMace && cfg.customMaceStyle > 0) {
            drawTexturedMace3D(matrices, consumers, cfg.customMaceStyle, time);
        }

        matrices.pop();
    }

    public static void renderWeaponCardPreview(MatrixStack matrices, VertexConsumerProvider consumers, boolean isMace, int style) {
        float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
        matrices.push();
        matrices.translate(0.0f, -0.22f, 0.0f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time * 55.0f));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-25.0f));
        matrices.scale(1.15f, 1.15f, 1.15f);

        if (isMace) {
            drawTexturedMace3D(matrices, consumers, style, time);
        } else {
            drawTexturedSword3D(matrices, consumers, style, time);
        }
        matrices.pop();
    }

    /**
     * Текстурированный 3D-Меч (1=Солнечный, 2=Катана, 3=Магическая Коса, 4=Неоновый, 5=Экскалибур, 6=Кристальный)
     */
    public static void drawTexturedSword3D(MatrixStack matrices, VertexConsumerProvider consumers, int style, float time) {
        Identifier bladeTex = switch (style) {
            case 2 -> TEX_IRON;        // Катана (полированная сталь)
            case 3 -> TEX_AMETHYST;    // Магическая Коса (аметист + обсидиан)
case 4 -> TEX_SEA_LANTERN; // Неоновый Меч
case 5 -> TEX_GOLD;        // Экскалибур
case 6 -> TEX_DIAMOND;     // Кристальный Клинок
default -> TEX_GOLD;       // Солнечный Клинок
};
int bladeTint = switch (style) {
case 2 -> 0xFFE8EEF2;
case 3 -> 0xFFD500F9;
case 4 -> 0xFF00E5FF;
case 5 -> 0xFFFFEA00;
case 6 -> 0xFF80DEEA;
default -> 0xFFFF9E00;
};
VertexConsumer hiltVc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(style == 3 ? TEX_OBSIDIAN : TEX_NETHERITE));
VertexConsumer bladeVc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(bladeTex));
VertexConsumer glowVc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(TEX_SEA_LANTERN));
VertexConsumer goldVc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(TEX_GOLD));
// Рукоять + текстурированная обмотка + навершие
drawTexturedBox(matrices, hiltVc, 0.0f, -0.14f, 0.0f, 0.022f, 0.14f, 0.022f, 0xFFFFFFFF);
drawTexturedBox(matrices, goldVc, 0.0f, -0.08f, 0.0f, 0.026f, 0.015f, 0.026f, style == 2 ? 0xFFD32F2F : bladeTint);
drawTexturedBox(matrices, goldVc, 0.0f, -0.18f, 0.0f, 0.026f, 0.015f, 0.026f, style == 2 ? 0xFFD32F2F : bladeTint);
drawTexturedBox(matrices, goldVc, 0.0f, -0.29f, 0.0f, 0.038f, 0.026f, 0.038f, bladeTint);
if (style == 2) {
// 2. Классическая Катана (золотая текстурированная цуба + стальной клинок со светлой кромкой хамон)
drawTexturedBox(matrices, goldVc, 0.0f, 0.01f, 0.0f, 0.075f, 0.014f, 0.075f, 0xFFFFCA28);
drawTexturedBox(matrices, bladeVc, 0.0f, 0.56f, 0.0f, 0.010f, 0.54f, 0.026f, 0xFFB0BEC5);
drawTexturedBox(matrices, glowVc, 0.0f, 0.56f, -0.016f, 0.008f, 0.54f, 0.010f, 0xFFFFFFFF);
drawTexturedBox(matrices, glowVc, 0.0f, 1.12f, -0.008f, 0.007f, 0.035f, 0.014f, 0xFFFFFFFF);
return;
}
// Объёмная гарда с боковыми зубцами
drawTexturedBox(matrices, bladeVc, 0.0f, 0.01f, 0.0f, 0.14f, 0.024f, 0.036f, bladeTint);
drawTexturedBox(matrices, glowVc, -0.14f, 0.03f, 0.0f, 0.022f, 0.032f, 0.028f, bladeTint);
drawTexturedBox(matrices, glowVc, 0.14f, 0.03f, 0.0f, 0.022f, 0.032f, 0.028f, bladeTint);
if (style == 3) {
// 3. Магическая Коса (обсидиановое древко + аметистовое изогнутое лезвие + пульсирующий кристалл)
float pulse = 0.85f + 0.15f * MathHelper.sin(time * 5.0f);
drawTexturedBox(matrices, hiltVc, 0.0f, 0.46f, 0.0f, 0.018f, 0.54f, 0.018f, 0xFFFFFFFF);
drawTexturedBox(matrices, glowVc, 0.0f, 0.94f, 0.02f, 0.035f * pulse, 0.055f * pulse, 0.035f * pulse, 0xFFE040FB);
drawTexturedBox(matrices, bladeVc, 0.0f, 0.94f, -0.24f, 0.012f, 0.055f, 0.30f, bladeTint);
drawTexturedBox(matrices, glowVc, 0.0f, 0.86f, -0.50f, 0.010f, 0.045f, 0.13f, 0xFFF3E5F5);
} else {
// Многослойный текстурированный клинок со светящимся руническим долом и ступенчатым остриём
drawTexturedBox(matrices, bladeVc, 0.0f, 0.45f, 0.0f, 0.018f, 0.43f, 0.052f, bladeTint);
drawTexturedBox(matrices, glowVc, 0.0f, 0.45f, 0.0f, 0.022f, 0.39f, 0.018f, 0xFFFFFFFF);
drawTexturedBox(matrices, bladeVc, 0.0f, 0.91f, 0.0f, 0.015f, 0.045f, 0.032f, bladeTint);
drawTexturedBox(matrices, glowVc, 0.0f, 0.97f, 0.0f, 0.011f, 0.035f, 0.016f, 0xFFFFFFFF);
}
}
/**
* Текстурированная 3D-Булава (1=Солнечная, 2=Молот Тора, 3=Кристальная, 4=Неоновый Крушитель, 5=Огненная Палица)
*/
public static void drawTexturedMace3D(MatrixStack matrices, VertexConsumerProvider consumers, int style, float time) {
Identifier headTex = switch (style) {
case 2 -> TEX_IRON;        // Молот Тора
case 3 -> TEX_DIAMOND;     // Кристальная Булава
case 4 -> TEX_AMETHYST;    // Неоновый Крушитель
case 5 -> TEX_MAGMA;       // Огненная Палица (живая текстура магмы!)
default -> TEX_GOLD;       // Солнечная Булава
};
int headTint = switch (style) {
case 2 -> 0xFFCFD8DC;
case 3 -> 0xFF00E5FF;
case 4 -> 0xFFD500F9;
case 5 -> 0xFFFFFFFF;
default -> 0xFFFFB300;
};
VertexConsumer hiltVc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(TEX_NETHERITE));
VertexConsumer headVc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(headTex));
VertexConsumer glowVc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(TEX_SEA_LANTERN));
drawTexturedBox(matrices, hiltVc, 0.0f, 0.14f, 0.0f, 0.024f, 0.38f, 0.024f, 0xFFFFFFFF);
drawTexturedBox(matrices, headVc, 0.0f, -0.24f, 0.0f, 0.038f, 0.025f, 0.038f, headTint);
drawTexturedBox(matrices, headVc, 0.0f, 0.42f, 0.0f, 0.036f, 0.025f, 0.036f, headTint);
if (style == 2) {
// Молот Тора (Мьёльнир) с пульсирующими молниями
drawTexturedBox(matrices, headVc, 0.0f, 0.58f, 0.0f, 0.13f, 0.12f, 0.22f, headTint);
drawTexturedBox(matrices, glowVc, 0.0f, 0.58f, 0.0f, 0.136f, 0.028f, 0.16f, 0xFF00E5FF);
drawTexturedBox(matrices, glowVc, 0.0f, 0.72f, 0.0f, 0.04f, 0.025f, 0.04f, 0xFF84FFFF);
} else {
// Тяжёлая боевая булава с шипами и светящимся сердечником
drawTexturedBox(matrices, headVc, 0.0f, 0.60f, 0.0f, 0.135f, 0.14f, 0.135f, headTint);
drawTexturedBox(matrices, glowVc, 0.0f, 0.60f, 0.0f, 0.168f, 0.045f, 0.045f, headTint);
drawTexturedBox(matrices, glowVc, 0.0f, 0.60f, 0.0f, 0.045f, 0.045f, 0.168f, headTint);
drawTexturedBox(matrices, glowVc, 0.0f, 0.76f, 0.0f, 0.055f, 0.045f, 0.055f, 0xFFFFF59D);
}
}
private static void drawTexturedBox(MatrixStack matrices, VertexConsumer vc, float cx, float cy, float cz, float hx, float hy, float hz, int argb) {
Matrix4f mat = matrices.peek().getPositionMatrix();
float x0 = cx - hx, x1 = cx + hx, y0 = cy - hy, y1 = cy + hy, z0 = cz - hz, z1 = cz + hz;
int a = (argb >>> 24) & 0xFF, r = (argb >>> 16) & 0xFF, g = (argb >>> 8) & 0xFF, b = argb & 0xFF;
quad(vc, mat, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, r, g, b, a, 0, 1, 0);
quad(vc, mat, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r, g, b, a, 0, -1, 0);
quad(vc, mat, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b, a, 0, 0, 1);
quad(vc, mat, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r, g, b, a, 0, 0, -1);
quad(vc, mat, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, b, a, -1, 0, 0);
quad(vc, mat, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r, g, b, a, 1, 0, 0);
}
private static void quad(VertexConsumer vc, Matrix4f mat,
float x1, float y1, float z1, float x2, float y2, float z2,
float x3, float y3, float z3, float x4, float y4, float z4,
int r, int g, int b, int a, float nx, float ny, float nz) {
vc.vertex(mat, x1, y1, z1).color(r, g, b, a).texture(0.0f, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nx, ny, nz);
vc.vertex(mat, x2, y2, z2).color(r, g, b, a).texture(0.0f, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nx, ny, nz);
vc.vertex(mat, x3, y3, z3).color(r, g, b, a).texture(1.0f, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nx, ny, nz);
vc.vertex(mat, x4, y4, z4).color(r, g, b, a).texture(1.0f, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nx, ny, nz);
}
}
