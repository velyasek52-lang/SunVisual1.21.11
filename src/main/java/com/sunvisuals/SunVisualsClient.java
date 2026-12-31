package com.sunvisuals.render;

import com.sunvisuals.SunFont;
import com.sunvisuals.core.VisualConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class KillEffectsRenderer {

    public static final String[] EFFECT_NAMES = {
            "1. Удар Молнии",
            "2. Взрыв Сердец",
            "3. Вознесение Души",
            "4. Чёрная Дыра",
            "5. Огненный Смерч",
            "6. Ледяной Взрыв",
            "7. Неоновый Луч",
            "8. Золотой Дождь",
            "9. Теневой Разлом",
            "10. Взрыв Сакуры",
            "11. Плазменная Сфера",
            "12. Метеорит",
            "13. Изумрудный Вихрь",
            "14. Фейерверк",
            "15. Аметистовый Всплеск",
            "16. Шахед (БПЛА)",
            "17. Снежный Торнадо (Шейдер)",
            "18. Северное Сияние (Шейдер)",
            "19. Ледяные Кристаллы (Шейдер)",
            "20. Новогодний Салют (Шейдер)",
            "21. Морозная Нова (Шейдер)",
            "22. Полярная Звезда (Шейдер)"
    };

    public static final String[] DEFAULT_PHRASES = {
            "Лёгкая прогулка, {target}!",
            "Отправляйся на спавн, {target}!",
            "SunVisuals — без шансов для {target}!",
            "GG, {target}, неплохая попытка!",
            "Слишком быстро для тебя, {target}!"
    };

    private static final Identifier SMOOTH_SHAHED_TEX = Identifier.of("sunvisuals", "generated_smooth_shahed");
    private static final Identifier GLOW_ORB_TEX = Identifier.of("sunvisuals", "generated_kill_orb");
    private static final Identifier HEART_SPRITE_TEX = Identifier.of("sunvisuals", "generated_kill_heart");
    private static boolean texturesGenerated = false;

    private static final List ACTIVE_EFFECTS = new ArrayList();
    private static final Random RNG = new Random();

    private record ActiveKillEffect(Vec3d pos, int effectId, long startMs, int accentColor) {}

    private static void ensureTextures() {
        if (texturesGenerated) return;
        texturesGenerated = true;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) return;

        int sSize = 64;
        NativeImage sImg = new NativeImage(NativeImage.Format.RGBA, sSize, sSize, false);
        for (int y = 0; y != sSize; y++) {
            for (int x = 0; x != sSize; x++) {
                float grad = (x / (float) sSize) * 14.0f + MathHelper.sin(y * 0.15f) * 4.0f;
                int base = MathHelper.clamp((int) (220 + grad), 198, 245);
                sImg.setColorArgb(x, y, (0xFF << 24) | (base << 16) | ((base + 3) << 8) | Math.min(255, base + 8));
            }
        }
        client.getTextureManager().registerTexture(SMOOTH_SHAHED_TEX, new NativeImageBackedTexture(() -> "smooth_shahed_tex", sImg));

        int oSize = 64;
        NativeImage oImg = new NativeImage(NativeImage.Format.RGBA, oSize, oSize, false);
        float half = oSize * 0.5f;
        for (int y = 0; y != oSize; y++) {
            for (int x = 0; x != oSize; x++) {
                float dx = (x + 0.5f - half) / half;
                float dy = (y + 0.5f - half) / half;
                float dist = MathHelper.sqrt(dx * dx + dy * dy);
                float falloff = MathHelper.clamp(1.0f - dist, 0.0f, 1.0f);
                float glow = falloff * falloff * (1.4f - 0.4f * falloff);
                int alpha = MathHelper.clamp((int) (glow * 255.0f), 0, 255);
                oImg.setColorArgb(x, y, (alpha << 24) | 0x00FFFFFF);
            }
        }
        client.getTextureManager().registerTexture(GLOW_ORB_TEX, new NativeImageBackedTexture(() -> "kill_glow_orb", oImg));

        int hSize = 32;
        NativeImage hImg = new NativeImage(NativeImage.Format.RGBA, hSize, hSize, false);
        for (int y = 0; y != hSize; y++) {
            for (int x = 0; x != hSize; x++) {
                float nx = (x - 15.5f) / 11.5f;
                float ny = -(y - 14.5f) / 11.5f;
                float eq = (nx * nx + ny * ny - 1.0f);
                float val = eq * eq * eq - nx * nx * ny * ny * ny;
                if (val <= 0.0f) {
                    int shade = MathHelper.clamp((int) (235 - ny * 20), 190, 255);
                    hImg.setColorArgb(x, y, (0xFF << 24) | (shade << 16) | (shade << 8) | shade);
                } else {
                    hImg.setColorArgb(x, y, 0x00000000);
                }
            }
        }
        client.getTextureManager().registerTexture(HEART_SPRITE_TEX, new NativeImageBackedTexture(() -> "kill_heart_tex", hImg));
    }

    public static void spawnAt(Vec3d pos, String targetName, boolean isPlayer) {
        if (pos == null) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null) return;

        VisualConfig cfg = VisualConfig.INSTANCE;
        if (cfg.killEffectsEnabled) {
            ACTIVE_EFFECTS.add(new ActiveKillEffect(
                    pos,
                    cfg.killEffectId,
                    System.currentTimeMillis(),
                    cfg.accentColor
            ));
        }

        if (cfg.killPhrasesEnabled && (isPlayer || cfg.killPhrasesMobs)) {
            String safeName = (targetName == null || targetName.isEmpty()) ? "Игрок" : targetName;
            String template;
            if (cfg.selectedPhraseIndex == -1 && !cfg.customKillPhrase.isBlank()) {
                template = cfg.customKillPhrase;
            } else if (cfg.selectedPhraseIndex >= 1 && cfg.selectedPhraseIndex <= DEFAULT_PHRASES.length) {
                template = DEFAULT_PHRASES[cfg.selectedPhraseIndex - 1];
            } else {
                template = DEFAULT_PHRASES[RNG.nextInt(DEFAULT_PHRASES.length)];
            }
            String finalPhrase = template.replace("{target}", safeName);

            if (cfg.killPhrasesSendToChat && client.getNetworkHandler() != null) {
                client.getNetworkHandler().sendChatMessage(finalPhrase);
            } else {
                client.inGameHud.getChatHud().addMessage(SunFont.styled("§6[SunVisuals] §f" + finalPhrase));
            }
        }
    }

    public static void spawn(LivingEntity deadEntity) {
        if (deadEntity == null) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null || deadEntity == client.player) return;
        spawnAt(deadEntity.getEntityPos(), deadEntity.getName().getString(), deadEntity instanceof PlayerEntity);
    }

    public static void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d cameraPos) {
        if (ACTIVE_EFFECTS.isEmpty()) return;
        ensureTextures();
        long now = System.currentTimeMillis();

        MinecraftClient client = MinecraftClient.getInstance();
        Quaternionf camRot = (client != null && client.gameRenderer != null)
                ? client.gameRenderer.getCamera().getRotation()
                : new Quaternionf();

        Iterator it = ACTIVE_EFFECTS.iterator();
        while (it.hasNext()) {
            ActiveKillEffect eff = (ActiveKillEffect) it.next();
            long duration = (eff.effectId == 16) ? 2600L : 1950L;
            long age = now - eff.startMs;
            if (age >= duration) {
                it.remove();
                continue;
            }

            float p = age / (float) duration;
            matrices.push();
            matrices.translate(eff.pos.x - cameraPos.x, eff.pos.y - cameraPos.y, eff.pos.z - cameraPos.z);

            switch (eff.effectId) {
                case 2 -> renderHeartsBurstSprite(matrices, consumers, camRot, p);
                case 16 -> renderSmoothShahedStrike(matrices, consumers, camRot, p);
                case 17 -> renderSnowTornadoShader(matrices, consumers, camRot, p);
                case 18 -> renderAuroraBorealisShader(matrices, consumers, p);
                case 20 -> renderNewYearFireworksSprite(matrices, consumers, camRot, p);
                default -> renderPremiumOrbEffect(matrices, consumers, camRot, eff.effectId, p, eff.accentColor);
            }

            matrices.pop();
        }
    }

    private static void renderHeartsBurstSprite(MatrixStack matrices, VertexConsumerProvider consumers, Quaternionf camRot, float p) {
        VertexConsumer heartVc = consumers.getBuffer(RenderLayers.entityTranslucent(HEART_SPRITE_TEX));
        float alpha = 1.0f - p;
        for (int i = 0; i != 18; i++) {
            float a = (i / 18.0f) * MathHelper.TAU + p * 2.4f;
            float d = p * 2.4f;
            float y = 0.35f + MathHelper.sin(p * MathHelper.PI) * 2.0f + (i % 3) * 0.25f;
            float scale = (0.26f - p * 0.08f);
            int col = (i % 2 == 0) ? 0xFFFF1744 : 0xFFFF80AB;
            drawBillboard(matrices, heartVc, camRot, MathHelper.cos(a) * d, y, MathHelper.sin(a) * d, scale, withAlpha(col, alpha));
        }
    }

    private static void renderNewYearFireworksSprite(MatrixStack matrices, VertexConsumerProvider consumers, Quaternionf camRot, float p) {
        VertexConsumer orbVc = consumers.getBuffer(RenderLayers.entityTranslucent(GLOW_ORB_TEX));
int[] cols = {0xFFFF1744, 0xFFFFEA00, 0xFF00E5FF, 0xFF00E676, 0xFFD500F9};
if (p < 0.32f) {
float y = (p / 0.32f) * 3.5f;
drawBillboard(matrices, orbVc, camRot, 0.0f, y, 0.0f, 0.34f, 0xFFFFEA00);
} else {
float bp = (p - 0.32f) / 0.68f;
float alpha = 1.0f - bp;
for (int i = 0; i != 36; i++) {
float theta = i * 2.39996f;
float yDir = 1.0f - (i / 18.0f);
float rHoriz = MathHelper.sqrt(Math.max(0.0f, 1.0f - yDir * yDir));
float d = bp * 3.0f;
float px = MathHelper.cos(theta) * rHoriz * d;
float py = 3.5f + yDir * d - (bp * bp * 0.95f);
float pz = MathHelper.sin(theta) * rHoriz * d;
drawBillboard(matrices, orbVc, camRot, px, py, pz, 0.26f * (1.0f - bp * 0.4f), withAlpha(cols[i % cols.length], alpha));
}
}
}
private static void renderSnowTornadoShader(MatrixStack matrices, VertexConsumerProvider consumers, Quaternionf camRot, float p) {
VertexConsumer orbVc = consumers.getBuffer(RenderLayers.entityTranslucent(GLOW_ORB_TEX));
float alpha = (p > 0.75f) ? (1.0f - p) / 0.25f : 1.0f;
for (int i = 0; i != 48; i++) {
float t = i / 48.0f;
float y = t * 3.8f;
float r = 0.22f + t * 1.48f;
float ang = p * 18.0f + t * MathHelper.TAU * 3.0f;
int col = withAlpha((i % 2 == 0) ? 0xFFFFFFFF : 0xFF80D8FF, alpha * 0.92f);
drawBillboard(matrices, orbVc, camRot, MathHelper.cos(ang) * r, y, MathHelper.sin(ang) * r, 0.22f, col);
}
}
private static void renderAuroraBorealisShader(MatrixStack matrices, VertexConsumerProvider consumers, float p) {
VertexConsumer vc = consumers.getBuffer(RenderLayers.lightning());
Matrix4f mat = matrices.peek().getPositionMatrix();
float alpha = MathHelper.sin(p * MathHelper.PI);
for (int b = 0; b != 8; b++) {
float ang = b * (MathHelper.TAU / 8.0f) + p * 2.5f;
float r = 0.98f;
int col1 = withAlpha(0xFF00E676, alpha * 0.85f);
int col2 = withAlpha(0xFFD500F9, 0.0f);
float x = MathHelper.cos(ang) * r;
float z = MathHelper.sin(ang) * r;
float h = 3.4f + p * 1.5f;
putV(vc, mat, x - 0.25f, 0.0f, z - 0.25f, col1);
putV(vc, mat, x + 0.25f, 0.0f, z + 0.25f, col1);
putV(vc, mat, x + 0.35f, h, z + 0.35f, col2);
putV(vc, mat, x - 0.35f, h, z - 0.35f, col2);
}
}
private static void renderSmoothShahedStrike(MatrixStack matrices, VertexConsumerProvider consumers, Quaternionf camRot, float p) {
VertexConsumer glowVc = consumers.getBuffer(RenderLayers.lightning());
VertexConsumer orbVc = consumers.getBuffer(RenderLayers.entityTranslucent(GLOW_ORB_TEX));
if (p < 0.72f) {
float flightP = p / 0.72f;
float dist = (1.0f - flightP) * 26.0f;
float dy = dist * 0.85f + 0.5f;
float dx = -dist * 0.65f;
float dz = -dist * 0.45f;
matrices.push();
matrices.translate(dx, dy, dz);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-35.0f));
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(48.0f));
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(MathHelper.sin(flightP * 14.0f) * 6.0f));
VertexConsumer bodyVc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(SMOOTH_SHAHED_TEX));
Matrix4f bMat = matrices.peek().getPositionMatrix();
float noseZ = 1.18f;
float tailZ = -0.85f;
float wingSpan = 1.05f;
float topY = 0.085f;
float botY = -0.055f;
texQuad(bodyVc, bMat, 0.0f, topY * 1.35f, noseZ, 0.0f, topY * 1.45f, tailZ, -wingSpan, 0.0f, tailZ, 0.0f, topY * 1.35f, noseZ, 245, 247, 252, 255, -0.2f, 1.0f, 0.0f);
texQuad(bodyVc, bMat, 0.0f, topY * 1.35f, noseZ, wingSpan, 0.0f, tailZ, 0.0f, topY * 1.45f, tailZ, 0.0f, topY * 1.35f, noseZ, 240, 243, 250, 255, 0.2f, 1.0f, 0.0f);
texQuad(bodyVc, bMat, 0.0f, botY, noseZ, -wingSpan, 0.0f, tailZ, 0.0f, botY * 1.2f, tailZ, 0.0f, botY, noseZ, 210, 215, 224, 255, 0.0f, -1.0f, 0.0f);
texQuad(bodyVc, bMat, 0.0f, botY, noseZ, 0.0f, botY * 1.2f, tailZ, wingSpan, 0.0f, tailZ, 0.0f, botY, noseZ, 210, 215, 224, 255, 0.0f, -1.0f, 0.0f);
texQuad(bodyVc, bMat, -wingSpan, 0.0f, tailZ, 0.0f, topY * 1.45f, tailZ, wingSpan, 0.0f, tailZ, 0.0f, botY * 1.2f, tailZ, 195, 200, 210, 255, 0.0f, 0.0f, -1.0f);
drawGlowBox(glowVc, bMat, 0.0f, 0.02f, noseZ + 0.06f, 0.045f, 0.038f, 0.12f, 0xFF263238);
for (int side = -1; side <= 1; side += 2) {
float wx = side * (wingSpan - 0.03f);
texQuad(bodyVc, bMat, wx, 0.0f, tailZ + 0.32f, wx, 0.24f, tailZ - 0.02f, wx, 0.0f, tailZ, wx, 0.0f, tailZ + 0.32f, 225, 230, 238, 255, side, 0.0f, 0.0f);
}
float flameLen = 0.70f + MathHelper.sin(flightP * 40.0f) * 0.22f;
drawGlowBox(glowVc, bMat, 0.0f, 0.03f, tailZ - flameLen * 0.5f, 0.085f, 0.085f, flameLen * 0.5f, 0xEEFF6D00);
drawGlowBox(glowVc, bMat, 0.0f, 0.03f, tailZ - flameLen * 0.3f, 0.048f, 0.048f, flameLen * 0.3f, 0xFFFFFFFF);
matrices.pop();
for (int t = 1; t != 14; t++) {
float tp = MathHelper.clamp(flightP - t * 0.022f, 0.0f, 1.0f);
float td = (1.0f - tp) * 26.0f;
float r = 0.24f + t * 0.045f;
int alpha = Math.max(15, 185 - t * 13);
drawBillboard(matrices, orbVc, camRot, -td * 0.65f, td * 0.85f + 0.5f, -td * 0.45f, r, (alpha << 24) | 0x00CFD8DC);
}
} else {
float expP = (p - 0.72f) / 0.28f;
Matrix4f mat = matrices.peek().getPositionMatrix();
float ringR = expP * 4.8f;
drawRing(glowVc, mat, 0.08f, Math.max(0.0f, ringR - 0.45f), ringR, withAlpha(0xFFFF6D00, 1.0f - expP));
drawRing(glowVc, mat, 0.14f, Math.max(0.0f, ringR * 0.7f - 0.25f), ringR * 0.7f, withAlpha(0xFFFFEA00, 1.0f - expP));
float fireR = 1.6f + expP * 2.8f;
drawBillboard(matrices, orbVc, camRot, 0.0f, 1.1f, 0.0f, fireR, withAlpha(0xFFFF3D00, (1.0f - expP) * 0.9f));
drawBillboard(matrices, orbVc, camRot, 0.0f, 1.0f, 0.0f, fireR * 0.55f, withAlpha(0xFFFFFFFF, 1.0f - expP));
for (int i = 0; i != 20; i++) {
float ang = i * 0.314f;
float d = expP * (2.6f + (i % 4) * 0.9f);
float sy = Math.max(0.15f, MathHelper.sin(expP * MathHelper.PI) * (2.3f + (i % 3) * 0.8f));
drawBillboard(matrices, orbVc, camRot, MathHelper.cos(ang) * d, sy, MathHelper.sin(ang) * d, 0.32f, withAlpha(0xFFFFAB00, 1.0f - expP));
}
}
}
private static void renderPremiumOrbEffect(MatrixStack matrices, VertexConsumerProvider consumers, Quaternionf camRot, int id, float p, int accent) {
VertexConsumer vc = consumers.getBuffer(RenderLayers.lightning());
VertexConsumer orbVc = consumers.getBuffer(RenderLayers.entityTranslucent(GLOW_ORB_TEX));
Matrix4f mat = matrices.peek().getPositionMatrix();
float alpha = 1.0f - p;
int col = switch (id) {
case 1 -> 0xFF80D8FF;
case 3 -> 0xFFE0F7FA;
case 4 -> 0xFF7C4DFF;
case 5 -> 0xFFFF3D00;
case 6, 19, 21 -> 0xFF00E5FF;
case 7 -> 0xFFD500F9;
case 8 -> 0xFFFFD54F;
case 9 -> 0xFF311B92;
case 10 -> 0xFFFF80AB;
case 11 -> 0xFF00B0FF;
case 12 -> 0xFFFF6D00;
case 13 -> 0xFF00E676;
case 15 -> 0xFFE040FB;
case 22 -> 0xFF80D8FF;
default -> accent;
};
if (id == 1 || id == 7 || id == 22) {
float beamR = (1.0f - p) * 0.35f;
drawGlowBox(vc, mat, 0.0f, 6.5f, 0.0f, beamR, 6.5f, beamR, withAlpha(col, alpha * 0.85f));
drawGlowBox(vc, mat, 0.0f, 6.5f, 0.0f, beamR * 0.45f, 6.5f, beamR * 0.45f, withAlpha(0xFFFFFFFF, alpha));
}
drawRing(vc, mat, 0.08f, p * 2.4f, p * 2.75f, withAlpha(col, alpha));
drawBillboard(matrices, orbVc, camRot, 0.0f, 1.0f + p * 1.4f, 0.0f, 1.35f * (1.0f - p * 0.4f), withAlpha(col, alpha * 0.7f));
for (int i = 0; i != 20; i++) {
float a = (i / 20.0f) * MathHelper.TAU + p * 4.5f;
float d = p * 2.3f;
float y = 0.25f + MathHelper.sin(p * MathHelper.PI) * 1.8f + (i % 3) * 0.35f;
drawBillboard(matrices, orbVc, camRot, MathHelper.cos(a) * d, y, MathHelper.sin(a) * d, 0.24f, withAlpha(col, alpha));
}
}
private static void drawBillboard(MatrixStack matrices, VertexConsumer vc, Quaternionf camRot, float x, float y, float z, float size, int argb) {
matrices.push();
matrices.translate(x, y, z);
matrices.multiply(camRot);
Matrix4f mat = matrices.peek().getPositionMatrix();
int a = (argb >>> 24) & 0xFF;
int r = (argb >>> 16) & 0xFF;
int g = (argb >>> 8) & 0xFF;
int b = argb & 0xFF;
vc.vertex(mat, -size, -size, 0.0f).color(r, g, b, a).texture(0.0f, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0.0f, 0.0f, 1.0f);
vc.vertex(mat, size, -size, 0.0f).color(r, g, b, a).texture(1.0f, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0.0f, 0.0f, 1.0f);
vc.vertex(mat, size, size, 0.0f).color(r, g, b, a).texture(1.0f, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0.0f, 0.0f, 1.0f);
vc.vertex(mat, -size, size, 0.0f).color(r, g, b, a).texture(0.0f, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0.0f, 0.0f, 1.0f);
matrices.pop();
}
private static void drawRing(VertexConsumer vc, Matrix4f mat, float y, float rIn, float rOut, int col) {
int segs = 36;
for (int i = 0; i != segs; i++) {
float a1 = (i / (float) segs) * MathHelper.TAU;
float a2 = ((i + 1) / (float) segs) * MathHelper.TAU;
float c1 = MathHelper.cos(a1), s1 = MathHelper.sin(a1);
float c2 = MathHelper.cos(a2), s2 = MathHelper.sin(a2);
putV(vc, mat, c1 * rIn, y, s1 * rIn, col);
putV(vc, mat, c1 * rOut, y, s1 * rOut, col);
putV(vc, mat, c2 * rOut, y, s2 * rOut, col);
putV(vc, mat, c2 * rIn, y, s2 * rIn, col);
}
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
private static void drawGlowBox(VertexConsumer vc, Matrix4f mat, float cx, float cy, float cz, float hx, float hy, float hz, int col) {
float x0 = cx - hx, x1 = cx + hx, y0 = cy - hy, y1 = cy + hy, z0 = cz - hz, z1 = cz + hz;
putV(vc, mat, x0, y1, z0, col); putV(vc, mat, x0, y1, z1, col); putV(vc, mat, x1, y1, z1, col); putV(vc, mat, x1, y1, z0, col);
putV(vc, mat, x0, y0, z0, col); putV(vc, mat, x1, y0, z0, col); putV(vc, mat, x1, y0, z1, col); putV(vc, mat, x0, y0, z1, col);
putV(vc, mat, x0, y0, z1, col); putV(vc, mat, x1, y0, z1, col); putV(vc, mat, x1, y1, z1, col); putV(vc, mat, x0, y1, z1, col);
putV(vc, mat, x1, y0, z0, col); putV(vc, mat, x0, y0, z0, col); putV(vc, mat, x0, y1, z0, col); putV(vc, mat, x1, y1, z0, col);
putV(vc, mat, x0, y0, z0, col); putV(vc, mat, x0, y0, z1, col); putV(vc, mat, x0, y1, z1, col); putV(vc, mat, x0, y1, z0, col);
putV(vc, mat, x1, y0, z1, col); putV(vc, mat, x1, y0, z0, col); putV(vc, mat, x1, y1, z0, col); putV(vc, mat, x1, y1, z1, col);
}
private static void putV(VertexConsumer vc, Matrix4f mat, float x, float y, float z, int argb) {
vc.vertex(mat, x, y, z).color((argb >>> 16) & 0xFF, (argb >>> 8) & 0xFF, argb & 0xFF, (argb >>> 24) & 0xFF);
}
private static int withAlpha(int argb, float alpha) {
int a = MathHelper.clamp((int) (alpha * 255.0f), 0, 255);
return (a << 24) | (argb & 0x00FFFFFF);
}
public static Text styled(String s) {
return SunFont.styled(s);
}
}
