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
