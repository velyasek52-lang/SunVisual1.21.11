package com.sunvisuals.render;

import com.sunvisuals.core.VisualConfig;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.resource.Resource;
import net.minecraft.util.Arm;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class HandsAndWeaponsRenderer {

    public static final String[] SWORD_NAMES = {
            "1. Императорский", "2. Плазменный", "3. Кровавый", "4. Теневой", "5. Ангельский",
            "6. Изумрудный", "7. Неоновый", "8. Солнечный", "9. Пустотный", "10. Огненный",
            "11. Ледяной", "12. Золотой", "13. Рубиновый", "14. Сапфировый", "15. Аметистовый",
            "16. Кибер-катана", "17. Клинок Дракона", "18. Коса Смерти", "19. Звёздный", "20. Радужный",
            "21. Ледяной Экскалибур", "22. Карамельный Клинок"
    };

    public static final String[] MACE_NAMES = {
            "1. Молот Тора", "2. Солнечная Булава", "3. Пустотный Молот", "4. Огненная Булава", "5. Кибер-Молот"
    };

    private static final int[][] SWORD_PALETTES = {
            {0xFFFFD700, 0xFFFF6F00}, {0xFF00E5FF, 0xFF2979FF}, {0xFFD50000, 0xFFFF1744}, {0xFF282846, 0xFF7C4DFF},
            {0xFFFFFFFF, 0xFFB2EBF2}, {0xFF00E676, 0xFF1B5E20}, {0xFFD500F9, 0xFF00E5FF}, {0xFFFF9100, 0xFFFFEA00},
            {0xFF4527A0, 0xFFAA00FF}, {0xFFFF3D00, 0xFFFFAB00}, {0xFF80DEEA, 0xFF00B0FF}, {0xFFFFC107, 0xFFFFECB3},
            {0xFFC62828, 0xFFFF5252}, {0xFF1565C0, 0xFF448AFF}, {0xFF6A1B9A, 0xFFE040FB}, {0xFF00BFA5, 0xFF64FFDA},
            {0xFF6A1B9A, 0xFFFF0055}, {0xFF37474F, 0xFFD50000}, {0xFF283593, 0xFFFFD54F}, {0xFFFF4081, 0xFF00E5FF},
            {0xFFE0F7FA, 0xFF00B0FF}, {0xFFFF1744, 0xFFFFFFFF}
    };

    private static final int[][] MACE_PALETTES = {
            {0xFF00E5FF, 0xFFECEFF1}, {0xFFFF9100, 0xFFFFEA00}, {0xFF651FFF, 0xFFD500F9},
            {0xFFFF3D00, 0xFFFFC400}, {0xFF00E676, 0xFF00B0FF}
    };

    private static final Path PACK_SWORDS_DIR = FabricLoader.getInstance().getConfigDir().resolve("sunvisuals_cosmetics").resolve("swords");
    private static final Path PACK_MACES_DIR = FabricLoader.getInstance().getConfigDir().resolve("sunvisuals_cosmetics").resolve("maces");
    private static final Map TEX_CACHE = new HashMap();
    private static boolean dirsCreated = false;

    private static float lastYaw = 0.0f;
    private static float lastPitch = 0.0f;
    private static float swayYaw = 0.0f;
    private static float swayPitch = 0.0f;
    private static boolean swayInitialized = false;

    private static void ensurePackDirs() {
        if (dirsCreated) return;
        dirsCreated = true;
        try {
            Files.createDirectories(PACK_SWORDS_DIR);
            Files.createDirectories(PACK_MACES_DIR);
        } catch (Throwable ignored) {
        }
    }

    private static Identifier getWeaponSpriteTexture(boolean isMace, int style) {
        ensurePackDirs();
        int max = isMace ? 5 : 22;
        int idx = MathHelper.clamp(style, 1, max);
        String key = (isMace ? "mace_" : "sword_") + idx;

        if (TEX_CACHE.containsKey(key)) {
            return (Identifier) TEX_CACHE.get(key);
        }

        MinecraftClient mc = MinecraftClient.getInstance();

        // 1. Проверяем внешний .png в config/sunvisuals_cosmetics/swords/ или maces/
        Path dir = isMace ? PACK_MACES_DIR : PACK_SWORDS_DIR;
        Path externalPng = dir.resolve(idx + ".png");
        if (Files.exists(externalPng)) {
            try {
                NativeImage ni = NativeImage.read(Files.newInputStream(externalPng));
                Identifier id = Identifier.of("sunvisuals", "ext_" + key);
                mc.getTextureManager().registerTexture(id, new NativeImageBackedTexture(() -> "ext_" + key, ni));
                TEX_CACHE.put(key, id);
                return id;
            } catch (Throwable ignored) {
            }
        }

        // 2. Проверяем вшитый в мод ресурс assets/sunvisuals/textures/swords/1.png или maces/1.png
        String subFolder = isMace ? "textures/maces/" : "textures/swords/";
        Identifier embeddedAssetId = Identifier.of("sunvisuals", subFolder + idx + ".png");
        if (mc != null && mc.getResourceManager() != null) {
            Optional res = mc.getResourceManager().getResource(embeddedAssetId);
            if (res.isPresent()) {
                TEX_CACHE.put(key, embeddedAssetId);
                return embeddedAssetId;
            }
        }

        // 3. Резервная встроенная пиксель-арт текстура 32x32
        Identifier builtInId = Identifier.of("sunvisuals", "builtin_" + key);
        NativeImage img = isMace ? generateMaceSprite32(idx) : generateSwordSprite32(idx);
        mc.getTextureManager().registerTexture(builtInId, new NativeImageBackedTexture(() -> "builtin_" + key, img));
        TEX_CACHE.put(key, builtInId);
        return builtInId;
    }

    private static NativeImage generateSwordSprite32(int style) {
        int[] pal = SWORD_PALETTES[(style - 1) % 22];
        int c0 = pal[0];
        int c1 = pal[1];
        NativeImage img = new NativeImage(NativeImage.Format.RGBA, 32, 32, false);

        int hiltDark = 0xFF2B221E;
        int hiltGold = 0xFFFFD54F;
        setPx(img, 3, 28, hiltGold); setPx(img, 4, 28, hiltGold);
        setPx(img, 3, 27, hiltGold); setPx(img, 4, 27, hiltGold);
        for (int i = 5; i <= 9; i++) {
            int x = i;
            int y = 31 - i;
            setPx(img, x, y, hiltDark);
            setPx(img, x + 1, y, 0xFF4E342E);
            setPx(img, x, y - 1, 0xFF4E342E);
        }

        for (int g = -4; g <= 4; g++) {
            int gx = 10 + g;
            int gy = 21 + g;
            setPx(img, gx, gy, c0);
            setPx(img, gx + 1, gy, lightenColor(c0, 35));
            setPx(img, gx, gy - 1, darkenColor(c0, 35));
        }

        int bladeSteps = 18;
        for (int s = 0; s <= bladeSteps; s++) {
            float t = s / (float) bladeSteps;
            int bx = 11 + s;
            int by = 20 - s;
            int coreCol = lerpColor(c0, c1, t);
            if (style == 22) {
                coreCol = ((s / 2) % 2 == 0) ? 0xFFFF1744 : 0xFFFFFFFF;
            }
            int edgeLight = lightenColor(coreCol, 55);
            int edgeDark = darkenColor(coreCol, 40);

            setPx(img, bx, by, 0xFFFFFFFF);
            if (s < bladeSteps - 1) {
                setPx(img, bx + 1, by, edgeLight);
                setPx(img, bx, by - 1, edgeLight);
            }
            if (s < bladeSteps - 3) {
                setPx(img, bx + 2, by, coreCol);
                setPx(img, bx, by - 2, coreCol);
                setPx(img, bx + 1, by - 1, coreCol);
            }
            if (s < bladeSteps - 6 && style != 16) {
                setPx(img, bx + 2, by - 1, edgeDark);
                setPx(img, bx + 1, by - 2, edgeDark);
            }
        }

        if (style == 18) {
            for (int k = 1; k <= 6; k++) {
                setPx(img, 28 - k, 2 + k / 2, c1);
                setPx(img, 28 - k, 3 + k / 2, lightenColor(c1, 45));
            }
        }
        return img;
    }

    private static NativeImage generateMaceSprite32(int style) {
        int[] pal = MACE_PALETTES[(style - 1) % 5];
        int c0 = pal[0];
        int c1 = pal[1];
        NativeImage img = new NativeImage(NativeImage.Format.RGBA, 32, 32, false);

        for (int i = 3; i <= 18; i++) {
            int x = i;
            int y = 31 - i;
            setPx(img, x, y, 0xFF3E2723);
            setPx(img, x + 1, y, 0xFF5D4037);
            setPx(img, x, y - 1, 0xFF5D4037);
        }

        for (int dy = -5; dy <= 5; dy++) {
            for (int dx = -5; dx <= 5; dx++) {
                if (Math.abs(dx) + Math.abs(dy) <= 7) {
                    int px = 22 + dx;
                    int py = 9 + dy;
                    float dist = (Math.abs(dx) + Math.abs(dy)) / 7.0f;
                    int col = lerpColor(c1, c0, dist);
                    if (Math.abs(dx) == 5 || Math.abs(dy) == 5) col = 0xFFFFFFFF;
                    setPx(img, px, py, col);
                }
            }
        }
        return img;
    }

    private static void setPx(NativeImage img, int x, int y, int argb) {
        if (x >= 0 && x < 32 && y >= 0 && y < 32) {
            img.setColorArgb(x, y, argb);
        }
    }

    private static void updateCameraSway() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.player == null) return;
        AbstractClientPlayerEntity player = mc.player;
        float yaw = player.getYaw();
        float pitch = player.getPitch();
        if (!swayInitialized) {
            swayInitialized = true;
            lastYaw = yaw;
            lastPitch = pitch;
            return;
        }
        float dYaw = MathHelper.wrapDegrees(yaw - lastYaw);
        float dPitch = pitch - lastPitch;
        lastYaw = yaw;
        lastPitch = pitch;

        swayYaw = MathHelper.clamp(swayYaw * 0.84f - dYaw * 0.28f, -14.0f, 14.0f);
        swayPitch = MathHelper.clamp(swayPitch * 0.84f - dPitch * 0.25f, -12.0f, 12.0f);
    }

public static void applyPunchyHandTransform(MatrixStack matrices, Arm arm, float swingProgress) {
VisualConfig cfg = VisualConfig.INSTANCE;
int side = (arm == Arm.RIGHT) ? 1 : -1;
if (arm == Arm.RIGHT) {
updateCameraSway();
}
matrices.translate(
side * cfg.viewModelOffsetX,
cfg.viewModelOffsetY,
cfg.viewModelOffsetZ
);
MinecraftClient mc = MinecraftClient.getInstance();
if (cfg.handCameraSway) {
float velY = (mc != null && mc.player != null)
? MathHelper.clamp((float) mc.player.getVelocity().y * 0.08f, -0.06f, 0.06f)
: 0.0f;
matrices.translate(swayYaw * 0.004f, swayPitch * 0.004f - velY, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(swayYaw * 0.9f));
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(swayPitch * 0.8f));
}
if (cfg.punchyHandsEnabled && cfg.hmiHandWithItems && mc != null && mc.player != null) {
ItemStack held = (arm == mc.player.getMainArm()) ? mc.player.getMainHandStack() : mc.player.getOffHandStack();
if (!held.isEmpty()) {
renderHmi3DArmHoldingItem(matrices, mc.player, arm, cfg);
}
}
if (!cfg.punchyHandsEnabled) return;
float stiff = cfg.punchySpringStiffness;
float impact = MathHelper.sin(MathHelper.sqrt(swingProgress) * MathHelper.PI);
float recoil = MathHelper.sin(swingProgress * MathHelper.TAU) * 0.18f * stiff;
switch (cfg.swingAnimationMode) {
case 2 -> {
matrices.translate(-side * impact * 0.22f, -impact * 0.12f, -impact * 0.20f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * impact * 32.0f));
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * -impact * 38.0f));
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-impact * 32.0f + recoil * 35.0f));
}
case 3 -> {
float spin = swingProgress * 360.0f;
matrices.translate(0.0f, impact * 0.06f, -impact * 0.28f);
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-spin));
}
case 4 -> {
matrices.translate(0.0f, impact * 0.14f - swingProgress * 0.18f, -impact * 0.30f);
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-impact * 68.0f));
}
default -> {
matrices.translate(-side * impact * 0.18f, impact * 0.06f + recoil * 0.12f, -impact * 0.36f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * -impact * 18.0f));
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * -impact * 22.0f));
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-impact * 42.0f + recoil * 48.0f));
}
}
}
private static void renderHmi3DArmHoldingItem(MatrixStack matrices, AbstractClientPlayerEntity player, Arm arm, VisualConfig cfg) {
MinecraftClient mc = MinecraftClient.getInstance();
if (mc == null || mc.getBufferBuilders() == null) return;
int side = (arm == Arm.RIGHT) ? 1 : -1;
matrices.push();
matrices.translate(side * 0.56f, -0.66f, -0.68f);
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-54.0f));
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * 18.0f));
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * -10.0f));
Identifier skinTex = player.getSkin().body().texturePath();
VertexConsumerProvider.Immediate immediate = mc.getBufferBuilders().getEntityVertexConsumers();
VertexConsumer skinVc = immediate.getBuffer(RenderLayers.entityTranslucent(skinTex));
Matrix4f mat = matrices.peek().getPositionMatrix();
float w = 0.095f;
float len = 0.54f;
int light = 0xF000F0;
drawSkinBox(skinVc, mat, -w, 0.0f, -w, w, len, w, 0.6875f, 0.3125f, 0.75f, 0.50f, light);
if (!cfg.punchyHideSleeve) {
float sw = w + 0.012f;
drawSkinBox(skinVc, mat, -sw, 0.0f, -sw, sw, len * 0.60f, sw, 0.6875f, 0.5625f, 0.75f, 0.75f, light);
}
matrices.pop();
}
public static boolean shouldRenderCustomWeapon(ItemStack item) {
if (item == null || item.isEmpty()) return false;
VisualConfig cfg = VisualConfig.INSTANCE;
if (item.isIn(ItemTags.SWORDS) && cfg.customSwordStyle != 0) return true;
return item.isOf(Items.MACE) && cfg.customMaceStyle != 0;
}
public static void renderCustomWeapon(MatrixStack matrices, VertexConsumerProvider consumers, ItemStack item, Arm arm, float swingProgress) {
VisualConfig cfg = VisualConfig.INSTANCE;
int side = (arm == Arm.RIGHT) ? 1 : -1;
boolean isMace = item.isOf(Items.MACE);
int style = isMace ? cfg.customMaceStyle : cfg.customSwordStyle;
Identifier spriteTex = getWeaponSpriteTexture(isMace, style);
VertexConsumer vc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(spriteTex));
matrices.push();
matrices.translate(side * 0.56f, -0.34f, -0.72f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * 86.0f));
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * -42.0f));
Matrix4f mat = matrices.peek().getPositionMatrix();
float s = 0.44f;
vc.vertex(mat, -s, -s, 0.0f).color(255, 255, 255, 255).texture(0.0f, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 0, 1);
vc.vertex(mat, s, -s, 0.0f).color(255, 255, 255, 255).texture(1.0f, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 0, 1);
vc.vertex(mat, s, s, 0.0f).color(255, 255, 255, 255).texture(1.0f, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 0, 1);
vc.vertex(mat, -s, s, 0.0f).color(255, 255, 255, 255).texture(0.0f, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 0, 1);
matrices.pop();
}
public static void renderWeaponCardPreview(MatrixStack matrices, VertexConsumerProvider consumers, boolean isMace, int style) {
Identifier spriteTex = getWeaponSpriteTexture(isMace, style);
VertexConsumer vc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(spriteTex));
float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
matrices.push();
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time * 55.0f));
Matrix4f mat = matrices.peek().getPositionMatrix();
float s = 0.65f;
vc.vertex(mat, -s, -s, 0.0f).color(255, 255, 255, 255).texture(0.0f, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 0, 1);
vc.vertex(mat, s, -s, 0.0f).color(255, 255, 255, 255).texture(1.0f, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 0, 1);
vc.vertex(mat, s, s, 0.0f).color(255, 255, 255, 255).texture(1.0f, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 0, 1);
vc.vertex(mat, -s, s, 0.0f).color(255, 255, 255, 255).texture(0.0f, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 0, 1);
matrices.pop();
}
private static void drawSkinBox(VertexConsumer vc, Matrix4f mat, float x0, float y0, float z0, float x1, float y1, float z1, float u0, float v0, float u1, float v1, int light) {
skinQuad(vc, mat, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, u0, v0, u1, v1, light, 0, 1, 0);
skinQuad(vc, mat, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, u0, v0, u1, v1, light, 0, -1, 0);
skinQuad(vc, mat, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, u0, v0, u1, v1, light, 0, 0, 1);
skinQuad(vc, mat, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, u0, v0, u1, v1, light, 0, 0, -1);
skinQuad(vc, mat, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, u0, v0, u1, v1, light, -1, 0, 0);
skinQuad(vc, mat, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, u0, v0, u1, v1, light, 1, 0, 0);
}
private static void skinQuad(VertexConsumer vc, Matrix4f mat,
float x1, float y1, float z1, float x2, float y2, float z2,
float x3, float y3, float z3, float x4, float y4, float z4,
float u0, float v0, float u1, float v1, int light, float nx, float ny, float nz) {
vc.vertex(mat, x1, y1, z1).color(255, 255, 255, 255).texture(u0, v0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(nx, ny, nz);
vc.vertex(mat, x2, y2, z2).color(255, 255, 255, 255).texture(u0, v1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(nx, ny, nz);
vc.vertex(mat, x3, y3, z3).color(255, 255, 255, 255).texture(u1, v1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(nx, ny, nz);
vc.vertex(mat, x4, y4, z4).color(255, 255, 255, 255).texture(u1, v0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(nx, ny, nz);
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
private static int darkenColor(int argb, int sub) {
int a = (argb >>> 24) & 0xFF;
int r = Math.max(0, ((argb >>> 16) & 0xFF) - sub);
int g = Math.max(0, ((argb >>> 8) & 0xFF) - sub);
int b = Math.max(0, (argb & 0xFF) - sub);
return (a << 24) | (r << 16) | (g << 8) | b;
}
}
