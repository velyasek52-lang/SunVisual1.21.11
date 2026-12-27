package com.sunvisuals.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.sunvisuals.core.VisualConfig;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.joml.Matrix4f;

public class WorldVisualsRenderer {

    /**
     * Рендер чистого неба без полосы горизонта и белого снега на блоках без мерцания (z-fighting).
     * Вызывать в WorldRenderEvents.AFTER_ENTITIES или в миксине неба/мира.
     */
    public static void renderWorldVisuals(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d cameraPos) {
        VisualConfig cfg = VisualConfig.INSTANCE;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.world == null || client.player == null) return;

        if (cfg.cleanSkyEnabled) {
            renderCleanSkyDome(matrices, consumers, cfg.skyTopColor, cfg.skyBottomColor);
        }

        if (cfg.whiteSnowEnabled) {
            renderAntiFlickerWhiteSnow(matrices, consumers, client.world, cameraPos, cfg.snowBrightness);
        }
    }

    /**
     * Полностью перекрывает полосу горизонта плавным 3D-куполом неба.
     */
    private static void renderCleanSkyDome(MatrixStack matrices, VertexConsumerProvider consumers, int topCol, int bottomCol) {
        matrices.push();
        VertexConsumer vc = consumers.getBuffer(RenderLayer.getDebugQuads());
        Matrix4f mat = matrices.peek().getPositionMatrix();

        float r = 180.0f;
        int slices = 24;
        int stacks = 8;

        for (int stack = 0; stack < stacks; stack++) {
            // От -25 градусов ниже горизонта до +90 (зенит) — полностью закрывает линию разрыва неба
            float phi1 = MathHelper.lerp(stack / (float) stacks, -0.45f, MathHelper.HALF_PI);
            float phi2 = MathHelper.lerp((stack + 1) / (float) stacks, -0.45f, MathHelper.HALF_PI);

            float t1 = MathHelper.clamp((phi1 + 0.45f) / (MathHelper.HALF_PI + 0.45f), 0.0f, 1.0f);
            float t2 = MathHelper.clamp((phi2 + 0.45f) / (MathHelper.HALF_PI + 0.45f), 0.0f, 1.0f);

            int c1 = lerpColor(bottomCol, topCol, t1);
            int c2 = lerpColor(bottomCol, topCol, t2);

            float y1 = MathHelper.sin(phi1) * r;
            float y2 = MathHelper.sin(phi2) * r;
            float rad1 = MathHelper.cos(phi1) * r;
            float rad2 = MathHelper.cos(phi2) * r;

            for (int slice = 0; slice < slices; slice++) {
                float theta1 = (slice / (float) slices) * MathHelper.TAU;
                float theta2 = ((slice + 1) / (float) slices) * MathHelper.TAU;

                float x11 = MathHelper.cos(theta1) * rad1, z11 = MathHelper.sin(theta1) * rad1;
                float x12 = MathHelper.cos(theta2) * rad1, z12 = MathHelper.sin(theta2) * rad1;
                float x21 = MathHelper.cos(theta1) * rad2, z21 = MathHelper.sin(theta1) * rad2;
                float x22 = MathHelper.cos(theta2) * rad2, z22 = MathHelper.sin(theta2) * rad2;

                putVertex(vc, mat, x11, y1, z11, c1);
                putVertex(vc, mat, x21, y2, z21, c2);
                putVertex(vc, mat, x22, y2, z22, c2);
                putVertex(vc, mat, x12, y1, z12, c1);
            }
        }
        matrices.pop();
    }

    /**
     * Рисует чистый белый снег поверх верхних граней блоков вокруг игрока без z-fighting (мигания).
     */
    private static void renderAntiFlickerWhiteSnow(MatrixStack matrices, VertexConsumerProvider consumers, World world, Vec3d cameraPos, float brightness) {
        int bVal = MathHelper.clamp((int) (brightness * 255.0f), 180, 255);
        int snowColor = (0xEE << 24) | (bVal << 16) | (bVal << 8) | bVal;

        // Включаем polygonOffset, чтобы полигоны снега никогда не конфликтовали с текстурой блока снизу
        RenderSystem.enablePolygonOffset();
        RenderSystem.polygonOffset(-1.5f, -1.5f);

        try {
            VertexConsumer vc = consumers.getBuffer(RenderLayer.getDebugQuads());
            Matrix4f mat = matrices.peek().getPositionMatrix();

            int cx = MathHelper.floor(cameraPos.x);
            int cy = MathHelper.floor(cameraPos.y);
            int cz = MathHelper.floor(cameraPos.z);
            int radius = 14;

            BlockPos.Mutable pos = new BlockPos.Mutable();
            BlockPos.Mutable above = new BlockPos.Mutable();

            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dz * dz > radius * radius) continue;

                    for (int dy = -6; dy <= 6; dy++) {
                        pos.set(cx + dx, cy + dy, cz + dz);
                        BlockState state = world.getBlockState(pos);
                        if (state.isAir() || state.getBlock() == Blocks.WATER || state.getBlock() == Blocks.LAVA) continue;
                        if (!state.isOpaqueFullCube()) continue;

                        above.set(pos.getX(), pos.getY() + 1, pos.getZ());
                        BlockState aboveState = world.getBlockState(above);
                        if (!aboveState.isAir() && aboveState.getBlock() != Blocks.SNOW) continue;

                        // Если сверху уже лежит слой ванильного снега — поднимаем выше (0.129f), иначе +0.004f над блоком
                        float yOffset = (aboveState.getBlock() == Blocks.SNOW) ? 0.129f : 0.004f;
                        float x0 = (float) (pos.getX() - cameraPos.x);
                        float y0 = (float) (pos.getY() + 1.0 + yOffset - cameraPos.y);
                        float z0 = (float) (pos.getZ() - cameraPos.z);

                        putVertex(vc, mat, x0, y0, z0, snowColor);
                        putVertex(vc, mat, x0, y0, z0 + 1.0f, snowColor);
                        putVertex(vc, mat, x0 + 1.0f, y0, z0 + 1.0f, snowColor);
                        putVertex(vc, mat, x0 + 1.0f, y0, z0, snowColor);
                    }
                }
            }
        } finally {
            RenderSystem.polygonOffset(0.0f, 0.0f);
            RenderSystem.disablePolygonOffset();
        }
    }

    private static void putVertex(VertexConsumer vc, Matrix4f mat, float x, float y, float z, int argb) {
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
