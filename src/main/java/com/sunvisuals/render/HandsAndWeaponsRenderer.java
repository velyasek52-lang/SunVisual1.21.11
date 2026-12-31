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
import net.minecraft.util.Arm;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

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
            {0xFFFFD700, 0xFFFF6F00}, {0xFF00E5FF, 0xFF2979FF}, {0xFFD50000, 0xFFFF1744}, {0xFF1A1A2E, 0xFF6200EA},
            {0xFFFFFFFF, 0xFFE0F7FA}, {0xFF00E676, 0xFF1B5E20}, {0xFFD500F9, 0xFF00E5FF}, {0xFFFF9100, 0xFFFFEA00},
            {0xFF311B92, 0xFFAA00FF}, {0xFFFF3D00, 0xFFFFAB00}, {0xFF80DEEA, 0xFF00B0FF}, {0xFFFFC107, 0xFFFFECB3},
            {0xFFC62828, 0xFFFF5252}, {0xFF1565C0, 0xFF448AFF}, {0xFF6A1B9A, 0xFFE040FB}, {0xFF00BFA5, 0xFF64FFDA},
            {0xFF4A148C, 0xFFFF0055}, {0xFF212121, 0xFFB71C1C}, {0xFF1A237E, 0xFFFFD54F}, {0xFFFF4081, 0xFF00E5FF},
            {0xFFE0F7FA, 0xFF00B0FF}, {0xFFFF1744, 0xFFFFFFFF}
    };

    private static final int[][] MACE_PALETTES = {
            {0xFF00E5FF, 0xFFECEFF1}, {0xFFFF9100, 0xFFFFEA00}, {0xFF651FFF, 0xFFD500F9},
            {0xFFFF3D00, 0xFFFFC400}, {0xFF00E676, 0xFF00B0FF}
    };

    private static final Identifier TEX_GOLD = Identifier.of("minecraft", "textures/block/gold_block.png");
    private static final Identifier TEX_NETHERITE = Identifier.of("minecraft", "textures/block/netherite_block.png");

    private static final Path PACK_SWORDS_DIR = FabricLoader.getInstance().getConfigDir().resolve("sunvisuals_cosmetics").resolve("swords");
    private static final Path PACK_MACES_DIR = FabricLoader.getInstance().getConfigDir().resolve("sunvisuals_cosmetics").resolve("maces");
    private static final Map CUSTOM_PNG_CACHE = new HashMap();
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

    private static Identifier getCustomPngTexture(boolean isMace, int style) {
        ensurePackDirs();
        String key = (isMace ? "mace_" : "sword_") + style;
        if (CUSTOM_PNG_CACHE.containsKey(key)) {
            return (Identifier) CUSTOM_PNG_CACHE.get(key);
        }
        Path dir = isMace ? PACK_MACES_DIR : PACK_SWORDS_DIR;
        Path pngFile = dir.resolve(style + ".png");
        if (!Files.exists(pngFile)) {
            CUSTOM_PNG_CACHE.put(key, null);
            return null;
        }
        try {
            NativeImage ni = NativeImage.read(Files.newInputStream(pngFile));
            Identifier id = Identifier.of("sunvisuals", "pack_" + key);
            MinecraftClient.getInstance().getTextureManager().registerTexture(id, new NativeImageBackedTexture(() -> "pack_" + key, ni));
            CUSTOM_PNG_CACHE.put(key, id);
            return id;
        } catch (Throwable ignored) {
            CUSTOM_PNG_CACHE.put(key, null);
            return null;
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

        // HMI: 3D-рука со скином держит любой предмет в руке и двигается по физике
        if (cfg.punchyHandsEnabled && cfg.hmiHandWithItems && mc != null && mc.player != null) {
            ItemStack held = (arm == mc.player.getMainArm()) ? mc.player.getMainHandStack() : mc.player.getOffHandStack();
            if (!held.isEmpty()) {
                renderHmi3DArmHoldingItem(matrices, mc.player, arm, held, cfg);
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

    private static void renderHmi3DArmHoldingItem(MatrixStack matrices, AbstractClientPlayerEntity player, Arm arm, ItemStack held, VisualConfig cfg) {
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
matrices.push();
matrices.translate(side * 0.52f, -0.44f, -0.72f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * 45.0f));
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-12.0f));
matrices.scale(0.85f, 0.85f, 0.85f);
// Проверяем, закинул ли игрок свой .png из ресурспака в config/sunvisuals_cosmetics/swords/ или maces/
Identifier customPng = getCustomPngTexture(isMace, style);
if (customPng != null) {
VertexConsumer vc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(customPng));
Matrix4f mat = matrices.peek().getPositionMatrix();
matrices.translate(0.0f, 0.45f, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(90.0f));
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-45.0f));
float s = 0.52f;
vc.vertex(mat, -s, -s, 0.0f).color(255, 255, 255, 255).texture(0.0f, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 0, 1);
vc.vertex(mat, s, -s, 0.0f).color(255, 255, 255, 255).texture(1.0f, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 0, 1);
vc.vertex(mat, s, s, 0.0f).color(255, 255, 255, 255).texture(1.0f, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 0, 1);
vc.vertex(mat, -s, s, 0.0f).color(255, 255, 255, 255).texture(0.0f, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 0, 1);
} else if (isMace) {
render3DMaceModel(matrices, consumers, style);
} else {
render3DSwordModel(matrices, consumers, style);
}
matrices.pop();
}
public static void renderWeaponCardPreview(MatrixStack matrices, VertexConsumerProvider consumers, boolean isMace, int style) {
float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
matrices.push();
matrices.translate(0.0f, -0.45f, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time * 55.0f));
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-25.0f));
matrices.scale(1.1f, 1.1f, 1.1f);
if (isMace) {
render3DMaceModel(matrices, consumers, style);
} else {
render3DSwordModel(matrices, consumers, style);
}
matrices.pop();
}
public static void render3DSwordModel(MatrixStack matrices, VertexConsumerProvider consumers, int style) {
int idx = MathHelper.clamp(style - 1, 0, 21);
int pal0 = SWORD_PALETTES[idx][0];
int pal1 = SWORD_PALETTES[idx][1];
float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
VertexConsumer hiltVc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(TEX_NETHERITE));
VertexConsumer goldVc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(TEX_GOLD));
VertexConsumer glowVc = consumers.getBuffer(RenderLayers.lightning());
drawTexBox(matrices, goldVc, 0.0f, -0.02f, 0.0f, 0.032f, 0.032f, 0.032f, pal0);
drawTexBox(matrices, hiltVc, 0.0f, 0.08f, 0.0f, 0.020f, 0.085f, 0.020f, 0xFFFFFFFF);
drawTexBox(matrices, goldVc, 0.0f, 0.18f, 0.0f, 0.165f, 0.022f, 0.032f, pal0);
for (int side = -1; side <= 1; side += 2) {
matrices.push();
matrices.translate(side * 0.16f, 0.19f, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 28.0f));
drawGlowBox(matrices, glowVc, 0.0f, 0.025f, 0.0f, 0.042f, 0.018f, 0.025f, pal1);
matrices.pop();
}
float bladeLen = 0.84f;
int bladeSegments = 6;
for (int i = 0; i != bladeSegments; i++) {
float t = i / (float) bladeSegments;
int segCol = lerpColor(pal0, pal1, t);
float y0 = 0.20f + t * bladeLen;
float segH = (bladeLen / bladeSegments) * 0.52f;
float w = 0.052f * (1.0f - t * 0.24f);
drawTexBox(matrices, goldVc, 0.0f, y0 + segH, 0.0f, w * 0.55f, segH, 0.015f, 0xFFFFFFFF);
drawGlowBox(matrices, glowVc, 0.0f, y0 + segH, 0.0f, w, segH, 0.008f, segCol);
if (style == 21) {
float orbit = time * 4.5f + i * 1.1f;
drawGlowBox(matrices, glowVc, MathHelper.cos(orbit) * 0.09f, y0 + segH, MathHelper.sin(orbit) * 0.09f, 0.015f, 0.015f, 0.015f, 0xFFE0F7FA);
} else if (style == 22) {
int candyCol = (i % 2 == 0) ? 0xFFFF1744 : 0xFFFFFFFF;
drawGlowBox(matrices, glowVc, 0.0f, y0 + segH, 0.0f, w * 1.08f, segH * 0.85f, 0.011f, candyCol);
}
}
drawGlowBox(matrices, glowVc, 0.0f, 0.20f + bladeLen + 0.045f, 0.0f, 0.026f, 0.048f, 0.008f, pal1);
if (style == 18) {
matrices.push();
matrices.translate(0.18f, 0.96f, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-24.0f));
drawGlowBox(matrices, glowVc, 0.14f, 0.0f, 0.0f, 0.24f, 0.038f, 0.010f, pal1);
matrices.pop();
}
}
public static void render3DMaceModel(MatrixStack matrices, VertexConsumerProvider consumers, int style) {
int idx = MathHelper.clamp(style - 1, 0, 4);
int pal0 = MACE_PALETTES[idx][0];
int pal1 = MACE_PALETTES[idx][1];
float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
VertexConsumer shaftVc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(TEX_NETHERITE));
VertexConsumer goldVc = consumers.getBuffer(RenderLayers.entityCutoutNoCull(TEX_GOLD));
VertexConsumer glowVc = consumers.getBuffer(RenderLayers.lightning());
drawTexBox(matrices, shaftVc, 0.0f, 0.36f, 0.0f, 0.025f, 0.38f, 0.025f, 0xFFFFFFFF);
drawTexBox(matrices, goldVc, 0.0f, -0.02f, 0.0f, 0.036f, 0.032f, 0.036f, pal0);
float headY = 0.78f;
drawTexBox(matrices, shaftVc, 0.0f, headY, 0.0f, 0.145f, 0.135f, 0.145f, 0xFFFFFFFF);
drawGlowBox(matrices, glowVc, 0.0f, headY, 0.0f, 0.165f, 0.032f, 0.165f, pal0);
for (int i = 0; i != 4; i++) {
float ang = i * MathHelper.HALF_PI + time * 1.2f;
matrices.push();
matrices.translate(0.0f, headY, 0.0f);
matrices.multiply(RotationAxis.POSITIVE_Y.rotation(ang));
drawGlowBox(matrices, glowVc, 0.18f, 0.0f, 0.0f, 0.048f, 0.028f, 0.028f, pal1);
matrices.pop();
}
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
private static void drawTexBox(MatrixStack matrices, VertexConsumer vc, float cx, float cy, float cz, float hx, float hy, float hz, int argb) {
Matrix4f mat = matrices.peek().getPositionMatrix();
float x0 = cx - hx, x1 = cx + hx, y0 = cy - hy, y1 = cy + hy, z0 = cz - hz, z1 = cz + hz;
int a = (argb >>> 24) & 0xFF, r = (argb >>> 16) & 0xFF, g = (argb >>> 8) & 0xFF, b = argb & 0xFF;
texQuad(vc, mat, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, r, g, b, a, 0, 1, 0);
texQuad(vc, mat, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r, g, b, a, 0, -1, 0);
texQuad(vc, mat, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b, a, 0, 0, 1);
texQuad(vc, mat, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r, g, b, a, 0, 0, -1);
texQuad(vc, mat, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, b, a, -1, 0, 0);
texQuad(vc, mat, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r, g, b, a, 1, 0, 0);
}
private static void texQuad(VertexConsumer vc, Matrix4f mat,
float x1, float y1, float z1, float x2, float y2, float z2,
float x3, float y3, float z3, float x4, float y4, float z4,
int r, int g, int b, int a, float nx, float ny, float nz) {
vc.vertex(mat, x1, y1, z1).color(r, g, b, a).texture(0.0f, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nx, ny, nz);
vc.vertex(mat, x2, y2, z2).color(r, g, b, a).texture(0.0f, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nx, ny, nz);
vc.vertex(mat, x3, y3, z3).color(r, g, b, a).texture(1.0f, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nx, ny, nz);
vc.vertex(mat, x4, y4, z4).color(r, g, b, a).texture(1.0f, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nx, ny, nz);
}
private static void drawGlowBox(MatrixStack matrices, VertexConsumer vc, float cx, float cy, float cz, float hx, float hy, float hz, int col) {
Matrix4f mat = matrices.peek().getPositionMatrix();
float x0 = cx - hx, x1 = cx + hx, y0 = cy - hy, y1 = cy + hy, z0 = cz - hz, z1 = cz + hz;
int a = (col >>> 24) & 0xFF, r = (col >>> 16) & 0xFF, g = (col >>> 8) & 0xFF, b = col & 0xFF;
glowQuad(vc, mat, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, r, g, b, a);
glowQuad(vc, mat, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r, g, b, a);
glowQuad(vc, mat, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b, a);
glowQuad(vc, mat, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r, g, b, a);
glowQuad(vc, mat, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, b, a);
glowQuad(vc, mat, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r, g, b, a);
}
private static void glowQuad(VertexConsumer vc, Matrix4f mat,
float x1, float y1, float z1, float x2, float y2, float z2,
float x3, float y3, float z3, float x4, float y4, float z4,
int r, int g, int b, int a) {
vc.vertex(mat, x1, y1, z1).color(r, g, b, a);
vc.vertex(mat, x2, y2, z2).color(r, g, b, a);
vc.vertex(mat, x3, y3, z3).color(r, g, b, a);
vc.vertex(mat, x4, y4, z4).color(r, g, b, a);
}
private static int lerpColor(int c1, int c2, float t) {
int a = (int) MathHelper.lerp(t, (c1 >>> 24) & 0xFF, (c2 >>> 24) & 0xFF);
int r = (int) MathHelper.lerp(t, (c1 >>> 16) & 0xFF, (c2 >>> 16) & 0xFF);
int g = (int) MathHelper.lerp(t, (c1 >>> 8) & 0xFF, (c2 >>> 8) & 0xFF);
int b = (int) MathHelper.lerp(t, c1 & 0xFF, c2 & 0xFF);
return (a << 24) | (r << 16) | (g << 8) | b;
}
}
