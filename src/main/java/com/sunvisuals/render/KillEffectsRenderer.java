package com.sunvisuals.render;

import com.sunvisuals.core.VisualConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.entity.state.WardenEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class KillEffectsRenderer {

    public static final String[] EFFECT_NAMES = {
            "1. Lightning Strike",
            "2. Soul Ascension",
            "3. Black Hole",
            "4. Tornado Vortex",
            "5. Orbital Laser",
            "6. Blood Explosion",
            "7. Ice Prison",
            "8. Fire Pillar",
            "9. Ender Rift",
            "10. Phantom Wraith",
            "11. Chain Shock",
            "12. Sakura Petals",
            "13. Crystal Shatter",
            "14. Sonic Pulse",
            "15. Meteor Impact",
            "16. Warden Abduction"
    };

    private static final List<ActiveKillEffect> ACTIVE_EFFECTS = new ArrayList<>();
    private static final Random RANDOM = new Random();

    private static WardenEntity dummyWarden = null;
    private static WardenEntityRenderState wardenState = null;

    public static class ActiveKillEffect {
        public final Vec3d pos;
        public final int effectId;
        public final long startTimeMs;
        public final long durationMs;
        public final float yaw;
        public int lastParticleTick = -1;

        public ActiveKillEffect(Vec3d pos, int effectId, float yaw) {
            this.pos = pos;
            this.effectId = MathHelper.clamp(effectId, 1, 16);
            this.startTimeMs = System.currentTimeMillis();
            this.durationMs = (this.effectId == 16) ? 3200L : 1800L;
            this.yaw = yaw;
        }

        public float getProgress() {
            return MathHelper.clamp((System.currentTimeMillis() - startTimeMs) / (float) durationMs, 0.0f, 1.0f);
        }

        public boolean isFinished() {
            return System.currentTimeMillis() - startTimeMs >= durationMs;
        }
    }

    public static void spawn(Vec3d pos, float targetYaw) {
        if (!VisualConfig.INSTANCE.killEffectsEnabled) return;
        ACTIVE_EFFECTS.add(new ActiveKillEffect(pos, VisualConfig.INSTANCE.killEffectId, targetYaw));
    }

    public static void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d cameraPos) {
        if (!VisualConfig.INSTANCE.killEffectsEnabled || ACTIVE_EFFECTS.isEmpty()) return;

        Iterator<ActiveKillEffect> it = ACTIVE_EFFECTS.iterator();
        while (it.hasNext()) {
            ActiveKillEffect effect = it.next();
            if (effect.isFinished()) {
                it.remove();
                continue;
            }

            matrices.push();
            matrices.translate(
                    effect.pos.x - cameraPos.x,
                    effect.pos.y - cameraPos.y,
                    effect.pos.z - cameraPos.z
            );
            renderSingleEffect(matrices, consumers, effect.effectId, effect.getProgress(), effect.yaw, false, effect);
            matrices.pop();
        }
    }

    public static void renderGuiPreview(MatrixStack matrices, VertexConsumerProvider consumers, int effectId, float cycleProgress) {
        renderSingleEffect(matrices, consumers, MathHelper.clamp(effectId, 1, 16), cycleProgress, 180.0f, true, null);
    }

    public static void renderSingleEffect(MatrixStack matrices, VertexConsumerProvider consumers, int id, float progress, float yaw, boolean isGuiPreview, ActiveKillEffect worldEffect) {
        float scale = VisualConfig.INSTANCE.killEffectScale;
        int baseColor = VisualConfig.INSTANCE.killEffectColor;

        matrices.push();
        matrices.scale(scale, scale, scale);

        switch (id) {
            case 1 -> renderLightning(matrices, consumers, progress, baseColor);
            case 2 -> renderSoulAscension(matrices, consumers, progress, baseColor);
            case 3 -> renderBlackHole(matrices, consumers, progress);
            case 4 -> renderTornado(matrices, consumers, progress, baseColor);
            case 5 -> renderOrbitalLaser(matrices, consumers, progress, baseColor);
            case 6 -> renderBurstSpheres(matrices, consumers, progress, 0xFFD91E18, 18);
            case 7 -> renderPrismPillar(matrices, consumers, progress, 0xFF66E0FF, 1.4f, 2.2f);
            case 8 -> renderFirePillar(matrices, consumers, progress);
            case 9 -> renderEnderRift(matrices, consumers, progress);
            case 10 -> renderPhantomWraith(matrices, consumers, progress);
            case 11 -> renderChainShock(matrices, consumers, progress, baseColor);
            case 12 -> renderSpiralPetals(matrices, consumers, progress, 0xFFFF9ECD);
            case 13 -> renderBurstSpheres(matrices, consumers, progress, 0xFF7DF9FF, 24);
            case 14 -> renderSonicPulse(matrices, consumers, progress);
            case 15 -> renderMeteorImpact(matrices, consumers, progress);
            case 16 -> renderWardenAbduction(matrices, consumers, progress, yaw, isGuiPreview, worldEffect);
        }

        matrices.pop();
    }

    private static void renderWardenAbduction(MatrixStack matrices, VertexConsumerProvider consumers, float progress, float yaw, boolean isGuiPreview, ActiveKillEffect worldEffect) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.world == null) return;

        float emergeY;
        float bodyPitch = 0.0f;
        float victimOffsetY = 0.0f;

        if (progress < 0.35f) {
            float t = smoothstep(progress / 0.35f);
            emergeY = MathHelper.lerp(t, -2.9f, 0.0f);
            bodyPitch = MathHelper.lerp(t, 28.0f, 0.0f);
        } else if (progress < 0.55f) {
            float t = (progress - 0.35f) / 0.20f;
            emergeY = 0.0f;
            bodyPitch = MathHelper.sin(t * MathHelper.PI) * 18.0f;
        } else {
            float t = smoothstep((progress - 0.55f) / 0.45f);
            emergeY = MathHelper.lerp(t, 0.0f, -3.1f);
            victimOffsetY = MathHelper.lerp(t, 0.0f, -2.4f);
            bodyPitch = MathHelper.lerp(t, 0.0f, -20.0f);
        }

        if (!isGuiPreview && worldEffect != null) {
            int currentTick = (int) (progress * 64);
            if (currentTick != worldEffect.lastParticleTick) {
                worldEffect.lastParticleTick = currentTick;
                for (int i = 0; i < 4; i++) {
                    double ox = (RANDOM.nextDouble() - 0.5) * 1.6;
                    double oz = (RANDOM.nextDouble() - 0.5) * 1.6;
                    client.world.addParticleClient(
                            ParticleTypes.SCULK_SOUL,
                            worldEffect.pos.x + ox,
                            worldEffect.pos.y + 0.15,
                            worldEffect.pos.z + oz,
                            0.0, 0.06, 0.0
                    );
                }
            }
        }

        float riftRadius = (progress < 0.2f)
                ? smoothstep(progress / 0.2f) * 1.35f
                : (progress > 0.85f ? smoothstep((1.0f - progress) / 0.15f) * 1.35f : 1.35f);
        drawGlowingRing(matrices, consumers, 0.02f, riftRadius, 0.22f, 0xFF051821, 0xFF00D4E6);

        // Силуэт Вардена + скалк-захват, который вылезает и утаскивает игрока
        matrices.push();
        matrices.translate(0.0f, emergeY, -0.55f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(bodyPitch));
        // Тело Вардена
        drawPrismBox(matrices, consumers, 0.0f, 1.35f, 0.0f, 0.52f, 0.75f, 0.32f, 0xFF061E29);
        // Голова и рога Вардена
        drawPrismBox(matrices, consumers, 0.0f, 2.35f, 0.0f, 0.42f, 0.35f, 0.32f, 0xFF092A38);
        drawPrismBox(matrices, consumers, -0.55f, 2.55f, 0.0f, 0.16f, 0.30f, 0.08f, 0xFF00E5FF);
        drawPrismBox(matrices, consumers, 0.55f, 2.55f, 0.0f, 0.16f, 0.30f, 0.08f, 0xFF00E5FF);
        // Светящееся скалк-сердце в груди
        drawPrismBox(matrices, consumers, 0.0f, 1.45f, 0.33f, 0.24f, 0.28f, 0.03f, 0xFF00F0FF);
        // Длинные руки, тянущиеся к жертве
        drawPrismBox(matrices, consumers, -0.68f, 1.25f, 0.35f, 0.16f, 0.75f, 0.18f, 0xFF072330);
        drawPrismBox(matrices, consumers, 0.68f, 1.25f, 0.35f, 0.16f, 0.75f, 0.18f, 0xFF072330);
        matrices.pop();

        if (progress >= 0.35f) {
            float alpha = 1.0f - smoothstep((progress - 0.55f) / 0.45f);
            int ghostCol = ((int) (alpha * 180) << 24) | 0x00E5FF;
            drawPrismBox(matrices, consumers, 0.0f, 0.9f + victimOffsetY, 0.0f, 0.32f, 0.9f, 0.22f, ghostCol);
        }
    }

    private static void renderLightning(MatrixStack matrices, VertexConsumerProvider consumers, float p, int color) {
        float alpha = 1.0f - p;
        int col = withAlpha(color, alpha);
        float y = 0.0f, x = 0.0f, z = 0.0f;
        for (int i = 0; i < 8; i++) {
            float nextY = y + 1.1f;
            float nextX = MathHelper.sin(i * 2.1f + p * 12.0f) * 0.35f;
            float nextZ = MathHelper.cos(i * 1.7f + p * 12.0f) * 0.35f;
            drawBeam(matrices, consumers, x, y, z, nextX, nextY, nextZ, 0.08f * (1.0f - p * 0.5f), col);
            x = nextX; y = nextY; z = nextZ;
        }
        drawGlowingRing(matrices, consumers, 0.05f, p * 2.5f, 0.12f, col, withAlpha(0xFFFFFFFF, alpha));
    }

private static void renderSoulAscension(MatrixStack matrices, VertexConsumerProvider consumers, float p, int color) {
float alpha = 1.0f - p;
for (int i = 0; i < 6; i++) {
float angle = p * 8.0f + i * (MathHelper.TAU / 6.0f);
float r = 0.45f + p * 0.3f;
float y = p * 3.2f + (i % 3) * 0.25f;
drawPrismBox(matrices, consumers, MathHelper.cos(angle) * r, y, MathHelper.sin(angle) * r, 0.14f, 0.14f, 0.14f, withAlpha(color, alpha));
}
}
private static void renderBlackHole(MatrixStack matrices, VertexConsumerProvider consumers, float p) {
float scale = (p < 0.7f) ? smoothstep(p / 0.7f) : (1.0f - (p - 0.7f) / 0.3f);
matrices.push();
matrices.translate(0.0f, 1.2f, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(p * 540.0f));
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(25.0f));
drawPrismBox(matrices, consumers, 0.0f, 0.0f, 0.0f, 0.45f * scale, 0.45f * scale, 0.45f * scale, 0xFF050508);
drawGlowingRing(matrices, consumers, 0.0f, 1.3f * scale, 0.25f * scale, 0xFF7B2CBF, 0xFFFF9E00);
matrices.pop();
}
private static void renderTornado(MatrixStack matrices, VertexConsumerProvider consumers, float p, int color) {
float alpha = 1.0f - p;
for (int i = 0; i < 10; i++) {
float h = (i / 10.0f) * 3.0f;
float r = 0.25f + (i / 10.0f) * 0.95f;
float angle = p * 18.0f + i * 0.9f;
drawPrismBox(matrices, consumers, MathHelper.cos(angle) * r, h, MathHelper.sin(angle) * r, 0.18f, 0.1f, 0.18f, withAlpha(color, alpha));
}
}
private static void renderOrbitalLaser(MatrixStack matrices, VertexConsumerProvider consumers, float p, int color) {
float width = (1.0f - p) * 0.55f;
drawPrismBox(matrices, consumers, 0.0f, 6.0f, 0.0f, width, 6.0f, width, withAlpha(color, 0.85f * (1.0f - p)));
drawPrismBox(matrices, consumers, 0.0f, 6.0f, 0.0f, width * 0.45f, 6.0f, width * 0.45f, withAlpha(0xFFFFFFFF, 1.0f - p));
drawGlowingRing(matrices, consumers, 0.05f, p * 3.2f, 0.18f, withAlpha(color, 1.0f - p), 0x00000000);
}
private static void renderBurstSpheres(MatrixStack matrices, VertexConsumerProvider consumers, float p, int color, int count) {
float alpha = 1.0f - p;
for (int i = 0; i < count; i++) {
float theta = (i * 2.39996f);
float yDir = 1.0f - (i / (float) (count - 1)) * 2.0f;
float radiusAtY = MathHelper.sqrt(Math.max(0.0f, 1.0f - yDir * yDir));
float dist = p * 2.4f;
float x = MathHelper.cos(theta) * radiusAtY * dist;
float y = 1.0f + yDir * dist - (p * p * 1.1f);
float z = MathHelper.sin(theta) * radiusAtY * dist;
drawPrismBox(matrices, consumers, x, Math.max(0.05f, y), z, 0.12f * (1.0f - p * 0.5f), 0.12f * (1.0f - p * 0.5f), 0.12f * (1.0f - p * 0.5f), withAlpha(color, alpha));
}
}
private static void renderPrismPillar(MatrixStack matrices, VertexConsumerProvider consumers, float p, int color, float radius, float height) {
float alpha = (p < 0.7f) ? 0.75f : (1.0f - (p - 0.7f) / 0.3f) * 0.75f;
drawPrismBox(matrices, consumers, 0.0f, height * 0.5f, 0.0f, radius * 0.5f, height * 0.5f, radius * 0.5f, withAlpha(color, alpha));
}
private static void renderFirePillar(MatrixStack matrices, VertexConsumerProvider consumers, float p) {
float alpha = 1.0f - p;
for (int i = 0; i < 12; i++) {
float angle = i * 0.52f + p * 10.0f;
float r = 0.5f * (1.0f - p * 0.4f);
float y = ((p * 2.5f + i * 0.25f) % 2.8f);
int col = (i % 2 == 0) ? 0xFFFF6D00 : 0xFFFFD600;
drawPrismBox(matrices, consumers, MathHelper.cos(angle) * r, y, MathHelper.sin(angle) * r, 0.16f, 0.24f, 0.16f, withAlpha(col, alpha));
}
}
private static void renderEnderRift(MatrixStack matrices, VertexConsumerProvider consumers, float p) {
float scale = MathHelper.sin(p * MathHelper.PI);
matrices.push();
matrices.translate(0.0f, 1.1f, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(p * 360.0f));
drawPrismBox(matrices, consumers, 0.0f, 0.0f, 0.0f, 0.08f, 1.1f * scale, 0.65f * scale, 0xDD9D4EDD);
drawPrismBox(matrices, consumers, 0.0f, 0.0f, 0.0f, 0.04f, 0.9f * scale, 0.35f * scale, 0xFF10002B);
matrices.pop();
}
private static void renderPhantomWraith(MatrixStack matrices, VertexConsumerProvider consumers, float p) {
float alpha = 1.0f - p;
float y = 0.6f + p * 2.6f;
matrices.push();
matrices.translate(MathHelper.sin(p * 10.0f) * 0.3f, y, MathHelper.cos(p * 10.0f) * 0.3f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(p * 420.0f));
drawPrismBox(matrices, consumers, 0.0f, 0.0f, 0.0f, 0.35f, 0.45f, 0.25f, withAlpha(0xFF48CAE4, alpha * 0.7f));
matrices.pop();
}
private static void renderChainShock(MatrixStack matrices, VertexConsumerProvider consumers, float p, int color) {
float alpha = 1.0f - p;
for (int b = 0; b < 4; b++) {
float baseAngle = b * MathHelper.HALF_PI + p * 3.0f;
float px = 0.0f, py = 0.8f, pz = 0.0f;
for (int s = 1; s <= 4; s++) {
float dist = s * 0.55f * p * 1.5f;
float nx = MathHelper.cos(baseAngle + (s % 2 == 0 ? 0.3f : -0.3f)) * dist;
float ny = 0.8f + MathHelper.sin(s * 1.5f) * 0.35f;
float nz = MathHelper.sin(baseAngle + (s % 2 == 0 ? 0.3f : -0.3f)) * dist;
drawBeam(matrices, consumers, px, py, pz, nx, ny, nz, 0.05f, withAlpha(color, alpha));
px = nx; py = ny; pz = nz;
}
}
}
private static void renderSpiralPetals(MatrixStack matrices, VertexConsumerProvider consumers, float p, int color) {
float alpha = 1.0f - p;
for (int i = 0; i < 14; i++) {
float angle = i * 0.8f + p * 7.0f;
float r = 0.4f + (i % 4) * 0.25f + p * 0.6f;
float y = 2.4f * (1.0f - p) + (i % 5) * 0.15f;
drawPrismBox(matrices, consumers, MathHelper.cos(angle) * r, y, MathHelper.sin(angle) * r, 0.11f, 0.03f, 0.08f, withAlpha(color, alpha));
}
}
private static void renderSonicPulse(MatrixStack matrices, VertexConsumerProvider consumers, float p) {
float alpha = 1.0f - p;
for (int ring = 0; ring < 3; ring++) {
float rp = MathHelper.clamp(p * 1.3f - ring * 0.15f, 0.0f, 1.0f);
if (rp > 0.0f) {
drawGlowingRing(matrices, consumers, 0.9f, rp * 2.6f, 0.12f, withAlpha(0xFF00B4D8, alpha), withAlpha(0xFF90E0EF, alpha));
}
}
}
private static void renderMeteorImpact(MatrixStack matrices, VertexConsumerProvider consumers, float p) {
if (p < 0.45f) {
float fall = p / 0.45f;
float y = MathHelper.lerp(fall, 7.0f, 0.4f);
float x = MathHelper.lerp(fall, 2.5f, 0.0f);
drawPrismBox(matrices, consumers, x, y, 0.0f, 0.45f, 0.45f, 0.45f, 0xFFFF5400);
} else {
float boom = (p - 0.45f) / 0.55f;
renderBurstSpheres(matrices, consumers, boom, 0xFFFF6D00, 20);
drawGlowingRing(matrices, consumers, 0.05f, boom * 3.4f, 0.22f, withAlpha(0xFFFF9E00, 1.0f - boom), 0x00000000);
}
}
private static void drawGlowingRing(MatrixStack matrices, VertexConsumerProvider consumers, float y, float radius, float thickness, int innerCol, int outerCol) {
if (radius <= 0.01f) return;
VertexConsumer vc = consumers.getBuffer(RenderLayers.debugQuads());
Matrix4f mat = matrices.peek().getPositionMatrix();
int segments = 32;
float rIn = Math.max(0.0f, radius - thickness);
float rOut = radius;
for (int i = 0; i < segments; i++) {
float a1 = (i / (float) segments) * MathHelper.TAU;
float a2 = ((i + 1) / (float) segments) * MathHelper.TAU;
float c1 = MathHelper.cos(a1), s1 = MathHelper.sin(a1);
float c2 = MathHelper.cos(a2), s2 = MathHelper.sin(a2);
putVertex(vc, mat, c1 * rIn, y, s1 * rIn, innerCol);
putVertex(vc, mat, c1 * rOut, y, s1 * rOut, outerCol);
putVertex(vc, mat, c2 * rOut, y, s2 * rOut, outerCol);
putVertex(vc, mat, c2 * rIn, y, s2 * rIn, innerCol);
}
}
private static void drawBeam(MatrixStack matrices, VertexConsumerProvider consumers, float x1, float y1, float z1, float x2, float y2, float z2, float halfW, int color) {
VertexConsumer vc = consumers.getBuffer(RenderLayers.debugQuads());
Matrix4f mat = matrices.peek().getPositionMatrix();
putVertex(vc, mat, x1 - halfW, y1, z1, color);
putVertex(vc, mat, x1 + halfW, y1, z1, color);
putVertex(vc, mat, x2 + halfW, y2, z2, color);
putVertex(vc, mat, x2 - halfW, y2, z2, color);
putVertex(vc, mat, x1, y1, z1 - halfW, color);
putVertex(vc, mat, x1, y1, z1 + halfW, color);
putVertex(vc, mat, x2, y2, z2 + halfW, color);
putVertex(vc, mat, x2, y2, z2 - halfW, color);
}
private static void drawPrismBox(MatrixStack matrices, VertexConsumerProvider consumers, float cx, float cy, float cz, float hx, float hy, float hz, int color) {
VertexConsumer vc = consumers.getBuffer(RenderLayers.debugQuads());
Matrix4f mat = matrices.peek().getPositionMatrix();
float x0 = cx - hx, x1 = cx + hx;
float y0 = cy - hy, y1 = cy + hy;
float z0 = cz - hz, z1 = cz + hz;
putVertex(vc, mat, x0, y1, z0, color); putVertex(vc, mat, x0, y1, z1, color); putVertex(vc, mat, x1, y1, z1, color); putVertex(vc, mat, x1, y1, z0, color);
putVertex(vc, mat, x0, y0, z0, color); putVertex(vc, mat, x1, y0, z0, color); putVertex(vc, mat, x1, y0, z1, color); putVertex(vc, mat, x0, y0, z1, color);
putVertex(vc, mat, x0, y0, z1, color); putVertex(vc, mat, x1, y0, z1, color); putVertex(vc, mat, x1, y1, z1, color); putVertex(vc, mat, x0, y1, z1, color);
putVertex(vc, mat, x1, y0, z0, color); putVertex(vc, mat, x0, y0, z0, color); putVertex(vc, mat, x0, y1, z0, color); putVertex(vc, mat, x1, y1, z0, color);
putVertex(vc, mat, x0, y0, z0, color); putVertex(vc, mat, x0, y0, z1, color); putVertex(vc, mat, x0, y1, z1, color); putVertex(vc, mat, x0, y1, z0, color);
putVertex(vc, mat, x1, y0, z1, color); putVertex(vc, mat, x1, y0, z0, color); putVertex(vc, mat, x1, y1, z0, color); putVertex(vc, mat, x1, y1, z1, color);
}
private static void putVertex(VertexConsumer vc, Matrix4f mat, float x, float y, float z, int argb) {
vc.vertex(mat, x, y, z).color((argb >>> 16) & 0xFF, (argb >>> 8) & 0xFF, argb & 0xFF, (argb >>> 24) & 0xFF);
}
private static int withAlpha(int argb, float alpha) {
int a = MathHelper.clamp((int) (alpha * 255.0f), 0, 255);
return (a << 24) | (argb & 0x00FFFFFF);
}
private static float smoothstep(float t) {
t = MathHelper.clamp(t, 0.0f, 1.0f);
return t * t * (3.0f - 2.0f * t);
}
}
