package com.sunvisuals.render;

import com.sunvisuals.core.VisualConfig;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class CosmeticsRenderer {

    private static final Int2ObjectOpenHashMap<PlayerAnimState> ANIM_STATES = new Int2ObjectOpenHashMap<>();

    private static class PlayerAnimState {
        float currentFlapSpeed = 2.2f;
        float currentSpread = 0.35f;
        float capeAngle = 0.08f;
        long lastUpdateNs = System.nanoTime();
    }

    /**
     * Вызывать внутри PlayerEntityRenderer / FeatureRenderer после синхронизации углов модели!
     * Жёстко привязывает косметику к костям body и head, поэтому она не крутится независимо от игрока.
     */
    public static void renderOnPlayer(MatrixStack matrices, VertexConsumerProvider consumers, PlayerEntityRenderState state, PlayerEntityModel model, AbstractClientPlayerEntity player) {
        VisualConfig cfg = VisualConfig.INSTANCE;
        if (!cfg.wingsEnabled && !cfg.haloEnabled && !cfg.hatEnabled && !cfg.capeEnabled) return;

        int entityId = (player != null) ? player.getId() : 0;
        PlayerAnimState anim = ANIM_STATES.computeIfAbsent(entityId, id -> new PlayerAnimState());

        long now = System.nanoTime();
        float dt = MathHelper.clamp((now - anim.lastUpdateNs) / 1_000_000_000.0f, 0.0f, 0.1f);
        anim.lastUpdateNs = now;

        // Определяем целевое состояние (полёт / бег / покой) и плавно интерполируем (AnimBlender)
        boolean isFlying = state.gliding || (player != null && player.getAbilities().flying);
        boolean isMoving = state.limbAmplitudeMultiplier > 0.15f;

        float targetSpeed = isFlying ? 7.5f : (isMoving ? 4.2f : 2.0f);
        float targetSpread = isFlying ? 0.85f : (isMoving ? 0.52f : 0.32f);
        float targetCape = isFlying ? 1.15f : (isMoving ? 0.48f : 0.08f);

        float blend = smoothstep(MathHelper.clamp(dt / 0.22f, 0.0f, 1.0f));
        anim.currentFlapSpeed = MathHelper.lerp(blend, anim.currentFlapSpeed, targetSpeed);
        anim.currentSpread = MathHelper.lerp(blend, anim.currentSpread, targetSpread);
        anim.capeAngle = MathHelper.lerp(blend, anim.capeAngle, targetCape);

        float timeSec = (System.currentTimeMillis() % 100_000L) / 1000.0f;

        // =====================================================================
        // 1. КОСМЕТИКА НА СПИНЕ (КРЫЛЬЯ И ТКАНЕВЫЙ ПЛАЩ) — ПРИВЯЗКА К КОСТИ BODY
        // =====================================================================
        if (cfg.wingsEnabled || cfg.capeEnabled) {
            matrices.push();
            // Применяем трансформацию кости тела (учитывает приседание, наклоны и поворот корпуса)
            model.body.applyTransform(matrices);

            if (cfg.wingsEnabled) {
                renderWings(matrices, consumers, timeSec, anim, cfg);
            }
            if (cfg.capeEnabled && !state.capeVisible) {
                renderClothCape(matrices, consumers, timeSec, anim, cfg);
            }
            matrices.pop();
        }

        // =====================================================================
        // 2. КОСМЕТИКА НА ГОЛОВЕ (НИМБ И ШАПКА) — ПРИВЯЗКА К КОСТИ HEAD
        // =====================================================================
        if (cfg.haloEnabled || cfg.hatEnabled) {
            matrices.push();
            // Применяем трансформацию кости головы (повторяет повороты головы yaw/pitch и приседание)
            model.head.applyTransform(matrices);

            // Авто-подгонка под шлем (идея из CosmeticHeadwearFit)
            if (cfg.autoFitHelmet && hasHelmetEquipped(state.equippedHeadStack)) {
                matrices.translate(0.0f, -0.25f, 0.0f);
                matrices.scale(1.27f, 1.27f, 1.27f);
                matrices.translate(0.0f, 0.25f, 0.0f);
            }

            if (cfg.haloEnabled) {
                renderHalo(matrices, consumers, timeSec, cfg.haloColor);
            }
            if (cfg.hatEnabled) {
                renderSunCrownHat(matrices, consumers, cfg.accentColor);
            }
            matrices.pop();
        }
    }

    private static boolean hasHelmetEquipped(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        EquippableComponent eq = stack.get(DataComponentTypes.EQUIPPABLE);
        return eq != null && eq.slot() == EquipmentSlot.HEAD && eq.assetId().isPresent();
    }

    private static void renderWings(MatrixStack matrices, VertexConsumerProvider consumers, float timeSec, PlayerAnimState anim, VisualConfig cfg) {
        float scale = cfg.wingsScale;
        float flap = MathHelper.sin(timeSec * anim.currentFlapSpeed) * 0.28f;
        int c1 = cfg.wingsColorPrimary;
        int c2 = cfg.wingsColorSecondary;

        for (int side = -1; side <= 1; side += 2) {
            matrices.push();
            // Точка крепления на лопатке за спиной (+Z в локальных координатах модели игрока — это спина!)
            matrices.translate(side * 0.08f, 0.18f, 0.14f);
            matrices.scale(scale, scale, scale);

            // Разворот крыла назад и плавный взмах
            float baseYaw = side * (anim.currentSpread + flap);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotation(-baseYaw));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotation(side * -0.18f));

            // Рисуем 5 перьевых сегментов крыла с градиентом от основного цвета к вторичному
            for (int feather = 0; feather < 5; feather++) {
                float t = feather / 4.0f;
                int col = lerpColor(c1, c2, t);
                float length = 0.65f - feather * 0.07f;
                float yOff = feather * 0.11f;
                float zOff = feather * 0.03f;

                matrices.push();
                matrices.translate(side * (length * 0.5f), yOff, zOff);
                matrices.multiply(RotationAxis.POSITIVE_Z.rotation(side * (0.25f - feather * 0.14f)));
                drawBox(matrices, consumers, length * 0.5f, 0.045f, 0.015f, col);
                matrices.pop();
            }
            matrices.pop();
        }
    }

    private static void renderClothCape(MatrixStack matrices, VertexConsumerProvider consumers, float timeSec, PlayerAnimState anim, VisualConfig cfg) {
        // Сегментированный тканевый 3D-плащ из 6 узлов (идея из ClothCapeRenderer)
        int segments = 6;
        Vector3f[] nodes = new Vector3f[segments + 1];
        float segLen = 0.16f;

        nodes[0] = new Vector3f(0.0f, 0.02f, 0.135f);
        for (int i = 1; i <= segments; i++) {
            float factor = i / (float) segments;
            float wave = MathHelper.sin(timeSec * 4.5f - i * 0.75f) * 0.04f * factor;
            float angle = anim.capeAngle * (0.65f + factor * 0.5f) + wave;
            float prevY = nodes[i - 1].y;
            float prevZ = nodes[i - 1].z;
            nodes[i] = new Vector3f(
                    0.0f,
                    prevY + MathHelper.cos(angle) * segLen,
                    prevZ + MathHelper.sin(angle) * segLen
            );
        }

        VertexConsumer vc = consumers.getBuffer(RenderLayer.getDebugQuads());
        Matrix4f mat = matrices.peek().getPositionMatrix();
        float halfW = 0.28f;
        float thickness = 0.025f;

        for (int i = 0; i < segments; i++) {
            float t1 = i / (float) segments;
            float t2 = (i + 1) / (float) segments;
            int col1 = lerpColor(cfg.wingsColorPrimary, cfg.wingsColorSecondary, t1);
            int col2 = lerpColor(cfg.wingsColorPrimary, cfg.wingsColorSecondary, t2);

            Vector3f p1 = nodes[i];
            Vector3f p2 = nodes[i + 1];

            // Задняя сторона плаща
            putQuad(vc, mat,
                    -halfW, p1.y, p1.z + thickness, col1,
                    halfW, p1.y, p1.z + thickness, col1,
                    halfW, p2.y, p2.z + thickness, col2,
                    -halfW, p2.y, p2.z + thickness, col2);
            // Передняя сторона плаща
            putQuad(vc, mat,
                    halfW, p1.y, p1.z, col1,
                    -halfW, p1.y, p1.z, col1,
                    -halfW, p2.y, p2.z, col2,
                    halfW, p2.y, p2.z, col2);
        }
    }

    private static void renderHalo(MatrixStack matrices, VertexConsumerProvider consumers, float timeSec, int color) {
        matrices.push();
        // В модели игрока голова идёт от Y = -0.50 (макушка) до Y = 0.0 (подбородок), поэтому нимб ставим на -0.62
        float hover = MathHelper.sin(timeSec * 3.0f) * 0.015f;
        matrices.translate(0.0f, -0.62f + hover, 0.0f);
        // Лёгкий фиксированный наклон назад, без бешеного вращения вокруг головы
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-8.0f));

        VertexConsumer vc = consumers.getBuffer(RenderLayer.getDebugQuads());
        Matrix4f mat = matrices.peek().getPositionMatrix();
        int segs = 28;
        float rIn = 0.21f;
        float rOut = 0.26f;
        float h = 0.02f;

        for (int i = 0; i < segs; i++) {
            float a1 = (i / (float) segs) * MathHelper.TAU;
            float a2 = ((i + 1) / (float) segs) * MathHelper.TAU;
            float c1 = MathHelper.cos(a1), s1 = MathHelper.sin(a1);
float c2 = MathHelper.cos(a2), s2 = MathHelper.sin(a2);
putQuad(vc, mat, c1 * rIn, 0, s1 * rIn, color, c1 * rOut, 0, s1 * rOut, color, c2 * rOut, 0, s2 * rOut, color, c2 * rIn, 0, s2 * rIn, color);
putQuad(vc, mat, c1 * rOut, 0, s1 * rOut, color, c1 * rOut, -h, s1 * rOut, color, c2 * rOut, -h, s2 * rOut, color, c2 * rOut, 0, s2 * rOut, color);
}
matrices.pop();
}
private static void renderSunCrownHat(MatrixStack matrices, VertexConsumerProvider consumers, int accentColor) {
matrices.push();
matrices.translate(0.0f, -0.51f, 0.0f);
// Ободок короны
drawBox(matrices, consumers, 0.27f, 0.03f, 0.27f, accentColor);
// 4 солнечных зубца по сторонам
for (int i = 0; i < 4; i++) {
matrices.push();
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(i * 90.0f));
matrices.translate(0.0f, -0.06f, -0.25f);
drawBox(matrices, consumers, 0.05f, 0.05f, 0.02f, 0xFFFFEA00);
matrices.pop();
}
matrices.pop();
}
private static void drawBox(MatrixStack matrices, VertexConsumerProvider consumers, float hx, float hy, float hz, int color) {
VertexConsumer vc = consumers.getBuffer(RenderLayer.getDebugQuads());
Matrix4f mat = matrices.peek().getPositionMatrix();
putQuad(vc, mat, -hx, hy, -hz, color, -hx, hy, hz, color, hx, hy, hz, color, hx, hy, -hz, color);
putQuad(vc, mat, -hx, -hy, -hz, color, hx, -hy, -hz, color, hx, -hy, hz, color, -hx, -hy, hz, color);
putQuad(vc, mat, -hx, -hy, hz, color, hx, -hy, hz, color, hx, hy, hz, color, -hx, hy, hz, color);
putQuad(vc, mat, hx, -hy, -hz, color, -hx, -hy, -hz, color, -hx, hy, -hz, color, hx, hy, -hz, color);
putQuad(vc, mat, -hx, -hy, -hz, color, -hx, -hy, hz, color, -hx, hy, hz, color, -hx, hy, -hz, color);
putQuad(vc, mat, hx, -hy, hz, color, hx, -hy, -hz, color, hx, hy, -hz, color, hx, hy, hz, color);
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
private static float smoothstep(float t) {
t = MathHelper.clamp(t, 0.0f, 1.0f);
return t * t * (3.0f - 2.0f * t);
}
}
