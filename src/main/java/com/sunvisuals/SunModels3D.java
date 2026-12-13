package com.sunvisuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.awt.Color;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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

    public static final String[] KILL_EFFECT_NAMES = {
            "Выкл",
            "1. 3D Копьё в Модельку + Кровь",
            "2. Чёрная Дыра (Засасывает модельку)",
            "3. Гром + Сжигание в Пепел",
            "4. Взрыв Сверхновой (Отброс модельки)",
            "5. Вознесение Модельки в Луче",
            "6. Клетка с Неба + Заморозка в Лёд",
            "7. Орбитальный Лазер (Сжигает модельку)",
            "8. Кровавый Торнадо (Алый вихрь)",
            "9. Метеоритный Удар (Вбивает в кратер)",
            "10. Цепи Бездны (Переплетённые цепи)",
            "11. Цветение Сакуры (Рост дерева)",
            "12. Разлом Измерения (Портал)",
            "13. Пирамида Света (Заточение)",
            "14. Кибер-Дезинтеграция (Распад)"
    };

    public static class JumpRing {
        public final double x, y, z;
        public final long time;
        public final int color;
        public JumpRing(double x, double y, double z, long time, int color) {
            this.x = x; this.y = y; this.z = z; this.time = time; this.color = color;
        }
    }

    public static class PuddleSpot {
        public final double x, y, z, maxRadius;
        public final long time;
        public PuddleSpot(double x, double y, double z, double maxRadius, long time) {
            this.x = x; this.y = y; this.z = z; this.maxRadius = maxRadius; this.time = time;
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

    public static class TrailNode {
        public final double x, y, z;
        public final long time;
        public final int color;
        public TrailNode(double x, double y, double z, long time, int color) {
            this.x = x; this.y = y; this.z = z; this.time = time; this.color = color;
        }
    }

    public static class VictimSkinProfile {
        public final int headCol, hairCol, torsoCol, armCol, legCol;
        public final String mobShape; // "HUMANOID", "CREEPER", "ENDERMAN", "SPIDER", "QUADRUPED", "SLIME"
        public VictimSkinProfile(int headCol, int hairCol, int torsoCol, int armCol, int legCol, String mobShape) {
            this.headCol = headCol; this.hairCol = hairCol;
            this.torsoCol = torsoCol; this.armCol = armCol; this.legCol = legCol;
            this.mobShape = mobShape;
        }
    }

    public static class KillAnim {
        public final double x, y, z;
        public final double srcX, srcY, srcZ;
        public final float height, width, yaw;
        public final VictimSkinProfile profile;
        public final int type;
        public final long time;
        public final int color;

        public KillAnim(double x, double y, double z, double srcX, double srcY, double srcZ,
                        float height, float width, float yaw, VictimSkinProfile profile,
                        int type, long time, int color) {
            this.x = x; this.y = y; this.z = z;
            this.srcX = srcX; this.srcY = srcY; this.srcZ = srcZ;
            this.height = height; this.width = width; this.yaw = yaw;
            this.profile = profile;
            this.type = type; this.time = time; this.color = color;
        }
    }

    public static final List<JumpRing> jumpRings = new ArrayList<>();
    public static final List<PuddleSpot> fullPuddles = new ArrayList<>();
    public static final List<SnowFlake3D> snowFlakes3D = new ArrayList<>();
    public static final List<TrailNode> trailNodes = new ArrayList<>();
    public static final List<KillAnim> killAnims = new ArrayList<>();
    private static final Map<Identifier, VictimSkinProfile> SKIN_CACHE = new HashMap<>();

    public static VictimSkinProfile extractVictimProfile(MinecraftClient client, LivingEntity entity) {
        if (entity instanceof AbstractClientPlayerEntity player) {
            try {
                Identifier skinId = net.minecraft.client.util.DefaultSkinHelper.getSkinTextures(player.getUuid()).texture();В
                if (SKIN_CACHE.containsKey(skinId)) return SKIN_CACHE.get(skinId);
                Optional<Resource> res = client.getResourceManager().getResource(skinId);
                if (res.isPresent()) {
                    try (InputStream is = res.get().getInputStream(); NativeImage img = NativeImage.read(is)) {
                        int head = sampleAvg(img, 8, 8, 8, 8, 0xFFFDBA74);
                        int hair = sampleAvg(img, 8, 0, 8, 8, 0xFF451A03);
                        int torso = sampleAvg(img, 20, 20, 8, 12, 0xFF0284C7);
                        int arm = sampleAvg(img, 44, 20, 4, 12, head);
                        int leg = sampleAvg(img, 4, 20, 4, 12, 0xFF1E3A8A);
                        VictimSkinProfile prof = new VictimSkinProfile(head, hair, torso, arm, leg, "HUMANOID");
                        SKIN_CACHE.put(skinId, prof);
                        return prof;
                    }
                }
            } catch (Exception ignored) {}
            return new VictimSkinProfile(0xFFFDBA74, 0xFF451A03, 0xFF06B6D4, 0xFFFDBA74, 0xFF312E81, "HUMANOID");
        }

        EntityType<?> t = entity.getType();
        if (t == EntityType.CREEPER) {
            return new VictimSkinProfile(0xFF22C55E, 0xFF15803D, 0xFF16A34A, 0xFF16A34A, 0xFF14532D, "CREEPER");
        }
        if (t == EntityType.ENDERMAN) {
            return new VictimSkinProfile(0xFF09090B, 0xFFA855F7, 0xFF18181B, 0xFF09090B, 0xFF09090B, "ENDERMAN");
        }
        if (t == EntityType.SKELETON || t == EntityType.STRAY || t == EntityType.BOGGED) {
            return new VictimSkinProfile(0xFFE2E8F0, 0xFFCBD5E1, 0xFFCBD5E1, 0xFF94A3B8, 0xFF94A3B8, "HUMANOID");
        }
        if (t == EntityType.WITHER_SKELETON) {
            return new VictimSkinProfile(0xFF1E293B, 0xFF0F172A, 0xFF1E293B, 0xFF0F172A, 0xFF0F172A, "HUMANOID");
        }
        if (t == EntityType.ZOMBIE || t == EntityType.HUSK || t == EntityType.DROWNED) {
            return new VictimSkinProfile(0xFF4D7C0F, 0xFF365314, 0xFF0284C7, 0xFF4D7C0F, 0xFF3730A3, "HUMANOID");
        }
        if (t == EntityType.SPIDER || t == EntityType.CAVE_SPIDER) {
            return new VictimSkinProfile(0xFF1E1B4B, 0xFFDC2626, 0xFF1E1B4B, 0xFF0F172A, 0xFF0F172A, "SPIDER");
        }
        if (t == EntityType.SLIME || t == EntityType.MAGMA_CUBE) {
            int c = t == EntityType.MAGMA_CUBE ? 0xFFEA580C : 0xFF4ADE80;
            return new VictimSkinProfile(c, c, c, c, c, "SLIME");
        }
        if (t == EntityType.PIG || t == EntityType.COW || t == EntityType.SHEEP || t == EntityType.WOLF) {
            int c = t == EntityType.PIG ? 0xFFF472B6 : (t == EntityType.COW ? 0xFF78350F : 0xFFF1F5F9);
            return new VictimSkinProfile(c, c, c, c, c, "QUADRUPED");
        }
        return new VictimSkinProfile(0xFF94A3B8, 0xFF64748B, 0xFF475569, 0xFF64748B, 0xFF334155, "HUMANOID");
    }

    private static int sampleAvg(NativeImage img, int sx, int sy, int w, int h, int fallback) {
        long r = 0, g = 0, b = 0, cnt = 0;
        for (int y = sy; y < Math.min(img.getHeight(), sy + h); y++) {
            for (int x = sx; x < Math.min(img.getWidth(), sx + w); x++) {
                int argb = img.getColorArgb(x, y);
                int a = (argb >>> 24) & 0xFF;
                if (a > 128) {
                    r += (argb >> 16) & 0xFF;
                    g += (argb >> 8) & 0xFF;
b += (argb & 0xFF);
cnt++;
}
}
}
if (cnt == 0) return fallback;
return 0xFF000000 | ((int) (r / cnt) << 16) | ((int) (g / cnt) << 8) | (int) (b / cnt);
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
SunVisualsClient.drawSmoothRect(ctx, x, y, size, size, Math.max(2, size / 2), withAlpha(65, accent));
int m = Math.max(2, size / 5);
ctx.fill(x + size / 2 - 1, y + m, x + size / 2 + 1, y + size - m, accent);
ctx.fill(x + m, y + size / 2 - 1, x + size - m, y + size / 2 + 1, accent);
ctx.fill(x + m + 1, y + m + 1, x + size - m - 1, y + size - m - 1, withAlpha(155, 0xFFFFFFFF));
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
public static void renderAll3D(DrawContext ctx, MinecraftClient client, SunVisualsClient.ModConfig cfg, int accent) {
if (client.player == null || client.world == null) return;
Projector proj = new Projector(client);
long now = System.currentTimeMillis();
if (cfg.jumpCircles) {
Iterator<PuddleSpot> pit = fullPuddles.iterator();
while (it.hasNext()) {
JumpRing jr = it.next();
float age = (now - jr.time) / 1000.0f;
if (age >= 1.0f) { it.remove(); continue; }
double radius = 0.25 + age * cfg.jumpCircleRadius;
int alpha = (int) ((1.0f - age) * 235);
int segs = cfg.optimizeVisuals ? 24 : 44;
for (int i = 0; i < segs; i++) {
double a1 = (Math.PI * 2 * i) / segs;
double a2 = (Math.PI * 2 * (i + 1)) / segs;
int col = withAlpha(alpha, jr.color);
drawLine3D(ctx, proj,
jr.x + Math.cos(a1) * radius, jr.y, jr.z + Math.sin(a1) * radius,
jr.x + Math.cos(a2) * radius, jr.y, jr.z + Math.sin(a2) * radius,
1, col, 1);
if (!cfg.optimizeVisuals) {
double rIn = radius * 0.82;
drawLine3D(ctx, proj,
jr.x + Math.cos(a1) * rIn, jr.y, jr.z + Math.sin(a1) * rIn,
jr.x + Math.cos(a2) * rIn, jr.y, jr.z + Math.sin(a2) * rIn,
1, withAlpha(alpha / 2, 0xFFFFFFFF), 0);
}
}
}
}
if (!fullPuddles.isEmpty()) {
Iterator pit = fullPuddles.iterator();
while (pit.hasNext()) {
PuddleSpot ps = pit.next();
float age = (now - ps.time) / 3500.0f;
if (age >= 1.0f) { pit.remove(); continue; }
float fade = age < 0.15f ? (age / 0.15f) : (1.0f - (age - 0.15f) / 0.85f);
int pAlpha = (int) (fade * 145);
double r = ps.maxRadius * Math.min(1.0f, age * 3.5f);
for (double rr = 0.08; rr <= r; rr += 0.16) {
int pts = Math.max(8, (int) (rr * 18));
for (int i = 0; i < pts; i++) {
double ang = (Math.PI * 2 * i) / pts;
int waterCol = (rr > r * 0.78) ? 0xFF7DD3FC : 0xFF0284C7;
drawVoxel3D(ctx, proj, ps.x + Math.cos(ang) * rr, ps.y, ps.z + Math.sin(ang) * rr,
1.25f, waterCol, 2, pAlpha);
}
}
double rippleR = ((now - ps.time) % 900L) / 900.0 * r;
for (int s = 0; s < 20; s++) {
double a1 = (Math.PI * 2 * s) / 20, a2 = (Math.PI * 2 * (s + 1)) / 20;
drawLine3D(ctx, proj,
ps.x + Math.cos(a1) * rippleR, ps.y + 0.01, ps.z + Math.sin(a1) * rippleR,
ps.x + Math.cos(a2) * rippleR, ps.y + 0.01, ps.z + Math.sin(a2) * rippleR,
1, withAlpha((int) (fade * 210), 0xFFE0F2FE), 0);
}
}
}
if (!snowFlakes3D.isEmpty()) {
Iterator<SnowFlake3D> sit = snowFlakes3D.iterator();
while (sit.hasNext()) {
SnowFlake3D sf = sit.next();
float age = (now - sf.birth) / 4500.0f;
if (age >= 1.0f || sf.y < client.player.getY() - 2.0) { sit.remove(); continue; }
sf.x += sf.vx + Math.sin(now * 0.002 + sf.birth) * 0.012;
sf.y += sf.vy;
sf.z += sf.vz + Math.cos(now * 0.002 + sf.birth) * 0.012;
int a = (int) ((1.0f - age) * 245);
drawVoxel3D(ctx, proj, sf.x, sf.y, sf.z, sf.size, 0xFFFFFFFF, 0, a);
}
}
if (cfg.playerTrails && trailNodes.size() > 1) {
trailNodes.removeIf(n -> now - n.time > (long) (cfg.trailLength * 1000L));
int ribbonLayers = cfg.optimizeVisuals ? 3 : 6;
for (int i = 1; i < trailNodes.size(); i++) {
TrailNode n1 = trailNodes.get(i - 1);
TrailNode n2 = trailNodes.get(i);
float ratio = i / (float) trailNodes.size();
int baseAlpha = (int) (ratio * 235);
for (int layer = 0; layer < ribbonLayers; layer++) {
double hOff = layer * 0.14;
float layerFade = 1.0f - (layer / (float) ribbonLayers) * 0.55f;
int a = (int) (baseAlpha * layerFade);
int col = (layer == 0 || layer == ribbonLayers - 1)
? withAlpha(a, 0xFFFFFFFF)
: withAlpha(a, blendColor(n2.color, 0xFFFFFFFF, layer * 0.12f));
drawLine3D(ctx, proj, n1.x, n1.y + hOff, n1.z, n2.x, n2.y + hOff, n2.z, 2, col, layer == 1 ? 2 : 1);
}
if (!cfg.optimizeVisuals && i % 2 == 0) {
double sparkY = n2.y + 0.15 + Math.sin(now * 0.01 + i) * 0.35;
drawVoxel3D(ctx, proj, n2.x, sparkY, n2.z, 0.55f * ratio, n2.color, 0, baseAlpha);
}
}
}
if (cfg.chinaHat && !client.options.getPerspective().isFirstPerson()) {
renderChinaHat3D(ctx, proj, client.player, now, accent, cfg.optimizeVisuals);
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
LivingEntity t = SunVisualsClient.currentTarget;
double tx = MathHelper.lerp(0.5, t.lastRenderX, t.getX());
double ty = MathHelper.lerp(0.5, t.lastRenderY, t.getY()) + 0.06;
double tz = MathHelper.lerp(0.5, t.lastRenderZ, t.getZ());
double rad = Math.max(0.55, t.getWidth() * 0.85);
double rot = now / 450.0;
int segs = cfg.optimizeVisuals ? 20 : 36;
for (int i = 0; i < segs; i++) {
double a1 = rot + (Math.PI * 2 * i) / segs;
double a2 = rot + (Math.PI * 2 * (i + 1)) / segs;
drawLine3D(ctx, proj,
tx + Math.cos(a1) * rad, ty, tz + Math.sin(a1) * rad,
tx + Math.cos(a2) * rad, ty, tz + Math.sin(a2) * rad,
1, withAlpha(220, accent), 1);
if (i % 3 == 0) {
drawVoxel3D(ctx, proj, tx + Math.cos(a1) * (rad * 1.15), ty + 0.04, tz + Math.sin(a1) * (rad * 1.15), 0.6f, 0xFFFFFFFF, 0, 210);
}
}
}
renderKillEffects3D(ctx, proj, now, cfg.optimizeVisuals, cfg.killEffectScale);
}
private static void renderOrbitRings3D(DrawContext ctx, Projector proj, PlayerEntity p, long now, int accent, boolean opt) {
double px = MathHelper.lerp(0.5, p.lastRenderX, p.getX());
double py = MathHelper.lerp(0.5, p.lastRenderY, p.getY()) + (p.isGliding() ? 0.35 : 0.95);
double pz = MathHelper.lerp(0.5, p.lastRenderZ, p.getZ());
int pts = opt ? 16 : 28;
double t = now / 650.0;
for (int i = 0; i < pts; i++) {
double ang = t + (Math.PI * 2 * i) / pts;
double ox = px + Math.cos(ang) * 0.72;
double oy = py + Math.sin(ang * 2.0) * 0.35;
double oz = pz + Math.sin(ang) * 0.72;
if (!isOccludedByPlayer(proj, ox, oy, oz, px, py - 0.5, pz, 1.0f, p.isGliding())) {
drawVoxel3D(ctx, proj, ox, oy, oz, 0.55f, (i % 3 == 0) ? 0xFFFFFFFF : accent, 0, 200);
}
}
}
private static void renderChinaHat3D(DrawContext ctx, Projector proj, PlayerEntity p, long now, int accent, boolean opt) {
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
int segs = opt ? 20 : 36;
double rotOff = (now % 4000L) / 4000.0 * Math.PI * 2;
for (int i = 0; i < segs; i++) {
double a1 = rotOff + (Math.PI * 2 * i) / segs;
double a2 = rotOff + (Math.PI * 2 * (i + 1)) / segs;
double x1 = hatX + Math.cos(a1) * 0.56, z1 = hatZ + Math.sin(a1) * 0.56;
double x2 = hatX + Math.cos(a2) * 0.56, z2 = hatZ + Math.sin(a2) * 0.56;
drawLine3D(ctx, proj, x1, hatY, z1, x2, hatY, z2, 1, withAlpha(220, accent), 1);
drawLine3D(ctx, proj, x1, hatY, z1, hatX, hatY + 0.28, hatZ, 1, withAlpha(120, accent), 0);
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
    private static void drawVictimModel3D(DrawContext ctx, Projector proj, KillAnim ka,
                                          double offX, double offY, double offZ,
                                          float scale, float tiltBack, int overrideCol, int alpha) {
        if (alpha <= 5 || scale <= 0.03f) return;
        float h = Math.max(1.2f, ka.height) * scale;
        float yawRad = (float) Math.toRadians(ka.yaw);
        double fwdX = -Math.sin(yawRad);
        double fwdZ = Math.cos(yawRad);
        double rightX = Math.cos(yawRad);
        double rightZ = Math.sin(yawRad);

        VictimSkinProfile p = ka.profile;
        int headCol = overrideCol != 0 ? overrideCol : p.headCol;
        int hairCol = overrideCol != 0 ? blendColor(overrideCol, 0xFF000000, 0.35f) : p.hairCol;
        int torsoCol = overrideCol != 0 ? overrideCol : p.torsoCol;
        int armCol = overrideCol != 0 ? overrideCol : p.armCol;
        int legCol = overrideCol != 0 ? blendColor(overrideCol, 0xFF0F172A, 0.35f) : p.legCol;

        double bx = ka.x + offX;
        double by = ka.y + offY;
        double bz = ka.z + offZ;

        switch (p.mobShape) {
            case "CREEPER" -> {
                for (int legZ : new int[]{-1, 1}) {
                    for (int legX : new int[]{-1, 1}) {
                        for (int s = 0; s < 3; s++) {
                            double ly = by + (s / 3.0) * (h * 0.25);
                            double lx = bx + rightX * (legX * 0.13 * scale) + fwdX * (legZ * 0.14 * scale);
                            double lz = bz + rightZ * (legX * 0.13 * scale) + fwdZ * (legZ * 0.14 * scale);
                            drawVoxel3D(ctx, proj, lx, ly, lz, 1.35f * scale, legCol, 1, alpha);
                        }
                    }
                }
                for (int s = 0; s < 5; s++) {
                    double t = s / 5.0;
                    double ty = by + h * 0.25 + t * (h * 0.45);
                    double backShift = tiltBack * (t * 0.5);
                    for (int w = -1; w <= 1; w++) {
                        drawVoxel3D(ctx, proj, bx + rightX * (w * 0.11 * scale) - fwdX * backShift, ty,
                                bz + rightZ * (w * 0.11 * scale) - fwdZ * backShift, 1.35f * scale, torsoCol, 1, alpha);
                    }
                }
                double hy = by + h * 0.78;
                double hx = bx - fwdX * (tiltBack * 0.75);
                double hz = bz - fwdZ * (tiltBack * 0.75);
                for (int gx = -1; gx <= 1; gx++) {
                    for (int gy = 0; gy <= 1; gy++) {
                        for (int gz = -1; gz <= 1; gz++) {
                            drawVoxel3D(ctx, proj, hx + rightX * gx * 0.11 * scale + fwdX * gz * 0.11 * scale,
                                    hy + gy * 0.15 * scale, hz + rightZ * gx * 0.11 * scale + fwdZ * gz * 0.11 * scale,
                                    1.4f * scale, headCol, 1, alpha);
                        }
                    }
                }
                for (int eye : new int[]{-1, 1}) {
                    drawVoxel3D(ctx, proj, hx + rightX * eye * 0.08 * scale + fwdX * 0.18 * scale,
                            hy + 0.09 * scale, hz + rightZ * eye * 0.08 * scale + fwdZ * 0.18 * scale,
                            0.55f * scale, 0xFF050505, 1, alpha);
                }
            }
            case "SPIDER" -> {
                for (int gx = -2; gx <= 2; gx++) {
                    for (int gz = -2; gz <= 2; gz++) {
                        drawVoxel3D(ctx, proj, bx + rightX * gx * 0.14 * scale + fwdX * gz * 0.16 * scale,
                                by + 0.28 * scale, bz + rightZ * gx * 0.14 * scale + fwdZ * gz * 0.16 * scale,
                                1.45f * scale, torsoCol, 1, alpha);
                    }
                }
                for (int side : new int[]{-1, 1}) {
                    for (int l = -2; l <= 1; l++) {
                        for (int seg = 1; seg <= 3; seg++) {
                            double lx = bx + rightX * side * (0.25 + seg * 0.16) * scale + fwdX * (l * 0.16 * scale);
                            double ly = by + (0.36 - seg * 0.09) * scale;
                            double lz = bz + rightZ * side * (0.25 + seg * 0.16) * scale + fwdZ * (l * 0.16 * scale);
                            drawVoxel3D(ctx, proj, lx, ly, lz, 0.9f * scale, legCol, 1, alpha);
                        }
                    }
                }
            }
            case "QUADRUPED" -> {
                for (int legZ : new int[]{-1, 1}) {
                    for (int legX : new int[]{-1, 1}) {
                        for (int s = 0; s < 3; s++) {
                            drawVoxel3D(ctx, proj, bx + rightX * legX * 0.16 * scale + fwdX * legZ * 0.28 * scale,
                                    by + s * 0.13 * scale, bz + rightZ * legX * 0.16 * scale + fwdZ * legZ * 0.28 * scale,
                                    1.2f * scale, legCol, 1, alpha);
                        }
                    }
                }
                for (int gz = -2; gz <= 2; gz++) {
                    for (int gx = -1; gx <= 1; gx++) {
                        drawVoxel3D(ctx, proj, bx + rightX * gx * 0.15 * scale + fwdX * gz * 0.16 * scale,
                                by + 0.48 * scale, bz + rightZ * gx * 0.15 * scale + fwdZ * gz * 0.16 * scale,
                                1.55f * scale, torsoCol, 1, alpha);
                    }
                }
                drawVoxel3D(ctx, proj, bx + fwdX * 0.45 * scale, by + 0.56 * scale, bz + fwdZ * 0.45 * scale, 1.85f * scale, headCol, 1, alpha);
            }
            case "SLIME" -> {
                double rad = Math.max(0.32, ka.width * 0.46) * scale;
                for (double yStep = 0.08; yStep < h; yStep += 0.14 * scale) {
                    for (double gx = -rad; gx <= rad; gx += 0.16 * scale) {
                        for (double gz = -rad; gz <= rad; gz += 0.16 * scale) {
                            drawVoxel3D(ctx, proj, bx + gx, by + yStep, bz + gz, 1.45f * scale, torsoCol, 2, (int) (alpha * 0.78f));
                        }
                    }
                }
            }
            default -> {
                boolean isEnder = "ENDERMAN".equals(p.mobShape);
                float limbThick = isEnder ? 0.78f : 1.25f;
                for (int side : new int[]{-1, 1}) {
                    for (int s = 0; s < 5; s++) {
                        double t = s / 5.0;
                        double ly = by + t * (h * 0.40);
                        double backShift = tiltBack * (t * 0.35);
                        double lx = bx + rightX * (side * 0.11 * scale) - fwdX * backShift;
                        double lz = bz + rightZ * (side * 0.11 * scale) - fwdZ * backShift;
                        drawVoxel3D(ctx, proj, lx, ly, lz, limbThick * scale, legCol, 1, alpha);
                    }
                }
                for (int s = 0; s < 5; s++) {
                    double t = s / 5.0;
                    double ty = by + h * 0.40 + t * (h * 0.35);
                    double backShift = tiltBack * (0.35 + t * 0.45);
                    for (int w = -1; w <= 1; w++) {
                        for (int d = -1; d <= 1; d += 2) {
                            double tx = bx + rightX * (w * 0.11 * scale) + fwdX * (d * 0.06 * scale - backShift);
                            double tz = bz + rightZ * (w * 0.11 * scale) + fwdZ * (d * 0.06 * scale - backShift);
                            drawVoxel3D(ctx, proj, tx, ty, tz, 1.3f * scale, torsoCol, 1, alpha);
                        }
                    }
                }
                for (int side : new int[]{-1, 1}) {
                    for (int s = 0; s < 5; s++) {
                        double t = s / 5.0;
                        double ay = by + h * 0.73 - t * (h * 0.35);
                        double backShift = tiltBack * (0.75 - t * 0.25);
                        double ax = bx + rightX * (side * 0.29 * scale) - fwdX * backShift;
                        double az = bz + rightZ * (side * 0.29 * scale) - fwdZ * backShift;
                        drawVoxel3D(ctx, proj, ax, ay, az, limbThick * scale, armCol, 1, alpha);
                    }
                }
                double hy = by + h * 0.84;
                double headBack = tiltBack * 0.90;
                double hx = bx - fwdX * headBack;
                double hz = bz - fwdZ * headBack;
                for (int gx = -1; gx <= 1; gx++) {
                    for (int gy = 0; gy <= 1; gy++) {
                        for (int gz = -1; gz <= 1; gz++) {
                            double vx = hx + rightX * (gx * 0.10 * scale) + fwdX * (gz * 0.10 * scale);
                            double vy = hy + gy * 0.14 * scale;
                            double vz = hz + rightZ * (gx * 0.10 * scale) + fwdZ * (gz * 0.10 * scale);
                            drawVoxel3D(ctx, proj, vx, vy, vz, 1.35f * scale, gy == 1 ? hairCol : headCol, 1, alpha);
                        }
                    }
                }
                int eyeOuter = isEnder ? 0xFFD8B4FE : 0xFFFFFFFF;
                int eyeInner = isEnder ? 0xFF9333EA : 0xFF0F172A;
                for (int eye : new int[]{-1, 1}) {
                    double ex = hx + rightX * (eye * 0.08 * scale) + fwdX * (0.17 * scale);
                    double ez = hz + rightZ * (eye * 0.08 * scale) + fwdZ * (0.17 * scale);
                    drawVoxel3D(ctx, proj, ex, hy + 0.06 * scale, ez, 0.58f * scale, eyeOuter, 1, alpha);
                    drawVoxel3D(ctx, proj, ex + fwdX * 0.02 * scale, hy + 0.06 * scale, ez + fwdZ * 0.02 * scale, 0.36f * scale, eyeInner, 1, alpha);
                }
            }
        }
    }

    private static void drawRealChainLink3D(DrawContext ctx, Projector proj, double cx, double cy, double cz,
                                            double dirX, double dirY, double dirZ, double perpX, double perpY, double perpZ,
float scale, int col, int alpha) {
double len = 0.075 * scale;
double wid = 0.042 * scale;
int segs = 10;
for (int i = 0; i < segs; i++) {
double a1 = (Math.PI * 2 * i) / segs;
double a2 = (Math.PI * 2 * (i + 1)) / segs;
double x1 = cx + dirX * (Math.cos(a1) * len) + perpX * (Math.sin(a1) * wid);
double y1 = cy + dirY * (Math.cos(a1) * len) + perpY * (Math.sin(a1) * wid);
double z1 = cz + dirZ * (Math.cos(a1) * len) + perpZ * (Math.sin(a1) * wid);
double x2 = cx + dirX * (Math.cos(a2) * len) + perpX * (Math.sin(a2) * wid);
double y2 = cy + dirY * (Math.cos(a2) * len) + perpY * (Math.sin(a2) * wid);
double z2 = cz + dirZ * (Math.cos(a2) * len) + perpZ * (Math.sin(a2) * wid);
int linkShade = (i % 2 == 0) ? col : blendColor(col, 0xFFFFFFFF, 0.32f);
drawLine3D(ctx, proj, x1, y1, z1, x2, y2, z2, 1, withAlpha(alpha, linkShade), 1);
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
private static void renderKillEffects3D(DrawContext ctx, Projector proj, long now, boolean opt, float kScale) {
Iterator<KillAnim> it = killAnims.iterator();
while (it.hasNext()) {
KillAnim ka = it.next();
float age = (now - ka.time) / 3100.0f;
if (age >= 1.0f) { it.remove(); continue; }
double x = ka.x, y = ka.y, z = ka.z;
float h = Math.max(1.5f, ka.height) * kScale;
int col = ka.color;
int alpha = (int) ((1.0f - age) * 255);
switch (ka.type) {
case 1 -> {
double targetY = y + h * 0.60;
double flight = Math.min(1.0, age / 0.22);
double startX = ka.srcX, startY = ka.srcY + 1.45, startZ = ka.srcZ;
double dx = x - startX, dy = targetY - startY, dz = z - startZ;
double len = Math.max(0.01, Math.sqrt(dx * dx + dy * dy + dz * dz));
double nx = dx / len, ny = dy / len, nz = dz / len;
double rx = -nz, rz = nx;
double ux = -nx * ny, uy = nx * nx + nz * nz, uz = -nz * ny;
double uLen = Math.max(0.01, Math.sqrt(ux * ux + uy * uy + uz * uz));
ux /= uLen; uy /= uLen; uz /= uLen;
float hitKick = flight >= 1.0 ? Math.min(0.45f, (age - 0.22f) * 1.6f) : 0.0f;
drawVictimModel3D(ctx, proj, ka, nx * hitKick * 0.4, 0.0, nz * hitKick * 0.4, kScale, hitKick, 0, alpha);
double tipX = MathHelper.lerp(flight, startX, x);
double tipY = MathHelper.lerp(flight, startY, targetY) + Math.sin(flight * Math.PI) * 0.45;
double tipZ = MathHelper.lerp(flight, startZ, z);
if (flight >= 1.0) {
tipX += nx * 0.95 * kScale;
tipY += ny * 0.95 * kScale;
tipZ += nz * 0.95 * kScale;
}
double shaftLen = 2.85 * kScale;
int segs = opt ? 26 : 42;
for (int s = 0; s <= segs; s++) {
double t = s / (double) segs;
double sx = tipX - nx * (t * shaftLen);
double sy = tipY - ny * (t * shaftLen);
double sz = tipZ - nz * (t * shaftLen);
if (t < 0.24) {
float bladeR = (float) (0.65 + (t / 0.24) * 1.65) * kScale;
drawVoxel3D(ctx, proj, sx, sy, sz, bladeR, 0xFFE2E8F0, 1, alpha);
drawVoxel3D(ctx, proj, sx + rx * 0.06 * kScale, sy, sz + rz * 0.06 * kScale, bladeR * 0.7f, 0xFFFFFFFF, 1, alpha);
} else if (t >= 0.24 && t <= 0.29) {
for (int g = -2; g <= 2; g++) {
double gOff = g * 0.09 * kScale;
drawVoxel3D(ctx, proj, sx + rx * gOff, sy, sz + rz * gOff, 1.15f * kScale, 0xFFFACC15, 1, alpha);
drawVoxel3D(ctx, proj, sx + ux * gOff, sy + uy * gOff, sz + uz * gOff, 1.15f * kScale, 0xFFFACC15, 1, alpha);
}
} else {
int woodCol = (s % 3 == 0) ? 0xFF78350F : 0xFF451A03;
drawVoxel3D(ctx, proj, sx, sy, sz, 1.1f * kScale, woodCol, 1, alpha);
}
}
if (flight >= 1.0) {
float bAge = (age - 0.22f) / 0.78f;
int drops = opt ? 40 : 75;
for (int i = 0; i < drops; i++) {
double spreadA = i * 2.39996;
double spreadR = bAge * (0.4 + (i % 7) * 0.32) * kScale;
double bx = x + nx * (bAge * 2.7 * kScale) + Math.cos(spreadA) * spreadR;
double by = targetY + Math.sin(spreadA) * spreadR - bAge * bAge * 1.45 * kScale;
double bz = z + nz * (bAge * 2.7 * kScale) + Math.sin(spreadA) * spreadR;
drawVoxel3D(ctx, proj, bx, Math.max(y + 0.03, by), bz,
1.25f * kScale, (i % 3 == 0) ? 0xFF7F1D1D : 0xFFEF4444, 0, alpha);
}
}
}
case 2 -> {
double bhY = y + h * 0.85;
float bhScale = (age < 0.82f ? Math.min(1.0f, age * 2.8f) : (1.0f - (age - 0.82f) * 5.5f)) * kScale;
drawVoxel3D(ctx, proj, x, bhY, z, 5.2f * bhScale, 0xFF020204, 0, 255);
drawVoxel3D(ctx, proj, x, bhY, z, 6.4f * bhScale, col, 2, 200);
float pullProg = Math.min(1.0f, age / 0.78f);
float vicScale = Math.max(0.0f, (1.0f - pullProg * 0.92f)) * kScale;
double spinAng = pullProg * Math.PI * 5.0;
double orbitR = (1.0f - pullProg) * 0.45 * kScale;
double vicOffY = pullProg * (h * 0.65);
drawVictimModel3D(ctx, proj, ka, Math.cos(spinAng) * orbitR, vicOffY, Math.sin(spinAng) * orbitR,
vicScale, pullProg * 0.6f, 0, (int) ((1.0f - pullProg) * 255));
int pts = opt ? 50 : 95;
for (int i = 0; i < pts; i++) {
double pull = 1.0 - ((age * 1.55 + (i % 11) * 0.085) % 1.0);
double rad = pull * 3.5 * bhScale;
double ang = i * 1.7 + now * 0.011 + (1.0 - pull) * 7.5;
double py = bhY + (pull - 0.5) * 1.45 * Math.sin(i);
drawVoxel3D(ctx, proj, x + Math.cos(ang) * rad, py, z + Math.sin(ang) * rad,
1.15f * kScale, (i % 3 == 0) ? 0xFFFFFFFF : ((i % 2 == 0) ? col : 0xFFA855F7), 0, alpha);
}
}
case 3 -> {
if (age < 0.30f) {
double topY = y + 12.5 * kScale;
for (int bolt = 0; bolt < 4; bolt++) {
double curX = x + Math.cos(bolt * 1.57) * 0.4, curZ = z + Math.sin(bolt * 1.57) * 0.4;
for (int s = 0; s < 10; s++) {
double ny = MathHelper.lerp((s + 1) / 10.0, topY, y + h * 0.45);
double nx = x + Math.sin(s * 2.7 + ka.time + bolt * 1.3) * 0.85 * kScale;
double nz = z + Math.cos(s * 2.3 + ka.time + bolt * 1.3) * 0.85 * kScale;
drawLine3D(ctx, proj, curX, MathHelper.lerp(s / 10.0, topY, y + h * 0.45), curZ,
nx, ny, nz, 3, bolt % 2 == 0 ? 0xFFFFFFFF : 0xFFFEF08A, bolt == 0 ? 2 : 1);
curX = nx; curZ = nz;
}
}
}
if (age < 0.60f) {
float burnFade = 1.0f - (age / 0.60f);
int burnCol = age < 0.25f ? 0xFFFEF08A : 0xFF1E293B;
drawVictimModel3D(ctx, proj, ka, 0, 0, 0, kScale * (0.6f + burnFade * 0.4f), 0.15f, burnCol, (int) (burnFade * 240));
}
int ashCount = opt ? 45 : 85;
for (int i = 0; i < ashCount; i++) {
double baseH = (i / (double) ashCount) * h;
double drift = age * (0.75 + (i % 6) * 0.48) * kScale;
double swirl = age * 3.8 + i;
double ax = x + Math.cos(swirl) * (0.25 + drift);
double ay = y + baseH + age * 1.85 * kScale;
double az = z + Math.sin(swirl) * (0.25 + drift);
int ashCol = age < 0.25f ? ((i % 2 == 0) ? 0xFFF97316 : 0xFFFACC15) : ((i % 3 == 0) ? 0xFF0F172A : 0xFF475569);
drawVoxel3D(ctx, proj, ax, ay, az, 1.15f * kScale, ashCol, 0, alpha);
}
}
case 6 -> {
drawVictimModel3D(ctx, proj, ka, 0, 0, 0, kScale, 0, age > 0.30f ? 0xFFBAE6FD : 0, alpha);
double fall = Math.min(1.0f, age / 0.28f);
double cageBaseY = y + (1.0 - fall) * 7.5 * kScale;
double cageH = h * 1.22;
double r = 0.72 * kScale;
int bars = 14;
for (int b = 0; b < bars; b++) {
double ang = (Math.PI * 2 * b) / bars;
double bx = x + Math.cos(ang) * r;
double bz = z + Math.sin(ang) * r;
drawLine3D(ctx, proj, bx, cageBaseY, bz, bx, cageBaseY + cageH, bz, 10, withAlpha(alpha, 0xFF38BDF8), 1);
}
for (double ringY : new double[]{0.02, cageH}) {
for (int s = 0; s < 28; s++) {
double a1 = (Math.PI * 2 * s) / 28, a2 = (Math.PI * 2 * (s + 1)) / 28;
drawLine3D(ctx, proj, x + Math.cos(a1) * r, cageBaseY + ringY, z + Math.sin(a1) * r,
x + Math.cos(a2) * r, cageBaseY + ringY, z + Math.sin(a2) * r, 1, withAlpha(alpha, 0xFF7DD3FC), 2);
}
}
if (age >= 0.28f) {
float freeze = Math.min(1.0f, (age - 0.28f) / 0.35f);
double maxIceY = y + cageH * freeze;
for (double iy = y + 0.08; iy <= maxIceY; iy += 0.16 * kScale) {
for (int c = 0; c < 14; c++) {
double ang = (Math.PI * 2 * c) / 14.0 + iy;
double ir = r * 0.85;
drawVoxel3D(ctx, proj, x + Math.cos(ang) * ir, iy, z + Math.sin(ang) * ir,
1.85f * kScale, (c % 2 == 0) ? 0xFF7DD3FC : 0xFFE0F2FE, 2, (int) (alpha * 0.78f));
}
}
}
}
case 7 -> {
double beamH = 16.0 * kScale;
if (age < 0.20f) {
drawVictimModel3D(ctx, proj, ka, 0, 0, 0, kScale, 0, 0, 255);
drawLine3D(ctx, proj, x, y, z, x, y + beamH, z, 20, withAlpha(220, 0xFFEF4444), 1);
} else {
float bAge = (age - 0.20f) / 0.80f;
if (bAge < 0.65f) {
float burnProg = bAge / 0.65f;
int burnCol = burnProg < 0.4f ? 0xFFFFFFFF : 0xFFF97316;
drawVictimModel3D(ctx, proj, ka, 0, 0, 0, kScale * (1.0f - burnProg * 0.6f), 0.2f, burnCol, (int) ((1.0f - burnProg) * 255));
}
float width = (1.0f - bAge) * 2.5f * kScale;
drawLine3D(ctx, proj, x, y, z, x, y + beamH, z, 36, withAlpha(alpha, 0xFFFFFFFF), 4);
for (int ring = 0; ring < 12; ring++) {
double ry = y + ((bAge * 14.0 + ring * 1.3) % beamH);
drawVoxel3D(ctx, proj, x, ry, z, 3.6f * width, col, 0, alpha);
}
}
}
case 8 -> {
double lift = Math.sin(age * Math.PI) * 1.8 * kScale;
double spin = age * 14.0;
double radOff = age * 0.55 * kScale;
drawVictimModel3D(ctx, proj, ka, Math.cos(spin) * radOff, lift, Math.sin(spin) * radOff,
kScale * (1.0f - age * 0.3f), age * 0.45f, 0, alpha);
int pts = opt ? 55 : 105;
for (int i = 0; i < pts; i++) {
double t = i / (double) pts;
double ang = t * Math.PI * 12 + age * 15.0;
double rad = (0.28 + t * 2.25) * kScale;
double py = y + t * 4.0 * kScale;
int bloodCol = (i % 3 == 0) ? 0xFF450A0A : ((i % 2 == 0) ? 0xFF991B1B : 0xFFDC2626);
drawVoxel3D(ctx, proj, x + Math.cos(ang) * rad, py, z + Math.sin(ang) * rad, 1.35f * kScale, bloodCol, 0, alpha);
}
}
case 10 -> {
double portalR = Math.min(1.0f, age * 4.5f) * 1.45 * kScale;
int pSegs = opt ? 24 : 40;
for (int s = 0; s < pSegs; s++) {
double a1 = (Math.PI * 2 * s) / pSegs + now * 0.004;
double a2 = (Math.PI * 2 * (s + 1)) / pSegs + now * 0.004;
drawLine3D(ctx, proj, x + Math.cos(a1) * portalR, y + 0.04, z + Math.sin(a1) * portalR,
x + Math.cos(a2) * portalR, y + 0.04, z + Math.sin(a2) * portalR, 1, withAlpha(alpha, 0xFF9333EA), 2);
}
float dragProgress = age < 0.35f ? 0.0f : ((age - 0.35f) / 0.65f);
double sinkY = dragProgress * (h + 0.25);
if (dragProgress < 0.95f) {
drawVictimModel3D(ctx, proj, ka, 0, -sinkY, 0, kScale, dragProgress * 0.35f, 0, (int) ((1.0f - dragProgress) * 255));
}
int chains = 6;
double reach = Math.min(1.0f, age / 0.32f);
for (int c = 0; c < chains; c++) {
double baseAng = (Math.PI * 2 * c) / chains;
double attachH = Math.max(0.05, (0.35 + (c % 3) * 0.42) * h - sinkY);
int links = opt ? 12 : 18;
for (int l = 0; l <= links; l++) {
double t = (l / (double) links) * reach;
double wrapAng = baseAng + t * 2.2 + (age * 2.0);
double curR = MathHelper.lerp(t, 1.25 * kScale, 0.30 * kScale);
double lx = x + Math.cos(wrapAng) * curR;
double ly = MathHelper.lerp(t, y + 0.04, y + attachH);
double lz = z + Math.sin(wrapAng) * curR;
double tangentX = -Math.sin(wrapAng);
double tangentZ = Math.cos(wrapAng);
double perpX = (l % 2 == 0) ? Math.cos(wrapAng) : 0.0;
double perpY = (l % 2 == 0) ? 0.0 : 1.0;
double perpZ = (l % 2 == 0) ? Math.sin(wrapAng) : 0.0;
int linkCol = (l % 2 == 0) ? 0xFFA855F7 : 0xFF475569;
drawRealChainLink3D(ctx, proj, lx, ly, lz, tangentX, 0.35, tangentZ, perpX, perpY, perpZ, kScale, linkCol, alpha);
}
}
}
case 11 -> {
float sinkProg = Math.min(1.0f, age / 0.30f);
if (sinkProg < 1.0f) {
drawVictimModel3D(ctx, proj, ka, 0, -sinkProg * h, 0, kScale, 0, 0, (int) ((1.0f - sinkProg) * 240));
}
float grow = Math.min(1.0f, age / 0.55f);
double treeH = grow * 2.95 * kScale;
int trunkSegs = opt ? 16 : 26;
for (int s = 0; s <= trunkSegs; s++) {
double t = s / (double) trunkSegs;
double tx = x + Math.sin(t * 2.2) * 0.18 * kScale;
double ty = y + t * treeH;
double tz = z + Math.cos(t * 1.8) * 0.12 * kScale;
float thick = (float) (1.85 - t * 0.75) * kScale;
drawVoxel3D(ctx, proj, tx, ty, tz, thick, 0xFF4A2511, 1, alpha);
}
if (grow > 0.45f) {
float bloom = Math.min(1.0f, (grow - 0.45f) / 0.55f);
double crownY = y + treeH;
for (int b = 0; b < 4; b++) {
double bAng = (Math.PI * 2 * b) / 4.0 + 0.4;
for (int bs = 1; bs <= 7; bs++) {
double bt = (bs / 7.0) * bloom;
double bx = x + Math.cos(bAng) * bt * 1.15 * kScale;
double by = crownY - 0.35 * kScale + bt * 0.55 * kScale;
double bz = z + Math.sin(bAng) * bt * 1.15 * kScale;
drawVoxel3D(ctx, proj, bx, by, bz, 1.05f * kScale, 0xFF5C2E16, 1, alpha);
}
}
int leaves = opt ? 48 : 85;
for (int i = 0; i < leaves; i++) {
double phi = Math.acos(1 - 2 * ((i + 0.5) / leaves));
double theta = Math.PI * (1 + Math.sqrt(5)) * i;
double rX = Math.sin(phi) * Math.cos(theta) * 1.45 * bloom * kScale;
double rY = Math.cos(phi) * 0.72 * bloom * kScale + 0.25 * kScale;
double rZ = Math.sin(phi) * Math.sin(theta) * 1.45 * bloom * kScale;
int leafCol = (i % 3 == 0) ? 0xFFF472B6 : ((i % 2 == 0) ? 0xFFF9A8D4 : 0xFFFCE7F3);
drawVoxel3D(ctx, proj, x + rX, crownY + rY, z + rZ, 1.55f * bloom * kScale, leafCol, 0, alpha);
}
int petals = opt ? 25 : 48;
for (int p = 0; p < petals; p++) {
double fall = ((age * 1.6 + p * 0.13) % 1.0);
double pAng = p * 2.1 + age * 4.0;
double pRad = (0.4 + (p % 5) * 0.32) * kScale;
double px = x + Math.cos(pAng) * pRad;
double py = crownY + 0.3 * kScale - fall * (treeH + 0.2);
double pz = z + Math.sin(pAng) * pRad;
drawVoxel3D(ctx, proj, px, Math.max(y + 0.04, py), pz, 0.85f * kScale, 0xFFF472B6, 0, alpha);
}
}
}
default -> {
double lift = (ka.type == 5) ? age * 3.0 * kScale : 0.0;
drawVictimModel3D(ctx, proj, ka, 0, lift, 0, kScale * (1.0f - age * 0.35f), age * 0.4f, 0, alpha);
int pts = opt ? 42 : 78;
double rad = (0.45 + age * 3.0) * kScale;
for (int i = 0; i < pts; i++) {
double ang = (Math.PI * 2 * i) / pts + age * 5.0;
double py = y + 0.15 + ((ka.type % 2 == 0) ? age * 3.2 * kScale : Math.sin(age * Math.PI) * 2.1 * kScale);
drawVoxel3D(ctx, proj, x + Math.cos(ang) * rad, py, z + Math.sin(ang) * rad,
1.35f * kScale, (i % 3 == 0) ? 0xFFFFFFFF : col, 0, alpha);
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
