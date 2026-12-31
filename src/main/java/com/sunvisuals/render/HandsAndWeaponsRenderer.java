package com.sunvisuals.render;

import com.sunvisuals.core.VisualConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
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

    private static float lastYaw = 0.0f;
    private static float lastPitch = 0.0f;
    private static float swayYaw = 0.0f;
    private static float swayPitch = 0.0f;
    private static boolean swayInitialized = false;

    private static void updateCameraSway() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.player == null) return;
        AbstractClientPlayerEntity player = mc.player;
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

    public static void applyPunchyHandTransform(MatrixStack matrices, Arm arm, float swingProgress) {
        VisualConfig cfg = VisualConfig.INSTANCE;
        int side = (arm == Arm.RIGHT) ? 1 : -1;

        if (arm == Arm.RIGHT) {
            updateCameraSway();
        }

        matrices.translate(
                side * cfg.viewModelOffsetX,
                cfg.viewModelOffsetY,
                cfg.viewModelOffsetZ
        );

        MinecraftClient mc = MinecraftClient.getInstance();
        if (cfg.handCameraSway) {
            float velY = (mc != null && mc.player != null)
                    ? MathHelper.clamp((float) mc.player.getVelocity().y * 0.08f, -0.06f, 0.06f)
                    : 0.0f;
            matrices.translate(swayYaw * 0.004f, swayPitch * 0.004f - velY, 0.0f);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(swayYaw * 0.9f));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(swayPitch * 0.8f));
        }

        if (cfg.punchyHandsEnabled && cfg.hmiHandWithItems && mc != null && mc.player != null) {
            ItemStack held = (arm == mc.player.getMainArm()) ? mc.player.getMainHandStack() : mc.player.getOffHandStack();
            if (!held.isEmpty()) {
                renderHmi3DArmHoldingItem(matrices, mc.player, arm, cfg);
            }
        }

        if (!cfg.punchyHandsEnabled) return;

        float stiff = cfg.punchySpringStiffness;
        float impact = MathHelper.sin(MathHelper.sqrt(swingProgress) * MathHelper.PI);
        float recoil = MathHelper.sin(swingProgress * MathHelper.TAU) * 0.18f * stiff;

        switch (cfg.swingAnimationMode) {
            case 2 -> {
                matrices.translate(-side * impact * 0.22f, -impact * 0.12f, -impact * 0.20f);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * impact * 32.0f));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * -impact * 38.0f));
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-impact * 32.0f + recoil * 35.0f));
            }
            case 3 -> {
                float spin = swingProgress * 360.0f;
                matrices.translate(0.0f, impact * 0.06f, -impact * 0.28f);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-spin));
            }
            case 4 -> {
                matrices.translate(0.0f, impact * 0.14f - swingProgress * 0.18f, -impact * 0.30f);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-impact * 68.0f));
            }
            default -> {
                matrices.translate(-side * impact * 0.18f, impact * 0.06f + recoil * 0.12f, -impact * 0.36f);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * -impact * 18.0f));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * -impact * 22.0f));
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-impact * 42.0f + recoil * 48.0f));
            }
        }
    }

    private static void renderHmi3DArmHoldingItem(MatrixStack matrices, AbstractClientPlayerEntity player, Arm arm, VisualConfig cfg) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.getBufferBuilders() == null) return;
        int side = (arm == Arm.RIGHT) ? 1 : -1;

        matrices.push();
        matrices.translate(side * 0.56f, -0.66f, -0.68f);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-54.0f));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * 18.0f));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * -10.0f));

        Identifier skinTex = player.getSkin().body().texturePath();
        VertexConsumerProvider.Immediate immediate = mc.getBufferBuilders().getEntityVertexConsumers();
        VertexConsumer skinVc = immediate.getBuffer(RenderLayers.entityTranslucent(skinTex));
        Matrix4f mat = matrices.peek().getPositionMatrix();

        float w = 0.095f;
        float len = 0.54f;
        int light = 0xF000F0;

        drawSkinBox(skinVc, mat, -w, 0.0f, -w, w, len, w, 0.6875f, 0.3125f, 0.75f, 0.50f, light);
        if (!cfg.punchyHideSleeve) {
            float sw = w + 0.012f;
            drawSkinBox(skinVc, mat, -sw, 0.0f, -sw, sw, len * 0.60f, sw, 0.6875f, 0.5625f, 0.75f, 0.75f, light);
        }
        matrices.pop();
    }

    public static boolean shouldRenderCustomWeapon(ItemStack item) {
        return false;
    }

    public static void renderCustomWeapon(MatrixStack matrices, VertexConsumerProvider consumers, ItemStack item, Arm arm, float swingProgress) {
    }

    public static void renderWeaponCardPreview(MatrixStack matrices, VertexConsumerProvider consumers, boolean isMace, int style) {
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
}
