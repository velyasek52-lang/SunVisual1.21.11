package com.sunvisuals.render;

import com.sunvisuals.SunAiMascots;
import com.sunvisuals.SunRender2D;
import com.sunvisuals.core.VisualConfig;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class CosmeticsRenderer {

    public static final String[] WINGS_NAMES = {
            "1. Ангельские крылья", "2. Крылья Демона", "3. Крылья Дракона", "4. Неоновые крылья", "5. Солнечные крылья",
            "6. Кристальные крылья", "7. Крылья Феникса", "8. Теневые крылья", "9. Крылья Сакуры", "10. Кибер-крылья",
            "11. Летучая мышь", "12. Крылья Бабочки", "13. Крылья Валькирии", "14. Плазменные крылья", "15. Снежные крылья"
    };

    public static final String[] HALO_NAMES = {
            "1. Классический нимб", "2. Двойной нимб", "3. Шипастый нимб", "4. Солнечный нимб", "5. Неоновый нимб",
            "6. Разбитый нимб", "7. Ангельское кольцо", "8. Демон-кольцо", "9. Звёздный нимб", "10. Нимб Сердце",
            "11. Императорский нимб", "12. Кибер-кольцо", "13. Орбитальный нимб", "14. Огненный нимб", "15. Снежный нимб"
    };

    public static final String[] HAT_NAMES = {
            "1. Ушки Кота", "2. Ушки Лисы", "3. Ушки Зайца", "4. Рога Демона", "5. Рога Оленя",
            "6. Шапка-Пропеллер", "7. Корона Солнца", "8. Новогодняя шапка", "9. Шляпа Ведьмы", "10. Игровые наушники",
            "11. Теневой капюшон", "12. Цилиндр", "13. Кепка Sun", "14. Лавровый венок", "15. Ледяная корона"
    };

    public static final String[] AI_PET_NAMES = {
            "1. ChatGPT AI",
            "2. Claude AI",
            "3. DeepSeek AI",
            "4. Gemini AI"
    };

    public static final String[] CAPE_NAMES = {
            "1. Солнечный плащ", "2. Теневой плащ", "3. Императорский", "4. Неоновый шлейф", "5. Плащ Феникса",
            "6. Ледяной плащ", "7. Плащ Сакуры", "8. Кибер-плащ", "9. Плащ Дракона", "10. Кровавый плащ",
            "11. Звёздный плащ", "12. Изумрудный плащ", "13. Плащ Валькирии", "14. Пустотный плащ", "15. Новогодний плащ"
    };

    private static final int[][] STYLE_PALETTES = {
            {0xFFFFFFFF, 0xFFE0F7FA},
            {0xFF8E0000, 0xFFFF1744},
            {0xFF4A148C, 0xFFD500F9},
            {0xFF00E5FF, 0xFF2979FF},
            {0xFFFF9E00, 0xFFFFEA00},
            {0xFF80DEEA, 0xFFE0F7FA},
            {0xFFFF3D00, 0xFFFFC400},
            {0xFF14141F, 0xFF42425A},
            {0xFFFF80AB, 0xFFFCE4EC},
            {0xFF00E676, 0xFF00B0FF},
            {0xFF263238, 0xFF78909C},
            {0xFFFF4081, 0xFF7C4DFF},
            {0xFFFFD700, 0xFFFFFFFF},
            {0xFF651FFF, 0xFF00E5FF},
            {0xFF80D8FF, 0xFFFFFFFF}
    };

    private static final Path BASE_COSMETICS_DIR = FabricLoader.getInstance().getConfigDir().resolve("sunvisuals_cosmetics");
    private static final Map TEX_CACHE = new HashMap();
    private static boolean dirsCreated = false;

    private static void ensureCosmeticDirs() {
        if (dirsCreated) return;
        dirsCreated = true;
        try {
            Files.createDirectories(BASE_COSMETICS_DIR.resolve("wings"));
            Files.createDirectories(BASE_COSMETICS_DIR.resolve("halos"));
            Files.createDirectories(BASE_COSMETICS_DIR.resolve("hats"));
            Files.createDirectories(BASE_COSMETICS_DIR.resolve("capes"));
        } catch (Throwable ignored) {
        }
    }

    private static Identifier resolveCosmeticTex(String folder, int style) {
        ensureCosmeticDirs();
        int idx = MathHelper.clamp(style, 1, 15);
        String key = folder + "_" + idx;
        if (TEX_CACHE.containsKey(key)) return (Identifier) TEX_CACHE.get(key);

        MinecraftClient mc = MinecraftClient.getInstance();
        Path ext = BASE_COSMETICS_DIR.resolve(folder).resolve(idx + ".png");
        if (Files.exists(ext)) {
            try {
                NativeImage ni = NativeImage.read(Files.newInputStream(ext));
                Identifier id = Identifier.of("sunvisuals", "ext_" + key);
                mc.getTextureManager().registerTexture(id, new NativeImageBackedTexture(() -> "ext_" + key, ni));
                TEX_CACHE.put(key, id);
                return id;
            } catch (Throwable ignored) {
            }
        }

        Identifier jarAssetId = Identifier.of("sunvisuals", "textures/" + folder + "/" + idx + ".png");
        if (mc != null && mc.getResourceManager() != null) {
            Optional res = mc.getResourceManager().getResource(jarAssetId);
            if (res.isPresent()) {
                TEX_CACHE.put(key, jarAssetId);
                return jarAssetId;
            }
        }

        Identifier hdId = Identifier.of("sunvisuals", "hd_" + key);
        NativeImage img = switch (folder) {
            case "wings" -> generateDetailedWingTexture(idx);
            case "capes" -> generateDetailedCapeTexture(idx);
            case "halos" -> generateDetailedHaloTexture(idx);
            default -> generateDetailedHatTexture(idx);
        };
        mc.getTextureManager().registerTexture(hdId, new NativeImageBackedTexture(() -> "hd_" + key, img));
        TEX_CACHE.put(key, hdId);
        return hdId;
    }

    private static NativeImage generateDetailedWingTexture(int style) {
        int[] pal = STYLE_PALETTES[(style - 1) % 15];
        int cMain = pal[0];
        int cTip = pal[1];
        int w = 128;
        int h = 64;
        NativeImage img = new NativeImage(NativeImage.Format.RGBA, w, h, false);

        for (int y = 0; y != h; y++) {
            for (int x = 0; x != w; x++) {
                float u = x / (float) w;
                float v = y / (float) h;

                float topEdge = 0.08f + 0.16f * MathHelper.sin(u * MathHelper.PI * 0.85f) - u * 0.05f;
                float featherWave = MathHelper.abs(MathHelper.sin(u * 26.0f)) * 0.09f;
                float botEdge = 0.90f - u * 0.28f - featherWave;

                if (v < topEdge || v > botEdge || u < 0.02f || u > 0.98f) {
                    img.setColorArgb(x, y, 0x00000000);
                    continue;
                }

                float tier = (v - topEdge) / Math.max(0.05f, botEdge - topEdge);
                float featherIndex = u * 14.0f + tier * 2.5f;
                float featherFrac = featherIndex - (float) Math.floor(featherIndex);

                float rib = 1.0f - Math.min(1.0f, Math.abs(featherFrac - 0.5f) * 3.2f);
                float borderShadow = (featherFrac < 0.12f || featherFrac > 0.88f) ? 0.72f : 1.0f;

                int baseCol = lerpColor(cMain, cTip, MathHelper.clamp(u * 0.65f + tier * 0.45f, 0.0f, 1.0f));
                int r = (baseCol >>> 16) & 0xFF;
                int g = (baseCol >>> 8) & 0xFF;
                int b = baseCol & 0xFF;

                float shade = borderShadow * (0.86f + rib * 0.24f);
                if (tier < 0.22f) shade *= 1.08f;

                int fr = MathHelper.clamp((int) (r * shade), 0, 255);
                int fg = MathHelper.clamp((int) (g * shade), 0, 255);
                int fb = MathHelper.clamp((int) (b * shade), 0, 255);

                int alpha = (tier > 0.92f) ? (int) ((1.0f - (tier - 0.92f) / 0.08f) * 255.0f) : 255;
                alpha = MathHelper.clamp(alpha, 40, 255);

                img.setColorArgb(x, y, (alpha << 24) | (fr << 16) | (fg << 8) | fb);
            }
        }
        return img;
    }

    private static NativeImage generateDetailedCapeTexture(int style) {
        int[] pal = STYLE_PALETTES[(style - 1) % 15];
        int cTop = pal[0];
        int cBot = pal[1];
        int w = 64;
        int h = 128;
        NativeImage img = new NativeImage(NativeImage.Format.RGBA, w, h, false);

        for (int y = 0; y != h; y++) {
            float v = y / (float) h;
            int bg = lerpColor(cTop, cBot, v);
            for (int x = 0; x != w; x++) {
                float u = x / (float) w;
                int col = bg;

                if (x <= 2 || x >= w - 3 || y <= 2 || y >= h - 3) {
                    col = lightenColor(cBot, 50);
                } else if (x == 4 || x == w - 5) {
                    col = withAlpha(lightenColor(cTop, 35), 0.75f);
                }

                float dx = (u - 0.5f) * 2.0f;
                float dy = (v - 0.45f) * 2.6f;
                float dist = MathHelper.sqrt(dx * dx + dy * dy);
                if (dist < 0.34f && dist > 0.25f) {
                    col = 0xFFFFFFFF;
                } else if (dist <= 0.16f) {
                    col = lightenColor(cBot, 60);
                }

                img.setColorArgb(x, y, col);
            }
        }
        return img;
    }

    private static NativeImage generateDetailedHaloTexture(int style) {
        int[] pal = STYLE_PALETTES[(style - 1) % 15];
        int c0 = pal[0];
        int c1 = pal[1];
        int sz = 64;
        NativeImage img = new NativeImage(NativeImage.Format.RGBA, sz, sz, false);
        float half = sz * 0.5f;

for (int y = 0; y != sz; y++) {
for (int x = 0; x != sz; x++) {
float dx = (x + 0.5f - half) / half;
float dy = (y + 0.5f - half) / half;
float dist = MathHelper.sqrt(dx * dx + dy * dy);
float ringDiff = Math.abs(dist - 0.68f);
if (ringDiff < 0.20f) {
float intensity = 1.0f - (ringDiff / 0.20f);
float ang = (float) Math.atan2(dy, dx);
int base = lerpColor(c0, c1, (MathHelper.sin(ang * 3.0f) + 1.0f) * 0.5f);
int col = lerpColor(base, 0xFFFFFFFF, intensity * 0.45f);
int alpha = MathHelper.clamp((int) (intensity * 255.0f), 0, 255);
img.setColorArgb(x, y, (alpha << 24) | (col & 0x00FFFFFF));
} else {
img.setColorArgb(x, y, 0x00000000);
}
}
}
return img;
}
private static NativeImage generateDetailedHatTexture(int style) {
int[] pal = STYLE_PALETTES[(style - 1) % 15];
int c0 = pal[0];
int c1 = pal[1];
int sz = 64;
NativeImage img = new NativeImage(NativeImage.Format.RGBA, sz, sz, false);
for (int y = 0; y != sz; y++) {
float v = y / (float) sz;
for (int x = 0; x != sz; x++) {
int base = lerpColor(c0, c1, v);
if (x <= 3 || x >= sz - 4 || y <= 3 || y >= sz - 4) {
base = lightenColor(c1, 45);
} else if (((x + y) / 4) % 2 == 0) {
base = lightenColor(base, 14);
}
if (style == 8 && v > 0.72f) {
base = 0xFFFFFFFF;
}
img.setColorArgb(x, y, base);
}
}
return img;
}
public static void renderAllPlayersInWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d cameraPos, float tickDelta) {
MinecraftClient client = MinecraftClient.getInstance();
if (client == null || client.world == null || client.player == null) return;
if (client.options.getPerspective().isFirstPerson()) return;
VisualConfig cfg = VisualConfig.INSTANCE;
if (cfg.selectedWings == 0 && cfg.selectedHalo == 0 && cfg.selectedHat == 0 && cfg.selectedCape == 0 && !cfg.chinaHatEnabled) {
return;
}
AbstractClientPlayerEntity player = client.player;
double px = MathHelper.lerp(tickDelta, player.lastRenderX, player.getX());
double py = MathHelper.lerp(tickDelta, player.lastRenderY, player.getY());
double pz = MathHelper.lerp(tickDelta, player.lastRenderZ, player.getZ());
float bodyYaw = MathHelper.lerpAngleDegrees(tickDelta, player.lastBodyYaw, player.bodyYaw);
float headYaw = MathHelper.lerpAngleDegrees(tickDelta, player.lastHeadYaw, player.headYaw);
float headPitch = MathHelper.lerpAngleDegrees(tickDelta, player.lastPitch, player.getPitch());
boolean sneaking = player.isInSneakingPose();
boolean flying = player.isGliding() || player.getAbilities().flying;
float speed = (float) player.getVelocity().horizontalLength();
boolean hasHelmet = hasHelmetEquipped(player.getEquippedStack(EquipmentSlot.HEAD));
matrices.push();
matrices.translate(px - cameraPos.x, py - cameraPos.y, pz - cameraPos.z);
renderFullCosmeticSet(matrices, consumers, cfg, bodyYaw, headYaw, headPitch, sneaking, flying, speed, hasHelmet);
matrices.pop();
}
public static void renderFullCosmeticSet(
MatrixStack matrices,
VertexConsumerProvider consumers,
VisualConfig cfg,
float bodyYaw,
float headYaw,
float headPitch,
boolean sneaking,
boolean flying,
float horizontalSpeed,
boolean hasHelmet
) {
float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
float bodyHeightOffset = sneaking ? -0.24f : 0.0f;
float bodyLeanPitch = sneaking ? 28.0f : 0.0f;
float backZ = sneaking ? -0.18f : -0.145f;
if ((cfg.selectedWings >= 1 && cfg.selectedWings <= 15) || (cfg.selectedCape >= 1 && cfg.selectedCape <= 15)) {
matrices.push();
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-bodyYaw));
matrices.translate(0.0f, 1.38f + bodyHeightOffset, backZ);
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(bodyLeanPitch));
if (cfg.selectedWings >= 1 && cfg.selectedWings <= 15) {
renderTexturedFeatheredWings(matrices, consumers, cfg.selectedWings, time, flying, horizontalSpeed);
}
if (cfg.selectedCape >= 1 && cfg.selectedCape <= 15) {
renderTexturedFlowingCape(matrices, consumers, cfg.selectedCape, time, horizontalSpeed, sneaking);
}
matrices.pop();
}
if (cfg.selectedHat != 0 || cfg.selectedHalo != 0 || cfg.chinaHatEnabled) {
matrices.push();
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-headYaw));
matrices.translate(0.0f, 1.44f + bodyHeightOffset, sneaking ? -0.06f : 0.0f);
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(headPitch));
float helmetLift = (cfg.autoFitHelmet && hasHelmet) ? 0.068f : 0.0f;
if (cfg.selectedHat >= 1 && cfg.selectedHat <= 15) {
renderStyledHat(matrices, consumers, cfg.selectedHat, helmetLift, time);
} else if (cfg.chinaHatEnabled) {
renderStyledHat(matrices, consumers, 13, helmetLift, time);
}
if (cfg.selectedHalo >= 1 && cfg.selectedHalo <= 15) {
renderStyledHalo(matrices, consumers, cfg.selectedHalo, helmetLift, time);
}
matrices.pop();
}
}
public static void renderCardPreview(MatrixStack matrices, VertexConsumerProvider consumers, int subTab, int styleIndex) {
if (subTab == 5 || subTab == 6) {
HandsAndWeaponsRenderer.renderWeaponCardPreview(matrices, consumers, subTab == 6, styleIndex);
return;
}
float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
matrices.push();
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time * 42.0f));
if (subTab == 0) {
matrices.scale(0.85f, 0.85f, 0.85f);
renderTexturedFeatheredWings(matrices, consumers, styleIndex, time, true, 0.2f);
} else if (subTab == 1) {
matrices.translate(0.0f, -0.58f, 0.0f);
matrices.scale(1.3f, 1.3f, 1.3f);
renderStyledHalo(matrices, consumers, styleIndex, 0.0f, time);
} else if (subTab == 2) {
matrices.translate(0.0f, -0.52f, 0.0f);
matrices.scale(1.3f, 1.3f, 1.3f);
renderStyledHat(matrices, consumers, styleIndex, 0.0f, time);
} else if (subTab == 4) {
matrices.translate(0.0f, 0.35f, 0.0f);
renderTexturedFlowingCape(matrices, consumers, styleIndex, time, 0.15f, false);
}
matrices.pop();
}
public static void renderCornerAiPetHud(DrawContext ctx, MinecraftClient client) {
VisualConfig cfg = VisualConfig.INSTANCE;
if (cfg.selectedPet <= 0 || cfg.selectedPet > 4 || client == null) return;
int sw = ctx.getScaledWindowWidth();
int sh = ctx.getScaledWindowHeight();
int x = (cfg.cornerPetX >= 0) ? cfg.cornerPetX : (sw - 56);
int y = (cfg.cornerPetY >= 0) ? cfg.cornerPetY : (sh - 56);
SunRender2D.drawGlassPanel(ctx, x, y, 48, 48, 12, 0xCC0B0D14);
float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
SunAiMascots.drawMascot(ctx, cfg.selectedPet, x + 24.0f, y + 22.0f, 32.0f, time);
}
private static void renderTexturedFeatheredWings(MatrixStack matrices, VertexConsumerProvider consumers, int style, float time, boolean flying, float speed) {
Identifier wingTex = resolveCosmeticTex("wings", style);
VertexConsumer vc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(wingTex));
float flapSpeed = flying ? 6.8f : (2.4f + speed * 7.0f);
float flapAmp = flying ? 26.0f : (10.0f + speed * 14.0f);
float innerFlap = MathHelper.sin(time * flapSpeed) * flapAmp;
float outerFlap = MathHelper.sin(time * flapSpeed - 0.55f) * (flapAmp * 0.65f);
for (int side = -1; side <= 1; side += 2) {
matrices.push();
matrices.translate(side * 0.06f, -0.02f, -0.01f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * (24.0f + innerFlap)));
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * -8.0f));
Matrix4f m1 = matrices.peek().getPositionMatrix();
float w1 = 0.52f;
float h1 = 0.68f;
drawDoubleSidedWingQuad(vc, m1, 0.0f, 0.14f, side * w1, 0.18f, side * w1, 0.18f - h1, 0.0f, 0.14f - h1, 0.0f, 0.50f);
matrices.translate(side * w1, 0.02f, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * (14.0f + outerFlap)));
Matrix4f m2 = matrices.peek().getPositionMatrix();
float w2 = 0.58f;
float h2 = 0.72f;
drawDoubleSidedWingQuad(vc, m2, 0.0f, 0.16f, side * w2, 0.22f, side * w2, 0.22f - h2, 0.0f, 0.16f - h2, 0.50f, 1.0f);
matrices.pop();
}
}
private static void drawDoubleSidedWingQuad(VertexConsumer vc, Matrix4f mat,
float x0, float y0, float x1, float y1,
float x2, float y2, float x3, float y3,
float u0, float u1) {
vc.vertex(mat, x0, y0, 0.0f).color(255, 255, 255, 255).texture(u0, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 0, -1);
vc.vertex(mat, x1, y1, 0.0f).color(255, 255, 255, 255).texture(u1, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 0, -1);
vc.vertex(mat, x2, y2, 0.0f).color(255, 255, 255, 255).texture(u1, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 0, -1);
vc.vertex(mat, x3, y3, 0.0f).color(255, 255, 255, 255).texture(u0, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 0, -1);
vc.vertex(mat, x3, y3, 0.002f).color(240, 244, 255, 255).texture(u0, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 0, 1);
vc.vertex(mat, x2, y2, 0.002f).color(240, 244, 255, 255).texture(u1, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 0, 1);
vc.vertex(mat, x1, y1, 0.002f).color(240, 244, 255, 255).texture(u1, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 0, 1);
vc.vertex(mat, x0, y0, 0.002f).color(240, 244, 255, 255).texture(u0, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 0, 1);
}
private static void renderTexturedFlowingCape(MatrixStack matrices, VertexConsumerProvider consumers, int style, float time, float speed, boolean sneaking) {
Identifier capeTex = resolveCosmeticTex("capes", style);
VertexConsumer vc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(capeTex));
int segs = 10;
float totalLen = 0.96f;
float segH = totalLen / segs;
float halfW = 0.25f;
matrices.push();
matrices.translate(0.0f, 0.03f, -0.015f);
float baseTilt = (sneaking ? 18.0f : 7.0f) + Math.min(48.0f, speed * 145.0f);
for (int i = 0; i != segs; i++) {
float t0 = i / (float) segs;
float t1 = (i + 1) / (float) segs;
float wave = MathHelper.sin(time * 3.8f - i * 0.55f) * (2.2f + speed * 11.0f);
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees((baseTilt / segs) + wave * 0.25f));
Matrix4f mat = matrices.peek().getPositionMatrix();
vc.vertex(mat, -halfW, 0.0f, 0.0f).color(255, 255, 255, 255).texture(0.0f, t0).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 0, -1);
vc.vertex(mat, halfW, 0.0f, 0.0f).color(255, 255, 255, 255).texture(1.0f, t0).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 0, -1);
vc.vertex(mat, halfW, -segH, 0.0f).color(255, 255, 255, 255).texture(1.0f, t1).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 0, -1);
vc.vertex(mat, -halfW, -segH, 0.0f).color(255, 255, 255, 255).texture(0.0f, t1).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 0, -1);
matrices.translate(0.0f, -segH, 0.0f);
}
matrices.pop();
}
private static void renderStyledHalo(MatrixStack matrices, VertexConsumerProvider consumers, int style, float helmetLift, float time) {
Identifier haloTex = resolveCosmeticTex("halos", style);
VertexConsumer vc = consumers.getBuffer(RenderLayers.entityTranslucent(haloTex));
float y = 0.58f + helmetLift + MathHelper.sin(time * 3.0f) * 0.022f;
matrices.push();
matrices.translate(0.0f, y, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time * 55.0f));
Matrix4f mat = matrices.peek().getPositionMatrix();
float r = 0.27f;
vc.vertex(mat, -r, 0.0f, -r).color(255, 255, 255, 255).texture(0.0f, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 1, 0);
vc.vertex(mat, r, 0.0f, -r).color(255, 255, 255, 255).texture(1.0f, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 1, 0);
vc.vertex(mat, r, 0.0f, r).color(255, 255, 255, 255).texture(1.0f, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 1, 0);
vc.vertex(mat, -r, 0.0f, r).color(255, 255, 255, 255).texture(0.0f, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 1, 0);
matrices.pop();
}
private static void renderStyledHat(MatrixStack matrices, VertexConsumerProvider consumers, int style, float helmetLift, float time) {
Identifier hatTex = resolveCosmeticTex("hats", style);
VertexConsumer vc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(hatTex));
Matrix4f mat = matrices.peek().getPositionMatrix();
float topY = 0.49f + helmetLift;
if (style <= 3) {
for (int side = -1; side <= 1; side += 2) {
float ex = side * 0.16f;
float h = (style == 3) ? 0.28f : 0.16f;
drawTexBox(vc, mat, ex, topY + h * 0.5f, 0.02f, 0.045f, h * 0.5f, 0.025f);
}
} else if (style == 4 || style == 5) {
for (int side = -1; side <= 1; side += 2) {
matrices.push();
matrices.translate(side * 0.18f, topY + 0.06f, 0.04f);
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * -22.0f));
Matrix4f hm = matrices.peek().getPositionMatrix();
drawTexBox(vc, hm, 0.0f, 0.08f, 0.0f, 0.025f, 0.09f, 0.025f);
drawTexBox(vc, hm, side * 0.03f, 0.17f, 0.02f, 0.018f, 0.06f, 0.018f);
matrices.pop();
}
} else if (style == 8) {
drawTexBox(vc, mat, 0.0f, topY + 0.03f, 0.0f, 0.27f, 0.035f, 0.27f);
drawTexBox(vc, mat, 0.0f, topY + 0.11f, 0.0f, 0.21f, 0.065f, 0.21f);
drawTexBox(vc, mat, 0.0f, topY + 0.21f, -0.03f, 0.13f, 0.055f, 0.13f);
drawTexBox(vc, mat, 0.0f, topY + 0.29f, -0.07f, 0.055f, 0.055f, 0.055f);
} else {
int segs = 28;
float rBase = 0.44f;
float peakY = topY + 0.22f;
for (int i = 0; i != segs; i++) {
float a1 = (i / (float) segs) * MathHelper.TAU + time * 0.4f;
float a2 = ((i + 1) / (float) segs) * MathHelper.TAU + time * 0.4f;
vc.vertex(mat, 0.0f, peakY, 0.0f).color(255, 255, 255, 255).texture(0.5f, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 1, 0);
vc.vertex(mat, MathHelper.cos(a1) * rBase, topY + 0.02f, MathHelper.sin(a1) * rBase).color(255, 255, 255, 255).texture(0.0f, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 1, 0);
vc.vertex(mat, MathHelper.cos(a2) * rBase, topY + 0.02f, MathHelper.sin(a2) * rBase).color(255, 255, 255, 255).texture(1.0f, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 1, 0);
vc.vertex(mat, 0.0f, peakY, 0.0f).color(255, 255, 255, 255).texture(0.5f, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 1, 0);
}
}
}
private static boolean hasHelmetEquipped(ItemStack stack) {
if (stack == null || stack.isEmpty()) return false;
EquippableComponent eq = stack.get(DataComponentTypes.EQUIPPABLE);
return eq != null && eq.slot() == EquipmentSlot.HEAD;
}
private static void drawTexBox(VertexConsumer vc, Matrix4f mat, float cx, float cy, float cz, float hx, float hy, float hz) {
float x0 = cx - hx, x1 = cx + hx, y0 = cy - hy, y1 = cy + hy, z0 = cz - hz, z1 = cz + hz;
putTexQuad(vc, mat, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 1, 0);
putTexQuad(vc, mat, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0, -1, 0);
putTexQuad(vc, mat, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0, 0, 1);
putTexQuad(vc, mat, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0, 0, -1);
putTexQuad(vc, mat, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1, 0, 0);
putTexQuad(vc, mat, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1, 0, 0);
}
private static void putTexQuad(VertexConsumer vc, Matrix4f mat,
float x1, float y1, float z1, float x2, float y2, float z2,
float x3, float y3, float z3, float x4, float y4, float z4,
float nx, float ny, float nz) {
vc.vertex(mat, x1, y1, z1).color(255, 255, 255, 255).texture(0.0f, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nx, ny, nz);
vc.vertex(mat, x2, y2, z2).color(255, 255, 255, 255).texture(0.0f, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nx, ny, nz);
vc.vertex(mat, x3, y3, z3).color(255, 255, 255, 255).texture(1.0f, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nx, ny, nz);
vc.vertex(mat, x4, y4, z4).color(255, 255, 255, 255).texture(1.0f, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nx, ny, nz);
}
private static int lerpColor(int c1, int c2, float t) {
int a = (int) MathHelper.lerp(t, (c1 >>> 24) & 0xFF, (c2 >>> 24) & 0xFF);
int r = (int) MathHelper.lerp(t, (c1 >>> 16) & 0xFF, (c2 >>> 16) & 0xFF);
int g = (int) MathHelper.lerp(t, (c1 >>> 8) & 0xFF, (c2 >>> 8) & 0xFF);
int b = (int) MathHelper.lerp(t, c1 & 0xFF, c2 & 0xFF);
return (a << 24) | (r << 16) | (g << 8) | b;
}
private static int lightenColor(int argb, int add) {
int a = (argb >>> 24) & 0xFF;
int r = Math.min(255, ((argb >>> 16) & 0xFF) + add);
int g = Math.min(255, ((argb >>> 8) & 0xFF) + add);
int b = Math.min(255, (argb & 0xFF) + add);
return (a << 24) | (r << 16) | (g << 8) | b;
}
private static int withAlpha(int argb, float alpha) {
int a = MathHelper.clamp((int) (alpha * 255.0f), 0, 255);
return (a << 24) | (argb & 0x00FFFFFF);
}
}
