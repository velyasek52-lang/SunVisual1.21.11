package com.sunvisuals.render;

import com.sunvisuals.SunFont;
import com.sunvisuals.SunRender2D;
import com.sunvisuals.core.VisualConfig;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class AtmosphereAndTargetRenderer {

    public static final String[] SKY_PRESETS = {
            "1. Закат Солнца",
            "2. Глубокий Космос",
            "3. Киберпанк Неон",
            "4. Северное Сияние",
            "5. Звёздная Ночь"
    };

    public static final String[] TARGET_ESP_MODES = {
            "1. Shackles (Цепи-Оковы)",
            "2. Солнечное Кольцо",
            "3. Призраки (Jello)",
            "4. 3D-Ромб над целью",
            "5. Магические Руны",
            "6. Спираль ДНК",
            "7. Орбитальные Клинки",
            "8. Пульс-Сфера"
    };

    public static final String[] TARGET_FILTERS = {
            "Все цели",
            "Только игроки",
            "Только мобы"
    };

    private static final Identifier REAL_SNOW_TEX = Identifier.of("sunvisuals", "generated_real_snow");
    private static boolean snowTexGenerated = false;

    private static final List<SnowTile> CACHED_SNOW_TILES = new ArrayList<>();
    private static int lastScanCenterX = Integer.MIN_VALUE;
    private static int lastScanCenterZ = Integer.MIN_VALUE;
    private static int lastScanRadius = -1;
    private static long lastScanTimeMs = 0L;
    private static volatile boolean forceSnowRebuild = false;

    private static LivingEntity lastAttackedTarget = null;
    private static long lastAttackTimeMs = 0L;

    private static final List<JumpWave> JUMP_WAVES = new ArrayList<>();
    private static final List<TrailNode> TRAIL_NODES = new ArrayList<>();
    private static final List<DamagePopup> DAMAGE_POPUPS = new ArrayList<>();
    private static final List<HitSpark> HIT_SPARKS = new ArrayList<>();
    private static final List<BreathPuff> BREATH_PUFFS = new ArrayList<>();
    private static final Random RNG = new Random();
    private static boolean wasOnGround = true;
    private static long lastBreathTimeMs = 0L;

    private record SnowTile(int wx, float y, int wz, boolean dropNorth, boolean dropSouth, boolean dropWest, boolean dropEast) {}
    private record JumpWave(Vec3d pos, long startMs, int color) {}
    private record TrailNode(Vec3d pos, long timeMs) {}
    private record DamagePopup(Vec3d startPos, String text, long startMs, int color) {}
    private record HitSpark(Vec3d pos, Vec3d vel, long startMs, int color) {}
    private record BreathPuff(Vec3d pos, Vec3d vel, long startMs) {}

    public static void invalidateSnowNow() {
        forceSnowRebuild = true;
    }

    private static void ensureRealSnowTexture() {
        if (snowTexGenerated) return;
        snowTexGenerated = true;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) return;

        // Генерируем плавную, не-майнкрафтовскую текстуру пушистого снега с нежным инеем и искринками
        int size = 64;
        NativeImage img = new NativeImage(NativeImage.Format.RGBA, size, size, false);
        Random r = new Random(20273012L);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float wave1 = MathHelper.sin(x * 0.25f) * MathHelper.cos(y * 0.25f);
                float wave2 = MathHelper.sin((x + y) * 0.18f);
                float sparkle = (r.nextFloat() > 0.965f) ? 1.0f : 0.0f;

                int base = (int) (242 + wave1 * 6 + wave2 * 5 + sparkle * 8);
                int red = MathHelper.clamp(base - 5, 228, 255);
                int green = MathHelper.clamp(base - 2, 232, 255);
                int blue = 255;
                int argb = (0xF6 << 24) | (red << 16) | (green << 8) | blue;
                img.setColorArgb(x, y, argb);
            }
        }
        NativeImageBackedTexture tex = new NativeImageBackedTexture(() -> "real_snow_tex", img);
                tex.setFilter(true, false);
        client.getTextureManager().registerTexture(REAL_SNOW_TEX, tex);
    }

    public static void onPlayerAttackEntity(Entity target) {
        if (target instanceof LivingEntity living && living.isAlive()) {
            VisualConfig cfg = VisualConfig.INSTANCE;
            if (cfg.targetFilter == 1 && !(living instanceof AbstractClientPlayerEntity)) return;
            if (cfg.targetFilter == 2 && (living instanceof AbstractClientPlayerEntity)) return;

            lastAttackedTarget = living;
            lastAttackTimeMs = System.currentTimeMillis();

            Vec3d hitPos = living.getEntityPos().add(0.0, living.getHeight() * 0.6, 0.0);
            int col = cfg.accentColor;

            if (cfg.damagePopupsEnabled) {
                DAMAGE_POPUPS.add(new DamagePopup(
                        hitPos.add((RNG.nextDouble() - 0.5) * 0.5, 0.2, (RNG.nextDouble() - 0.5) * 0.5),
                        "HIT",
                        System.currentTimeMillis(),
                        col
                ));
            }
            if (cfg.hitParticlesEnabled) {
                for (int i = 0; i < 16; i++) {
                    Vec3d vel = new Vec3d(
                            (RNG.nextDouble() - 0.5) * 0.19,
                            0.05 + RNG.nextDouble() * 0.15,
                            (RNG.nextDouble() - 0.5) * 0.19
                    );
                    HIT_SPARKS.add(new HitSpark(hitPos, vel, System.currentTimeMillis(), (i % 2 == 0) ? col : 0xFFFFEA00));
                }
            }
        }
    }

    public static boolean wasAttackedByMe(int entityId, long withinMs) {
        return lastAttackedTarget != null
                && lastAttackedTarget.getId() == entityId
                && (System.currentTimeMillis() - lastAttackTimeMs <= withinMs);
    }

    public static LivingEntity getCurrentTarget() {
        if (lastAttackedTarget == null || !lastAttackedTarget.isAlive() || lastAttackedTarget.isRemoved()) {
            return null;
        }
        if (System.currentTimeMillis() - lastAttackTimeMs > 5000L) {
            return null;
        }
        return lastAttackedTarget;
    }

    public static void tickClientEffects(MinecraftClient client) {
        if (client == null || client.player == null || client.world == null) return;
        VisualConfig cfg = VisualConfig.INSTANCE;
        long now = System.currentTimeMillis();

        boolean onGround = client.player.isOnGround();
        if (cfg.jumpWavesEnabled) {
            if (wasOnGround && !onGround && client.player.getVelocity().y > 0.08) {
                JUMP_WAVES.add(new JumpWave(client.player.getEntityPos(), now, cfg.accentColor));
            } else if (!wasOnGround && onGround) {
                JUMP_WAVES.add(new JumpWave(client.player.getEntityPos(), now, 0xFF80D8FF));
            }
        }
        wasOnGround = onGround;

        if (cfg.trailsEnabled) {
            Vec3d p = client.player.getEntityPos().add(0.0, 0.15, 0.0);
            if (TRAIL_NODES.isEmpty() || TRAIL_NODES.get(TRAIL_NODES.size() - 1).pos.squaredDistanceTo(p) > 0.01) {
                TRAIL_NODES.add(new TrailNode(p, now));
            }
            TRAIL_NODES.removeIf(n -> now - n.timeMs > 1000L);
        } else {
            TRAIL_NODES.clear();
        }

        // Зимняя плюшка: Снежное дыхание (облачко морозного пара изо рта каждые 2.6 сек)
        if (cfg.frostBreathEnabled && cfg.whiteSnowEnabled && now - lastBreathTimeMs > 2600L) {
            lastBreathTimeMs = now;
            Vec3d look = client.player.getRotationVector();
            Vec3d mouth = client.player.getEyePos().add(look.multiply(0.28)).subtract(0.0, 0.12, 0.0);
            for (int i = 0; i < 5; i++) {
                Vec3d v = look.multiply(0.03 + i * 0.008).add((RNG.nextDouble() - 0.5) * 0.015, 0.008 + RNG.nextDouble() * 0.01, (RNG.nextDouble() - 0.5) * 0.015);
                BREATH_PUFFS.add(new BreathPuff(mouth, v, now + i * 45L));
            }
        }
        BREATH_PUFFS.removeIf(b -> now - b.startMs > 1100L);
    }
public static void renderAll(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d cameraPos, float tickDelta) {
MinecraftClient client = MinecraftClient.getInstance();
if (client == null || client.world == null || client.player == null) return;
VisualConfig cfg = VisualConfig.INSTANCE;
// 1. Сначала небо (с выключенной записью в Z-буфер -> через небо идеально видно игроков и их неймтеги!)
if (cfg.customSkyEnabled) {
renderTexturedSkyWithTop(matrices, consumers, client, cfg.skyPreset);
}
// 2. Аккуратное реалистичное солнце (не огромный шар!)
if (cfg.customSunEnabled) {
renderNeatGlowingSun(matrices, consumers);
}
// 3. Поблочный рельефный снег с гладкой не-майнкрафтовской текстурой инея + позёмка + густая метель
if (cfg.whiteSnowEnabled) {
renderRealBlockByBlockSnow(matrices, consumers, client.world, cameraPos, cfg.snowRadius, cfg.snowBrightness);
if (cfg.snowDriftEnabled) {
renderGroundSnowDrift(matrices, consumers, cameraPos);
}
if (cfg.blizzardEnabled) {
renderDenseBlizzard(matrices, consumers);
}
}
if (cfg.frostBreathEnabled && !BREATH_PUFFS.isEmpty() && !client.options.getPerspective().isFirstPerson()) {
renderFrostBreath(matrices, consumers, cameraPos);
}
if (cfg.playerAuraEnabled && !client.options.getPerspective().isFirstPerson()) {
renderPlayerAura(matrices, consumers, client.player, cameraPos, tickDelta, cfg.accentColor);
}
if (cfg.jumpWavesEnabled && !JUMP_WAVES.isEmpty()) {
renderJumpWaves(matrices, consumers, cameraPos);
}
if (cfg.trailsEnabled && TRAIL_NODES.size() >= 2) {
renderPlayerTrail(matrices, consumers, cameraPos, cfg.accentColor);
}
if (cfg.hitParticlesEnabled || cfg.damagePopupsEnabled) {
renderHitSparksAndPopups(matrices, consumers, client, cameraPos);
}
if (cfg.targetEspEnabled) {
LivingEntity target = getCurrentTarget();
if (target != null && target != client.player) {
renderTargetEsp(matrices, consumers, target, cameraPos, tickDelta, cfg);
}
}
}
// =========================================================================
// 1. НАСТОЯЩИЙ ПОБЛОЧНЫЙ СНЕГ (БЕЗ ПАРЯЩИХ ПОЛОС НА ГОРАХ!) + ГЛАДКАЯ ТЕКСТУРА ИНЕЯ
// =========================================================================
private static void renderRealBlockByBlockSnow(MatrixStack matrices, VertexConsumerProvider consumers, World world, Vec3d cameraPos, int configuredRadius, float brightness) {
ensureRealSnowTexture();
int maxR = MathHelper.clamp(configuredRadius, 64, 160);
int camX = MathHelper.floor(cameraPos.x);
int camZ = MathHelper.floor(cameraPos.z);
long now = System.currentTimeMillis();
if (forceSnowRebuild || Math.abs(camX - lastScanCenterX) >= 4 || Math.abs(camZ - lastScanCenterZ) >= 4 || maxR != lastScanRadius || now - lastScanTimeMs > 1200L) {
forceSnowRebuild = false;
lastScanCenterX = camX;
lastScanCenterZ = camZ;
lastScanRadius = maxR;
lastScanTimeMs = now;
rebuildBlockByBlockSnow(world, camX, camZ, maxR);
}
if (CACHED_SNOW_TILES.isEmpty()) return;
int bVal = MathHelper.clamp((int) (brightness * 252.0f), 220, 255);
VertexConsumer vc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(REAL_SNOW_TEX));
Matrix4f mat = matrices.peek().getPositionMatrix();
for (SnowTile tile : CACHED_SNOW_TILES) {
float x0 = (float) (tile.wx - cameraPos.x);
float y0 = (float) (tile.y - cameraPos.y);
float z0 = (float) (tile.wz - cameraPos.z);
float u0 = (tile.wx & 7) / 8.0f;
float v0 = (tile.wz & 7) / 8.0f;
float u1 = u0 + 0.125f;
float v1 = v0 + 0.125f;
// Верхняя гладкая снежная шапка блока
putSnowQuad(vc, mat, x0, y0, z0, x0, y0, z0 + 1.0f, x0 + 1.0f, y0, z0 + 1.0f, x0 + 1.0f, y0, z0, u0, v0, u1, v1, bVal, bVal, 255, 245, 0, 1, 0);
// Боковые снежные бортики на ступеньках холмов и гор (никаких дырок или парящих полос!)
float skirt = 0.085f;
if (tile.dropNorth) {
putSnowQuad(vc, mat, x0, y0, z0, x0 + 1.0f, y0, z0, x0 + 1.0f, y0 - skirt, z0, x0, y0 - skirt, z0, u0, v0, u1, v1, bVal - 12, bVal - 8, 248, 240, 0, 0, -1);
}
if (tile.dropSouth) {
putSnowQuad(vc, mat, x0 + 1.0f, y0, z0 + 1.0f, x0, y0, z0 + 1.0f, x0, y0 - skirt, z0 + 1.0f, x0 + 1.0f, y0 - skirt, z0 + 1.0f, u0, v0, u1, v1, bVal - 12, bVal - 8, 248, 240, 0, 0, 1);
}
if (tile.dropWest) {
putSnowQuad(vc, mat, x0, y0, z0 + 1.0f, x0, y0, z0, x0, y0 - skirt, z0, x0, y0 - skirt, z0 + 1.0f, u0, v0, u1, v1, bVal - 12, bVal - 8, 248, 240, -1, 0, 0);
}
if (tile.dropEast) {
putSnowQuad(vc, mat, x0 + 1.0f, y0, z0, x0 + 1.0f, y0, z0 + 1.0f, x0 + 1.0f, y0 - skirt, z0 + 1.0f, x0 + 1.0f, y0 - skirt, z0, u0, v0, u1, v1, bVal - 12, bVal - 8, 248, 240, 1, 0, 0);
}
}
}
private static void rebuildBlockByBlockSnow(World world, int centerX, int centerZ, int radius) {
CACHED_SNOW_TILES.clear();
BlockPos.Mutable pos = new BlockPos.Mutable();
BlockPos.Mutable above = new BlockPos.Mutable();
int rSq = radius * radius;
for (int dx = -radius; dx <= radius; dx++) {
for (int dz = -radius; dz <= radius; dz++) {
if (dx * dx + dz * dz > rSq) continue;
int wx = centerX + dx;
int wz = centerZ + dz;
if (!world.isChunkLoaded(wx >> 4, wz >> 4)) continue;
int topY = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, wx, wz) - 1;
if (topY < world.getBottomY()) continue;
pos.set(wx, topY, wz);
above.set(wx, topY + 1, wz);
if (!world.isSkyVisible(above) && world.getLightLevel(LightType.SKY, above) < 12) continue;
if (!isAllowedOutdoorSnowBlock(world.getBlockState(pos))) continue;
float yOff = (world.getBlockState(above).getBlock() == Blocks.SNOW) ? 0.135f : 0.014f;
int yN = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, wx, wz - 1) - 1;
int yS = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, wx, wz + 1) - 1;
int yW = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, wx - 1, wz) - 1;
int yE = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, wx + 1, wz) - 1;
CACHED_SNOW_TILES.add(new SnowTile(wx, topY + 1.0f + yOff, wz, yN < topY, yS < topY, yW < topY, yE < topY));
}
}
}
// Густая многослойная метель (420 снежинок и диагональных снежных шлейфов с разной глубиной)
private static void renderDenseBlizzard(MatrixStack matrices, VertexConsumerProvider consumers) {
float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
VertexConsumer vc = consumers.getBuffer(RenderLayers.lightning());
Matrix4f mat = matrices.peek().getPositionMatrix();
Random rng = new Random(991122L);
for (int i = 0; i < 420; i++) {
float rx = (rng.nextFloat() - 0.5f) * 38.0f;
float rz = (rng.nextFloat() - 0.5f) * 38.0f;
float baseH = rng.nextFloat() * 20.0f;
float speed = 4.2f + rng.nextFloat() * 4.5f;
float fall = (time * speed + baseH) % 20.0f;
float y = 14.0f - fall;
float gust = MathHelper.sin(time * 1.4f + i * 0.08f) * 2.2f;
float x = rx + gust + fall * 0.48f;
float z = rz + MathHelper.cos(time * 1.1f + i * 0.06f) * 1.3f + fall * 0.28f;
boolean isStreak = (i % 4 != 0);
float streakLen = isStreak ? (0.45f + (i % 3) * 0.14f) : 0.09f;
float w = isStreak ? 0.016f : 0.045f;
int col = isStreak ? 0x99E3F2FD : 0xDDFFFFFF;
putV(vc, mat, x - w, y, z, col);
putV(vc, mat, x + w, y, z, col);
putV(vc, mat, x + w - 0.18f, y + streakLen, z - 0.10f, 0x11FFFFFF);
putV(vc, mat, x - w - 0.18f, y + streakLen, z - 0.10f, 0x11FFFFFF);
}
}
// Стелющаяся позёмка над землёй (Зимняя плюшка)
private static void renderGroundSnowDrift(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d cameraPos) {
float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
VertexConsumer vc = consumers.getBuffer(RenderLayers.lightning());
Matrix4f mat = matrices.peek().getPositionMatrix();
for (int i = 0; i < 36; i++) {
float ang = i * 0.45f;
float dist = 3.0f + (i % 6) * 2.2f;
float drift = ((time * 4.5f + i * 1.7f) % 16.0f) - 8.0f;
float x = MathHelper.cos(ang) * dist + drift;
float z = MathHelper.sin(ang) * dist + drift * 0.5f;
float y = -1.45f + MathHelper.sin(time * 2.5f + i) * 0.12f;
putV(vc, mat, x - 0.9f, y, z - 0.15f, 0x00FFFFFF);
putV(vc, mat, x, y + 0.04f, z, 0x44E1F5FE);
putV(vc, mat, x + 0.9f, y, z + 0.15f, 0x00FFFFFF);
putV(vc, mat, x, y + 0.04f, z, 0x44E1F5FE);
}
}
// Снежное дыхание изо рта игрока (Зимняя плюшка)
private static void renderFrostBreath(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d cameraPos) {
long now = System.currentTimeMillis();
VertexConsumer vc = consumers.getBuffer(RenderLayers.lightning());
Matrix4f mat = matrices.peek().getPositionMatrix();
for (BreathPuff b : BREATH_PUFFS) {
long age = now - b.startMs;
if (age < 0 || age >= 1100L) continue;
float p = age / 1100.0f;
float bx = (float) (b.pos.x + b.vel.x * (age * 0.04) - cameraPos.x);
float by = (float) (b.pos.y + b.vel.y * (age * 0.04) - cameraPos.y);
float bz = (float) (b.pos.z + b.vel.z * (age * 0.04) - cameraPos.z);
float r = 0.04f + p * 0.11f;
int col = withAlpha(0xFFE1F5FE, (1.0f - p) * 0.45f);
drawCube(vc, mat, bx, by, bz, r, col);
}
}
private static boolean isAllowedOutdoorSnowBlock(BlockState state) {
if (state.isAir() || !state.isOpaqueFullCube()) return false;
Block b = state.getBlock();
return b == Blocks.GRASS_BLOCK || b == Blocks.DIRT || b == Blocks.COARSE_DIRT
|| b == Blocks.ROOTED_DIRT || b == Blocks.PODZOL || b == Blocks.MYCELIUM
|| b == Blocks.SAND || b == Blocks.RED_SAND || b == Blocks.GRAVEL
|| b == Blocks.STONE || b == Blocks.ANDESITE || b == Blocks.DIORITE
|| b == Blocks.GRANITE || b == Blocks.SNOW_BLOCK || b == Blocks.MUD
|| state.isIn(BlockTags.DIRT) || state.isIn(BlockTags.SAND);
}
// =========================================================================
// 2. АККУРАТНОЕ СИЯЮЩЕЕ СОЛНЦЕ (НЕ ОГРОМНЫЙ ШАР!)
// =========================================================================
private static void renderNeatGlowingSun(MatrixStack matrices, VertexConsumerProvider consumers) {
float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
matrices.push();
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(45.0f));
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-35.0f));
matrices.translate(0.0f, 175.0f, 0.0f);
VertexConsumer vc = consumers.getBuffer(RenderLayers.lightning());
Matrix4f mat = matrices.peek().getPositionMatrix();
float pulse = 1.0f + MathHelper.sin(time * 1.8f) * 0.05f;
drawDisc(vc, mat, 0.0f, 8.5f * pulse, 0x28FF8F00, 0x00FF6F00);
drawDisc(vc, mat, 0.1f, 5.2f * pulse, 0x88FFCA28, 0x11FF8F00);
drawDisc(vc, mat, 0.2f, 3.1f, 0xFFFFFFFF, 0xEEFFF59D);
matrices.pop();
}
private static void drawDisc(VertexConsumer vc, Matrix4f mat, float y, float r, int centerCol, int edgeCol) {
int segs = 32;
for (int i = 0; i < segs; i++) {
float a1 = (i / (float) segs) * MathHelper.TAU;
float a2 = ((i + 1) / (float) segs) * MathHelper.TAU;
putV(vc, mat, 0.0f, y, 0.0f, centerCol);
putV(vc, mat, MathHelper.cos(a1) * r, y, MathHelper.sin(a1) * r, edgeCol);
putV(vc, mat, MathHelper.cos(a2) * r, y, MathHelper.sin(a2) * r, edgeCol);
putV(vc, mat, 0.0f, y, 0.0f, centerCol);
}
}
// =========================================================================
// 3. НЕБО С ВЕРХНЕЙ ТЕКСТУРОЙ (sky_top / sky) + СЕВЕРНОЕ СИЯНИЕ 2.0 + ВИДИМОСТЬ ТЕГОВ ИГРОКОВ
// =========================================================================
private static void renderTexturedSkyWithTop(MatrixStack matrices, VertexConsumerProvider consumers, MinecraftClient client, int preset) {
int p = MathHelper.clamp(preset, 1, 5);
Identifier sideTex = Identifier.of("sunvisuals", "textures/sky/sky" + p + ".png");
Identifier topTex = Identifier.of("sunvisuals", "textures/sky/sky_top" + p + ".png");
boolean hasSide = client.getResourceManager() != null && client.getResourceManager().getResource(sideTex).isPresent();
boolean hasTop = client.getResourceManager() != null && client.getResourceManager().getResource(topTex).isPresent();
matrices.push();
float r = 195.0f;
if (hasSide) {
// Боковые стены неба (полупрозрачный слой без перекрытия тегов игроков)
VertexConsumer sideVc = consumers.getBuffer(RenderLayers.entityTranslucent(sideTex));
Matrix4f mat = matrices.peek().getPositionMatrix();
int slices = 32;
for (int sl = 0; sl < slices; sl++) {
float t1 = (sl / (float) slices) * MathHelper.TAU;
float t2 = ((sl + 1) / (float) slices) * MathHelper.TAU;
float u1 = sl / (float) slices;
float u2 = (sl + 1) / (float) slices;
sideVc.vertex(mat, MathHelper.cos(t1) * r, -90.0f, MathHelper.sin(t1) * r).color(255, 255, 255, 235).texture(u1, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 1, 0);
sideVc.vertex(mat, MathHelper.cos(t1) * r, 155.0f, MathHelper.sin(t1) * r).color(255, 255, 255, 235).texture(u1, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 1, 0);
sideVc.vertex(mat, MathHelper.cos(t2) * r, 155.0f, MathHelper.sin(t2) * r).color(255, 255, 255, 235).texture(u2, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 1, 0);
sideVc.vertex(mat, MathHelper.cos(t2) * r, -90.0f, MathHelper.sin(t2) * r).color(255, 255, 255, 235).texture(u2, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 1, 0);
}
// Верхняя кастомная текстура неба (sky_topX.png или skyX.png если sky_topX отсутствует)
Identifier actualTop = hasTop ? topTex : sideTex;
VertexConsumer topVc = consumers.getBuffer(RenderLayers.entityTranslucent(actualTop));
topVc.vertex(mat, -r, 155.0f, -r).color(255, 255, 255, 235).texture(0.0f, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, -1, 0);
topVc.vertex(mat, -r, 155.0f, r).color(255, 255, 255, 235).texture(0.0f, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, -1, 0);
topVc.vertex(mat, r, 155.0f, r).color(255, 255, 255, 235).texture(1.0f, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, -1, 0);
topVc.vertex(mat, r, 155.0f, -r).color(255, 255, 255, 235).texture(1.0f, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, -1, 0);
} else {
// Градиентный звёздный купол + Северное Сияние 2.0 (через lightning-буфер без перекрытия неймтегов!)
int topCol, midCol, botCol;
switch (p) {
case 2 -> { topCol = 0xCC050714; midCol = 0xBB131B3A; botCol = 0xAA28183B; }
case 3 -> { topCol = 0xCC0D0221; midCol = 0xBB261447; botCol = 0xAAFF2A85; }
case 4 -> { topCol = 0xCC04131E; midCol = 0xBB0A3D42; botCol = 0xAA00E676; }
case 5 -> { topCol = 0xCC02040A; midCol = 0xBB0B132B; botCol = 0xAA1C2541; }
default -> { topCol = 0xCC141E30; midCol = 0xBB5C255C; botCol = 0xAAFF7E36; }
}
VertexConsumer vc = consumers.getBuffer(RenderLayers.lightning());
Matrix4f mat = matrices.peek().getPositionMatrix();
int slices = 28, stacks = 8;
for (int s = 0; s < stacks; s++) {
float phi1 = MathHelper.lerp(s / (float) stacks, -0.35f, MathHelper.HALF_PI);
float phi2 = MathHelper.lerp((s + 1) / (float) stacks, -0.35f, MathHelper.HALF_PI);
int c1 = sampleSkyGradient(phi1, botCol, midCol, topCol);
int c2 = sampleSkyGradient(phi2, botCol, midCol, topCol);
float y1 = MathHelper.sin(phi1) * r, y2 = MathHelper.sin(phi2) * r;
float rad1 = MathHelper.cos(phi1) * r, rad2 = MathHelper.cos(phi2) * r;
for (int sl = 0; sl < slices; sl++) {
float t1 = (sl / (float) slices) * MathHelper.TAU;
float t2 = ((sl + 1) / (float) slices) * MathHelper.TAU;
putV(vc, mat, MathHelper.cos(t1) * rad1, y1, MathHelper.sin(t1) * rad1, c1);
putV(vc, mat, MathHelper.cos(t1) * rad2, y2, MathHelper.sin(t1) * rad2, c2);
putV(vc, mat, MathHelper.cos(t2) * rad2, y2, MathHelper.sin(t2) * rad2, c2);
putV(vc, mat, MathHelper.cos(t2) * rad1, y1, MathHelper.sin(t2) * rad1, c1);
}
}
// Северное Сияние 2.0 (переливающиеся ленты на небе при пресете 4)
if (p == 4) {
float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
for (int ribbon = 0; ribbon < 3; ribbon++) {
for (int seg = 0; seg < 24; seg++) {
float x1 = -130.0f + seg * 11.0f;
float x2 = x1 + 11.0f;
float z1 = -60.0f + ribbon * 45.0f + MathHelper.sin(time * 0.9f + seg * 0.35f + ribbon) * 24.0f;
float z2 = -60.0f + ribbon * 45.0f + MathHelper.sin(time * 0.9f + (seg + 1) * 0.35f + ribbon) * 24.0f;
int lowCol = (ribbon % 2 == 0) ? 0x6600E676 : 0x6600E5FF;
int highCol = (ribbon % 2 == 0) ? 0x00D500F9 : 0x0000E676;
putV(vc, mat, x1, 95.0f, z1, lowCol);
putV(vc, mat, x1, 145.0f, z1, highCol);
putV(vc, mat, x2, 145.0f, z2, highCol);
putV(vc, mat, x2, 95.0f, z2, lowCol);
}
}
}
}
matrices.pop();
}
// =========================================================================
// 4. TARGET ESP + JUMP WAVES + TRAILS + HUD
// =========================================================================
private static void renderTargetEsp(MatrixStack matrices, VertexConsumerProvider consumers, LivingEntity target, Vec3d cameraPos, float tickDelta, VisualConfig cfg) {
double tx = MathHelper.lerp(tickDelta, target.lastRenderX, target.getX()) - cameraPos.x;
double ty = MathHelper.lerp(tickDelta, target.lastRenderY, target.getY()) - cameraPos.y;
double tz = MathHelper.lerp(tickDelta, target.lastRenderZ, target.getZ()) - cameraPos.z;
float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
int col = cfg.targetEspColor;
float height = target.getHeight();
float width = target.getWidth() * 0.78f;
matrices.push();
matrices.translate(tx, ty, tz);
VertexConsumer vc = consumers.getBuffer(RenderLayers.lightning());
Matrix4f mat = matrices.peek().getPositionMatrix();
switch (cfg.targetEspMode) {
case 1 -> {
int chainLinks = 32;
for (int i = 0; i < chainLinks; i++) {
float t = i / (float) chainLinks;
float ang = time * 3.0f + t * MathHelper.TAU * 2.2f;
float y = 0.18f + t * (height * 0.85f);
float r = width + 0.16f;
matrices.push();
matrices.translate(MathHelper.cos(ang) * r, y, MathHelper.sin(ang) * r);
matrices.multiply(RotationAxis.POSITIVE_Y.rotation(-ang));
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(22.0f));
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees((i % 2 == 0) ? 0.0f : 90.0f));
Matrix4f lMat = matrices.peek().getPositionMatrix();
drawCube(vc, lMat, 0.0f, 0.045f, 0.0f, 0.065f, 0.016f, col);
drawCube(vc, lMat, 0.0f, -0.045f, 0.0f, 0.065f, 0.016f, col);
drawCube(vc, lMat, -0.055f, 0.0f, 0.0f, 0.016f, 0.045f, 0xFFFFEA00);
drawCube(vc, lMat, 0.055f, 0.0f, 0.0f, 0.016f, 0.045f, 0xFFFFEA00);
matrices.pop();
}
}
case 2 -> {
float scanY = (MathHelper.sin(time * 3.8f) * 0.5f + 0.5f) * height;
drawRing(vc, mat, scanY, width, width + 0.15f, col);
drawRing(vc, mat, Math.max(0.02f, scanY - 0.08f), width, width + 0.08f, withAlpha(col, 0.45f));
}
case 3 -> {
for (int i = 0; i < 16; i++) {
float p = i / 16.0f;
float angle = time * 4.8f - p * 3.4f;
float y = (MathHelper.sin(time * 3.2f - p * 2.5f) * 0.5f + 0.5f) * height;
float r = width + 0.15f;
drawCube(vc, mat, MathHelper.cos(angle) * r, y, MathHelper.sin(angle) * r, (1.0f - p * 0.7f) * 0.095f, withAlpha(col, 1.0f - p * 0.85f));
}
}
case 4 -> {
float bob = MathHelper.sin(time * 4.0f) * 0.1f;
matrices.translate(0.0f, height + 0.45f + bob, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time * 160.0f));
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(45.0f));
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(45.0f));
drawCube(vc, matrices.peek().getPositionMatrix(), 0.0f, 0.0f, 0.0f, 0.17f, col);
}
case 5 -> {
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time * 65.0f));
Matrix4f rMat = matrices.peek().getPositionMatrix();
drawRing(vc, rMat, 0.03f, width + 0.25f, width + 0.36f, col);
drawRing(vc, rMat, 0.03f, width + 0.05f, width + 0.10f, 0xFFFFEA00);
for (int k = 0; k < 6; k++) {
float a = k * (MathHelper.TAU / 6.0f);
drawCube(vc, rMat, MathHelper.cos(a) * (width + 0.22f), 0.05f, MathHelper.sin(a) * (width + 0.22f), 0.045f, 0xFFFFEA00);
}
}
case 6 -> {
for (int i = 0; i < 20; i++) {
float t = i / 20.0f;
float y = t * height;
float ang = time * 4.5f + t * MathHelper.TAU;
float r = width + 0.12f;
drawCube(vc, mat, MathHelper.cos(ang) * r, y, MathHelper.sin(ang) * r, 0.05f, col);
drawCube(vc, mat, MathHelper.cos(ang + MathHelper.PI) * r, y, MathHelper.sin(ang + MathHelper.PI) * r, 0.05f, 0xFFFFEA00);
}
}
case 7 -> {
for (int b = 0; b < 4; b++) {
float ang = time * 5.0f + b * MathHelper.HALF_PI;
float r = width + 0.25f;
matrices.push();
matrices.translate(MathHelper.cos(ang) * r, height * 0.55f, MathHelper.sin(ang) * r);
matrices.multiply(RotationAxis.POSITIVE_Y.rotation(-ang));
drawCube(vc, matrices.peek().getPositionMatrix(), 0.0f, 0.0f, 0.0f, 0.045f, col);
matrices.pop();
}
}
default -> {
float pulse = (time * 1.4f) % 1.0f;
drawRing(vc, mat, height * 0.5f, pulse * (width + 0.7f), pulse * (width + 0.85f), withAlpha(col, 1.0f - pulse));
}
}
matrices.pop();
}
private static void renderPlayerAura(MatrixStack matrices, VertexConsumerProvider consumers, AbstractClientPlayerEntity player, Vec3d cameraPos, float tickDelta, int color) {
double px = MathHelper.lerp(tickDelta, player.lastRenderX, player.getX()) - cameraPos.x;
double py = MathHelper.lerp(tickDelta, player.lastRenderY, player.getY()) - cameraPos.y;
double pz = MathHelper.lerp(tickDelta, player.lastRenderZ, player.getZ()) - cameraPos.z;
float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
matrices.push();
matrices.translate(px, py + 0.04, pz);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time * 60.0f));
VertexConsumer vc = consumers.getBuffer(RenderLayers.lightning());
Matrix4f mat = matrices.peek().getPositionMatrix();
drawRing(vc, mat, 0.0f, 0.65f, 0.76f, withAlpha(color, 0.85f));
matrices.pop();
}
private static void renderJumpWaves(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d cameraPos) {
long now = System.currentTimeMillis();
VertexConsumer vc = consumers.getBuffer(RenderLayers.lightning());
Iterator it = JUMP_WAVES.iterator();
while (it.hasNext()) {
JumpWave w = (JumpWave) it.next();
long age = now - w.startMs;
if (age >= 1150L) {
it.remove();
continue;
}
float p = age / 1150.0f;
matrices.push();
matrices.translate(w.pos.x - cameraPos.x, w.pos.y - cameraPos.y + 0.05, w.pos.z - cameraPos.z);
Matrix4f mat = matrices.peek().getPositionMatrix();
for (int ring = 0; ring < 3; ring++) {
float rp = MathHelper.clamp(p * 1.25f - ring * 0.14f, 0.0f, 1.0f);
if (rp <= 0.0f) continue;
float radius = rp * 2.45f;
float alpha = (1.0f - rp) * (0.95f - ring * 0.2f);
drawRing(vc, mat, ring * 0.02f, Math.max(0.0f, radius - 0.14f), radius, withAlpha(w.color, alpha));
}
matrices.pop();
}
}
private static void renderPlayerTrail(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d cameraPos, int baseCol) {
long now = System.currentTimeMillis();
VertexConsumer vc = consumers.getBuffer(RenderLayers.lightning());
Matrix4f mat = matrices.peek().getPositionMatrix();
for (int i = 0; i < TRAIL_NODES.size() - 1; i++) {
TrailNode n1 = TRAIL_NODES.get(i);
TrailNode n2 = TRAIL_NODES.get(i + 1);
float age1 = MathHelper.clamp((now - n1.timeMs) / 1000.0f, 0.0f, 1.0f);
float age2 = MathHelper.clamp((now - n2.timeMs) / 1000.0f, 0.0f, 1.0f);
int c1 = withAlpha(baseCol, (1.0f - age1) * 0.90f);
int c2 = withAlpha(0xFFFFFFFF, (1.0f - age2) * 0.90f);
float x1 = (float) (n1.pos.x - cameraPos.x), y1 = (float) (n1.pos.y - cameraPos.y), z1 = (float) (n1.pos.z - cameraPos.z);
float x2 = (float) (n2.pos.x - cameraPos.x), y2 = (float) (n2.pos.y - cameraPos.y), z2 = (float) (n2.pos.z - cameraPos.z);
float h = 0.34f * (1.0f - age1 * 0.5f);
putV(vc, mat, x1, y1, z1, c1);
putV(vc, mat, x1, y1 + h, z1, c1);
putV(vc, mat, x2, y2 + h, z2, c2);
putV(vc, mat, x2, y2, z2, c2);
}
}
private static void renderHitSparksAndPopups(MatrixStack matrices, VertexConsumerProvider consumers, MinecraftClient client, Vec3d cameraPos) {
long now = System.currentTimeMillis();
VertexConsumer vc = consumers.getBuffer(RenderLayers.lightning());
Matrix4f mat = matrices.peek().getPositionMatrix();
Iterator sIt = HIT_SPARKS.iterator();
while (sIt.hasNext()) {
HitSpark s = (HitSpark) sIt.next();
long age = now - s.startMs;
if (age >= 650L) {
sIt.remove();
continue;
}
float p = age / 650.0f;
double sx = s.pos.x + s.vel.x * (age * 0.035) - cameraPos.x;
double sy = s.pos.y + s.vel.y * (age * 0.035) - (p * p * 0.45) - cameraPos.y;
double sz = s.pos.z + s.vel.z * (age * 0.035) - cameraPos.z;
drawCube(vc, mat, (float) sx, (float) sy, (float) sz, 0.048f * (1.0f - p * 0.5f), withAlpha(s.color, 1.0f - p));
}
Iterator dIt = DAMAGE_POPUPS.iterator();
while (dIt.hasNext()) {
DamagePopup d = (DamagePopup) dIt.next();
long age = now - d.startMs;
if (age >= 950L) {
dIt.remove();
continue;
}
float p = age / 950.0f;
int a = MathHelper.clamp((int) ((1.0f - p) * 255.0f), 10, 255);
matrices.push();
matrices.translate(
d.startPos.x - cameraPos.x,
d.startPos.y + p * 0.85 - cameraPos.y,
d.startPos.z - cameraPos.z
);
matrices.multiply(client.gameRenderer.getCamera().getRotation());
matrices.scale(0.022f, -0.022f, 0.022f);
Text txt = SunFont.styled(d.text);
float tw = client.textRenderer.getWidth(txt) * 0.5f;
client.textRenderer.draw(txt, -tw, 0.0f, (a << 24) | (d.color & 0x00FFFFFF), true, matrices.peek().getPositionMatrix(), consumers, TextRenderer.TextLayerType.SEE_THROUGH, 0, 0xF000F0);
matrices.pop();
}
}
public static void renderHuds(DrawContext ctx, MinecraftClient client) {
if (client == null || client.player == null) return;
VisualConfig cfg = VisualConfig.INSTANCE;
int sw = ctx.getScaledWindowWidth();
int sh = ctx.getScaledWindowHeight();
// TargetHUD (гладкое стекло без обводок, перетаскивается при открытом чате!)
if (cfg.targetHudEnabled) {
LivingEntity target = getCurrentTarget();
boolean editingChat = (client.currentScreen instanceof net.minecraft.client.gui.screen.ChatScreen);
if ((target != null && target != client.player) || editingChat) {
int w = 142, h = 40;
int x = (cfg.targetHudX >= 0) ? cfg.targetHudX : (sw / 2 + 24);
int y = (cfg.targetHudY >= 0) ? cfg.targetHudY : (sh / 2 + 12);
SunRender2D.drawGlassPanel(ctx, x, y, w, h, 9, 0xD80B0D14);
String name = (target != null) ? target.getName().getString() : "TargetHUD (Preview)";
float hp = (target != null) ? MathHelper.clamp(target.getHealth(), 0.0f, target.getMaxHealth()) : 16.5f;
float maxHp = (target != null) ? Math.max(1.0f, target.getMaxHealth()) : 20.0f;
float hpRatio = MathHelper.clamp(hp / maxHp, 0.0f, 1.0f);
SunFont.drawScaledText(ctx, client, name, x + 10, y + 7, 0.88f, 0xFFFFFFFF, false);
SunFont.drawScaledText(ctx, client, String.format("%.1f HP", hp), x + w - 44, y + 7, 0.82f, 0xFFFFD54F, false);
SunRender2D.drawRoundedRect(ctx, x + 10, y + 23, w - 20, 8, 4, 0xFF1D2230);
int fillW = (int) ((w - 20) * hpRatio);
if (fillW > 2) {
SunRender2D.drawRoundedRect(ctx, x + 10, y + 23, fillW, 8, 4, cfg.accentColor);
}
}
}
// Armor & Totem HUD
if (cfg.armorTotemHudEnabled) {
int totems = 0;
for (int i = 0; i < client.player.getInventory().size(); i++) {
if (client.player.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) {
totems += client.player.getInventory().getStack(i).getCount();
}
}
int bx = (cfg.armorHudX >= 0) ? cfg.armorHudX : (sw / 2 + 98);
int by = (cfg.armorHudY >= 0) ? cfg.armorHudY : (sh - 22);
SunRender2D.drawGlassPanel(ctx, bx, by, 72, 18, 7, 0xCC0B0D14);
SunFont.drawScaledText(ctx, client, "Тотемы: " + totems, bx + 9, by + 5, 0.80f, totems > 0 ? 0xFFFFD54F : 0xFF8C96A8, false);
}
}
private static void putSnowQuad(VertexConsumer vc, Matrix4f mat,
float x1, float y1, float z1, float x2, float y2, float z2,
float x3, float y3, float z3, float x4, float y4, float z4,
float u0, float v0, float u1, float v1, int r, int g, int b, int a, float nx, float ny, float nz) {
vc.vertex(mat, x1, y1, z1).color(r, g, b, a).texture(u0, v0).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nx, ny, nz);
vc.vertex(mat, x2, y2, z2).color(r, g, b, a).texture(u0, v1).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nx, ny, nz);
vc.vertex(mat, x3, y3, z3).color(r, g, b, a).texture(u1, v1).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nx, ny, nz);
vc.vertex(mat, x4, y4, z4).color(r, g, b, a).texture(u1, v0).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nx, ny, nz);
}
private static int sampleSkyGradient(float phi, int bot, int mid, int top) {
float norm = MathHelper.clamp((phi + 0.35f) / (MathHelper.HALF_PI + 0.35f), 0.0f, 1.0f);
if (norm < 0.35f) {
return lerpColor(bot, mid, norm / 0.35f);
} else {
return lerpColor(mid, top, (norm - 0.35f) / 0.65f);
}
}
private static void drawRing(VertexConsumer vc, Matrix4f mat, float y, float rIn, float rOut, int col) {
int segs = 36;
for (int i = 0; i < segs; i++) {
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
private static void drawCube(VertexConsumer vc, Matrix4f mat, float cx, float cy, float cz, float h, int col) {
drawCube(vc, mat, cx, cy, cz, h, h, col);
}
private static void drawCube(VertexConsumer vc, Matrix4f mat, float cx, float cy, float cz, float hx, float hy, int col) {
float x0 = cx - hx, x1 = cx + hx, y0 = cy - hy, y1 = cy + hy, z0 = cz - hx, z1 = cz + hx;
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
private static int lerpColor(int c1, int c2, float t) {
int a = (int) MathHelper.lerp(t, (c1 >>> 24) & 0xFF, (c2 >>> 24) & 0xFF);
int r = (int) MathHelper.lerp(t, (c1 >>> 16) & 0xFF, (c2 >>> 16) & 0xFF);
int g = (int) MathHelper.lerp(t, (c1 >>> 8) & 0xFF, (c2 >>> 8) & 0xFF);
int b = (int) MathHelper.lerp(t, c1 & 0xFF, c2 & 0xFF);
return (a << 24) | (r << 16) | (g << 8) | b;
}
}
