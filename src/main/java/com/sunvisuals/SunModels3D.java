package com.sunvisuals;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayer;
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
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.awt.Color;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

public class SunModels3D {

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
            "Сфера Дрона", "Огненный Дух", "Кристальный Куб", "Снежный Дух"
    };

    public static final String[] TEXTURE_STYLES = {
            "Плазма Шейдер", "Кристалл HD", "Голограмма", "Неон Контур"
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
            "1. [Аним] Неон-Ночь",
            "2. [Аним] Закат",
            "3. [Аним] Голубое Небо",
            "4. Космос",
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

    public static class SnowGroundPatch {
        public final double x, y, z;
        public final long birth;
        public SnowGroundPatch(double x, double y, double z, long birth) {
            this.x = x; this.y = y; this.z = z; this.birth = birth;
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
    public static final List<SnowGroundPatch> snowPatches = new ArrayList<>();
    public static final List<StormBolt3D> stormBolts = new ArrayList<>();
    public static final List<TrailNode> trailNodes = new ArrayList<>();
    public static final List<KillAnim> killAnims = new ArrayList<>();

    private static boolean worldHookRegistered = false;

    public static void initWorldRenderer() {
        if (worldHookRegistered) return;
        worldHookRegistered = true;
        WorldRenderEvents.AFTER_ENTITIES.register(SunModels3D::renderRealVictimEntities3D);
        WorldRenderEvents.AFTER_ENTITIES.register(SunModels3D::renderWorldFog3D);
        WorldRenderEvents.BEFORE_ENTITIES.register(SunModels3D::renderWorldSkybox3D);
    }

    private static RenderLayer getSkyRenderLayer(Identifier tex) {
        try {
            Class<?> cls = Class.forName("net.minecraft.client.render.RenderLayers");
            for (Method m : cls.getMethods()) {
                if ((m.getName().equals("entityTranslucent") || m.getName().equals("getEntityTranslucent"))
                        && m.getParameterCount() == 1 && m.getParameterTypes()[0] == Identifier.class) {
                    return (RenderLayer) m.invoke(null, tex);
                }
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static RenderLayer getFogRenderLayer() {
try {
Class<?> cls = Class.forName("net.minecraft.client.render.RenderLayers");
for (Method m : cls.getMethods()) {
if ((m.getName().equals("debugQuads") || m.getName().equals("getDebugQuads"))
&& m.getParameterCount() == 0) {
return (RenderLayer) m.invoke(null);
}
}
} catch (Throwable ignored) {}
return null;
}
private static void renderWorldSkybox3D(WorldRenderContext context) {
SunVisualsClient.ModConfig cfg = SunVisualsClient.cfg;
if (!cfg.atmosphereEnabled || cfg.customSkyMode <= 0) return;
MinecraftClient client = MinecraftClient.getInstance();
if (client == null || client.world == null) return;
Identifier skyTex = SunSkyTexture.getSkyTexture(client, cfg.customSkyMode);
if (skyTex == null) return;
RenderLayer layer = getSkyRenderLayer(skyTex);
if (layer == null) return;
MatrixStack matrices = context.matrices();
VertexConsumerProvider consumers = context.consumers();
if (matrices == null || consumers == null) return;
long now = System.currentTimeMillis();
boolean animatedSky = (cfg.customSkyMode <= 3);
float scrollU = animatedSky ? ((now % 60000L) / 60000.0f) : 0.0f;
matrices.push();
float r = 95.0f;
Matrix4f mat = matrices.peek().getPositionMatrix();
VertexConsumer vc = consumers.getBuffer(layer);
int segs = 24;
float yBot = -12.0f;
float yTop = 85.0f;
for (int i = 0; i < segs; i++) {
double a1 = (Math.PI * 2 * i) / segs;
double a2 = (Math.PI * 2 * (i + 1)) / segs;
float x1 = (float) (Math.cos(a1) * r);
float z1 = (float) (Math.sin(a1) * r);
float x2 = (float) (Math.cos(a2) * r);
float z2 = (float) (Math.sin(a2) * r);
float u1 = ((i / (float) segs) + scrollU) % 1.0f;
float u2 = (((i + 1) / (float) segs) + scrollU) % 1.0f;
if (u2 < u1) u2 = 1.0f;
addSkyVertex(vc, mat, x1, yBot, z1, u1, 0.98f, 235);
addSkyVertex(vc, mat, x2, yBot, z2, u2, 0.98f, 235);
addSkyVertex(vc, mat, x2 * 0.35f, yTop, z2 * 0.35f, u2, 0.12f, 235);
addSkyVertex(vc, mat, x1 * 0.35f, yTop, z1 * 0.35f, u1, 0.12f, 235);
addSkyVertex(vc, mat, x1 * 0.35f, yTop, z1 * 0.35f, u1, 0.12f, 235);
addSkyVertex(vc, mat, x2 * 0.35f, yTop, z2 * 0.35f, u2, 0.12f, 235);
addSkyVertex(vc, mat, 0.0f, yTop + 12.0f, 0.0f, (u1 + u2) * 0.5f, 0.0f, 235);
addSkyVertex(vc, mat, 0.0f, yTop + 12.0f, 0.0f, (u1 + u2) * 0.5f, 0.0f, 235);
}
matrices.pop();
}
private static void addSkyVertex(VertexConsumer vc, Matrix4f mat, float x, float y, float z, float u, float v, int alpha) {
vc.vertex(mat, x, y, z)
.color(255, 255, 255, alpha)
.texture(u, v)
.overlay(0)
.light(0x00F000F0)
.normal(0.0f, 1.0f, 0.0f);
}
private static void renderWorldFog3D(WorldRenderContext context) {
SunVisualsClient.ModConfig cfg = SunVisualsClient.cfg;
if (!cfg.atmosphereEnabled || !cfg.fogEnabled) return;
MinecraftClient client = MinecraftClient.getInstance();
if (client == null || client.player == null || client.world == null) return;
RenderLayer fogLayer = getFogRenderLayer();
if (fogLayer == null) return;
MatrixStack matrices = context.matrices();
VertexConsumerProvider consumers = context.consumers();
if (matrices == null || consumers == null) return;
int accent = SunVisualsClient.getAccentColor();
int fogCol = (cfg.fogColorMode == 1) ? cfg.fogCustomColor : accent;
int r = (fogCol >> 16) & 0xFF;
int g = (fogCol >> 8) & 0xFF;
int b = fogCol & 0xFF;
Camera cam = client.gameRenderer.getCamera();
Vec3d camPos = cam.getCameraPos();
Quaternionf camRot = cam.getRotation();
long now = System.currentTimeMillis();
matrices.push();
VertexConsumer vc = consumers.getBuffer(fogLayer);
int clouds = cfg.optimizeVisuals ? 20 : 38;
float baseAlpha = MathHelper.clamp(cfg.fogAlpha, 0.05f, 1.0f);
for (int i = 0; i < clouds; i++) {
double layerRatio = (i % 4) / 3.0;
double dist = 5.5 + layerRatio * 23.0;
double speed = (i % 2 == 0 ? 1.0 : -1.0) * (0.00012 + (i % 3) * 0.00005);
double ang = (Math.PI * 2 * i) / clouds + now * speed;
double wx = client.player.getX() + Math.cos(ang) * dist;
double wy = client.player.getY() - 0.5 + (i % 5) * 1.4 + Math.sin(now * 0.0008 + i) * 0.6;
double wz = client.player.getZ() + Math.sin(ang) * dist;
float cloudRadius = (float) (4.8 + layerRatio * 7.8);
int centerAlpha = (int) (baseAlpha * (46 + layerRatio * 58));
matrices.push();
matrices.translate(wx - camPos.x, wy - camPos.y, wz - camPos.z);
matrices.multiply(camRot);
Matrix4f mat = matrices.peek().getPositionMatrix();
int segs = 12;
for (int s = 0; s < segs; s++) {
double a1 = (Math.PI * 2 * s) / segs;
double a2 = (Math.PI * 2 * (s + 1)) / segs;
float x1 = (float) (Math.cos(a1) * cloudRadius);
float y1 = (float) (Math.sin(a1) * cloudRadius * 0.55f);
float x2 = (float) (Math.cos(a2) * cloudRadius);
float y2 = (float) (Math.sin(a2) * cloudRadius * 0.55f);
vc.vertex(mat, 0.0f, 0.0f, 0.0f).color(r, g, b, centerAlpha);
vc.vertex(mat, x1, y1, 0.0f).color(r, g, b, 0);
vc.vertex(mat, x2, y2, 0.0f).color(r, g, b, 0);
vc.vertex(mat, 0.0f, 0.0f, 0.0f).color(r, g, b, centerAlpha);
}
matrices.pop();
}
int groundAlpha = (int) (baseAlpha * 72);
int gRings = 3;
for (int gr = 1; gr <= gRings; gr++) {
float rIn = (gr - 1) * 7.0f + 1.5f;
float rOut = gr * 7.0f + 3.5f;
int aIn = (gr == 1) ? (int) (groundAlpha * 0.4f) : groundAlpha;
int aOut = (gr == gRings) ? 0 : groundAlpha;
double gy = (client.player.getY() + 0.12) - camPos.y;
double gx = client.player.getX() - camPos.x;
double gz = client.player.getZ() - camPos.z;
Matrix4f gMat = matrices.peek().getPositionMatrix();
int gSegs = 20;
for (int s = 0; s < gSegs; s++) {
double a1 = (Math.PI * 2 * s) / gSegs;
double a2 = (Math.PI * 2 * (s + 1)) / gSegs;
float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
float c2 = (float) Math.cos(a2), s2 = (float) Math.sin(a2);
vc.vertex(gMat, (float) gx + c1 * rIn, (float) gy, (float) gz + s1 * rIn).color(r, g, b, aIn);
vc.vertex(gMat, (float) gx + c2 * rIn, (float) gy, (float) gz + s2 * rIn).color(r, g, b, aIn);
vc.vertex(gMat, (float) gx + c2 * rOut, (float) gy, (float) gz + s2 * rOut).color(r, g, b, aOut);
vc.vertex(gMat, (float) gx + c1 * rOut, (float) gy, (float) gz + s1 * rOut).color(r, g, b, aOut);
}
}
matrices.pop();
}
@SuppressWarnings({"unchecked", "rawtypes"})
private static void renderRealVictimEntities3D(WorldRenderContext context) {
if (killAnims.isEmpty()) return;
MinecraftClient client = MinecraftClient.getInstance();
if (client == null || client.player == null) return;
MatrixStack matrices = context.matrices();
var queue = context.commandQueue();
if (matrices == null || queue == null) return;
Vec3d camPos = client.gameRenderer.getCamera().getCameraPos();
var dispatcher = client.getEntityRenderDispatcher();
long now = System.currentTimeMillis();
float kScale = SunVisualsClient.cfg.killEffectScale;
for (int idx = 0; idx < killAnims.size(); idx++) {
KillAnim ka = killAnims.get(idx);
float age = (now - ka.time) / 3400.0f;
if (age < 0.0f || age >= 1.0f) continue;
LivingEntity targetEntity = (ka.entityRef != null) ? ka.entityRef : client.player;
if (targetEntity == null) continue;
double offX = 0, offY = 0, offZ = 0;
float scale = kScale;
float tiltBack = 0f;
float rollSide = 0f;
float spinYaw = ka.yaw;
boolean visible = true;
switch (ka.type) {
case 1 -> {
double flight = Math.min(1.0, age / 0.25);
double dx = ka.x - ka.farX, dz = ka.z - ka.farZ;
double len = Math.max(0.01, Math.sqrt(dx * dx + dz * dz));
double nx = dx / len, nz = dz / len;
float hitKick = flight >= 1.0 ? Math.min(48.0f, (age - 0.25f) * 180.0f) : 0.0f;
offX = nx * (hitKick / 48.0) * 0.65 * kScale;
offZ = nz * (hitKick / 48.0) * 0.65 * kScale;
tiltBack = hitKick;
}
case 2 -> {
float pullProg = Math.min(1.0f, age / 0.78f);
if (pullProg >= 0.96f) { visible = false; break; }
scale = Math.max(0.05f, (1.0f - pullProg * 0.94f)) * kScale;
double spinAng = pullProg * Math.PI * 5.0;
double orbitR = (1.0f - pullProg) * 0.45 * kScale;
offX = Math.cos(spinAng) * orbitR;
offY = pullProg * (Math.max(1.5f, ka.height) * 0.65 * kScale);
offZ = Math.sin(spinAng) * orbitR;
spinYaw = ka.yaw + pullProg * 720f;
tiltBack = pullProg * 45f;
}
case 3 -> {
if (age >= 0.55f) { visible = false; break; }
float burnFade = 1.0f - (age / 0.55f);
scale = kScale * (0.45f + burnFade * 0.55f);
tiltBack = (1.0f - burnFade) * 35f;
}
case 4 -> {
double dx = ka.x - ka.srcX, dz = ka.z - ka.srcZ;
double len = Math.max(0.01, Math.sqrt(dx * dx + dz * dz));
offX = (dx / len) * age * 2.6 * kScale;
offY = Math.sin(age * Math.PI) * 1.8 * kScale;
offZ = (dz / len) * age * 2.6 * kScale;
tiltBack = age * 85f;
}
case 5 -> {
offY = age * 3.5 * kScale;
spinYaw = ka.yaw + age * 360f;
scale = kScale * (1.0f - age * 0.45f);
}
case 6 -> {
scale = kScale;
}
case 7 -> {
if (age >= 0.55f) { visible = false; break; }
float bAge = Math.max(0f, (age - 0.15f) / 0.40f);
scale = kScale * (1.0f - bAge * 0.85f);
tiltBack = bAge * 25f;
}
case 8 -> {
offY = Math.sin(age * Math.PI) * 1.9 * kScale;
double spin = age * 14.0;
double radOff = age * 0.55 * kScale;
offX = Math.cos(spin) * radOff;
offZ = Math.sin(spin) * radOff;
spinYaw = ka.yaw + age * 1080f;
tiltBack = 30f;
scale = kScale * (1.0f - age * 0.35f);
}
case 9 -> {
if (age >= 0.32f) { visible = false; break; }
scale = kScale;
}
case 10 -> {
float dragProgress = age < 0.35f ? 0.0f : ((age - 0.35f) / 0.65f);
if (dragProgress >= 0.96f) { visible = false; break; }
offY = -dragProgress * (Math.max(1.5f, ka.height) + 0.35);
tiltBack = dragProgress * 28f;
}
case 11 -> {
float sinkProg = Math.min(1.0f, age / 0.30f);
if (sinkProg >= 0.98f) { visible = false; break; }
offY = -sinkProg * Math.max(1.5f, ka.height);
}
case 12 -> {
float pull = Math.min(1.0f, age / 0.75f);
if (pull >= 0.96f) { visible = false; break; }
scale = kScale * (1.0f - pull * 0.88f);
spinYaw = ka.yaw + pull * 540f;
}
case 13 -> {
float seal = age < 0.35f ? 0.0f : Math.min(1.0f, (age - 0.35f) / 0.45f);
if (seal >= 0.96f) { visible = false; break; }
scale = kScale * (1.0f - seal * 0.65f);
offY = seal * 0.55 * kScale;
spinYaw = ka.yaw + seal * 180f;
}
case 14 -> {
if (age >= 0.50f) { visible = false; break; }
scale = kScale * (1.0f - age * 1.4f);
}
case 15 -> {
float yawRad = (float) Math.toRadians(ka.yaw);
double runDirX = -Math.sin(yawRad);
double runDirZ = Math.cos(yawRad);
if (age < 0.42f) {
double runPhase = (age / 0.42f) * Math.PI * 10.0;
double runDist = (age / 0.42f) * 3.3 * kScale;
offX = runDirX * runDist;
offZ = runDirZ * runDist;
offY = Math.abs(Math.sin(runPhase)) * 0.14 * kScale;
tiltBack = -14f;
rollSide = (float) (Math.sin(runPhase) * 6.0);
spinYaw = ka.yaw;
} else {
float boom = (age - 0.42f) / 0.58f;
if (boom > 0.78f) { visible = false; break; }
double baseRun = 3.3 * kScale;
offX = runDirX * (baseRun + boom * 3.2 * kScale);
offZ = runDirZ * (baseRun + boom * 3.2 * kScale);
offY = Math.sin(Math.min(1.0, boom * 1.25) * Math.PI) * 2.1 * kScale;
tiltBack = boom * 145f;
rollSide = boom * 65f;
scale = kScale * (1.0f - Math.max(0f, (boom - 0.35f)) * 1.1f);
}
}
default -> {
scale = kScale * (1.0f - age * 0.45f);
tiltBack = age * 30f;
}
}
if (!visible || scale <= 0.03f) continue;
try {
EntityRenderer renderer = dispatcher.getRenderer(targetEntity);
EntityRenderState state = renderer.getAndUpdateRenderState(targetEntity, 1.0f);
state.x = ka.x + offX;
state.y = ka.y + offY;
state.z = ka.z + offZ;
if (state instanceof LivingEntityRenderState livingState) {
if (ka.type == 15) {
if (age < 0.42f) {
livingState.limbSwingAnimationProgress = (age / 0.42f) * 26.0f;
livingState.limbSwingAmplitude = 1.0f;
livingState.deathTime = 0.0f;
} else {
float boom = (age - 0.42f) / 0.58f;
livingState.limbSwingAmplitude = 0.0f;
livingState.deathTime = Math.min(20.0f, boom * 24.0f);
}
} else {
livingState.deathTime = Math.min(20.0f, age * 22.0f);
}
}
matrices.push();
matrices.translate(state.x - camPos.x, state.y - camPos.y, state.z - camPos.z);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-spinYaw));
if (tiltBack != 0f) {
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-tiltBack));
}
if (rollSide != 0f) {
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(rollSide));
}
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
        SunVisualsClient.drawSmoothRect(ctx, x, y, size, size, size / 2, withAlpha(50, accent));

        int coreR = Math.max(3, (int) (size * 0.24f));
        SunVisualsClient.drawSmoothRect(ctx, cx - coreR, cy - coreR, coreR * 2, coreR * 2, coreR, accent);
        int innerR = Math.max(2, coreR - 1);
        SunVisualsClient.drawSmoothRect(ctx, cx - innerR, cy - innerR, innerR * 2, innerR * 2, innerR, 0xFFFFFFFF);

        double rayStart = coreR + 1.5;
        double rayEnd = size * 0.44;
        for (int i = 0; i < 8; i++) {
            double ang = (Math.PI * 2 * i) / 8.0;
            int x1 = cx + (int) Math.round(Math.cos(ang) * rayStart);
            int y1 = cy + (int) Math.round(Math.sin(ang) * rayStart);
            int x2 = cx + (int) Math.round(Math.cos(ang) * rayEnd);
            int y2 = cy + (int) Math.round(Math.sin(ang) * rayEnd);
            ctx.fill(Math.min(x1, x2), Math.min(y1, y2), Math.max(x1, x2) + 1, Math.max(y1, y2) + 1, accent);
        }
    }

    private static boolean isOccludedByPlayer(Projector proj, double wx, double wy, double wz, double px, double py, double pz, float sc, boolean gliding) {
        Vector3f toVox = new Vector3f((float) (wx - proj.camPos.x), (float) (wy - proj.camPos.y), (float) (wz - proj.camPos.z));
        double bodyCenterY = py + (gliding ? 0.35 : 0.90);
        Vector3f toBody = new Vector3f((float) (px - proj.camPos.x), (float) (bodyCenterY - proj.camPos.y), (float) (pz - proj.camPos.z));

        float distVox = toVox.length();
        float distBody = toBody.length();

        if (distVox > distBody + 0.05f) {
            toVox.normalize();
            toBody.normalize();
            float dot = toVox.dot(toBody);
            float angularRadius = (float) Math.atan2(gliding ? 0.45 : 0.42, Math.max(0.5, distBody));
            if (dot > Math.cos(angularRadius)) {
                double maxH = gliding ? 0.78 : 1.58;
                if (wy >= py + 0.02 && wy <= py + maxH) {
                    return true;
                }
            }
        }
        return false;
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
        for (int i = 0; i <= steps; i++) {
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

        if (texStyle == 3) {
            int c = withAlpha(alpha, mainCol);
            ctx.fill(sx - r, sy - r, sx + r, sy - r + 1, c);
            ctx.fill(sx - r, sy + r - 1, sx + r, sy + r, c);
            ctx.fill(sx - r, sy - r, sx - r + 1, sy + r, c);
            ctx.fill(sx + r - 1, sy - r, sx + r, sy + r, c);
            ctx.fill(sx - r / 2, sy - r / 2, sx + r / 2, sy + r / 2, withAlpha(alpha / 3, mainCol));
            return;
        }

        if (texStyle == 0) {
            ctx.fill(sx - r - 2, sy - r - 2, sx + r + 2, sy + r + 2, withAlpha(alpha / 5, mainCol));
            ctx.fill(sx - r - 1, sy - r - 1, sx + r + 1, sy + r + 1, withAlpha(alpha / 3, blendColor(mainCol, 0xFFFFFFFF, 0.25f)));
            ctx.fill(sx - r, sy - r, sx + r, sy + r, withAlpha(alpha, mainCol));
            if (r >= 2) {
                int core = blendColor(mainCol, 0xFFFFFFFF, 0.55f);
                ctx.fill(sx - r + 1, sy - r + 1, sx + r - 1, sy - r + 2, withAlpha(alpha, core));
            }
            return;
        }

        if (texStyle == 2) {
            ctx.fill(sx - r - 1, sy - r - 1, sx + r + 1, sy + r + 1, withAlpha(alpha / 3, mainCol));
            ctx.fill(sx - r, sy - r, sx + r, sy + r, withAlpha((int) (alpha * 0.65f), mainCol));
            if (r >= 2) {
                ctx.fill(sx - r, sy, sx + r, sy + 1, withAlpha(alpha, 0xFFFFFFFF));
            }
            return;
        }

        ctx.fill(sx - r, sy - r, sx + r, sy + r, withAlpha(alpha, mainCol));
        if (r >= 2) {
            int hi = blendColor(mainCol, 0xFFFFFFFF, 0.45f);
            int sh = blendColor(mainCol, 0xFF000000, 0.40f);
            ctx.fill(sx - r, sy - r, sx + r, sy - r + 1, withAlpha(alpha, hi));
            ctx.fill(sx - r, sy - r, sx - r + 1, sy + r, withAlpha(alpha, hi));
            ctx.fill(sx - r, sy + r - 1, sx + r, sy + r, withAlpha(alpha, sh));
            ctx.fill(sx + r - 1, sy - r, sx + r, sy + r, withAlpha(alpha, sh));
        }
    }

    private static void drawLine3D(DrawContext ctx, Projector proj, double x1, double y1, double z1, double x2, double y2, double z2, int steps, int color, int thickness) {
        for (int i = 0; i <= steps; i++) {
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
        // Небо рендерится в 3D-мире через renderWorldSkybox3D строго позади всех блоков и рук!
    }

    public static void renderAll3D(DrawContext ctx, MinecraftClient client, SunVisualsClient.ModConfig cfg, int accent) {
        if (client.player == null || client.world == null) return;
        Projector proj = new Projector(client);
        long now = System.currentTimeMillis();

        if (!snowPatches.isEmpty()) {
            for (int idx = snowPatches.size() - 1; idx >= 0; idx--) {
                SnowGroundPatch sp = snowPatches.get(idx);
                float age = (now - sp.birth) / 9000.0f;
                if (age >= 1.0f) { snowPatches.remove(idx); continue; }
                int a = (int) ((1.0f - age) * 195);
                drawShaderGlow3D(ctx, proj, sp.x, sp.y + 0.02, sp.z, 2.6f, 0xFFE0F2FE, a, true);
            }
        }

        if (!stormBolts.isEmpty()) {
            for (int idx = stormBolts.size() - 1; idx >= 0; idx--) {
                StormBolt3D sb = stormBolts.get(idx);
float age = (now - sb.birth) / 420.0f;
if (age >= 1.0f) { stormBolts.remove(idx); continue; }
int a = (int) ((1.0f - age) * 255);
double curX = sb.x, curZ = sb.z;
double topY = sb.y + 24.0;
for (int s = 0; s < 10; s++) {
double y1 = MathHelper.lerp(s / 10.0, topY, sb.y);
double y2 = MathHelper.lerp((s + 1) / 10.0, topY, sb.y);
double nx = sb.x + Math.sin(s * 2.9 + sb.seed) * 1.4;
double nz = sb.z + Math.cos(s * 2.5 + sb.seed) * 1.4;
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
float fade = age < 0.06f ? (age / 0.06f) : (1.0f - (age - 0.06f) / 0.94f);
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
int rings = cfg.optimizeVisuals ? 2 : 4;
for (int rIdx = 1; rIdx <= rings; rIdx++) {
double curR = (sm.radius * rIdx) / rings;
int segs = 10 + rIdx * 5;
for (int s = 0; s < segs; s++) {
double ang = (Math.PI * 2 * s) / segs + rIdx * 0.4;
int col = (rIdx <= 2) ? cCore : cOuter;
drawShaderGlow3D(ctx, proj, sm.x + Math.cos(ang) * curR, sm.y + 0.02, sm.z + Math.sin(ang) * curR,
1.15f, col, alpha, rIdx == 1);
}
}
for (int crack = 0; crack < 6; crack++) {
double cAng = (Math.PI * 2 * crack) / 6.0 + sm.x;
drawShaderLine3D(ctx, proj, sm.x, sm.y + 0.03, sm.z,
sm.x + Math.cos(cAng) * sm.radius * 1.15, sm.y + 0.03, sm.z + Math.sin(cAng) * sm.radius * 1.15,
4, cOuter, alpha, sm.kind != 3);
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
int segs = cfg.optimizeVisuals ? 24 : 40;
switch (jr.style) {
case 1 -> {
for (int i = 0; i < segs; i++) {
double a1 = (Math.PI * 2 * i) / segs + age * 2.0;
double a2 = (Math.PI * 2 * (i + 1)) / segs + age * 2.0;
drawShaderLine3D(ctx, proj, jr.x + Math.cos(a1) * radius, jr.y, jr.z + Math.sin(a1) * radius,
jr.x + Math.cos(a2) * radius, jr.y, jr.z + Math.sin(a2) * radius, 1, jr.color, alpha, true);
if (i % 4 == 0) {
drawShaderGlow3D(ctx, proj, jr.x + Math.cos(a1) * (radius * 0.78), jr.y + 0.02, jr.z + Math.sin(a1) * (radius * 0.78),
0.9f, jr.color, alpha, true);
}
}
}
case 2 -> {
int pts = 8;
for (int i = 0; i < pts; i++) {
double a1 = (Math.PI * 2 * i) / pts + age * 3.0;
double a2 = a1 + Math.PI / pts;
double a3 = (Math.PI * 2 * (i + 1)) / pts + age * 3.0;
double rIn = radius * 0.45;
drawShaderLine3D(ctx, proj, jr.x + Math.cos(a1) * radius, jr.y, jr.z + Math.sin(a1) * radius,
jr.x + Math.cos(a2) * rIn, jr.y, jr.z + Math.sin(a2) * rIn, 2, jr.color, alpha, true);
drawShaderLine3D(ctx, proj, jr.x + Math.cos(a2) * rIn, jr.y, jr.z + Math.sin(a2) * rIn,
jr.x + Math.cos(a3) * radius, jr.y, jr.z + Math.sin(a3) * radius, 2, jr.color, alpha, true);
}
}
case 3 -> {
for (int i = 0; i < segs; i++) {
if ((i / 3) % 2 == 0) continue;
double a1 = (Math.PI * 2 * i) / segs - age * 4.0;
double a2 = (Math.PI * 2 * (i + 1)) / segs - age * 4.0;
drawShaderLine3D(ctx, proj, jr.x + Math.cos(a1) * radius, jr.y, jr.z + Math.sin(a1) * radius,
jr.x + Math.cos(a2) * radius, jr.y, jr.z + Math.sin(a2) * radius, 1, jr.color, alpha, true);
}
}
case 4 -> {
for (int i = 0; i < segs; i++) {
double a = (Math.PI * 2 * i) / segs + age * 2.5;
double fy = jr.y + Math.abs(Math.sin(i * 1.7 + now * 0.015)) * 0.22 * (1.0f - age);
int fCol = (i % 2 == 0) ? 0xFFF97316 : 0xFFFACC15;
drawShaderGlow3D(ctx, proj, jr.x + Math.cos(a) * radius, fy, jr.z + Math.sin(a) * radius,
1.1f * (1.0f - age * 0.4f), fCol, alpha, true);
}
}
default -> {
for (int i = 0; i < segs; i++) {
double a1 = (Math.PI * 2 * i) / segs;
double a2 = (Math.PI * 2 * (i + 1)) / segs;
drawShaderLine3D(ctx, proj, jr.x + Math.cos(a1) * radius, jr.y, jr.z + Math.sin(a1) * radius,
jr.x + Math.cos(a2) * radius, jr.y, jr.z + Math.sin(a2) * radius, 1, jr.color, alpha, true);
double rIn = radius * 0.72;
drawShaderLine3D(ctx, proj, jr.x + Math.cos(a1) * rIn, jr.y, jr.z + Math.sin(a1) * rIn,
jr.x + Math.cos(a2) * rIn, jr.y, jr.z + Math.sin(a2) * rIn, 1, jr.color, alpha / 2, false);
}
}
}
}
}
if (!fullPuddles.isEmpty()) {
for (int idx = fullPuddles.size() - 1; idx >= 0; idx--) {
PuddleSpot ps = fullPuddles.get(idx);
float age = (now - ps.time) / 10000.0f;
if (age >= 1.0f) { fullPuddles.remove(idx); continue; }
float fade = age < 0.08f ? (age / 0.08f) : (age > 0.85f ? (1.0f - (age - 0.85f) / 0.15f) : 1.0f);
int pAlpha = (int) (fade * 175);
double r = ps.maxRadius * Math.min(1.0f, age * 8.0f);
double rippleR = ((now - ps.time) % 1000L) / 1000.0 * r;
int segs = cfg.optimizeVisuals ? 12 : 18;
for (int s = 0; s < segs; s++) {
double a1 = (Math.PI * 2 * s) / segs, a2 = (Math.PI * 2 * (s + 1)) / segs;
drawShaderLine3D(ctx, proj,
ps.x + Math.cos(a1) * r, ps.y + 0.01, ps.z + Math.sin(a1) * r,
ps.x + Math.cos(a2) * r, ps.y + 0.01, ps.z + Math.sin(a2) * r,
1, 0xFF0284C7, pAlpha, false);
drawShaderLine3D(ctx, proj,
ps.x + Math.cos(a1) * rippleR, ps.y + 0.015, ps.z + Math.sin(a1) * rippleR,
ps.x + Math.cos(a2) * rippleR, ps.y + 0.015, ps.z + Math.sin(a2) * rippleR,
1, 0xFFBAE6FD, (int) (fade * 220), true);
}
}
}
if (!snowFlakes3D.isEmpty()) {
for (int idx = snowFlakes3D.size() - 1; idx >= 0; idx--) {
SnowFlake3D sf = snowFlakes3D.get(idx);
float age = (now - sf.birth) / 5500.0f;
if (age >= 1.0f || sf.y < client.player.getY() - 2.0) { snowFlakes3D.remove(idx); continue; }
sf.x += sf.vx + Math.sin(now * 0.002 + sf.birth) * 0.014;
sf.y += sf.vy;
sf.z += sf.vz + Math.cos(now * 0.002 + sf.birth) * 0.014;
int a = (int) ((1.0f - age) * 245);
drawShaderGlow3D(ctx, proj, sf.x, sf.y, sf.z, sf.size, 0xFFE0F2FE, a, true);
}
}
if (cfg.playerTrails && trailNodes.size() > 1) {
trailNodes.removeIf(n -> now - n.time > (long) (cfg.trailLength * 1000L));
int ribbonLayers = cfg.optimizeVisuals ? 3 : 5;
for (int i = 1; i < trailNodes.size(); i++) {
TrailNode n1 = trailNodes.get(i - 1);
TrailNode n2 = trailNodes.get(i);
float ratio = i / (float) trailNodes.size();
int baseAlpha = (int) (ratio * 240);
for (int layer = 0; layer < ribbonLayers; layer++) {
double hOff = layer * 0.14;
float layerFade = 1.0f - (layer / (float) ribbonLayers) * 0.55f;
int a = (int) (baseAlpha * layerFade);
drawShaderLine3D(ctx, proj, n1.x, n1.y + hOff, n1.z, n2.x, n2.y + hOff, n2.z, 2, n2.color, a, layer == ribbonLayers / 2);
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
if (cfg.cosmeticsEnabled && !client.options.getPerspective().isFirstPerson()) {
renderPlayerCosmetics3D(ctx, proj, client.player, cfg, now, accent);
}
if (SunVisualsClient.currentTarget != null && SunVisualsClient.currentTarget.isAlive()) {
renderTargetEsp3D(ctx, proj, SunVisualsClient.currentTarget, cfg.targetEspStyle, now, accent, cfg.optimizeVisuals);
}
renderKillEffects3D(ctx, proj, now, cfg.optimizeVisuals, cfg.killEffectScale, cfg.shahedColorMode);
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
int links = opt ? 11 : 16;
for (int c = 0; c < 2; c++) {
double tilt = (c == 0) ? 0.35 : -0.35;
for (int i = 0; i < links; i++) {
double tFrac = i / (double) links;
double ang = rot * (c == 0 ? 1.0 : -1.0) + tFrac * Math.PI * 2.0;
double lx = tx + Math.cos(ang) * rad;
double ly = ty + h * 0.5 + Math.sin(ang + c) * (h * 0.36) + Math.cos(ang) * tilt;
double lz = tz + Math.sin(ang) * rad;
double dirX = -Math.sin(ang);
double dirY = Math.cos(ang + c) * 0.45;
double dirZ = Math.cos(ang);
double perpX = (i % 2 == 0) ? Math.cos(ang) : 0.0;
double perpY = (i % 2 == 0) ? 0.0 : 1.0;
double perpZ = (i % 2 == 0) ? Math.sin(ang) : 0.0;
drawRealChainLink3D(ctx, proj, lx, ly, lz, dirX, dirY, dirZ, perpX, perpY, perpZ, 1.12f, accent, 240);
}
}
}
case 1 -> {
double cy = ty + h + 0.55 + Math.sin(now / 240.0) * 0.08;
double r = 0.32;
double topY = cy + 0.38;
double botY = cy - 0.38;
double[] vx = new double[4];
double[] vz = new double[4];
for (int i = 0; i < 4; i++) {
double a = rot * 1.4 + (Math.PI * 0.5 * i);
vx[i] = tx + Math.cos(a) * r;
vz[i] = tz + Math.sin(a) * r;
}
for (int i = 0; i < 4; i++) {
int next = (i + 1) % 4;
drawShaderLine3D(ctx, proj, vx[i], cy, vz[i], vx[next], cy, vz[next], 2, accent, 245, true);
drawShaderLine3D(ctx, proj, vx[i], cy, vz[i], tx, topY, tz, 2, accent, 245, true);
drawShaderLine3D(ctx, proj, vx[i], cy, vz[i], tx, botY, tz, 2, accent, 245, true);
}
}
case 2 -> {
for (int i = 0; i < 4; i++) {
double a = rot * 1.2 + (Math.PI * 0.5 * i);
double cx = tx + Math.cos(a) * (rad + 0.15);
double cy = ty + h * 0.55 + Math.sin(now / 260.0 + i * 1.5) * 0.25;
double cz = tz + Math.sin(a) * (rad + 0.15);
drawShaderLine3D(ctx, proj, cx, cy - 0.22, cz, cx, cy + 0.22, cz, 3, accent, 250, true);
drawShaderGlow3D(ctx, proj, cx, cy, cz, 1.4f, accent, 245, true);
}
}
case 3 -> {
int stars = 5;
double[] sx = new double[stars];
double[] sy = new double[stars];
double[] sz = new double[stars];
for (int i = 0; i < stars; i++) {
double a = rot + (Math.PI * 2 * i) / stars;
sx[i] = tx + Math.cos(a) * (rad + 0.1);
sy[i] = ty + 0.25 + ((i % 3) * 0.35 * h) + Math.sin(now / 220.0 + i) * 0.12;
sz[i] = tz + Math.sin(a) * (rad + 0.1);
drawShaderGlow3D(ctx, proj, sx[i], sy[i], sz[i], 1.45f, accent, 255, true);
}
for (int i = 0; i < stars; i++) {
int next = (i + 1) % stars;
drawShaderLine3D(ctx, proj, sx[i], sy[i], sz[i], sx[next], sy[next], sz[next], 3, accent, 175, false);
}
}
default -> {
int segs = opt ? 18 : 28;
for (int ring = 0; ring < 2; ring++) {
double tilt = (ring == 0) ? 0.55 : -0.55;
for (int i = 0; i < segs; i++) {
double a1 = rot * (ring == 0 ? 1.3 : -1.3) + (Math.PI * 2 * i) / segs;
double a2 = rot * (ring == 0 ? 1.3 : -1.3) + (Math.PI * 2 * (i + 1)) / segs;
double x1 = tx + Math.cos(a1) * rad;
double y1 = ty + h * 0.5 + Math.sin(a1) * tilt;
double z1 = tz + Math.sin(a1) * rad;
double x2 = tx + Math.cos(a2) * rad;
double y2 = ty + h * 0.5 + Math.sin(a2) * tilt;
double z2 = tz + Math.sin(a2) * rad;
drawShaderLine3D(ctx, proj, x1, y1, z1, x2, y2, z2, 1, accent, 240, true);
}
}
}
}
}
private static void renderOrbitRings3D(DrawContext ctx, Projector proj, PlayerEntity p, long now, int accent, boolean opt) {
double px = MathHelper.lerp(0.5, p.lastRenderX, p.getX());
double py = MathHelper.lerp(0.5, p.lastRenderY, p.getY()) + (p.isGliding() ? 0.35 : 0.95);
double pz = MathHelper.lerp(0.5, p.lastRenderZ, p.getZ());
int pts = opt ? 14 : 24;
double t = now / 650.0;
for (int i = 0; i < pts; i++) {
double ang = t + (Math.PI * 2 * i) / pts;
double ox = px + Math.cos(ang) * 0.72;
double oy = py + Math.sin(ang * 2.0) * 0.35;
double oz = pz + Math.sin(ang) * 0.72;
if (!isOccludedByPlayer(proj, ox, oy, oz, px, py - 0.5, pz, 1.0f, p.isGliding())) {
drawShaderGlow3D(ctx, proj, ox, oy, oz, 0.75f, (i % 3 == 0) ? 0xFFFFFFFF : accent, 220, true);
}
}
}
private static void renderChinaHat3D(DrawContext ctx, Projector proj, PlayerEntity p, int style, long now, int accent, boolean opt) {
double px = MathHelper.lerp(0.5, p.lastRenderX, p.getX());
double py = MathHelper.lerp(0.5, p.lastRenderY, p.getY());
double pz = MathHelper.lerp(0.5, p.lastRenderZ, p.getZ());
boolean gliding = p.isGliding();
float yawRad = (float) Math.toRadians(gliding ? p.getYaw() : p.bodyYaw);
double fwdX = -Math.sin(yawRad);
double fwdZ = Math.cos(yawRad);
double hatX = gliding ? (px + fwdX * 0.65) : px;
double hatY = gliding ? (py + 0.42) : (py + p.getHeight() + 0.08);
double hatZ = gliding ? (pz + fwdZ * 0.65) : pz;
int segs = opt ? 20 : 32;
double rotOff = (now % 4000L) / 4000.0 * Math.PI * 2;
switch (style) {
case 1 -> {
for (int layer = 0; layer < 3; layer++) {
double r = 0.56 * (1.0 - layer * 0.32);
double ly = hatY + layer * 0.09;
for (int i = 0; i < segs; i++) {
double a1 = rotOff + (Math.PI * 2 * i) / segs;
double a2 = rotOff + (Math.PI * 2 * (i + 1)) / segs;
drawShaderLine3D(ctx, proj, hatX + Math.cos(a1) * r, ly, hatZ + Math.sin(a1) * r,
hatX + Math.cos(a2) * r, ly, hatZ + Math.sin(a2) * r, 1, accent, 220, layer == 0);
}
}
}
case 2 -> {
for (int i = 0; i < segs; i++) {
double a1 = rotOff + (Math.PI * 2 * i) / segs;
double a2 = rotOff + (Math.PI * 2 * (i + 1)) / segs;
double x1 = hatX + Math.cos(a1) * 0.68, z1 = hatZ + Math.sin(a1) * 0.68;
double x2 = hatX + Math.cos(a2) * 0.68, z2 = hatZ + Math.sin(a2) * 0.68;
drawShaderLine3D(ctx, proj, x1, hatY - 0.03, z1, x2, hatY - 0.03, z2, 1, accent, 240, true);
if (i % 2 == 0) {
drawShaderLine3D(ctx, proj, x1, hatY - 0.03, z1, hatX, hatY + 0.24, hatZ, 2, accent, 175, false);
}
}
}
case 3 -> {
for (int i = 0; i < segs; i++) {
double a1 = rotOff + (Math.PI * 2 * i) / segs;
double a2 = rotOff + (Math.PI * 2 * (i + 1)) / segs;
drawShaderLine3D(ctx, proj, hatX + Math.cos(a1) * 0.44, hatY + 0.14, hatZ + Math.sin(a1) * 0.44,
hatX + Math.cos(a2) * 0.44, hatY + 0.14, hatZ + Math.sin(a2) * 0.44, 1, accent, 250, true);
}
drawShaderGlow3D(ctx, proj, hatX, hatY + 0.28, hatZ, 1.3f, accent, 235, true);
}
case 4 -> {
int spikes = 8;
for (int i = 0; i < spikes; i++) {
double a1 = rotOff + (Math.PI * 2 * i) / spikes;
double a2 = rotOff + (Math.PI * 2 * (i + 1)) / spikes;
double aMid = (a1 + a2) * 0.5;
double r = 0.42;
drawShaderLine3D(ctx, proj, hatX + Math.cos(a1) * r, hatY + 0.04, hatZ + Math.sin(a1) * r,
hatX + Math.cos(aMid) * (r * 1.08), hatY + 0.26, hatZ + Math.sin(aMid) * (r * 1.08), 2, accent, 245, true);
drawShaderLine3D(ctx, proj, hatX + Math.cos(aMid) * (r * 1.08), hatY + 0.26, hatZ + Math.sin(aMid) * (r * 1.08),
hatX + Math.cos(a2) * r, hatY + 0.04, hatZ + Math.sin(a2) * r, 2, accent, 245, true);
}
}
default -> {
for (int i = 0; i < segs; i++) {
double a1 = rotOff + (Math.PI * 2 * i) / segs;
double a2 = rotOff + (Math.PI * 2 * (i + 1)) / segs;
double x1 = hatX + Math.cos(a1) * 0.56, z1 = hatZ + Math.sin(a1) * 0.56;
double x2 = hatX + Math.cos(a2) * 0.56, z2 = hatZ + Math.sin(a2) * 0.56;
drawShaderLine3D(ctx, proj, x1, hatY, z1, x2, hatY, z2, 1, accent, 240, true);
if (i % 3 == 0) {
drawShaderLine3D(ctx, proj, x1, hatY, z1, hatX, hatY + 0.28, hatZ, 2, accent, 155, false);
}
}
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
for (int i = 0; i < segs; i++) {
double a1 = (Math.PI * 2 * i) / segs;
double a2 = (Math.PI * 2 * (i + 1)) / segs;
double x1 = cx + dirX * (Math.cos(a1) * len) + perpX * (Math.sin(a1) * wid);
double y1 = cy + dirY * (Math.cos(a1) * len) + perpY * (Math.sin(a1) * wid);
double z1 = cz + dirZ * (Math.cos(a1) * len) + perpZ * (Math.sin(a1) * wid);
double x2 = cx + dirX * (Math.cos(a2) * len) + perpX * (Math.sin(a2) * wid);
double y2 = cy + dirY * (Math.cos(a2) * len) + perpY * (Math.sin(a2) * wid);
double z2 = cz + dirZ * (Math.cos(a2) * len) + perpZ * (Math.sin(a2) * wid);
drawShaderLine3D(ctx, proj, x1, y1, z1, x2, y2, z2, 1, col, alpha, true);
}
}
private static void renderPlayerCosmetics3D(DrawContext ctx, Projector proj, PlayerEntity p, SunVisualsClient.ModConfig cfg, long now, int accent) {
double px = MathHelper.lerp(0.5, p.lastRenderX, p.getX());
double py = MathHelper.lerp(0.5, p.lastRenderY, p.getY());
double pz = MathHelper.lerp(0.5, p.lastRenderZ, p.getZ());
boolean gliding = p.isGliding() || p.isSwimming();
float yawDeg = gliding ? p.getYaw() : p.bodyYaw;
float bodyYawRad = (float) Math.toRadians(yawDeg);
double fwdX = -Math.sin(bodyYawRad);
double fwdZ = Math.cos(bodyYawRad);
double backX = -fwdX;
double backZ = -fwdZ;
double rightX = Math.cos(bodyYawRad);
double rightZ = Math.sin(bodyYawRad);
float sc = cfg.cosmeticScale;
double sneakOff = (!gliding && p.isSneaking()) ? -0.22 : 0.0;
double torsoX = gliding ? (px + fwdX * 0.12) : px;
double torsoY = gliding ? (py + 0.34) : (py + 1.32 + sneakOff);
double torsoZ = gliding ? (pz + fwdZ * 0.12) : pz;
double headX = gliding ? (px + fwdX * 0.62) : px;
double headY = gliding ? (py + 0.42) : (py + p.getHeight() + 0.05 + sneakOff);
double headZ = gliding ? (pz + fwdZ * 0.62) : pz;
if (cfg.capeType > 0) {
int baseCol = resolvePartColor(cfg.capeColorMode, cfg.capeCustomColor, getCapePresetColor(cfg.capeType, accent), 0.1f);
int secCol = blendColor(baseCol, 0xFF0F172A, 0.5f);
double speed = Math.sqrt(p.getVelocity().lengthSquared());
double swing = 0.18 + Math.min(0.68, speed * 2.4) + Math.sin(now / 260.0) * 0.04;
int rows = cfg.optimizeVisuals ? 11 : 16;
int cols = cfg.optimizeVisuals ? 7 : 10;
for (int r = 0; r < rows; r++) {
double t = r / (double) rows;
double cy = gliding ? (torsoY + 0.14 + Math.sin(now / 160.0 + t * 2) * 0.04) : (torsoY + 0.06 - t * 0.94 * sc);
double distBack = gliding ? ((0.18 + t * 0.95) * sc) : ((0.18 + t * swing) * sc);
for (int c = -cols / 2; c <= cols / 2; c++) {
double side = (c / (double) (cols / 2)) * 0.26 * sc;
double wx = torsoX + backX * distBack + rightX * side;
double wz = torsoZ + backZ * distBack + rightZ * side;
if (isOccludedByPlayer(proj, wx, cy, wz, px, py, pz, sc, gliding)) continue;
int vCol = (r == rows - 1 || Math.abs(c) == cols / 2) ? secCol : blendColor(baseCol, secCol, (float) t * 0.6f);
if (cfg.capeType == 3 && (r + c) % 3 == 0) vCol = 0xFFFFFFFF;
if (cfg.capeType == 12) vCol = Color.HSBtoRGB(((now % 3000L) / 3000f + (float) t * 0.5f) % 1f, 0.85f, 1f);
drawVoxel3D(ctx, proj, wx, cy, wz, 1.35f * sc, vCol, cfg.capeTexture, 250);
}
}
}
if (cfg.wingType > 0) {
int primary = resolvePartColor(cfg.wingColorMode, cfg.wingCustomColor, getWingPresetPrimary(cfg.wingType, accent), 0.0f);
int secondary = resolvePartColor(cfg.wingColorMode, blendColor(cfg.wingCustomColor, 0xFFFFFFFF, 0.45f), getWingPresetSecondary(cfg.wingType, accent), 0.25f);
double flap = Math.sin(now / (gliding ? 140.0 : 210.0)) * (gliding ? 0.18 : 0.34);
int cols = cfg.optimizeVisuals ? 12 : 18;
int rows = cfg.optimizeVisuals ? 8 : 11;
for (int sideSign : new int[]{-1, 1}) {
for (int c = 1; c <= cols; c++) {
double u = c / (double) cols;
double span = (0.15 + u * (gliding ? 1.38 : 1.22)) * sc;
double archMod = (cfg.wingType % 3 == 0) ? 0.54 : (cfg.wingType % 2 == 0 ? 0.32 : 0.44);
double archY = gliding ? (Math.sin(flap + u * 0.6) * 0.22 * sc) : (Math.sin(u * Math.PI * 0.82) * archMod * sc);
double sweepBack = gliding ? ((0.12 + u * 0.55) * sc) : ((0.20 + Math.sin(flap + u * 0.7) * 0.25 + u * 0.22) * sc);
int featherLen = (int) (rows * (1.0 - u * 0.42));
for (int r = 0; r < Math.max(3, featherLen); r++) {
double v = r / (double) rows;
double wx = torsoX + backX * (sweepBack + (gliding ? v * 0.48 * sc : 0)) + rightX * (sideSign * span);
double wy = gliding ? (torsoY + 0.16 + archY) : (torsoY - 0.04 + archY - v * 0.60 * sc);
double wz = torsoZ + backZ * (sweepBack + (gliding ? v * 0.48 * sc : 0)) + rightZ * (sideSign * span);
if (isOccludedByPlayer(proj, wx, wy, wz, px, py, pz, sc, gliding)) continue;
int col = (r <= 1) ? secondary : blendColor(primary, secondary, (float) (1.0 - v));
if ((c + r) % 3 == 0) col = blendColor(col, 0xFFFFFFFF, 0.25f);
drawVoxel3D(ctx, proj, wx, wy, wz, 1.45f * sc, col, cfg.wingTexture, 255);
}
}
}
}
if (cfg.hatType > 0) {
int hCol = resolvePartColor(cfg.hatColorMode, cfg.hatCustomColor, getHatPresetColor(cfg.hatType, accent), 0.15f);
if (cfg.hatType == 1) {
for (int gx = -3; gx <= 3; gx++) {
for (int gz = -3; gz <= 3; gz++) {
drawVoxel3D(ctx, proj, headX + rightX * gx * 0.08 * sc + backX * gz * 0.08 * sc,
headY, headZ + rightZ * gx * 0.08 * sc + backZ * gz * 0.08 * sc,
1.35f * sc, hCol, cfg.hatTexture, 255);
}
}
for (int eyeSide : new int[]{-1, 1}) {
double ex = headX + rightX * eyeSide * 0.16 * sc - backX * 0.14 * sc;
double ez = headZ + rightZ * eyeSide * 0.16 * sc - backZ * 0.14 * sc;
drawVoxel3D(ctx, proj, ex, headY + 0.11 * sc, ez, 1.25f * sc, hCol, cfg.hatTexture, 255);
drawVoxel3D(ctx, proj, ex - backX * 0.05 * sc, headY + 0.11 * sc, ez - backZ * 0.05 * sc, 0.72f * sc, 0xFFFFFFFF, 1, 255);
drawVoxel3D(ctx, proj, ex - backX * 0.07 * sc, headY + 0.11 * sc, ez - backZ * 0.07 * sc, 0.40f * sc, 0xFF000000, 1, 255);
}
} else if (cfg.hatType == 4 || cfg.hatType == 6 || cfg.hatType == 10) {
for (int side : new int[]{-1, 1}) {
for (int h = 0; h < 6; h++) {
double hx = headX + rightX * side * (0.16 + h * 0.025) * sc;
double hy = headY + h * 0.06 * sc;
double hz = headZ + rightZ * side * (0.16 + h * 0.025) * sc;
drawVoxel3D(ctx, proj, hx, hy, hz, (1.25f - h * 0.12f) * sc, hCol, cfg.hatTexture, 255);
}
}
} else if (cfg.hatType == 7) {
for (int layer = 0; layer < 8; layer++) {
double rad = (0.40 - layer * 0.048) * sc;
int pts = 22 - layer * 2;
for (int i = 0; i < pts; i++) {
double ang = (Math.PI * 2 * i) / pts;
drawVoxel3D(ctx, proj, headX + Math.cos(ang) * rad, headY + layer * 0.07 * sc, headZ + Math.sin(ang) * rad,
1.25f * sc, layer == 1 ? 0xFFFACC15 : hCol, cfg.hatTexture, 255);
}
}
} else {
int pts = cfg.optimizeVisuals ? 22 : 34;
double rad = (cfg.hatType == 3 || cfg.hatType == 13 ? 0.38 : 0.30) * sc;
double yOff = (cfg.hatType == 3 || cfg.hatType == 13) ? 0.24 : 0.06;
for (int i = 0; i < pts; i++) {
double ang = (Math.PI * 2 * i) / pts + (now / 900.0);
double spike = ((cfg.hatType == 2 || cfg.hatType == 14) && i % 3 == 0) ? 0.14 * sc : 0.0;
drawVoxel3D(ctx, proj, headX + Math.cos(ang) * rad, headY + yOff + spike, headZ + Math.sin(ang) * rad,
1.25f * sc, hCol, cfg.hatTexture, 255);
}
}
}
if (cfg.petType > 0) {
int pCol = resolvePartColor(cfg.petColorMode, cfg.petCustomColor, getPetPresetColor(cfg.petType, accent), 0.35f);
double bob = Math.sin(now / 190.0) * 0.06;
double sx = torsoX + rightX * 0.48 * sc + (gliding ? fwdX * 0.22 : backX * 0.04) * sc;
double sy = torsoY + (gliding ? 0.18 : 0.16) + bob;
double sz = torsoZ + rightZ * 0.48 * sc + (gliding ? fwdZ * 0.22 : backZ * 0.04) * sc;
drawVoxel3D(ctx, proj, sx, sy, sz, 1.85f * sc, pCol, cfg.petTexture, 255);
drawVoxel3D(ctx, proj, sx, sy + 0.14 * sc, sz, 1.55f * sc, blendColor(pCol, 0xFFFFFFFF, 0.2f), cfg.petTexture, 255);
drawVoxel3D(ctx, proj, sx - backX * 0.11 * sc + rightX * 0.05 * sc, sy + 0.15 * sc, sz - backZ * 0.11 * sc + rightZ * 0.05 * sc, 0.48f * sc, 0xFFFFFFFF, 1, 255);
drawVoxel3D(ctx, proj, sx - backX * 0.11 * sc - rightX * 0.05 * sc, sy + 0.15 * sc, sz - backZ * 0.11 * sc - rightZ * 0.05 * sc, 0.48f * sc, 0xFFFFFFFF, 1, 255);
for (int horn : new int[]{-1, 1}) {
drawVoxel3D(ctx, proj, sx + rightX * horn * 0.09 * sc, sy + 0.26 * sc, sz + rightZ * horn * 0.09 * sc, 0.65f * sc, 0xFFFDE047, 1, 255);
}
}
}
private static void renderKillEffects3D(DrawContext ctx, Projector proj, long now, boolean opt, float kScale, int shahedColorMode) {
for (int idx = killAnims.size() - 1; idx >= 0; idx--) {
KillAnim ka = killAnims.get(idx);
float age = (now - ka.time) / 3400.0f;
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
double rx = -nz, rz = nx;
double ux = -nx * ny, uy = nx * nx + nz * nz, uz = -nz * ny;
double uLen = Math.max(0.01, Math.sqrt(ux * ux + uy * uy + uz * uz));
ux /= uLen; uy /= uLen; uz /= uLen;
double tipX = MathHelper.lerp(flight, startX, x);
double tipY = MathHelper.lerp(flight, startY, targetY) + Math.sin(flight * Math.PI) * 1.4;
double tipZ = MathHelper.lerp(flight, startZ, z);
if (flight >= 1.0) {
tipX += nx * 1.35 * kScale;
tipY += ny * 1.35 * kScale;
tipZ += nz * 1.35 * kScale;
if (!ka.scorchSpawned) {
ka.scorchSpawned = true;
scorchMarks.add(new GroundScorchMark(x + nx * 0.5, y, z + nz * 0.5, 1.95 * kScale, now, 0xFFDC2626, 3));
}
}
double shaftLen = 4.2 * kScale;
int segs = opt ? 34 : 56;
for (int s = 0; s <= segs; s++) {
double t = s / (double) segs;
double sx = tipX - nx * (t * shaftLen);
double sy = tipY - ny * (t * shaftLen);
double sz = tipZ - nz * (t * shaftLen);
if (t < 0.26) {
float bladeR = (float) (0.85 + (t / 0.26) * 2.15) * kScale;
drawShaderGlow3D(ctx, proj, sx, sy, sz, bladeR, 0xFF38BDF8, alpha, true);
drawShaderGlow3D(ctx, proj, sx + rx * 0.11 * kScale, sy, sz + rz * 0.11 * kScale, bladeR * 0.65f, col, alpha, true);
drawShaderGlow3D(ctx, proj, sx - rx * 0.11 * kScale, sy, sz - rz * 0.11 * kScale, bladeR * 0.65f, col, alpha, true);
} else if (t >= 0.26 && t <= 0.31) {
for (int g = -3; g <= 3; g++) {
double gOff = g * 0.11 * kScale;
drawShaderGlow3D(ctx, proj, sx + rx * gOff, sy, sz + rz * gOff, 1.45f * kScale, 0xFFFACC15, alpha, true);
drawShaderGlow3D(ctx, proj, sx + ux * gOff, sy + uy * gOff, sz + uz * gOff, 1.45f * kScale, 0xFFFACC15, alpha, true);
}
} else {
drawShaderGlow3D(ctx, proj, sx, sy, sz, 1.35f * kScale, (s % 2 == 0) ? col : 0xFF78350F, alpha, s % 4 == 0);
}
}
if (flight >= 1.0) {
float bAge = (age - 0.25f) / 0.75f;
int drops = opt ? 75 : 140;
for (int i = 0; i < drops; i++) {
double spreadA = i * 2.39996;
double spreadR = bAge * (0.45 + (i % 9) * 0.38) * kScale;
double bx = x + nx * (bAge * 3.4 * kScale) + Math.cos(spreadA) * spreadR;
double by = targetY + Math.sin(spreadA) * spreadR - bAge * bAge * 1.85 * kScale;
double bz = z + nz * (bAge * 3.4 * kScale) + Math.sin(spreadA) * spreadR;
int bCol = (i % 3 == 0) ? 0xFF7F1D1D : ((i % 2 == 0) ? 0xFFDC2626 : 0xFFEF4444);
drawShaderGlow3D(ctx, proj, bx, Math.max(y + 0.03, by), bz, 1.55f * kScale, bCol, alpha, false);
}
}
}
case 2 -> {
double bhY = y + h * 0.85;
float bhScale = (age < 0.82f ? Math.min(1.0f, age * 2.8f) : (1.0f - (age - 0.82f) * 5.5f)) * kScale;
drawVoxel3D(ctx, proj, x, bhY, z, 5.4f * bhScale, 0xFF020204, 0, 255);
drawShaderGlow3D(ctx, proj, x, bhY, z, 6.8f * bhScale, col, 210, false);
int pts = opt ? 50 : 95;
for (int i = 0; i < pts; i++) {
double pull = 1.0 - ((age * 1.55 + (i % 11) * 0.085) % 1.0);
double rad = pull * 3.6 * bhScale;
double ang = i * 1.7 + now * 0.011 + (1.0 - pull) * 7.5;
double py = bhY + (pull - 0.5) * 1.45 * Math.sin(i);
drawShaderGlow3D(ctx, proj, x + Math.cos(ang) * rad, py, z + Math.sin(ang) * rad,
1.25f * kScale, (i % 2 == 0) ? col : 0xFFA855F7, alpha, i % 3 == 0);
}
}
case 3 -> {
double topY = y + 18.0 * kScale;
int bolts = age < 0.35f ? 5 : 2;
for (int b = 0; b < bolts; b++) {
double curX = x + Math.cos(b * 1.25) * 0.35, curZ = z + Math.sin(b * 1.25) * 0.35;
for (int s = 0; s < 12; s++) {
double y1 = MathHelper.lerp(s / 12.0, topY, y + 0.1);
double y2 = MathHelper.lerp((s + 1) / 12.0, topY, y + 0.1);
double nx = x + Math.sin(s * 2.7 + ka.time + b * 1.5) * 1.15 * kScale;
double nz = z + Math.cos(s * 2.3 + ka.time + b * 1.5) * 1.15 * kScale;
drawShaderLine3D(ctx, proj, curX, y1, curZ, nx, y2, nz, 4, (b % 2 == 0) ? 0xFF38BDF8 : 0xFFFEF08A, alpha, true);
curX = nx; curZ = nz;
}
}
double shockR = age * 3.6 * kScale;
for (int s = 0; s < 28; s++) {
double a1 = (Math.PI * 2 * s) / 28, a2 = (Math.PI * 2 * (s + 1)) / 28;
drawShaderLine3D(ctx, proj, x + Math.cos(a1) * shockR, y + 0.08, z + Math.sin(a1) * shockR,
x + Math.cos(a2) * shockR, y + 0.08, z + Math.sin(a2) * shockR, 1, 0xFF38BDF8, alpha, true);
}
}
case 4 -> {
double sphereR = age * 4.4 * kScale;
int pts = opt ? 55 : 100;
for (int i = 0; i < pts; i++) {
double phi = Math.acos(1 - 2 * ((i + 0.5) / pts));
double theta = Math.PI * (1 + Math.sqrt(5)) * i + age * 4.0;
double sx = x + Math.sin(phi) * Math.cos(theta) * sphereR;
double sy = Math.max(y + 0.05, y + h * 0.5 + Math.cos(phi) * sphereR);
double sz = z + Math.sin(phi) * Math.sin(theta) * sphereR;
drawShaderGlow3D(ctx, proj, sx, sy, sz, 1.55f * kScale, (i % 2 == 0) ? col : 0xFFFACC15, alpha, true);
}
}
case 5 -> {
double beamH = 14.0 * kScale;
double rad = 0.85 * kScale * (1.0f - age * 0.4f);
for (int p = 0; p < 8; p++) {
double ang = (Math.PI * 2 * p) / 8.0 + age * 4.0;
drawShaderLine3D(ctx, proj, x + Math.cos(ang) * rad, y, z + Math.sin(ang) * rad,
x + Math.cos(ang) * rad, y + beamH, z + Math.sin(ang) * rad, 14, 0xFFFEF08A, alpha, true);
}
for (int r = 0; r < 5; r++) {
double ry = y + ((age * 8.0 + r * 1.4) % 6.0) * kScale;
for (int s = 0; s < 20; s++) {
double a1 = (Math.PI * 2 * s) / 20, a2 = (Math.PI * 2 * (s + 1)) / 20;
drawShaderLine3D(ctx, proj, x + Math.cos(a1) * (rad * 1.25), ry, z + Math.sin(a1) * (rad * 1.25),
x + Math.cos(a2) * (rad * 1.25), ry, z + Math.sin(a2) * (rad * 1.25), 1, col, alpha, true);
}
}
}
case 6 -> {
double fall = Math.min(1.0f, age / 0.28f);
double cageBaseY = y + (1.0 - fall) * 7.5 * kScale;
double cageH = h * 1.22;
double r = 0.72 * kScale;
int bars = 14;
for (int b = 0; b < bars; b++) {
double ang = (Math.PI * 2 * b) / bars;
double bx = x + Math.cos(ang) * r;
double bz = z + Math.sin(ang) * r;
drawShaderLine3D(ctx, proj, bx, cageBaseY, bz, bx, cageBaseY + cageH, bz, 8, 0xFF38BDF8, alpha, true);
}
for (double ringY : new double[]{0.02, cageH}) {
for (int s = 0; s < 24; s++) {
double a1 = (Math.PI * 2 * s) / 24, a2 = (Math.PI * 2 * (s + 1)) / 24;
drawShaderLine3D(ctx, proj, x + Math.cos(a1) * r, cageBaseY + ringY, z + Math.sin(a1) * r,
x + Math.cos(a2) * r, cageBaseY + ringY, z + Math.sin(a2) * r, 1, 0xFF7DD3FC, alpha, true);
}
}
if (age >= 0.28f) {
float freeze = Math.min(1.0f, (age - 0.28f) / 0.35f);
double maxIceY = y + cageH * freeze;
for (double iy = y + 0.08; iy <= maxIceY; iy += 0.18 * kScale) {
for (int c = 0; c < 12; c++) {
double ang = (Math.PI * 2 * c) / 12.0 + iy;
double ir = r * 0.85;
drawShaderGlow3D(ctx, proj, x + Math.cos(ang) * ir, iy, z + Math.sin(ang) * ir,
1.65f * kScale, (c % 2 == 0) ? 0xFF7DD3FC : 0xFFE0F2FE, (int) (alpha * 0.65f), true);
}
}
}
}
case 7 -> {
double beamH = 22.0 * kScale;
if (!ka.scorchSpawned && age >= 0.15f) {
ka.scorchSpawned = true;
scorchMarks.add(new GroundScorchMark(x, y, z, 1.75 * kScale, now, col, 2));
}
if (age < 0.15f) {
drawShaderLine3D(ctx, proj, x, y, z, x, y + beamH, z, 80, 0xFFEF4444, 230, true);
} else {
float bAge = (age - 0.15f) / 0.85f;
float width = Math.max(0.2f, 1.0f - bAge) * 2.8f * kScale;
int beamSteps = opt ? 90 : 160;
for (int s = 0; s <= beamSteps; s++) {
double by = y + (s / (double) beamSteps) * beamH;
drawShaderGlow3D(ctx, proj, x, by, z, 2.4f * width, col, alpha, true);
}
}
}
case 8 -> {
int pts = opt ? 60 : 115;
for (int i = 0; i < pts; i++) {
double t = i / (double) pts;
double ang = t * Math.PI * 12 + age * 15.0;
double rad = (0.28 + t * 2.35) * kScale;
double py = y + t * 4.2 * kScale;
int bloodCol = (i % 3 == 0) ? 0xFF450A0A : ((i % 2 == 0) ? 0xFF991B1B : 0xFFDC2626);
drawShaderGlow3D(ctx, proj, x + Math.cos(ang) * rad, py, z + Math.sin(ang) * rad, 1.45f * kScale, bloodCol, alpha, false);
}
}
case 9 -> {
double fall = Math.min(1.0, age / 0.30);
double startX = x + 7.5 * kScale, startY = y + 15.0 * kScale, startZ = z + 5.5 * kScale;
if (fall < 1.0) {
double mx = MathHelper.lerp(fall, startX, x);
double my = MathHelper.lerp(fall, startY, y + 0.4);
double mz = MathHelper.lerp(fall, startZ, z);
drawShaderGlow3D(ctx, proj, mx, my, mz, 4.8f * kScale, 0xFFEA580C, 255, true);
for (int t = 1; t <= 26; t++) {
double tf = t / 26.0;
drawShaderGlow3D(ctx, proj, MathHelper.lerp(tf, mx, startX), MathHelper.lerp(tf, my, startY), MathHelper.lerp(tf, mz, startZ),
(float) (3.8 * (1.0 - tf)) * kScale, (t % 2 == 0) ? 0xFFF97316 : 0xFFFACC15, (int) ((1.0 - tf) * 230), t < 8);
}
} else {
if (!ka.scorchSpawned) {
ka.scorchSpawned = true;
scorchMarks.add(new GroundScorchMark(x, y, z, 2.35 * kScale, now, 0xFFEA580C, 1));
}
float boom = (age - 0.30f) / 0.70f;
double waveR = boom * 4.2 * kScale;
for (int s = 0; s < 32; s++) {
double a1 = (Math.PI * 2 * s) / 32, a2 = (Math.PI * 2 * (s + 1)) / 32;
drawShaderLine3D(ctx, proj, x + Math.cos(a1) * waveR, y + 0.08, z + Math.sin(a1) * waveR,
x + Math.cos(a2) * waveR, y + 0.08, z + Math.sin(a2) * waveR, 1, 0xFFF97316, alpha, true);
}
}
}
case 10 -> {
double portalR = Math.min(1.0f, age * 4.5f) * 1.45 * kScale;
int pSegs = opt ? 20 : 32;
for (int s = 0; s < pSegs; s++) {
double a1 = (Math.PI * 2 * s) / pSegs + now * 0.004;
double a2 = (Math.PI * 2 * (s + 1)) / pSegs + now * 0.004;
drawShaderLine3D(ctx, proj, x + Math.cos(a1) * portalR, y + 0.04, z + Math.sin(a1) * portalR,
x + Math.cos(a2) * portalR, y + 0.04, z + Math.sin(a2) * portalR, 1, 0xFF9333EA, alpha, true);
}
float dragProgress = age < 0.35f ? 0.0f : ((age - 0.35f) / 0.65f);
double sinkY = dragProgress * (h + 0.25);
int chains = 6;
double reach = Math.min(1.0f, age / 0.32f);
for (int c = 0; c < chains; c++) {
double baseAng = (Math.PI * 2 * c) / chains;
double attachH = Math.max(0.05, (0.35 + (c % 3) * 0.42) * h - sinkY);
int links = opt ? 11 : 16;
for (int l = 0; l <= links; l++) {
double t = (l / (double) links) * reach;
double wrapAng = baseAng + t * 2.2 + (age * 2.0);
double curR = MathHelper.lerp(t, 1.25 * kScale, 0.30 * kScale);
double lx = x + Math.cos(wrapAng) * curR;
double ly = MathHelper.lerp(t, y + 0.04, y + attachH);
double lz = z + Math.sin(wrapAng) * curR;
drawRealChainLink3D(ctx, proj, lx, ly, lz, -Math.sin(wrapAng), 0.35, Math.cos(wrapAng),
(l % 2 == 0) ? Math.cos(wrapAng) : 0.0, (l % 2 == 0) ? 0.0 : 1.0, (l % 2 == 0) ? Math.sin(wrapAng) : 0.0,
kScale, (l % 2 == 0) ? 0xFFA855F7 : 0xFF475569, alpha);
}
}
}
case 11 -> {
float grow = Math.min(1.0f, age / 0.55f);
double treeH = grow * 2.95 * kScale;
int trunkSegs = opt ? 14 : 22;
for (int s = 0; s <= trunkSegs; s++) {
double t = s / (double) trunkSegs;
double tx = x + Math.sin(t * 2.2) * 0.18 * kScale;
double ty = y + t * treeH;
double tz = z + Math.cos(t * 1.8) * 0.12 * kScale;
drawVoxel3D(ctx, proj, tx, ty, tz, (float) (1.85 - t * 0.75) * kScale, 0xFF4A2511, 1, alpha);
}
if (grow > 0.45f) {
float bloom = Math.min(1.0f, (grow - 0.45f) / 0.55f);
double crownY = y + treeH;
int leaves = opt ? 42 : 75;
for (int i = 0; i < leaves; i++) {
double phi = Math.acos(1 - 2 * ((i + 0.5) / leaves));
double theta = Math.PI * (1 + Math.sqrt(5)) * i;
double rX = Math.sin(phi) * Math.cos(theta) * 1.45 * bloom * kScale;
double rY = Math.cos(phi) * 0.72 * bloom * kScale + 0.25 * kScale;
double rZ = Math.sin(phi) * Math.sin(theta) * 1.45 * bloom * kScale;
int leafCol = (i % 3 == 0) ? 0xFFF472B6 : ((i % 2 == 0) ? 0xFFF9A8D4 : 0xFFFCE7F3);
drawShaderGlow3D(ctx, proj, x + rX, crownY + rY, z + rZ, 1.5f * bloom * kScale, leafCol, alpha, false);
}
}
}
case 12 -> {
double rH = 2.4 * kScale * Math.sin(Math.min(1.0f, age * 1.2f) * Math.PI * 0.5);
double rW = 0.75 * kScale * Math.sin(age * Math.PI);
int segs = 28;
for (int i = 0; i < segs; i++) {
double t1 = (i / (double) segs) * Math.PI * 2;
double t2 = ((i + 1) / (double) segs) * Math.PI * 2;
double x1 = x + Math.cos(t1) * rW;
double y1 = y + h * 0.55 + Math.sin(t1) * (rH * 0.5);
double x2 = x + Math.cos(t2) * rW;
double y2 = y + h * 0.55 + Math.sin(t2) * (rH * 0.5);
drawShaderLine3D(ctx, proj, x1, y1, z, x2, y2, z, 2, 0xFFA855F7, alpha, true);
}
}
case 13 -> {
double drop = Math.min(1.0, age / 0.30);
double cubeSize = 1.25 * kScale * (age > 0.35f ? Math.max(0.42f, 1.0f - (age - 0.35f) * 0.95f) : 1.0f);
double cy = y + (1.0 - drop) * 6.5 * kScale + cubeSize * 0.55;
double half = cubeSize * 0.5;
double spin = age * 1.6;
double cos = Math.cos(spin), sin = Math.sin(spin);
double[][] corners = new double[8][3];
int idxC = 0;
for (int sx : new int[]{-1, 1}) {
for (int sy : new int[]{-1, 1}) {
for (int sz : new int[]{-1, 1}) {
double rx = sx * half;
double rz = sz * half;
corners[idxC][0] = x + (rx * cos - rz * sin);
corners[idxC][1] = cy + sy * half;
corners[idxC][2] = z + (rx * sin + rz * cos);
idxC++;
}
}
}
int[][] edges = {
{0,1},{2,3},{4,5},{6,7},
{0,2},{1,3},{4,6},{5,7},
{0,4},{1,5},{2,6},{3,7}
};
for (int[] e : edges) {
drawShaderLine3D(ctx, proj, corners[e[0]][0], corners[e[0]][1], corners[e[0]][2],
corners[e[1]][0], corners[e[1]][1], corners[e[1]][2], 5, 0xFFEF4444, alpha, true);
}
for (int face = 0; face < 4; face++) {
double fAng = spin + (Math.PI * 0.5 * face);
double ex = x + Math.cos(fAng) * (half + 0.04);
double ez = z + Math.sin(fAng) * (half + 0.04);
drawShaderGlow3D(ctx, proj, ex, cy, ez, 1.65f * kScale, 0xFFDC2626, alpha, true);
drawVoxel3D(ctx, proj, ex, cy, ez, 0.55f * kScale, 0xFF000000, 1, alpha);
}
}
case 14 -> {
int pts = opt ? 55 : 95;
for (int i = 0; i < pts; i++) {
double ang = i * 2.39996;
double r = (0.2 + (i % 7) * 0.08 + age * 1.4) * kScale;
double py = y + ((i / (double) pts) * h) + age * 2.2 * kScale;
drawShaderGlow3D(ctx, proj, x + Math.cos(ang) * r, py, z + Math.sin(ang) * r,
1.15f * kScale, (i % 2 == 0) ? 0xFF06B6D4 : 0xFF22D3EE, alpha, true);
}
}
case 15 -> {
float yawRad = (float) Math.toRadians(ka.yaw);
double runDirX = -Math.sin(yawRad);
double runDirZ = Math.cos(yawRad);
double runDist = Math.min(1.0f, age / 0.42f) * 3.3 * kScale;
double targetX = x + runDirX * runDist;
double targetY = y + 0.9 * kScale;
double targetZ = z + runDirZ * runDist;
if (age < 0.42f) {
double p = age / 0.42f;
double dStartX = targetX - runDirX * 14.0 * kScale + 4.0 * kScale;
double dStartY = y + 13.5 * kScale;
double dStartZ = targetZ - runDirZ * 14.0 * kScale - 4.0 * kScale;
double dx = MathHelper.lerp(p, dStartX, targetX);
double dy = MathHelper.lerp(p, dStartY, targetY);
double dz = MathHelper.lerp(p, dStartZ, targetZ);
double dirX = targetX - dStartX, dirY = targetY - dStartY, dirZ = targetZ - dStartZ;
double dLen = Math.max(0.01, Math.sqrt(dirX * dirX + dirY * dirY + dirZ * dirZ));
dirX /= dLen; dirY /= dLen; dirZ /= dLen;
double wingX = -dirZ, wingZ = dirX;
int bodyCol = (shahedColorMode == 1) ? 0xFFF8FAFC : 0xFF0B0C10;
int trimCol = (shahedColorMode == 1) ? 0xFF94A3B8 : 0xFF27272A;
int rows = opt ? 12 : 18;
for (int r = 0; r <= rows; r++) {
double t = r / (double) rows;
double cx = dx + dirX * (0.85 - t * 1.50) * kScale;
double cy = dy + dirY * (0.85 - t * 1.50) * kScale;
double cz = dz + dirZ * (0.85 - t * 1.50) * kScale;
double halfSpan = t * 0.95 * kScale;
int wingPts = Math.max(1, (int) (t * (opt ? 10 : 16)));
for (int wp = -wingPts; wp <= wingPts; wp++) {
double sFrac = (wingPts == 0) ? 0.0 : (wp / (double) wingPts);
double wx = cx + wingX * (sFrac * halfSpan);
double wz = cz + wingZ * (sFrac * halfSpan);
int pCol = (Math.abs(wp) == wingPts || r == rows) ? trimCol : bodyCol;
drawVoxel3D(ctx, proj, wx, cy, wz, 1.35f * kScale, pCol, 1, 255);
}
}
double tailX = dx - dirX * 0.68 * kScale;
double tailY = dy - dirY * 0.68 * kScale;
double tailZ = dz - dirZ * 0.68 * kScale;
drawShaderGlow3D(ctx, proj, tailX, tailY, tailZ, 1.65f * kScale, 0xFFEF4444, 255, true);
} else {
if (!ka.scorchSpawned) {
ka.scorchSpawned = true;
scorchMarks.add(new GroundScorchMark(targetX, y, targetZ, 2.25 * kScale, now, 0xFFF97316, 4));
}
float boom = (age - 0.42f) / 0.58f;
int boomAlpha = (int) ((1.0f - boom) * 255);
int sparks = opt ? 55 : 100;
for (int i = 0; i < sparks; i++) {
double phi = Math.acos(1 - 2 * ((i + 0.5) / sparks));
double theta = Math.PI * (1 + Math.sqrt(5)) * i + boom * 3.0;
double r = boom * 3.6 * kScale;
double sx = targetX + Math.sin(phi) * Math.cos(theta) * r;
double sy = Math.max(y + 0.05, targetY + Math.cos(phi) * r * 0.85);
double sz = targetZ + Math.sin(phi) * Math.sin(theta) * r;
int fCol = (i % 3 == 0) ? 0xFFEF4444 : ((i % 2 == 0) ? 0xFFF97316 : 0xFFFACC15);
drawShaderGlow3D(ctx, proj, sx, sy, sz, 1.85f * (1.0f - boom * 0.4f) * kScale, fCol, boomAlpha, i % 4 == 0);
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
