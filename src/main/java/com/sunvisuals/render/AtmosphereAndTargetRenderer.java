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
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.text.Text;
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
            "1. Солнечное Кольцо",
            "2. Призраки (Jello)",
            "3. 3D-Ромб над целью",
            "4. Магические Руны",
            "5. Спираль ДНК",
            "6. Орбитальные Клинки",
            "7. Пульс-Сфера"
    };

    private static final List<SnowTile> CACHED_SNOW_TILES = new ArrayList<>();
    private static int lastScanCenterX = Integer.MIN_VALUE;
    private static int lastScanCenterZ = Integer.MIN_VALUE;
    private static int lastScanRadius = -1;
    private static long lastScanTimeMs = 0L;

    private static LivingEntity lastAttackedTarget = null;
    private static long lastAttackTimeMs = 0L;

    // Волны при прыжке (Jump Waves), Шлейф (Trails), Вылетающий урон и частицы удара
    private static final List<JumpWave> JUMP_WAVES = new ArrayList<>();
    private static final List<TrailNode> TRAIL_NODES = new ArrayList<>();
    private static final List<DamagePopup> DAMAGE_POPUPS = new ArrayList<>();
    private static final List<HitSpark> HIT_SPARKS = new ArrayList<>();
    private static final Random RNG = new Random();
    private static boolean wasOnGround = true;

    private record SnowTile(float x0, float y, float z0, float size) {}
    private record JumpWave(Vec3d pos, long startMs, int color) {}
    private record TrailNode(Vec3d pos, long timeMs) {}
    private record DamagePopup(Vec3d startPos, String text, long startMs, int color) {}
    private record HitSpark(Vec3d pos, Vec3d vel, long startMs, int color) {}

    public static void onPlayerAttackEntity(Entity target) {
        if (target instanceof LivingEntity living && living.isAlive()) {
            lastAttackedTarget = living;
            lastAttackTimeMs = System.currentTimeMillis();

            if (VisualConfig.INSTANCE.hitParticlesEnabled) {
                Vec3d hitPos = living.getEntityPos().add(0.0, living.getHeight() * 0.6, 0.0);
                int col = VisualConfig.INSTANCE.accentColor;
                DAMAGE_POPUPS.add(new DamagePopup(
                        hitPos.add((RNG.nextDouble() - 0.5) * 0.5, 0.2, (RNG.nextDouble() - 0.5) * 0.5),
                        "✦ HIT",
                        System.currentTimeMillis(),
                        col
                ));
                for (int i = 0; i < 14; i++) {
                    Vec3d vel = new Vec3d(
                            (RNG.nextDouble() - 0.5) * 0.18,
                            0.05 + RNG.nextDouble() * 0.14,
                            (RNG.nextDouble() - 0.5) * 0.18
                    );
                    HIT_SPARKS.add(new HitSpark(hitPos, vel, System.currentTimeMillis(), (i % 2 == 0) ? col : 0xFFFFEA00));
                }
            }
        }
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

        // 1. Отслеживание прыжка и приземления для многослойных волн (Jump Waves)
        boolean onGround = client.player.isOnGround();
        if (cfg.jumpWavesEnabled) {
            if (wasOnGround && !onGround && client.player.getVelocity().y > 0.1) {
                JUMP_WAVES.add(new JumpWave(client.player.getEntityPos(), now, cfg.accentColor));
            } else if (!wasOnGround && onGround) {
                JUMP_WAVES.add(new JumpWave(client.player.getEntityPos(), now, 0xFFFFD54F));
            }
        }
        wasOnGround = onGround;

        // 2. Добавление точек шлейфа (Trails) за игроком
        if (cfg.trailsEnabled) {
            Vec3d p = client.player.getEntityPos().add(0.0, 0.15, 0.0);
            if (TRAIL_NODES.isEmpty() || TRAIL_NODES.get(TRAIL_NODES.size() - 1).pos.squaredDistanceTo(p) > 0.015) {
                TRAIL_NODES.add(new TrailNode(p, now));
            }
            TRAIL_NODES.removeIf(n -> now - n.timeMs > 900L);
        } else {
            TRAIL_NODES.clear();
        }
    }

    public static void renderAll(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d cameraPos, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.world == null || client.player == null) return;

        VisualConfig cfg = VisualConfig.INSTANCE;

        if (cfg.customSkyEnabled) {
            renderPanoramicCustomSky(matrices, consumers, cfg.skyPreset);
        }

        if (cfg.whiteSnowEnabled) {
            render1000BlockSurfaceSnow(matrices, consumers, client.world, cameraPos, cfg.snowRadius, cfg.snowBrightness);
        }

        if (cfg.jumpWavesEnabled && !JUMP_WAVES.isEmpty()) {
            renderJumpWaves(matrices, consumers, cameraPos);
        }

        if (cfg.trailsEnabled && TRAIL_NODES.size() >= 2) {
            renderPlayerTrail(matrices, consumers, cameraPos, cfg.accentColor);
        }

        if (cfg.hitParticlesEnabled) {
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
    // 1. БЕЛЫЙ СНЕГ НА 1000 БЛОКОВ ДО ГОРИЗОНТА (БЕЗ ПЕЩЕР И БЕЗ ГРАНИЦЫ ТРАВЫ)
    // =========================================================================
    private static void render1000BlockSurfaceSnow(MatrixStack matrices, VertexConsumerProvider consumers, World world, Vec3d cameraPos, int configuredRadius, float brightness) {
        int maxR = MathHelper.clamp(configuredRadius, 128, 1024);
        int camX = MathHelper.floor(cameraPos.x);
        int camZ = MathHelper.floor(cameraPos.z);

        long now = System.currentTimeMillis();
        if (Math.abs(camX - lastScanCenterX) >= 12 || Math.abs(camZ - lastScanCenterZ) >= 12 || maxR != lastScanRadius || now - lastScanTimeMs > 2000L) {
            lastScanCenterX = camX;
            lastScanCenterZ = camZ;
            lastScanRadius = maxR;
            lastScanTimeMs = now;
            rebuild1000BlockSnowCache(world, camX, camZ, maxR);
        }

        if (CACHED_SNOW_TILES.isEmpty()) return;

        int bVal = MathHelper.clamp((int) (brightness * 255.0f), 200, 255);
        int snowColor = (0xF2 << 24) | (bVal << 16) | (bVal << 8) | bVal;

        VertexConsumer vc = consumers.getBuffer(RenderLayers.debugQuads());
        Matrix4f mat = matrices.peek().getPositionMatrix();

        for (SnowTile tile : CACHED_SNOW_TILES) {
            float x0 = (float) (tile.x0 - cameraPos.x);
            float y0 = (float) (tile.y - cameraPos.y);
            float z0 = (float) (tile.z0 - cameraPos.z);
            float s = tile.size;

            putV(vc, mat, x0, y0, z0, snowColor);
            putV(vc, mat, x0, y0, z0 + s, snowColor);
            putV(vc, mat, x0 + s, y0, z0 + s, snowColor);
            putV(vc, mat, x0 + s, y0, z0, snowColor);
        }
    }

    private static void rebuild1000BlockSnowCache(World world, int centerX, int centerZ, int maxRadius) {
        CACHED_SNOW_TILES.clear();
        BlockPos.Mutable pos = new BlockPos.Mutable();
        BlockPos.Mutable above = new BlockPos.Mutable();

        // Уровень 1: Ближняя зона (0..64 блока) — поблочная точность 1x1
        int nearR = 64;
        for (int dx = -nearR; dx <= nearR; dx++) {
            for (int dz = -nearR; dz <= nearR; dz++) {
                if (dx * dx + dz * dz > nearR * nearR) continue;
                int wx = centerX + dx;
                int wz = centerZ + dz;
                int topY = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, wx, wz) - 1;
                if (topY < world.getBottomY()) continue;

                pos.set(wx, topY, wz);
                above.set(wx, topY + 1, wz);
                if (!world.isSkyVisible(above) && world.getLightLevel(LightType.SKY, above) < 12) continue;
if (!isAllowedOutdoorSnowBlock(world.getBlockState(pos))) continue;
float yOff = (world.getBlockState(above).getBlock() == Blocks.SNOW) ? 0.132f : 0.008f;
CACHED_SNOW_TILES.add(new SnowTile(wx, topY + 1.0f + yOff, wz, 1.0f));
}
}
// Уровень 2: Средняя зона (64..256 блоков) — сетка 4x4 блока
for (int dx = -256; dx <= 256; dx += 4) {
for (int dz = -256; dz <= 256; dz += 4) {
int distSq = dx * dx + dz * dz;
if (distSq <= nearR * nearR || distSq > 256 * 256) continue;
int wx = (centerX + dx) & ~3;
int wz = (centerZ + dz) & ~3;
if (!world.isChunkLoaded(wx >> 4, wz >> 4)) continue;
int topY = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, wx + 2, wz + 2) - 1;
if (topY < world.getBottomY()) continue;
pos.set(wx + 2, topY, wz + 2);
if (!isAllowedOutdoorSnowBlock(world.getBlockState(pos))) continue;
CACHED_SNOW_TILES.add(new SnowTile(wx, topY + 1.08f, wz, 4.0f));
}
}
// Уровень 3: Дальняя зона (256..1000 блоков) — чанковая сетка 16x16 до самого горизонта!
int farLimit = Math.min(maxRadius, 1024);
for (int dx = -farLimit; dx <= farLimit; dx += 16) {
for (int dz = -farLimit; dz <= farLimit; dz += 16) {
int distSq = dx * dx + dz * dz;
if (distSq <= 256 * 256 || distSq > farLimit * farLimit) continue;
int wx = (centerX + dx) & ~15;
int wz = (centerZ + dz) & ~15;
if (!world.isChunkLoaded(wx >> 4, wz >> 4)) continue;
int topY = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, wx + 8, wz + 8) - 1;
if (topY < world.getBottomY()) continue;
pos.set(wx + 8, topY, wz + 8);
if (!isAllowedOutdoorSnowBlock(world.getBlockState(pos))) continue;
CACHED_SNOW_TILES.add(new SnowTile(wx, topY + 1.18f, wz, 16.0f));
}
}
}
private static boolean isAllowedOutdoorSnowBlock(BlockState state) {
if (state.isAir() || !state.isOpaqueFullCube()) return false;
Block b = state.getBlock();
return b == Blocks.GRASS_BLOCK
|| b == Blocks.DIRT
|| b == Blocks.COARSE_DIRT
|| b == Blocks.ROOTED_DIRT
|| b == Blocks.PODZOL
|| b == Blocks.MYCELIUM
|| b == Blocks.SAND
|| b == Blocks.RED_SAND
|| b == Blocks.GRAVEL
|| b == Blocks.STONE
|| b == Blocks.ANDESITE
|| b == Blocks.DIORITE
|| b == Blocks.GRANITE
|| b == Blocks.SNOW_BLOCK
|| b == Blocks.MUD
|| state.isIn(BlockTags.DIRT)
|| state.isIn(BlockTags.SAND);
}
// =========================================================================
// 2. JUMP WAVES (МНОГОСЛОЙНЫЕ СВЕТЯЩИЕСЯ ВОЛНЫ ПРИ ПРЫЖКЕ)
// =========================================================================
private static void renderJumpWaves(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d cameraPos) {
long now = System.currentTimeMillis();
VertexConsumer vc = consumers.getBuffer(RenderLayers.debugQuads());
Iterator it = JUMP_WAVES.iterator();
while (it.hasNext()) {
            JumpWave w = (JumpWave) it.next();
long age = now - w.startMs;
if (age >= 1100L) {
it.remove();
continue;
}
float p = age / 1100.0f;
matrices.push();
matrices.translate(w.pos.x - cameraPos.x, w.pos.y - cameraPos.y + 0.02, w.pos.z - cameraPos.z);
Matrix4f mat = matrices.peek().getPositionMatrix();
// 3 концентрических волны с разной задержкой
for (int ring = 0; ring < 3; ring++) {
float rp = MathHelper.clamp(p * 1.25f - ring * 0.14f, 0.0f, 1.0f);
if (rp <= 0.0f) continue;
float radius = rp * 2.35f;
float alpha = (1.0f - rp) * (0.85f - ring * 0.2f);
drawRing(vc, mat, ring * 0.015f, Math.max(0.0f, radius - 0.10f), radius, withAlpha(w.color, alpha));
}
matrices.pop();
}
}
// =========================================================================
// 3. TRAILS (СВЕТЯЩИЙСЯ ШЛЕЙФ ЗА ИГРОКОМ)
// =========================================================================
private static void renderPlayerTrail(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d cameraPos, int baseCol) {
long now = System.currentTimeMillis();
VertexConsumer vc = consumers.getBuffer(RenderLayers.debugQuads());
Matrix4f mat = matrices.peek().getPositionMatrix();
for (int i = 0; i < TRAIL_NODES.size() - 1; i++) {
TrailNode n1 = TRAIL_NODES.get(i);
TrailNode n2 = TRAIL_NODES.get(i + 1);
float age1 = MathHelper.clamp((now - n1.timeMs) / 900.0f, 0.0f, 1.0f);
float age2 = MathHelper.clamp((now - n2.timeMs) / 900.0f, 0.0f, 1.0f);
int c1 = withAlpha(baseCol, (1.0f - age1) * 0.75f);
int c2 = withAlpha(0xFFFFEA00, (1.0f - age2) * 0.75f);
float x1 = (float) (n1.pos.x - cameraPos.x), y1 = (float) (n1.pos.y - cameraPos.y), z1 = (float) (n1.pos.z - cameraPos.z);
float x2 = (float) (n2.pos.x - cameraPos.x), y2 = (float) (n2.pos.y - cameraPos.y), z2 = (float) (n2.pos.z - cameraPos.z);
float h = 0.28f * (1.0f - age1 * 0.6f);
putV(vc, mat, x1, y1, z1, c1);
putV(vc, mat, x1, y1 + h, z1, c1);
putV(vc, mat, x2, y2 + h, z2, c2);
putV(vc, mat, x2, y2, z2, c2);
}
}
// =========================================================================
// 4. HIT PARTICLES & DAMAGE POPUPS (ИСКРЫ И ВСПЛЫВАЮЩИЙ УРОН)
// =========================================================================
private static void renderHitSparksAndPopups(MatrixStack matrices, VertexConsumerProvider consumers, MinecraftClient client, Vec3d cameraPos) {
long now = System.currentTimeMillis();
VertexConsumer vc = consumers.getBuffer(RenderLayers.debugQuads());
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
drawCube(vc, mat, (float) sx, (float) sy, (float) sz, 0.045f * (1.0f - p * 0.5f), withAlpha(s.color, 1.0f - p));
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
// =========================================================================
// 5. TARGET ESP (7 РЕЖИМОВ ВОКРУГ ЦЕЛИ)
// =========================================================================
private static void renderTargetEsp(MatrixStack matrices, VertexConsumerProvider consumers, LivingEntity target, Vec3d cameraPos, float tickDelta, VisualConfig cfg) {
double tx = MathHelper.lerp(tickDelta, target.lastRenderX, target.getX()) - cameraPos.x;
double ty = MathHelper.lerp(tickDelta, target.lastRenderY, target.getY()) - cameraPos.y;
double tz = MathHelper.lerp(tickDelta, target.lastRenderZ, target.getZ()) - cameraPos.z;
float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
int col = cfg.targetEspColor;
float height = target.getHeight();
float width = target.getWidth() * 0.75f;
matrices.push();
matrices.translate(tx, ty, tz);
VertexConsumer vc = consumers.getBuffer(RenderLayers.debugQuads());
Matrix4f mat = matrices.peek().getPositionMatrix();
switch (cfg.targetEspMode) {
case 2 -> { // Призраки (Jello)
for (int i = 0; i < 14; i++) {
float p = i / 14.0f;
float angle = time * 4.8f - p * 3.4f;
float y = (MathHelper.sin(time * 3.2f - p * 2.5f) * 0.5f + 0.5f) * height;
float r = width + 0.14f;
drawCube(vc, mat, MathHelper.cos(angle) * r, y, MathHelper.sin(angle) * r, (1.0f - p * 0.7f) * 0.09f, withAlpha(col, 1.0f - p * 0.85f));
}
}
case 3 -> { // 3D-Ромб над головой
float bob = MathHelper.sin(time * 4.0f) * 0.1f;
matrices.translate(0.0f, height + 0.45f + bob, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time * 160.0f));
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(45.0f));
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(45.0f));
drawCube(vc, matrices.peek().getPositionMatrix(), 0.0f, 0.0f, 0.0f, 0.17f, col);
}
case 4 -> { // Магические Руны под ногами
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time * 65.0f));
Matrix4f rMat = matrices.peek().getPositionMatrix();
drawRing(vc, rMat, 0.03f, width + 0.25f, width + 0.36f, col);
drawRing(vc, rMat, 0.03f, width + 0.05f, width + 0.10f, 0xFFFFEA00);
for (int k = 0; k < 6; k++) {
float a = k * (MathHelper.TAU / 6.0f);
drawCube(vc, rMat, MathHelper.cos(a) * (width + 0.22f), 0.05f, MathHelper.sin(a) * (width + 0.22f), 0.045f, 0xFFFFEA00);
}
}
case 5 -> { // Двойная спираль ДНК вокруг цели
for (int i = 0; i < 20; i++) {
float t = i / 20.0f;
float y = t * height;
float ang = time * 4.5f + t * MathHelper.TAU;
float r = width + 0.12f;
drawCube(vc, mat, MathHelper.cos(ang) * r, y, MathHelper.sin(ang) * r, 0.05f, col);
drawCube(vc, mat, MathHelper.cos(ang + MathHelper.PI) * r, y, MathHelper.sin(ang + MathHelper.PI) * r, 0.05f, 0xFFFFEA00);
}
}
case 6 -> { // Орбитальные Клинки (4 вращающихся лезвия)
for (int b = 0; b < 4; b++) {
float ang = time * 5.0f + b * MathHelper.HALF_PI;
float r = width + 0.25f;
matrices.push();
matrices.translate(MathHelper.cos(ang) * r, height * 0.55f, MathHelper.sin(ang) * r);
matrices.multiply(RotationAxis.POSITIVE_Y.rotation(-ang));
drawCube(vc, matrices.peek().getPositionMatrix(), 0.0f, 0.0f, 0.0f, 0.04f, col);
matrices.pop();
}
}
case 7 -> { // Пульс-Сфера (расходящиеся кольца от центра тела)
float pulse = (time * 1.4f) % 1.0f;
drawRing(vc, mat, height * 0.5f, pulse * (width + 0.7f), pulse * (width + 0.85f), withAlpha(col, 1.0f - pulse));
}
default -> { // 1. Солнечное Кольцо (сканирование вверх-вниз)
float scanY = (MathHelper.sin(time * 3.8f) * 0.5f + 0.5f) * height;
drawRing(vc, mat, scanY, width, width + 0.14f, col);
drawRing(vc, mat, Math.max(0.02f, scanY - 0.08f), width, width + 0.08f, withAlpha(col, 0.45f));
}
}
matrices.pop();
}
// =========================================================================
// 6. СКРУГЛЁННЫЙ TARGET HUD И ARMOR/TOTEM HUD
// =========================================================================
public static void renderHuds(DrawContext ctx, MinecraftClient client) {
if (client == null || client.player == null) return;
VisualConfig cfg = VisualConfig.INSTANCE;
// Скруглённый TargetHUD при атаке цели
if (cfg.targetHudEnabled) {
LivingEntity target = getCurrentTarget();
if (target != null && target != client.player) {
int sw = ctx.getScaledWindowWidth();
int sh = ctx.getScaledWindowHeight();
int w = 136, h = 38;
int x = sw / 2 + 24;
int y = sh / 2 + 12;
SunRender2D.drawRoundedRect(ctx, x, y, w, h, 8, 0xE60B0D14);
SunRender2D.drawRoundedOutline(ctx, x, y, w, h, 8, (0xAA << 24) | (cfg.accentColor & 0x00FFFFFF));
String name = target.getName().getString();
float hp = MathHelper.clamp(target.getHealth(), 0.0f, target.getMaxHealth());
float hpRatio = MathHelper.clamp(hp / Math.max(1.0f, target.getMaxHealth()), 0.0f, 1.0f);
SunFont.drawScaledText(ctx, client, name, x + 10, y + 7, 0.88f, 0xFFFFFFFF, false);
SunFont.drawScaledText(ctx, client, String.format("%.1f HP", hp), x + w - 42, y + 7, 0.82f, 0xFFFFD54F, false);
// Скруглённая полоска здоровья
SunRender2D.drawRoundedRect(ctx, x + 10, y + 22, w - 20, 8, 4, 0xFF1D2230);
int fillW = (int) ((w - 20) * hpRatio);
if (fillW > 2) {
SunRender2D.drawRoundedRect(ctx, x + 10, y + 22, fillW, 8, 4, cfg.accentColor);
}
}
}
// Скруглённый Armor & Totem HUD рядом с хотбаром
if (cfg.armorTotemHudEnabled) {
int totems = 0;
for (int i = 0; i < client.player.getInventory().size(); i++) {
if (client.player.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) {
totems += client.player.getInventory().getStack(i).getCount();
}
}
int sw = ctx.getScaledWindowWidth();
int sh = ctx.getScaledWindowHeight();
int bx = sw / 2 + 98;
int by = sh - 22;
SunRender2D.drawRoundedRect(ctx, bx, by, 68, 18, 6, 0xCC0B0D14);
SunRender2D.drawRoundedOutline(ctx, bx, by, 68, 18, 6, 0x44FFFFFF);
SunFont.drawScaledText(ctx, client, "Тотемы: " + totems, bx + 8, by + 5, 0.78f, totems > 0 ? 0xFFFFD54F : 0xFF8C96A8, false);
}
}
// =========================================================================
// 7. ПАНОРАМНОЕ НЕБО (5 ПРЕСЕТОВ)
// =========================================================================
private static void renderPanoramicCustomSky(MatrixStack matrices, VertexConsumerProvider consumers, int preset) {
int topCol, midCol, botCol, starCol;
switch (preset) {
case 2 -> { topCol = 0xFF050714; midCol = 0xFF131B3A; botCol = 0xFF28183B; starCol = 0xFFFFFFFF; }
case 3 -> { topCol = 0xFF0D0221; midCol = 0xFF261447; botCol = 0xFFFF2A85; starCol = 0xFF00F5D4; }
case 4 -> { topCol = 0xFF04131E; midCol = 0xFF0A3D42; botCol = 0xFF00E676; starCol = 0xFFB9F6CA; }
case 5 -> { topCol = 0xFF02040A; midCol = 0xFF0B132B; botCol = 0xFF1C2541; starCol = 0xFFE0FBFC; }
default -> { topCol = 0xFF141E30; midCol = 0xFF5C255C; botCol = 0xFFFF7E36; starCol = 0xFFFFF59D; }
}
matrices.push();
VertexConsumer vc = consumers.getBuffer(RenderLayers.debugQuads());
Matrix4f mat = matrices.peek().getPositionMatrix();
float r = 210.0f;
int slices = 32;
int stacks = 12;
for (int s = 0; s < stacks; s++) {
float phi1 = MathHelper.lerp(s / (float) stacks, -0.52f, MathHelper.HALF_PI);
float phi2 = MathHelper.lerp((s + 1) / (float) stacks, -0.52f, MathHelper.HALF_PI);
int c1 = sampleSkyGradient(phi1, botCol, midCol, topCol);
int c2 = sampleSkyGradient(phi2, botCol, midCol, topCol);
float y1 = MathHelper.sin(phi1) * r;
float y2 = MathHelper.sin(phi2) * r;
float rad1 = MathHelper.cos(phi1) * r;
float rad2 = MathHelper.cos(phi2) * r;
for (int sl = 0; sl < slices; sl++) {
float t1 = (sl / (float) slices) * MathHelper.TAU;
float t2 = ((sl + 1) / (float) slices) * MathHelper.TAU;
putV(vc, mat, MathHelper.cos(t1) * rad1, y1, MathHelper.sin(t1) * rad1, c1);
putV(vc, mat, MathHelper.cos(t1) * rad2, y2, MathHelper.sin(t1) * rad2, c2);
putV(vc, mat, MathHelper.cos(t2) * rad2, y2, MathHelper.sin(t2) * rad2, c2);
putV(vc, mat, MathHelper.cos(t2) * rad1, y1, MathHelper.sin(t2) * rad1, c1);
}
}
float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
Random starRng = new Random(133752L);
for (int i = 0; i < 140; i++) {
float theta = starRng.nextFloat() * MathHelper.TAU;
float phi = 0.15f + starRng.nextFloat() * (MathHelper.HALF_PI - 0.2f);
float twinkle = 0.45f + 0.55f * MathHelper.sin(time * (1.5f + starRng.nextFloat() * 3.0f) + i);
int alpha = MathHelper.clamp((int) (twinkle * 255.0f), 40, 255);
int sc = (alpha << 24) | (starCol & 0x00FFFFFF);
float sr = 195.0f;
float sx = MathHelper.cos(theta) * MathHelper.cos(phi) * sr;
float sy = MathHelper.sin(phi) * sr;
float sz = MathHelper.sin(theta) * MathHelper.cos(phi) * sr;
float size = 0.65f + starRng.nextFloat() * 0.55f;
putV(vc, mat, sx - size, sy, sz - size, sc);
putV(vc, mat, sx - size, sy, sz + size, sc);
putV(vc, mat, sx + size, sy, sz + size, sc);
putV(vc, mat, sx + size, sy, sz - size, sc);
}
matrices.pop();
}
private static int sampleSkyGradient(float phi, int bot, int mid, int top) {
float norm = MathHelper.clamp((phi + 0.52f) / (MathHelper.HALF_PI + 0.52f), 0.0f, 1.0f);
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
float x0 = cx - h, x1 = cx + h, y0 = cy - h, y1 = cy + h, z0 = cz - h, z1 = cz + h;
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
