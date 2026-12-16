package com.sunvisuals;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

public class SunModels3D {

    private static final Identifier SNOW_BLOCK_TEX = Identifier.of("minecraft", "textures/block/snow.png");

    private static final int TRIG_SIZE = 720;
    private static final float[] SIN_TABLE = new float[TRIG_SIZE];
    private static final float[] COS_TABLE = new float[TRIG_SIZE];

    static {
        for (int i = 0; TRIG_SIZE > i; i++) {
            double rad = (i * Math.PI * 2.0) / TRIG_SIZE;
            SIN_TABLE[i] = (float) Math.sin(rad);
            COS_TABLE[i] = (float) Math.cos(rad);
        }
    }

    public static float fastSin(double rad) {
        int idx = (int) Math.floor((rad / (Math.PI * 2.0)) * TRIG_SIZE) % TRIG_SIZE;
        if (0 > idx) idx += TRIG_SIZE;
        return SIN_TABLE[idx];
    }

    public static float fastCos(double rad) {
        int idx = (int) Math.floor((rad / (Math.PI * 2.0)) * TRIG_SIZE) % TRIG_SIZE;
        if (0 > idx) idx += TRIG_SIZE;
        return COS_TABLE[idx];
    }

    public static final String[] WING_NAMES = {
            "Выкл", "Феникс", "Сакура", "Демон Бездны",
            "Серафим Света", "Кибер-Вектор", "Дракон Края", "Ледяной Валькирия",
            "Кристалл Аметиста", "Неоновый Импульс", "Теневой Ворон", "Изумрудный Вихрь",
            "Кровавый Серафим", "Звёздная Пыль", "Меха-Турбины"
    };

    public static final String[] HAT_NAMES = {
            "Выкл", "Шляпа Лягушки", "Корона Императора", "Нимб Ангела",
            "Рога Демона", "Кибер-Визор", "Ушки Неко", "Шляпа Мага",
            "Самурайский Шлем", "Кристалл Над Головой", "Чёртик-Рожки", "Пламенный Венец",
            "Ледяная Диадема", "Орбита Сатурна", "Корона Бездны"
    };

    public static final String[] CAPE_NAMES = {
            "Выкл", "Золотой Градиент", "Лепестки Сакуры", "Звёздный Космос",
            "Неон Киберпанк", "Пламя Феникса", "Кровавая Луна", "Изумрудная Матрица",
            "Ледяной Кристалл", "Фиолетовая Бездна", "Золотой Слиток", "Тень Ниндзя",
            "Радужный Перелив", "Снежный Вихрь", "Электрический Разряд"
    };

    public static final String[] PET_NAMES = {
            "Выкл", "Огненный Чёртик", "Дракончик Энда", "Мини-Призрак",
            "Сфера Дрона", "Огненный Блейз", "Кристальный Куб", "Снеговичок"
    };

    public static final String[] TARGET_ESP_NAMES = {
            "1. Цепи (Shackles)",
            "2. Ромб (Октаэдр)",
            "3. Кристаллы (Шейдер)",
            "4. Звёзды (Созвездие)",
            "5. Плазма-Сфера (Орбиты)"
    };

    public static final String[] CHINA_HAT_NAMES = {
            "1. Неон-Конус",
            "2. Голограмма Сетка",
            "3. Самурайская Каса",
            "4. Плазменный Нимб",
            "5. Кристальная Корона"
    };

    public static final String[] JUMP_CIRCLE_NAMES = {
            "1. Двойная Плазма-Волна",
            "2. Рунический Круг",
            "3. Звёздная Вспышка",
            "4. Кибер-Пульс (Сектора)",
            "5. Огненное Кольцо"
    };

    public static final String[] CUSTOM_SKY_NAMES = {
            "Выкл",
            "1. Неон-Ночь",
            "2. Золотой Закат",
            "3. Лазурное Небо",
            "4. Глубокий Космос",
            "5. Синий Рассвет",
            "6. Кровавый Закат"
    };

    public static final String[] SHAHED_COLORS = {
            "Чёрный (Сплошной)",
            "Белый (Сплошной)"
    };

    public static final String[] KILL_EFFECT_NAMES = {
            "Выкл",
            "1. 3D Копьё издали + Море Крови",
            "2. Чёрная Дыра (Засасывает модельку)",
            "3. Мощный Удар Молнией (Шейдер)",
            "4. Взрыв Сверхновой (Отброс модельки)",
            "5. Вознесение Модельки в Луче",
            "6. Клетка с Неба + Заморозка в Лёд",
            "7. Орбитальный Лазер (Луч + След)",
            "8. Кровавый Торнадо (Алый вихрь)",
            "9. Метеоритный Удар (Кратер + След)",
            "10. Цепи Бездны (Переплетённые цепи)",
            "11. Цветение Сакуры (Рост дерева)",
            "12. Разлом Измерения (Портал)",
            "13. Тюремное Царство (Куб Годжо)",
            "14. Кибер-Дезинтеграция (Распад)",
            "15. Шахед (Бег жертвы + Удар дрона)"
    };

    public static class JumpRing {
        public final double x, y, z;
        public final long time;
        public final int color;
        public final int style;
        public JumpRing(double x, double y, double z, long time, int color, int style) {
            this.x = x; this.y = y; this.z = z; this.time = time; this.color = color; this.style = style;
        }
    }

    public static class PuddleSpot {
        public final double x, y, z, maxRadius;
        public final long time;
        public PuddleSpot(double x, double y, double z, double maxRadius, long time) {
            this.x = x; this.y = y; this.z = z; this.maxRadius = maxRadius; this.time = time;
        }
    }

    public static class GroundScorchMark {
        public final double x, y, z, radius;
        public final long time;
        public final int color;
        public final int kind;
        public GroundScorchMark(double x, double y, double z, double radius, long time, int color, int kind) {
            this.x = x; this.y = y; this.z = z; this.radius = radius; this.time = time; this.color = color; this.kind = kind;
        }
    }

    public static class SnowFlake3D {
        public double x, y, z, vx, vy, vz;
        public float size;
        public long birth;
        public SnowFlake3D(double x, double y, double z, double vx, double vy, double vz, float size, long birth) {
            this.x = x; this.y = y; this.z = z;
            this.vx = vx; this.vy = vy; this.vz = vz;
            this.size = size; this.birth = birth;
        }
    }

    public static class StormBolt3D {
        public final double x, y, z;
        public final long birth;
        public final int seed;
        public StormBolt3D(double x, double y, double z, long birth, int seed) {
            this.x = x; this.y = y; this.z = z; this.birth = birth; this.seed = seed;
        }
    }

    public static class TrailNode {
        public final double x, y, z;
        public final long time;
        public final int color;
        public TrailNode(double x, double y, double z, long time, int color) {
            this.x = x; this.y = y; this.z = z; this.time = time; this.color = color;
        }
    }

    public static class KillAnim {
        public final double x, y, z;
        public final double srcX, srcY, srcZ;
        public final double farX, farY, farZ;
        public final float height, width, yaw;
        public final LivingEntity entityRef;
        public final int type;
        public final long time;
        public final int color;
        public boolean scorchSpawned = false;

        public KillAnim(double x, double y, double z, double srcX, double srcY, double srcZ,
                        float height, float width, float yaw, LivingEntity entityRef,
                        int type, long time, int color) {
            this.x = x; this.y = y; this.z = z;
            this.srcX = srcX; this.srcY = srcY; this.srcZ = srcZ;
            double randAng = Math.random() * Math.PI * 2.0;
            double farDist = 20.0 + Math.random() * 8.0;
            this.farX = x + Math.cos(randAng) * farDist;
            this.farY = y + 6.5 + Math.random() * 5.0;
            this.farZ = z + Math.sin(randAng) * farDist;
            this.height = height; this.width = width; this.yaw = yaw;
            this.entityRef = entityRef;
            this.type = type; this.time = time; this.color = color;
        }
    }

    public static final List<JumpRing> jumpRings = new ArrayList<>();
    public static final List<PuddleSpot> fullPuddles = new ArrayList<>();
    public static final List<GroundScorchMark> scorchMarks = new ArrayList<>();
    public static final List<SnowFlake3D> snowFlakes3D = new ArrayList<>();
    public static final List<StormBolt3D> stormBolts = new ArrayList<>();
    public static final List<TrailNode> trailNodes = new ArrayList<>();
    public static final List<KillAnim> killAnims = new ArrayList<>();

    private static final List<BlockPos> cachedSnowBlocks = new ArrayList<>();
    private static int lastScanBlockX = Integer.MAX_VALUE;
    private static int lastScanBlockZ = Integer.MAX_VALUE;
    private static boolean worldHookRegistered = false;

    public static void initWorldRenderer() {
        if (worldHookRegistered) return;
        worldHookRegistered = true;
        WorldRenderEvents.AFTER_ENTITIES.register(SunModels3D::renderNativeWorldEffects);
    }

    private static void renderNativeWorldEffects(WorldRenderContext context) {
MinecraftClient client = MinecraftClient.getInstance();
if (client == null || client.player == null || client.world == null) return;
MatrixStack matrices = context.matrices();
VertexConsumerProvider consumers = context.consumers();
if (matrices == null || consumers == null) return;
SunVisualsClient.ModConfig cfg = SunVisualsClient.cfg;
int accent = SunVisualsClient.getAccentColor();
long now = System.currentTimeMillis();
float tickDelta = client.getRenderTickCounter().getTickProgress(true);
Camera cam = client.gameRenderer.getCamera();
Vec3d camPos = cam.getCameraPos();
if (cfg.atmosphereEnabled && cfg.fogEnabled) {
renderTrueWorldFog(matrices, consumers, client, camPos, cam.getRotation(), cfg, accent, now);
}
if (cfg.atmosphereEnabled) {
if (cfg.snowOnBlocks && (cfg.atmosphereWeatherMode == 1 || cfg.atmosphereWeatherMode == 2)) {
renderSnowTextureOnBlocks(matrices, consumers, client, camPos, cfg.optimizeVisuals);
}
if (!fullPuddles.isEmpty()) {
renderTruePuddles3D(matrices, consumers, camPos, now);
}
}
if (cfg.cosmeticsEnabled && !client.options.getPerspective().isFirstPerson()) {
renderZeroLagCosmetics3D(matrices, consumers, client.player, camPos, cfg, now, tickDelta, accent);
}
if (!killAnims.isEmpty()) {
renderRealVictimEntities3D(context, matrices, client, camPos, now, cfg.killEffectScale);
}
}
private static void renderTrueWorldFog(MatrixStack matrices, VertexConsumerProvider consumers, MinecraftClient client,
Vec3d camPos, Quaternionf camRot, SunVisualsClient.ModConfig cfg, int accent, long now) {
int fogCol = (cfg.fogColorMode == 1) ? cfg.fogCustomColor : accent;
int r = (fogCol >> 16) & 0xFF;
int g = (fogCol >> 8) & 0xFF;
int b = fogCol & 0xFF;
VertexConsumer vc = consumers.getBuffer(RenderLayers.debugQuads());
float baseAlpha = MathHelper.clamp(cfg.fogAlpha, 0.08f, 1.0f);
int segs = cfg.optimizeVisuals ? 24 : 36;
float[] radii = {12.0f, 22.0f, 34.0f};
float px = (float) (client.player.getX() - camPos.x);
float py = (float) (client.player.getY() - camPos.y);
float pz = (float) (client.player.getZ() - camPos.z);
Matrix4f baseMat = matrices.peek().getPositionMatrix();
for (int layer = 0; radii.length > layer; layer++) {
float rad = radii[layer];
int midA = (int) (baseAlpha * (44 + layer * 38));
float yLow = py - 4.0f;
float yEye = py + 1.8f;
float yHigh = py + 16.0f + layer * 4.0f;
for (int i = 0; segs > i; i++) {
double a1 = (Math.PI * 2.0 * i) / segs;
double a2 = (Math.PI * 2.0 * (i + 1)) / segs;
float x1 = px + fastCos(a1) * rad;
float z1 = pz + fastSin(a1) * rad;
float x2 = px + fastCos(a2) * rad;
float z2 = pz + fastSin(a2) * rad;
vc.vertex(baseMat, x1, yLow, z1).color(r, g, b, (int) (midA * 1.15f));
vc.vertex(baseMat, x2, yLow, z2).color(r, g, b, (int) (midA * 1.15f));
vc.vertex(baseMat, x2, yEye, z2).color(r, g, b, midA);
vc.vertex(baseMat, x1, yEye, z1).color(r, g, b, midA);
vc.vertex(baseMat, x1, yEye, z1).color(r, g, b, midA);
vc.vertex(baseMat, x2, yEye, z2).color(r, g, b, midA);
vc.vertex(baseMat, x2, yHigh, z2).color(r, g, b, 0);
vc.vertex(baseMat, x1, yHigh, z1).color(r, g, b, 0);
}
}
int clouds = cfg.optimizeVisuals ? 16 : 28;
for (int i = 0; clouds > i; i++) {
double ratio = (i % 4) / 3.0;
double dist = 5.5 + ratio * 18.0;
double ang = (Math.PI * 2.0 * i) / clouds + now * (i % 2 == 0 ? 0.0001 : -0.0001);
double wx = client.player.getX() + fastCos(ang) * dist;
double wy = client.player.getY() + 0.3 + (i % 4) * 1.1;
double wz = client.player.getZ() + fastSin(ang) * dist;
float cRad = (float) (4.2 + ratio * 6.0);
int cAlpha = (int) (baseAlpha * (38 + ratio * 44));
matrices.push();
matrices.translate(wx - camPos.x, wy - camPos.y, wz - camPos.z);
matrices.multiply(camRot);
Matrix4f mat = matrices.peek().getPositionMatrix();
for (int s = 0; 10 > s; s++) {
double sa1 = (Math.PI * 2.0 * s) / 10.0;
double sa2 = (Math.PI * 2.0 * (s + 1)) / 10.0;
vc.vertex(mat, 0f, 0f, 0f).color(r, g, b, cAlpha);
vc.vertex(mat, fastCos(sa1) * cRad, fastSin(sa1) * cRad * 0.5f, 0f).color(r, g, b, 0);
vc.vertex(mat, fastCos(sa2) * cRad, fastSin(sa2) * cRad * 0.5f, 0f).color(r, g, b, 0);
vc.vertex(mat, 0f, 0f, 0f).color(r, g, b, cAlpha);
}
matrices.pop();
}
}
private static void renderSnowTextureOnBlocks(MatrixStack matrices, VertexConsumerProvider consumers, MinecraftClient client,
Vec3d camPos, boolean opt) {
int px = client.player.getBlockX();
int pz = client.player.getBlockZ();
if (Math.abs(px - lastScanBlockX) >= 2 || Math.abs(pz - lastScanBlockZ) >= 2 || cachedSnowBlocks.isEmpty()) {
lastScanBlockX = px;
lastScanBlockZ = pz;
cachedSnowBlocks.clear();
int rad = opt ? 12 : 18;
for (int dx = -rad; rad >= dx; dx++) {
for (int dz = -rad; rad >= dz; dz++) {
int bx = px + dx;
int bz = pz + dz;
int topY = client.world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, bx, bz);
BlockPos pos = new BlockPos(bx, topY - 1, bz);
BlockState state = client.world.getBlockState(pos);
BlockState above = client.world.getBlockState(pos.up());
if (!state.isAir() && state.getFluidState().isEmpty() && state.isFullCube(client.world, pos) && above.isAir()) {
cachedSnowBlocks.add(pos);
}
}
}
}
if (cachedSnowBlocks.isEmpty()) return;
VertexConsumer vc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(SNOW_BLOCK_TEX));
Matrix4f mat = matrices.peek().getPositionMatrix();
int light = 0x00F000F0;
for (int i = 0; cachedSnowBlocks.size() > i; i++) {
BlockPos bp = cachedSnowBlocks.get(i);
float x1 = (float) (bp.getX() - camPos.x);
float yBot = (float) (bp.getY() + 1.001 - camPos.y);
float yTop = (float) (bp.getY() + 1.065 - camPos.y);
float z1 = (float) (bp.getZ() - camPos.z);
float x2 = x1 + 1.0f;
float z2 = z1 + 1.0f;
addTexQuad(vc, mat, x1, yTop, z1, x1, yTop, z2, x2, yTop, z2, x2, yTop, z1, 0f, 0f, 1f, 1f, 0f, 1f, 0f, light);
addTexQuad(vc, mat, x1, yBot, z2, x2, yBot, z2, x2, yTop, z2, x1, yTop, z2, 0f, 0f, 1f, 0.125f, 0f, 0f, 1f, light);
addTexQuad(vc, mat, x2, yBot, z1, x1, yBot, z1, x1, yTop, z1, x2, yTop, z1, 0f, 0f, 1f, 0.125f, 0f, 0f, -1f, light);
addTexQuad(vc, mat, x1, yBot, z1, x1, yBot, z2, x1, yTop, z2, x1, yTop, z1, 0f, 0f, 1f, 0.125f, -1f, 0f, 0f, light);
addTexQuad(vc, mat, x2, yBot, z2, x2, yBot, z1, x2, yTop, z1, x2, yTop, z2, 0f, 0f, 1f, 0.125f, 1f, 0f, 0f, light);
}
}
private static void addTexQuad(VertexConsumer vc, Matrix4f mat,
float x1, float y1, float z1, float x2, float y2, float z2,
float x3, float y3, float z3, float x4, float y4, float z4,
float u1, float v1, float u2, float v2, float nx, float ny, float nz, int light) {
vc.vertex(mat, x1, y1, z1).color(255, 255, 255, 255).texture(u1, v1).overlay(0).light(light).normal(nx, ny, nz);
vc.vertex(mat, x2, y2, z2).color(255, 255, 255, 255).texture(u1, v2).overlay(0).light(light).normal(nx, ny, nz);
vc.vertex(mat, x3, y3, z3).color(255, 255, 255, 255).texture(u2, v2).overlay(0).light(light).normal(nx, ny, nz);
vc.vertex(mat, x4, y4, z4).color(255, 255, 255, 255).texture(u2, v1).overlay(0).light(light).normal(nx, ny, nz);
}
private static void renderTruePuddles3D(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, long now) {
VertexConsumer vc = consumers.getBuffer(RenderLayers.debugQuads());
Matrix4f mat = matrices.peek().getPositionMatrix();
for (int idx = fullPuddles.size() - 1; idx >= 0; idx--) {
PuddleSpot ps = fullPuddles.get(idx);
float age = (now - ps.time) / 10000.0f;
if (age >= 1.0f) { fullPuddles.remove(idx); continue; }
float fade = 0.08f > age ? (age / 0.08f) : (age > 0.85f ? (1.0f - (age - 0.85f) / 0.15f) : 1.0f);
int alpha = (int) (fade * 155);
float r = (float) (ps.maxRadius * Math.min(1.0f, age * 8.0f));
float cx = (float) (ps.x - camPos.x);
float cy = (float) (ps.y + 0.012 - camPos.y);
float cz = (float) (ps.z - camPos.z);
int segs = 16;
for (int s = 0; segs > s; s++) {
double a1 = (Math.PI * 2.0 * s) / segs;
double a2 = (Math.PI * 2.0 * (s + 1)) / segs;
vc.vertex(mat, cx, cy, cz).color(14, 116, 144, alpha);
vc.vertex(mat, cx + fastCos(a1) * r, cy, cz + fastSin(a1) * r).color(56, 189, 248, (int) (alpha * 0.65f));
vc.vertex(mat, cx + fastCos(a2) * r, cy, cz + fastSin(a2) * r).color(56, 189, 248, (int) (alpha * 0.65f));
vc.vertex(mat, cx, cy, cz).color(14, 116, 144, alpha);
}
}
}
// ПРОРАБОТАННЫЕ ОБЪЁМНЫЕ 3D-МОДЕЛИ КОСМЕТИКИ СО СВЕТОТЕНЬЮ И ДЕТАЛЯМИ (Blockbench-уровень!)
private static void renderZeroLagCosmetics3D(MatrixStack matrices, VertexConsumerProvider consumers, PlayerEntity p,
Vec3d camPos, SunVisualsClient.ModConfig cfg, long now, float tickDelta, int accent) {
double px = MathHelper.lerp(tickDelta, p.lastRenderX, p.getX());
double py = MathHelper.lerp(tickDelta, p.lastRenderY, p.getY());
double pz = MathHelper.lerp(tickDelta, p.lastRenderZ, p.getZ());
boolean gliding = p.isGliding() || p.isSwimming();
float bodyYaw = gliding ? MathHelper.lerpAngleDegrees(tickDelta, p.lastYaw, p.getYaw())
: MathHelper.lerpAngleDegrees(tickDelta, p.lastBodyYaw, p.bodyYaw);
float headYaw = MathHelper.lerpAngleDegrees(tickDelta, p.lastHeadYaw, p.headYaw);
float headPitch = MathHelper.lerp(tickDelta, p.lastPitch, p.getPitch());
float sc = cfg.cosmeticScale;
double sneakY = (!gliding && p.isSneaking()) ? -0.22 : 0.0;
VertexConsumer vc = consumers.getBuffer(RenderLayers.debugQuads());
// 1. ОБЪЁМНЫЕ 3D-КРЫЛЬЯ С КОСТЯНЫМ/ЭНЕРГЕТИЧЕСКИМ КАРКАСОМ И ПЕРЬЯМИ
if (cfg.wingType > 0) {
int pCol = resolvePartColor(cfg.wingColorMode, cfg.wingCustomColor, getWingPresetPrimary(cfg.wingType, accent), 0.0f);
int sCol = resolvePartColor(cfg.wingColorMode, blendColor(cfg.wingCustomColor, 0xFFFFFFFF, 0.45f), getWingPresetSecondary(cfg.wingType, accent), 0.25f);
float flap = fastSin(now / (gliding ? 140.0 : 210.0)) * (gliding ? 14.0f : 22.0f);
matrices.push();
matrices.translate(px - camPos.x, py + (gliding ? 0.35 : 1.38 + sneakY) - camPos.y, pz - camPos.z);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-bodyYaw));
if (gliding) matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(78.0f));
matrices.scale(sc, sc, sc);
// Центральное крепление крыльев на спине
Matrix4f spineMat = matrices.peek().getPositionMatrix();
drawDetailedBox3D(vc, spineMat, -0.09f, -0.14f, -0.18f, 0.09f, 0.12f, -0.12f, blendColor(pCol, 0xFF111827, 0.4f), 255);
int pairs = (cfg.wingType == 4) ? 3 : 1; // Серафим Света = 6 крыльев!
for (int pair = 0; pairs > pair; pair++) {
float pairYOff = (pair == 0) ? 0.0f : (pair == 1 ? 0.25f : -0.25f);
float pairScale = (pair == 0) ? 1.0f : (pair == 1 ? 0.85f : 0.72f);
float pairAngle = (pair == 0) ? 0.0f : (pair == 1 ? 20.0f : -24.0f);
for (int side : new int[]{-1, 1}) {
matrices.push();
matrices.translate(side * 0.09f, pairYOff, -0.15f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * (24.0f + flap)));
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * pairAngle));
matrices.scale(pairScale, pairScale, pairScale);
Matrix4f mat = matrices.peek().getPositionMatrix();
if (cfg.wingType == 14) {
// Меха-Турбины: каркас + 3 объёмных сопла с пламенем
drawDetailedBox3D(vc, mat, 0.0f, 0.04f, -0.04f, side * 1.15f, 0.14f, 0.04f, 0xFF334155, 255);
for (int jet = 0; 3 > jet; jet++) {
float jx = side * (0.34f + jet * 0.36f);
float jy = 0.06f - jet * 0.08f;
drawDetailedBox3D(vc, mat, jx - 0.10f, jy - 0.10f, -0.20f, jx + 0.10f, jy + 0.10f, 0.08f, 0xFF1E293B, 255);
drawDetailedBox3D(vc, mat, jx - 0.06f, jy - 0.06f, -0.42f, jx + 0.06f, jy + 0.06f, -0.20f, pCol, 245);
}
} else if (cfg.wingType == 3 || cfg.wingType == 6) {
// Демон Бездны / Дракон Края: объёмная костяная рука + перепонки + острые когти
drawDetailedBox3D(vc, mat, 0.0f, 0.0f, -0.03f, side * 0.65f, 0.34f, 0.03f, blendColor(pCol, 0xFF09090B, 0.45f), 255);
drawDetailedBox3D(vc, mat, side * 0.62f, 0.28f, -0.03f, side * 1.48f, 0.48f, 0.03f, blendColor(pCol, 0xFF09090B, 0.45f), 255);
// Коготь на сгибе
drawDetailedBox3D(vc, mat, side * 0.60f, 0.34f, -0.02f, side * 0.68f, 0.52f, 0.02f, 0xFFF8FAFC, 255);
// Объёмные сегменты перепонок
for (int f = 0; 8 > f; f++) {
float fx1 = side * (0.12f + f * 0.16f);
float fx2 = fx1 + side * 0.15f;
float topY = (4 > f) ? (0.04f + f * 0.08f) : (0.36f - (f - 4) * 0.04f);
float botY = topY - (0.68f - (f % 2) * 0.12f);
drawDetailedBox3D(vc, mat, fx1, botY, -0.015f, fx2, topY, 0.015f, (f % 2 == 0) ? pCol : sCol, 248);
}
} else {
// Объёмные многослойные перья (Феникс, Сакура, Серафим, Кибер, Валькирия)
drawDetailedBox3D(vc, mat, 0.0f, 0.02f, -0.035f, side * 0.85f, 0.26f, 0.035f, sCol, 255);
int feathers = cfg.optimizeVisuals ? 9 : 13;
for (int f = 0; feathers > f; f++) {
float t = f / (float) feathers;
float fx1 = side * (0.08f + t * 1.38f);
float fx2 = fx1 + side * (1.38f / feathers + 0.015f);
float topY = fastSin(t * Math.PI * 0.78) * 0.52f + 0.08f;
float botY = topY - (0.82f * (1.0f - t * 0.38f));
int fCol = (f % 3 == 0) ? sCol : pCol;
drawDetailedBox3D(vc, mat, fx1, botY, -0.02f, fx2, topY, 0.02f, fCol, 252);
}
}
matrices.pop();
}
}
matrices.pop();
}
// 2. ОБЪЁМНЫЙ 3D-ПЛАЩ С ЗОЛОТОЙ/НЕОНОВОЙ РАМКОЙ И УЗОРОМ В ЦЕНТРЕ
if (cfg.capeType > 0 && !gliding) {
int cCol = resolvePartColor(cfg.capeColorMode, cfg.capeCustomColor, getCapePresetColor(cfg.capeType, accent), 0.1f);
int trimCol = blendColor(cCol, 0xFFFFFFFF, 0.65f);
double speed = Math.sqrt(p.getVelocity().horizontalLengthSquared());
float swing = 12.0f + (float) Math.min(52.0, speed * 190.0) + fastSin(now / 260.0) * 3.0f;
matrices.push();
matrices.translate(px - camPos.x, py + 1.42 + sneakY - camPos.y, pz - camPos.z);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-bodyYaw));
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(swing));
matrices.scale(sc, sc, sc);
Matrix4f mat = matrices.peek().getPositionMatrix();
drawDetailedBox3D(vc, mat, -0.26f, -0.94f, -0.175f, 0.26f, 0.0f, -0.145f, cCol, 255);
drawDetailedBox3D(vc, mat, -0.28f, -0.97f, -0.18f, 0.28f, -0.91f, -0.14f, trimCol, 255);
drawDetailedBox3D(vc, mat, -0.06f, -0.56f, -0.182f, 0.06f, -0.34f, -0.142f, trimCol, 255);
matrices.pop();
}
// 3. ДЕТАЛИЗИРОВАННЫЕ 3D-ШЛЯПЫ ПО НАЗВАНИЯМ (ПОВОРАЧИВАЮТСЯ ВМЕСТЕ С ГОЛОВОЙ ИГРОКА!)
if (cfg.hatType > 0) {
int hCol = resolvePartColor(cfg.hatColorMode, cfg.hatCustomColor, getHatPresetColor(cfg.hatType, accent), 0.15f);
matrices.push();
matrices.translate(px - camPos.x, py + (gliding ? 0.42 : p.getHeight() - 0.22 + sneakY) - camPos.y, pz - camPos.z);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-headYaw));
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(headPitch * 0.65f));
matrices.translate(0.0f, 0.22f, 0.0f);
matrices.scale(sc, sc, sc);
Matrix4f mat = matrices.peek().getPositionMatrix();
switch (cfg.hatType) {
case 1 -> { // ШЛЯПА ЛЯГУШКИ: объёмная шапочка + 2 выпуклых глаза со зрачками + розовые щёчки!
drawDetailedBox3D(vc, mat, -0.27f, -0.03f, -0.27f, 0.27f, 0.08f, 0.27f, hCol, 255);
drawDetailedBox3D(vc, mat, -0.24f, 0.08f, -0.24f, 0.24f, 0.12f, 0.24f, blendColor(hCol, 0xFFFFFFFF, 0.15f), 255);
for (int side : new int[]{-1, 1}) {
float ex = side * 0.15f;
// Надбровный бугорок
drawDetailedBox3D(vc, mat, ex - 0.08f, 0.08f, 0.02f, ex + 0.08f, 0.21f, 0.19f, hCol, 255);
// Белок глаза
drawDetailedBox3D(vc, mat, ex - 0.06f, 0.10f, 0.17f, ex + 0.06f, 0.19f, 0.215f, 0xFFFFFFFF, 255);
// Зрачок
drawDetailedBox3D(vc, mat, ex - 0.03f, 0.12f, 0.205f, ex + 0.03f, 0.17f, 0.225f, 0xFF0F172A, 255);
// Розовая щёчка сбоку шапки
drawDetailedBox3D(vc, mat, side * 0.26f, -0.01f, 0.06f, side * 0.285f, 0.04f, 0.16f, 0xFFF472B6, 255);
}
}
case 2 -> { // КОРОНА ИМПЕРАТОРА: бархатный купол + золотой обод + 8 зубцов + самоцветы
drawDetailedBox3D(vc, mat, -0.22f, 0.02f, -0.22f, 0.22f, 0.15f, 0.22f, 0xFF991B1B, 255);
drawDetailedBox3D(vc, mat, -0.27f, 0.0f, -0.27f, 0.27f, 0.09f, 0.27f, hCol, 255);
// 8 зубцов по периметру
float[][] spikes = {{-0.24f, 0.24f}, {0f, 0.25f}, {0.24f, 0.24f}, {0.25f, 0f}, {0.24f, -0.24f}, {0f, -0.25f}, {-0.24f, -0.24f}, {-0.25f, 0f}};
for (int i = 0; spikes.length > i; i++) {
float sx = spikes[i][0], sz = spikes[i][1];
drawDetailedBox3D(vc, mat, sx - 0.035f, 0.09f, sz - 0.035f, sx + 0.035f, 0.21f, sz + 0.035f, hCol, 255);
drawDetailedBox3D(vc, mat, sx - 0.02f, 0.21f, sz - 0.02f, sx + 0.02f, 0.25f, sz + 0.02f, 0xFFFFFFFF, 255);
}
// Рубин спереди и сапфиры по бокам
drawDetailedBox3D(vc, mat, -0.03f, 0.025f, 0.265f, 0.03f, 0.075f, 0.285f, 0xFFEF4444, 255);
drawDetailedBox3D(vc, mat, -0.285f, 0.025f, -0.03f, -0.265f, 0.075f, 0.03f, 0xFF38BDF8, 255);
drawDetailedBox3D(vc, mat, 0.265f, 0.025f, -0.03f, 0.285f, 0.075f, 0.03f, 0xFF38BDF8, 255);
}
case 3 -> { // НИМБ АНГЕЛА: объёмное 3D-кольцо из 16 сегментов
int segs = 16;
for (int i = 0; segs > i; i++) {
double a = (Math.PI * 2.0 * i) / segs + now * 0.002;
float nx = fastCos(a) * 0.24f;
float nz = fastSin(a) * 0.24f;
drawDetailedBox3D(vc, mat, nx - 0.035f, 0.19f, nz - 0.035f, nx + 0.035f, 0.24f, nz + 0.035f, i % 2 == 0 ? 0xFFFFFFFF : hCol, 255);
}
}
case 4, 10 -> { // РОГА ДЕМОНА / ЧЁРТИК-РОЖКИ: многосегментные изогнутые объёмные рога
for (int side : new int[]{-1, 1}) {
drawDetailedBox3D(vc, mat, side * 0.15f - 0.05f, 0.0f, -0.02f, side * 0.15f + 0.05f, 0.11f, 0.08f, 0xFF27272A, 255);
drawDetailedBox3D(vc, mat, side * 0.21f - 0.045f, 0.10f, 0.02f, side * 0.21f + 0.045f, 0.21f, 0.11f, hCol, 255);
drawDetailedBox3D(vc, mat, side * 0.25f - 0.035f, 0.20f, 0.07f, side * 0.25f + 0.035f, 0.31f, 0.15f, hCol, 255);
drawDetailedBox3D(vc, mat, side * 0.23f - 0.025f, 0.30f, 0.13f, side * 0.23f + 0.025f, 0.40f, 0.19f, 0xFFF8FAFC, 255);
}
}
case 5 -> { // КИБЕР-ВИЗОР: очки-экран + дужки + боковой модуль с антенной
drawDetailedBox3D(vc, mat, -0.27f, -0.25f, 0.245f, 0.27f, -0.12f, 0.285f, hCol, 240);
drawDetailedBox3D(vc, mat, -0.25f, -0.23f, 0.275f, 0.25f, -0.14f, 0.295f, 0xFFFFFFFF, 200);
drawDetailedBox3D(vc, mat, -0.28f, -0.21f, -0.18f, -0.25f, -0.15f, 0.27f, 0xFF1E293B, 255);
drawDetailedBox3D(vc, mat, 0.25f, -0.21f, -0.18f, 0.28f, -0.15f, 0.27f, 0xFF1E293B, 255);
drawDetailedBox3D(vc, mat, 0.27f, -0.16f, 0.02f, 0.30f, 0.12f, 0.06f, hCol, 255);
}
case 6 -> { // УШКИ НЕКО: 3-ступенчатые пушистые 3D-ушки с розовой серединкой
for (int side : new int[]{-1, 1}) {
float cx = side * 0.16f;
drawDetailedBox3D(vc, mat, cx - 0.08f, 0.0f, 0.02f, cx + 0.08f, 0.08f, 0.08f, hCol, 255);
drawDetailedBox3D(vc, mat, cx - 0.06f, 0.08f, 0.025f, cx + 0.06f, 0.16f, 0.075f, hCol, 255);
drawDetailedBox3D(vc, mat, cx - 0.035f, 0.16f, 0.03f, cx + 0.035f, 0.23f, 0.07f, hCol, 255);
drawDetailedBox3D(vc, mat, cx - 0.04f, 0.03f, 0.072f, cx + 0.04f, 0.14f, 0.085f, 0xFFF472B6, 255);
}
}
case 7 -> { // ШЛЯПА МАГА: широкие поля + золотой ремешок + изогнутый колпак со звездой
drawDetailedBox3D(vc, mat, -0.44f, 0.0f, -0.44f, 0.44f, 0.045f, 0.44f, hCol, 255);
drawDetailedBox3D(vc, mat, -0.24f, 0.045f, -0.24f, 0.24f, 0.11f, 0.24f, 0xFFFACC15, 255);
drawDetailedBox3D(vc, mat, -0.22f, 0.11f, -0.22f, 0.22f, 0.25f, 0.22f, hCol, 255);
drawDetailedBox3D(vc, mat, -0.15f, 0.25f, -0.17f, 0.15f, 0.40f, 0.13f, hCol, 255);
drawDetailedBox3D(vc, mat, -0.08f, 0.40f, -0.14f, 0.08f, 0.54f, 0.04f, hCol, 255);
drawDetailedBox3D(vc, mat, -0.04f, 0.52f, -0.18f, 0.04f, 0.60f, -0.10f, 0xFFFEF08A, 255);
}
case 8 -> { // САМУРАЙСКИЙ ШЛЕМ (КАБУТО): купол + назатыльник + золотой герб-полумесяц
drawDetailedBox3D(vc, mat, -0.28f, -0.03f, -0.28f, 0.28f, 0.13f, 0.28f, hCol, 255);
drawDetailedBox3D(vc, mat, -0.22f, 0.13f, -0.22f, 0.22f, 0.19f, 0.22f, blendColor(hCol, 0xFF09090B, 0.35f), 255);
drawDetailedBox3D(vc, mat, -0.30f, -0.12f, -0.30f, 0.30f, -0.03f, 0.08f, 0xFF1E293B, 255);
// Золотая кувагата (рога самурая)
drawDetailedBox3D(vc, mat, -0.04f, 0.11f, 0.27f, 0.04f, 0.20f, 0.31f, 0xFFFACC15, 255);
drawDetailedBox3D(vc, mat, -0.22f, 0.18f, 0.27f, -0.04f, 0.25f, 0.30f, 0xFFFACC15, 255);
drawDetailedBox3D(vc, mat, 0.04f, 0.18f, 0.27f, 0.22f, 0.25f, 0.30f, 0xFFFACC15, 255);
}
case 9 -> { // КРИСТАЛЛ НАД ГОЛОВОЙ: вращающийся 3D-кристалл + 2 мини-спутника
float spin = (now % 3000L) / 3000.0f * 360.0f;
matrices.translate(0.0f, 0.34f + fastSin(now / 250.0) * 0.04f, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(spin));
Matrix4f cMat = matrices.peek().getPositionMatrix();
drawDetailedBox3D(vc, cMat, -0.11f, -0.11f, -0.11f, 0.11f, 0.11f, 0.11f, hCol, 255);
drawDetailedBox3D(vc, cMat, -0.06f, 0.11f, -0.06f, 0.06f, 0.21f, 0.06f, 0xFFFFFFFF, 255);
drawDetailedBox3D(vc, cMat, -0.06f, -0.21f, -0.06f, 0.06f, -0.11f, 0.06f, 0xFFFFFFFF, 255);
drawDetailedBox3D(vc, cMat, 0.22f, -0.03f, -0.03f, 0.28f, 0.03f, 0.03f, hCol, 255);
drawDetailedBox3D(vc, cMat, -0.28f, -0.03f, -0.03f, -0.22f, 0.03f, 0.03f, hCol, 255);
}
case 11 -> { // ПЛАМЕННЫЙ ВЕНЕЦ: живые 3D-языки пламени по кругу
drawDetailedBox3D(vc, mat, -0.27f, 0.0f, -0.27f, 0.27f, 0.06f, 0.27f, 0xFFEA580C, 255);
for (int i = 0; 12 > i; i++) {
double a = (Math.PI * 2.0 * i) / 12.0;
float fx = fastCos(a) * 0.25f, fz = fastSin(a) * 0.25f;
float fh = 0.14f + Math.abs(fastSin(now * 0.008 + i * 1.3)) * 0.14f;
drawDetailedBox3D(vc, mat, fx - 0.03f, 0.06f, fz - 0.03f, fx + 0.03f, 0.06f + fh, fz + 0.03f, i % 2 == 0 ? 0xFFFACC15 : 0xFFEF4444, 250);
}
}
case 13 -> { // ОРБИТА САТУРНА: объёмная планета + двойное кольцо + луна
drawDetailedBox3D(vc, mat, -0.13f, 0.15f, -0.13f, 0.13f, 0.37f, 0.13f, hCol, 255);
for (int i = 0; 16 > i; i++) {
double a = (Math.PI * 2.0 * i) / 16.0 + now * 0.0015;
float rx = fastCos(a) * 0.29f, rz = fastSin(a) * 0.29f;
drawDetailedBox3D(vc, mat, rx - 0.045f, 0.24f, rz - 0.045f, rx + 0.045f, 0.27f, rz + 0.045f, 0xFFFFFFFF, 240);
}
}
default -> { // ЛЕДЯНАЯ ДИАДЕМА / КОРОНА БЕЗДНЫ
drawDetailedBox3D(vc, mat, -0.27f, 0.0f, -0.27f, 0.27f, 0.08f, 0.27f, hCol, 255);
drawDetailedBox3D(vc, mat, -0.05f, 0.08f, 0.23f, 0.05f, 0.25f, 0.28f, 0xFFFFFFFF, 255);
drawDetailedBox3D(vc, mat, -0.15f, 0.08f, 0.22f, -0.08f, 0.19f, 0.27f, hCol, 255);
drawDetailedBox3D(vc, mat, 0.08f, 0.08f, 0.22f, 0.15f, 0.19f, 0.27f, hCol, 255);
}
}
matrices.pop();
}
// 4. ДЕТАЛИЗИРОВАННЫЕ 3D-ПИТОМЦЫ НА ПЛЕЧЕ (7 УНИКАЛЬНЫХ МОДЕЛЕК!)
if (cfg.petType > 0) {
int pCol = resolvePartColor(cfg.petColorMode, cfg.petCustomColor, getPetPresetColor(cfg.petType, accent), 0.35f);
float bob = fastSin(now / 190.0) * 0.05f;
matrices.push();
matrices.translate(px - camPos.x, py + (gliding ? 0.52 : 1.52 + sneakY) + bob - camPos.y, pz - camPos.z);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-bodyYaw));
matrices.translate(-0.46f * sc, 0.0f, 0.0f);
matrices.scale(sc, sc, sc);
Matrix4f mat = matrices.peek().getPositionMatrix();
switch (cfg.petType) {
case 1 -> { // Огненный Чёртик: тело + голова + рожки + ручки + хвостик
drawDetailedBox3D(vc, mat, -0.08f, -0.10f, -0.07f, 0.08f, 0.07f, 0.07f, pCol, 255);
drawDetailedBox3D(vc, mat, -0.085f, 0.07f, -0.085f, 0.085f, 0.22f, 0.085f, pCol, 255);
drawDetailedBox3D(vc, mat, -0.06f, 0.12f, 0.08f, -0.02f, 0.16f, 0.095f, 0xFFFEF08A, 255);
drawDetailedBox3D(vc, mat, 0.02f, 0.12f, 0.08f, 0.06f, 0.16f, 0.095
f, 0xFFFEF08A, 255);
drawDetailedBox3D(vc, mat, -0.07f, 0.22f, -0.02f, -0.03f, 0.30f, 0.03f, 0xFF18181B, 255);
drawDetailedBox3D(vc, mat, 0.03f, 0.22f, -0.02f, 0.07f, 0.30f, 0.03f, 0xFF18181B, 255);
drawDetailedBox3D(vc, mat, -0.02f, -0.06f, -0.18f, 0.02f, -0.02f, -0.07f, pCol, 255);
}
case 2 -> { // Дракончик Энда: чёрное тело + фиолетовые глаза + машущие крылья + хвост
drawDetailedBox3D(vc, mat, -0.08f, -0.08f, -0.12f, 0.08f, 0.06f, 0.10f, 0xFF18181B, 255);
drawDetailedBox3D(vc, mat, -0.075f, 0.06f, 0.02f, 0.075f, 0.19f, 0.16f, 0xFF18181B, 255);
drawDetailedBox3D(vc, mat, -0.06f, 0.10f, 0.155f, -0.02f, 0.14f, 0.17f, 0xFFD946EF, 255);
drawDetailedBox3D(vc, mat, 0.02f, 0.10f, 0.155f, 0.06f, 0.14f, 0.17f, 0xFFD946EF, 255);
float dFlap = fastSin(now / 110.0) * 0.08f;
drawDetailedBox3D(vc, mat, -0.26f, 0.03f + dFlap, -0.06f, -0.08f, 0.06f + dFlap, 0.04f, pCol, 255);
drawDetailedBox3D(vc, mat, 0.08f, 0.03f + dFlap, -0.06f, 0.26f, 0.06f + dFlap, 0.04f, pCol, 255);
drawDetailedBox3D(vc, mat, -0.03f, -0.05f, -0.26f, 0.03f, 0.01f, -0.12f, 0xFF27272A, 255);
}
case 3 -> { // Мини-Призрак: белый округлый силуэт с тёмными глазками и парящим хвостом
drawDetailedBox3D(vc, mat, -0.09f, -0.04f, -0.09f, 0.09f, 0.20f, 0.09f, 0xFFF8FAFC, 235);
drawDetailedBox3D(vc, mat, -0.06f, 0.10f, 0.085f, -0.025f, 0.15f, 0.10f, 0xFF0F172A, 255);
drawDetailedBox3D(vc, mat, 0.025f, 0.10f, 0.085f, 0.06f, 0.15f, 0.10f, 0xFF0F172A, 255);
drawDetailedBox3D(vc, mat, -0.14f, 0.03f, -0.03f, -0.09f, 0.09f, 0.03f, 0xFFE2E8F0, 230);
drawDetailedBox3D(vc, mat, 0.09f, 0.03f, -0.03f, 0.14f, 0.09f, 0.03f, 0xFFE2E8F0, 230);
}
case 4 -> { // Сфера Дрона: корпус + светящийся объектив + вращающийся винт сверху
drawDetailedBox3D(vc, mat, -0.09f, -0.02f, -0.09f, 0.09f, 0.14f, 0.09f, 0xFF334155, 255);
drawDetailedBox3D(vc, mat, -0.045f, 0.03f, 0.085f, 0.045f, 0.09f, 0.105f, pCol, 255);
drawDetailedBox3D(vc, mat, -0.02f, 0.14f, -0.02f, 0.02f, 0.19f, 0.02f, 0xFF94A3B8, 255);
float rot = (now % 400L) / 400.0f * 360.0f;
matrices.translate(0.0f, 0.19f, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(rot));
Matrix4f rMat = matrices.peek().getPositionMatrix();
drawDetailedBox3D(vc, rMat, -0.18f, 0.0f, -0.02f, 0.18f, 0.02f, 0.02f, 0xFFFFFFFF, 255);
drawDetailedBox3D(vc, rMat, -0.02f, 0.0f, -0.18f, 0.02f, 0.02f, 0.18f, 0xFFFFFFFF, 255);
}
case 5 -> { // Огненный Блейз: голова + 4 вращающихся огненных стержня вокруг
drawDetailedBox3D(vc, mat, -0.08f, 0.05f, -0.08f, 0.08f, 0.21f, 0.08f, 0xFFF59E0B, 255);
drawDetailedBox3D(vc, mat, -0.05f, 0.11f, 0.075f, -0.02f, 0.14f, 0.09f, 0xFF0F172A, 255);
drawDetailedBox3D(vc, mat, 0.02f, 0.11f, 0.075f, 0.05f, 0.14f, 0.09f, 0xFF0F172A, 255);
for (int s = 0; 4 > s; s++) {
double a = (Math.PI * 0.5 * s) + now * 0.006;
float rx = fastCos(a) * 0.16f, rz = fastSin(a) * 0.16f;
drawDetailedBox3D(vc, mat, rx - 0.02f, -0.08f, rz - 0.02f, rx + 0.02f, 0.08f, rz + 0.02f, 0xFFFACC15, 255);
}
}
case 6 -> { // Кристальный Куб: вращающийся внешний контур + яркое ядро
float spin = (now % 2400L) / 2400.0f * 360.0f;
matrices.translate(0.0f, 0.06f, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(spin));
Matrix4f cMat = matrices.peek().getPositionMatrix();
drawDetailedBox3D(vc, cMat, -0.06f, -0.06f, -0.06f, 0.06f, 0.06f, 0.06f, 0xFFFFFFFF, 255);
drawDetailedBox3D(vc, cMat, -0.11f, -0.11f, -0.11f, 0.11f, 0.11f, 0.11f, pCol, 150);
}
default -> { // Снеговичок в цилиндре и с морковкой!
drawDetailedBox3D(vc, mat, -0.08f, -0.10f, -0.08f, 0.08f, 0.04f, 0.08f, 0xFFF8FAFC, 255);
drawDetailedBox3D(vc, mat, -0.065f, 0.04f, -0.065f, 0.065f, 0.16f, 0.065f, 0xFFF8FAFC, 255);
drawDetailedBox3D(vc, mat, -0.015f, 0.09f, 0.06f, 0.015f, 0.115f, 0.12f, 0xFFF97316, 255);
drawDetailedBox3D(vc, mat, -0.09f, 0.16f, -0.09f, 0.09f, 0.18f, 0.09f, 0xFF18181B, 255);
drawDetailedBox3D(vc, mat, -0.06f, 0.18f, -0.06f, 0.06f, 0.25f, 0.06f, 0xFF18181B, 255);
}
}
matrices.pop();
}
}
// Отрисовка 3D-параллелепипеда с настоящей светотенью по всем 6 граням (как в Blockbench)
private static void drawDetailedBox3D(VertexConsumer vc, Matrix4f mat, float x1, float y1, float z1, float x2, float y2, float z2, int argb, int alpha) {
int r = (argb >> 16) & 0xFF;
int g = (argb >> 8) & 0xFF;
int b = argb & 0xFF;
// Верхняя грань (светлее)
int rTop = Math.min(255, (int) (r * 1.15f)), gTop = Math.min(255, (int) (g * 1.15f)), bTop = Math.min(255, (int) (b * 1.15f));
// Боковые грани (чуть темнее)
int rSide = (int) (r * 0.85f), gSide = (int) (g * 0.85f), bSide = (int) (b * 0.85f);
// Задняя/нижняя грань (тень)
int rBot = (int) (r * 0.68f), gBot = (int) (g * 0.68f), bBot = (int) (b * 0.68f);
// Front (+Z)
vc.vertex(mat, x1, y1, z2).color(r, g, b, alpha); vc.vertex(mat, x2, y1, z2).color(r, g, b, alpha);
vc.vertex(mat, x2, y2, z2).color(r, g, b, alpha); vc.vertex(mat, x1, y2, z2).color(r, g, b, alpha);
// Back (-Z)
vc.vertex(mat, x2, y1, z1).color(rBot, gBot, bBot, alpha); vc.vertex(mat, x1, y1, z1).color(rBot, gBot, bBot, alpha);
vc.vertex(mat, x1, y2, z1).color(rBot, gBot, bBot, alpha); vc.vertex(mat, x2, y2, z1).color(rBot, gBot, bBot, alpha);
// Top (+Y)
vc.vertex(mat, x1, y2, z2).color(rTop, gTop, bTop, alpha); vc.vertex(mat, x2, y2, z2).color(rTop, gTop, bTop, alpha);
vc.vertex(mat, x2, y2, z1).color(rTop, gTop, bTop, alpha); vc.vertex(mat, x1, y2, z1).color(rTop, gTop, bTop, alpha);
// Bottom (-Y)
vc.vertex(mat, x1, y1, z1).color(rBot, gBot, bBot, alpha); vc.vertex(mat, x2, y1, z1).color(rBot, gBot, bBot, alpha);
vc.vertex(mat, x2, y1, z2).color(rBot, gBot, bBot, alpha); vc.vertex(mat, x1, y1, z2).color(rBot, gBot, bBot, alpha);
// Left (-X)
vc.vertex(mat, x1, y1, z1).color(rSide, gSide, bSide, alpha); vc.vertex(mat, x1, y1, z2).color(rSide, gSide, bSide, alpha);
vc.vertex(mat, x1, y2, z2).color(rSide, gSide, bSide, alpha); vc.vertex(mat, x1, y2, z1).color(rSide, gSide, bSide, alpha);
// Right (+X)
vc.vertex(mat, x2, y1, z2).color(rSide, gSide, bSide, alpha); vc.vertex(mat, x2, y1, z1).color(rSide, gSide, bSide, alpha);
vc.vertex(mat, x2, y2, z1).color(rSide, gSide, bSide, alpha); vc.vertex(mat, x2, y2, z2).color(rSide, gSide, bSide, alpha);
}
@SuppressWarnings({"unchecked", "rawtypes"})
private static void renderRealVictimEntities3D(WorldRenderContext context, MatrixStack matrices, MinecraftClient client,
Vec3d camPos, long now, float kScale) {
var queue = context.commandQueue();
if (queue == null) return;
var dispatcher = client.getEntityRenderDispatcher();
for (int idx = 0; killAnims.size() > idx; idx++) {
KillAnim ka = killAnims.get(idx);
float age = (now - ka.time) / 4200.0f;
if (0.0f > age || age >= 1.0f) continue;
LivingEntity targetEntity = (ka.entityRef != null) ? ka.entityRef : client.player;
if (targetEntity == null) continue;
double offX = 0, offY = 0, offZ = 0;
float scale = kScale;
float tiltBack = 0f;
float rollSide = 0f;
float spinYaw = ka.yaw;
float limbProg = 0f;
float limbAmp = 0f;
float deathTimeVal = 0f;
boolean visible = true;
switch (ka.type) {
case 1 -> {
double flight = Math.min(1.0, age / 0.25);
double dx = ka.x - ka.farX, dz = ka.z - ka.farZ;
double len = Math.max(0.01, Math.sqrt(dx * dx + dz * dz));
double nx = dx / len, nz = dz / len;
float fallProg = flight >= 1.0 ? Math.min(1.0f, (age - 0.25f) / 0.35f) : 0.0f;
offX = nx * fallProg * 1.15 * kScale;
offZ = nz * fallProg * 1.15 * kScale;
offY = fallProg * 0.14 * kScale;
tiltBack = fallProg * 90.0f;
}
case 2 -> {
float pullProg = Math.min(1.0f, age / 0.85f);
if (pullProg >= 0.98f) { visible = false; break; }
scale = Math.max(0.05f, (1.0f - pullProg * 0.94f)) * kScale;
double spinAng = pullProg * Math.PI * 5.0;
double orbitR = (1.0f - pullProg) * 0.45 * kScale;
offX = fastCos(spinAng) * orbitR;
offY = pullProg * (Math.max(1.5f, ka.height) * 0.65 * kScale);
offZ = fastSin(spinAng) * orbitR;
spinYaw = ka.yaw + pullProg * 720f;
tiltBack = pullProg * 65f;
}
case 3 -> {
float fall = Math.min(1.0f, age / 0.35f);
tiltBack = fall * 90f;
offY = fall * 0.14 * kScale;
scale = kScale * Math.max(0.05f, 1.0f - Math.max(0f, (age - 0.55f) * 2.1f));
}
case 4 -> {
double dx = ka.x - ka.srcX, dz = ka.z - ka.srcZ;
double len = Math.max(0.01, Math.sqrt(dx * dx + dz * dz));
float fly = Math.min(1.0f, age / 0.50f);
offX = (dx / len) * fly * 2.8 * kScale;
offZ = (dz / len) * fly * 2.8 * kScale;
offY = fastSin(fly * Math.PI) * 1.65 * kScale + (fly * 0.14 * kScale);
tiltBack = fly * 90f;
}
case 5 -> {
offY = age * 3.5 * kScale;
spinYaw = ka.yaw + age * 360f;
scale = kScale * Math.max(0.05f, 1.0f - age * 0.75f);
}
case 6 -> scale = kScale;
case 7 -> {
float bAge = Math.min(1.0f, age / 0.75f);
tiltBack = Math.min(90f, bAge * 130f);
offY = (tiltBack / 90f) * 0.14 * kScale;
scale = kScale * Math.max(0.05f, 1.0f - Math.max(0f, (age - 0.35f) * 1.5f));
}
case 8 -> {
float swirl = Math.min(1.0f, age / 0.65f);
offY = fastSin(swirl * Math.PI) * 1.5 * kScale + (swirl * 0.14 * kScale);
double spin = swirl * 12.0;
double radOff = swirl * 0.55 * kScale;
offX = fastCos(spin) * radOff;
offZ = fastSin(spin) * radOff;
spinYaw = ka.yaw + swirl * 720f;
tiltBack = swirl * 90f;
}
case 9 -> {
float fall = Math.min(1.0f, age / 0.32f);
if (fall >= 1.0f) {
tiltBack = 90f;
offY = 0.14 * kScale;
scale = kScale * Math.max(0.05f, 1.0f - (age - 0.32f) * 1.4f);
}
}
case 10 -> {
float dragProgress = 0.35f > age ? 0.0f : ((age - 0.35f) / 0.65f);
offY = -dragProgress * (Math.max(1.5f, ka.height) + 0.35);
}
case 11 -> {
float sinkProg = Math.min(1.0f, age / 0.55f);
offY = -sinkProg * Math.max(1.5f, ka.height);
}
case 12 -> {
float pull = Math.min(1.0f, age / 0.85f);
scale = kScale * Math.max(0.05f, 1.0f - pull * 0.92f);
spinYaw = ka.yaw + pull * 540f;
}
case 13 -> {
float seal = 0.35f > age ? 0.0f : Math.min(1.0f, (age - 0.35f) / 0.60f);
scale = kScale * Math.max(0.05f, 1.0f - seal * 0.85f);
offY = seal * 0.45 * kScale;
spinYaw = ka.yaw + seal * 180f;
}
case 14 -> {
scale = kScale * Math.max(0.05f, 1.0f - age * 0.95f);
}
case 15 -> {
float yawRad = (float) Math.toRadians(ka.yaw);
double runDirX = -Math.sin(yawRad);
double runDirZ = Math.cos(yawRad);
if (0.40f > age) {
float runPhase = age / 0.40f;
double runDist = runPhase * 3.5 * kScale;
offX = runDirX * runDist;
offZ = runDirZ * runDist;
offY = 0.0;
tiltBack = 0f;
spinYaw = ka.yaw;
limbProg = runPhase * 26.0f;
limbAmp = 1.0f;
deathTimeVal = 0.0f;
} else {
float boom = (age - 0.40f) / 0.60f;
float flyArc = Math.min(1.0f, boom / 0.55f);
double baseRun = 3.5 * kScale;
offX = runDirX * (baseRun + flyArc * 2.8 * kScale);
offZ = runDirZ * (baseRun + flyArc * 2.8 * kScale);
offY = fastSin(flyArc * Math.PI) * 1.45 * kScale + (flyArc * 0.14 * kScale);
tiltBack = flyArc * 90.0f;
rollSide = 0f;
spinYaw = ka.yaw;
limbProg = 0f;
limbAmp = 0f;
deathTimeVal = Math.min(20.0f, flyArc * 20.0f);
scale = kScale * Math.max(0.05f, 1.0f - Math.max(0f, (boom - 0.68f)) * 3.1f);
}
}
default -> {
float fall = Math.min(1.0f, age / 0.45f);
tiltBack = fall * 90f;
offY = fall * 0.14 * kScale;
}
}
if (!visible || 0.03f >= scale) continue;
try {
EntityRenderer renderer = dispatcher.getRenderer(targetEntity);
EntityRenderState state = renderer.getAndUpdateRenderState(targetEntity, 1.0f);
state.x = ka.x + offX;
state.y = ka.y + offY;
state.z = ka.z + offZ;
if (state instanceof LivingEntityRenderState livingState) {
if (ka.type == 15) {
livingState.limbSwingAnimationProgress = limbProg;
livingState.limbSwingAmplitude = limbAmp;
livingState.deathTime = deathTimeVal;
} else {
livingState.limbSwingAmplitude = 0.0f;
livingState.deathTime = Math.min(20.0f, age * 20.0f);
}
}
matrices.push();
matrices.translate(state.x - camPos.x, state.y - camPos.y, state.z - camPos.z);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-spinYaw));
if (tiltBack != 0f) matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-tiltBack));
if (rollSide != 0f) matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(rollSide));
matrices.scale(scale, scale, scale);
renderer.render(state, matrices, queue, context.worldState().cameraRenderState);
matrices.pop();
} catch (Throwable ignored) {}
}
}
    private static class Projector {
        final Vec3d camPos;
        final Quaternionf invRot;
        final float halfW, halfH, projScale;

        Projector(MinecraftClient client) {
            Camera cam = client.gameRenderer.getCamera();
            this.camPos = cam.getCameraPos();
            this.invRot = new Quaternionf(cam.getRotation()).conjugate();
            double fov = client.options.getFov().getValue();
            this.halfW = client.getWindow().getScaledWidth() * 0.5f;
            this.halfH = client.getWindow().getScaledHeight() * 0.5f;
            this.projScale = (float) (halfH / Math.tan(Math.toRadians(fov * 0.5)));
        }

        int[] project(double wx, double wy, double wz) {
            Vector3f rel = new Vector3f((float) (wx - camPos.x), (float) (wy - camPos.y), (float) (wz - camPos.z));
            rel.rotate(invRot);
            if (rel.z >= -0.08f) return null;
            int sx = (int) (halfW + (rel.x / -rel.z) * projScale);
            int sy = (int) (halfH - (rel.y / -rel.z) * projScale);
            float scale = projScale / -rel.z;
            return new int[]{sx, sy, (int) Math.max(1, scale * 0.068f)};
        }

        int[] projectSky(double dx, double dy, double dz) {
            Vector3f rel = new Vector3f((float) dx, (float) dy, (float) dz);
            rel.rotate(invRot);
            if (rel.z >= -0.05f) return null;
            int sx = (int) (halfW + (rel.x / -rel.z) * projScale);
            int sy = (int) (halfH - (rel.y / -rel.z) * projScale);
            return new int[]{sx, sy};
        }
    }

    public static int withAlpha(int alpha, int rgb) {
        return (MathHelper.clamp(alpha, 0, 255) << 24) | (rgb & 0x00FFFFFF);
    }

    public static int resolvePartColor(int mode, int customColor, int themeAccent, float offset) {
        if (mode == 2) {
            float hue = ((System.currentTimeMillis() % 3500L) / 3500.0f + offset) % 1.0f;
            return Color.HSBtoRGB(hue, 0.82f, 1.0f) | 0xFF000000;
        }
        if (mode == 1) return customColor | 0xFF000000;
        return themeAccent | 0xFF000000;
    }

    public static void drawPlayerBadge2D(DrawContext ctx, int x, int y, int size, int accent) {
        int cx = x + size / 2;
        int cy = y + size / 2;
        SunVisualsClient.drawSmoothRect(ctx, x, y, size, size, size / 2, withAlpha(36, accent));
        int midR = Math.max(4, (int) (size * 0.34f));
        SunVisualsClient.drawSmoothRect(ctx, cx - midR, cy - midR, midR * 2, midR * 2, midR, withAlpha(85, accent));

        int coreR = Math.max(3, (int) (size * 0.22f));
        SunVisualsClient.drawSmoothRect(ctx, cx - coreR, cy - coreR, coreR * 2, coreR * 2, coreR, accent);
        int innerR = Math.max(2, coreR - 1);
        SunVisualsClient.drawSmoothRect(ctx, cx - innerR, cy - innerR, innerR * 2, innerR * 2, innerR, 0xFFFFFFFF);

        int rays = size >= 28 ? 12 : 8;
        for (int i = 0; rays > i; i++) {
            double ang = (Math.PI * 2.0 * i) / rays;
            double rStart = coreR + 1.5;
            double rEnd = size * (i % 2 == 0 ? 0.46 : 0.38);
            int x1 = cx + (int) Math.round(fastCos(ang) * rStart);
            int y1 = cy + (int) Math.round(fastSin(ang) * rStart);
            int x2 = cx + (int) Math.round(fastCos(ang) * rEnd);
            int y2 = cy + (int) Math.round(fastSin(ang) * rEnd);
            ctx.fill(Math.min(x1, x2), Math.min(y1, y2), Math.max(x1, x2) + 1, Math.max(y1, y2) + 1,
                    i % 2 == 0 ? accent : blendColor(accent, 0xFFFFFFFF, 0.5f));
        }
    }

    private static void drawShaderGlow3D(DrawContext ctx, Projector proj, double wx, double wy, double wz, float sizeScale, int mainCol, int alpha, boolean whiteCore) {
        int[] p = proj.project(wx, wy, wz);
        if (p == null) return;
        int r = Math.max(1, (int) (p[2] * sizeScale));
        int sx = p[0], sy = p[1];

        ctx.fill(sx - r - 2, sy - r - 2, sx + r + 2, sy + r + 2, withAlpha(alpha / 6, mainCol));
        ctx.fill(sx - r - 1, sy - r - 1, sx + r + 1, sy + r + 1, withAlpha(alpha / 3, mainCol));
        ctx.fill(sx - r, sy - r, sx + r, sy + r, withAlpha(alpha, mainCol));
        if (whiteCore && r >= 1) {
            int cr = Math.max(1, r / 2);
            ctx.fill(sx - cr, sy - cr, sx + cr, sy + cr, withAlpha(alpha, 0xFFFFFFFF));
        }
    }

    private static void drawShaderLine3D(DrawContext ctx, Projector proj, double x1, double y1, double z1, double x2, double y2, double z2, int steps, int color, int alpha, boolean whiteCore) {
        for (int i = 0; steps >= i; i++) {
            double t = i / (double) Math.max(1, steps);
            int[] p = proj.project(MathHelper.lerp(t, x1, x2), MathHelper.lerp(t, y1, y2), MathHelper.lerp(t, z1, z2));
            if (p != null) {
                int sx = p[0], sy = p[1];
                ctx.fill(sx - 2, sy - 2, sx + 3, sy + 3, withAlpha(alpha / 5, color));
                ctx.fill(sx - 1, sy - 1, sx + 2, sy + 2, withAlpha(alpha, color));
                if (whiteCore) {
                    ctx.fill(sx, sy, sx + 1, sy + 1, withAlpha(alpha, 0xFFFFFFFF));
                }
            }
        }
    }

    private static void drawVoxel3D(DrawContext ctx, Projector proj, double wx, double wy, double wz, float sizeScale, int mainCol, int texStyle, int alpha) {
        int[] p = proj.project(wx, wy, wz);
        if (p == null) return;
        int r = Math.max(1, (int) (p[2] * sizeScale));
        int sx = p[0], sy = p[1];
        ctx.fill(sx - r - 1, sy - r - 1, sx + r + 1, sy + r + 1, withAlpha(alpha / 4, mainCol));
        ctx.fill(sx - r, sy - r, sx + r, sy + r, withAlpha(alpha, mainCol));
    }

    private static void drawLine3D(DrawContext ctx, Projector proj, double x1, double y1, double z1, double x2, double y2, double z2, int steps, int color, int thickness) {
        for (int i = 0; steps >= i; i++) {
            double t = i / (double) Math.max(1, steps);
            int[] p = proj.project(MathHelper.lerp(t, x1, x2), MathHelper.lerp(t, y1, y2), MathHelper.lerp(t, z1, z2));
            if (p != null) {
                ctx.fill(p[0] - thickness, p[1] - thickness, p[0] + thickness + 1, p[1] + thickness + 1, color);
            }
        }
    }

    public static int blendColor(int c1, int c2, float ratio) {
        int r1 = (c1 >> 16) & 0xFF, g1 = (c1 >> 8) & 0xFF, b1 = (c1 & 0xFF);
        int r2 = (c2 >> 16) & 0xFF, g2 = (c2 >> 8) & 0xFF, b2 = (c2 & 0xFF);
        int r = (int) (r1 + (r2 - r1) * ratio);
        int g = (int) (g1 + (g2 - g1) * ratio);
        int b = (int) (b1 + (b2 - b1) * ratio);
        return (r << 16) | (g << 8) | b;
    }

    public static void renderCustomSky3D(DrawContext ctx, MinecraftClient client, SunVisualsClient.ModConfig cfg, int accent) {
        if (!cfg.atmosphereEnabled || 0 >= cfg.customSkyMode || client.world == null) return;
        Projector proj = new Projector(client);
        long now = System.currentTimeMillis();

        int sw = client.getWindow().getScaledWidth();
        int sh = client.getWindow().getScaledHeight();

        int zenithCol = switch (cfg.customSkyMode) {
            case 1 -> 0xFF0A051E;
            case 2 -> 0xFF4C1D95;
            case 3 -> 0xFF0284C7;
            case 4 -> 0xFF02040A;
            case 5 -> 0xFF1E3A8A;
            default -> 0xFF7F1D1D;
        };
        int horizonCol = switch (cfg.customSkyMode) {
            case 1 -> accent;
            case 2 -> 0xFFF97316;
            case 3 -> 0xFFBAE6FD;
            case 4 -> 0xFF312E81;
            case 5 -> 0xFF38BDF8;
            default -> 0xFFEF4444;
        };

        float pitch = client.player.getPitch();
        float horizonLineY = sh * (0.48f - (pitch / 90.0f) * 0.52f);
        int skyBottom = MathHelper.clamp((int) horizonLineY, 0, sh);
        if (skyBottom > 6) {
            int bands = 14;
            int stepH = Math.max(1, skyBottom / bands);
            for (int b = 0; bands > b; b++) {
                float t = b / (float) bands;
                int col = blendColor(zenithCol, horizonCol, t);
                int alpha = (int) (135 * (1.0f - t * 0.45f));
                int y1 = b * stepH;
                int y2 = (b == bands - 1) ? skyBottom : (y1 + stepH);
                ctx.fill(0, y1, sw, y2, withAlpha(alpha, col));
            }
        }

        int[] sunPos = proj.projectSky(0.45, 0.72, 0.52);
        if (sunPos != null && skyBottom > sunPos[1]) {
            int sx = sunPos[0], sy = sunPos[1];
            SunVisualsClient.drawSmoothRect(ctx, sx - 32, sy - 32, 64, 64, 32, withAlpha(45, horizonCol));
            SunVisualsClient.drawSmoothRect(ctx, sx - 18, sy - 18, 36, 36, 18, withAlpha(110, horizonCol));
            SunVisualsClient.drawSmoothRect(ctx, sx - 10, sy - 10, 20, 20, 10, withAlpha(220, 0xFFFFFFFF));
        }

        int starCount = cfg.optimizeVisuals ? 28 : 56;
        for (int i = 0; starCount > i; i++) {
            double yaw = (i * 2.39996) + now * 0.00003;
            double elev = 0.22 + ((i * 19) % 72) / 100.0;
            int[] sp = proj.projectSky(fastCos(yaw) * (1.0 - elev * 0.5), elev, fastSin(yaw) * (1.0 - elev * 0.5));
            if (sp != null && sp[1] >= 0 && skyBottom > sp[1] && sp[0] >= 0 && sw >= sp[0]) {
                int twinkle = 130 + (int) (Math.abs(fastSin(now * 0.002 + i)) * 125);
                ctx.fill(sp[0], sp[1], sp[0] + 2, sp[1] + 2, withAlpha(twinkle, i % 3 == 0 ? horizonCol : 0xFFFFFFFF));
            }
        }
    }

    public static void renderAll3D(DrawContext ctx, MinecraftClient client, SunVisualsClient.ModConfig cfg, int accent) {
        if (client.player == null || client.world == null) return;
        Projector proj = new Projector(client);
        long now = System.currentTimeMillis();

        if (cfg.worldLyrics && !SunMediaTracker.currentTrackTitle.isEmpty()) {
            renderWorldLyrics3D(ctx, client, proj, now, accent);
        }

        if (!stormBolts.isEmpty()) {
for (int idx = stormBolts.size() - 1; idx >= 0; idx--) {
StormBolt3D sb = stormBolts.get(idx);
float age = (now - sb.birth) / 420.0f;
if (age >= 1.0f) { stormBolts.remove(idx); continue; }
int a = (int) ((1.0f - age) * 255);
double curX = sb.x, curZ = sb.z;
double topY = sb.y + 24.0;
for (int s = 0; 10 > s; s++) {
double y1 = MathHelper.lerp(s / 10.0, topY, sb.y);
double y2 = MathHelper.lerp((s + 1) / 10.0, topY, sb.y);
double nx = sb.x + fastSin(s * 2.9 + sb.seed) * 1.4;
double nz = sb.z + fastCos(s * 2.5 + sb.seed) * 1.4;
drawShaderLine3D(ctx, proj, curX, y1, curZ, nx, y2, nz, 3, 0xFF38BDF8, a, true);
curX = nx; curZ = nz;
}
}
}
if (!scorchMarks.isEmpty()) {
for (int idx = scorchMarks.size() - 1; idx >= 0; idx--) {
GroundScorchMark sm = scorchMarks.get(idx);
float age = (now - sm.time) / 10000.0f;
if (age >= 1.0f) { scorchMarks.remove(idx); continue; }
float fade = 0.06f > age ? (age / 0.06f) : (1.0f - (age - 0.06f) / 0.94f);
int alpha = (int) (fade * 220);
int cOuter = switch (sm.kind) {
case 1 -> 0xFFEA580C;
case 2 -> sm.color;
case 3 -> 0xFF991B1B;
default -> 0xFFF97316;
};
int cCore = switch (sm.kind) {
case 1 -> 0xFFFACC15;
case 2 -> 0xFFFFFFFF;
case 3 -> 0xFFDC2626;
default -> 0xFFFEF08A;
};
int rings = cfg.optimizeVisuals ? 2 : 3;
for (int rIdx = 1; rings >= rIdx; rIdx++) {
double curR = (sm.radius * rIdx) / rings;
int segs = 10 + rIdx * 4;
for (int s = 0; segs > s; s++) {
double ang = (Math.PI * 2 * s) / segs + rIdx * 0.4;
int col = (rIdx == 1) ? cCore : cOuter;
drawShaderGlow3D(ctx, proj, sm.x + fastCos(ang) * curR, sm.y + 0.02, sm.z + fastSin(ang) * curR,
1.15f, col, alpha, rIdx == 1);
}
}
}
}
if (cfg.jumpCircles) {
for (int idx = jumpRings.size() - 1; idx >= 0; idx--) {
JumpRing jr = jumpRings.get(idx);
float age = (now - jr.time) / 1100.0f;
if (age >= 1.0f) { jumpRings.remove(idx); continue; }
double radius = 0.25 + age * cfg.jumpCircleRadius;
int alpha = (int) ((1.0f - age) * 245);
int segs = cfg.optimizeVisuals ? 20 : 32;
switch (jr.style) {
case 1 -> {
for (int i = 0; segs > i; i++) {
double a1 = (Math.PI * 2 * i) / segs + age * 2.0;
double a2 = (Math.PI * 2 * (i + 1)) / segs + age * 2.0;
drawShaderLine3D(ctx, proj, jr.x + fastCos(a1) * radius, jr.y, jr.z + fastSin(a1) * radius,
jr.x + fastCos(a2) * radius, jr.y, jr.z + fastSin(a2) * radius, 1, jr.color, alpha, true);
}
}
case 2 -> {
int pts = 8;
for (int i = 0; pts > i; i++) {
double a1 = (Math.PI * 2 * i) / pts + age * 3.0;
double a2 = a1 + Math.PI / pts;
double a3 = (Math.PI * 2 * (i + 1)) / pts + age * 3.0;
double rIn = radius * 0.45;
drawShaderLine3D(ctx, proj, jr.x + fastCos(a1) * radius, jr.y, jr.z + fastSin(a1) * radius,
jr.x + fastCos(a2) * rIn, jr.y, jr.z + fastSin(a2) * rIn, 2, jr.color, alpha, true);
drawShaderLine3D(ctx, proj, jr.x + fastCos(a2) * rIn, jr.y, jr.z + fastSin(a2) * rIn,
jr.x + fastCos(a3) * radius, jr.y, jr.z + fastSin(a3) * radius, 2, jr.color, alpha, true);
}
}
case 3 -> {
for (int i = 0; segs > i; i++) {
if ((i / 3) % 2 == 0) continue;
double a1 = (Math.PI * 2 * i) / segs - age * 4.0;
double a2 = (Math.PI * 2 * (i + 1)) / segs - age * 4.0;
drawShaderLine3D(ctx, proj, jr.x + fastCos(a1) * radius, jr.y, jr.z + fastSin(a1) * radius,
jr.x + fastCos(a2) * radius, jr.y, jr.z + fastSin(a2) * radius, 1, jr.color, alpha, true);
}
}
case 4 -> {
for (int i = 0; segs > i; i++) {
double a = (Math.PI * 2 * i) / segs + age * 2.5;
double fy = jr.y + Math.abs(fastSin(i * 1.7 + now * 0.015)) * 0.22 * (1.0f - age);
int fCol = (i % 2 == 0) ? 0xFFF97316 : 0xFFFACC15;
drawShaderGlow3D(ctx, proj, jr.x + fastCos(a) * radius, fy, jr.z + fastSin(a) * radius,
1.1f * (1.0f - age * 0.4f), fCol, alpha, true);
}
}
default -> {
for (int i = 0; segs > i; i++) {
double a1 = (Math.PI * 2 * i) / segs;
double a2 = (Math.PI * 2 * (i + 1)) / segs;
drawShaderLine3D(ctx, proj, jr.x + fastCos(a1) * radius, jr.y, jr.z + fastSin(a1) * radius,
jr.x + fastCos(a2) * radius, jr.y, jr.z + fastSin(a2) * radius, 1, jr.color, alpha, true);
double rIn = radius * 0.72;
drawShaderLine3D(ctx, proj, jr.x + fastCos(a1) * rIn, jr.y, jr.z + fastSin(a1) * rIn,
jr.x + fastCos(a2) * rIn, jr.y, jr.z + fastSin(a2) * rIn, 1, jr.color, alpha / 2, false);
}
}
}
}
}
if (!snowFlakes3D.isEmpty()) {
for (int idx = snowFlakes3D.size() - 1; idx >= 0; idx--) {
SnowFlake3D sf = snowFlakes3D.get(idx);
float age = (now - sf.birth) / 5000.0f;
if (age >= 1.0f || client.player.getY() - 2.0 > sf.y) { snowFlakes3D.remove(idx); continue; }
sf.x += sf.vx + fastSin(now * 0.002 + sf.birth) * 0.014;
sf.y += sf.vy;
sf.z += sf.vz + fastCos(now * 0.002 + sf.birth) * 0.014;
int a = (int) ((1.0f - age) * 245);
drawShaderGlow3D(ctx, proj, sf.x, sf.y, sf.z, sf.size, 0xFFE0F2FE, a, true);
}
}
if (cfg.playerTrails && trailNodes.size() > 1) {
trailNodes.removeIf(n -> now - n.time > (long) (cfg.trailLength * 1000L));
int ribbonLayers = cfg.optimizeVisuals ? 2 : 4;
for (int i = 1; trailNodes.size() > i; i++) {
TrailNode n1 = trailNodes.get(i - 1);
TrailNode n2 = trailNodes.get(i);
float ratio = i / (float) trailNodes.size();
int baseAlpha = (int) (ratio * 235);
for (int layer = 0; ribbonLayers > layer; layer++) {
double hOff = layer * 0.16;
float layerFade = 1.0f - (layer / (float) ribbonLayers) * 0.55f;
int a = (int) (baseAlpha * layerFade);
drawShaderLine3D(ctx, proj, n1.x, n1.y + hOff, n1.z, n2.x, n2.y + hOff, n2.z, 1, n2.color, a, layer == ribbonLayers / 2);
}
}
}
if (cfg.chinaHat && !client.options.getPerspective().isFirstPerson()) {
renderChinaHat3D(ctx, proj, client.player, cfg.chinaHatStyle, now, accent, cfg.optimizeVisuals);
}
if (cfg.auraRings && !client.options.getPerspective().isFirstPerson()) {
renderOrbitRings3D(ctx, proj, client.player, now, accent, cfg.optimizeVisuals);
}
if (cfg.entityEsp) {
for (Entity e : client.world.getEntities()) {
if (e instanceof LivingEntity living && living != client.player && living.isAlive()) {
if (living.squaredDistanceTo(client.player) > 1600) continue;
renderBox3D(ctx, proj, living.getBoundingBox(), withAlpha(195, accent));
}
}
}
if (SunVisualsClient.currentTarget != null && SunVisualsClient.currentTarget.isAlive()) {
renderTargetEsp3D(ctx, proj, SunVisualsClient.currentTarget, cfg.targetEspStyle, now, accent, cfg.optimizeVisuals);
}
renderKillEffects3D(ctx, proj, now, cfg.optimizeVisuals, cfg.killEffectScale, cfg.shahedColorMode);
}
private static void renderWorldLyrics3D(DrawContext ctx, MinecraftClient client, Projector proj, long now, int accent) {
String[] words = SunMediaTracker.currentWords;
if (words == null || words.length == 0) return;
float yawRad = (float) Math.toRadians(client.player.getYaw());
double fwdX = -Math.sin(yawRad);
double fwdZ = Math.cos(yawRad);
double rightX = Math.cos(yawRad);
double rightZ = Math.sin(yawRad);
double baseX = client.player.getX() + fwdX * 4.2;
double baseY = client.player.getY() + 1.65;
double baseZ = client.player.getZ() + fwdZ * 4.2;
int maxVisible = Math.min(words.length, 6);
long cycle = 1600L;
for (int i = 0; maxVisible > i; i++) {
float life = ((now - (i * 420L)) % (cycle * (maxVisible + 2))) / (float) (cycle * 2.4f);
if (0.0f > life || life > 1.0f) continue;
float alphaF = 0.25f > life ? (life / 0.25f) : (life > 0.65f ? (1.0f - (life - 0.65f) / 0.35f) : 1.0f);
int alpha = (int) (MathHelper.clamp(alphaF, 0.0f, 1.0f) * 255);
if (15 > alpha) continue;
double sideOff = ((i % 3) - 1) * 1.45 + fastSin(now * 0.0012 + i) * 0.22;
double upOff = (i * 0.36) + life * 0.55;
int[] sp = proj.project(baseX + rightX * sideOff, baseY + upOff, baseZ + rightZ * sideOff);
if (sp == null) continue;
String word = words[i];
float scale = 1.65f;
int tw = (int) (SunFont.getWidth(client, word) * scale);
int tx = sp[0] - tw / 2;
int ty = sp[1];
SunVisualsClient.drawSmoothRect(ctx, tx - 12, ty - 6, tw + 24, 24, 10, withAlpha(alpha / 5, accent));
SunVisualsClient.drawSmoothRect(ctx, tx - 6, ty - 3, tw + 12, 18, 8, withAlpha(alpha / 3, accent));
SunFont.drawScaledText(ctx, client, word, tx, ty, scale, withAlpha(alpha, 0xFFFFFFFF), false);
}
}
private static void renderTargetEsp3D(DrawContext ctx, Projector proj, LivingEntity t, int style, long now, int accent, boolean opt) {
double tx = MathHelper.lerp(0.5, t.lastRenderX, t.getX());
double ty = MathHelper.lerp(0.5, t.lastRenderY, t.getY());
double tz = MathHelper.lerp(0.5, t.lastRenderZ, t.getZ());
float h = t.getHeight();
double rad = Math.max(0.65, t.getWidth() * 0.95);
double rot = now / 450.0;
switch (style) {
case 0 -> {
int links = opt ? 10 : 14;
for (int c = 0; 2 > c; c++) {
double tilt = (c == 0) ? 0.35 : -0.35;
for (int i = 0; links > i; i++) {
double tFrac = i / (double) links;
double ang = rot * (c == 0 ? 1.0 : -1.0) + tFrac * Math.PI * 2.0;
double lx = tx + fastCos(ang) * rad;
double ly = ty + h * 0.5 + fastSin(ang + c) * (h * 0.36) + fastCos(ang) * tilt;
double lz = tz + fastSin(ang) * rad;
drawRealChainLink3D(ctx, proj, lx, ly, lz, -fastSin(ang), fastCos(ang + c) * 0.45, fastCos(ang),
(i % 2 == 0) ? fastCos(ang) : 0.0, (i % 2 == 0) ? 0.0 : 1.0, (i % 2 == 0) ? fastSin(ang) : 0.0,
1.12f, accent, 240);
}
}
}
case 1 -> {
double cy = ty + h + 0.55 + fastSin(now / 240.0) * 0.08;
double r = 0.32;
double topY = cy + 0.38, botY = cy - 0.38;
double[] vx = new double[4], vz = new double[4];
for (int i = 0; 4 > i; i++) {
double a = rot * 1.4 + (Math.PI * 0.5 * i);
vx[i] = tx + fastCos(a) * r;
vz[i] = tz + fastSin(a) * r;
}
for (int i = 0; 4 > i; i++) {
int next = (i + 1) % 4;
drawShaderLine3D(ctx, proj, vx[i], cy, vz[i], vx[next], cy, vz[next], 2, accent, 245, true);
drawShaderLine3D(ctx, proj, vx[i], cy, vz[i], tx, topY, tz, 2, accent, 245, true);
drawShaderLine3D(ctx, proj, vx[i], cy, vz[i], tx, botY, tz, 2, accent, 245, true);
}
}
case 2 -> {
for (int i = 0; 4 > i; i++) {
double a = rot * 1.2 + (Math.PI * 0.5 * i);
double cx = tx + fastCos(a) * (rad + 0.15);
double cy = ty + h * 0.55 + fastSin(now / 260.0 + i * 1.5) * 0.25;
double cz = tz + fastSin(a) * (rad + 0.15);
drawShaderLine3D(ctx, proj, cx, cy - 0.22, cz, cx, cy + 0.22, cz, 3, accent, 250, true);
drawShaderGlow3D(ctx, proj, cx, cy, cz, 1.4f, accent, 245, true);
}
}
case 3 -> {
int stars = 5;
double[] sx = new double[stars], sy = new double[stars], sz = new double[stars];
for (int i = 0; stars > i; i++) {
double a = rot + (Math.PI * 2 * i) / stars;
sx[i] = tx + fastCos(a) * (rad + 0.1);
sy[i] = ty + 0.25 + ((i % 3) * 0.35 * h) + fastSin(now / 220.0 + i) * 0.12;
sz[i] = tz + fastSin(a) * (rad + 0.1);
drawShaderGlow3D(ctx, proj, sx[i], sy[i], sz[i], 1.45f, accent, 255, true);
}
for (int i = 0; stars > i; i++) {
int next = (i + 1) % stars;
drawShaderLine3D(ctx, proj, sx[i], sy[i], sz[i], sx[next], sy[next], sz[next], 3, accent, 175, false);
}
}
default -> {
int segs = opt ? 16 : 24;
for (int ring = 0; 2 > ring; ring++) {
double tilt = (ring == 0) ? 0.55 : -0.55;
for (int i = 0; segs > i; i++) {
double a1 = rot * (ring == 0 ? 1.3 : -1.3) + (Math.PI * 2 * i) / segs;
double a2 = rot * (ring == 0 ? 1.3 : -1.3) + (Math.PI * 2 * (i + 1)) / segs;
drawShaderLine3D(ctx, proj, tx + fastCos(a1) * rad, ty + h * 0.5 + fastSin(a1) * tilt, tz + fastSin(a1) * rad,
tx + fastCos(a2) * rad, ty + h * 0.5 + fastSin(a2) * tilt, tz + fastSin(a2) * rad, 1, accent, 240, true);
}
}
}
}
}
private static void renderOrbitRings3D(DrawContext ctx, Projector proj, PlayerEntity p, long now, int accent, boolean opt) {
double px = MathHelper.lerp(0.5, p.lastRenderX, p.getX());
double py = MathHelper.lerp(0.5, p.lastRenderY, p.getY()) + (p.isGliding() ? 0.35 : 0.95);
double pz = MathHelper.lerp(0.5, p.lastRenderZ, p.getZ());
int pts = opt ? 12 : 20;
double t = now / 650.0;
for (int i = 0; pts > i; i++) {
double ang = t + (Math.PI * 2 * i) / pts;
drawShaderGlow3D(ctx, proj, px + fastCos(ang) * 0.72, py + fastSin(ang * 2.0) * 0.35, pz + fastSin(ang) * 0.72,
0.75f, (i % 3 == 0) ? 0xFFFFFFFF : accent, 220, true);
}
}
private static void renderChinaHat3D(DrawContext ctx, Projector proj, PlayerEntity p, int style, long now, int accent, boolean opt) {
double px = MathHelper.lerp(0.5, p.lastRenderX, p.getX());
double py = MathHelper.lerp(0.5, p.lastRenderY, p.getY());
double pz = MathHelper.lerp(0.5, p.lastRenderZ, p.getZ());
boolean gliding = p.isGliding();
float yawRad = (float) Math.toRadians(gliding ? p.getYaw() : p.bodyYaw);
double hatX = gliding ? (px - Math.sin(yawRad) * 0.65) : px;
double hatY = gliding ? (py + 0.42) : (py + p.getHeight() + 0.08);
double hatZ = gliding ? (pz + Math.cos(yawRad) * 0.65) : pz;
int segs = opt ? 18 : 28;
double rotOff = (now % 4000L) / 4000.0 * Math.PI * 2;
for (int i = 0; segs > i; i++) {
double a1 = rotOff + (Math.PI * 2 * i) / segs;
double a2 = rotOff + (Math.PI * 2 * (i + 1)) / segs;
double r = (style == 3) ? 0.44 : 0.56;
double yBase = (style == 3) ? hatY + 0.14 : hatY;
double x1 = hatX + fastCos(a1) * r, z1 = hatZ + fastSin(a1) * r;
double x2 = hatX + fastCos(a2) * r, z2 = hatZ + fastSin(a2) * r;
drawShaderLine3D(ctx, proj, x1, yBase, z1, x2, yBase, z2, 1, accent, 240, true);
if (style != 3 && i % 3 == 0) {
drawShaderLine3D(ctx, proj, x1, yBase, z1, hatX, yBase + 0.26, hatZ, 2, accent, 155, false);
}
}
}
private static void renderBox3D(DrawContext ctx, Projector proj, Box b, int col) {
drawLine3D(ctx, proj, b.minX, b.minY, b.minZ, b.maxX, b.minY, b.minZ, 1, col, 0);
drawLine3D(ctx, proj, b.maxX, b.minY, b.minZ, b.maxX, b.minY, b.maxZ, 1, col, 0);
drawLine3D(ctx, proj, b.maxX, b.minY, b.maxZ, b.minX, b.minY, b.maxZ, 1, col, 0);
drawLine3D(ctx, proj, b.minX, b.minY, b.maxZ, b.minX, b.minY, b.minZ, 1, col, 0);
drawLine3D(ctx, proj, b.minX, b.maxY, b.minZ, b.maxX, b.maxY, b.minZ, 1, col, 0);
drawLine3D(ctx, proj, b.maxX, b.maxY, b.minZ, b.maxX, b.maxY, b.maxZ, 1, col, 0);
drawLine3D(ctx, proj, b.maxX, b.maxY, b.maxZ, b.minX, b.maxY, b.maxZ, 1, col, 0);
drawLine3D(ctx, proj, b.minX, b.maxY, b.maxZ, b.minX, b.maxY, b.minZ, 1, col, 0);
drawLine3D(ctx, proj, b.minX, b.minY, b.minZ, b.minX, b.maxY, b.minZ, 1, col, 0);
drawLine3D(ctx, proj, b.maxX, b.minY, b.minZ, b.maxX, b.maxY, b.minZ, 1, col, 0);
drawLine3D(ctx, proj, b.maxX, b.minY, b.maxZ, b.maxX, b.maxY, b.maxZ, 1, col, 0);
drawLine3D(ctx, proj, b.minX, b.minY, b.maxZ, b.minX, b.maxY, b.maxZ, 1, col, 0);
}
private static void drawRealChainLink3D(DrawContext ctx, Projector proj, double cx, double cy, double cz,
double dirX, double dirY, double dirZ, double perpX, double perpY, double perpZ,
float scale, int col, int alpha) {
double len = 0.08 * scale;
double wid = 0.045 * scale;
int segs = 8;
for (int i = 0; segs > i; i++) {
double a1 = (Math.PI * 2 * i) / segs;
double a2 = (Math.PI * 2 * (i + 1)) / segs;
drawShaderLine3D(ctx, proj,
cx + dirX * (fastCos(a1) * len) + perpX * (fastSin(a1) * wid),
cy + dirY * (fastCos(a1) * len) + perpY * (fastSin(a1) * wid),
cz + dirZ * (fastCos(a1) * len) + perpZ * (fastSin(a1) * wid),
cx + dirX * (fastCos(a2) * len) + perpX * (fastSin(a2) * wid),
cy + dirY * (fastCos(a2) * len) + perpY * (fastSin(a2) * wid),
cz + dirZ * (fastCos(a2) * len) + perpZ * (fastSin(a2) * wid),
1, col, alpha, true);
}
}
private static void renderKillEffects3D(DrawContext ctx, Projector proj, long now, boolean opt, float kScale, int shahedColorMode) {
for (int idx = killAnims.size() - 1; idx >= 0; idx--) {
KillAnim ka = killAnims.get(idx);
float age = (now - ka.time) / 4200.0f;
if (age >= 1.0f) { killAnims.remove(idx); continue; }
double x = ka.x, y = ka.y, z = ka.z;
float h = Math.max(1.5f, ka.height) * kScale;
int col = ka.color;
int alpha = (int) ((1.0f - age) * 255);
switch (ka.type) {
case 1 -> {
double targetY = y + h * 0.62;
double flight = Math.min(1.0, age / 0.25);
double startX = ka.farX, startY = ka.farY, startZ = ka.farZ;
double dx = x - startX, dy = targetY - startY, dz = z - startZ;
double len = Math.max(0.01, Math.sqrt(dx * dx + dy * dy + dz * dz));
double nx = dx / len, ny = dy / len, nz = dz / len;
double tipX = MathHelper.lerp(flight, startX, x) + (flight >= 1.0 ? nx * 1.35 * kScale : 0);
double tipY = MathHelper.lerp(flight, startY, targetY) + fastSin(flight * Math.PI) * 1.4 + (flight >= 1.0 ? ny * 1.35 * kScale : 0);
double tipZ = MathHelper.lerp(flight, startZ, z) + (flight >= 1.0 ? nz * 1.35 * kScale : 0);
if (flight >= 1.0 && !ka.scorchSpawned) {
ka.scorchSpawned = true;
scorchMarks.add(new GroundScorchMark(x + nx * 0.5, y, z + nz * 0.5, 1.95 * kScale, now, 0xFFDC2626, 3));
}
double shaftLen = 4.2 * kScale;
int segs = opt ? 28 : 44;
for (int s = 0; segs >= s; s++) {
double t = s / (double) segs;
double sx = tipX - nx * (t * shaftLen);
double sy = tipY - ny * (t * shaftLen);
double sz = tipZ - nz * (t * shaftLen);
if (0.26 > t) {
float bladeR = (float) (0.85 + (t / 0.26) * 2.15) * kScale;
drawShaderGlow3D(ctx, proj, sx, sy, sz, bladeR, 0xFF38BDF8, alpha, true);
} else {
drawShaderGlow3D(ctx, proj, sx, sy, sz, 1.35f * kScale, (s % 2 == 0) ? col : 0xFF78350F, alpha, s % 4 == 0);
}
}
if (flight >= 1.0) {
float bAge = (age - 0.25f) / 0.75f;
int drops = opt ? 55 : 95;
for (int i = 0; drops > i; i++) {
double spreadA = i * 2.39996;
double spreadR = bAge * (0.45 + (i % 9) * 0.38) * kScale;
double bx = x + nx * (bAge * 3.4 * kScale) + fastCos(spreadA) * spreadR;
double by = targetY + fastSin(spreadA) * spreadR - bAge * bAge * 1.85 * kScale;
double bz = z + nz * (bAge * 3.4 * kScale) + fastSin(spreadA) * spreadR;
drawShaderGlow3D(ctx, proj, bx, Math.max(y + 0.03, by), bz, 1.55f * kScale, (i % 2 == 0) ? 0xFFDC2626 : 0xFFEF4444, alpha, false);
}
}
}
case 2 -> {
double bhY = y + h * 0.85;
float bhScale = (0.82f > age ? Math.min(1.0f, age * 2.8f) : (1.0f - (age - 0.82f) * 5.5f)) * kScale;
drawVoxel3D(ctx, proj, x, bhY, z, 5.4f * bhScale, 0xFF020204, 0, 255);
drawShaderGlow3D(ctx, proj, x, bhY, z, 6.8f * bhScale, col, 210, false);
int pts = opt ? 40 : 75;
for (int i = 0; pts > i; i++) {
double pull = 1.0 - ((age * 1.55 + (i % 11) * 0.085) % 1.0);
double rad = pull * 3.6 * bhScale;
double ang = i * 1.7 + now * 0.011 + (1.0 - pull) * 7.5;
drawShaderGlow3D(ctx, proj, x + fastCos(ang) * rad, bhY + (pull - 0.5) * 1.45 * fastSin(i), z + fastSin(ang) * rad,
1.25f * kScale, (i % 2 == 0) ? col : 0xFFA855F7, alpha, i % 3 == 0);
}
}
case 3 -> {
double topY = y + 18.0 * kScale;
int bolts = 0.35f > age ? 4 : 2;
for (int b = 0; bolts > b; b++) {
double curX = x + fastCos(b * 1.25) * 0.35, curZ = z + fastSin(b * 1.25) * 0.35;
for (int s = 0; 10 > s; s++) {
double y1 = MathHelper.lerp(s / 10.0, topY, y + 0.1);
double y2 = MathHelper.lerp((s + 1) / 10.0, topY, y + 0.1);
double nx = x + fastSin(s * 2.7 + ka.time + b * 1.5) * 1.15 * kScale;
double nz = z + fastCos(s * 2.3 + ka.time + b * 1.5) * 1.15 * kScale;
drawShaderLine3D(ctx, proj, curX, y1, curZ, nx, y2, nz, 3, (b % 2 == 0) ? 0xFF38BDF8 : 0xFFFEF08A, alpha, true);
curX = nx; curZ = nz;
}
}
}
case 4 -> {
double sphereR = age * 4.4 * kScale;
int pts = opt ? 45 : 80;
for (int i = 0; pts > i; i++) {
double phi = Math.acos(1 - 2 * ((i + 0.5) / pts));
double theta = Math.PI * (1 + Math.sqrt(5)) * i + age * 4.0;
drawShaderGlow3D(ctx, proj, x + fastSin(phi) * fastCos(theta) * sphereR,
Math.max(y + 0.05, y + h * 0.5 + fastCos(phi) * sphereR),
z + fastSin(phi) * fastSin(theta) * sphereR,
1.55f * kScale, (i % 2 == 0) ? col : 0xFFFACC15, alpha, true);
}
}
case 5 -> {
double beamH = 14.0 * kScale;
double rad = 0.85 * kScale * (1.0f - age * 0.4f);
for (int p = 0; 8 > p; p++) {
double ang = (Math.PI * 2 * p) / 8.0 + age * 4.0;
drawShaderLine3D(ctx, proj, x + fastCos(ang) * rad, y, z + fastSin(ang) * rad,
x + fastCos(ang) * rad, y + beamH, z + fastSin(ang) * rad, 12, 0xFFFEF08A, alpha, true);
}
}
case 6 -> {
double fall = Math.min(1.0f, age / 0.28f);
double cageBaseY = y + (1.0 - fall) * 7.5 * kScale;
double cageH = h * 1.22;
double r = 0.72 * kScale;
for (int b = 0; 12 > b; b++) {
double ang = (Math.PI * 2 * b) / 12;
drawShaderLine3D(ctx, proj, x + fastCos(ang) * r, cageBaseY, z + fastSin(ang) * r,
x + fastCos(ang) * r, cageBaseY + cageH, z + fastSin(ang) * r, 7, 0xFF38BDF8, alpha, true);
}
}
case 7 -> {
double beamH = 22.0 * kScale;
if (!ka.scorchSpawned && age >= 0.15f) {
ka.scorchSpawned = true;
scorchMarks.add(new GroundScorchMark(x, y, z, 1.75 * kScale, now, col, 2));
}
float width = Math.max(0.2f, 1.0f - age) * 2.8f * kScale;
int beamSteps = opt ? 65 : 110;
for (int s = 0; beamSteps >= s; s++) {
drawShaderGlow3D(ctx, proj, x, y + (s / (double) beamSteps) * beamH, z, 2.4f * width, col, alpha, true);
}
}
case 8 -> {
int pts = opt ? 48 : 85;
for (int i = 0; pts > i; i++) {
double t = i / (double) pts;
double ang = t * Math.PI * 12 + age * 15.0;
double rad = (0.28 + t * 2.35) * kScale;
drawShaderGlow3D(ctx, proj, x + fastCos(ang) * rad, y + t * 4.2 * kScale, z + fastSin(ang) * rad,
1.45f * kScale, (i % 2 == 0) ? 0xFF991B1B : 0xFFDC2626, alpha, false);
}
}
case 9 -> {
double fall = Math.min(1.0, age / 0.30);
double startX = x + 7.5 * kScale, startY = y + 15.0 * kScale, startZ = z + 5.5 * kScale;
if (1.0 > fall) {
double mx = MathHelper.lerp(fall, startX, x), my = MathHelper.lerp(fall, startY, y + 0.4), mz = MathHelper.lerp(fall, startZ, z);
drawShaderGlow3D(ctx, proj, mx, my, mz, 4.8f * kScale, 0xFFEA580C, 255, true);
} else if (!ka.scorchSpawned) {
ka.scorchSpawned = true;
scorchMarks.add(new GroundScorchMark(x, y, z, 2.35 * kScale, now, 0xFFEA580C, 1));
}
}
case 10 -> {
double portalR = Math.min(1.0f, age * 4.5f) * 1.45 * kScale;
for (int s = 0; 24 > s; s++) {
double a1 = (Math.PI * 2 * s) / 24 + now * 0.004, a2 = (Math.PI * 2 * (s + 1)) / 24 + now * 0.004;
drawShaderLine3D(ctx, proj, x + fastCos(a1) * portalR, y + 0.04, z + fastSin(a1) * portalR,
x + fastCos(a2) * portalR, y + 0.04, z + fastSin(a2) * portalR, 1, 0xFF9333EA, alpha, true);
}
}
case 11 -> {
float grow = Math.min(1.0f, age / 0.55f);
double treeH = grow * 2.95 * kScale;
for (int s = 0; 16 >= s; s++) {
double t = s / 16.0;
drawVoxel3D(ctx, proj, x + fastSin(t * 2.2) * 0.18 * kScale, y + t * treeH, z + fastCos(t * 1.8) * 0.12 * kScale,
(float) (1.85 - t * 0.75) * kScale, 0xFF4A2511, 1, alpha);
}
if (grow > 0.45f) {
float bloom = Math.min(1.0f, (grow - 0.45f) / 0.55f);
int leaves = opt ? 35 : 60;
for (int i = 0; leaves > i; i++) {
double phi = Math.acos(1 - 2 * ((i + 0.5) / leaves));
double theta = Math.PI * (1 + Math.sqrt(5)) * i;
drawShaderGlow3D(ctx, proj, x + fastSin(phi) * fastCos(theta) * 1.45 * bloom * kScale,
y + treeH + fastCos(phi) * 0.72 * bloom * kScale + 0.25 * kScale,
z + fastSin(phi) * fastSin(theta) * 1.45 * bloom * kScale,
1.5f * bloom * kScale, (i % 2 == 0) ? 0xFFF472B6 : 0xFFFCE7F3, alpha, false);
}
}
}
case 12 -> {
double rH = 2.4 * kScale * fastSin(Math.min(1.0f, age * 1.2f) * Math.PI * 0.5);
double rW = 0.75 * kScale * fastSin(age * Math.PI);
for (int i = 0; 24 > i; i++) {
double t1 = (i / 24.0) * Math.PI * 2, t2 = ((i + 1) / 24.0) * Math.PI * 2;
drawShaderLine3D(ctx, proj, x + fastCos(t1) * rW, y + h * 0.55 + fastSin(t1) * (rH * 0.5), z,
x + fastCos(t2) * rW, y + h * 0.55 + fastSin(t2) * (rH * 0.5), z, 2, 0xFFA855F7, alpha, true);
}
}
case 13 -> {
double drop = Math.min(1.0, age / 0.30);
double cubeSize = 1.25 * kScale * (age > 0.35f ? Math.max(0.42f, 1.0f - (age - 0.35f) * 0.95f) : 1.0f);
double cy = y + (1.0 - drop) * 6.5 * kScale + cubeSize * 0.55;
double half = cubeSize * 0.5;
double spin = age * 1.6;
float cos = fastCos(spin), sin = fastSin(spin);
double[][] corners = new double[8][3];
int idxC = 0;
for (int sx : new int[]{-1, 1}) {
for (int sy : new int[]{-1, 1}) {
for (int sz : new int[]{-1, 1}) {
double rx = sx * half, rz = sz * half;
corners[idxC][0] = x + (rx * cos - rz * sin);
corners[idxC][1] = cy + sy * half;
corners[idxC][2] = z + (rx * sin + rz * cos);
idxC++;
}
}
}
int[][] edges = {{0,1},{2,3},{4,5},{6,7},{0,2},{1,3},{4,6},{5,7},{0,4},{1,5},{2,6},{3,7}};
for (int[] e : edges) {
drawShaderLine3D(ctx, proj, corners[e[0]][0], corners[e[0]][1], corners[e[0]][2],
corners[e[1]][0], corners[e[1]][1], corners[e[1]][2], 4, 0xFFEF4444, alpha, true);
}
}
case 14 -> {
int pts = opt ? 45 : 75;
for (int i = 0; pts > i; i++) {
double ang = i * 2.39996;
double r = (0.2 + (i % 7) * 0.08 + age * 1.4) * kScale;
drawShaderGlow3D(ctx, proj, x + fastCos(ang) * r, y + ((i / (double) pts) * h) + age * 2.2 * kScale,
z + fastSin(ang) * r, 1.15f * kScale, (i % 2 == 0) ? 0xFF06B6D4 : 0xFF22D3EE, alpha, true);
}
}
case 15 -> {
float yawRad = (float) Math.toRadians(ka.yaw);
double runDirX = -Math.sin(yawRad);
double runDirZ = Math.cos(yawRad);
double runDist = Math.min(1.0f, age / 0.40f) * 3.5 * kScale;
double targetX = x + runDirX * runDist;
double targetY = y + 0.9 * kScale;
double targetZ = z + runDirZ * runDist;
if (0.40f > age) {
double p = age / 0.40f;
double dStartX = targetX - runDirX * 16.0 * kScale + 4.5 * kScale;
double dStartY = y + 15.0 * kScale;
double dStartZ = targetZ - runDirZ * 16.0 * kScale - 4.5 * kScale;
double dx = MathHelper.lerp(p, dStartX, targetX);
double dy = MathHelper.lerp(p, dStartY, targetY);
double dz = MathHelper.lerp(p, dStartZ, targetZ);
double dirX = targetX - dStartX, dirY = targetY - dStartY, dirZ = targetZ - dStartZ;
double dLen = Math.max(0.01, Math.sqrt(dirX * dirX + dirY * dirY + dirZ * dirZ));
dirX /= dLen; dirY /= dLen; dirZ /= dLen;
double wingX = -dirZ, wingZ = dirX;
int bodyCol = (shahedColorMode == 1) ? 0xFFF8FAFC : 0xFF0B0C10;
int trimCol = (shahedColorMode == 1) ? 0xFF94A3B8 : 0xFF27272A;
float sScale = kScale * 1.48f;
int rows = opt ? 14 : 20;
for (int r = 0; rows >= r; r++) {
double t = r / (double) rows;
double cx = dx + dirX * (1.15 - t * 2.10
) * sScale;
double cy = dy + dirY * (1.15 - t * 2.10) * sScale;
double cz = dz + dirZ * (1.15 - t * 2.10) * sScale;
double halfSpan = t * 1.35 * sScale;
int wingPts = Math.max(1, (int) (t * (opt ? 11 : 17)));
for (int wp = -wingPts; wingPts >= wp; wp++) {
double sFrac = (wingPts == 0) ? 0.0 : (wp / (double) wingPts);
int pCol = (Math.abs(wp) == wingPts || r == rows) ? trimCol : bodyCol;
drawVoxel3D(ctx, proj, cx + wingX * (sFrac * halfSpan), cy, cz + wingZ * (sFrac * halfSpan), 1.65f * sScale, pCol, 1, 255);
}
}
drawShaderGlow3D(ctx, proj, dx - dirX * 0.98 * sScale, dy - dirY * 0.98 * sScale, dz - dirZ * 0.98 * sScale, 2.2f * sScale, 0xFFEF4444, 255, true);
} else {
if (!ka.scorchSpawned) {
ka.scorchSpawned = true;
scorchMarks.add(new GroundScorchMark(targetX, y, targetZ, 3.4 * kScale, now, 0xFFF97316, 4));
}
float boom = (age - 0.40f) / 0.60f;
int boomAlpha = (int) ((1.0f - boom) * 255);
int sparks = opt ? 75 : 135;
for (int i = 0; sparks > i; i++) {
double phi = Math.acos(1 - 2 * ((i + 0.5) / sparks));
double theta = Math.PI * (1 + Math.sqrt(5)) * i + boom * 3.0;
double r = boom * 5.6 * kScale;
double sx = targetX + fastSin(phi) * fastCos(theta) * r;
double sy = Math.max(y + 0.05, targetY + Math.abs(fastCos(phi)) * r * 1.15);
double sz = targetZ + fastSin(phi) * fastSin(theta) * r;
int fCol = (i % 4 == 0) ? 0xFF1F2937 : ((i % 3 == 0) ? 0xFFEF4444 : ((i % 2 == 0) ? 0xFFF97316 : 0xFFFACC15));
drawShaderGlow3D(ctx, proj, sx, sy, sz, 2.65f * (1.0f - boom * 0.35f) * kScale, fCol, boomAlpha, i % 4 == 0);
}
double shockR = boom * 6.4 * kScale;
for (int s = 0; 32 > s; s++) {
double a1 = (Math.PI * 2 * s) / 32, a2 = (Math.PI * 2 * (s + 1)) / 32;
drawShaderLine3D(ctx, proj, targetX + fastCos(a1) * shockR, y + 0.12, targetZ + fastSin(a1) * shockR,
targetX + fastCos(a2) * shockR, y + 0.12, targetZ + fastSin(a2) * shockR, 1, 0xFFFACC15, boomAlpha, true);
}
}
}
}
}
}
private static int getWingPresetPrimary(int type, int fallback) {
return switch (type) {
case 1 -> 0xFFF59E0B; case 2 -> 0xFFF472B6; case 3 -> 0xFF991B1B;
case 4 -> 0xFFFEF08A; case 5 -> 0xFF06B6D4; case 6 -> 0xFFA855F7;
case 7 -> 0xFF38BDF8; case 8 -> 0xFFC084FC; case 9 -> 0xFF22D3EE;
case 10 -> 0xFF334155; case 11 -> 0xFF10B981; case 12 -> 0xFFEF4444;
case 13 -> 0xFF818CF8; default -> fallback;
};
}
private static int getWingPresetSecondary(int type, int fallback) {
return switch (type) {
case 1 -> 0xFF312E81; case 2 -> 0xFF881337; case 3 -> 0xFF1E1B4B;
case 4 -> 0xFFFFFFFF; default -> blendColor(getWingPresetPrimary(type, fallback), 0xFFFFFFFF, 0.4f);
};
}
private static int getHatPresetColor(int type, int fallback) {
return switch (type) {
case 1 -> 0xFF65A30D; case 2 -> 0xFFFACC15; case 3 -> 0xFFFEF9C3;
case 4 -> 0xFFDC2626; case 5 -> 0xFF06B6D4; case 6 -> 0xFFF472B6;
case 7 -> 0xFF7E22CE; default -> fallback;
};
}
private static int getCapePresetColor(int type, int fallback) {
return switch (type) {
case 1 -> 0xFFF59E0B; case 2 -> 0xFFEC4899; case 3 -> 0xFF6366F1;
case 4 -> 0xFF06B6D4; case 5 -> 0xFFEF4444; default -> fallback;
};
}
private static int getPetPresetColor(int type, int fallback) {
return switch (type) {
case 1 -> 0xFFEA580C; case 2 -> 0xFF9333EA; case 3 -> 0xFFE2E8F0;
case 4 -> 0xFF0EA5E9; case 5 -> 0xFFF97316; case 6 -> 0xFF22D3EE;
case 7 -> 0xFFBAE6FD; default -> fallback;
};
}
}
