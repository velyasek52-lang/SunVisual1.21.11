package com.sunvisuals.render;

import com.sunvisuals.core.VisualConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Arm;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public class HandsAndWeaponsRenderer {

    public static final String[] SWORD_STYLES = {
            "0. Ванильный меч",
            "1. Солнечный Клинок",
            "2. Катана",
            "3. Магическая Коса",
            "4. Неоновый Меч",
            "5. Экскалибур",
            "6. Кристальный Клинок"
    };

    public static final String[] MACE_STYLES = {
            "0. Ванильная булава",
            "1. Солнечная Булава",
            "2. Молот Тора",
            "3. Кристальная Булава",
            "4. Неоновый Крушитель",
            "5. Огненная Палица"
    };

    // Пружинный осциллятор Punchy! (позиции и скорости по углам и смещению)
    private static float prevYaw = 0.0f;
    private static float prevPitch = 0.0f;
    private static float springYaw = 0.0f, velYaw = 0.0f;
    private static float springPitch = 0.0f, velPitch = 0.0f;
    private static float springRoll = 0.0f, velRoll = 0.0f;
    private static float springY = 0.0f, velY = 0.0f;
    private static long lastFrameNs = System.nanoTime();

    /**
     * Настоящий Punchy! (Damped Spring Oscillator):
     * Инерция поворотов мыши, прыжков, падения, стрейфов и упругий удар.
     * Если punchyHandsEnabled == false, работает чистая ванильная рука.
     */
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
            // Проекция скорости на боковую ось (стрейф влево/вправо)
            double strafeSpeed = vel.x * Math.cos(yawRad) + vel.z * Math.sin(yawRad);

            // Импульсы в пружину от движения камеры, прыжка/падения и стрейфа
            velYaw += MathHelper.clamp(dYaw * 24.0f, -260.0f, 260.0f) * dt;
            velPitch += MathHelper.clamp(dPitch * 24.0f, -240.0f, 240.0f) * dt;
            velRoll += (float) MathHelper.clamp(strafeSpeed * 45.0, -90.0, 90.0) * dt;
            velY += (float) MathHelper.clamp(-vel.y * 1.8, -4.0, 4.0) * dt;
        }

        // Интегрирование затухающей пружины (Hooke's Law: F = -k*x - c*v)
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

        // Упругий выпад Punchy! при ударе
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

    public static void renderCustomWeapon(MatrixStack matrices, VertexConsumerProvider consumers, ItemStack stack, Arm arm) {
        VisualConfig cfg = VisualConfig.INSTANCE;
        int side = (arm == Arm.RIGHT) ? 1 : -1;

        matrices.push();
        // Авто-выравнивание рукояти в кулаке (Grip Pivot Alignment)
        matrices.translate(side * 0.46f, -0.44f, -0.70f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * -14.0f));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-22.0f));

        if (stack.isIn(ItemTags.SWORDS) && cfg.customSwordStyle > 0) {
            drawCustomSword3D(matrices, consumers, cfg.customSwordStyle);
        } else if (stack.isOf(Items.MACE) && cfg.customMaceStyle > 0) {
            drawCustomMace3D(matrices, consumers, cfg.customMaceStyle);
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
            drawCustomMace3D(matrices, consumers, style);
        } else {
            drawCustomSword3D(matrices, consumers, style);
        }
        matrices.pop();
    }

    public static void drawCustomSword3D(MatrixStack matrices, VertexConsumerProvider consumers, int style) {
        int bladeCol = switch (style) {
            case 2 -> 0xFFCFD8DC; // 2. Катана (полированная сталь)
            case 3 -> 0xFFAB47BC; // 3. Магическая Коса
            case 4 -> 0xFF00E5FF; // 4. Неоновый Меч
            case 5 -> 0xFFFFD54F; // 5. Экскалибур
            case 6 -> 0xFF80DEEA; // 6. Кристальный Клинок
            default -> 0xFFFF7043; // 1. Солнечный Клинок
        };
        int edgeCol = (style == 3) ? 0xFF1A0026 : 0xFFFFFFFF;
        int hiltCol = (style == 2) ? 0xFF1A1A1A : 0xFF1E222D;

        // Рукоять + обмотка + навершие
        drawBox(matrices, consumers, 0.0f, -0.14f, 0.0f, 0.022f, 0.14f, 0.022f, hiltCol);
        drawBox(matrices, consumers, 0.0f, -0.08f, 0.0f, 0.025f, 0.015f, 0.025f, (style == 2) ? 0xFFB71C1C : bladeCol);
        drawBox(matrices, consumers, 0.0f, -0.18f, 0.0f, 0.025f, 0.015f, 0.025f, (style == 2) ? 0xFFB71C1C : bladeCol);
        drawBox(matrices, consumers, 0.0f, -0.29f, 0.0f, 0.036f, 0.024f, 0.036f, (style == 2) ? 0xFFFFB300 : bladeCol);

        if (style == 2) {
            // 2. Классическая самурайская Катана (круглая/овальная золотая цуба + узкий длинный клинок с острой режущей кромкой)
            drawBox(matrices, consumers, 0.0f, 0.01f, 0.0f, 0.075f, 0.014f, 0.075f, 0xFFFFB300);
            drawBox(matrices, consumers, 0.0f, 0.56f, 0.0f, 0.010f, 0.54f, 0.026f, 0xFF90A4AE);
            drawBox(matrices, consumers, 0.0f, 0.56f, -0.016f, 0.008f, 0.54f, 0.010f, 0xFFFFFFFF);
            drawBox(matrices, consumers, 0.0f, 1.12f, -0.008f, 0.007f, 0.035f, 0.014f, 0xFFFFFFFF);
            return;
        }

        // Объемная гарда с боковыми зубцами для остальных мечей
        drawBox(matrices, consumers, 0.0f, 0.01f, 0.0f, 0.14f, 0.024f, 0.036f, bladeCol);
        drawBox(matrices, consumers, -0.14f, 0.03f, 0.0f, 0.022f, 0.032f, 0.028f, edgeCol);
        drawBox(matrices, consumers, 0.14f, 0.03f, 0.0f, 0.022f, 0.032f, 0.028f, edgeCol);

        if (style == 3) {
            // 3. Магическая Коса (длинное древко + изогнутое лезвие)
            drawBox(matrices, consumers, 0.0f, 0.46f, 0.0f, 0.018f, 0.54f, 0.018f, hiltCol);
            drawBox(matrices, consumers, 0.0f, 0.94f, -0.24f, 0.012f, 0.055f, 0.30f, bladeCol);
            drawBox(matrices, consumers, 0.0f, 0.86f, -0.50f, 0.010f, 0.045f, 0.13f, edgeCol);
        } else {
            // Многослойный 3D-клинок со светящимся долом и остриём
            drawBox(matrices, consumers, 0.0f, 0.45f, 0.0f, 0.018f, 0.43f, 0.052f, bladeCol);
            drawBox(matrices, consumers, 0.0f, 0.45f, 0.0f, 0.022f, 0.39f, 0.018f, edgeCol);
            drawBox(matrices, consumers, 0.0f, 0.91f, 0.0f, 0.015f, 0.045f, 0.032f, bladeCol);
Используйте код с осторожностью.
drawBox(matrices, consumers, 0.0f, 0.97f, 0.0f, 0.011f, 0.035f, 0.016f, edgeCol);
}
}
public static void drawCustomMace3D(MatrixStack matrices, VertexConsumerProvider consumers, int style) {
int headCol = switch (style) {
case 2 -> 0xFF78909C; // Молот Тора
case 3 -> 0xFF00E5FF; // Кристальная Булава
case 4 -> 0xFFD500F9; // Неоновый Крушитель
case 5 -> 0xFFFF3D00; // Огненная Палица
default -> 0xFFFFA726; // Солнечная Булава
};
int glowCol = (style == 2) ? 0xFF00E5FF : 0xFFFFF59D;
drawBox(matrices, consumers, 0.0f, 0.14f, 0.0f, 0.024f, 0.38f, 0.024f, 0xFF1E222D);
drawBox(matrices, consumers, 0.0f, -0.24f, 0.0f, 0.038f, 0.025f, 0.038f, headCol);
drawBox(matrices, consumers, 0.0f, 0.42f, 0.0f, 0.036f, 0.025f, 0.036f, headCol);
if (style == 2) {
drawBox(matrices, consumers, 0.0f, 0.58f, 0.0f, 0.13f, 0.12f, 0.22f, headCol);
drawBox(matrices, consumers, 0.0f, 0.58f, 0.0f, 0.136f, 0.028f, 0.16f, glowCol);
drawBox(matrices, consumers, 0.0f, 0.72f, 0.0f, 0.04f, 0.025f, 0.04f, glowCol);
} else {
drawBox(matrices, consumers, 0.0f, 0.60f, 0.0f, 0.135f, 0.14f, 0.135f, headCol);
drawBox(matrices, consumers, 0.0f, 0.60f, 0.0f, 0.165f, 0.045f, 0.045f, glowCol);
drawBox(matrices, consumers, 0.0f, 0.60f, 0.0f, 0.045f, 0.045f, 0.165f, glowCol);
drawBox(matrices, consumers, 0.0f, 0.76f, 0.0f, 0.055f, 0.045f, 0.055f, glowCol);
}
}
private static void drawBox(MatrixStack matrices, VertexConsumerProvider consumers, float cx, float cy, float cz, float hx, float hy, float hz, int color) {
VertexConsumer vc = consumers.getBuffer(RenderLayers.debugQuads());
Matrix4f mat = matrices.peek().getPositionMatrix();
float x0 = cx - hx, x1 = cx + hx, y0 = cy - hy, y1 = cy + hy, z0 = cz - hz, z1 = cz + hz;
putV(vc, mat, x0, y1, z0, color); putV(vc, mat, x0, y1, z1, color); putV(vc, mat, x1, y1, z1, color); putV(vc, mat, x1, y1, z0, color);
putV(vc, mat, x0, y0, z0, color); putV(vc, mat, x1, y0, z0, color); putV(vc, mat, x1, y0, z1, color); putV(vc, mat, x0, y0, z1, color);
putV(vc, mat, x0, y0, z1, color); putV(vc, mat, x1, y0, z1, color); putV(vc, mat, x1, y1, z1, color); putV(vc, mat, x0, y1, z1, color);
putV(vc, mat, x1, y0, z0, color); putV(vc, mat, x0, y0, z0, color); putV(vc, mat, x0, y1, z0, color); putV(vc, mat, x1, y1, z0, color);
putV(vc, mat, x0, y0, z0, color); putV(vc, mat, x0, y0, z1, color); putV(vc, mat, x0, y1, z1, color); putV(vc, mat, x0, y1, z0, color);
putV(vc, mat, x1, y0, z1, color); putV(vc, mat, x1, y0, z0, color); putV(vc, mat, x1, y1, z0, color); putV(vc, mat, x1, y1, z1, color);
}
private static void putV(VertexConsumer vc, Matrix4f mat, float x, float y, float z, int argb) {
vc.vertex(mat, x, y, z).color((argb >>> 16) & 0xFF, (argb >>> 8) & 0xFF, argb & 0xFF, (argb >>> 24) & 0xFF);
}
}
