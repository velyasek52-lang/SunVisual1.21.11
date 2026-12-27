package com.sunvisuals.render;

import com.sunvisuals.SunFont;
import com.sunvisuals.SunRender2D;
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

    // === 16 КИЛЛ-ЭФФЕКТОВ НА РУССКОМ (УНИКАЛЬНЫЕ ЦВЕТА, ЦЕПИ, САКУРА, ШАХЕД, ВАРДЕН С НОГАМИ) ===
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
            "16. Захват Вардена"
    };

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
    private static String activeBannerPhrase = "";
    private static long bannerExpireMs = 0L;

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
            this.effectId = MathHelper.clamp(effectId, 1, 16);
            this.startTimeMs = System.currentTimeMillis();
            this.durationMs = (this.effectId == 15 || this.effectId == 16) ? 3500L : 2200L;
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

    /**
     * Определяет реальную модель и текстуру убитого моба или игрока!
     */
    public static void spawn(Entity victim) {
        if (victim == null) return;
        Vec3d pos = victim.getEntityPos();
        float yaw = victim.getYaw();

        Identifier tex = DefaultSkinHelper.getSteve().body().texturePath();
        VictimModelType type = VictimModelType.PLAYER;

        if (victim instanceof AbstractClientPlayerEntity player) {
            tex = player.getSkin().body().texturePath();
            type = VictimModelType.PLAYER;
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

        SunRender2D.drawRoundedRect(ctx, x, y, boxW, 20, 6, (Math.min(a, 195) << 24) | 0x0B0E17);
        SunRender2D.drawRoundedOutline(ctx, x, y, boxW, 20, 6, (a << 24) | (VisualConfig.INSTANCE.accentColor & 0x00FFFFFF));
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
            renderSingleEffect(matrices, consumers, effect.effectId, effect.getProgress(), effect.yaw, effect.entityTexture, effect.modelType, false, effect);
            matrices.pop();
        }
    }

    public static void renderGuiPreview(MatrixStack matrices, VertexConsumerProvider consumers, int effectId, float cycleProgress) {
        MinecraftClient client = MinecraftClient.getInstance();
        Identifier skin = (client != null && client.player != null)
? client.player.getSkin().body().texturePath()
: DefaultSkinHelper.getSteve().body().texturePath();
renderSingleEffect(matrices, consumers, MathHelper.clamp(effectId, 1, 16), cycleProgress, 0.0f, skin, VictimModelType.PLAYER, true, null);
}
public static void renderSingleEffect(MatrixStack matrices, VertexConsumerProvider consumers, int id, float progress, float yaw, Identifier tex, VictimModelType modelType, boolean isGuiPreview, ActiveKillEffect worldEffect) {
float scale = VisualConfig.INSTANCE.killEffectScale;
matrices.push();
matrices.scale(scale, scale, scale);
switch (id) {
case 1 -> { // 1. Удар Молнии (Ярко-золотой + белый)
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, 0.0f, 0.0f, false, progress < 0.7f ? 1.0f : (1.0f - (progress - 0.7f) / 0.3f));
renderLightning(matrices, consumers, progress, 0xFFFFD600);
}
case 2 -> { // 2. Вознесение Души (Изумрудно-бирюзовый)
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, progress * 1.8f, 0.0f, false, 1.0f - progress);
renderSoulAscension(matrices, consumers, progress, 0xFF00E676);
}
case 3 -> { // 3. Чёрная Дыра (Тёмно-фиолетовый + оранжевый аккреционный диск)
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, progress * 0.6f, 0.0f, false, 1.0f - progress);
renderBlackHole(matrices, consumers, progress);
}
case 4 -> { // 4. Смерч Вихря (Серебристо-серый)
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw + progress * 540.0f, progress * 1.5f, 0.0f, false, 1.0f - progress);
renderTornado(matrices, consumers, progress, 0xFFB0BEC5);
}
case 5 -> { // 5. Орбитальный Лазер (Багрово-красный)
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, 0.0f, 0.0f, false, 1.0f - progress);
renderOrbitalLaser(matrices, consumers, progress, 0xFFFF1744);
}
case 6 -> { // 6. Взрыв Крови (Тёмно-алый)
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, 0.0f, 0.0f, false, Math.max(0.0f, 1.0f - progress * 2.0f));
renderBurstSpheres(matrices, consumers, progress, 0xFFD50000, 22);
}
case 7 -> { // 7. Ледяная Тюрьма (Кристально-ледяной)
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, 0.0f, 0.0f, false, 1.0f - progress * 0.4f);
renderPrismPillar(matrices, consumers, progress, 0xFF40C4FF, 1.2f, 2.2f);
}
case 8 -> { // 8. Огненный Столб (Огненно-оранжевый)
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, 0.0f, 0.0f, false, 1.0f - progress);
renderFirePillar(matrices, consumers, progress);
}
case 9 -> { // 9. Разлом Энда (Неоново-пурпурный)
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, 0.0f, 0.0f, false, 1.0f - progress);
renderEnderRift(matrices, consumers, progress);
}
case 10 -> { // 10. Призрачный Дух (Лаймово-призрачный)
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, progress * 1.2f, 0.0f, false, 1.0f - progress);
renderPhantomWraith(matrices, consumers, progress);
}
case 11 -> { // 11. Цепи Тьмы (Настоящие металлические 3D-цепи со звеньями!)
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, 0.0f, 0.0f, false, 1.0f - progress * 0.5f);
renderDarkChains(matrices, consumers, progress);
}
case 12 -> { // 12. Цветение Сакуры (Настоящее дерево сакуры + розовые лепестки!)
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, 0.0f, 0.0f, false, 1.0f - progress);
renderRealSakuraTreeAndPetals(matrices, consumers, progress);
}
case 13 -> { // 13. Взрыв Кристаллов (Аметистово-розовый)
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, 0.0f, 0.0f, false, Math.max(0.0f, 1.0f - progress * 1.8f));
renderBurstSpheres(matrices, consumers, progress, 0xFFE040FB, 24);
}
case 14 -> { // 14. Звуковой Импульс (Янтарно-золотой)
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, 0.0f, 0.0f, false, 1.0f - progress);
renderSonicPulse(matrices, consumers, progress);
}
case 15 -> renderShahedStrike(matrices, consumers, tex, modelType, progress, yaw, isGuiPreview, worldEffect);
case 16 -> renderWardenAbduction(matrices, consumers, tex, modelType, progress, yaw, isGuiPreview, worldEffect);
}
matrices.pop();
}
// =========================================================================
// 11. ЦЕПИ ТЬМЫ (НАСТОЯЩИЕ 3D-ЦЕПИ СО ЗВЕНЬЯМИ, ОПУТЫВАЮЩИЕ ЖЕРТВУ)
// =========================================================================
private static void renderDarkChains(MatrixStack matrices, VertexConsumerProvider consumers, float p) {
float alpha = p < 0.8f ? 1.0f : (1.0f - (p - 0.8f) / 0.2f);
int metalDark = withAlpha(0xFF263238, alpha);
int metalLight = withAlpha(0xFF78909C, alpha);
int runeGlow = withAlpha(0xFFFF5722, alpha);
// 4 мощные 3D-цепи, тянущиеся из земли по углам и стягивающие жертву
for (int c = 0; c < 4; c++) {
float baseAng = c * MathHelper.HALF_PI + 0.78f;
float startR = 1.65f;
float endR = 0.28f;
float endY = 0.75f + (c % 2) * 0.55f;
int links = 14;
float extend = MathHelper.clamp(p * 2.4f, 0.0f, 1.0f);
int visibleLinks = (int) (links * extend);
for (int l = 0; l < visibleLinks; l++) {
float t = l / (float) (links - 1);
float r = MathHelper.lerp(t, startR, endR);
float y = MathHelper.lerp(t, 0.05f, endY);
float x = MathHelper.cos(baseAng) * r;
float z = MathHelper.sin(baseAng) * r;
matrices.push();
matrices.translate(x, y, z);
matrices.multiply(RotationAxis.POSITIVE_Y.rotation(-baseAng));
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(25.0f));
// Чередование поворота звеньев на 90° (настоящая цепь!)
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees((l % 2 == 0) ? 0.0f : 90.0f));
// 4 стенки звена цепи (отверстие внутри звена)
drawPrismBox(matrices, consumers, 0.0f, 0.045f, 0.0f, 0.075f, 0.018f, 0.018f, metalLight);
drawPrismBox(matrices, consumers, 0.0f, -0.045f, 0.0f, 0.075f, 0.018f, 0.018f, metalDark);
drawPrismBox(matrices, consumers, -0.065f, 0.0f, 0.0f, 0.018f, 0.045f, 0.018f, metalLight);
drawPrismBox(matrices, consumers, 0.065f, 0.0f, 0.0f, 0.018f, 0.045f, 0.018f, metalDark);
matrices.pop();
}
}
// Огненно-рунический замок вокруг торса цели
drawGlowingRing(matrices, consumers, 1.05f, 0.36f, 0.06f, runeGlow, metalLight);
}
// =========================================================================
// 12. ЦВЕТЕНИЕ САКУРЫ (НАСТОЯЩЕЕ ДЕРЕВО САКУРЫ + ВЕТКИ + РОЗОВЫЕ ЛЕПЕСТКИ)
// =========================================================================
private static void renderRealSakuraTreeAndPetals(MatrixStack matrices, VertexConsumerProvider consumers, float p) {
float grow = MathHelper.clamp(p * 2.5f, 0.0f, 1.0f);
float fade = p > 0.78f ? (1.0f - (p - 0.78f) / 0.22f) : 1.0f;
int barkCol = withAlpha(0xFF4E342E, fade);
int blossomDeep = withAlpha(0xFFF06292, fade);
int blossomSoft = withAlpha(0xFFF8BBD0, fade);
int blossomWhite = withAlpha(0xFFFFF0F5, fade);
matrices.push();
matrices.translate(-0.55f, 0.0f, -0.35f);
matrices.scale(grow, grow, grow);
// Изогнутый ствол сакуры
drawPrismBox(matrices, consumers, 0.0f, 0.55f, 0.0f, 0.11f, 0.55f, 0.11f, barkCol);
drawPrismBox(matrices, consumers, 0.12f, 1.35f, 0.08f, 0.085f, 0.45f, 0.085f, barkCol);
// Ветви сакуры в стороны
drawPrismBox(matrices, consumers, -0.32f, 1.55f, 0.0f, 0.34f, 0.055f, 0.055f, barkCol);
drawPrismBox(matrices, consumers, 0.42f, 1.72f, 0.15f, 0.36f, 0.055f, 0.055f, barkCol);
// Пышные многослойные шапки цветов сакуры на ветках
drawPrismBox(matrices, consumers, 0.15f, 2.05f, 0.10f, 0.62f, 0.26f, 0.62f, blossomDeep);
drawPrismBox(matrices, consumers, -0.45f, 1.75f, 0.0f, 0.48f, 0.22f, 0.48f, blossomSoft);
drawPrismBox(matrices, consumers, 0.62f, 1.90f, 0.20f, 0.52f, 0.22f, 0.52f, blossomSoft);
drawPrismBox(matrices, consumers, 0.12f, 2.26f, 0.08f, 0.38f, 0.16f, 0.38f, blossomWhite);
matrices.pop();
// Падающие и кружащиеся лепестки сакуры вокруг
for (int i = 0; i < 22; i++) {
float ang = i * 0.9f + p * 6.5f;
float r = 0.35f + (i % 5) * 0.24f;
float y = 2.3f * (1.0f - ((p * 1.1f + (i % 4) * 0.18f) % 1.0f));
int petalCol = (i % 2 == 0) ? blossomSoft : blossomDeep;
matrices.push();
matrices.translate(MathHelper.cos(ang) * r, y, MathHelper.sin(ang) * r);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(p * 360.0f + i * 35.0f));
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(35.0f));
drawPrismBox(matrices, consumers, 0.0f, 0.0f, 0.0f, 0.065f, 0.012f, 0.045f, petalCol);
matrices.pop();
}
}
// =========================================================================
// 15. ШАХЕД (ДЕТАЛИЗИРОВАННАЯ ТЕКСТУРИРОВАННАЯ МОДЕЛЬ + ЖЕРТВА ИДЁТ ХОДЬБОЙ)
// =========================================================================
private static void renderShahedStrike(MatrixStack matrices, VertexConsumerProvider consumers, Identifier tex, VictimModelType modelType, float progress, float yaw, boolean isGuiPreview, ActiveKillEffect worldEffect) {
MinecraftClient client = MinecraftClient.getInstance();
float impactPoint = 0.68f;
float walkProgress = Math.min(progress, impactPoint) / impactPoint;
float walkDist = walkProgress * 1.75f;
if (progress < impactPoint) {
// Убитый (игрок в скине или зомби/скелет в своей текстуре) идёт обычной ходьбой!
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, 0.0f, walkDist, true, 1.0f);
float droneDistBack = MathHelper.lerp(walkProgress, 9.0f, 0.0f);
float droneHeight = MathHelper.lerp(walkProgress, 10.0f, 1.05f);
matrices.push();
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
matrices.translate(0.0f, droneHeight, walkDist - droneDistBack);
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(48.0f));
drawDetailedShahedModel(matrices, consumers, progress);
matrices.pop();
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
float boom = (progress - impactPoint) / (1.0f - impactPoint);
matrices.push();
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
matrices.translate(0.0f, 0.0f, walkDist);
if (boom < 0.35f) {
renderRealEntityDummy(matrices, consumers, tex, modelType, 0.0f, boom * 2.4f, 0.0f, false, 1.0f - boom / 0.35f);
}
float fireScale = MathHelper.sin(Math.min(1.0f, boom * 1.4f) * MathHelper.PI) * 1.9f;
drawPrismBox(matrices, consumers, 0.0f, 1.0f, 0.0f, fireScale, fireScale, fireScale, withAlpha(0xFFFF5500, 1.0f - boom));
drawPrismBox(matrices, consumers, 0.0f, 1.0f, 0.0f, fireScale * 0.6f, fireScale * 0.6f, fireScale * 0.6f, withAlpha(0xFFFFEA00, 1.0f - boom));
renderBurstSpheres(matrices, consumers, boom, 0xFFFF6D00, 26);
drawGlowingRing(matrices, consumers, 0.06f, boom * 4.2f, 0.30f, withAlpha(0xFFFF3D00, 1.0f - boom), 0x00000000);
matrices.pop();
}
}
private static void drawDetailedShahedModel(MatrixStack matrices, VertexConsumerProvider consumers, float time) {
// Текстурированный композитный корпус (на основе текстуры андезита/железа для фактуры)
Identifier hullTex = Identifier.of("minecraft", "textures/block/polished_andesite.png");
VertexConsumer vc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(hullTex));
// Центральный фюзеляж
drawTexturedBox(matrices, vc, 0.0f, 0.0f, 0.0f, 0.14f, 0.11f, 0.85f, 16, 16, 0, 0, 16, 16, 16, 0xFF78808C);
// Красная боевая часть (носовой обтекатель)
drawTexturedBox(matrices, vc, 0.0f, 0.0f, 0.95f, 0.09f, 0.08f, 0.18f, 16, 16, 0, 0, 16, 16, 16, 0xFFE53935);
drawTexturedBox(matrices, vc, 0.0f, 0.0f, 1.12f, 0.045f, 0.045f, 0.08f, 16, 16, 0, 0, 16, 16, 16, 0xFFB71C1C);
// Треугольное дельта-крыло с камуфляжной разбивкой
for (int i = 0; i < 6; i++) {
float t = i / 5.0f;
float span = MathHelper.lerp(t, 0.98f, 0.16f);
float zPos = MathHelper.lerp(t, -0.55f, 0.65f);
int wingTint = (i % 2 == 0) ? 0xFF8C94A0 : 0xFF6A727E;
drawTexturedBox(matrices, vc, 0.0f, 0.0f, zPos, span, 0.025f, 0.14f, 16, 16, 0, 0, 16, 16, 16, wingTint);
}
// Тёмная передняя кромка крыла и винглеты
drawTexturedBox(matrices, vc, -0.94f, 0.09f, -0.55f, 0.02f, 0.15f, 0.17f, 16, 16, 0, 0, 16, 16, 16, 0xFFD32F2F);
drawTexturedBox(matrices, vc, 0.94f, 0.09f, -0.55f, 0.02f, 0.15f, 0.17f, 16, 16, 0, 0, 16, 16, 16, 0xFFD32F2F);
// Мотогондола и крутящийся двухлопастной винт сзади
drawTexturedBox(matrices, vc, 0.0f, 0.0f, -0.86f, 0.08f, 0.08f, 0.10f, 16, 16, 0, 0, 16, 16, 16, 0xFF263238);
matrices.push();
matrices.translate(0.0f, 0.0f, -0.94f);
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(time * 3800.0f));
drawPrismBox(matrices, consumers, 0.0f, 0.0f, 0.0f, 0.34f, 0.035f, 0.015f, 0xFFECEFF1);
matrices.pop();
}
// =========================================================================
// 16. ЗАХВАТ ВАРДЕНА (ПОЛНОЦЕННЫЙ ВАРДЕН С НОГАМИ + КРАСИВЫЙ СКАЛК-КРУГ)
// =========================================================================
private static void renderWardenAbduction(MatrixStack matrices, VertexConsumerProvider consumers, Identifier tex, VictimModelType modelType, float progress, float yaw, boolean isGuiPreview, ActiveKillEffect worldEffect) {
MinecraftClient client = MinecraftClient.getInstance();
float emergeY;
float bodyPitch = 0.0f;
float victimOffsetY = 0.0f;
if (progress < 0.35f) {
float t = smoothstep(progress / 0.35f);
emergeY = MathHelper.lerp(t, -3.4f, 0.0f);
bodyPitch = MathHelper.lerp(t, 24.0f, 0.0f);
} else if (progress < 0.55f) {
float t = (progress - 0.35f) / 0.20f;
emergeY = 0.0f;
bodyPitch = MathHelper.sin(t * MathHelper.PI) * 16.0f;
} else {
float t = smoothstep((progress - 0.55f) / 0.45f);
emergeY = MathHelper.lerp(t, 0.0f, -3.5f);
victimOffsetY = MathHelper.lerp(t, 0.0f, -2.5f);
bodyPitch = MathHelper.lerp(t, 0.0f, -18.0f);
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
// Стоящий двойник убитого в его родной модели и текстуре
float victimAlpha = (progress > 0.65f) ? MathHelper.clamp(1.0f - (progress - 0.65f) / 0.35f, 0.0f, 1.0f) : 1.0f;
renderRealEntityDummy(matrices, consumers, tex, modelType, yaw, victimOffsetY, 0.0f, false, victimAlpha);
// Многослойный красивый скалк-круг на земле
float riftRadius = (progress < 0.2f)
? smoothstep(progress / 0.2f) * 1.65f
: (progress > 0.85f ? smoothstep((1.0f - progress) / 0.15f) * 1.65f : 1.65f);
drawGlowingRing(matrices, consumers, 0.015f, riftRadius, riftRadius, 0xEE030E14, 0xFF00E5FF);
drawGlowingRing(matrices, consumers, 0.025f, riftRadius * 0.72f, 0.12f, 0xFF00B8D4, 0xFF84FFFF);
// Полноценный 3D-Варден С НОГАМИ, торсом, головой, рогами и руками!
matrices.push();
matrices.translate(0.0f, emergeY, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
matrices.translate(0.0f, 0.0f, -0.65f);
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(bodyPitch));
VertexConsumer wVc = consumers.getBuffer(RenderLayers.entityTranslucent(WARDEN_TEX));
// 1. Две мощные ноги Вардена (от земли y=0 до y=0.82)
drawTexturedBox(matrices, wVc, -0.28f, 0.41f, 0.0f, 0.19f, 0.41f, 0.20f, 128, 128, 76, 48, 6, 13, 6, 0xFFFFFFFF);
drawTexturedBox(matrices, wVc, 0.28f, 0.41f, 0.0f, 0.19f, 0.41f, 0.20f, 128, 128, 76, 48, 6, 13, 6, 0xFFFFFFFF);
// 2. Широкий торс Вардена (от y=0.82 до y=2.22)
drawTexturedBox(matrices, wVc, 0.0f, 1.52f, 0.0f, 0.56f, 0.70f, 0.34f, 128, 128, 0, 0, 18, 21, 11, 0xFFFFFFFF);
// 3. Голова Вардена (от y=2.22 до y=2.92)
drawTexturedBox(matrices, wVc, 0.0f, 2.57f, 0.0f, 0.44f, 0.35f, 0.34f, 128, 128, 0, 32, 16, 16, 10, 0xFFFFFFFF);
// 4. Скалк-сенсоры (рога)
drawTexturedBox(matrices, wVc, -0.58f, 2.78f, 0.0f, 0.17f, 0.32f, 0.04f, 128, 128, 58, 0, 10, 10, 1, 0xFFFFFFFF);
drawTexturedBox(matrices, wVc, 0.58f, 2.78f, 0.0f, 0.17f, 0.32f, 0.04f, 128, 128, 58, 0, 10, 10, 1, 0xFFFFFFFF);
// 5. Длинные руки Вардена, обхватывающие игрока
drawTexturedBox(matrices, wVc, -0.68f, 1.42f, 0.42f, 0.16f, 0.76f, 0.22f, 128, 128, 44, 50, 8, 28, 8, 0xFFFFFFFF);
drawTexturedBox(matrices, wVc, 0.68f, 1.42f, 0.42f, 0.16f, 0.76f, 0.22f, 128, 128, 44, 50, 8, 28, 8, 0xFFFFFFFF);
matrices.pop();
}
// =========================================================================
// РЕАЛЬНАЯ 3D-МОДЕЛЬ УБИТОГО (ИГРОК, ЗОМБИ, СКЕЛЕТ, КРИПЕР)
// =========================================================================
private static void renderRealEntityDummy(MatrixStack matrices, VertexConsumerProvider consumers, Identifier tex, VictimModelType type, float yaw, float offsetY, float walkForwardZ, boolean walking, float alpha) {
if (alpha <= 0.02f) return;
matrices.push();
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
matrices.translate(0.0f, offsetY, walkForwardZ);
float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
float limbSwing = walking ? MathHelper.sin(time * 12.0f) * 38.0f : 0.0f;
int col = withAlpha(0xFFFFFFFF, alpha);
VertexConsumer vc = consumers.getBuffer(RenderLayers.entityTranslucent(tex));
if (type == VictimModelType.CREEPER) {
// Модель Крипера (голова, тело и 4 лапы)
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
// Голова
drawTexturedBox(matrices, vc, 0.0f, 1.625f, 0.0f, 0.25f, 0.25f, 0.25f, 64, texH, 0, 0, 8, 8, 8, col);
// Тело
drawTexturedBox(matrices, vc, 0.0f, 1.00f, 0.0f, 0.25f, 0.375f, 0.125f, 64, texH, 16, 16, 8, 12, 4, col);
// Руки (у зомби вытянуты вперёд на 85°, у остальных — при ходьбе)
for (int side = -1; side <= 1; side += 2) {
matrices.push();
matrices.translate(side * (0.25f + limbHalfThick), 1.35f, 0.0f);
if (type == VictimModelType.ZOMBIE) {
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
// Ноги
for (int side = -1; side <= 1; side += 2) {
matrices.push();
matrices.translate(side * 0.125f, 0.625f, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(side * limbSwing));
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
drawPrismBox(matrices, consumers, 0.0f, 0.0f, 0.0f, 0.35f, 0.45f, 0.25f, withAlpha(0xFF76FF03, alpha * 0.7f));
matrices.pop();
}
private static void renderSonicPulse(MatrixStack matrices, VertexConsumerProvider consumers, float p) {
float alpha = 1.0f - p;
for (int ring = 0; ring < 3; ring++) {
float rp = MathHelper.clamp(p * 1.3f - ring * 0.15f, 0.0f, 1.0f);
if (rp > 0.0f) {
drawGlowingRing(matrices, consumers, 0.9f, rp * 2.6f, 0.12f, withAlpha(0xFFFF9100, alpha), withAlpha(0xFFFFEA00, alpha));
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
