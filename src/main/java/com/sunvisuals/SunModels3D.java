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
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

public class SunModels3D {

    public static final String[] WING_NAMES = {
            "Выкл", "1. Phoenix Flame", "2. Pulse Dragon", "3. Angel Seraph", "4. Demon Abyss",
            "5. Sakura Petals", "6. Cyber Mecha", "7. Frost Crystal", "8. Void Reaper",
            "9. Emerald Fairy", "10. Solar Blades", "11. Crimson Bat", "12. Astral Galaxy",
            "13. Toxic Venom", "14. Royal Gold", "15. Nebula Wings"
    };

    public static final String[] HAT_NAMES = {
            "Выкл", "1. Frog Cap", "2. Sun Crown", "3. China Conical", "4. Neon Halo",
            "5. Demon Horns", "6. Cat Ears", "7. Astronaut Visor", "8. Witch Hat",
            "9. Samurai Kabuto", "10. Angel Tiara", "11. Cyber Headset", "12. Top Hat",
            "13. Viking Helm", "14. Orbit Crystals", "15. Santa Cap"
    };

    public static final String[] CAPE_NAMES = {
            "Выкл", "1. Sun Emblem", "2. Pulse Flame", "3. Aura Sakura", "4. Cyber Matrix",
            "5. Royal Velvet", "6. Galaxy Stars", "7. Dragon Scale", "8. Frost Ice",
            "9. Crimson Cross", "10. Lightning Bolt", "11. Emerald Runes", "12. Sunset Grad",
            "13. Phantom Void", "14. Gold Trim", "15. Minimal Silk"
    };

    public static final String[] PET_NAMES = {
            "Выкл", "1. Mini Demon", "2. Sun Spirit", "3. Cyber Drone", "4. Baby Dragon",
            "5. Angel Wisp", "6. Sakura Fox", "7. Void Eye", "8. Frost Cube"
    };

    public static final String[] KILL_EFFECT_NAMES = {
            "Выкл",
            "1. Пронзание копьём",
            "2. Чёрная дыра",
            "3. Взрыв сверхновой",
            "4. Растворение души",
            "5. Удар молнии",
            "6. Ледяная тюрьма",
            "7. Кровавый вихрь",
            "8. Солнечный луч",
            "9. Смерч осколков",
            "10. Матричный сбой",
            "11. Салют победы",
            "12. Ударная волна",
            "13. Звёздный метеорит",
            "14. Портал бездны",
            "15. Сакура лепестки"
    };

    public record JumpRing(double x, double y, double z, long time, int color) {}
    public record TrailNode(double x, double y, double z, long time, int color) {}
    public record KillAnim(double x, double y, double z, float height, int type, long time, int color) {}

    public static final List<JumpRing> jumpRings = new ArrayList<>();
    public static final List<TrailNode> trailNodes = new ArrayList<>();
    public static final List<KillAnim> killAnims = new ArrayList<>();

    private record ProjectedQuad(int x1, int y1, int x2, int y2, float depth, int color, int borderColor) {}

    private static final List<ProjectedQuad> renderQueue = new ArrayList<>(512);

    public static int withAlpha(int alpha, int rgb) {
        int a = MathHelper.clamp(alpha, 0, 255);
        return (a * 0x1000000) | (rgb & 0x00FFFFFF);
    }

    public static int resolvePartColor(int mode, int customColor, int themeAccent, float offset) {
        if (mode == 1) return customColor | 0xFF000000;
        if (mode == 2) {
            float hue = ((System.currentTimeMillis() % 3500L) / 3500.0f + offset) % 1.0f;
            return Color.HSBtoRGB(hue, 0.82f, 1.0f) | 0xFF000000;
        }
        return themeAccent | 0xFF000000;
    }

    public static int[] getPalette(int styleIndex, int baseAccent) {
        return switch (styleIndex) {
            case 1 -> new int[]{0xFF1E1B4B, 0xFFEA580C, 0xFFFACC15, 0xFFFEF08A};
            case 2 -> new int[]{0xFF311042, 0xFF9333EA, 0xFFF59E0B, 0xFFFDE047};
            case 3 -> new int[]{0xFFBAE6FD, 0xFFE0F2FE, 0xFFFFFFFF, 0xFFFDE047};
            case 4 -> new int[]{0xFF18181B, 0xFF7F1D1D, 0xFFDC2626, 0xFFF87171};
            case 5 -> new int[]{0xFF831843, 0xFFDB2777, 0xFFF472B6, 0xFFFCE7F3};
            case 6 -> new int[]{0xFF0F172A, 0xFF0284C7, 0xFF22D3EE, 0xFFA5F3FC};
            case 7 -> new int[]{0xFF1E3A8A, 0xFF3B82F6, 0xFF93C5FD, 0xFFEFF6FF};
            case 8 -> new int[]{0xFF09090B, 0xFF4C1D95, 0xFF7C3AED, 0xFFC4B5FD};
            case 9 -> new int[]{0xFF064E3B, 0xFF059669, 0xFF34D399, 0xFFA7F3D0};
            case 10 -> new int[]{0xFF78350F, 0xFFD97706, 0xFFFBBF24, 0xFFFFFFFF};
            case 11 -> new int[]{0xFF450A0A, 0xFF991B1B, 0xFFEF4444, 0xFFFCA5A5};
            case 12 -> new int[]{0xFF172554, 0xFF4F46E5, 0xFFC084FC, 0xFFFFFFFF};
            case 13 -> new int[]{0xFF14532D, 0xFF16A34A, 0xFF84CC16, 0xFFECFCCB};
            case 14 -> new int[]{0xFF713F12, 0xFFCA8A04, 0xFFEAB308, 0xFFFEF9C3};
            default -> new int[]{
                    darken(baseAccent, 0.35f),
                    darken(baseAccent, 0.68f),
                    baseAccent | 0xFF000000,
                    lighten(baseAccent, 0.35f)
            };
        };
    }

    public static int darken(int col, float factor) {
        int r = MathHelper.clamp((int) (((col >> 16) & 0xFF) * factor), 0, 255);
        int g = MathHelper.clamp((int) (((col >> 8) & 0xFF) * factor), 0, 255);
        int b = MathHelper.clamp((int) ((col & 0xFF) * factor), 0, 255);
        return 0xFF000000 | (r * 0x10000) | (g * 0x100) | b;
    }

    public static int lighten(int col, float amount) {
        int r0 = (col >> 16) & 0xFF;
        int g0 = (col >> 8) & 0xFF;
        int b0 = col & 0xFF;
        int r = MathHelper.clamp((int) (r0 + (255 - r0) * amount), 0, 255);
        int g = MathHelper.clamp((int) (g0 + (255 - g0) * amount), 0, 255);
        int b = MathHelper.clamp((int) (b0 + (255 - b0) * amount), 0, 255);
        return 0xFF000000 | (r * 0x10000) | (g * 0x100) | b;
    }

    public static void renderAll3D(DrawContext ctx, MinecraftClient client, SunVisualsClient.ModConfig cfg, int themeAccent) {
        if (client.player == null || client.world == null) return;
        renderQueue.clear();
        long now = System.currentTimeMillis();

        Camera camera = client.gameRenderer.getCamera();
        Vec3d camPos = camera.getCameraPos();
        Quaternionf invRot = new Quaternionf(camera.getRotation()).conjugate();
        double fov = client.options.getFov().getValue();
        float halfW = client.getWindow().getScaledWidth() * 0.5f;
        float halfH = client.getWindow().getScaledHeight() * 0.5f;
        float projScale = (float) (halfH / Math.tan(Math.toRadians(fov * 0.5)));

        Iterator<JumpRing> jrIt = jumpRings.iterator();
        while (jrIt.hasNext()) {
            JumpRing jr = jrIt.next();
            float age = (now - jr.time) / 900.0f;
            if (age >= 1.0f) {
                jrIt.remove();
                continue;
            }
            int alpha = (int) ((1.0f - age) * 230);
            int c = withAlpha(alpha, jr.color);
            double rad = 0.25 + age * 1.25;
            int segs = cfg.optimizeVisuals ? 18 : 28;
            for (int i = 0; i < segs; i++) {
                double a = (Math.PI * 2 * i) / segs;
                queueVoxel(camPos, invRot, halfW, halfH, projScale,
                        jr.x + Math.cos(a) * rad, jr.y, jr.z + Math.sin(a) * rad,
                        0.05, 0.03, 0.05, c, false);
            }
        }

        Iterator<TrailNode> trIt = trailNodes.iterator();
        while (trIt.hasNext()) {
            TrailNode tn = trIt.next();
            float age = (now - tn.time) / 650.0f;
            if (age >= 1.0f) {
                trIt.remove();
                continue;
            }
            int alpha = (int) ((1.0f - age) * 210);
            int c = withAlpha(alpha, tn.color);
            double s = 0.06 * (1.0 - age * 0.5);
            queueVoxel(camPos, invRot, halfW, halfH, projScale, tn.x, tn.y, tn.z, s, s, s, c, false);
        }

        if (cfg.entityEsp) {
            int espCol = withAlpha(204, themeAccent);
            for (Entity e : client.world.getEntities()) {
                if (e == client.player || !(e instanceof LivingEntity) || !e.isAlive()) continue;
                if (e.squaredDistanceTo(client.player) > 1400) continue;
                Box b = e.getBoundingBox();
                double[] xs = {b.minX, b.maxX};
                double[] ys = {b.minY, b.maxY};
                double[] zs = {b.minZ, b.maxZ};
                for (double vx : xs) {
                    for (double vy : ys) {
                        for (double vz : zs) {
                            queueVoxel(camPos, invRot, halfW, halfH, projScale, vx, vy, vz, 0.06, 0.06, 0.06, espCol, false);
                        }
                    }
                }
            }
        }

        renderKillEffects3D(camPos, invRot, halfW, halfH, projScale, now, cfg.optimizeVisuals);

        if (cfg.cosmeticsEnabled && !client.options.getPerspective().isFirstPerson()) {
            PlayerEntity p = client.player;
            float tickDelta = 0.5f;
            double px = MathHelper.lerp(tickDelta, p.lastRenderX, p.getX());
            double py = MathHelper.lerp(tickDelta, p.lastRenderY, p.getY());
            double pz = MathHelper.lerp(tickDelta, p.lastRenderZ, p.getZ());
            Vec3d base = new Vec3d(px, py, pz);
            float bodyYaw = p.bodyYaw;
            float headYaw = p.getHeadYaw();
            double sc = cfg.cosmeticScale;
            boolean sneak = p.isSneaking();

            if (cfg.wingType > 0) {
                int wAccent = resolvePartColor(cfg.wingColorMode, cfg.wingCustomColor, themeAccent, 0.0f);
int[] pal = getPalette(cfg.wingColorMode == 0 ? cfg.wingType : 0, wAccent);
double flap = Math.sin(now / 190.0) * 0.24;
double backY = sneak ? 1.12 : 1.34;
int[][] wingGrid = getWingGrid(cfg.wingType);
for (int side = -1; side <= 1; side += 2) {
for (int row = 0; row < wingGrid.length; row++) {
for (int col = 0; col < wingGrid[row].length; col++) {
int cell = wingGrid[row][col];
if (cell == 0) continue;
int vCol = pal[Math.min(pal.length - 1, cell - 1)];
double distOut = (0.16 + col * 0.115) * sc;
double ox = side * distOut * Math.cos(flap);
double oz = -0.17 - distOut * Math.sin(flap) * 0.75 - (col * 0.015 * sc);
double oy = backY + (0.28 - row * 0.105) * sc;
Vec3d pos = base.add(rotateYaw(ox, oy, oz, bodyYaw));
double vSize = 0.115 * sc;
queueVoxel(camPos, invRot, halfW, halfH, projScale, pos.x, pos.y, pos.z, vSize, vSize, 0.055 * sc, vCol, true);
}
}
}
}
if (cfg.capeType > 0) {
int cAccent = resolvePartColor(cfg.capeColorMode, cfg.capeCustomColor, themeAccent, 0.25f);
int[] pal = getPalette(cfg.capeColorMode == 0 ? cfg.capeType : 0, cAccent);
double topY = sneak ? 1.22 : 1.44;
double speed = Math.min(1.0, p.getVelocity().horizontalLength() * 3.8);
double baseSway = 0.16 + speed * 0.42 + Math.sin(now / 230.0) * 0.03;
int rows = 9;
int cols = 6;
for (int r = 0; r < rows; r++) {
double frac = r / (double) (rows - 1);
double cy = topY - frac * 0.88 * sc;
double cz = -0.165 - frac * baseSway;
for (int c = 0; c < cols; c++) {
double cx = ((c - (cols - 1) * 0.5) * 0.088) * sc;
int vCol = getCapePixelColor(cfg.capeType, r, c, rows, cols, pal);
Vec3d pos = base.add(rotateYaw(cx, cy, cz, bodyYaw));
queueVoxel(camPos, invRot, halfW, halfH, projScale, pos.x, pos.y, pos.z, 0.092 * sc, 0.102 * sc, 0.035 * sc, vCol, true);
}
}
}
if (cfg.hatType > 0) {
int hAccent = resolvePartColor(cfg.hatColorMode, cfg.hatCustomColor, themeAccent, 0.5f);
int[] pal = getPalette(cfg.hatColorMode == 0 ? cfg.hatType : 0, hAccent);
double headBaseY = sneak ? 1.52 : 1.82;
renderHatModel(camPos, invRot, halfW, halfH, projScale, base, headBaseY, headYaw, sc, now, cfg.hatType, pal);
}
if (cfg.petType > 0) {
int pAccent = resolvePartColor(cfg.petColorMode, cfg.petCustomColor, themeAccent, 0.75f);
int[] pal = getPalette(cfg.petColorMode == 0 ? cfg.petType : 0, pAccent);
double bob = Math.sin(now / 220.0) * 0.05;
double shoulderY = (sneak ? 1.34 : 1.56) + bob;
Vec3d petCenter = base.add(rotateYaw(-0.44 * sc, shoulderY, -0.05, bodyYaw));
renderShoulderPetModel(camPos, invRot, halfW, halfH, projScale, petCenter, bodyYaw, sc * 0.85, cfg.petType, pal);
}
}
renderQueue.sort(Comparator.comparingDouble((ProjectedQuad q) -> q.depth).reversed());
for (ProjectedQuad q : renderQueue) {
ctx.fill(q.x1, q.y1, q.x2, q.y2, q.color);
if (q.borderColor != 0 && (q.x2 - q.x1) >= 4 && (q.y2 - q.y1) >= 4) {
ctx.fill(q.x1, q.y1, q.x2, q.y1 + 1, q.borderColor);
ctx.fill(q.x1, q.y2 - 1, q.x2, q.y2, q.borderColor);
ctx.fill(q.x1, q.y1, q.x1 + 1, q.y2, q.borderColor);
ctx.fill(q.x2 - 1, q.y1, q.x2, q.y2, q.borderColor);
}
}
}
private static int[][] getWingGrid(int type) {
if (type == 5 || type == 9) {
return new int[][]{
{0, 1, 2, 3, 2, 0},
{1, 2, 3, 4, 3, 2},
{1, 3, 4, 4, 3, 1},
{0, 2, 3, 3, 2, 0},
{0, 1, 2, 3, 2, 0},
{0, 0, 1, 2, 1, 0}
};
}
if (type == 6 || type == 10) {
return new int[][]{
{1, 1, 2, 3, 4, 4, 4, 3},
{0, 1, 2, 3, 4, 3, 2, 0},
{0, 1, 3, 4, 3, 2, 0, 0},
{0, 1, 2, 3, 2, 0, 0, 0},
{0, 0, 1, 2, 0, 0, 0, 0}
};
}
return new int[][]{
{1, 1, 1, 2, 2, 3, 3, 4},
{1, 1, 2, 2, 3, 3, 4, 3},
{1, 2, 2, 3, 4, 4, 3, 0},
{0, 1, 2, 3, 4, 3, 0, 0},
{0, 1, 2, 3, 2, 0, 0, 0},
{0, 0, 1, 2, 0, 0, 0, 0}
};
}
private static int getCapePixelColor(int type, int r, int c, int rows, int cols, int[] pal) {
boolean border = (r == 0 || r == rows - 1 || c == 0 || c == cols - 1);
if (border) return pal[3];
return switch (type) {
case 1 -> ((r >= 3 && r <= 5 && c >= 2 && c <= 3) ? pal[3] : pal[1]);
case 2 -> (r > 5 ? pal[3] : (r > 3 ? pal[2] : pal[0]));
case 3 -> (((r + c) % 3 == 0) ? pal[3] : pal[1]);
case 4 -> ((c % 2 == 0 && r % 2 == 1) ? 0xFF10B981 : 0xFF064E3B);
case 6 -> (((r * 7 + c * 13) % 5 == 0) ? 0xFFFFFFFF : pal[0]);
case 9 -> ((c == 2 || c == 3 || r == 4) ? 0xFFEF4444 : 0xFF18181B);
case 10 -> (((r == 2 && c == 3) || (r == 4 && c == 2) || (r == 4 && c == 3) || (r == 6 && c == 2)) ? 0xFFFACC15 : pal[0]);
default -> ((r + c) % 2 == 0 ? pal[1] : pal[2]);
};
}
private static void renderHatModel(Vec3d camPos, Quaternionf invRot, float halfW, float halfH, float projScale,
Vec3d base, double headY, float yaw, double sc, long now, int type, int[] pal) {
switch (type) {
case 1 -> {
for (int x = -2; x <= 2; x++) {
for (int z = -2; z <= 2; z++) {
Vec3d p = base.add(rotateYaw(x * 0.11 * sc, headY + 0.03, z * 0.11 * sc, yaw));
queueVoxel(camPos, invRot, halfW, halfH, projScale, p.x, p.y, p.z, 0.115 * sc, 0.08 * sc, 0.115 * sc, 0xFF4ADE80, true);
}
}
for (int side = -1; side <= 1; side += 2) {
Vec3d eye = base.add(rotateYaw(side * 0.16 * sc, headY + 0.10 * sc, 0.18 * sc, yaw));
queueVoxel(camPos, invRot, halfW, halfH, projScale, eye.x, eye.y, eye.z, 0.09 * sc, 0.09 * sc, 0.09 * sc, 0xFFFFFFFF, true);
Vec3d pupil = base.add(rotateYaw(side * 0.16 * sc, headY + 0.10 * sc, 0.22 * sc, yaw));
queueVoxel(camPos, invRot, halfW, halfH, projScale, pupil.x, pupil.y, pupil.z, 0.045 * sc, 0.045 * sc, 0.045 * sc, 0xFF09090B, false);
}
}
case 2 -> {
int segs = 12;
for (int i = 0; i < segs; i++) {
double a = (Math.PI * 2 * i) / segs;
double r = 0.27 * sc;
Vec3d p = base.add(rotateYaw(Math.cos(a) * r, headY + 0.04, Math.sin(a) * r, yaw));
queueVoxel(camPos, invRot, halfW, halfH, projScale, p.x, p.y, p.z, 0.09 * sc, 0.08 * sc, 0.09 * sc, pal[2], true);
if (i % 2 == 0) {
Vec3d tip = base.add(rotateYaw(Math.cos(a) * r, headY + 0.14 * sc, Math.sin(a) * r, yaw));
queueVoxel(camPos, invRot, halfW, halfH, projScale, tip.x, tip.y, tip.z, 0.06 * sc, 0.09 * sc, 0.06 * sc, pal[3], true);
}
}
}
case 3 -> {
for (int layer = 0; layer < 4; layer++) {
double rad = (0.48 - layer * 0.11) * sc;
int segs = 16 - layer * 2;
for (int i = 0; i < segs; i++) {
double a = (Math.PI * 2 * i) / segs;
Vec3d p = base.add(Math.cos(a) * rad, headY + layer * 0.075 * sc, Math.sin(a) * rad);
queueVoxel(camPos, invRot, halfW, halfH, projScale, p.x, p.y, p.z, 0.10 * sc, 0.075 * sc, 0.10 * sc, pal[Math.min(3, layer)], true);
}
}
}
case 4 -> {
double hy = headY + 0.20 + Math.sin(now / 260.0) * 0.03;
for (int i = 0; i < 16; i++) {
double a = (Math.PI * 2 * i) / 16.0;
Vec3d p = base.add(Math.cos(a) * 0.30 * sc, hy, Math.sin(a) * 0.30 * sc);
queueVoxel(camPos, invRot, halfW, halfH, projScale, p.x, p.y, p.z, 0.07 * sc, 0.05 * sc, 0.07 * sc, pal[3], false);
}
}
case 5 -> {
for (int side = -1; side <= 1; side += 2) {
for (int step = 0; step < 4; step++) {
Vec3d p = base.add(rotateYaw(side * (0.20 + step * 0.045) * sc, headY + step * 0.08 * sc, (0.06 + step * 0.04) * sc, yaw));
queueVoxel(camPos, invRot, halfW, halfH, projScale, p.x, p.y, p.z, 0.07 * sc, 0.08 * sc, 0.07 * sc, step == 3 ? 0xFFFFFFFF : pal[2], true);
}
}
}
case 6 -> {
for (int side = -1; side <= 1; side += 2) {
Vec3d ear1 = base.add(rotateYaw(side * 0.18 * sc, headY + 0.06 * sc, 0.04 * sc, yaw));
Vec3d ear2 = base.add(rotateYaw(side * 0.18 * sc, headY + 0.15 * sc, 0.04 * sc, yaw));
queueVoxel(camPos, invRot, halfW, halfH, projScale, ear1.x, ear1.y, ear1.z, 0.11 * sc, 0.09 * sc, 0.06 * sc, pal[1], true);
queueVoxel(camPos, invRot, halfW, halfH, projScale, ear2.x, ear2.y, ear2.z, 0.07 * sc, 0.08 * sc, 0.05 * sc, 0xFFF472B6, true);
}
}
case 14 -> {
for (int k = 0; k < 4; k++) {
double a = now / 350.0 + k * (Math.PI * 0.5);
Vec3d p = base.add(Math.cos(a) * 0.46 * sc, headY + 0.08 + Math.sin(now / 200.0 + k) * 0.04, Math.sin(a) * 0.46 * sc);
queueVoxel(camPos, invRot, halfW, halfH, projScale, p.x, p.y, p.z, 0.08 * sc, 0.11 * sc, 0.08 * sc, pal[3], true);
}
}
default -> {
for (int x = -2; x <= 2; x++) {
for (int z = -2; z <= 2; z++) {
Vec3d p = base.add(rotateYaw(x * 0.12 * sc, headY + 0.02, z * 0.12 * sc, yaw));
queueVoxel(camPos, invRot, halfW, halfH, projScale, p.x, p.y, p.z, 0.12 * sc, 0.06 * sc, 0.12 * sc, pal[1], true);
}
}
for (int x = -1; x <= 1; x++) {
for (int z = -1; z <= 1; z++) {
Vec3d p = base.add(rotateYaw(x * 0.11 * sc, headY + 0.11 * sc, z * 0.11 * sc, yaw));
queueVoxel(camPos, invRot, halfW, halfH, projScale, p.x, p.y, p.z, 0.11 * sc, 0.12 * sc, 0.11 * sc, pal[2], true);
}
}
}
}
}
private static void renderShoulderPetModel(Vec3d camPos, Quaternionf invRot, float halfW, float halfH, float projScale,
Vec3d center, float yaw, double sc, int type, int[] pal) {
int bodyCol = (type == 1) ? 0xFFDC2626 : pal[1];
int headCol = (type == 1) ? 0xFFEF4444 : pal[2];
queueVoxel(camPos, invRot, halfW, halfH, projScale, center.x, center.y, center.z, 0.16 * sc, 0.18 * sc, 0.14 * sc, bodyCol, true);
queueVoxel(camPos, invRot, halfW, halfH, projScale, center.x, center.y + 0.16 * sc, center.z, 0.18 * sc, 0.16 * sc, 0.18 * sc, headCol, true);
for (int side = -1; side <= 1; side += 2) {
Vec3d wing = center.add(rotateYaw(side * 0.16 * sc, 0.04 * sc, -0.06 * sc, yaw));
queueVoxel(camPos, invRot, halfW, halfH, projScale, wing.x, wing.y, wing.z, 0.14 * sc, 0.12 * sc, 0.04 * sc, pal[3], true);
Vec3d horn = center.add(rotateYaw(side * 0.07 * sc, 0.26 * sc, 0.02 * sc, yaw));
queueVoxel(camPos, invRot, halfW, halfH, projScale, horn.x, horn.y, horn.z, 0.04 * sc, 0.07 * sc, 0.04 * sc, 0xFFFACC15, false);
}
}
private static void renderKillEffects3D(Vec3d camPos, Quaternionf invRot, float halfW, float halfH, float projScale, long now, boolean opt) {
Iterator it = killAnims.iterator();
while (it.hasNext()) {
KillAnim ka = it.next();
float age = (now - ka.time) / 1500.0f;
if (age >= 1.0f) {
it.remove();
continue;
}
int alpha = (int) ((1.0f - age) * 245);
int accent = withAlpha(alpha, ka.color);
int dark = withAlpha(alpha, 0x09090D);
int red = withAlpha(alpha, 0xDC2626);
int white = withAlpha(alpha, 0xFFFFFF);
Vec3d base = new Vec3d(ka.x, ka.y, ka.z);
Vec3d mid = base.add(0, ka.height * 0.5, 0);
switch (ka.type) {
case 1 -> {
float travel = Math.min(1.0f, age * 2.2f);
Vec3d start = mid.add(2.2, 2.6, 1.8);
Vec3d tipPos = start.lerp(mid, travel);
Vec3d dir = mid.subtract(start).normalize();
for (int s = 0; s < 14; s++) {
Vec3d seg = tipPos.subtract(dir.multiply(s * 0.14));
int segCol = (s < 3) ? white : withAlpha(alpha, 0x78350F);
double w = (s < 3) ? 0.11 : 0.06;
queueVoxel(camPos, invRot, halfW, halfH, projScale, seg.x, seg.y, seg.z, w, w, w, segCol, true);
}
if (travel >= 0.85f) {
for (int b = 0; b < 14; b++) {
double ang = b * 2.39996;
double r = (age - 0.35) * 1.8;
double by = Math.sin(age * Math.PI) * 0.9 - (age * age * 0.8);
queueVoxel(camPos, invRot, halfW, halfH, projScale,
mid.x + Math.cos(ang) * r, mid.y + by, mid.z + Math.sin(ang) * r,
0.09, 0.09, 0.09, red, false);
}
}
}
case 2 -> {
double coreSize = Math.sin(Math.min(1.0f, age * 1.2f) * Math.PI) * 0.55;
queueVoxel(camPos, invRot, halfW, halfH, projScale, mid.x, mid.y, mid.z, coreSize, coreSize, coreSize, dark, true);
int count = opt ? 14 : 24;
for (int i = 0; i < count; i++) {
double ang = age * 9.0 + i * (Math.PI * 2 / count);
double dist = (1.0 - age) * 1.65;
double vy = Math.sin(ang * 2.0) * 0.35 * (1.0 - age);
int c = (i % 2 == 0) ? accent : withAlpha(alpha, 0x9333EA);
queueVoxel(camPos, invRot, halfW, halfH, projScale,
mid.x + Math.cos(ang) * dist, mid.y + vy, mid.z + Math.sin(ang) * dist,
0.11, 0.07, 0.11, c, false);
}
}
case 3 -> {
int count = opt ? 16 : 28;
for (int i = 0; i < count; i++) {
double a1 = i * 2.39996;
double a2 = (i % 5) * 0.6 - 1.0;
double r = age * 2.3;
int c = (i % 3 == 0) ? white : ((i % 2 == 0) ? accent : withAlpha(alpha, 0xEA580C));
queueVoxel(camPos, invRot, halfW, halfH, projScale,
mid.x + Math.cos(a1) * r, mid.y + a2 * r, mid.z + Math.sin(a1) * r,
0.14, 0.14, 0.14, c, true);
}
}
case 4 -> {
for (int i = 0; i < 16; i++) {
double a = age * 6.0 + i * 0.8;
double ry = (i / 16.0) * ka.height + age * 2.2;
double r = 0.45 * (1.0 - age * 0.6);
queueVoxel(camPos, invRot, halfW, halfH, projScale,
base.x + Math.cos(a) * r, base.y + ry, base.z + Math.sin(a) * r,
0.10, 0.10, 0.10, (i % 2 == 0) ? accent : white, false);
}
}
case 5 -> {
for (int yStep = 0; yStep < 18; yStep++) {
double ly = yStep * 0.42;
double zigX = Math.sin(yStep * 1.9 + ka.time) * 0.35;
double zigZ = Math.cos(yStep * 1.7 + ka.time) * 0.35;
queueVoxel(camPos, invRot, halfW, halfH, projScale,
base.x + zigX, base.y + ly, base.z + zigZ,
0.15, 0.45, 0.15, (yStep % 2 == 0) ? white : accent, false);
}
}
case 6 -> {
int ice = withAlpha(alpha, 0x38BDF8);
for (int i = 0; i < 12; i++) {
double a = (Math.PI * 2 * i) / 12.0;
double r = 0.55 + age * 0.4;
queueVoxel(camPos, invRot, halfW, halfH, projScale,
base.x + Math.cos(a) * r, base.y + 0.5, base.z + Math.sin(a) * r,
0.14, 1.1 * (1.0 - age * 0.5), 0.14, (i % 2 == 0) ? ice : white, true);
}
}
default -> {
int count = opt ? 14 : 22;
for (int i = 0; i < count; i++) {
double a = age * 7.0 + i * (Math.PI * 2 / count);
double r = 0.35 + age * 1.5;
double hOff = ((i % 4) * 0.45) + Math.sin(age * Math.PI) * 0.8;
int c = (i % 2 == 0) ? accent : white;
queueVoxel(camPos, invRot, halfW, halfH, projScale,
base.x + Math.cos(a) * r, base.y + hOff, base.z + Math.sin(a) * r,
0.11, 0.11, 0.11, c, true);
}
}
}
}
}
private static Vec3d rotateYaw(double ox, double oy, double oz, float yawDeg) {
double rad = Math.toRadians(-yawDeg);
double cos = Math.cos(rad);
double sin = Math.sin(rad);
return new Vec3d(ox * cos - oz * sin, oy, ox * sin + oz * cos);
}
private static void queueVoxel(Vec3d camPos, Quaternionf invRot, float halfW, float halfH, float projScale,
double wx, double wy, double wz, double sx, double sy, double sz, int color, boolean border) {
Vector3f rel = new Vector3f((float) (wx - camPos.x), (float) (wy - camPos.y), (float) (wz - camPos.z));
rel.rotate(invRot);
if (rel.z >= -0.08f) return;
float dist = -rel.z;
int cx = (int) (halfW + (rel.x / dist) * projScale);
int cy = (int) (halfH - (rel.y / dist) * projScale);
int hw = Math.max(1, (int) ((sx * 0.5 / dist) * projScale));
int hh = Math.max(1, (int) ((sy * 0.5 / dist) * projScale));
int x1 = cx - hw, y1 = cy - hh, x2 = cx + hw, y2 = cy + hh;
if (x2 < 0 || y2 < 0 || x1 > halfW * 2 || y1 > halfH * 2) return;
int bCol = border ? darken(color, 0.45f) : 0;
renderQueue.add(new ProjectedQuad(x1, y1, x2, y2, dist, color, bCol));
}
public static void drawPlayerBadge2D(DrawContext ctx, int x, int y, int size, int accent) {
SunVisualsClient.drawSmoothRect(ctx, x, y, size, size, 3, withAlpha(68, accent));
int p = Math.max(2, size / 4);
SunVisualsClient.drawSmoothRect(ctx, x + p, y + p, size - p * 2, size - p * 2, 2, accent | 0xFF000000);
}
}
