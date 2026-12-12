package com.sunvisuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Iterator;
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
            "Воксель HD", "Гладкий Шейдер", "Голограмма", "Неон Контур"
    };

    public static final String[] KILL_EFFECT_NAMES = {
            "Выкл",
            "1. Пронзание Копьём + Кровь",
            "2. Чёрная Дыра (Сингулярность)",
            "3. Гром + Превращение в Пепел",
            "4. Взрыв Сверхновой",
            "5. Вознесение Души",
            "6. Ледяная Клетка и Шипы",
            "7. Орбитальный Луч",
            "8. Кровавый Торнадо",
            "9. Метеоритный Удар",
            "10. Цепи Бездны",
            "11. Цветение Сакуры",
            "12. Разлом Измерения",
            "13. Пирамида Света",
            "14. Кибер-Дезинтеграция"
    };

    public static class JumpRing {
        public final double x, y, z;
        public final long time;
        public final int color;
        public JumpRing(double x, double y, double z, long time, int color) {
            this.x = x; this.y = y; this.z = z; this.time = time; this.color = color;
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
        public final float height, yaw;
        public final int type;
        public final long time;
        public final int color;
        public KillAnim(double x, double y, double z, double srcX, double srcY, double srcZ, float height, float yaw, int type, long time, int color) {
            this.x = x; this.y = y; this.z = z;
            this.srcX = srcX; this.srcY = srcY; this.srcZ = srcZ;
            this.height = height; this.yaw = yaw;
            this.type = type; this.time = time; this.color = color;
        }
    }

    public static final List<JumpRing> jumpRings = new ArrayList<>();
    public static final List<TrailNode> trailNodes = new ArrayList<>();
    public static final List<KillAnim> killAnims = new ArrayList<>();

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
            return new int[]{sx, sy, (int) Math.max(1, scale * 0.065f)};
        }

        float getDepth(double wx, double wy, double wz) {
            Vector3f rel = new Vector3f((float) (wx - camPos.x), (float) (wy - camPos.y), (float) (wz - camPos.z));
            rel.rotate(invRot);
            return -rel.z;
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
        SunVisualsClient.drawSmoothRect(ctx, x, y, size, size, Math.max(2, size / 3), withAlpha(65, accent));
        int m = Math.max(2, size / 5);
        ctx.fill(x + size / 2 - 1, y + m, x + size / 2 + 1, y + size - m, accent);
        ctx.fill(x + m, y + size / 2 - 1, x + size - m, y + size / 2 + 1, accent);
        ctx.fill(x + m + 1, y + m + 1, x + size - m - 1, y + size - m - 1, withAlpha(155, 0xFFFFFFFF));
    }

    private static boolean isOccludedByPlayer(Projector proj, double wx, double wy, double wz, double px, double py, double pz, float sc) {
        float voxDepth = proj.getDepth(wx, wy, wz);
        float bodyDepth = proj.getDepth(px, py + 0.85, pz);
        if (voxDepth > bodyDepth + 0.08f) {
            double dx = wx - px;
            double dz = wz - pz;
            double distXZ = Math.sqrt(dx * dx + dz * dz);
            if (distXZ < 0.36 * sc && wy >= py + 0.05 && wy <= py + 1.52) {
                return true;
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
            return;
        }

        if (texStyle == 1 || texStyle == 2) {
            int glowA = texStyle == 2 ? alpha / 3 : alpha / 4;
            ctx.fill(sx - r - 1, sy - r - 1, sx + r + 1, sy + r + 1, withAlpha(glowA, mainCol));
        }

        ctx.fill(sx - r, sy - r, sx + r, sy + r, withAlpha(alpha, mainCol));
        if (r >= 2 && texStyle == 0) {
            int hi = blendColor(mainCol, 0xFFFFFFFF, 0.35f);
            int sh = blendColor(mainCol, 0xFF000000, 0.35f);
            ctx.fill(sx - r, sy - r, sx + r, sy - r + 1, withAlpha(alpha, hi));
            ctx.fill(sx - r, sy + r - 1, sx + r, sy + r, withAlpha(alpha, sh));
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
        int r1 = (c1 >> 16) & 0xFF, g1 = (c1 >> 8) & 0xFF, b1 = c1 & 0xFF;
        int r2 = (c2 >> 16) & 0xFF, g2 = (c2 >> 8) & 0xFF, b2 = c2 & 0xFF;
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
            Iterator<JumpRing> it = jumpRings.iterator();
            while (it.hasNext()) {
                JumpRing jr = it.next();
                float age = (now - jr.time) / 1000.0f;
if (age >= 1.0f) { it.remove(); continue; }
double radius = 0.25 + age * cfg.jumpCircleRadius;
int alpha = (int) ((1.0f - age) * 230);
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
double rIn = radius * 0.84;
drawLine3D(ctx, proj,
jr.x + Math.cos(a1) * rIn, jr.y, jr.z + Math.sin(a1) * rIn,
jr.x + Math.cos(a2) * rIn, jr.y, jr.z + Math.sin(a2) * rIn,
1, withAlpha(alpha / 2, 0xFFFFFFFF), 0);
}
}
}
}
if (cfg.playerTrails && trailNodes.size() > 1) {
trailNodes.removeIf(n -> now - n.time > (long) (cfg.trailLength * 1000L));
for (int i = 1; i < trailNodes.size(); i++) {
TrailNode n1 = trailNodes.get(i - 1);
TrailNode n2 = trailNodes.get(i);
float ratio = i / (float) trailNodes.size();
int alpha = (int) (ratio * 220);
drawLine3D(ctx, proj, n1.x, n1.y, n1.z, n2.x, n2.y, n2.z, 2, withAlpha(alpha, n2.color), 1);
if (!cfg.optimizeVisuals) {
drawLine3D(ctx, proj, n1.x, n1.y + 0.42, n1.z, n2.x, n2.y + 0.42, n2.z, 1, withAlpha(alpha / 2, 0xFFFFFFFF), 0);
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
renderKillEffects3D(ctx, proj, now, cfg.optimizeVisuals, cfg.killEffectScale);
}
private static void renderOrbitRings3D(DrawContext ctx, Projector proj, PlayerEntity p, long now, int accent, boolean opt) {
double px = MathHelper.lerp(0.5, p.lastRenderX, p.getX());
double py = MathHelper.lerp(0.5, p.lastRenderY, p.getY()) + 0.95;
double pz = MathHelper.lerp(0.5, p.lastRenderZ, p.getZ());
int pts = opt ? 16 : 28;
double t = now / 650.0;
for (int i = 0; i < pts; i++) {
double ang = t + (Math.PI * 2 * i) / pts;
double ox = px + Math.cos(ang) * 0.72;
double oy = py + Math.sin(ang * 2.0) * 0.35;
double oz = pz + Math.sin(ang) * 0.72;
if (!isOccludedByPlayer(proj, ox, oy, oz, px, py - 0.95, pz, 1.0f)) {
drawVoxel3D(ctx, proj, ox, oy, oz, 0.55f, (i % 3 == 0) ? 0xFFFFFFFF : accent, 1, 200);
}
}
}
private static void renderChinaHat3D(DrawContext ctx, Projector proj, PlayerEntity p, long now, int accent, boolean opt) {
double px = MathHelper.lerp(0.5, p.lastRenderX, p.getX());
double py = MathHelper.lerp(0.5, p.lastRenderY, p.getY()) + p.getHeight() + 0.08;
double pz = MathHelper.lerp(0.5, p.lastRenderZ, p.getZ());
int segs = opt ? 20 : 36;
double rotOff = (now % 4000L) / 4000.0 * Math.PI * 2;
for (int i = 0; i < segs; i++) {
double a1 = rotOff + (Math.PI * 2 * i) / segs;
double a2 = rotOff + (Math.PI * 2 * (i + 1)) / segs;
double x1 = px + Math.cos(a1) * 0.56, z1 = pz + Math.sin(a1) * 0.56;
double x2 = px + Math.cos(a2) * 0.56, z2 = pz + Math.sin(a2) * 0.56;
drawLine3D(ctx, proj, x1, py, z1, x2, py, z2, 1, withAlpha(220, accent), 1);
drawLine3D(ctx, proj, x1, py, z1, px, py + 0.28, pz, 1, withAlpha(120, accent), 0);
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
private static void renderPlayerCosmetics3D(DrawContext ctx, Projector proj, PlayerEntity p, SunVisualsClient.ModConfig cfg, long now, int accent) {
double px = MathHelper.lerp(0.5, p.lastRenderX, p.getX());
double py = MathHelper.lerp(0.5, p.lastRenderY, p.getY());
double pz = MathHelper.lerp(0.5, p.lastRenderZ, p.getZ());
float bodyYawRad = (float) Math.toRadians(p.bodyYaw);
double backX = Math.sin(bodyYawRad);
double backZ = -Math.cos(bodyYawRad);
double rightX = Math.cos(bodyYawRad);
double rightZ = Math.sin(bodyYawRad);
float sc = cfg.cosmeticScale;
double sneakOff = p.isSneaking() ? -0.22 : 0.0;
if (cfg.capeType > 0) {
int baseCol = resolvePartColor(cfg.capeColorMode, cfg.capeCustomColor, getCapePresetColor(cfg.capeType, accent), 0.1f);
int secCol = blendColor(baseCol, 0xFF0F172A, 0.5f);
double speed = Math.sqrt(p.getVelocity().horizontalLengthSquared());
double swing = 0.18 + Math.min(0.68, speed * 2.6) + Math.sin(now / 260.0) * 0.04;
int rows = cfg.optimizeVisuals ? 7 : 10;
int cols = cfg.optimizeVisuals ? 4 : 6;
for (int r = 0; r < rows; r++) {
double t = r / (double) rows;
double cy = py + 1.38 + sneakOff - t * 0.92 * sc;
double distBack = (0.18 + t * swing) * sc;
for (int c = -cols / 2; c <= cols / 2; c++) {
double side = (c / (double) (cols / 2)) * 0.25 * sc;
double wx = px + backX * distBack + rightX * side;
double wz = pz + backZ * distBack + rightZ * side;
if (isOccludedByPlayer(proj, wx, cy, wz, px, py, pz, sc)) continue;
int vCol = (r == rows - 1 || Math.abs(c) == cols / 2) ? secCol : blendColor(baseCol, secCol, (float) t * 0.6f);
if (cfg.capeType == 3 && (r + c) % 3 == 0) vCol = 0xFFFFFFFF;
if (cfg.capeType == 12) vCol = Color.HSBtoRGB(((now % 3000L) / 3000f + (float) t * 0.5f) % 1f, 0.85f, 1f);
drawVoxel3D(ctx, proj, wx, cy, wz, 0.95f * sc, vCol, cfg.capeTexture, 240);
}
}
}
if (cfg.wingType > 0) {
int primary = resolvePartColor(cfg.wingColorMode, cfg.wingCustomColor, getWingPresetPrimary(cfg.wingType, accent), 0.0f);
int secondary = resolvePartColor(cfg.wingColorMode, blendColor(cfg.wingCustomColor, 0xFFFFFFFF, 0.45f), getWingPresetSecondary(cfg.wingType, accent), 0.25f);
double flap = Math.sin(now / 210.0) * 0.34;
int cols = cfg.optimizeVisuals ? 8 : 12;
int rows = cfg.optimizeVisuals ? 5 : 7;
for (int sideSign : new int[]{-1, 1}) {
for (int c = 1; c <= cols; c++) {
double u = c / (double) cols;
double span = (0.16 + u * 1.18) * sc;
double archMod = (cfg.wingType % 3 == 0) ? 0.54 : (cfg.wingType % 2 == 0 ? 0.32 : 0.44);
double archY = Math.sin(u * Math.PI * 0.82) * archMod * sc;
double sweepBack = (0.20 + Math.sin(flap + u * 0.7) * 0.25 + u * 0.22) * sc;
int featherLen = (int) (rows * (1.0 - u * 0.45));
for (int r = 0; r < Math.max(2, featherLen); r++) {
double v = r / (double) rows;
double wx = px + backX * sweepBack + rightX * (sideSign * span);
double wy = py + 1.28 + sneakOff + archY - v * 0.58 * sc;
double wz = pz + backZ * sweepBack + rightZ * (sideSign * span);
if (isOccludedByPlayer(proj, wx, wy, wz, px, py, pz, sc)) continue;
int col = (r <= 1) ? secondary : blendColor(primary, secondary, (float) (1.0 - v));
if ((c + r) % 3 == 0) col = blendColor(col, 0xFFFFFFFF, 0.25f);
drawVoxel3D(ctx, proj, wx, wy, wz, 1.05f * sc, col, cfg.wingTexture, 245);
}
}
}
}
if (cfg.hatType > 0) {
int hCol = resolvePartColor(cfg.hatColorMode, cfg.hatCustomColor, getHatPresetColor(cfg.hatType, accent), 0.15f);
double headY = py + p.getHeight() + 0.05 + sneakOff;
if (cfg.hatType == 1) {
for (int gx = -2; gx <= 2; gx++) {
for (int gz = -2; gz <= 2; gz++) {
drawVoxel3D(ctx, proj, px + rightX * gx * 0.11 * sc + backX * gz * 0.11 * sc,
headY, pz + rightZ * gx * 0.11 * sc + backZ * gz * 0.11 * sc,
1.15f * sc, hCol, cfg.hatTexture, 250);
}
}
for (int eyeSide : new int[]{-1, 1}) {
double ex = px + rightX * eyeSide * 0.16 * sc - backX * 0.14 * sc;
double ez = pz + rightZ * eyeSide * 0.16 * sc - backZ * 0.14 * sc;
drawVoxel3D(ctx, proj, ex, headY + 0.11 * sc, ez, 1.1f * sc, hCol, cfg.hatTexture, 255);
drawVoxel3D(ctx, proj, ex - backX * 0.05 * sc, headY + 0.11 * sc, ez - backZ * 0.05 * sc, 0.65f * sc, 0xFFFFFFFF, 0, 255);
drawVoxel3D(ctx, proj, ex - backX * 0.07 * sc, headY + 0.11 * sc, ez - backZ * 0.07 * sc, 0.35f * sc, 0xFF000000, 0, 255);
}
} else if (cfg.hatType == 4 || cfg.hatType == 6 || cfg.hatType == 10) {
for (int side : new int[]{-1, 1}) {
for (int h = 0; h < 4; h++) {
double hx = px + rightX * side * (0.16 + h * 0.03) * sc;
double hy = headY + h * 0.08 * sc;
double hz = pz + rightZ * side * (0.16 + h * 0.03) * sc;
drawVoxel3D(ctx, proj, hx, hy, hz, (1.0f - h * 0.15f) * sc, hCol, cfg.hatTexture, 250);
}
}
} else if (cfg.hatType == 7) {
for (int layer = 0; layer < 5; layer++) {
double rad = (0.38 - layer * 0.07) * sc;
int pts = 14 - layer * 2;
for (int i = 0; i < pts; i++) {
double ang = (Math.PI * 2 * i) / pts;
drawVoxel3D(ctx, proj, px + Math.cos(ang) * rad, headY + layer * 0.11 * sc, pz + Math.sin(ang) * rad,
1.0f * sc, layer == 1 ? 0xFFFACC15 : hCol, cfg.hatTexture, 250);
}
}
} else {
int pts = cfg.optimizeVisuals ? 14 : 22;
double rad = (cfg.hatType == 3 || cfg.hatType == 13 ? 0.38 : 0.30) * sc;
double yOff = (cfg.hatType == 3 || cfg.hatType == 13) ? 0.24 : 0.06;
for (int i = 0; i < pts; i++) {
double ang = (Math.PI * 2 * i) / pts + (now / 900.0);
double spike = ((cfg.hatType == 2 || cfg.hatType == 14) && i % 3 == 0) ? 0.14 * sc : 0.0;
drawVoxel3D(ctx, proj, px + Math.cos(ang) * rad, headY + yOff + spike, pz + Math.sin(ang) * rad,
0.9f * sc, hCol, cfg.hatTexture, 250);
}
}
}
if (cfg.petType > 0) {
int pCol = resolvePartColor(cfg.petColorMode, cfg.petCustomColor, getPetPresetColor(cfg.petType, accent), 0.35f);
double bob = Math.sin(now / 190.0) * 0.06;
double sx = px + rightX * 0.48 * sc + backX * 0.04 * sc;
double sy = py + 1.48 + sneakOff + bob;
double sz = pz + rightZ * 0.48 * sc + backZ * 0.04 * sc;
drawVoxel3D(ctx, proj, sx, sy, sz, 1.55f * sc, pCol, cfg.petTexture, 250);
drawVoxel3D(ctx, proj, sx, sy + 0.14 * sc, sz, 1.35f * sc, blendColor(pCol, 0xFFFFFFFF, 0.2f), cfg.petTexture, 250);
drawVoxel3D(ctx, proj, sx - backX * 0.11 * sc + rightX * 0.05 * sc, sy + 0.15 * sc, sz - backZ * 0.11 * sc + rightZ * 0.05 * sc, 0.4f * sc, 0xFFFFFFFF, 0, 255);
drawVoxel3D(ctx, proj, sx - backX * 0.11 * sc - rightX * 0.05 * sc, sy + 0.15 * sc, sz - backZ * 0.11 * sc - rightZ * 0.05 * sc, 0.4f * sc, 0xFFFFFFFF, 0, 255);
for (int horn : new int[]{-1, 1}) {
drawVoxel3D(ctx, proj, sx + rightX * horn * 0.09 * sc, sy + 0.26 * sc, sz + rightZ * horn * 0.09 * sc, 0.55f * sc, 0xFFFDE047, 0, 255);
}
}
}
