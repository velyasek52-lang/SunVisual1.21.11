package com.sunvisuals.render;

import com.sunvisuals.core.VisualConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.*;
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
            "11. Цепи Тьмы",
            "12. Цветение Сакуры",
            "13. Взрыв Кристаллов",
            "14. Звуковой Импульс",
            "15. Шахед",
            "16. Захват Вардена",
            "17. Новогодний Салют",
            "18. Ледяной Склеп",
            "19. Упряжка Санты",
            "20. Взрыв Подарков",
            "21. Снежный Буран",
            "22. Ледяной Метеорит"
    };

    public static final String[] DEFAULT_PHRASES = {
            "С Новым Годом, {name}! Короля не убить.",
            "Свет придаёт мне силу!",
            "Замёрз насмерть от SunVisuals!",
            "Мороз не щадит никого.",
            "Никаких шансов против SunVisuals.",
            "Слишком медленно, {name}.",
            "Возвращайся в следующем году!"
    };

    private static final Identifier WARDEN_TEX = Identifier.of("minecraft", "textures/entity/warden/warden.png");
    private static final Identifier ZOMBIE_TEX = Identifier.of("minecraft", "textures/entity/zombie/zombie.png");
    private static final Identifier HUSK_TEX = Identifier.of("minecraft", "textures/entity/zombie/husk.png");
    private static final Identifier DROWNED_TEX = Identifier.of("minecraft", "textures/entity/zombie/drowned.png");
    private static final Identifier SKELETON_TEX = Identifier.of("minecraft", "textures/entity/skeleton/skeleton.png");
    private static final Identifier WITHER_SKELETON_TEX = Identifier.of("minecraft", "textures/entity/skeleton/wither_skeleton.png");
    private static final Identifier STRAY_TEX = Identifier.of("minecraft", "textures/entity/skeleton/stray.png");
    private static final Identifier PIGLIN_TEX = Identifier.of("minecraft", "textures/entity/piglin/piglin.png");
    private static final Identifier CREEPER_TEX = Identifier.of("minecraft", "textures/entity/creeper/creeper.png");

    private static final List<ActiveKillEffect> ACTIVE_EFFECTS = new ArrayList<>();
    private static final Random RANDOM = new Random();
    private static int phraseCursor = 0;

    public enum VictimModelType {
        PLAYER, ZOMBIE, SKELETON, CREEPER
    }

    public static class ActiveKillEffect {
        public final Vec3d pos;
        public final int effectId;
        public final long startTimeMs;
        public final long durationMs;
        public final float yaw;
        public final Identifier entityTexture;
        public final VictimModelType modelType;
        public int lastParticleTick = -1;

        public ActiveKillEffect(Vec3d pos, int effectId, float yaw, Identifier entityTexture, VictimModelType modelType) {
            this.pos = pos;
            this.effectId = MathHelper.clamp(effectId, 1, 22);
            this.startTimeMs = System.currentTimeMillis();
            this.durationMs = (this.effectId == 11 || this.effectId == 15 || this.effectId == 16 || this.effectId == 17) ? 3500L : 2500L;
            this.yaw = yaw;
            this.entityTexture = entityTexture;
            this.modelType = modelType;
        }

        public float getProgress() {
            return MathHelper.clamp((System.currentTimeMillis() - startTimeMs) / (float) durationMs, 0.0f, 1.0f);
        }

        public boolean isFinished() {
            return System.currentTimeMillis() - startTimeMs >= durationMs;
        }
    }

    public static void spawn(Entity victim) {
        if (victim == null) return;
        Vec3d pos = victim.getEntityPos();
        float yaw = victim.getYaw();

        Identifier tex = DefaultSkinHelper.getSteve().body().texturePath();
        VictimModelType type = VictimModelType.PLAYER;
        boolean isPlayer = false;

        if (victim instanceof AbstractClientPlayerEntity player) {
            tex = player.getSkin().body().texturePath();
            type = VictimModelType.PLAYER;
            isPlayer = true;
        } else if (victim instanceof HuskEntity) {
            tex = HUSK_TEX;
            type = VictimModelType.ZOMBIE;
        } else if (victim instanceof DrownedEntity) {
            tex = DROWNED_TEX;
            type = VictimModelType.ZOMBIE;
        } else if (victim instanceof ZombieEntity) {
            tex = ZOMBIE_TEX;
            type = VictimModelType.ZOMBIE;
        } else if (victim instanceof WitherSkeletonEntity) {
            tex = WITHER_SKELETON_TEX;
            type = VictimModelType.SKELETON;
        } else if (victim instanceof StrayEntity) {
            tex = STRAY_TEX;
            type = VictimModelType.SKELETON;
        } else if (victim instanceof AbstractSkeletonEntity) {
            tex = SKELETON_TEX;
            type = VictimModelType.SKELETON;
        } else if (victim instanceof PiglinEntity || victim instanceof PiglinBruteEntity) {
            tex = PIGLIN_TEX;
            type = VictimModelType.PLAYER;
        } else if (victim instanceof CreeperEntity) {
            tex = CREEPER_TEX;
            type = VictimModelType.CREEPER;
        }

        if (VisualConfig.INSTANCE.killEffectsEnabled) {
            ACTIVE_EFFECTS.add(new ActiveKillEffect(pos, VisualConfig.INSTANCE.killEffectId, yaw, tex, type));
        }

        if (VisualConfig.INSTANCE.killPhrasesEnabled && VisualConfig.INSTANCE.killPhrasesSendToChat && (isPlayer || VisualConfig.INSTANCE.killPhrasesMobs)) {
            triggerPhraseToChat(victim.getName().getString());
        }
    }

    public static void triggerPhraseToChat(String victimName) {
        VisualConfig cfg = VisualConfig.INSTANCE;
        String phrase;
        if (cfg.selectedPhraseIndex == -1 && cfg.customKillPhrase != null && !cfg.customKillPhrase.isBlank()) {
            phrase = cfg.customKillPhrase;
        } else if (cfg.selectedPhraseIndex >= 1 && cfg.selectedPhraseIndex <= DEFAULT_PHRASES.length) {
            phrase = DEFAULT_PHRASES[cfg.selectedPhraseIndex - 1];
        } else {
            phrase = DEFAULT_PHRASES[phraseCursor % DEFAULT_PHRASES.length];
            phraseCursor++;
        }

        phrase = phrase.replace("{name}", victimName);
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.getNetworkHandler() != null) {
            client.getNetworkHandler().sendChatMessage(phrase);
        }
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
            renderSingleEffect(matrices, consumers, effect.effectId, effect.getProgress(), effect.yaw, effect.entityTexture, effect.modelType, false, effect);
            matrices.pop();
        }
    }

    public static void renderGuiPreview(MatrixStack matrices, VertexConsumerProvider consumers, int effectId, float cycleProgress) {
        MinecraftClient client = MinecraftClient.getInstance();
        Identifier skin = (client != null && client.player != null)
                ? client.player.getSkin().body().texturePath()
                : DefaultSkinHelper.getSteve().body().texturePath();
        renderSingleEffect(matrices, consumers, MathHelper.clamp(effectId, 1, 22), cycleProgress, 0.0f, skin, VictimModelType.PLAYER, true, null);
    }

    private static VertexConsumer getGlowBuffer(VertexConsumerProvider consumers) {
        return VisualConfig.INSTANCE.killEffectShaderGlow
                ? consumers.getBuffer(RenderLayers.lightning())
                : consumers.getBuffer(RenderLayers.debugQuads());
    }

    public static void renderSingleEffect(MatrixStack matrices, VertexConsumerProvider consumers, int id, float progress, float yaw, Identifier tex, VictimModelType modelType, boolean isGuiPreview, ActiveKillEffect worldEffect) {
        float scale = VisualConfig.INSTANCE.killEffectScale;

        matrices.push();
        matrices.scale(scale, scale, scale);

        switch (id) {
            case 1 -> {
                renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, 0.0f, 0.0f, false, false, 0.0f, progress < 0.75f ? 1.0f : (1.0f - (progress - 0.75f) / 0.25f));
                renderLightning(matrices, consumers, progress, 0xFFFFD600);
            }
            case 2 -> {
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, progress * 1.9f, 0.0f, false, false, 0.0f, 1.0f - progress);
renderSoulAscension(matrices, consumers, progress, 0xFF00E676);
}
case 3 -> {
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw + progress * 360.0f, progress * 0.6f, 0.0f, false, false, 0.0f, 1.0f - progress);
renderBlackHole(matrices, consumers, progress);
}
case 4 -> {
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw + progress * 540.0f, progress * 1.5f, 0.0f, false, false, 0.0f, 1.0f - progress);
renderTornado(matrices, consumers, progress, 0xFFB0BEC5);
}
case 5 -> {
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, 0.0f, 0.0f, false, false, 0.0f, 1.0f - progress);
renderOrbitalLaser(matrices, consumers, progress, 0xFFFF1744);
}
case 6 -> {
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, 0.0f, 0.0f, false, false, 0.0f, Math.max(0.0f, 1.0f - progress * 2.6f));
renderDetailedBloodExplosion(matrices, consumers, progress);
}
case 7 -> {
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, 0.0f, 0.0f, false, false, 0.0f, 1.0f - progress * 0.4f);
renderPrismPillar(matrices, consumers, progress, 0xFF40C4FF, 1.2f, 2.2f);
}
case 8 -> {
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, 0.0f, 0.0f, false, false, 0.0f, 1.0f - progress);
renderFirePillar(matrices, consumers, progress);
}
case 9 -> {
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, 0.0f, 0.0f, false, false, 0.0f, 1.0f - progress);
renderEnderRift(matrices, consumers, progress);
}
case 10 -> {
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, progress * 1.2f, 0.0f, false, false, 0.0f, 1.0f - progress);
renderPhantomWraith(matrices, consumers, progress);
}
case 11 -> renderChainsPullUnderFloor(matrices, consumers, tex, modelType, progress, yaw);
case 12 -> {
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, 0.0f, 0.0f, false, false, 0.0f, 1.0f - progress);
renderRealSakuraTreeAndPetals(matrices, consumers, progress);
}
case 13 -> {
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, 0.0f, 0.0f, false, false, 0.0f, Math.max(0.0f, 1.0f - progress * 1.8f));
renderBurstSpheres(matrices, consumers, progress, 0xFFE040FB, 28);
}
case 14 -> {
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, 0.0f, 0.0f, false, false, 0.0f, 1.0f - progress);
renderSonicPulse(matrices, consumers, progress);
}
case 15 -> renderShahedStrikeWithRagdoll(matrices, consumers, tex, modelType, progress, yaw, isGuiPreview, worldEffect);
case 16 -> renderProperWardenAbduction(matrices, consumers, tex, modelType, progress, yaw, isGuiPreview, worldEffect);
case 17 -> renderNewYearFirework(matrices, consumers, tex, modelType, progress, yaw);
case 18 -> renderIceCryptFreeze(matrices, consumers, tex, modelType, progress, yaw);
case 19 -> renderSantaSleighFlyby(matrices, consumers, tex, modelType, progress, yaw);
case 20 -> renderGiftBoxesExplosion(matrices, consumers, tex, modelType, progress, yaw);
case 21 -> renderBlizzardVortex(matrices, consumers, tex, modelType, progress, yaw);
case 22 -> renderIceMeteorStrike(matrices, consumers, tex, modelType, progress, yaw);
}
matrices.pop();
}
// =========================================================================
// 15. ШАХЕД КАК НА ГИФКЕ: ИГРОК УБЕГАЕТ -> ВЗРЫВ В СПИНУ -> РЭГДОЛЛ ПОДЛЕТАЕТ И КУВЫРКАЕТСЯ В ВОЗДУХЕ!
// =========================================================================
private static void renderShahedStrikeWithRagdoll(MatrixStack matrices, VertexConsumerProvider consumers, Identifier tex, VictimModelType modelType, float progress, float yaw, boolean isGuiPreview, ActiveKillEffect worldEffect) {
MinecraftClient client = MinecraftClient.getInstance();
float impactPoint = 0.56f;
float walkProgress = Math.min(progress, impactPoint) / impactPoint;
float walkDist = walkProgress * 2.1f;
if (progress < impactPoint) {
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, 0.0f, walkDist, true, false, 0.0f, 1.0f);
float droneDistBack = MathHelper.lerp(walkProgress, 8.5f, 0.0f);
float droneHeight = MathHelper.lerp(walkProgress, 9.2f, 1.05f);
matrices.push();
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
matrices.translate(0.0f, droneHeight, walkDist - droneDistBack);
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(46.0f));
drawDetailedShahedModel(matrices, consumers, progress);
matrices.pop();
if (!isGuiPreview && worldEffect != null && client != null && client.world != null) {
int tick = (int) (progress * 60);
if (tick != worldEffect.lastParticleTick) {
worldEffect.lastParticleTick = tick;
float rad = (float) Math.toRadians(yaw);
double sin = -Math.sin(rad), cos = Math.cos(rad);
client.world.addParticleClient(ParticleTypes.CAMPFIRE_COSY_SMOKE, worldEffect.pos.x + sin * (walkDist - droneDistBack), worldEffect.pos.y + droneHeight, worldEffect.pos.z + cos * (walkDist - droneDistBack), 0.0, 0.02, 0.0);
}
}
} else {
float boom = (progress - impactPoint) / (1.0f - impactPoint);
float ragdollFlyY = MathHelper.sin(Math.min(1.0f, boom * 1.15f) * MathHelper.PI * 0.72f) * 3.8f;
float ragdollForwardZ = walkDist + boom * 2.8f;
float ragdollTumblePitch = boom * 520.0f;
float ragdollAlpha = boom > 0.75f ? (1.0f - (boom - 0.75f) / 0.25f) : 1.0f;
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, ragdollFlyY, ragdollForwardZ, false, true, ragdollTumblePitch, ragdollAlpha);
matrices.push();
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
matrices.translate(0.0f, 0.0f, walkDist);
float fireScale = MathHelper.sin(Math.min(1.0f, boom * 1.45f) * MathHelper.PI) * 2.1f;
VertexConsumer glowVc = getGlowBuffer(consumers);
drawShaderBox(matrices, glowVc, 0.0f, 1.0f, 0.0f, fireScale, fireScale, fireScale, withAlpha(0xFFFF5500, 1.0f - boom));
drawShaderBox(matrices, glowVc, 0.0f, 1.0f, 0.0f, fireScale * 0.58f, fireScale * 0.58f, fireScale * 0.58f, withAlpha(0xFFFFEA00, 1.0f - boom));
renderBurstSpheres(matrices, consumers, boom, 0xFFFF6D00, 28);
drawGlowingRing(matrices, consumers, 0.06f, boom * 4.5f, 0.32f, withAlpha(0xFFFF3D00, 1.0f - boom), 0x00000000);
matrices.pop();
}
}
// =========================================================================
// 16. НОРМАЛЬНЫЙ ПРОПОРЦИОНАЛЬНЫЙ ВАРДЕН УТЯГИВАЕТ ЖЕРТВУ ПОД ПОЛ
// =========================================================================
private static void renderProperWardenAbduction(MatrixStack matrices, VertexConsumerProvider consumers, Identifier tex, VictimModelType modelType, float progress, float yaw, boolean isGuiPreview, ActiveKillEffect worldEffect) {
MinecraftClient client = MinecraftClient.getInstance();
float emergeY;
float bodyPitch = 0.0f;
float victimOffsetY = 0.0f;
if (progress < 0.32f) {
float t = smoothstep(progress / 0.32f);
emergeY = MathHelper.lerp(t, -3.1f, 0.0f);
bodyPitch = MathHelper.lerp(t, 18.0f, 0.0f);
} else if (progress < 0.50f) {
float t = (progress - 0.32f) / 0.18f;
emergeY = 0.0f;
bodyPitch = MathHelper.sin(t * MathHelper.PI) * 12.0f;
} else {
float t = smoothstep((progress - 0.50f) / 0.50f);
emergeY = MathHelper.lerp(t, 0.0f, -3.2f);
victimOffsetY = MathHelper.lerp(t, 0.0f, -2.5f);
bodyPitch = MathHelper.lerp(t, 0.0f, -14.0f);
}
if (!isGuiPreview && worldEffect != null && client != null && client.world != null) {
int currentTick = (int) (progress * 64);
if (currentTick != worldEffect.lastParticleTick) {
worldEffect.lastParticleTick = currentTick;
for (int i = 0; i < 4; i++) {
double ox = (RANDOM.nextDouble() - 0.5) * 1.6;
double oz = (RANDOM.nextDouble() - 0.5) * 1.6;
client.world.addParticleClient(ParticleTypes.SCULK_SOUL, worldEffect.pos.x + ox, worldEffect.pos.y + 0.15, worldEffect.pos.z + oz, 0.0, 0.06, 0.0);
}
}
}
float victimAlpha = (victimOffsetY < -1.4f) ? MathHelper.clamp(1.0f - (-victimOffsetY - 1.4f) / 1.1f, 0.0f, 1.0f) : 1.0f;
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, victimOffsetY, 0.0f, false, false, 0.0f, victimAlpha);
float riftRadius = (progress < 0.18f) ? smoothstep(progress / 0.18f) * 1.75f : (progress > 0.85f ? smoothstep((1.0f - progress) / 0.15f) * 1.75f : 1.75f);
drawGlowingRing(matrices, consumers, 0.015f, riftRadius, riftRadius, 0xEE030E14, 0xFF00E5FF);
drawGlowingRing(matrices, consumers, 0.025f, riftRadius * 0.72f, 0.14f, 0xFF00B8D4, 0xFF84FFFF);
matrices.push();
matrices.translate(0.0f, emergeY, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
matrices.translate(0.0f, 0.0f, -0.58f);
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(bodyPitch));
VertexConsumer wVc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(WARDEN_TEX));
VertexConsumer glowVc = getGlowBuffer(consumers);
// Ноги Вардена
drawTexturedBox(matrices, wVc, -0.26f, 0.406f, 0.0f, 0.187f, 0.406f, 0.187f, 128, 128, 76, 48, 6, 13, 6, 0xFFFFFFFF);
drawTexturedBox(matrices, wVc, 0.26f, 0.406f, 0.0f, 0.187f, 0.406f, 0.187f, 128, 128, 76, 48, 6, 13, 6, 0xFFFFFFFF);
// Широкий торс + светящееся скалк-сердце
drawTexturedBox(matrices, wVc, 0.0f, 1.468f, 0.0f, 0.562f, 0.656f, 0.343f, 128, 128, 0, 0, 18, 21, 11, 0xFFFFFFFF);
drawShaderBox(matrices, glowVc, 0.0f, 1.50f, 0.348f, 0.24f, 0.24f, 0.015f, 0xFF00E5FF);
// Голова и большие уши-сенсоры по бокам
drawTexturedBox(matrices, wVc, 0.0f, 2.625f, 0.0f, 0.50f, 0.50f, 0.312f, 128, 128, 0, 32, 16, 16, 10, 0xFFFFFFFF);
drawTexturedBox(matrices, wVc, -0.812f, 2.75f, 0.0f, 0.312f, 0.312f, 0.031f, 128, 128, 58, 0, 10, 10, 1, 0xFFFFFFFF);
drawTexturedBox(matrices, wVc, 0.812f, 2.75f, 0.0f, 0.312f, 0.312f, 0.031f, 128, 128, 58, 0, 10, 10, 1, 0xFFFFFFFF);
// Мощные руки, обхватывающие цель
for (int side = -1; side <= 1; side += 2) {
matrices.push();
matrices.translate(side * 0.812f, 1.95f, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-62.0f));
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * -14.0f));
drawTexturedBox(matrices, wVc, 0.0f, -0.75f, 0.0f, 0.25f, 0.875f, 0.25f, 128, 128, 44, 50, 8, 28, 8, 0xFFFFFFFF);
matrices.pop();
}
matrices.pop();
}
// =========================================================================
// 6. ДЕТАЛИЗИРОВАННЫЙ ВЗРЫВ КРОВИ (3-СЛОЙНАЯ ЛУЖА + 90 КАПЕЛЬ + ОБЛАКО)
// =========================================================================
private static void renderDetailedBloodExplosion(MatrixStack matrices, VertexConsumerProvider consumers, float p) {
float fade = p > 0.78f ? (1.0f - (p - 0.78f) / 0.22f) : 1.0f;
int deepCrimson = withAlpha(0xFF4A0000, fade * 0.96f);
int richBlood = withAlpha(0xFFB71C1C, fade * 0.94f);
int freshScarlet = withAlpha(0xFFE53935, fade * 0.90f);
int shaderMist = withAlpha(0xFFFF1744, (1.0f - p) * 0.75f);
float puddleR = MathHelper.clamp(p * 3.1f, 0.0f, 1.75f);
drawGlowingRing(matrices, consumers, 0.010f, puddleR, puddleR, richBlood, freshScarlet);
drawGlowingRing(matrices, consumers, 0.013f, puddleR * 0.68f, puddleR * 0.68f, deepCrimson, richBlood);
for (int lobe = 0; lobe < 7; lobe++) {
float la = lobe * 0.897f;
float dist = puddleR * 0.72f;
matrices.push();
matrices.translate(MathHelper.cos(la) * dist, 0.0f, MathHelper.sin(la) * dist);
drawGlowingRing(matrices, consumers, 0.011f, puddleR * 0.34f, puddleR * 0.34f, deepCrimson, richBlood);
matrices.pop();
}
if (p < 0.42f) {
float fp = p / 0.42f;
float mistR = MathHelper.sin(fp * MathHelper.PI) * 1.35f;
drawShaderBox(matrices, getGlowBuffer(consumers), 0.0f, 0.95f, 0.0f, mistR, mistR * 0.85f, mistR, shaderMist);
}
VertexConsumer solidVc = consumers.getBuffer(RenderLayers.debugQuads());
VertexConsumer glowVc = getGlowBuffer(consumers);
for (int i = 0; i < 90; i++) {
float theta = i * 2.39996f;
float speedHoriz = 0.45f + (i % 9) * 0.28f;
float speedVert = 1.1f + (i % 7) * 0.42f;
float t = Math.min(1.0f, p * 1.45f);
float x = MathHelper.cos(theta) * speedHoriz * t;
float z = MathHelper.sin(theta) * speedHoriz * t;
float rawY = 0.92f + speedVert * t - (2.65f * t * t);
boolean landed = rawY <= 0.02f;
float y = Math.max(0.016f, rawY);
float baseSize = 0.035f + (i % 4) * 0.018f;
float dropW = landed ? (baseSize * 1.85f) : baseSize;
float dropH = landed ? 0.012f : (baseSize * 1.35f);
int dropCol = (i % 3 == 0) ? deepCrimson : ((i % 3 == 1) ? richBlood : freshScarlet);
drawPrismBoxTo(matrices, solidVc, x, y, z, dropW, dropH, dropW, dropCol);
if (!landed && i % 3 == 0) {
drawShaderBox(matrices, glowVc, x, y, z, dropW * 0.65f, dropH * 0.65f, dropW * 0.65f, shaderMist);
}
}
}
// =========================================================================
// 6 НОВЫХ ШЕЙДЕРНЫХ ЗИМНИХ КИЛЛ-ЭФФЕКТОВ (17..22)
// =========================================================================
private static void renderNewYearFirework(MatrixStack matrices, VertexConsumerProvider consumers, Identifier tex, VictimModelType modelType, float p, float yaw) {
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, 0.0f, 0.0f, false, false, 0.0f, Math.max(0.0f, 1.0f - p * 1.6f));
VertexConsumer glowVc = getGlowBuffer(consumers);
float launchPhase = 0.34f;
if (p < launchPhase) {
float t = p / launchPhase;
float ry = t * 4.4f;
drawShaderBox(matrices, glowVc, 0.0f, ry, 0.0f, 0.08f, 0.22f, 0.08f, 0xFFFF1744);
for (int i = 0; i < 10; i++) {
float ty = Math.max(0.0f, ry - i * 0.25f);
drawShaderBox(matrices, glowVc, MathHelper.sin(i + p * 30.0f) * 0.06f, ty, MathHelper.cos(i + p * 30.0f) * 0.06f, 0.05f, 0.05f, 0.05f, 0xFFFFD54F);
}
} else {
float bp = (p - launchPhase) / (1.0f - launchPhase);
float alpha = 1.0f - bp;
int[] colors = {0xFFFF1744, 0xFFFFEA00, 0xFF00E5FF, 0xFF00E676, 0xFFD500F9};
for (int i = 0; i < 42; i++) {
float theta = i * 2.39996f;
float yDir = 1.0f - (i / 41.0f) * 2.0f;
float radAtY = MathHelper.sqrt(Math.max(0.0f, 1.0f - yDir * yDir));
float dist = smoothstep(Math.min(1.0f, bp * 1.4f)) * 2.6f;
float x = MathHelper.cos(theta) * radAtY * dist;
float y = 4.4f + yDir * dist - (bp * bp * 1.4f);
float z = MathHelper.sin(theta) * radAtY * dist;
int col = withAlpha(colors[i % colors.length], alpha);
drawShaderBox(matrices, glowVc, x, y, z, 0.11f * (1.0f - bp * 0.4f), 0.11f * (1.0f - bp * 0.4f), 0.11f * (1.0f - bp * 0.4f), col);
}
}
}
private static void renderIceCryptFreeze(MatrixStack matrices, VertexConsumerProvider consumers, Identifier tex, VictimModelType modelType, float p, float yaw) {
VertexConsumer glowVc = getGlowBuffer(consumers);
if (p < 0.72f) {
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, 0.0f, 0.0f, false, false, 0.0f, 1.0f);
float grow = smoothstep(Math.min(1.0f, p / 0.22f));
drawShaderBox(matrices, glowVc, 0.0f, 1.05f * grow, 0.0f, 0.56f * grow, 1.08f * grow, 0.56f * grow, 0x8840C4FF);
drawShaderBox(matrices, glowVc, 0.0f, 1.05f * grow, 0.0f, 0.46f * grow, 0.98f * grow, 0.46f * grow, 0xAAE1F5FE);
drawGlowingRing(matrices, consumers, 0.04f, grow * 2.2f, 0.16f, 0xFF00E5FF, 0xFFFFFFFF);
} else {
float shatter = (p - 0.72f) / 0.28f;
renderBurstSpheres(matrices, consumers, shatter, 0xFF80D8FF, 32);
}
}
private static void renderSantaSleighFlyby(MatrixStack matrices, VertexConsumerProvider consumers, Identifier tex, VictimModelType modelType, float p, float yaw) {
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, 0.0f, 0.0f, false, false, 0.0f, 1.0f - p);
VertexConsumer glowVc = getGlowBuffer(consumers);
float zPos = MathHelper.lerp(p, -5.5f, 5.5f);
float yPos = 2.6f + MathHelper.sin(p * MathHelper.PI * 2.0f) * 0.35f;
matrices.push();
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
matrices.translate(0.0f, yPos, zPos);
drawShaderBox(matrices, glowVc, 0.0f, 0.0f, 0.0f, 0.42f, 0.24f, 0.65f, 0xFFFF1744);
drawShaderBox(matrices, glowVc, -0.38f, -0.26f, 0.0f, 0.05f, 0.05f, 0.85f, 0xFFFFD54F);
drawShaderBox(matrices, glowVc, 0.38f, -0.26f, 0.0f, 0.05f, 0.05f, 0.85f, 0xFFFFD54F);
drawShaderBox(matrices, glowVc, -0.24f, 0.08f, 1.25f, 0.12f, 0.18f, 0.28f, 0xFFFFB300);
drawShaderBox(matrices, glowVc, 0.24f, 0.08f, 1.25f, 0.12f, 0.18f, 0.28f, 0xFFFFB300);
matrices.pop();
for (int i = 0; i < 18; i++) {
float sp = (p * 1.4f + i * 0.05f) % 1.0f;
float sx = MathHelper.sin(i * 1.9f) * 0.7f;
float sz = MathHelper.lerp(p, -5.0f, 5.0f) - i * 0.22f;
float sy = yPos * (1.0f - sp * 0.75f);
drawShaderBox(matrices, glowVc, sx, sy, sz, 0.06f, 0.06f, 0.06f, withAlpha(0xFFFFEA00, 1.0f - sp));
}
}
private static void renderGiftBoxesExplosion(MatrixStack matrices, VertexConsumerProvider consumers, Identifier tex, VictimModelType modelType, float p, float yaw) {
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, 0.0f, 0.0f, false, false, 0.0f, Math.max(0.0f, 1.0f - p * 1.8f));
VertexConsumer glowVc = getGlowBuffer(consumers);
int[] boxColors = {0xFFFF1744, 0xFF00E676, 0xFF2979FF, 0xFFD500F9};
for (int i = 0; i < 14; i++) {
float ang = i * (MathHelper.TAU / 14.0f);
float t = Math.min(1.0f, p * 1.3f);
float r = (0.7f + (i % 3) * 0.45f) * t;
float y = Math.max(0.14f, 0.9f + (1.4f + (i % 4) * 0.3f) * t - 2.3f * t * t);
float x = MathHelper.cos(ang) * r;
float z = MathHelper.sin(ang) * r;
matrices.push();
matrices.translate(x, y, z);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(p * 320.0f + i * 40.0f));
drawShaderBox(matrices, glowVc, 0.0f, 0.0f, 0.0f, 0.14f, 0.14f, 0.14f, boxColors[i % boxColors.length]);
drawShaderBox(matrices, glowVc, 0.0f, 0.0f, 0.0f, 0.15f, 0.03f, 0.15f, 0xFFFFEA00);
matrices.pop();
}
}
private static void renderBlizzardVortex(MatrixStack matrices, VertexConsumerProvider consumers, Identifier tex, VictimModelType modelType, float p, float yaw) {
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw + p * 720.0f, p * 2.4f, 0.0f, false, false, 0.0f, 1.0f - p);
VertexConsumer glowVc = getGlowBuffer(consumers);
float alpha = 1.0f - p;
for (int i = 0; i < 24; i++) {
float h = (i / 24.0f) * 3.4f;
float r = 0.3f + (i / 24.0f) * 1.15f;
float ang = p * 20.0f + i * 0.75f;
int col = (i % 2 == 0) ? 0xFFFFFFFF : 0xFF80D8FF;
drawShaderBox(matrices, glowVc, MathHelper.cos(ang) * r, h, MathHelper.sin(ang) * r, 0.12f, 0.12f, 0.12f, withAlpha(col, alpha));
}
}
private static void renderIceMeteorStrike(MatrixStack matrices, VertexConsumerProvider consumers, Identifier tex, VictimModelType modelType, float p, float yaw) {
float impact = 0.42f;
VertexConsumer glowVc = getGlowBuffer(consumers);
if (p < impact) {
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, 0.0f, 0.0f, false, false, 0.0f, 1.0f);
float t = p / impact;
float my = MathHelper.lerp(t, 9.5f, 0.6f);
float mx = MathHelper.lerp(t, -4.5f, 0.0f);
drawShaderBox(matrices, glowVc, mx, my, 0.0f, 0.55f, 0.55f, 0.55f, 0xFF00E5FF);
drawShaderBox(matrices, glowVc, mx, my, 0.0f, 0.35f, 0.35f, 0.35f, 0xFFFFFFFF);
} else {
float bp = (p - impact) / (1.0f - impact);
drawGlowingRing(matrices, consumers, 0.05f, bp * 4.2f, 0.28f, withAlpha(0xFF00E5FF, 1.0f - bp), withAlpha(0xFFFFFFFF, 1.0f - bp));
renderBurstSpheres(matrices, consumers, bp, 0xFF40C4FF, 30);
}
}
// =========================================================================
// 11. ЦЕПИ ТЬМЫ + 12. САКУРА
// =========================================================================
private static void renderChainsPullUnderFloor(MatrixStack matrices, VertexConsumerProvider consumers, Identifier tex, VictimModelType modelType, float p, float yaw) {
float grabPhase = 0.32f;
float victimSinkY = 0.0f;
float victimAlpha = 1.0f;
if (p > grabPhase) {
float pullT = smoothstep((p - grabPhase) / (1.0f - grabPhase));
victimSinkY = -2.35f * pullT;
victimAlpha = MathHelper.clamp(1.0f - Math.max(0.0f, (pullT - 0.55f) / 0.45f), 0.0f, 1.0f);
}
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, victimSinkY, 0.0f, false, false, 0.0f, victimAlpha);
float portalR = (p < 0.18f) ? smoothstep(p / 0.18f) * 1.45f : (p > 0.85f ? smoothstep((1.0f - p) / 0.15f) * 1.45f : 1.45f);
drawGlowingRing(matrices, consumers, 0.015f, portalR, portalR, 0xEE0B0510, 0xFFFF5722);
drawGlowingRing(matrices, consumers, 0.025f, portalR * 0.65f, 0.10f, 0xFFFF1744, 0xFFFFD54F);
int metalDark = 0xFF1F2430;
int metalLight = 0xFF90A4AE;
int shaderGlow = 0xFFFF5722;
VertexConsumer solidVc = consumers.getBuffer(RenderLayers.debugQuads());
VertexConsumer glowVc = getGlowBuffer(consumers);
for (int c = 0; c < 4; c++) {
float baseAng = c * MathHelper.HALF_PI + 0.78f;
float targetY = Math.max(-1.8f, (0.75f + (c % 2) * 0.45f) + victimSinkY);
float extend = MathHelper.clamp(p / grabPhase, 0.0f, 1.0f);
int links = 14;
int visibleLinks = (int) (links * extend);
for (int l = 0; l < visibleLinks; l++) {
float t = l / (float) (links - 1);
float r = MathHelper.lerp(t, 1.25f, 0.26f);
float y = MathHelper.lerp(t, -0.15f, targetY);
if (y < -0.25f) continue;
float x = MathHelper.cos(baseAng) * r;
float z = MathHelper.sin(baseAng) * r;
matrices.push();
matrices.translate(x, y, z);
matrices.multiply(RotationAxis.POSITIVE_Y.rotation(-baseAng));
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(25.0f));
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees((l % 2 == 0) ? 0.0f : 90.0f));
drawPrismBoxTo(matrices, solidVc, 0.0f, 0.045f, 0.0f, 0.075f, 0.018f, 0.018f, metalLight);
drawPrismBoxTo(matrices, solidVc, 0.0f, -0.045f, 0.0f, 0.075f, 0.018f, 0.018f, metalDark);
drawPrismBoxTo(matrices, solidVc, -0.065f, 0.0f, 0.0f, 0.018f, 0.045f, 0.018f, metalLight);
drawPrismBoxTo(matrices, solidVc, 0.065f, 0.0f, 0.0f, 0.018f, 0.045f, 0.018f, metalDark);
drawShaderBox(matrices, glowVc, 0.0f, 0.0f, 0.0f, 0.055f, 0.032f, 0.010f, shaderGlow);
matrices.pop();
}
}
if (0.95f + victimSinkY > -0.25f) {
drawGlowingRing(matrices, consumers, 0.95f + victimSinkY, 0.34f, 0.06f, shaderGlow, 0xFFFFEA00);
}
}
private static void renderRealSakuraTreeAndPetals(MatrixStack matrices, VertexConsumerProvider consumers, float p) {
float grow = MathHelper.clamp(p * 2.5f, 0.0f, 1.0f);
float fade = p > 0.78f ? (1.0f - (p - 0.78f) / 0.22f) : 1.0f;
int barkCol = withAlpha(0xFF4E342E, fade);
int blossomDeep = withAlpha(0xFFF06292, fade);
int blossomSoft = withAlpha(0xFFF8BBD0, fade);
int blossomWhite = withAlpha(0xFFFFF0F5, fade);
VertexConsumer solidVc = consumers.getBuffer(RenderLayers.debugQuads());
VertexConsumer glowVc = getGlowBuffer(consumers);
matrices.push();
matrices.translate(-0.55f, 0.0f, -0.35f);
matrices.scale(grow, grow, grow);
drawPrismBoxTo(matrices, solidVc, 0.0f, 0.55f, 0.0f, 0.11f, 0.55f, 0.11f, barkCol);
drawPrismBoxTo(matrices, solidVc, 0.12f, 1.35f, 0.08f, 0.085f, 0.45f, 0.085f, barkCol);
drawPrismBoxTo(matrices, solidVc, -0.32f, 1.55f, 0.0f, 0.34f, 0.055f, 0.055f, barkCol);
drawPrismBoxTo(matrices, solidVc, 0.42f, 1.72f, 0.15f, 0.36f, 0.055f, 0.055f, barkCol);
drawShaderBox(matrices, glowVc, 0.15f, 2.05f, 0.10f, 0.62f, 0.26f, 0.62f, blossomDeep);
drawShaderBox(matrices, glowVc, -0.45f, 1.75f, 0.0f, 0.48f, 0.22f, 0.48f, blossomSoft);
drawShaderBox(matrices, glowVc, 0.62f, 1.90f, 0.20f, 0.52f, 0.22f, 0.52f, blossomSoft);
drawShaderBox(matrices, glowVc, 0.12f, 2.26f, 0.08f, 0.38f, 0.16f, 0.38f, blossomWhite);
matrices.pop();
for (int i = 0; i < 24; i++) {
float ang = i * 0.9f + p * 6.5f;
float r = 0.35f + (i % 5) * 0.24f;
float y = 2.3f * (1.0f - ((p * 1.1f + (i % 4) * 0.18f) % 1.0f));
int petalCol = (i % 2 == 0) ? blossomSoft : blossomDeep;
matrices.push();
matrices.translate(MathHelper.cos(ang) * r, y, MathHelper.sin(ang) * r);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(p * 360.0f + i * 35.0f));
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(35.0f));
drawShaderBox(matrices, glowVc, 0.0f, 0.0f, 0.0f, 0.065f, 0.012f, 0.045f, petalCol);
matrices.pop();
}
}
private static void drawDetailedShahedModel(MatrixStack matrices, VertexConsumerProvider consumers, float time) {
Identifier hullTex = Identifier.of("minecraft", "textures/block/polished_andesite.png");
VertexConsumer vc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(hullTex));
drawTexturedBox(matrices, vc, 0.0f, 0.0f, 0.0f, 0.14f, 0.11f, 0.85f, 16, 16, 0, 0, 16, 16, 16, 0xFF78808C);
drawTexturedBox(matrices, vc, 0.0f, 0.0f, 0.95f, 0.09f, 0.08f, 0.18f, 16, 16, 0, 0, 16, 16, 16, 0xFFE53935);
drawTexturedBox(matrices, vc, 0.0f, 0.0f, 1.12f, 0.045f, 0.045f, 0.08f, 16, 16, 0, 0, 16, 16, 16, 0xFFB71C1C);
for (int i = 0; i < 6; i++) {
float t = i / 5.0f;
float span = MathHelper.lerp(t, 0.98f, 0.16f);
float zPos = MathHelper.lerp(t, -0.55f, 0.65f);
int wingTint = (i % 2 == 0) ? 0xFF8C94A0 : 0xFF6A727E;
drawTexturedBox(matrices, vc, 0.0f, 0.0f, zPos, span, 0.025f, 0.14f, 16, 16, 0, 0, 16, 16, 16, wingTint);
}
drawTexturedBox(matrices, vc, -0.94f, 0.09f, -0.55f, 0.02f, 0.15f, 0.17f, 16, 16, 0, 0, 16, 16, 16, 0xFFD32F2F);
drawTexturedBox(matrices, vc, 0.94f, 0.09f, -0.55f, 0.02f, 0.15f, 0.17f, 16, 16, 0, 0, 16, 16, 16, 0xFFD32F2F);
drawTexturedBox(matrices, vc, 0.0f, 0.0f, -0.86f, 0.08f, 0.08f, 0.10f, 16, 16, 0, 0, 16, 16, 16, 0xFF263238);
matrices.push();
matrices.translate(0.0f, 0.0f, -0.94f);
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(time * 3800.0f));
drawShaderBox(matrices, getGlowBuffer(consumers), 0.0f, 0.0f, 0.0f, 0.34f, 0.035f, 0.015f, 0xFFECEFF1);
matrices.pop();
}
private static void renderRealEntityDummy(MatrixStack matrices, VertexConsumerProvider consumers, Identifier tex, VictimModelType type, float yaw, float offsetY, float walkForwardZ, boolean walking, boolean ragdollPose, float tumblePitch, float alpha) {
if (alpha <= 0.02f) return;
matrices.push();
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
matrices.translate(0.0f, offsetY, walkForwardZ);
if (ragdollPose) {
matrices.translate(0.0f, 0.95f, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(tumblePitch));
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(tumblePitch * 0.35f));
matrices.translate(0.0f, -0.95f, 0.0f);
}
float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
float limbSwing = walking ? MathHelper.sin(time * 14.0f) * 44.0f : 0.0f;
int col = withAlpha(0xFFFFFFFF, alpha);
VertexConsumer vc = consumers.getBuffer(RenderLayers.entityTranslucent(tex));
if (type == VictimModelType.CREEPER) {
drawTexturedBox(matrices, vc, 0.0f, 1.375f, 0.0f, 0.25f, 0.25f, 0.25f, 64, 32, 0, 0, 8, 8, 8, col);
drawTexturedBox(matrices, vc, 0.0f, 0.75f, 0.0f, 0.25f, 0.375f, 0.125f, 64, 32, 16, 16, 8, 12, 4, col);
drawTexturedBox(matrices, vc, -0.125f, 0.1875f, 0.18f, 0.125f, 0.1875f, 0.125f, 64, 32, 0, 16, 4, 6, 4, col);
drawTexturedBox(matrices, vc, 0.125f, 0.1875f, 0.18f, 0.125f, 0.1875f, 0.125f, 64, 32, 0, 16, 4, 6, 4, col);
drawTexturedBox(matrices, vc, -0.125f, 0.1875f, -0.18f, 0.125f, 0.1875f, 0.125f, 64, 32, 0, 16, 4, 6, 4, col);
drawTexturedBox(matrices, vc, 0.125f, 0.1875f, -0.18f, 0.125f, 0.1875f, 0.125f, 64, 32, 0, 16, 4, 6, 4, col);
matrices.pop();
return;
}
int texH = (type == VictimModelType.SKELETON) ? 32 : 64;
float limbHalfThick = (type == VictimModelType.SKELETON) ? 0.0625f : 0.125f;
drawTexturedBox(matrices, vc, 0.0f, 1.625f, 0.0f, 0.25f, 0.25f, 0.25f, 64, texH, 0, 0, 8, 8, 8, col);
drawTexturedBox(matrices, vc, 0.0f, 1.00f, 0.0f, 0.25f, 0.375f, 0.125f, 64, texH, 16, 16, 8, 12, 4, col);
for (int side = -1; side <= 1; side += 2) {
matrices.push();
matrices.translate(side * (0.25f + limbHalfThick), 1.35f, 0.0f);
if (ragdollPose) {
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 125.0f));
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(side * 25.0f));
} else if (type == VictimModelType.ZOMBIE) {
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-85.0f + side * limbSwing * 0.25f));
} else {
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(side * -limbSwing));
}
int u = (type == VictimModelType.PLAYER && side == 1) ? 32 : 40;
int v = (type == VictimModelType.PLAYER && side == 1) ? 48 : 16;
int armW = (type == VictimModelType.SKELETON) ? 2 : 4;
drawTexturedBox(matrices, vc, 0.0f, -0.35f, 0.0f, limbHalfThick, 0.375f, limbHalfThick, 64, texH, u, v, armW, 12, armW, col);
matrices.pop();
}
for (int side = -1; side <= 1; side += 2) {
matrices.push();
matrices.translate(side * 0.125f, 0.625f, 0.0f);
if (ragdollPose) {
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 28.0f));
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(side * -35.0f));
} else {
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(side * limbSwing));
}
int u = (type == VictimModelType.PLAYER && side == 1) ? 16 : 0;
int v = (type == VictimModelType.PLAYER && side == 1) ? 48 : 16;
int legW = (type == VictimModelType.SKELETON) ? 2 : 4;
drawTexturedBox(matrices, vc, 0.0f, -0.3125f, 0.0f, limbHalfThick, 0.3125f, limbHalfThick, 64, texH, u, v, legW, 12, legW, col);
matrices.pop();
}
matrices.pop();
}
private static void drawTexturedBox(MatrixStack matrices, VertexConsumer vc,
float cx, float cy, float cz, float hx, float hy, float hz,
int texW, int texH, int u, int v, int w, int h, int d, int argb) {
Matrix4f mat = matrices.peek().getPositionMatrix();
float x0 = cx - hx, x1 = cx + hx;
float y0 = cy - hy, y1 = cy + hy;
float z0 = cz - hz, z1 = cz + hz;
putTexQuad(vc, mat, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1,
(u + d) / (float) texW, (v + d) / (float) texH, (u + d + w) / (float) texW, (v + d + h) / (float) texH, argb, 0, 0, 1);
putTexQuad(vc, mat, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0,
(u + d + w + d) / (float) texW, (v + d) / (float) texH, (u + d + w + d + w) / (float) texW, (v + d + h) / (float) texH, argb, 0, 0, -1);
putTexQuad(vc, mat, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0,
(u + d) / (float) texW, v / (float) texH, (u + d + w) / (float) texW, (v + d) / (float) texH, argb, 0, 1, 0);
putTexQuad(vc, mat, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1,
(u + d + w) / (float) texW, v / (float) texH, (u + d + w + w) / (float) texW, (v + d) / (float) texH, argb, 0, -1, 0);
putTexQuad(vc, mat, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1,
u / (float) texW, (v + d) / (float) texH, (u + d) / (float) texW, (v + d + h) / (float) texH, argb, -1, 0, 0);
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
private static void renderLightning(MatrixStack matrices, VertexConsumerProvider consumers, float p, int color) {
float alpha = 1.0f - p;
int col = withAlpha(color, alpha);
float y = 0.0f, x = 0.0f, z = 0.0f;
VertexConsumer vc = getGlowBuffer(consumers);
for (int i = 0; i < 8; i++) {
float nextY = y + 1.1f;
float nextX = MathHelper.sin(i * 2.1f + p * 12.0f) * 0.35f;
float nextZ = MathHelper.cos(i * 1.7f + p * 12.0f) * 0.35f;
drawBeam(matrices, vc, x, y, z, nextX, nextY, nextZ, 0.09f * (1.0f - p * 0.5f), col);
x = nextX; y = nextY; z = nextZ;
}
drawGlowingRing(matrices, consumers, 0.05f, p * 2.5f, 0.14f, col, withAlpha(0xFFFFFFFF, alpha));
}
private static void renderSoulAscension(MatrixStack matrices, VertexConsumerProvider consumers, float p, int color) {
float alpha = 1.0f - p;
VertexConsumer vc = getGlowBuffer(consumers);
for (int i = 0; i < 8; i++) {
float angle = p * 8.0f + i * (MathHelper.TAU / 8.0f);
float r = 0.45f + p * 0.3f;
float y = p * 3.2f + (i % 3) * 0.25f;
drawShaderBox(matrices, vc, MathHelper.cos(angle) * r, y, MathHelper.sin(angle) * r, 0.14f, 0.14f, 0.14f, withAlpha(color, alpha));
}
}
private static void renderBlackHole(MatrixStack matrices, VertexConsumerProvider consumers, float p) {
float scale = (p < 0.7f) ? smoothstep(p / 0.7f) : (1.0f - (p - 0.7f) / 0.3f);
matrices.push();
matrices.translate(0.0f, 1.2f, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(p * 540.0f));
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(25.0f));
drawPrismBoxTo(matrices, consumers.getBuffer(RenderLayers.debugQuads()), 0.0f, 0.0f, 0.0f, 0.45f * scale, 0.45f * scale, 0.45f * scale, 0xFF050508);
drawGlowingRing(matrices, consumers, 0.0f, 1.4f * scale, 0.28f * scale, 0xFF7B2CBF, 0xFFFF9E00);
matrices.pop();
}
private static void renderTornado(MatrixStack matrices, VertexConsumerProvider consumers, float p, int color) {
float alpha = 1.0f - p;
VertexConsumer vc = getGlowBuffer(consumers);
for (int i = 0; i < 12; i++) {
float h = (i / 12.0f) * 3.0f;
float r = 0.25f + (i / 12.0f) * 0.95f;
float angle = p * 18.0f + i * 0.9f;
drawShaderBox(matrices, vc, MathHelper.cos(angle) * r, h, MathHelper.sin(angle) * r, 0.18f, 0.1f, 0.18f, withAlpha(color, alpha));
}
}
private static void renderOrbitalLaser(MatrixStack matrices, VertexConsumerProvider consumers, float p, int color) {
float width = (1.0f - p) * 0.55f;
VertexConsumer vc = getGlowBuffer(consumers);
drawShaderBox(matrices, vc, 0.0f, 6.0f, 0.0f, width, 6.0f, width, withAlpha(color, 0.85f * (1.0f - p)));
drawShaderBox(matrices, vc, 0.0f, 6.0f, 0.0f, width * 0.45f, 6.0f, width * 0.45f, withAlpha(0xFFFFFFFF, 1.0f - p));
drawGlowingRing(matrices, consumers, 0.05f, p * 3.2f, 0.18f, withAlpha(color, 1.0f - p), 0x00000000);
}
private static void renderBurstSpheres(MatrixStack matrices, VertexConsumerProvider consumers, float p, int color, int count) {
float alpha = 1.0f - p;
VertexConsumer vc = getGlowBuffer(consumers);
for (int i = 0; i < count; i++) {
float theta = (i * 2.39996f);
float yDir = 1.0f - (i / (float) (count - 1)) * 2.0f;
float radiusAtY = MathHelper.sqrt(Math.max(0.0f, 1.0f - yDir * yDir));
float dist = p * 2.4f;
float x = MathHelper.cos(theta) * radiusAtY * dist;
float y = 1.0f + yDir * dist - (p * p * 1.1f);
float z = MathHelper.sin(theta) * radiusAtY * dist;
drawShaderBox(matrices, vc, x, Math.max(0.05f, y), z, 0.12f * (1.0f - p * 0.5f), 0.12f * (1.0f - p * 0.5f), 0.12f * (1.0f - p * 0.5f), withAlpha(color, alpha));
}
}
private static void renderPrismPillar(MatrixStack matrices, VertexConsumerProvider consumers, float p, int color, float radius, float height) {
float alpha = (p < 0.7f) ? 0.65f : (1.0f - (p - 0.7f) / 0.3f) * 0.65f;
drawShaderBox(matrices, getGlowBuffer(consumers), 0.0f, height * 0.5f, 0.0f, radius * 0.5f, height * 0.5f, radius * 0.5f, withAlpha(color, alpha));
}
private static void renderFirePillar(MatrixStack matrices, VertexConsumerProvider consumers, float p) {
float alpha = 1.0f - p;
VertexConsumer vc = getGlowBuffer(consumers);
for (int i = 0; i < 14; i++) {
float angle = i * 0.52f + p * 10.0f;
float r = 0.5f * (1.0f - p * 0.4f);
float y = ((p * 2.5f + i * 0.25f) % 2.8f);
int col = (i % 2 == 0) ? 0xFFFF6D00 : 0xFFFFD600;
drawShaderBox(matrices, vc, MathHelper.cos(angle) * r, y, MathHelper.sin(angle) * r, 0.16f, 0.24f, 0.16f, withAlpha(col, alpha));
}
}
private static void renderEnderRift(MatrixStack matrices, VertexConsumerProvider consumers, float p) {
float scale = MathHelper.sin(p * MathHelper.PI);
matrices.push();
matrices.translate(0.0f, 1.1f, -0.45f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(p * 360.0f));
drawShaderBox(matrices, getGlowBuffer(consumers), 0.0f, 0.0f, 0.0f, 0.08f, 1.1f * scale, 0.65f * scale, 0xDD9D4EDD);
drawPrismBoxTo(matrices, consumers.getBuffer(RenderLayers.debugQuads()), 0.0f, 0.0f, 0.0f, 0.04f, 0.9f * scale, 0.35f * scale, 0xFF10002B);
matrices.pop();
}
private static void renderPhantomWraith(MatrixStack matrices, VertexConsumerProvider consumers, float p) {
float alpha = 1.0f - p;
float y = 0.6f + p * 2.6f;
matrices.push();
matrices.translate(MathHelper.sin(p * 10.0f) * 0.3f, y, MathHelper.cos(p * 10.0f) * 0.3f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(p * 420.0f));
drawShaderBox(matrices, getGlowBuffer(consumers), 0.0f, 0.0f, 0.0f, 0.35f, 0.45f, 0.25f, withAlpha(0xFF76FF03, alpha * 0.7f));
matrices.pop();
}
private static void renderSonicPulse(MatrixStack matrices, VertexConsumerProvider consumers, float p) {
float alpha = 1.0f - p;
for (int ring = 0; ring < 3; ring++) {
float rp = MathHelper.clamp(p * 1.3f - ring * 0.15f, 0.0f, 1.0f);
if (rp > 0.0f) {
drawGlowingRing(matrices, consumers, 0.9f, rp * 2.6f, 0.14f, withAlpha(0xFFFF9100, alpha), withAlpha(0xFFFFEA00, alpha));
}
}
}
private static void drawGlowingRing(MatrixStack matrices, VertexConsumerProvider consumers, float y, float radius, float thickness, int innerCol, int outerCol) {
if (radius <= 0.01f) return;
VertexConsumer vc = getGlowBuffer(consumers);
Matrix4f mat = matrices.peek().getPositionMatrix();
int segments = 36;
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
private static void drawBeam(MatrixStack matrices, VertexConsumer vc, float x1, float y1, float z1, float x2, float y2, float z2, float halfW, int color) {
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
private static void drawShaderBox(MatrixStack matrices, VertexConsumer vc, float cx, float cy, float cz, float hx, float hy, float hz, int color) {
drawPrismBoxTo(matrices, vc, cx, cy, cz, hx, hy, hz, color);
}
private static void drawPrismBoxTo(MatrixStack matrices, VertexConsumer vc, float cx, float cy, float cz, float hx, float hy, float hz, int color) {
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
