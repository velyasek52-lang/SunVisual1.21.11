package com.sunvisuals.render;

import com.sunvisuals.core.VisualConfig;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import org.joml.Matrix4f;

import java.util.ArrayList;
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
            "3. 3D-Ромб над целью"
    };

    private static final List<SnowTile> CACHED_SNOW_TILES = new ArrayList<>();
    private static int lastScanCenterX = Integer.MIN_VALUE;
    private static int lastScanCenterZ = Integer.MIN_VALUE;
    private static int lastScanRadius = -1;
    private static long lastScanTimeMs = 0L;

    private static LivingEntity lastAttackedTarget = null;
    private static long lastAttackTimeMs = 0L;

    private record SnowTile(int x, float y, int z) {}

    public static void setAttackedTarget(Entity target) {
        if (target instanceof LivingEntity living && living.isAlive()) {
            lastAttackedTarget = living;
            lastAttackTimeMs = System.currentTimeMillis();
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

    /**
     * Главный рендер атмосферы: кастомное небо, снег по всей карте под открытым небом и TargetESP.
     */
    public static void renderAll(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d cameraPos, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.world == null || client.player == null) return;

        VisualConfig cfg = VisualConfig.INSTANCE;

        if (cfg.customSkyEnabled) {
            renderPanoramicCustomSky(matrices, consumers, cfg.skyPreset);
        }

        if (cfg.whiteSnowEnabled) {
            renderSurfaceOnlySnow(matrices, consumers, client.world, cameraPos, cfg.snowRadius, cfg.snowBrightness);
        }

        if (cfg.targetEspEnabled) {
            LivingEntity target = getCurrentTarget();
            if (target != null && target != client.player) {
                renderTargetEsp(matrices, consumers, target, cameraPos, tickDelta, cfg);
            }
        }
    }

    // =========================================================================
    // 1. НОРМАЛЬНОЕ ПАНОРАМНОЕ НЕБО (5 ПРЕСЕТОВ + ЗВЁЗДЫ + СОЛНЦЕ/ЛУНА)
    // =========================================================================
    private static void renderPanoramicCustomSky(MatrixStack matrices, VertexConsumerProvider consumers, int preset) {
        int topCol, midCol, botCol, starCol;
        switch (preset) {
            case 2 -> { // Глубокий Космос
                topCol = 0xFF050714; midCol = 0xFF131B3A; botCol = 0xFF28183B; starCol = 0xFFFFFFFF;
            }
            case 3 -> { // Киберпанк Неон
                topCol = 0xFF0D0221; midCol = 0xFF261447; botCol = 0xFFFF2A85; starCol = 0xFF00F5D4;
            }
            case 4 -> { // Северное Сияние
                topCol = 0xFF04131E; midCol = 0xFF0A3D42; botCol = 0xFF00E676; starCol = 0xFFB9F6CA;
            }
            case 5 -> { // Звёздная Ночь
                topCol = 0xFF02040A; midCol = 0xFF0B132B; botCol = 0xFF1C2541; starCol = 0xFFE0FBFC;
            }
            default -> { // 1. Закат Солнца
                topCol = 0xFF141E30; midCol = 0xFF5C255C; botCol = 0xFFFF7E36; starCol = 0xFFFFF59D;
            }
        }

        matrices.push();
        VertexConsumer vc = consumers.getBuffer(RenderLayers.debugQuads());
        Matrix4f mat = matrices.peek().getPositionMatrix();

        float r = 210.0f;
        int slices = 32;
        int stacks = 12;

        // Панорамный градиент от -30° ниже горизонта до зенита (полностью убирает любую полосу неба)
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

        // Мерцающие звёзды в верхней полусфере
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

    // =========================================================================
    // 2. СНЕГ ПО ВСЕЙ КАРТЕ (ДО 64-96 БЛОКОВ), ТОЛЬКО НА УЛИЦЕ И ПРИРОДНЫХ БЛОКАХ
    // =========================================================================
    private static void renderSurfaceOnlySnow(MatrixStack matrices, VertexConsumerProvider consumers, World world, Vec3d cameraPos, int radius, float brightness) {
        int r = MathHelper.clamp(radius, 24, 96);
        int camX = MathHelper.floor(cameraPos.x);
        int camZ = MathHelper.floor(cameraPos.z);

        // Обновляем кэш поверхности, когда игрок отошёл на 6 блоков или раз в 1.5 секунды
        long now = System.currentTimeMillis();
        if (Math.abs(camX - lastScanCenterX) >= 6 || Math.abs(camZ - lastScanCenterZ) >= 6 || r != lastScanRadius || now - lastScanTimeMs > 1500L) {
            lastScanCenterX = camX;
            lastScanCenterZ = camZ;
            lastScanRadius = r;
            lastScanTimeMs = now;
            rebuildSurfaceSnowCache(world, camX, camZ, r);
        }

        if (CACHED_SNOW_TILES.isEmpty()) return;

        int bVal = MathHelper.clamp((int) (brightness * 255.0f), 190, 255);
        int snowColor = (0xF2 << 24) | (bVal << 16) | (bVal << 8) | bVal;

        VertexConsumer vc = consumers.getBuffer(RenderLayers.debugQuads());
        Matrix4f mat = matrices.peek().getPositionMatrix();

        for (SnowTile tile : CACHED_SNOW_TILES) {
            float x0 = (float) (tile.x - cameraPos.x);
            float y0 = (float) (tile.y - cameraPos.y);
            float z0 = (float) (tile.z - cameraPos.z);

            putV(vc, mat, x0, y0, z0, snowColor);
            putV(vc, mat, x0, y0, z0 + 1.0f, snowColor);
            putV(vc, mat, x0 + 1.0f, y0, z0 + 1.0f, snowColor);
            putV(vc, mat, x0 + 1.0f, y0, z0, snowColor);
        }
    }

    private static void rebuildSurfaceSnowCache(World world, int centerX, int centerZ, int radius) {
        CACHED_SNOW_TILES.clear();
        BlockPos.Mutable pos = new BlockPos.Mutable();
        BlockPos.Mutable above = new BlockPos.Mutable();
        int rSq = radius * radius;

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > rSq) continue;

Используйте код с осторожностью.
int wx = centerX + dx;
int wz = centerZ + dz;
// Берём самый верхний твёрдый блок поверхности (в пещеры и под крыши домов не заходит!)
int topY = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, wx, wz) - 1;
if (topY < world.getBottomY()) continue;
pos.set(wx, topY, wz);
above.set(wx, topY + 1, wz);
// Строгая проверка, что точка находится под открытым небом (не в пещере и не в закрытом здании)
if (!world.isSkyVisible(above) && world.getLightLevel(LightType.SKY, above) < 12) {
continue;
}
BlockState state = world.getBlockState(pos);
if (!isAllowedOutdoorSnowBlock(state)) continue;
BlockState aboveState = world.getBlockState(above);
float yOffset = (aboveState.getBlock() == Blocks.SNOW) ? 0.132f : 0.006f;
CACHED_SNOW_TILES.add(new SnowTile(wx, topY + 1.0f + yOffset, wz));
}
}
}
private static boolean isAllowedOutdoorSnowBlock(BlockState state) {
if (state.isAir() || !state.isOpaqueFullCube()) return false;
Block b = state.getBlock();
// Только природные уличные блоки: трава, земля, песок, камень, гравий, подзол, мицелий, снег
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
// 3. TARGET ESP (3 РЕЖИМА ВОКРУГ АТАКУЕМОЙ ЦЕЛИ)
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
if (cfg.targetEspMode == 1) {
// Режим 1: Волнообразное сканирующее кольцо вверх-вниз по телу цели
float scanY = (MathHelper.sin(time * 3.8f) * 0.5f + 0.5f) * height;
drawRing(vc, mat, scanY, width, width + 0.14f, col);
drawRing(vc, mat, Math.max(0.02f, scanY - 0.08f), width, width + 0.08f, withAlpha(col, 0.45f));
} else if (cfg.targetEspMode == 2) {
// Режим 2: Призраки (Jello/Nursultan) — вращающиеся светящиеся орбы вокруг цели
for (int i = 0; i < 12; i++) {
float p = i / 12.0f;
float angle = time * 4.5f - p * 3.2f;
float y = (MathHelper.sin(time * 3.0f - p * 2.5f) * 0.5f + 0.5f) * height;
float r = width + 0.12f;
float size = (1.0f - p * 0.7f) * 0.09f;
int orbCol = withAlpha(col, 1.0f - p * 0.85f);
drawCube(vc, mat, MathHelper.cos(angle) * r, y, MathHelper.sin(angle) * r, size, orbCol);
}
} else {
// Режим 3: Вращающийся 3D-маркер над головой цели
float bob = MathHelper.sin(time * 4.0f) * 0.1f;
matrices.translate(0.0f, height + 0.45f + bob, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time * 160.0f));
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(45.0f));
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(45.0f));
Matrix4f rotMat = matrices.peek().getPositionMatrix();
drawCube(vc, rotMat, 0.0f, 0.0f, 0.0f, 0.16f, col);
}
matrices.pop();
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
