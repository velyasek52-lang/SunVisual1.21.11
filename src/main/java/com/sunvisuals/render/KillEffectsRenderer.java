package com.sunvisuals.render;

import com.sunvisuals.SunFont;
import com.sunvisuals.core.VisualConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class KillEffectsRenderer {

    // === 16 КИЛЛ-ЭФФЕКТОВ С РУССКИМИ НАЗВАНИЯМИ ===
    public static final String[] EFFECT_NAMES = {
            "1. Удар Молнии",
            "2. Вознесение Души",
            "3. Чёрная Дыра",
            "4. Смерч Вихря",
            "5. Орбитальный Лазер",
            "6. Взрыв Крови",
            "7. Ледяная Тюрьма",
            "8. Огненный Столб",
            "9. Разлом Энда",
            "10. Призрачный Дух",
            "11. Цепной Разряд",
            "12. Лепестки Сакуры",
            "13. Взрыв Кристаллов",
            "14. Звуковой Импульс",
            "15. Удар Шахеда",
            "16. Захват Вардена"
    };

    // === ФРАЗЫ ПОСЛЕ КИЛЛА (PHRASES) ===
    public static final String[] DEFAULT_PHRASES = {
            "Свет придаёт мне силу!",
            "Короля не убить.",
            "Солнце всегда сжигает тени.",
            "Твой путь окончен под этим солнцем.",
            "Никаких шансов против SunVisuals.",
            "Слишком медленно.",
            "Возвращайся, когда станешь сильнее."
    };

    private static final Identifier WARDEN_TEX = Identifier.of("minecraft", "textures/entity/warden/warden.png");
    private static final List<ActiveKillEffect> ACTIVE_EFFECTS = new ArrayList<>();
    private static final Random RANDOM = new Random();

    private static int phraseCursor = 0;
    private static String activeBannerPhrase = "";
    private static long bannerExpireMs = 0L;

    public static class ActiveKillEffect {
        public final Vec3d pos;
        public final int effectId;
        public final long startTimeMs;
        public final long durationMs;
        public final float yaw;
        public final Identifier skinTexture;
        public int lastParticleTick = -1;

        public ActiveKillEffect(Vec3d pos, int effectId, float yaw, Identifier skinTexture) {
            this.pos = pos;
            this.effectId = MathHelper.clamp(effectId, 1, 16);
            this.startTimeMs = System.currentTimeMillis();
            this.durationMs = (this.effectId == 15 || this.effectId == 16) ? 3500L : 2200L;
            this.yaw = yaw;
            this.skinTexture = skinTexture;
        }

        public float getProgress() {
            return MathHelper.clamp((System.currentTimeMillis() - startTimeMs) / (float) durationMs, 0.0f, 1.0f);
        }

        public boolean isFinished() {
            return System.currentTimeMillis() - startTimeMs >= durationMs;
        }
    }

    /**
     * Спавн эффекта при смерти цели с сохранением её реального скина + запуск Phrases.
     */
    public static void spawn(Entity victim) {
        if (victim == null) return;
        Vec3d pos = victim.getEntityPos();
        float yaw = victim.getYaw();

        Identifier skin = DefaultSkinHelper.getSteve().body().texturePath();
        if (victim instanceof AbstractClientPlayerEntity player) {
            skin = player.getSkin().body().texturePath();
        }

        if (VisualConfig.INSTANCE.killEffectsEnabled) {
            ACTIVE_EFFECTS.add(new ActiveKillEffect(pos, VisualConfig.INSTANCE.killEffectId, yaw, skin));
        }

        if (VisualConfig.INSTANCE.killPhrasesEnabled && victim instanceof AbstractClientPlayerEntity) {
            triggerPhrase(victim.getName().getString());
        }
    }

    public static void triggerPhrase(String victimName) {
        VisualConfig cfg = VisualConfig.INSTANCE;
        String phrase;
        if (cfg.selectedPhraseIndex == -1 && cfg.customKillPhrase != null && !cfg.customKillPhrase.isEmpty()) {
            phrase = cfg.customKillPhrase;
        } else if (cfg.selectedPhraseIndex >= 1 && cfg.selectedPhraseIndex <= DEFAULT_PHRASES.length) {
            phrase = DEFAULT_PHRASES[cfg.selectedPhraseIndex - 1];
        } else {
            phrase = DEFAULT_PHRASES[phraseCursor % DEFAULT_PHRASES.length];
            phraseCursor++;
        }

        phrase = phrase.replace("{name}", victimName);
        activeBannerPhrase = phrase;
        bannerExpireMs = System.currentTimeMillis() + 3500L;

        MinecraftClient client = MinecraftClient.getInstance();
        if (cfg.killPhrasesSendToChat && client != null && client.getNetworkHandler() != null) {
            client.getNetworkHandler().sendChatMessage(phrase);
        }
    }

    /**
     * Красивый золотой баннер Kill Phrase на экране (вызывается в InGameHudMixin).
     */
    public static void renderPhraseHud(DrawContext ctx, MinecraftClient client) {
        if (!VisualConfig.INSTANCE.killPhrasesEnabled || System.currentTimeMillis() > bannerExpireMs || activeBannerPhrase.isEmpty()) {
            return;
        }
        float left = (bannerExpireMs - System.currentTimeMillis()) / 3500.0f;
        float alpha = left < 0.2f ? (left / 0.2f) : (left > 0.9f ? (1.0f - left) / 0.1f : 1.0f);
        int a = MathHelper.clamp((int) (alpha * 255.0f), 0, 255);
        if (a <= 4) return;

        int sw = ctx.getScaledWindowWidth();
        int sh = ctx.getScaledWindowHeight();
        int tw = SunFont.getWidth(client, activeBannerPhrase);
        int boxW = tw + 28;
        int x = (sw - boxW) / 2;
        int y = sh / 2 + 34;

        ctx.fill(x, y, x + boxW, y + 20, (Math.min(a, 190) << 24) | 0x0B0E17);
        ctx.fill(x, y, x + boxW, y + 1, (a << 24) | 0xFFFF9E00);
        ctx.fill(x, y + 19, x + boxW, y + 20, (a << 24) | 0xFFFF9E00);
        SunFont.drawText(ctx, client, activeBannerPhrase, x + 14, y + 6, (a << 24) | 0xFFFFE082);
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
            renderSingleEffect(matrices, consumers, effect.effectId, effect.getProgress(), effect.yaw, effect.skinTexture, false, effect);
            matrices.pop();
        }
    }

    public static void renderGuiPreview(MatrixStack matrices, VertexConsumerProvider consumers, int effectId, float cycleProgress) {
        MinecraftClient client = MinecraftClient.getInstance();
        Identifier skin = (client != null && client.player != null)
                ? client.player.getSkin().body().texturePath()
                : DefaultSkinHelper.getSteve().body().texturePath();
        renderSingleEffect(matrices, consumers, MathHelper.clamp(effectId, 1, 16), cycleProgress, 0.0f, skin, true, null);
    }

    public static void renderSingleEffect(MatrixStack matrices, VertexConsumerProvider consumers, int id, float progress, float yaw, Identifier skin, boolean isGuiPreview, ActiveKillEffect worldEffect) {
        float scale = VisualConfig.INSTANCE.killEffectScale;
        int baseColor = VisualConfig.INSTANCE.killEffectColor;

        matrices.push();
        matrices.scale(scale, scale, scale);

        switch (id) {
            case 1 -> {
                renderRealSkinDummy(matrices, consumers, skin, yaw, 0.0f, 0.0f, false, progress < 0.7f ? 1.0f : (1.0f - (progress - 0.7f) / 0.3f));
                renderLightning(matrices, consumers, progress, baseColor);
            }
            case 2 -> {
                renderRealSkinDummy(matrices, consumers, skin, yaw, progress * 1.8f, 0.0f, false, 1.0f - progress);
                renderSoulAscension(matrices, consumers, progress, baseColor);
            }
            case 3 -> {
                renderRealSkinDummy(matrices, consumers, skin, yaw, progress * 0.6f, 0.0f, false, 1.0f - progress);
                renderBlackHole(matrices, consumers, progress);
            }
            case 4 -> {
                renderRealSkinDummy(matrices, consumers, skin, yaw + progress * 540.0f, progress * 1.5f, 0.0f, false, 1.0f - progress);
                renderTornado(matrices, consumers, progress, baseColor);
            }
            case 5 -> {
                renderRealSkinDummy(matrices, consumers, skin, yaw, 0.0f, 0.0f, false, 1.0f - progress);
                renderOrbitalLaser(matrices, consumers, progress, baseColor);
            }
            case 6 -> {
                renderRealSkinDummy(matrices, consumers, skin, yaw, 0.0f, 0.0f, false, Math.max(0.0f, 1.0f - progress * 2.0f));
                renderBurstSpheres(matrices, consumers, progress, 0xFFD91E18, 22);
            }
            case 7 -> {
                renderRealSkinDummy(matrices, consumers, skin, yaw, 0.0f, 0.0f, false, 1.0f - progress * 0.4f);
                renderPrismPillar(matrices, consumers, progress, 0xFF66E0FF, 1.2f, 2.2f);
            }
            case 8 -> {
renderRealSkinDummy(matrices, consumers, skin, yaw, 0.0f, 0.0f, false, 1.0f - progress);
renderFirePillar(matrices, consumers, progress);
}
case 9 -> {
renderRealSkinDummy(matrices, consumers, skin, yaw, 0.0f, 0.0f, false, 1.0f - progress);
renderEnderRift(matrices, consumers, progress);
}
case 10 -> {
renderRealSkinDummy(matrices, consumers, skin, yaw, progress * 1.2f, 0.0f, false, 1.0f - progress);
renderPhantomWraith(matrices, consumers, progress);
}
case 11 -> {
renderRealSkinDummy(matrices, consumers, skin, yaw, 0.0f, 0.0f, false, 1.0f - progress);
renderChainShock(matrices, consumers, progress, baseColor);
}
case 12 -> {
renderRealSkinDummy(matrices, consumers, skin, yaw, 0.0f, 0.0f, false, 1.0f - progress);
renderSpiralPetals(matrices, consumers, progress, 0xFFFF9ECD);
}
case 13 -> {
renderRealSkinDummy(matrices, consumers, skin, yaw, 0.0f, 0.0f, false, Math.max(0.0f, 1.0f - progress * 1.8f));
renderBurstSpheres(matrices, consumers, progress, 0xFF7DF9FF, 24);
}
case 14 -> {
renderRealSkinDummy(matrices, consumers, skin, yaw, 0.0f, 0.0f, false, 1.0f - progress);
renderSonicPulse(matrices, consumers, progress);
}
case 15 -> renderShahedStrike(matrices, consumers, skin, progress, yaw, isGuiPreview, worldEffect);
case 16 -> renderWardenAbduction(matrices, consumers, skin, progress, yaw, isGuiPreview, worldEffect);
}
matrices.pop();
}
// =========================================================================
// 15. УДАР ШАХЕДА (ДВОЙНИК ИДЁТ ХОДЬБОЙ В РЕАЛЬНОМ СКИНЕ + С НЕБА ЛЕТИТ SHAHED)
// =========================================================================
private static void renderShahedStrike(MatrixStack matrices, VertexConsumerProvider consumers, Identifier skin, float progress, float yaw, boolean isGuiPreview, ActiveKillEffect worldEffect) {
MinecraftClient client = MinecraftClient.getInstance();
float impactPoint = 0.68f;
float walkProgress = Math.min(progress, impactPoint) / impactPoint;
float walkDist = walkProgress * 1.75f;
if (progress < impactPoint) {
// 1. Убитый игрок в своём настоящем скине идёт обычной анимацией ходьбы!
renderRealSkinDummy(matrices, consumers, skin, yaw, 0.0f, walkDist, true, 1.0f);
// 2. С неба пикирует настоящий 3D-БПЛА «Шахед» (дельта-крыло, фюзеляж, БЧ, винт)
float droneDistBack = MathHelper.lerp(walkProgress, 9.0f, 0.0f);
float droneHeight = MathHelper.lerp(walkProgress, 10.0f, 1.05f);
matrices.push();
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
matrices.translate(0.0f, droneHeight, walkDist - droneDistBack);
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(48.0f));
drawShahed3DModel(matrices, consumers, progress);
matrices.pop();
// Дымовой шлейф за дроном в мире
if (!isGuiPreview && worldEffect != null && client != null && client.world != null) {
int tick = (int) (progress * 60);
if (tick != worldEffect.lastParticleTick) {
worldEffect.lastParticleTick = tick;
float rad = (float) Math.toRadians(yaw);
double sin = -Math.sin(rad), cos = Math.cos(rad);
client.world.addParticleClient(
ParticleTypes.CAMPFIRE_COSY_SMOKE,
worldEffect.pos.x + sin * (walkDist - droneDistBack),
worldEffect.pos.y + droneHeight,
worldEffect.pos.z + cos * (walkDist - droneDistBack),
0.0, 0.02, 0.0
);
}
}
} else {
// 3. Прилёт в цель и мощный взрыв
float boom = (progress - impactPoint) / (1.0f - impactPoint);
matrices.push();
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
matrices.translate(0.0f, 0.0f, walkDist);
if (boom < 0.35f) {
renderRealSkinDummy(matrices, consumers, skin, 0.0f, boom * 2.4f, 0.0f, false, 1.0f - boom / 0.35f);
}
float fireScale = MathHelper.sin(Math.min(1.0f, boom * 1.4f) * MathHelper.PI) * 1.9f;
drawPrismBox(matrices, consumers, 0.0f, 1.0f, 0.0f, fireScale, fireScale, fireScale, withAlpha(0xFFFF5500, 1.0f - boom));
drawPrismBox(matrices, consumers, 0.0f, 1.0f, 0.0f, fireScale * 0.6f, fireScale * 0.6f, fireScale * 0.6f, withAlpha(0xFFFFEA00, 1.0f - boom));
renderBurstSpheres(matrices, consumers, boom, 0xFFFF6D00, 26);
drawGlowingRing(matrices, consumers, 0.06f, boom * 4.2f, 0.30f, withAlpha(0xFFFF3D00, 1.0f - boom), 0x00000000);
matrices.pop();
}
}
private static void drawShahed3DModel(MatrixStack matrices, VertexConsumerProvider consumers, float time) {
int bodyCol = 0xFF373C45;
int wingCol = 0xFF4E5460;
int noseCol = 0xFFD32F2F;
drawPrismBox(matrices, consumers, 0.0f, 0.0f, 0.0f, 0.14f, 0.11f, 0.85f, bodyCol);
drawPrismBox(matrices, consumers, 0.0f, 0.0f, 0.95f, 0.09f, 0.08f, 0.18f, noseCol);
for (int i = 0; i < 6; i++) {
float t = i / 5.0f;
float span = MathHelper.lerp(t, 0.96f, 0.16f);
float zPos = MathHelper.lerp(t, -0.55f, 0.65f);
drawPrismBox(matrices, consumers, 0.0f, 0.0f, zPos, span, 0.025f, 0.14f, wingCol);
}
drawPrismBox(matrices, consumers, -0.92f, 0.08f, -0.55f, 0.02f, 0.14f, 0.16f, noseCol);
drawPrismBox(matrices, consumers, 0.92f, 0.08f, -0.55f, 0.02f, 0.14f, 0.16f, noseCol);
matrices.push();
matrices.translate(0.0f, 0.0f, -0.90f);
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(time * 3600.0f));
drawPrismBox(matrices, consumers, 0.0f, 0.0f, 0.0f, 0.32f, 0.035f, 0.015f, 0xFFCFD8DC);
matrices.pop();
}
// =========================================================================
// 16. ЗАХВАТ ВАРДЕНА (НАСТОЯЩАЯ ТЕКСТУРА ВАРДЕНА + РЕАЛЬНЫЙ СКИН ЖЕРТВЫ)
// =========================================================================
private static void renderWardenAbduction(MatrixStack matrices, VertexConsumerProvider consumers, Identifier skin, float progress, float yaw, boolean isGuiPreview, ActiveKillEffect worldEffect) {
MinecraftClient client = MinecraftClient.getInstance();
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
if (!isGuiPreview && worldEffect != null && client != null && client.world != null) {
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
// Стоящий двойник убитого в его настоящем скине
float victimAlpha = (progress > 0.65f) ? MathHelper.clamp(1.0f - (progress - 0.65f) / 0.35f, 0.0f, 1.0f) : 1.0f;
renderRealSkinDummy(matrices, consumers, skin, yaw, victimOffsetY, 0.0f, false, victimAlpha);
// Скалк-разлом
float riftRadius = (progress < 0.2f)
? smoothstep(progress / 0.2f) * 1.45f
: (progress > 0.85f ? smoothstep((1.0f - progress) / 0.15f) * 1.45f : 1.45f);
drawGlowingRing(matrices, consumers, 0.02f, riftRadius, 0.25f, 0xFF04141C, 0xFF00E5FF);
// Варден с настоящей ванильной текстурой warden.png (128x128 UV)
matrices.push();
matrices.translate(0.0f, emergeY, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
matrices.translate(0.0f, 0.0f, -0.62f);
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(bodyPitch));
VertexConsumer wVc = consumers.getBuffer(RenderLayers.entityTranslucent(WARDEN_TEX));
// Торс Вардена
drawTexturedBox(matrices, wVc, 0.0f, 1.40f, 0.0f, 0.55f, 0.78f, 0.34f, 128, 128, 0, 0, 18, 21, 11, 0xFFFFFFFF);
// Голова Вардена
drawTexturedBox(matrices, wVc, 0.0f, 2.40f, 0.0f, 0.44f, 0.36f, 0.34f, 128, 128, 0, 32, 16, 16, 10, 0xFFFFFFFF);
// Рога-сенсоры
drawTexturedBox(matrices, wVc, -0.58f, 2.62f, 0.0f, 0.17f, 0.32f, 0.04f, 128, 128, 58, 0, 10, 10, 1, 0xFFFFFFFF);
drawTexturedBox(matrices, wVc, 0.58f, 2.62f, 0.0f, 0.17f, 0.32f, 0.04f, 128, 128, 58, 0, 10, 10, 1, 0xFFFFFFFF);
// Длинные руки Вардена
drawTexturedBox(matrices, wVc, -0.68f, 1.25f, 0.42f, 0.16f, 0.75f, 0.22f, 128, 128, 44, 50, 8, 28, 8, 0xFFFFFFFF);
drawTexturedBox(matrices, wVc, 0.68f, 1.25f, 0.42f, 0.16f, 0.75f, 0.22f, 128, 128, 44, 50, 8, 28, 8, 0xFFFFFFFF);
matrices.pop();
}
// =========================================================================
// НАСТОЯЩАЯ 3D-МОДЕЛЬ ИГРОКА С UV-РАЗВЁРТКОЙ СКИНА (64x64) — СТОИТ ИЛИ ИДЁТ!
// =========================================================================
private static void renderRealSkinDummy(MatrixStack matrices, VertexConsumerProvider consumers, Identifier skin, float yaw, float offsetY, float walkForwardZ, boolean walking, float alpha) {
if (alpha <= 0.02f) return;
matrices.push();
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
matrices.translate(0.0f, offsetY, walkForwardZ);
float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
float limbSwing = walking ? MathHelper.sin(time * 12.0f) * 38.0f : 0.0f;
int col = withAlpha(0xFFFFFFFF, alpha);
VertexConsumer vc = consumers.getBuffer(RenderLayers.entityTranslucent(skin));
// Голова (UV 64x64: u=0, v=0, w=8, h=8, d=8)
drawTexturedBox(matrices, vc, 0.0f, 1.625f, 0.0f, 0.25f, 0.25f, 0.25f, 64, 64, 0, 0, 8, 8, 8, col);
// Торс (UV 64x64: u=16, v=16, w=8, h=12, d=4)
drawTexturedBox(matrices, vc, 0.0f, 1.00f, 0.0f, 0.25f, 0.375f, 0.125f, 64, 64, 16, 16, 8, 12, 4, col);
// Правая рука (u=40, v=16) и Левая рука (u=32, v=48)
for (int side = -1; side <= 1; side += 2) {
matrices.push();
matrices.translate(side * 0.375f, 1.35f, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(side * -limbSwing));
int u = (side == -1) ? 40 : 32;
int v = (side == -1) ? 16 : 48;
drawTexturedBox(matrices, vc, 0.0f, -0.35f, 0.0f, 0.125f, 0.375f, 0.125f, 64, 64, u, v, 4, 12, 4, col);
matrices.pop();
}
// Правая нога (u=0, v=16) и Левая нога (u=16, v=48)
for (int side = -1; side <= 1; side += 2) {
matrices.push();
matrices.translate(side * 0.125f, 0.625f, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(side * limbSwing));
int u = (side == -1) ? 0 : 16;
int v = (side == -1) ? 16 : 48;
drawTexturedBox(matrices, vc, 0.0f, -0.3125f, 0.0f, 0.125f, 0.3125f, 0.125f, 64, 64, u, v, 4, 12, 4, col);
matrices.pop();
}
matrices.pop();
}
/**
* Рендер текстурированного 3D-кубоида со стандартной развёрткой Box UV (как в Blockbench / EntityModel).
*/
private static void drawTexturedBox(MatrixStack matrices, VertexConsumer vc,
float cx, float cy, float cz, float hx, float hy, float hz,
int texW, int texH, int u, int v, int w, int h, int d, int argb) {
Matrix4f mat = matrices.peek().getPositionMatrix();
float x0 = cx - hx, x1 = cx + hx;
float y0 = cy - hy, y1 = cy + hy;
float z0 = cz - hz, z1 = cz + hz;
// Перед (+Z)
putTexQuad(vc, mat, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1,
(u + d) / (float) texW, (v + d) / (float) texH, (u + d + w) / (float) texW, (v + d + h) / (float) texH, argb, 0, 0, 1);
// Зад (-Z)
putTexQuad(vc, mat, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0,
(u + d + w + d) / (float) texW, (v + d) / (float) texH, (u + d + w + d + w) / (float) texW, (v + d + h) / (float) texH, argb, 0, 0, -1);
// Верх (+Y)
putTexQuad(vc, mat, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0,
(u + d) / (float) texW, v / (float) texH, (u + d + w) / (float) texW, (v + d) / (float) texH, argb, 0, 1, 0);
// Низ (-Y)
putTexQuad(vc, mat, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1,
(u + d + w) / (float) texW, v / (float) texH, (u + d + w + w) / (float) texW, (v + d) / (float) texH, argb, 0, -1, 0);
// Лево (-X)
putTexQuad(vc, mat, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1,
u / (float) texW, (v + d) / (float) texH, (u + d) / (float) texW, (v + d + h) / (float) texH, argb, -1, 0, 0);
// Право (+X)
putTexQuad(vc, mat, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0,
(u + d + w) / (float) texW, (v + d) / (float) texH, (u + d + w + d) / (float) texW, (v + d + h) / (float) texH, argb, 1, 0, 0);
}
private static void putTexQuad(VertexConsumer vc, Matrix4f mat,
float x1, float y1, float z1, float x2, float y2, float z2,
float x3, float y3, float z3, float x4, float y4, float z4,
float u0, float v0, float u1, float v1, int argb, float nx, float ny, float nz) {
int a = (argb >>> 24) & 0xFF, r = (argb >>> 16) & 0xFF, g = (argb >>> 8) & 0xFF, b = argb & 0xFF;
vc.vertex(mat, x1, y1, z1).color(r, g, b, a).texture(u0, v0).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nx, ny, nz);
vc.vertex(mat, x2, y2, z2).color(r, g, b, a).texture(u0, v1).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nx, ny, nz);
vc.vertex(mat, x3, y3, z3).color(r, g, b, a).texture(u1, v1).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nx, ny, nz);
vc.vertex(mat, x4, y4, z4).color(r, g, b, a).texture(u1, v0).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nx, ny, nz);
}
// =========================================================================
// ЭФФЕКТЫ 1 - 14 И ПРИМИТИВЫ
// =========================================================================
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
float alpha = (p < 0.7f) ? 0.65f : (1.0f - (p - 0.7f) / 0.3f) * 0.65f;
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
matrices.translate(0.0f, 1.1f, -0.45f);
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
