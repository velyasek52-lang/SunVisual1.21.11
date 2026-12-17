package com.sunvisuals;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.io.File;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SunGeoEngine {

    public static final File CUSTOM_DIR = new File(FabricLoader.getInstance().getConfigDir().toFile(), "sunvisuals/custom_cosmetics");

    public static final String[] GEO_WING_NAMES = {
            "Выкл", "Феникс", "Сакура", "Демон Бездны",
            "Серафим (6 крыльев)", "Кибер-Лезвия", "Дракон Края", "Ледяной Валькирия",
            "Кристалл Аметиста", "Неоновый Импульс", "Теневой Ворон", "Изумрудный Вихрь",
            "Кровавый Серафим", "Звёздная Пыль", "Меха-Турбины", "Костяные Крылья"
    };

    public static final String[] GEO_HAT_NAMES = {
            "Выкл", "Шляпа Лягушки", "Корона Императора", "Нимб Ангела",
            "Рога Демона", "Кибер-Визор", "Ушки Неко", "Шляпа Мага",
            "Самурайский Кабуто", "Кристалл Над Головой", "Чёртик-Рожки", "Пламенный Венец",
            "Ледяная Диадема", "Орбита Сатурна", "Ушки Зайца", "Маска Кицунэ"
    };

    public static final String[] GEO_CAPE_NAMES = {
            "Выкл", "Королевский Плащ", "Катана за спиной", "Две Катаны (Крест)",
            "Реактивный Джетпак", "Кристальный Рюкзак", "Плащ Сакуры", "Звёздный Космос",
            "Кибер-Плащ", "Плащ Феникса", "Теневой Шарф"
    };

    public static final String[] GEO_PET_NAMES = {
            "Выкл", "Огненный Чёртик", "Дракончик Энда", "Мини-Призрак",
            "Сфера Дрона", "Огненный Блейз", "Кристальный Куб", "Снеговичок",
            "Мини-Аксолотль", "Мини-Эндермен", "Мини-Скелет"
    };

    public static class GeoCube {
        public final float x1, y1, z1, x2, y2, z2;
        public final float pivX, pivY, pivZ;
        public final float rotX, rotY, rotZ;
        public final float u, v;
        public final int colorTint;
        public final int alpha;

        public GeoCube(float origX, float origY, float origZ, float sizeX, float sizeY, float sizeZ,
                       float pivX, float pivY, float pivZ, float rotX, float rotY, float rotZ,
                       float inflate, float u, float v, int colorTint, int alpha) {
            float inf = inflate / 16.0f;
            this.x1 = -(origX + sizeX) / 16.0f - inf;
            this.x2 = -origX / 16.0f + inf;
            this.y1 = origY / 16.0f - inf;
            this.y2 = (origY + sizeY) / 16.0f + inf;
            this.z1 = origZ / 16.0f - inf;
            this.z2 = (origZ + sizeZ) / 16.0f + inf;
            this.pivX = -pivX / 16.0f;
            this.pivY = pivY / 16.0f;
            this.pivZ = pivZ / 16.0f;
            this.rotX = -rotX;
            this.rotY = -rotY;
            this.rotZ = rotZ;
            this.u = u;
            this.v = v;
            this.colorTint = colorTint;
            this.alpha = alpha;
        }
    }

    public static class GeoBone {
        public final String name;
        public String parentName;
        public float pivX, pivY, pivZ;
        public float rotX, rotY, rotZ;
        public final List<GeoCube> cubes = new ArrayList<>();
        public final List<GeoBone> children = new ArrayList<>();

        public GeoBone(String name) {
            this.name = name;
        }
    }

    public static class GeoModel {
        public final String id;
        public final String displayName;
        public final int texWidth;
        public final int texHeight;
        public final Identifier textureId;
        public final List<GeoBone> rootBones = new ArrayList<>();

        public GeoModel(String id, String displayName, int texWidth, int texHeight, Identifier textureId) {
            this.id = id;
            this.displayName = displayName;
            this.texWidth = texWidth;
            this.texHeight = texHeight;
            this.textureId = textureId;
        }
    }

    private static final Map<String, GeoModel> BUILTIN_CACHE = new HashMap<>();
    public static final List<GeoModel> CUSTOM_USER_MODELS = new ArrayList<>();
    private static boolean initialized = false;

    public static void init() {
        if (initialized) return;
        initialized = true;
        CUSTOM_DIR.mkdirs();
        reloadCustomModels();
    }

    public static void reloadCustomModels() {
        CUSTOM_USER_MODELS.clear();
        if (!CUSTOM_DIR.exists()) return;
        File[] files = CUSTOM_DIR.listFiles((dir, name) -> name.endsWith(".geo.json"));
        if (files == null) return;

        MinecraftClient client = MinecraftClient.getInstance();
        for (File f : files) {
            try {
                String json = Files.readString(f.toPath(), StandardCharsets.UTF_8);
                String baseName = f.getName().replace(".geo.json", "");
                Identifier texId = null;
                File pngFile = new File(CUSTOM_DIR, baseName + ".png");
                if (pngFile.exists() && client != null) {
                    try (FileInputStream fis = new FileInputStream(pngFile)) {
                        NativeImage img = NativeImage.read(fis);
                        texId = Identifier.of("sunvisuals", "custom_geo_" + Math.abs(baseName.hashCode()));
                        client.getTextureManager().registerTexture(texId, new NativeImageBackedTexture(() -> baseName, img));
                    }
                }
                GeoModel parsed = parseBlockbenchJson(baseName, baseName, json, texId, 0xFFFFFFFF);
                if (parsed != null) {
                    CUSTOM_USER_MODELS.add(parsed);
                }
            } catch (Exception ignored) {}
        }
    }

    public static GeoModel parseBlockbenchJson(String id, String displayName, String rawJson, Identifier texId, int defaultTint) {
        try {
            JsonObject root = JsonParser.parseString(rawJson).getAsJsonObject();
            JsonArray geoArr = root.getAsJsonArray("minecraft:geometry");
            if (geoArr == null || geoArr.isEmpty()) return null;

            JsonObject geo = geoArr.get(0).getAsJsonObject();
            JsonObject desc = geo.getAsJsonObject("description");
            int tw = (desc != null && desc.has("texture_width")) ? desc.get("texture_width").getAsInt() : 64;
            int th = (desc != null && desc.has("texture_height")) ? desc.get("texture_height").getAsInt() : 64;

            GeoModel model = new GeoModel(id, displayName, tw, th, texId);
            JsonArray bonesArr = geo.getAsJsonArray("bones");
            if (bonesArr == null) return model;

            Map<String, GeoBone> boneMap = new HashMap<>();
            List<GeoBone> allBones = new ArrayList<>();

            for (JsonElement el : bonesArr) {
                JsonObject bObj = el.getAsJsonObject();
                String bName = bObj.get("name").getAsString();
                GeoBone bone = new GeoBone(bName);
                if (bObj.has("parent")) bone.parentName = bObj.get("parent").getAsString();

                float[] piv = readVec3(bObj, "pivot");
                bone.pivX = -piv[0] / 16.0f;
                bone.pivY = piv[1] / 16.0f;
                bone.pivZ = piv[2] / 16.0f;

                float[] rot = readVec3(bObj, "rotation");
                bone.rotX = -rot[0];
                bone.rotY = -rot[1];
                bone.rotZ = rot[2];

                float boneInflate = bObj.has("inflate") ? bObj.get("inflate").getAsFloat() : 0.0f;

                if (bObj.has("cubes")) {
                    for (JsonElement cEl : bObj.getAsJsonArray("cubes")) {
                        JsonObject cObj = cEl.getAsJsonObject();
                        float[] orig = readVec3(cObj, "origin");
                        float[] size = readVec3(cObj, "size");
                        float[] cPiv = cObj.has("pivot") ? readVec3(cObj, "pivot") : piv;
                        float[] cRot = readVec3(cObj, "rotation");
                        float inf = cObj.has("inflate") ? cObj.get("inflate").getAsFloat() : boneInflate;

                        float u = 0, v = 0;
                        if (cObj.has("uv") && cObj.get("uv").isJsonArray()) {
                            JsonArray uvArr = cObj.getAsJsonArray("uv");
                            if (uvArr.size() >= 2) {
                                u = uvArr.get(0).getAsFloat();
                                v = uvArr.get(1).getAsFloat();
                            }
                        }
                        int tint = defaultTint;
                        if (cObj.has("tint")) {
                            String hex = cObj.get("tint").getAsString().replace("#", "");
                            tint = (int) Long.parseLong(hex, 16) | 0xFF000000;
                        }
                        int alpha = cObj.has("alpha") ? cObj.get("alpha").getAsInt() : 255;

                        bone.cubes.add(new GeoCube(orig[0], orig[1], orig[2], size[0], size[1], size[2],
                                cPiv[0], cPiv[1], cPiv[2], cRot[0], cRot[1], cRot[2], inf, u, v, tint, alpha));
                    }
                }
                boneMap.put(bName, bone);
                allBones.add(bone);
}
for (GeoBone b : allBones) {
if (b.parentName != null && boneMap.containsKey(b.parentName)) {
boneMap.get(b.parentName).children.add(b);
} else {
model.rootBones.add(b);
}
}
return model;
} catch (Exception e) {
return null;
}
}
private static float[] readVec3(JsonObject obj, String key) {
if (obj.has(key) && obj.get(key).isJsonArray()) {
JsonArray a = obj.getAsJsonArray(key);
if (a.size() >= 3) {
return new float[]{a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()};
}
}
return new float[]{0f, 0f, 0f};
}
public static void renderAllGeoCosmetics(MatrixStack matrices, VertexConsumerProvider consumers, PlayerEntity p,
Vec3d camPos, SunVisualsClient.ModConfig cfg, long now, float tickDelta, int accent) {
init();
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
VertexConsumer quadVc = consumers.getBuffer(RenderLayers.debugQuads());
if (cfg.wingType > 0) {
int wIdx = MathHelper.clamp(cfg.wingType, 1, GEO_WING_NAMES.length - 1);
int pCol = SunModels3D.resolvePartColor(cfg.wingColorMode, cfg.wingCustomColor, getWingPrimary(wIdx, accent), 0.0f);
int sCol = SunModels3D.resolvePartColor(cfg.wingColorMode, SunModels3D.blendColor(cfg.wingCustomColor, 0xFFFFFFFF, 0.45f) | 0xFF000000, getWingSecondary(wIdx, accent), 0.25f);
GeoModel wingModel = getBuiltinWingModel(wIdx);
matrices.push();
matrices.translate(px - camPos.x, py + (gliding ? 0.35 : sneakY) - camPos.y, pz - camPos.z);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-bodyYaw));
if (gliding) {
matrices.translate(0.0, 0.42, 0.0);
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(78.0f));
matrices.translate(0.0, -1.2, 0.0);
}
matrices.scale(sc, sc, sc);
float flap = SunModels3D.fastSin(now / (gliding ? 135.0 : 210.0)) * (gliding ? 16.0f : 24.0f);
renderGeoModel(matrices, consumers, quadVc, wingModel, pCol, sCol, flap, 0f, now);
matrices.pop();
}
if (cfg.hatType > 0) {
int hIdx = MathHelper.clamp(cfg.hatType, 1, GEO_HAT_NAMES.length - 1);
int hCol = SunModels3D.resolvePartColor(cfg.hatColorMode, cfg.hatCustomColor, getHatPrimary(hIdx, accent), 0.15f);
int hSec = SunModels3D.blendColor(hCol, 0xFFFFFFFF, 0.45f) | 0xFF000000;
GeoModel hatModel = getBuiltinHatModel(hIdx);
matrices.push();
matrices.translate(px - camPos.x, py + (gliding ? 0.42 : 1.50 + sneakY) - camPos.y, pz - camPos.z);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-headYaw));
matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(headPitch * 0.65f));
matrices.translate(0.0, -1.50, 0.0);
matrices.scale(sc, sc, sc);
renderGeoModel(matrices, consumers, quadVc, hatModel, hCol, hSec, 0f, 0f, now);
matrices.pop();
}
if (cfg.capeType > 0 && !gliding) {
int cIdx = MathHelper.clamp(cfg.capeType, 1, GEO_CAPE_NAMES.length - 1);
int cCol = SunModels3D.resolvePartColor(cfg.capeColorMode, cfg.capeCustomColor, getCapePrimary(cIdx, accent), 0.1f);
int cSec = SunModels3D.blendColor(cCol, 0xFFFFFFFF, 0.55f) | 0xFF000000;
GeoModel capeModel = getBuiltinCapeModel(cIdx);
double speed = Math.sqrt(p.getVelocity().horizontalLengthSquared());
float swing = 10.0f + (float) Math.min(48.0, speed * 185.0) + SunModels3D.fastSin(now / 250.0) * 3.0f;
matrices.push();
matrices.translate(px - camPos.x, py + sneakY - camPos.y, pz - camPos.z);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-bodyYaw));
matrices.scale(sc, sc, sc);
renderGeoModel(matrices, consumers, quadVc, capeModel, cCol, cSec, 0f, swing, now);
matrices.pop();
}
if (cfg.petType > 0) {
int pIdx = MathHelper.clamp(cfg.petType, 1, GEO_PET_NAMES.length - 1);
int pCol = SunModels3D.resolvePartColor(cfg.petColorMode, cfg.petCustomColor, getPetPrimary(pIdx, accent), 0.35f);
int pSec = SunModels3D.blendColor(pCol, 0xFFFFFFFF, 0.45f) | 0xFF000000;
GeoModel petModel = getBuiltinPetModel(pIdx);
float bob = SunModels3D.fastSin(now / 190.0) * 0.05f;
matrices.push();
matrices.translate(px - camPos.x, py + (gliding ? 0.45 : sneakY) + bob - camPos.y, pz - camPos.z);
matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-bodyYaw));
matrices.scale(sc, sc, sc);
renderGeoModel(matrices, consumers, quadVc, petModel, pCol, pSec, 0f, 0f, now);
matrices.pop();
}
}
private static void renderGeoModel(MatrixStack matrices, VertexConsumerProvider consumers, VertexConsumer quadVc,
GeoModel model, int primaryCol, int secondaryCol, float wingFlap, float capeSwing, long now) {
if (model == null) return;
VertexConsumer texVc = (model.textureId != null)
? consumers.getBuffer(RenderLayers.entityCutoutNoCull(model.textureId))
: null;
for (GeoBone root : model.rootBones) {
renderBoneRecursive(matrices, quadVc, texVc, model, root, primaryCol, secondaryCol, wingFlap, capeSwing, now);
}
}
private static void renderBoneRecursive(MatrixStack matrices, VertexConsumer quadVc, VertexConsumer texVc,
GeoModel model, GeoBone bone, int primaryCol, int secondaryCol,
float wingFlap, float capeSwing, long now) {
matrices.push();
matrices.translate(bone.pivX, bone.pivY, bone.pivZ);
float animX = bone.rotX;
float animY = bone.rotY;
float animZ = bone.rotZ;
String bName = bone.name.toLowerCase();
if (bName.contains("wing_left")) animY += wingFlap;
else if (bName.contains("wing_right")) animY -= wingFlap;
else if (bName.contains("cape_flap")) animX += capeSwing;
else if (bName.contains("spin")) animY += (now % 2400L) / 2400.0f * 360.0f;
else if (bName.contains("propeller")) animY += (now % 350L) / 350.0f * 360.0f;
if (animZ != 0f) matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(animZ));
if (animY != 0f) matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(animY));
if (animX != 0f) matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(animX));
matrices.translate(-bone.pivX, -bone.pivY, -bone.pivZ);
for (GeoCube c : bone.cubes) {
matrices.push();
matrices.translate(c.pivX, c.pivY, c.pivZ);
if (c.rotZ != 0f) matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(c.rotZ));
if (c.rotY != 0f) matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(c.rotY));
if (c.rotX != 0f) matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(c.rotX));
matrices.translate(-c.pivX, -c.pivY, -c.pivZ);
Matrix4f mat = matrices.peek().getPositionMatrix();
int finalCol = (c.colorTint == 0xFF000001) ? primaryCol
: ((c.colorTint == 0xFF000002) ? secondaryCol : c.colorTint);
if (texVc != null) {
drawTexturedBox3D(texVc, mat, c.x1, c.y1, c.z1, c.x2, c.y2, c.z2, c.u, c.v, model.texWidth, model.texHeight, finalCol);
} else {
drawShadedBox3D(quadVc, mat, c.x1, c.y1, c.z1, c.x2, c.y2, c.z2, finalCol, c.alpha);
}
matrices.pop();
}
for (GeoBone child : bone.children) {
renderBoneRecursive(matrices, quadVc, texVc, model, child, primaryCol, secondaryCol, wingFlap, capeSwing, now);
}
matrices.pop();
}
private static void drawTexturedBox3D(VertexConsumer vc, Matrix4f mat, float x1, float y1, float z1, float x2, float y2, float z2,
float u, float v, int tw, int th, int tint) {
int r = (tint >> 16) & 0xFF, g = (tint >> 8) & 0xFF, b = tint & 0xFF;
float u1 = u / (float) Math.max(1, tw), v1 = v / (float) Math.max(1, th);
float u2 = Math.min(1f, (u + 8f) / (float) Math.max(1, tw)), v2 = Math.min(1f, (v + 8f) / (float) Math.max(1, th));
int light = 0x00F000F0;
addQuadTex(vc, mat, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2, u1, v1, u2, v2, 0f, 0f, 1f, r, g, b, light);
addQuadTex(vc, mat, x2, y1, z1, x1, y1, z1, x1, y2, z1, x2, y2, z1, u1, v1, u2, v2, 0f, 0f, -1f, r, g, b, light);
addQuadTex(vc, mat, x1, y2, z2, x2, y2, z2, x2, y2, z1, x1, y2, z1, u1, v1, u2, v2, 0f, 1f, 0f, r, g, b, light);
addQuadTex(vc, mat, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, u1, v1, u2, v2, 0f, -1f, 0f, r, g, b, light);
addQuadTex(vc, mat, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1, u1, v1, u2, v2, -1f, 0f, 0f, r, g, b, light);
addQuadTex(vc, mat, x2, y1, z2, x2, y1, z1, x2, y2, z1, x2, y2, z2, u1, v1, u2, v2, 1f, 0f, 0f, r, g, b, light);
}
private static void addQuadTex(VertexConsumer vc, Matrix4f mat, float x1, float y1, float z1, float x2, float y2, float z2,
float x3, float y3, float z3, float x4, float y4, float z4,
float u1, float v1, float u2, float v2, float nx, float ny, float nz, int r, int g, int b, int light) {
vc.vertex(mat, x1, y1, z1).color(r, g, b, 255).texture(u1, v2).overlay(0).light(light).normal(nx, ny, nz);
vc.vertex(mat, x2, y2, z2).color(r, g, b, 255).texture(u2, v2).overlay(0).light(light).normal(nx, ny, nz);
vc.vertex(mat, x3, y3, z3).color(r, g, b, 255).texture(u2, v1).overlay(0).light(light).normal(nx, ny, nz);
vc.vertex(mat, x4, y4, z4).color(r, g, b, 255).texture(u1, v1).overlay(0).light(light).normal(nx, ny, nz);
}
public static void drawShadedBox3D(VertexConsumer vc, Matrix4f mat, float x1, float y1, float z1, float x2, float y2, float z2, int argb, int alpha) {
int r = (argb >> 16) & 0xFF, g = (argb >> 8) & 0xFF, b = argb & 0xFF;
int rTop = Math.min(255, (int) (r * 1.16f)), gTop = Math.min(255, (int) (g * 1.16f)), bTop = Math.min(255, (int) (b * 1.16f));
int rSide = (int) (r * 0.84f), gSide = (int) (g * 0.84f), bSide = (int) (b * 0.84f);
int rBot = (int) (r * 0.66f), gBot = (int) (g * 0.66f), bBot = (int) (b * 0.66f);
vc.vertex(mat, x1, y1, z2).color(r, g, b, alpha); vc.vertex(mat, x2, y1, z2).color(r, g, b, alpha);
vc.vertex(mat, x2, y2, z2).color(r, g, b, alpha); vc.vertex(mat, x1, y2, z2).color(r, g, b, alpha);
vc.vertex(mat, x2, y1, z1).color(rBot, gBot, bBot, alpha); vc.vertex(mat, x1, y1, z1).color(rBot, gBot, bBot, alpha);
vc.vertex(mat, x1, y2, z1).color(rBot, gBot, bBot, alpha); vc.vertex(mat, x2, y2, z1).color(rBot, gBot, bBot, alpha);
vc.vertex(mat, x1, y2, z2).color(rTop, gTop, bTop, alpha); vc.vertex(mat, x2, y2, z2).color(rTop, gTop, bTop, alpha);
vc.vertex(mat, x2, y2, z1).color(rTop, gTop, bTop, alpha); vc.vertex(mat, x1, y2, z1).color(rTop, gTop, bTop, alpha);
vc.vertex(mat, x1, y1, z1).color(rBot, gBot, bBot, alpha); vc.vertex(mat, x2, y1, z1).color(rBot, gBot, bBot, alpha);
vc.vertex(mat, x2, y1, z2).color(rBot, gBot, bBot, alpha); vc.vertex(mat, x1, y1, z2).color(rBot, gBot, bBot, alpha);
vc.vertex(mat, x1, y1, z1).color(rSide, gSide, bSide, alpha); vc.vertex(mat, x1, y1, z2).color(rSide, gSide, bSide, alpha);
vc.vertex(mat, x1, y2, z2).color(rSide, gSide, bSide, alpha); vc.vertex(mat, x1, y2, z1).color(rSide, gSide, bSide, alpha);
vc.vertex(mat, x2, y1, z2).color(rSide, gSide, bSide, alpha); vc.vertex(mat, x2, y1, z1).color(rSide, gSide, bSide, alpha);
vc.vertex(mat, x2, y2, z1).color(rSide, gSide, bSide, alpha); vc.vertex(mat, x2, y2, z2).color(rSide, gSide, bSide, alpha);
}
private static void addCube(GeoBone bone, float ox, float oy, float oz, float sx, float sy, float sz,
float rx, float ry, float rz, int tint, int alpha) {
bone.cubes.add(new GeoCube(ox, oy, oz, sx, sy, sz,
ox + sx * 0.5f, oy + sy * 0.5f, oz + sz * 0.5f,
rx, ry, rz, 0f, 0f, 0f, tint, alpha));
}
    private static GeoModel getBuiltinWingModel(int type) {
        String key = "wing_" + type;
        if (BUILTIN_CACHE.containsKey(key)) return BUILTIN_CACHE.get(key);

        GeoModel m = new GeoModel(key, GEO_WING_NAMES[type], 64, 64, null);
        GeoBone spine = new GeoBone("spine");
        spine.pivY = 22f / 16f;
        spine.pivZ = 2f / 16f;
        addCube(spine, -1.5f, 19f, 2f, 3f, 5f, 1.2f, 0, 0, 0, 0xFF000002, 255);
        m.rootBones.add(spine);

        int pairs = (type == 4) ? 3 : 1;
        for (int p = 0; pairs > p; p++) {
            float py = (p == 0) ? 22f : (p == 1 ? 25f : 18f);
            float tiltZ = (p == 0) ? 0f : (p == 1 ? 22f : -25f);
            float sc = (p == 0) ? 1.0f : (p == 1 ? 0.85f : 0.72f);

            for (int s = 0; 2 > s; s++) {
                boolean left = (s == 0);
                int sign = left ? 1 : -1;
                GeoBone wing = new GeoBone((left ? "wing_left_" : "wing_right_") + p);
                wing.pivX = -(sign * 1.5f) / 16f;
                wing.pivY = py / 16f;
                wing.pivZ = 2.5f / 16f;
                wing.rotY = -(sign * 22f);
                wing.rotZ = sign * tiltZ;

                if (type == 14) {
                    addCube(wing, left ? 1.5f : -18f, py - 1f, 2f, 16.5f, 2f, 1.5f, 0, 0, 0, 0xFF334155, 255);
                    for (int j = 0; 3 > j; j++) {
                        float jx = sign * (5.5f + j * 5.2f);
                        float jy = py - j * 1.3f;
                        addCube(wing, jx - 1.6f, jy - 1.6f, 2.2f, 3.2f, 3.2f, 4.5f, 0, 0, 0, 0xFF1E293B, 255);
                        addCube(wing, jx - 1.0f, jy - 1.0f, 6.7f, 2.0f, 2.0f, 3.8f, 0, 0, 0, 0xFF000001, 255);
                    }
                } else if (type == 3 || type == 6 || type == 15) {
                    addCube(wing, left ? 1.5f : -11.5f, py, 2.2f, 10f, 1.6f, 1.2f, 0, 0, sign * 25f, 0xFF18181B, 255);
                    addCube(wing, left ? 10.5f : -23.5f, py + 3.5f, 2.2f, 13f, 1.4f, 1.1f, 0, 0, sign * -14f, 0xFF18181B, 255);
                    addCube(wing, left ? 10.0f : -11.2f, py + 4.2f, 2.3f, 1.2f, 3.2f, 0.8f, 0, 0, 0, 0xFFF8FAFC, 255);
                    for (int f = 0; 8 > f; f++) {
                        float fx = left ? (2.5f + f * 2.5f) : (-4.8f - f * 2.5f);
                        float fh = (11.5f - (f % 2) * 2.0f) * sc;
                        float fTop = py + 3.2f - f * 0.35f;
                        addCube(wing, fx, fTop - fh, 2.5f, 2.3f, fh, 0.5f, 0, 0, sign * (f * 3.5f), f % 2 == 0 ? 0xFF000001 : 0xFF000002, 250);
                    }
                } else if (type == 5 || type == 9) {
                    for (int blade = 0; 6 > blade; blade++) {
                        float bx = left ? (2.2f + blade * 3.1f) : (-4.6f - blade * 3.1f);
                        float by = py + 2.5f - blade * 1.6f;
                        float bLen = (13.5f - blade * 0.9f) * sc;
                        addCube(wing, bx, by - bLen, 2.4f, 2.2f, bLen, 0.6f, 0, 0, sign * (18f + blade * 6f), blade % 2 == 0 ? 0xFF000001 : 0xFF000002, 255);
                    }
                } else {
                    addCube(wing, left ? 1.5f : -14.5f, py - 1.2f, 2.1f, 13f, 3.2f, 1.1f, 0, 0, sign * 16f, 0xFF000002, 255);
                    for (int f = 0; 11 > f; f++) {
                        float t = f / 10.0f;
                        float fx = left ? (2.2f + t * 19.5f) : (-4.2f - t * 19.5f);
                        float fTop = py + 3.8f * (float) Math.sin(t * Math.PI * 0.8) + 0.8f;
                        float fLen = (13.0f * (1.0f - t * 0.35f)) * sc;
                        addCube(wing, fx, fTop - fLen, 2.5f, 2.1f, fLen, 0.55f, 0, 0, sign * (t * 32f), f % 3 == 0 ? 0xFF000002 : 0xFF000001, 255);
                    }
                }
                spine.children.add(wing);
            }
        }

        BUILTIN_CACHE.put(key, m);
        return m;
    }

    private static GeoModel getBuiltinHatModel(int type) {
        String key = "hat_" + type;
        if (BUILTIN_CACHE.containsKey(key)) return BUILTIN_CACHE.get(key);

        GeoModel m = new GeoModel(key, GEO_HAT_NAMES[type], 64, 64, null);
        GeoBone head = new GeoBone("head");
        head.pivY = 24f / 16f;

        switch (type) {
            case 1 -> {
                addCube(head, -4.3f, 31.5f, -4.3f, 8.6f, 1.6f, 8.6f, 0, 0, 0, 0xFF000001, 255);
                addCube(head, -3.6f, 33.1f, -3.6f, 7.2f, 0.8f, 7.2f, 0, 0, 0, 0xFF000002, 255);
                for (int s : new int[]{-1, 1}) {
                    float ex = s * 2.4f;
                    addCube(head, ex - 1.3f, 32.8f, -2.8f, 2.6f, 2.1f, 2.6f, 0, 0, 0, 0xFF000001, 255);
                    addCube(head, ex - 1.0f, 33.1f, -3.3f, 2.0f, 1.5f, 0.6f, 0, 0, 0, 0xFFFFFFFF, 255);
                    addCube(head, ex - 0.5f, 33.4f, -3.5f, 1.0f, 0.9f, 0.3f, 0, 0, 0, 0xFF0F172A, 255);
                    addCube(head, s > 0 ? 4.1f : -4.5f, 31.8f, -2.4f, 0.4f, 0.8f, 1.5f, 0, 0, 0, 0xFFF472B6, 255);
                }
            }
            case 2 -> {
                addCube(head, -3.5f, 32.2f, -3.5f, 7.0f, 2.2f, 7.0f, 0, 0, 0, 0xFF991B1B, 255);
                addCube(head, -4.3f, 31.8f, -4.3f, 8.6f, 1.5f, 8.6f, 0, 0, 0, 0xFF000001, 255);
                float[][] pts = {{-3.8f, -3.8f}, {0f, -4.0f}, {3.8f, -3.8f}, {4.0f, 0f}, {3.8f, 3.8f}, {0f, 4.0f}, {-3.8f, 3.8f}, {-4.0f, 0f}};
                for (float[] pt : pts) {
                    addCube(head, pt[0] - 0.55f, 33.3f, pt[1] - 0.55f, 1.1f, 2.2f, 1.1f, pt[1] * 2.5f, 0, -pt[0] * 2.5f, 0xFF000001, 255);
                }
                addCube(head, -0.5f, 32.2f, -4.5f, 1.0f, 0.9f, 0.3f, 0, 0, 0, 0xFFEF4444, 255);
                addCube(head, -4.5f, 32.2f, -0.5f, 0.3f, 0.9f, 1.0f, 0, 0, 0, 0xFF38BDF8, 255);
                addCube(head, 4.2f, 32.2f, -0.5f, 0.3f, 0.9f, 1.0f, 0, 0, 0, 0xFF38BDF8, 255);
            }
            case 3 -> {
                for (int i = 0; 16 > i; i++) {
                    double a = (Math.PI * 2.0 * i) / 16.0;
                    float nx = (float) Math.cos(a) * 3.8f, nz = (float) Math.sin(a) * 3.8f;
                    addCube(head, nx - 0.6f, 34.8f, nz - 0.6f, 1.2f, 0.8f, 1.2f, 0, 0, 0, i % 2 == 0 ? 0xFFFFFFFF : 0xFF000001, 255);
                }
            }
            case 4, 10 -> {
                for (int s : new int[]{-1, 1}) {
                    addCube(head, s * 2.6f - 0.8f, 31.6f, -1.2f, 1.6f, 1.8f, 1.6f, 0, 0, s * 18f, 0xFF27272A, 255);
                    addCube(head, s * 3.5f - 0.7f, 33.1f, -1.8f, 1.4f, 1.8f, 1.4f, -12, 0, s * 32f, 0xFF000001, 255);
                    addCube(head, s * 4.2f - 0.55f, 34.6f, -2.5f, 1.1f, 1.8f, 1.1f, -24, 0, s * 14f, 0xFF000001, 255);
                    addCube(head, s * 3.9f - 0.4f, 36.1f, -3.2f, 0.8f, 1.6f, 0.8f, -34, 0, -s * 12f, 0xFFF8FAFC, 255);
                }
            }
            case 5 -> {
                addCube(head, -4.4f, 28.0f, -4.6f, 8.8f, 2.2f, 0.8f, 0, 0, 0, 0xFF000001, 240);
                addCube(head, -4.5f, 28.5f, -4.3f, 0.5f, 1.0f, 7.2f, 0, 0, 0, 0xFF1E293B, 255);
                addCube(head, 4.0f, 28.5f, -4.3f, 0.5f, 1.0f, 7.2f, 0, 0, 0, 0xFF1E293B, 255);
                addCube(head, 4.3f, 28.8f, -1.2f, 0.4f, 4.5f, 0.4f, 0, 0, 0, 0xFF000001, 255);
            }
            case 6 -> {
                for (int s : new int[]{-1, 1}) {
                    float cx = s * 2.5f;
                    addCube(head, cx - 1.3f, 31.8f, -0.8f, 2.6f, 3.2f, 1.0f, 0, 0, s * 16f, 0xFF000001, 255);
                    addCube(head, cx - 0.8f, 32.2f, -1.0f, 1.6f, 2.2f, 0.4f, 0, 0, s * 16f, 0xFFF472B6, 255);
                }
            }
            case 7 -> {
                addCube(head, -7.2f, 31.8f, -7.2f, 14.4f, 0.8f, 14.4f, 0, 0, 0, 0xFF000001, 255);
                addCube(head, -4.1f, 32.6f, -4.1f, 8.2f, 1.1f, 8.2f, 0, 0, 0, 0xFFFACC15, 255);
                addCube(head, -3.6f, 33.7f, -3.6f, 7.2f, 2.4f, 7.2f, -6, 0, 5, 0xFF000001, 255);
                addCube(head, -2.5f, 36.0f, -2.2f, 5.0f, 2.5f, 5.0f, -14, 0, 12, 0xFF000001, 255);
                addCube(head, -1.4f, 38.3f, -0.8f, 2.8f, 2.4f, 2.8f, -24, 0, 22, 0xFF000001, 255);
                addCube(head, -0.6f, 40.4f, 0.8f, 1.2f, 1.2f, 1.2f, 0, 0, 0, 0xFFFEF08A, 255);
            }
            case 8 -> {
                addCube(head, -4.5f, 31.4f, -4.5f, 9.0f, 2.5f, 9.0f, 0, 0, 0, 0xFF000001, 255);
                addCube(head, -3.6f, 33.9f, -3.6f, 7.2f, 1.1f, 7.2f, 0, 0, 0, 0xFF18181B, 255);
                addCube(head, -4.8f, 29.8f, -1.5f, 9.6f, 1.6f, 6.2f, 12, 0, 0, 0xFF1E293B, 255);
                addCube(head, -0.7f, 33.4f, -4.9f, 1.4f, 1.6f, 0.6f, 0, 0, 0, 0xFFFACC15, 255);
                addCube(head, -3.8f, 34.4f, -4.8f, 3.2f, 1.2f, 0.5f, 0, 0, -24, 0xFFFACC15, 255);
                addCube(head, 0.6f, 34.4f, -4.8f, 3.2f, 1.2f, 0.5f, 0, 0, 24, 0xFFFACC15, 255);
            }
            case 14 -> {
                for (int s : new int[]{-1, 1}) {
                    float cx = s * 2.1f;
                    addCube(head, cx - 0.9f, 31.8f, -0.6f, 1.8f, 4.2f, 0.8f, 0, 0, s * 10f, 0xFFF8FAFC, 255);
                    addCube(head, cx - 0.8f, 35.8f, -0.6f, 1.6f, 3.6f, 0.8f, s == 1 ? -28f : -8f, 0, s * 14f, 0xFFF8FAFC, 255);
                    addCube(head, cx - 0.5f, 32.3f, -0.8f, 1.0f, 3.2f, 0.3f, 0, 0, s * 10f, 0xFFF472B6, 255);
                }
            }
            case 15 -> {
                addCube(head, -4.2f, 26.5f, -4.5f, 8.4f, 5.2f, 0.8f, 0, 0, 0, 0xFFF8FAFC, 255);
                addCube(head, -2.2f, 25.2f, -4.7f, 4.4f, 1.5f, 0.8f, 0, 0, 0, 0xFFF8FAFC, 255);
                addCube(head, -3.6f, 29.0f, -4.7f, 2.2f, 0.9f, 0.4f, 0, 0, -14, 0xFFEF4444, 255);
                addCube(head, 1.4f, 29.0f, -4.7f, 2.2f, 0.9f, 0.4f, 0, 0, 14, 0xFFEF4444, 255);
                addCube(head, -3.8f, 31.6f, -4.3f, 2.0f, 2.5f, 0.8f, 0, 0, -12, 0xFFF8FAFC, 255);
                addCube(head, 1.8f, 31.6f, -4.3f, 2.0f, 2.5f, 0.8f, 0, 0, 12, 0xFFF8FAFC, 255);
            }
default -> {
addCube(head, -4.3f, 31.8f, -4.3f, 8.6f, 1.3f, 8.6f, 0, 0, 0, 0xFF000001, 255);
addCube(head, -0.8f, 33.1f, -4.4f, 1.6f, 2.8f, 0.8f, 0, 0, 0, 0xFFFFFFFF, 255);
addCube(head, -2.6f, 33.1f, -4.3f, 1.2f, 1.9f, 0.7f, 0, 0, -15, 0xFF000002, 255);
addCube(head, 1.4f, 33.1f, -4.3f, 1.2f, 1.9f, 0.7f, 0, 0, 15, 0xFF000002, 255);
}
}
m.rootBones.add(head);
BUILTIN_CACHE.put(key, m);
return m;
}
private static GeoModel getBuiltinCapeModel(int type) {
String key = "cape_" + type;
if (BUILTIN_CACHE.containsKey(key)) return BUILTIN_CACHE.get(key);
GeoModel m = new GeoModel(key, GEO_CAPE_NAMES[type], 64, 64, null);
if (type == 2) {
GeoBone kat = new GeoBone("katana");
kat.pivY = 18f / 16f;
kat.pivZ = 2.5f / 16f;
kat.rotZ = 38f;
addCube(kat, -0.7f, 6f, 2.2f, 1.4f, 19f, 0.7f, 0, 0, 0, 0xFF18181B, 255);
addCube(kat, -1.8f, 25.0f, 1.8f, 3.6f, 0.8f, 1.5f, 0, 0, 0, 0xFFFACC15, 255);
addCube(kat, -0.6f, 25.8f, 2.2f, 1.2f, 4.8f, 0.7f, 0, 0, 0, 0xFF000001, 255);
m.rootBones.add(kat);
} else if (type == 3) {
for (int s : new int[]{-1, 1}) {
GeoBone kat = new GeoBone("katana_" + (s > 0 ? "l" : "r"));
kat.pivY = 18f / 16f;
kat.pivZ = 2.5f / 16f;
kat.rotZ = s * 36f;
addCube(kat, -0.65f, 6f, 2.2f, 1.3f, 18.5f, 0.7f, 0, 0, 0, 0xFF18181B, 255);
addCube(kat, -1.7f, 24.5f, 1.8f, 3.4f, 0.8f, 1.5f, 0, 0, 0, 0xFFFACC15, 255);
addCube(kat, -0.55f, 25.3f, 2.2f, 1.1f, 4.5f, 0.7f, 0, 0, 0, 0xFF000001, 255);
m.rootBones.add(kat);
}
} else if (type == 4) {
GeoBone jp = new GeoBone("jetpack");
jp.pivY = 18f / 16f;
jp.pivZ = 2.5f / 16f;
addCube(jp, -3.5f, 13f, 2.0f, 7.0f, 9.5f, 2.6f, 0, 0, 0, 0xFF334155, 255);
addCube(jp, -3.2f, 11.5f, 2.3f, 2.4f, 2.0f, 2.0f, 0, 0, 0, 0xFF1E293B, 255);
addCube(jp, 0.8f, 11.5f, 2.3f, 2.4f, 2.0f, 2.0f, 0, 0, 0, 0xFF1E293B, 255);
addCube(jp, -2.8f, 8.5f, 2.6f, 1.6f, 3.0f, 1.4f, 0, 0, 0, 0xFF000001, 255);
addCube(jp, 1.2f, 8.5f, 2.6f, 1.6f, 3.0f, 1.4f, 0, 0, 0, 0xFF000001, 255);
m.rootBones.add(jp);
} else if (type == 5) {
GeoBone cp = new GeoBone("crystal_pack");
cp.pivY = 18f / 16f;
cp.pivZ = 2.5f / 16f;
addCube(cp, -3.2f, 13.5f, 2.0f, 6.4f, 8.5f, 2.2f, 0, 0, 0, 0xFF1E1B4B, 255);
addCube(cp, -1.4f, 15.5f, 4.2f, 2.8f, 5.2f, 1.6f, 0, 0, 0, 0xFF000001, 255);
addCube(cp, -4.5f, 18.0f, 3.2f, 1.4f, 3.5f, 1.2f, 0, 0, -18, 0xFF000002, 255);
addCube(cp, 3.1f, 18.0f, 3.2f, 1.4f, 3.5f, 1.2f, 0, 0, 18, 0xFF000002, 255);
m.rootBones.add(cp);
} else {
GeoBone cape = new GeoBone("cape_flap");
cape.pivY = 23.5f / 16f;
cape.pivZ = 2.2f / 16f;
addCube(cape, -4.4f, 8.0f, 2.1f, 8.8f, 15.0f, 0.5f, 0, 0, 0, 0xFF000001, 255);
addCube(cape, -4.7f, 7.5f, 2.0f, 9.4f, 1.0f, 0.7f, 0, 0, 0, 0xFF000002, 255);
addCube(cape, -1.0f, 13.5f, 2.55f, 2.0f, 3.8f, 0.25f, 0, 0, 0, 0xFF000002, 255);
m.rootBones.add(cape);
}
BUILTIN_CACHE.put(key, m);
return m;
}
private static GeoModel getBuiltinPetModel(int type) {
String key = "pet_" + type;
if (BUILTIN_CACHE.containsKey(key)) return BUILTIN_CACHE.get(key);
GeoModel m = new GeoModel(key, GEO_PET_NAMES[type], 64, 64, null);
GeoBone pet = new GeoBone("pet");
pet.pivX = -7.5f / 16f;
pet.pivY = 24.5f / 16f;
switch (type) {
case 1 -> {
addCube(pet, 6.2f, 23.0f, -1.2f, 2.6f, 2.8f, 2.4f, 0, 0, 0, 0xFF000001, 255);
addCube(pet, 6.1f, 25.8f, -1.4f, 2.8f, 2.6f, 2.8f, 0, 0, 0, 0xFF000001, 255);
addCube(pet, 6.5f, 26.6f, -1.6f, 0.7f, 0.7f, 0.3f, 0, 0, 0, 0xFFFEF08A, 255);
addCube(pet, 7.8f, 26.6f, -1.6f, 0.7f, 0.7f, 0.3f, 0, 0, 0, 0xFFFEF08A, 255);
addCube(pet, 6.3f, 28.4f, -0.3f, 0.6f, 1.4f, 0.6f, 0, 0, -14, 0xFF18181B, 255);
addCube(pet, 8.1f, 28.4f, -0.3f, 0.6f, 1.4f, 0.6f, 0, 0, 14, 0xFF18181B, 255);
addCube(pet, 7.2f, 23.6f, 1.2f, 0.6f, 0.6f, 2.2f, 0, 0, 0, 0xFF000001, 255);
}
case 2 -> {
addCube(pet, 6.2f, 23.2f, -1.8f, 2.6f, 2.2f, 3.6f, 0, 0, 0, 0xFF18181B, 255);
addCube(pet, 6.3f, 25.4f, -2.6f, 2.4f, 2.2f, 2.4f, 0, 0, 0, 0xFF18181B, 255);
addCube(pet, 6.5f, 26.1f, -2.7f, 0.6f, 0.6f, 0.3f, 0, 0, 0, 0xFFD946EF, 255);
addCube(pet, 7.9f, 26.1f, -2.7f, 0.6f, 0.6f, 0.3f, 0, 0, 0, 0xFFD946EF, 255);
addCube(pet, 3.4f, 24.8f, -1.0f, 2.8f, 0.4f, 1.8f, 0, 0, 16, 0xFF000001, 255);
addCube(pet, 8.8f, 24.8f, -1.0f, 2.8f, 0.4f, 1.8f, 0, 0, -16, 0xFF000001, 255);
addCube(pet, 7.0f, 23.8f, 1.8f, 1.0f, 1.0f, 2.6f, 0, 0, 0, 0xFF27272A, 255);
}
case 3 -> {
addCube(pet, 6.0f, 23.5f, -1.5f, 3.0f, 3.8f, 3.0f, 0, 0, 0, 0xFFF8FAFC, 240);
addCube(pet, 6.5f, 25.5f, -1.65f, 0.6f, 0.8f, 0.3f, 0, 0, 0, 0xFF0F172A, 255);
addCube(pet, 7.9f, 25.5f, -1.65f, 0.6f, 0.8f, 0.3f, 0, 0, 0, 0xFF0F172A, 255);
addCube(pet, 5.1f, 24.6f, -0.5f, 0.9f, 1.1f, 1.0f, 0, 0, -20, 0xFFE2E8F0, 240);
addCube(pet, 9.0f, 24.6f, -0.5f, 0.9f, 1.1f, 1.0f, 0, 0, 20, 0xFFE2E8F0, 240);
}
case 4 -> {
addCube(pet, 6.0f, 23.8f, -1.5f, 3.0f, 2.6f, 3.0f, 0, 0, 0, 0xFF334155, 255);
addCube(pet, 6.8f, 24.5f, -1.7f, 1.4f, 1.1f, 0.4f, 0, 0, 0, 0xFF000001, 255);
addCube(pet, 7.2f, 26.4f, -0.3f, 0.6f, 0.9f, 0.6f, 0, 0, 0, 0xFF94A3B8, 255);
GeoBone prop = new GeoBone("propeller");
prop.pivX = -7.5f / 16f;
prop.pivY = 27.3f / 16f;
addCube(prop, 4.5f, 27.3f, -0.35f, 6.0f, 0.3f, 0.7f, 0, 0, 0, 0xFFFFFFFF, 255);
addCube(prop, 7.15f, 27.3f, -3.0f, 0.7f, 0.3f, 6.0f, 0, 0, 0, 0xFFFFFFFF, 255);
pet.children.add(prop);
}
case 5 -> {
addCube(pet, 6.2f, 25.0f, -1.3f, 2.6f, 2.6f, 2.6f, 0, 0, 0, 0xFFF59E0B, 255);
addCube(pet, 6.6f, 26.0f, -1.45f, 0.5f, 0.5f, 0.3f, 0, 0, 0, 0xFF0F172A, 255);
addCube(pet, 7.9f, 26.0f, -1.45f, 0.5f, 0.5f, 0.3f, 0, 0, 0, 0xFF0F172A, 255);
GeoBone spin = new GeoBone("spin");
spin.pivX = -7.5f / 16f;
spin.pivY = 24.5f / 16f;
addCube(spin, 4.8f, 23.0f, -0.35f, 0.7f, 2.6f, 0.7f, 0, 0, 0, 0xFFFACC15, 255);
addCube(spin, 9.5f, 23.0f, -0.35f, 0.7f, 2.6f, 0.7f, 0, 0, 0, 0xFFFACC15, 255);
addCube(spin, 7.15f, 23.0f, -2.7f, 0.7f, 2.6f, 0.7f, 0, 0, 0, 0xFFFACC15, 255);
addCube(spin, 7.15f, 23.0f, 2.0f, 0.7f, 2.6f, 0.7f, 0, 0, 0, 0xFFFACC15, 255);
pet.children.add(spin);
}
case 6 -> {
addCube(pet, 6.6f, 24.4f, -0.9f, 1.8f, 1.8f, 1.8f, 0, 0, 0, 0xFFFFFFFF, 255);
GeoBone spin = new GeoBone("spin");
spin.pivX = -7.5f / 16f;
spin.pivY = 25.3f / 16f;
addCube(spin, 5.8f, 23.6f, -1.7f, 3.4f, 3.4f, 3.4f, 0, 0, 0, 0xFF000001, 150);
pet.children.add(spin);
}
case 7 -> {
addCube(pet, 6.2f, 23.0f, -1.3f, 2.6f, 2.2f, 2.6f, 0, 0, 0, 0xFFF8FAFC, 255);
addCube(pet, 6.4f, 25.2f, -1.1f, 2.2f, 2.0f, 2.2f, 0, 0, 0, 0xFFF8FAFC, 255);
addCube(pet, 7.25f, 25.9f, -2.1f, 0.5f, 0.5f, 1.0f, 0, 0, 0, 0xFFF97316, 255);
addCube(pet, 6.0f, 27.2f, -1.5f, 3.0f, 0.4f, 3.0f, 0, 0, 0, 0xFF18181B, 255);
addCube(pet, 6.5f, 27.6f, -1.0f, 2.0f, 1.2f, 2.0f, 0, 0, 0, 0xFF18181B, 255);
}
case 8 -> {
addCube(pet, 6.2f, 23.6f, -1.8f, 2.6f, 1.8f, 3.6f, 0, 0, 0, 0xFFF472B6, 255);
addCube(pet, 6.0f, 24.0f, -3.2f, 3.0f, 2.2f, 1.8f, 0, 0, 0, 0xFFF9A8D4, 255);
addCube(pet, 5.0f, 24.4f, -2.4f, 1.0f, 1.6f, 0.4f, 0, 0, 0, 0xFFEC4899, 255);
addCube(pet, 9.0f, 24.4f, -2.4f, 1.0f, 1.6f, 0.4f, 0, 0, 0, 0xFFEC4899, 255);
addCube(pet, 7.1f, 23.9f, 1.8f, 0.8f, 1.2f, 2.4f, 0, 0, 0, 0xFFF9A8D4, 255);
}
case 9 -> {
addCube(pet, 6.4f, 23.0f, -0.8f, 2.2f, 3.0f, 1.6f, 0, 0, 0, 0xFF09090B, 255);
addCube(pet, 6.2f, 26.0f, -1.3f, 2.6f, 2.6f, 2.6f, 0, 0, 0, 0xFF09090B, 255);
addCube(pet, 6.4f, 27.0f, -1.4f, 0.8f, 0.4f, 0.3f, 0, 0, 0, 0xFFD946EF, 255);
addCube(pet, 7.8f, 27.0f, -1.4f, 0.8f, 0.4f, 0.3f, 0, 0, 0, 0xFFD946EF, 255);
}
default -> {
addCube(pet, 6.4f, 23.0f, -0.8f, 2.2f, 2.8f, 1.6f, 0, 0, 0, 0xFFE2E8F0, 255);
addCube(pet, 6.2f, 25.8f, -1.3f, 2.6f, 2.6f, 2.6f, 0, 0, 0, 0xFFF8FAFC, 255);
addCube(pet, 6.5f, 26.8f, -1.4f, 0.6f, 0.6f, 0.3f, 0, 0, 0, 0xFF0F172A, 255);
addCube(pet, 7.9f, 26.8f, -1.4f, 0.6f, 0.6f, 0.3f, 0, 0, 0, 0xFF0F172A, 255);
}
}
m.rootBones.add(pet);
BUILTIN_CACHE.put(key, m);
return m;
}
private static int getWingPrimary(int type, int fallback) {
return switch (type) {
case 1 -> 0xFFF59E0B; case 2 -> 0xFFF472B6; case 3 -> 0xFF991B1B;
case 4 -> 0xFFFEF08A; case 5 -> 0xFF06B6D4; case 6 -> 0xFFA855F7;
case 7 -> 0xFF38BDF8; case 8 -> 0xFFC084FC; case 9 -> 0xFF22D3EE;
case 10 -> 0xFF334155; case 11 -> 0xFF10B981; case 12 -> 0xFFEF4444;
case 13 -> 0xFF818CF8; case 15 -> 0xFFE2E8F0; default -> fallback;
};
}
private static int getWingSecondary(int type, int fallback) {
return switch (type) {
case 1 -> 0xFF312E81; case 2 -> 0xFF881337; case 3 -> 0xFF1E1B4B;
case 4 -> 0xFFFFFFFF; default -> SunModels3D.blendColor(getWingPrimary(type, fallback), 0xFFFFFFFF, 0.4f) | 0xFF000000;
};
}
private static int getHatPrimary(int type, int fallback) {
return switch (type) {
case 1 -> 0xFF65A30D; case 2 -> 0xFFFACC15; case 3 -> 0xFFFEF9C3;
case 4 -> 0xFFDC2626; case 5 -> 0xFF06B6D4; case 6 -> 0xFFF472B6;
case 7 -> 0xFF7E22CE; default -> fallback;
};
}
private static int getCapePrimary(int type, int fallback) {
return switch (type) {
case 1 -> 0xFFF59E0B; case 2 -> 0xFF38BDF8; case 3 -> 0xFFEC4899;
case 4 -> 0xFF64748B; case 5 -> 0xFFA855F7; case 6 -> 0xFFF472B6;
default -> fallback;
};
}
private static int getPetPrimary(int type, int fallback) {
return switch (type) {
case 1 -> 0xFFEA580C; case 2 -> 0xFF9333EA; case 3 -> 0xFFE2E8F0;
case 4 -> 0xFF0EA5E9; case 5 -> 0xFFF97316; case 6 -> 0xFF22D3EE;
case 7 -> 0xFFBAE6FD; case 8 -> 0xFFF472B6; case 9 -> 0xFFD946EF;
default -> fallback;
};
}
}
