package com.sunvisuals.render;

import com.sunvisuals.core.VisualConfig;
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
import org.joml.Matrix4f;

public class HandsAndWeaponsRenderer {

    public static final String[] SWORD_STYLES = {
            "0. Ванильный меч",
            "1. Солнечный Клинок",
            "2. Кибер-Катана",
            "3. Коса Жнеца",
            "4. Неоновый Меч",
            "5. Императорский Меч",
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

    /**
     * Применяет 3D-трансформации руки как в моде Punchy (позиция, масштаб, сочный взмах).
     */
    public static void applyPunchyHandTransform(MatrixStack matrices, Arm arm, float swingProgress) {
        VisualConfig cfg = VisualConfig.INSTANCE;
        if (!cfg.punchyHandsEnabled) return;

        int side = (arm == Arm.RIGHT) ? 1 : -1;
        matrices.translate(side * cfg.handOffsetX, cfg.handOffsetY, cfg.handOffsetZ);
        matrices.scale(cfg.handScale, cfg.handScale, cfg.handScale);

        if (swingProgress > 0.0f) {
            float sin1 = MathHelper.sin(swingProgress * MathHelper.PI);
            float sin2 = MathHelper.sin(MathHelper.sqrt(swingProgress) * MathHelper.PI);
            matrices.translate(side * -0.14f * sin2, 0.08f * sin1, -0.18f * sin2);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * -38.0f * sin2));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-55.0f * sin2));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 22.0f * sin1));
        }
    }

    /**
     * Проверяет, нужно ли заменить ванильный предмет в руке на кастомную 3D-модель Меча или Булавы.
     */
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
        matrices.translate(side * 0.48f, -0.46f, -0.72f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * -12.0f));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-24.0f));

        if (stack.isIn(ItemTags.SWORDS) && cfg.customSwordStyle > 0) {
            drawCustomSword3D(matrices, consumers, cfg.customSwordStyle);
        } else if (stack.isOf(Items.MACE) && cfg.customMaceStyle > 0) {
            drawCustomMace3D(matrices, consumers, cfg.customMaceStyle);
        }

        matrices.pop();
    }

    private static void drawCustomSword3D(MatrixStack matrices, VertexConsumerProvider consumers, int style) {
        int bladeCol = switch (style) {
            case 2 -> 0xFFCFD8DC; // Катана
            case 3 -> 0xFF9C27B0; // Коса
            case 4 -> 0xFF00E5FF; // Неон
            case 5 -> 0xFFFFD700; // Императорский
            case 6 -> 0xFF80DEEA; // Кристальный
            default -> 0xFFFF9E00; // Солнечный клинок
        };
        int coreCol = (style == 3) ? 0xFF1A0026 : 0xFFFFFFFF;
        int hiltCol = 0xFF262936;

        // Рукоять и навершие
        drawBox(matrices, consumers, 0.0f, -0.14f, 0.0f, 0.022f, 0.14f, 0.022f, hiltCol);
        drawBox(matrices, consumers, 0.0f, -0.29f, 0.0f, 0.036f, 0.025f, 0.036f, bladeCol);
        // Гарда
        drawBox(matrices, consumers, 0.0f, 0.01f, 0.0f, 0.13f, 0.024f, 0.035f, bladeCol);

        if (style == 3) {
            // 3. Коса Жнеца (длинное древко + изогнутое лезвие сверху)
            drawBox(matrices, consumers, 0.0f, 0.45f, 0.0f, 0.018f, 0.55f, 0.018f, hiltCol);
            drawBox(matrices, consumers, 0.0f, 0.92f, -0.22f, 0.012f, 0.055f, 0.28f, bladeCol);
            drawBox(matrices, consumers, 0.0f, 0.85f, -0.46f, 0.010f, 0.045f, 0.12f, coreCol);
        } else if (style == 2) {
            // 2. Тонкая длинная Катана
            drawBox(matrices, consumers, 0.0f, 0.52f, 0.0f, 0.012f, 0.50f, 0.028f, bladeCol);
            drawBox(matrices, consumers, 0.0f, 0.52f, -0.012f, 0.013f, 0.50f, 0.010f, coreCol);
        } else {
            // Широкий 3D-клинок со светящимся сердечником
            drawBox(matrices, consumers, 0.0f, 0.45f, 0.0f, 0.018f, 0.43f, 0.048f, bladeCol);
            drawBox(matrices, consumers, 0.0f, 0.45f, 0.0f, 0.021f, 0.38f, 0.018f, coreCol);
            // Остриё клинка
            drawBox(matrices, consumers, 0.0f, 0.92f, 0.0f, 0.014f, 0.05f, 0.026f, bladeCol);
        }
    }

    private static void drawCustomMace3D(MatrixStack matrices, VertexConsumerProvider consumers, int style) {
        int headCol = switch (style) {
            case 2 -> 0xFF78909C; // Молот Тора
            case 3 -> 0xFF00E5FF; // Кристальная булава
            case 4 -> 0xFFD500F9; // Неоновый крушитель
            case 5 -> 0xFFFF3D00; // Огненная палица
            default -> 0xFFFFB300; // Солнечная булава
        };
        int glowCol = (style == 2) ? 0xFF00E5FF : 0xFFFFF59D;

        // Длинная усиленная рукоять
        drawBox(matrices, consumers, 0.0f, 0.15f, 0.0f, 0.024f, 0.38f, 0.024f, 0xFF21242E);

        if (style == 2) {
            // Молот Тора (Мьёльнир)
            drawBox(matrices, consumers, 0.0f, 0.58f, 0.0f, 0.13f, 0.12f, 0.22f, headCol);
            drawBox(matrices, consumers, 0.0f, 0.58f, 0.0f, 0.135f, 0.03f, 0.16f, glowCol);
        } else {
            // Тяжёлая шипастая булава со светящимся ядром
            drawBox(matrices, consumers, 0.0f, 0.60f, 0.0f, 0.14f, 0.14f, 0.14f, headCol);
            drawBox(matrices, consumers, 0.0f, 0.60f, 0.0f, 0.155f, 0.06f, 0.06f, glowCol);
            drawBox(matrices, consumers, 0.0f, 0.60f, 0.0f, 0.06f, 0.06f, 0.155f, glowCol);
            drawBox(matrices, consumers, 0.0f, 0.76f, 0.0f, 0.05f, 0.04f, 0.05f, glowCol);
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
