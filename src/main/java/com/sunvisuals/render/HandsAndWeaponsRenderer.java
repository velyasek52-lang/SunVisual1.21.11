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

    public static final String[] SWORD_NAMES = {
            "1. Солнечный Клинок",
            "2. Катана",
            "3. Магическая Коса",
            "4. Клинок Дракона",
            "5. Чёрная Дыра",
            "6. Крылья Бабочки",
            "7. Неоновая Катана",
            "8. Посох Времени",
            "9. Экскалибур",
            "10. Аметистовый Кристалл",
            "11. Огненный Демон",
            "12. Кибер-Пила",
            "13. Ледяной Осколок",
            "14. Клинок Энда",
            "15. Сердце Океана",
            "16. Плазменный Резак",
            "17. Теневой Жнец",
            "18. Золотой Феникс",
            "19. Изумрудный Вихрь",
            "20. Космический Разлом"
    };

    public static final String[] MACE_NAMES = {
            "1. Солнечная Булава",
            "2. Молот Тора",
            "3. Кристальная Булава",
            "4. Неоновый Крушитель",
            "5. Огненная Палица"
    };

    private static final Identifier TEX_NETHERITE = Identifier.of("minecraft", "textures/block/netherite_block.png");
    private static final Identifier TEX_GOLD = Identifier.of("minecraft", "textures/block/gold_block.png");
    private static final Identifier TEX_IRON = Identifier.of("minecraft", "textures/block/iron_block.png");
    private static final Identifier TEX_DIAMOND = Identifier.of("minecraft", "textures/block/diamond_block.png");
    private static final Identifier TEX_AMETHYST = Identifier.of("minecraft", "textures/block/amethyst_block.png");
    private static final Identifier TEX_SEA_LANTERN = Identifier.of("minecraft", "textures/block/sea_lantern.png");
    private static final Identifier TEX_OBSIDIAN = Identifier.of("minecraft", "textures/block/obsidian.png");
    private static final Identifier TEX_MAGMA = Identifier.of("minecraft", "textures/block/magma.png");
    private static final Identifier TEX_EMERALD = Identifier.of("minecraft", "textures/block/emerald_block.png");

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

        float stiffness = 145.0f * MathHelper.clamp(cfg.punchySpringStiffness, 0.4f, 2.0f);
        float damping = 13.5f;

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

            velYaw += MathHelper.clamp(dYaw * 26.0f, -280.0f, 280.0f) * dt;
            velPitch += MathHelper.clamp(dPitch * 26.0f, -260.0f, 260.0f) * dt;
            velRoll += (float) MathHelper.clamp(strafeSpeed * 48.0, -95.0, 95.0) * dt;
            velY += (float) MathHelper.clamp(-vel.y * 2.0, -4.5, 4.5) * dt;
        }

        velYaw += (-stiffness * springYaw - damping * velYaw) * dt;
        springYaw = MathHelper.clamp(springYaw + velYaw * dt, -19.0f, 19.0f);

        velPitch += (-stiffness * springPitch - damping * velPitch) * dt;
        springPitch = MathHelper.clamp(springPitch + velPitch * dt, -17.0f, 17.0f);

        velRoll += (-stiffness * springRoll - damping * velRoll) * dt;
        springRoll = MathHelper.clamp(springRoll + velRoll * dt, -16.0f, 16.0f);

        velY += (-stiffness * springY - damping * velY) * dt;
        springY = MathHelper.clamp(springY + velY * dt, -0.15f, 0.15f);

        int side = (arm == Arm.RIGHT) ? 1 : -1;
        matrices.translate(side * cfg.handOffsetX, cfg.handOffsetY + springY, cfg.handOffsetZ);
        matrices.scale(cfg.handScale, cfg.handScale, cfg.handScale);

        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-springYaw));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-springPitch));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * springRoll));

        if (swingProgress > 0.0f) {
            applySwingAnimation(matrices, side, swingProgress, cfg.swingAnimationMode, false);
        }
    }

    private static void applySwingAnimation(MatrixStack matrices, int side, float swingProgress, int mode, boolean isMace) {
        float ease = 1.0f - (float) Math.pow(1.0f - swingProgress, 2.4);
        float arc = MathHelper.sin(ease * MathHelper.PI);
        float snap = MathHelper.sin(MathHelper.sqrt(swingProgress) * MathHelper.PI);

        if (isMace) {
            float windup = (swingProgress < 0.26f) ? (swingProgress / 0.26f) : (1.0f - (swingProgress - 0.26f) / 0.74f);
            matrices.translate(side * -0.10f * snap, 0.18f * windup - 0.16f * snap, -0.26f * snap);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(35.0f * windup - 98.0f * snap));
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * -20.0f * snap));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 16.0f * arc));
            return;
        }

        switch (mode) {
            case 2 -> { // Плавный горизонтальный разрез
                matrices.translate(side * -0.26f * snap, 0.03f * arc, -0.22f * snap);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * -72.0f * snap));
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-42.0f * snap));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 55.0f * arc));
            }
            case 3 -> { // Круговой спин-удар
                matrices.translate(side * -0.14f * snap, 0.10f * arc, -0.24f * snap);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-360.0f * ease));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 22.0f * arc));
            }
            case 4 -> { // Мощный рубящий удар сверху
                matrices.translate(side * -0.12f * snap, 0.14f * arc, -0.28f * snap);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-88.0f * snap));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * -28.0f * snap));
            }
            default -> { // 1. Настоящий Punchy! упругий выпад
                matrices.translate(side * -0.18f * snap, 0.08f * arc, -0.25f * snap);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * -48.0f * snap));
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-66.0f * snap));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 30.0f * arc));
            }
        }
    }

    public static boolean shouldRenderCustomWeapon(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        VisualConfig cfg = VisualConfig.INSTANCE;
        if (stack.isIn(ItemTags.SWORDS) && cfg.customSwordStyle > 0) return true;
        return stack.isOf(Items.MACE) && cfg.customMaceStyle > 0;
    }

    public static void renderCustomWeapon(MatrixStack matrices, VertexConsumerProvider consumers, ItemStack stack, Arm arm, float swingProgress) {
        VisualConfig cfg = VisualConfig.INSTANCE;
        MinecraftClient client = MinecraftClient.getInstance();
        int side = (arm == Arm.RIGHT) ? 1 : -1;
        float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;

        matrices.push();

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
        if (swingProgress > 0.0f) {
applySwingAnimation(matrices, side, swingProgress, cfg.swingAnimationMode, isMace);
}
if (!isMace && stack.isIn(ItemTags.SWORDS) && cfg.customSwordStyle > 0) {
drawLivingSword3D(matrices, consumers, cfg.customSwordStyle, time);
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
drawLivingSword3D(matrices, consumers, style, time);
}
matrices.pop();
}
/**
* 20 «Живых» 3D-Мечей с шейдерным свечением (RenderLayers.lightning()), вращающимися элементами, крыльями и др.
*/
public static void drawLivingSword3D(MatrixStack matrices, VertexConsumerProvider consumers, int style, float time) {
int s = MathHelper.clamp(style, 1, 20);
int[] palette = getSwordPalette(s);
int mainCol = palette[0];
int glowCol = palette[1];
Identifier bladeTex = switch (s % 6) {
case 2 -> TEX_IRON;
case 3 -> TEX_AMETHYST;
case 4 -> TEX_DIAMOND;
case 5 -> TEX_EMERALD;
default -> TEX_GOLD;
};
VertexConsumer hiltVc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(s == 3 || s == 5 || s == 17 ? TEX_OBSIDIAN : TEX_NETHERITE));
VertexConsumer bladeVc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(bladeTex));
VertexConsumer glowVc = consumers.getBuffer(RenderLayers.lightning());
// 1. Рукоять + живое пульсирующее навершие
drawTexturedBox(matrices, hiltVc, 0.0f, -0.14f, 0.0f, 0.022f, 0.14f, 0.022f, 0xFFFFFFFF);
drawShaderBox(matrices, glowVc, 0.0f, -0.08f, 0.0f, 0.026f, 0.014f, 0.026f, glowCol);
drawShaderBox(matrices, glowVc, 0.0f, -0.18f, 0.0f, 0.026f, 0.014f, 0.026f, glowCol);
drawShaderBox(matrices, glowVc, 0.0f, -0.29f, 0.0f, 0.036f, 0.026f, 0.036f, glowCol);
// 2. Уникальная «живая» механика для каждого из 20 мечей!
if (s == 2 || s == 7) {
// Катана / Неоновая Катана: вращающаяся цуба + острая стальная полоса с неоновой кромкой
drawTexturedBox(matrices, bladeVc, 0.0f, 0.01f, 0.0f, 0.075f, 0.014f, 0.075f, mainCol);
drawTexturedBox(matrices, bladeVc, 0.0f, 0.56f, 0.0f, 0.010f, 0.54f, 0.026f, mainCol);
drawShaderBox(matrices, glowVc, 0.0f, 0.56f, -0.016f, 0.008f, 0.54f, 0.010f, glowCol);
drawShaderBox(matrices, glowVc, 0.0f, 1.12f, -0.008f, 0.007f, 0.035f, 0.014f, glowCol);
return;
}
if (s == 3 || s == 17) {
// Магическая Коса / Теневой Жнец: вращающийся кристалл в сочленении + изогнутое лезвие
drawTexturedBox(matrices, hiltVc, 0.0f, 0.46f, 0.0f, 0.018f, 0.54f, 0.018f, 0xFFFFFFFF);
matrices.push();
matrices.translate(0.0f, 0.94f, 0.02f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time * 180.0f));
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(45.0f));
drawShaderBox(matrices, glowVc, 0.0f, 0.0f, 0.0f, 0.042f, 0.042f, 0.042f, glowCol);
matrices.pop();
drawTexturedBox(matrices, bladeVc, 0.0f, 0.94f, -0.24f, 0.012f, 0.055f, 0.30f, mainCol);
drawShaderBox(matrices, glowVc, 0.0f, 0.86f, -0.50f, 0.010f, 0.045f, 0.13f, glowCol);
return;
}
if (s == 5 || s == 20) {
// Чёрная Дыра / Космический Разлом: парящий клинок из осколков + вращающийся аккреционный диск в гарде
matrices.push();
matrices.translate(0.0f, 0.02f, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(time * 240.0f));
drawShaderBox(matrices, glowVc, 0.0f, 0.0f, 0.0f, 0.13f, 0.13f, 0.02f, glowCol);
matrices.pop();
drawTexturedBox(matrices, hiltVc, 0.0f, 0.02f, 0.0f, 0.06f, 0.06f, 0.04f, 0xFF050508);
for (int seg = 0; seg < 4; seg++) {
float hover = MathHelper.sin(time * 5.0f + seg) * 0.018f;
float yPos = 0.22f + seg * 0.21f + hover;
float w = 0.052f - seg * 0.008f;
drawTexturedBox(matrices, bladeVc, 0.0f, yPos, 0.0f, 0.016f, 0.08f, w, mainCol);
drawShaderBox(matrices, glowVc, 0.0f, yPos, 0.0f, 0.020f, 0.06f, w * 0.45f, glowCol);
}
return;
}
if (s == 6 || s == 18) {
// Крылья Бабочки / Золотой Феникс: живые машущие крылья на гарде меча!
float flap = MathHelper.sin(time * 8.0f) * 28.0f;
for (int side = -1; side <= 1; side += 2) {
matrices.push();
matrices.translate(0.0f, 0.02f, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * flap));
drawShaderBox(matrices, glowVc, side * 0.12f, 0.05f, 0.0f, 0.11f, 0.055f, 0.012f, glowCol);
drawTexturedBox(matrices, bladeVc, side * 0.09f, -0.03f, 0.0f, 0.08f, 0.035f, 0.012f, mainCol);
matrices.pop();
}
} else {
// Объёмная гарда с живыми пульсирующими рунами
drawTexturedBox(matrices, bladeVc, 0.0f, 0.01f, 0.0f, 0.14f, 0.024f, 0.036f, mainCol);
drawShaderBox(matrices, glowVc, -0.14f, 0.03f, 0.0f, 0.022f, 0.032f, 0.028f, glowCol);
drawShaderBox(matrices, glowVc, 0.14f, 0.03f, 0.0f, 0.022f, 0.032f, 0.028f, glowCol);
}
if (s == 8 || s == 19) {
// Посох Времени / Изумрудный Вихрь: вращающееся энергетическое кольцо вокруг клинка
matrices.push();
matrices.translate(0.0f, 0.55f, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time * 220.0f));
drawShaderBox(matrices, glowVc, 0.08f, 0.0f, 0.0f, 0.022f, 0.022f, 0.022f, glowCol);
drawShaderBox(matrices, glowVc, -0.08f, 0.0f, 0.0f, 0.022f, 0.022f, 0.022f, glowCol);
matrices.pop();
}
// 3. Основной клинок с шейдерным светящимся сердечником
drawTexturedBox(matrices, bladeVc, 0.0f, 0.45f, 0.0f, 0.018f, 0.43f, 0.052f, mainCol);
drawShaderBox(matrices, glowVc, 0.0f, 0.45f, 0.0f, 0.023f, 0.40f, 0.018f, glowCol);
drawTexturedBox(matrices, bladeVc, 0.0f, 0.91f, 0.0f, 0.015f, 0.045f, 0.032f, mainCol);
drawShaderBox(matrices, glowVc, 0.0f, 0.97f, 0.0f, 0.011f, 0.035f, 0.016f, glowCol);
}
private static int[] getSwordPalette(int s) {
return switch (s) {
case 2 -> new int[]{0xFFB0BEC5, 0xFFFFFFFF};
case 3 -> new int[]{0xFFAB47BC, 0xFFE040FB};
case 4 -> new int[]{0xFFD32F2F, 0xFFFF6D00};
case 5 -> new int[]{0xFF311B92, 0xFFFF9E00};
case 6 -> new int[]{0xFFEC407A, 0xFFFF80AB};
case 7 -> new int[]{0xFF00B8D4, 0xFF84FFFF};
case 8 -> new int[]{0xFFFFB300, 0xFFFFF59D};
case 9 -> new int[]{0xFFFFD54F, 0xFFFFFFFF};
case 10 -> new int[]{0xFF9C27B0, 0xFFEA80FC};
case 11 -> new int[]{0xFFB71C1C, 0xFFFF3D00};
case 12 -> new int[]{0xFF455A64, 0xFF00E5FF};
case 13 -> new int[]{0xFF4FC3F7, 0xFFE1F5FE};
case 14 -> new int[]{0xFF6A1B9A, 0xFFD500F9};
case 15 -> new int[]{0xFF00838F, 0xFF18FFFF};
case 16 -> new int[]{0xFF1565C0, 0xFF00E5FF};
case 17 -> new int[]{0xFF212121, 0xFFFF1744};
case 18 -> new int[]{0xFFFF8F00, 0xFFFFEA00};
case 19 -> new int[]{0xFF00C853, 0xFF69F0AE};
case 20 -> new int[]{0xFF4A148C, 0xFF00E5FF};
default -> new int[]{0xFFFF7043, 0xFFFFD54F};
};
}
public static void drawTexturedMace3D(MatrixStack matrices, VertexConsumerProvider consumers, int style, float time) {
Identifier headTex = switch (style) {
case 2 -> TEX_IRON;
case 3 -> TEX_DIAMOND;
case 4 -> TEX_AMETHYST;
case 5 -> TEX_MAGMA;
default -> TEX_GOLD;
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
VertexConsumer glowVc = consumers.getBuffer(RenderLayers.lightning());
drawTexturedBox(matrices, hiltVc, 0.0f, 0.14f, 0.0f, 0.024f, 0.38f, 0.024f, 0xFFFFFFFF);
drawTexturedBox(matrices, headVc, 0.0f, -0.24f, 0.0f, 0.038f, 0.025f, 0.038f, headTint);
drawTexturedBox(matrices, headVc, 0.0f, 0.42f, 0.0f, 0.036f, 0.025f, 0.036f, headTint);
if (style == 2) {
drawTexturedBox(matrices, headVc, 0.0f, 0.58f, 0.0f, 0.13f, 0.12f, 0.22f, headTint);
drawShaderBox(matrices, glowVc, 0.0f, 0.58f, 0.0f, 0.136f, 0.028f, 0.16f, 0xFF00E5FF);
drawShaderBox(matrices, glowVc, 0.0f, 0.72f, 0.0f, 0.04f, 0.025f, 0.04f, 0xFF84FFFF);
} else {
drawTexturedBox(matrices, headVc, 0.0f, 0.60f, 0.0f, 0.135f, 0.14f, 0.135f, headTint);
drawShaderBox(matrices, glowVc, 0.0f, 0.60f, 0.0f, 0.168f, 0.045f, 0.045f, headTint);
drawShaderBox(matrices, glowVc, 0.0f, 0.60f, 0.0f, 0.045f, 0.045f, 0.168f, headTint);
drawShaderBox(matrices, glowVc, 0.0f, 0.76f, 0.0f, 0.055f, 0.045f, 0.055f, 0xFFFFF59D);
}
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
private static void drawShaderBox(MatrixStack matrices, VertexConsumer vc, float cx, float cy, float cz, float hx, float hy, float hz, int argb) {
Matrix4f mat = matrices.peek().getPositionMatrix();
float x0 = cx - hx, x1 = cx + hx, y0 = cy - hy, y1 = cy + hy, z0 = cz - hz, z1 = cz + hz;
int r = (argb >>> 16) & 0xFF, g = (argb >>> 8) & 0xFF, b = argb & 0xFF;
quadGlow(vc, mat, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, r, g, b, 230);
quadGlow(vc, mat, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r, g, b, 230);
quadGlow(vc, mat, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b, 230);
quadGlow(vc, mat, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r, g, b, 230);
quadGlow(vc, mat, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, b, 230);
quadGlow(vc, mat, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r, g, b, 230);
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
private static void quadGlow(VertexConsumer vc, Matrix4f mat,
float x1, float y1, float z1, float x2, float y2, float z2,
float x3, float y3, float z3, float x4, float y4, float z4,
int r, int g, int b, int a) {
vc.vertex(mat, x1, y1, z1).color(r, g, b, a);
vc.vertex(mat, x2, y2, z2).color(r, g, b, a);
vc.vertex(mat, x3, y3, z3).color(r, g, b, a);
vc.vertex(mat, x4, y4, z4).color(r, g, b, a);
}
}
