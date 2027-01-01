package com.sunvisuals.render;

import com.sunvisuals.SunFont;
import com.sunvisuals.core.VisualConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class KillEffectsRenderer {

    public static final String[] EFFECT_NAMES = {
            "1. Удар Молнии",
            "2. Взрыв Сердец",
            "3. Вознесение Души",
            "4. Чёрная Дыра",
            "5. Огненный Смерч",
            "6. Ледяной Взрыв",
            "7. Неоновый Луч",
            "8. Золотой Дождь",
            "9. Теневой Разлом",
            "10. Взрыв Сакуры",
            "11. Плазменная Сфера",
            "12. Метеорит",
            "13. Изумрудный Вихрь",
            "14. Фейерверк",
            "15. Аметистовый Всплеск",
            "16. Шахед (БПЛА)",
            "17. Снежный Торнадо (Шейдер)",
            "18. Северное Сияние (Шейдер)",
            "19. Ледяные Кристаллы (Шейдер)",
            "20. Новогодний Салют (Шейдер)",
            "21. Морозная Нова (Шейдер)",
            "22. Полярная Звезда (Шейдер)"
    };

    public static final String[] DEFAULT_PHRASES = {
            "Лёгкая прогулка, {target}!",
            "Отправляйся на спавн, {target}!",
            "SunVisuals — без шансов для {target}!",
            "GG, {target}, неплохая попытка!",
            "Слишком быстро для тебя, {target}!"
    };

    private static final Identifier SMOOTH_SHAHED_TEX = Identifier.of("sunvisuals", "generated_smooth_shahed");
    private static final Identifier GLOW_ORB_TEX = Identifier.of("sunvisuals", "generated_kill_orb");
    private static final Identifier HEART_SPRITE_TEX = Identifier.of("sunvisuals", "generated_kill_heart");
    private static boolean texturesGenerated = false;

    private static final List ACTIVE_EFFECTS = new ArrayList();
    private static final Random RNG = new Random();

    private record ActiveKillEffect(Vec3d pos, int effectId, long startMs, int accentColor, Corpse corpse, float from) {}

    private static Corpse pending;

    // память о тех, кто был рядом: на серверах убитый пропадает раньше, чем стартует эффект
    private record Seen(Corpse corpse, String name, Vec3d pos, long at) {}
    private static final java.util.Map<java.util.UUID, Seen> SEEN = new java.util.HashMap<>();

    private static void remember() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.world == null) return;
        long now = System.currentTimeMillis();
        for (net.minecraft.entity.Entity e : client.world.getEntities()) {
            if (e != client.player && e instanceof LivingEntity living && client.player != null && e.squaredDistanceTo(client.player) < 4096) {
                SEEN.put(e.getUuid(), new Seen(corpseOf(living), e.getName().getString(), e.getEntityPos(), now));
            }
        }
        SEEN.values().removeIf(v -> now - v.at() > 6000);
    }

    private static void ensureTextures() {
        if (texturesGenerated) return;
        texturesGenerated = true;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) return;
        makeExtraTextures(client);

        int sSize = 64;
        NativeImage sImg = new NativeImage(NativeImage.Format.RGBA, sSize, sSize, false);
        for (int y = 0; y != sSize; y++) {
            for (int x = 0; x != sSize; x++) {
                float grad = (x / (float) sSize) * 14.0f + MathHelper.sin(y * 0.15f) * 4.0f;
                int base = MathHelper.clamp((int) (220 + grad), 198, 245);
                sImg.setColorArgb(x, y, (0xFF << 24) | (base << 16) | ((base + 3) << 8) | Math.min(255, base + 8));
            }
        }
        client.getTextureManager().registerTexture(SMOOTH_SHAHED_TEX, new NativeImageBackedTexture(() -> "smooth_shahed_tex", sImg));

        int oSize = 64;
        NativeImage oImg = new NativeImage(NativeImage.Format.RGBA, oSize, oSize, false);
        float half = oSize * 0.5f;
        for (int y = 0; y != oSize; y++) {
            for (int x = 0; x != oSize; x++) {
                float dx = (x + 0.5f - half) / half;
                float dy = (y + 0.5f - half) / half;
                float dist = MathHelper.sqrt(dx * dx + dy * dy);
                float falloff = MathHelper.clamp(1.0f - dist, 0.0f, 1.0f);
                float glow = falloff * falloff * (1.4f - 0.4f * falloff);
                int alpha = MathHelper.clamp((int) (glow * 255.0f), 0, 255);
                oImg.setColorArgb(x, y, (alpha << 24) | 0x00FFFFFF);
            }
        }
        client.getTextureManager().registerTexture(GLOW_ORB_TEX, new NativeImageBackedTexture(() -> "kill_glow_orb", oImg));

        int hSize = 32;
        NativeImage hImg = new NativeImage(NativeImage.Format.RGBA, hSize, hSize, false);
        for (int y = 0; y != hSize; y++) {
            for (int x = 0; x != hSize; x++) {
                float nx = (x - 15.5f) / 11.5f;
                float ny = -(y - 14.5f) / 11.5f;
                float eq = (nx * nx + ny * ny - 1.0f);
                float val = eq * eq * eq - nx * nx * ny * ny * ny;
                if (val <= 0.0f) {
                    int shade = MathHelper.clamp((int) (235 - ny * 20), 190, 255);
                    hImg.setColorArgb(x, y, (0xFF << 24) | (shade << 16) | (shade << 8) | shade);
                } else {
                    hImg.setColorArgb(x, y, 0x00000000);
                }
            }
        }
        client.getTextureManager().registerTexture(HEART_SPRITE_TEX, new NativeImageBackedTexture(() -> "kill_heart_tex", hImg));
    }

    public static void spawnAt(Vec3d pos, String targetName, boolean isPlayer) {
        if (pos == null) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null) return;

        VisualConfig cfg = VisualConfig.INSTANCE;
        if (cfg.killEffectsEnabled) {
            ACTIVE_EFFECTS.add(new ActiveKillEffect(
                    pos,
                    cfg.killEffectId,
                    System.currentTimeMillis(),
                    cfg.accentColor,
                    pending != null ? pending : findCorpse(pos, targetName),
                    // шахед заходит из-за цели, чтобы его было видно
                    (float) Math.atan2(pos.z - client.player.getZ(), pos.x - client.player.getX()) - 0.6f
            ));
        }

        if (cfg.killPhrasesEnabled && (isPlayer || cfg.killPhrasesMobs)) {
            String safeName = (targetName == null || targetName.isEmpty()) ? "Игрок" : targetName;
            String template;
            if (cfg.selectedPhraseIndex == -1 && !cfg.customKillPhrase.isBlank()) {
                template = cfg.customKillPhrase;
            } else if (cfg.selectedPhraseIndex >= 1 && cfg.selectedPhraseIndex <= DEFAULT_PHRASES.length) {
                template = DEFAULT_PHRASES[cfg.selectedPhraseIndex - 1];
            } else {
                template = DEFAULT_PHRASES[RNG.nextInt(DEFAULT_PHRASES.length)];
            }
            String finalPhrase = template.replace("{target}", safeName);

            if (cfg.killPhrasesSendToChat && client.getNetworkHandler() != null) {
                client.getNetworkHandler().sendChatMessage(finalPhrase);
            } else {
                client.inGameHud.getChatHud().addMessage(SunFont.styled("§6[SunVisuals] §f" + finalPhrase));
            }
        }
    }

    public static void spawn(LivingEntity deadEntity) {
        if (deadEntity == null) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null || deadEntity == client.player) return;
        pending = corpseOf(deadEntity);
        spawnAt(deadEntity.getEntityPos(), deadEntity.getName().getString(), deadEntity instanceof PlayerEntity);
        pending = null;
    }

    public static void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d cameraPos) {
        remember();
        if (ACTIVE_EFFECTS.isEmpty()) return;
        ensureTextures();
        long now = System.currentTimeMillis();

        MinecraftClient client = MinecraftClient.getInstance();
        Quaternionf camRot = (client != null && client.gameRenderer != null)
                ? client.gameRenderer.getCamera().getRotation()
                : new Quaternionf();

        Iterator it = ACTIVE_EFFECTS.iterator();
        while (it.hasNext()) {
            ActiveKillEffect eff = (ActiveKillEffect) it.next();
            long duration = (eff.effectId == 16) ? 4600L : 2400L;
            long age = now - eff.startMs;
            if (age >= duration) {
                it.remove();
                continue;
            }

            float p = age / (float) duration;
            matrices.push();
            matrices.translate(eff.pos.x - cameraPos.x, eff.pos.y - cameraPos.y, eff.pos.z - cameraPos.z);

            renderCorpse(matrices, consumers, eff, p);

            switch (eff.effectId) {
                case 2 -> renderHeartsBurstSprite(matrices, consumers, camRot, p);
                case 16 -> renderSmoothShahedStrike(matrices, consumers, camRot, p, eff.from);
                case 17 -> renderSnowTornadoShader(matrices, consumers, camRot, p);
                case 18 -> renderAuroraBorealisShader(matrices, consumers, p);
                case 14, 20 -> renderNewYearFireworksSprite(matrices, consumers, camRot, p);
                default -> renderPremiumOrbEffect(matrices, consumers, camRot, eff.effectId, p, eff.accentColor);
            }

            matrices.pop();
        }
    }

    private static void renderHeartsBurstSprite(MatrixStack matrices, VertexConsumerProvider consumers, Quaternionf camRot, float p) {
        VertexConsumer heartVc = consumers.getBuffer(RenderLayers.entityTranslucent(HEART_SPRITE_TEX));
        float alpha = 1.0f - p;
        for (int i = 0; i != 18; i++) {
            float a = (i / 18.0f) * MathHelper.TAU + p * 2.4f;
            float d = p * 2.4f;
            float y = 0.35f + MathHelper.sin(p * MathHelper.PI) * 2.0f + (i % 3) * 0.25f;
            float scale = (0.26f - p * 0.08f);
            int col = (i % 2 == 0) ? 0xFFFF1744 : 0xFFFF80AB;
            drawBillboard(matrices, heartVc, camRot, MathHelper.cos(a) * d, y, MathHelper.sin(a) * d, scale, withAlpha(col, alpha));
        }
    }

    private static void renderNewYearFireworksSprite(MatrixStack matrices, VertexConsumerProvider consumers, Quaternionf camRot, float p) {
        VertexConsumer orbVc = consumers.getBuffer(RenderLayers.entityTranslucent(GLOW_ORB_TEX));
int[] cols = {0xFFFF1744, 0xFFFFEA00, 0xFF00E5FF, 0xFF00E676, 0xFFD500F9};
if (p < 0.32f) {
float y = (p / 0.32f) * 3.5f;
drawBillboard(matrices, orbVc, camRot, 0.0f, y, 0.0f, 0.34f, 0xFFFFEA00);
} else {
float bp = (p - 0.32f) / 0.68f;
float alpha = 1.0f - bp;
for (int i = 0; i != 36; i++) {
float theta = i * 2.39996f;
float yDir = 1.0f - (i / 18.0f);
float rHoriz = MathHelper.sqrt(Math.max(0.0f, 1.0f - yDir * yDir));
float d = bp * 3.0f;
float px = MathHelper.cos(theta) * rHoriz * d;
float py = 3.5f + yDir * d - (bp * bp * 0.95f);
float pz = MathHelper.sin(theta) * rHoriz * d;
drawBillboard(matrices, orbVc, camRot, px, py, pz, 0.26f * (1.0f - bp * 0.4f), withAlpha(cols[i % cols.length], alpha));
}
}
}
private static void renderSnowTornadoShader(MatrixStack matrices, VertexConsumerProvider consumers, Quaternionf camRot, float p) {
VertexConsumer orbVc = consumers.getBuffer(RenderLayers.entityTranslucent(GLOW_ORB_TEX));
float alpha = (p > 0.75f) ? (1.0f - p) / 0.25f : 1.0f;
for (int i = 0; i != 48; i++) {
float t = i / 48.0f;
float y = t * 3.8f;
float r = 0.22f + t * 1.48f;
float ang = p * 18.0f + t * MathHelper.TAU * 3.0f;
int col = withAlpha((i % 2 == 0) ? 0xFFFFFFFF : 0xFF80D8FF, alpha * 0.92f);
drawBillboard(matrices, orbVc, camRot, MathHelper.cos(ang) * r, y, MathHelper.sin(ang) * r, 0.22f, col);
}
}
private static void renderAuroraBorealisShader(MatrixStack matrices, VertexConsumerProvider consumers, float p) {
VertexConsumer vc = consumers.getBuffer(RenderLayers.lightning());
Matrix4f mat = matrices.peek().getPositionMatrix();
float alpha = MathHelper.sin(p * MathHelper.PI);
for (int b = 0; b != 8; b++) {
float ang = b * (MathHelper.TAU / 8.0f) + p * 2.5f;
float r = 0.98f;
int col1 = withAlpha(0xFF00E676, alpha * 0.85f);
int col2 = withAlpha(0xFFD500F9, 0.0f);
float x = MathHelper.cos(ang) * r;
float z = MathHelper.sin(ang) * r;
float h = 3.4f + p * 1.5f;
putV(vc, mat, x - 0.25f, 0.0f, z - 0.25f, col1);
putV(vc, mat, x + 0.25f, 0.0f, z + 0.25f, col1);
putV(vc, mat, x + 0.35f, h, z + 0.35f, col2);
putV(vc, mat, x - 0.35f, h, z - 0.35f, col2);
}
}
// ───── модель убитого ─────
    private record Corpse(Identifier skin, int texH, float yaw, boolean ghost, boolean player) {}

    private static final Identifier SMOKE_TEX = Identifier.of("sunvisuals", "generated_kill_smoke");
    private static final Identifier NOISE_TEX = Identifier.of("sunvisuals", "generated_kill_noise");

    private static void makeExtraTextures(MinecraftClient client) {
        NativeImage smoke = new NativeImage(NativeImage.Format.RGBA, 32, 32, false);
        NativeImage noise = new NativeImage(NativeImage.Format.RGBA, 16, 16, false);
        Random r = new Random(7);
        for (int y = 0; y != 32; y++) {
            for (int x = 0; x != 32; x++) {
                float dx = (x - 15.5f) / 16.0f, dy = (y - 15.5f) / 16.0f;
                float n = new Random((x / 3) * 341L + (y / 3) * 911L).nextFloat();
                float a = MathHelper.clamp((1.0f - MathHelper.sqrt(dx * dx + dy * dy)) * 2.2f - n * 0.6f, 0.0f, 1.0f);
                int v = 190 + (int) (n * 65);
                smoke.setColorArgb(x, y, ((int) (a * 255) << 24) | (v << 16) | (v << 8) | v);
            }
        }
        for (int y = 0; y != 16; y++) {
            for (int x = 0; x != 16; x++) {
                int v = 185 + r.nextInt(70);
                noise.setColorArgb(x, y, 0xFF000000 | (v << 16) | (v << 8) | v);
            }
        }
        client.getTextureManager().registerTexture(SMOKE_TEX, new NativeImageBackedTexture(() -> "kill_smoke", smoke));
        client.getTextureManager().registerTexture(NOISE_TEX, new NativeImageBackedTexture(() -> "kill_noise", noise));
    }

    private static Corpse corpseOf(LivingEntity e) {
        if (e instanceof net.minecraft.client.network.AbstractClientPlayerEntity pl) {
            return new Corpse(pl.getSkin().body().texturePath(), 64, e.getBodyYaw(), false, true);
        }
        String type = net.minecraft.registry.Registries.ENTITY_TYPE.getId(e.getType()).getPath();
        if (type.equals("zombie") || type.equals("husk") || type.equals("drowned")) {
            Identifier tex = Identifier.of("minecraft", "textures/entity/zombie/" + type + ".png");
            return new Corpse(tex, 64, e.getBodyYaw(), false, false);
        }
        // остальные мобы: светящийся силуэт цвета клиента
        return new Corpse(NOISE_TEX, 64, e.getBodyYaw(), true, false);
    }

    private static Corpse findCorpse(Vec3d pos, String name) {
        Seen best = null;
        double bestScore = 16.0; // не дальше 4 блоков, если имя не совпало
        for (Seen v : SEEN.values()) {
            if (name != null && name.equals(v.name()) && v.corpse().player()) return v.corpse();
            double d = v.pos().squaredDistanceTo(pos);
            if (d < bestScore) {
                bestScore = d;
                best = v;
            }
        }
        return best == null ? null : best.corpse();
    }

    // куски: центр x,y; размер w,h,d; uv; uv левой стороны для скинов игроков
    private static final int[][] PARTS = {
            {0, 28, 8, 8, 8, 0, 0, 0, 0},
            {0, 18, 8, 12, 4, 16, 16, 16, 16},
            {-6, 18, 4, 12, 4, 40, 16, 40, 16},
            {6, 18, 4, 12, 4, 40, 16, 32, 48},
            {-2, 6, 4, 12, 4, 0, 16, 0, 16},
            {2, 6, 4, 12, 4, 0, 16, 16, 48}
    };

    private static void renderCorpse(MatrixStack matrices, VertexConsumerProvider consumers, ActiveKillEffect eff, float p) {
        Corpse c = eff.corpse;
        if (c == null) return;
        int id = eff.effectId;
        float burst = 0, lift = 0, spin = 0, shrink = 1, fall = 0, alpha = p > 0.75f ? (1 - p) / 0.25f : 1;
        int tint = c.ghost ? eff.accentColor : 0xFFFFFFFF;

        switch (id) {
            case 16 -> { burst = Math.max(0, (p - 0.65f) / 0.35f); if (p > 0.65f) tint = 0xFF5A4A42; }
            case 12 -> { burst = Math.max(0, (p - 0.5f) / 0.5f); if (p > 0.5f) tint = 0xFF6B4030; }
            case 1 -> { burst = Math.max(0, (p - 0.35f) / 0.65f); tint = ((int) (p * 30) % 2 == 0) ? 0xFF90E8FF : 0xFF303030; }
            case 6, 19, 21 -> { tint = 0xFF90DFFF; burst = Math.max(0, (p - 0.55f) / 0.45f); }
            case 4, 9 -> { shrink = Math.max(0.02f, 1 - p); spin = p * p * 1400; lift = p * 1.0f; }
            case 5, 13, 17 -> { spin = p * p * 900; lift = p * p * 3.5f; }
            case 2, 10 -> { fall = Math.min(1, p * 2.2f) * -90; tint = 0xFFFFB6CC; }
            default -> { lift = p * p * 2.8f; spin = p * 160; alpha = 1 - p; }
        }

        VertexConsumer vc = consumers.getBuffer(RenderLayers.entityTranslucent(c.skin));
        float px = 0.9375f / 16.0f;
        matrices.push();
        matrices.translate(0, lift, 0);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-c.yaw + spin));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(fall));
        matrices.scale(shrink, shrink, shrink);

        for (int i = 0; i != PARTS.length; i++) {
            int[] part = PARTS[i];
            float ang = i * 2.4f;
            float fly = burst * (2.0f + (i % 3) * 0.8f);
            float x = part[0] * px + MathHelper.cos(ang) * fly;
            float y = part[1] * px + MathHelper.sin(Math.min(1, burst * 1.1f) * MathHelper.PI) * (1.5f + i * 0.25f) - burst * part[1] * px;
            float z = MathHelper.sin(ang) * fly;
            matrices.push();
            matrices.translate(x, Math.max(part[3] * px * 0.3f, y), z);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(burst * (260 + i * 70)));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(burst * (i % 2 == 0 ? 190 : -150)));
            int u = c.player ? part[7] : part[5], v = c.player ? part[8] : part[6];
            skinBox(vc, matrices.peek().getPositionMatrix(), part[2] * px / 2, part[3] * px / 2, part[4] * px / 2,
                    u, v, part[2], part[3], part[4], c.texH, withAlpha(tint, alpha * (c.ghost ? 0.7f : 1)));
            matrices.pop();
        }
        matrices.pop();
    }

    // коробка с развёрткой как у скина
    private static void skinBox(VertexConsumer vc, Matrix4f m, float x, float y, float z,
                                int u, int v, int w, int h, int d, int texH, int col) {
        face(vc, m, -x, y, z, x, y, z, x, -y, z, -x, -y, z, u + d, v + d, w, h, texH, col, 1.0f);
        face(vc, m, x, y, -z, -x, y, -z, -x, -y, -z, x, -y, -z, u + d + w + d, v + d, w, h, texH, col, 0.75f);
        face(vc, m, -x, y, -z, -x, y, z, -x, -y, z, -x, -y, -z, u, v + d, d, h, texH, col, 0.85f);
        face(vc, m, x, y, z, x, y, -z, x, -y, -z, x, -y, z, u + d + w, v + d, d, h, texH, col, 0.85f);
        face(vc, m, -x, y, -z, x, y, -z, x, y, z, -x, y, z, u + d, v, w, d, texH, col, 1.0f);
        face(vc, m, -x, -y, z, x, -y, z, x, -y, -z, -x, -y, -z, u + d + w, v, w, d, texH, col, 0.6f);
    }

    private static void face(VertexConsumer vc, Matrix4f m,
                             float x1, float y1, float z1, float x2, float y2, float z2,
                             float x3, float y3, float z3, float x4, float y4, float z4,
                             int u, int v, int w, int h, int texH, int col, float shade) {
        float u0 = u / 64.0f, u1 = (u + w) / 64.0f, v0 = v / (float) texH, v1 = (v + h) / (float) texH;
        int a = col >>> 24;
        int r = (int) (((col >> 16) & 255) * shade), g = (int) (((col >> 8) & 255) * shade), b = (int) ((col & 255) * shade);
        vc.vertex(m, x1, y1, z1).color(r, g, b, a).texture(u0, v0).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 1, 0);
        vc.vertex(m, x2, y2, z2).color(r, g, b, a).texture(u1, v0).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 1, 0);
        vc.vertex(m, x3, y3, z3).color(r, g, b, a).texture(u1, v1).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 1, 0);
        vc.vertex(m, x4, y4, z4).color(r, g, b, a).texture(u0, v1).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 1, 0);
    }

    private static void solid(VertexConsumer vc, Matrix4f m, float x, float y, float z, int col) {
        skinBox(vc, m, x, y, z, 0, 0, 16, 16, 16, 64, col);
    }

    // ───── шахед ─────
    private static void renderSmoothShahedStrike(MatrixStack matrices, VertexConsumerProvider consumers, Quaternionf camRot, float p, float from) {
        float sx = MathHelper.cos(from) * 42.0f, sz = MathHelper.sin(from) * 42.0f, sy = 20.0f;
        if (p < 0.65f) {
            float u = p / 0.65f;
            u = u * (0.6f + 0.4f * u); // разгоняется к цели

            // дымный след
            VertexConsumer smoke = consumers.getBuffer(RenderLayers.entityTranslucent(SMOKE_TEX));
            for (int i = 1; i != 22; i++) {
                float t = u - i * 0.012f;
                if (t < 0) break;
                drawBillboard(matrices, smoke, camRot, sx * (1 - t), sy * (1 - t * t) + 1.0f, sz * (1 - t),
                        0.15f + i * 0.028f, withAlpha(0xFF8A8A90, 0.55f * (1 - i / 22.0f)));
            }

            matrices.push();
            matrices.translate(sx * (1 - u), sy * (1 - u * u) + 1.0f, sz * (1 - u));
            matrices.multiply(RotationAxis.POSITIVE_Y.rotation((float) MathHelper.atan2(-sx, -sz)));
            matrices.multiply(RotationAxis.POSITIVE_X.rotation((float) MathHelper.atan2(2 * u * sy, 42.0f)));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(MathHelper.sin(u * 17.0f) * 5.0f));
            matrices.scale(1.35f, 1.35f, 1.35f);
            Matrix4f m = matrices.peek().getPositionMatrix();

            VertexConsumer body = consumers.getBuffer(RenderLayers.entityCutoutNoCull(NOISE_TEX));
            solid(body, m, 0.13f, 0.13f, 1.25f, 0xFF4A4E52);               // фюзеляж
            for (int side = -1; side <= 1; side += 2) {
                texQuad(body, m, 0, 0.01f, 0.75f, side * 1.45f, 0.01f, -0.75f, side * 1.45f, 0.01f, -1.1f, 0, 0.01f, -0.95f,
                        62, 66, 70, 255, 0, 1, 0);                          // дельта-крыло
                texQuad(body, m, side * 1.45f, 0.4f, -0.9f, side * 1.45f, 0.4f, -1.15f, side * 1.45f, -0.25f, -1.1f, side * 1.45f, -0.25f, -0.75f,
                        40, 43, 47, 255, side, 0, 0);                       // кили
            }
            matrices.push();
            matrices.translate(0, 0, 1.36f);
            solid(body, matrices.peek().getPositionMatrix(), 0.085f, 0.085f, 0.13f, 0xFF25282B);
            matrices.pop();
            matrices.push();
            matrices.translate(0, 0, -1.33f);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotation(p * 420.0f));
            solid(body, matrices.peek().getPositionMatrix(), 0.46f, 0.035f, 0.02f, 0xFF151515); // винт
            matrices.pop();
            matrices.pop();
            return;
        }

        // взрыв: вспышка, фонтан земли, дым, огонь
        float e = (p - 0.65f) / 0.35f;
        float out = 1 - (1 - e) * (1 - e);
        float fade = e > 0.6f ? (1 - e) / 0.4f : 1;

        VertexConsumer smoke = consumers.getBuffer(RenderLayers.entityTranslucent(SMOKE_TEX));
        for (int i = 0; i != 34; i++) {
            float a = i * 2.39996f;
            float rad = out * (0.3f + (i % 5) * 0.42f);
            float y = 0.4f + out * (i % 7) * 0.55f + e * 0.8f;
            drawBillboard(matrices, smoke, camRot, MathHelper.cos(a) * rad, y, MathHelper.sin(a) * rad,
                    0.6f + out * 0.8f, withAlpha(i % 4 == 0 ? 0xFF6E5448 : 0xFF2E2A29, 0.88f * fade));
        }

        VertexConsumer dirt = consumers.getBuffer(RenderLayers.entityTranslucent(NOISE_TEX));
        for (int i = 0; i != 60; i++) {
            float a = i * 2.39996f;
            float speed = 1.2f + (i % 7) * 0.55f;
            float up = 3.0f + (i % 5) * 1.4f;
            matrices.push();
            matrices.translate(MathHelper.cos(a) * speed * e * 2.2f, Math.max(0.06f, up * e * 2 - 8.0f * e * e), MathHelper.sin(a) * speed * e * 2.2f);
            matrices.multiply(RotationAxis.POSITIVE_X.rotation(e * 9 + i));
            matrices.multiply(RotationAxis.POSITIVE_Y.rotation(i));
            float size = 0.05f + (i % 4) * 0.035f;
            solid(dirt, matrices.peek().getPositionMatrix(), size, size, size, withAlpha(i % 3 == 0 ? 0xFF2B2523 : 0xFF6B4A32, fade));
            matrices.pop();
        }

        VertexConsumer glow = consumers.getBuffer(RenderLayers.entityTranslucent(GLOW_ORB_TEX));
        float flash = Math.max(0, 1 - e * 3.0f);
        drawBillboard(matrices, glow, camRot, 0, 1.2f, 0, 2.0f + e * 5.0f, withAlpha(0xFFFFE6A0, flash));
        drawBillboard(matrices, glow, camRot, 0, 0.9f, 0, 1.0f + out * 1.4f, withAlpha(0xFFFF6A10, Math.max(0, 1 - e * 1.7f)));
        for (int i = 0; i != 18; i++) { // огоньки на земле
            float a = i * 1.7f;
            float rad = 0.5f + (i % 4) * 0.5f;
            float flick = 0.14f + 0.07f * MathHelper.sin(p * 190 + i);
            drawBillboard(matrices, glow, camRot, MathHelper.cos(a) * rad, 0.18f, MathHelper.sin(a) * rad, flick, withAlpha(0xFFFF9A20, fade));
        }
        VertexConsumer ring = consumers.getBuffer(RenderLayers.lightning());
        drawRing(ring, matrices.peek().getPositionMatrix(), 0.06f, out * 5.0f - 0.35f > 0 ? out * 5.0f - 0.35f : 0, out * 5.0f,
                withAlpha(0xFFFFB060, Math.max(0, 1 - e * 2)));
    }

private static void glow(MatrixStack ms, VertexConsumerProvider c, Quaternionf cam, float x, float y, float z, float size, int col) {
        drawBillboard(ms, c.getBuffer(RenderLayers.entityTranslucent(GLOW_ORB_TEX)), cam, x, y, z, size, col);
    }

    private static void chunk(MatrixStack ms, VertexConsumerProvider c, float x, float y, float z,
                              float hx, float hy, float hz, float yaw, float tilt, int col) {
        ms.push();
        ms.translate(x, y, z);
        ms.multiply(RotationAxis.POSITIVE_Y.rotation(yaw));
        ms.multiply(RotationAxis.POSITIVE_Z.rotation(tilt));
        solid(c.getBuffer(RenderLayers.entityTranslucent(NOISE_TEX)), ms.peek().getPositionMatrix(), hx, hy, hz, col);
        ms.pop();
    }

    private static void ring(MatrixStack ms, VertexConsumerProvider c, float y, float r, float width, int col) {
        drawRing(c.getBuffer(RenderLayers.lightning()), ms.peek().getPositionMatrix(), y, Math.max(0, r - width), r, col);
    }

    private static void renderPremiumOrbEffect(MatrixStack ms, VertexConsumerProvider c, Quaternionf cam, int id, float p, int accent) {
        float fade = p > 0.7f ? (1 - p) / 0.3f : 1;
        float out = 1 - (1 - p) * (1 - p);
        switch (id) {
            case 1 -> { // молния: ломаные разряды
                if (p < 0.6f) {
                    Random r = new Random((long) (p * 40));
                    for (int bolt = 0; bolt != 3; bolt++) {
                        float x = 0, z = 0;
                        for (int i = 0; i != 40; i++) {
                            x += (r.nextFloat() - 0.5f) * 0.28f;
                            z += (r.nextFloat() - 0.5f) * 0.28f;
                            float y = 10 - i * 0.25f;
                            float k = i / 39.0f;
                            glow(ms, c, cam, x * (1 - k), y, z * (1 - k), bolt == 0 ? 0.3f : 0.17f, bolt == 0 ? 0xFFFFFFFF : 0xFF60C8FF);
                        }
                    }
                }
                ring(ms, c, 0.07f, out * 3.5f, 0.3f, withAlpha(0xFF80D8FF, 1 - p));
            }
            case 3 -> { // душа: огоньки уходят вверх по спирали
                for (int i = 0; i != 40; i++) {
                    float t = (p * 1.6f - i * 0.018f);
                    if (t < 0 || t > 1) continue;
                    float a = t * 11 + (i % 2) * MathHelper.PI;
                    glow(ms, c, cam, MathHelper.cos(a) * (0.7f - t * 0.5f), t * 4.5f, MathHelper.sin(a) * (0.7f - t * 0.5f),
                            0.26f * (1 - i / 50.0f), withAlpha(0xFFBFF6FF, 1 - t));
                }
                ring(ms, c, 0.07f, 1.2f, 0.12f, withAlpha(0xFFE0F7FA, fade * 0.7f));
            }
            case 4, 9 -> { // чёрная дыра и разлом: всё затягивает внутрь
                int col = id == 4 ? 0xFF9C6CFF : 0xFF5533CC;
                float size = MathHelper.sin(Math.min(1, p * 1.1f) * MathHelper.PI) * 0.55f;
                chunk(ms, c, 0, 1.2f, 0, size * 0.7f, size * 0.7f, size * 0.7f, p * 14, 0.78f, 0xFF050008);
                for (int i = 0; i != 60; i++) {
                    float t = (p * 2 + i / 60.0f) % 1.0f;
                    float a = i * 2.39996f + t * 7;
                    float r = (1 - t) * 2.6f + 0.35f;
                    glow(ms, c, cam, MathHelper.cos(a) * r, 1.2f + MathHelper.sin(a) * r * 0.22f, MathHelper.sin(a) * r,
                            0.06f + t * 0.12f, withAlpha(col, t * fade));
                }
                ring(ms, c, 1.2f, size * 2.2f, 0.25f, withAlpha(col, fade));
            }
            case 5 -> { // огненный смерч
                for (int i = 0; i != 90; i++) {
                    float t = (i / 90.0f + p * 1.5f) % 1.0f;
                    float a = p * 22 + i * 0.7f;
                    float r = 0.25f + t * 1.3f;
                    int col = t < 0.25f ? 0xFFFFF0A0 : t < 0.65f ? 0xFFFF7A10 : 0xFF992010;
                    glow(ms, c, cam, MathHelper.cos(a) * r, t * 4.2f, MathHelper.sin(a) * r, 0.34f * (1 - t * 0.4f), withAlpha(col, fade));
                }
                ring(ms, c, 0.07f, 1.7f, 0.5f, withAlpha(0xFFFF5500, fade * 0.8f));
            }
            case 6, 19, 21 -> { // лёд: шипы растут из земли и осколки
                float grow = Math.min(1, p * 3);
                for (int i = 0; i != 14; i++) {
                    float a = i * MathHelper.TAU / 14;
                    float r = 0.7f + (i % 2) * 0.6f;
                    float h = (0.5f + (i % 3) * 0.3f) * grow;
                    chunk(ms, c, MathHelper.cos(a) * r, h * 0.8f, MathHelper.sin(a) * r, 0.1f, h, 0.1f,
                            -a, -0.35f, withAlpha(i % 2 == 0 ? 0xFFBDEEFF : 0xFF66C8FF, 0.85f * fade));
                }
                for (int i = 0; i != 30; i++) {
                    float a = i * 2.39996f;
                    float r = out * (1 + (i % 4) * 0.6f);
                    glow(ms, c, cam, MathHelper.cos(a) * r, 0.3f + MathHelper.sin(p * MathHelper.PI) * (i % 5) * 0.5f, MathHelper.sin(a) * r,
                            0.1f, withAlpha(0xFFFFFFFF, fade));
                }
                ring(ms, c, 0.07f, out * 3, 0.35f, withAlpha(0xFF80E8FF, 1 - p));
            }
            case 12 -> { // метеорит: камень с огненным хвостом и кратер
                if (p < 0.5f) {
                    float u = p / 0.5f;
                    float k = 1 - u * u;
                    for (int i = 1; i != 20; i++) {
                        float t = k + i * 0.018f;
                        glow(ms, c, cam, t * 9, t * 16 + 1, t * 5, 0.75f - i * 0.03f,
                                withAlpha(i < 6 ? 0xFFFFD060 : 0xFFE04810, 1 - i / 20.0f));
                    }
                    chunk(ms, c, k * 9, k * 16 + 1, k * 5, 0.5f, 0.45f, 0.5f, u * 12, u * 9, 0xFF4A302A);
                } else {
                    float e = (p - 0.5f) / 0.5f;
                    glow(ms, c, cam, 0, 1, 0, 1.5f + e * 3.5f, withAlpha(0xFFFF8A20, Math.max(0, 1 - e * 1.6f)));
                    for (int i = 0; i != 40; i++) {
                        float a = i * 2.39996f;
                        float r = e * (1.5f + (i % 5) * 0.8f);
                        float size = 0.06f + (i % 3) * 0.05f;
                        chunk(ms, c, MathHelper.cos(a) * r, Math.max(0.08f, (2 + i % 4) * e * 2.4f - 8 * e * e), MathHelper.sin(a) * r,
                                size, size, size, i + e * 8, e * 11, withAlpha(i % 4 == 0 ? 0xFFFF6A10 : 0xFF50342A, 1 - e));
                    }
                    ring(ms, c, 0.07f, e * 4.5f, 0.5f, withAlpha(0xFFFF6D00, 1 - e));
                }
            }
            case 8, 10, 13, 15 -> { // монеты, лепестки, изумруды, аметисты
                for (int i = 0; i != 46; i++) {
                    float a = i * 2.39996f + (id == 13 ? p * 9 : 0);
                    float r = (id == 13 ? 0.5f + (i % 5) * 0.25f : 0.3f + out * (i % 6) * 0.42f);
                    float y = id == 8 ? 4.5f - p * (3.5f + (i % 5)) + (i % 7) * 0.3f
                            : id == 13 ? p * 4 * (0.4f + (i % 4) * 0.2f) + 0.2f
                            : 1.2f + out * (1 + i % 4) * 0.5f - p * p * (2.5f + i % 3);
                    int col = id == 8 ? 0xFFFFD23F : id == 10 ? 0xFFFF9EC4 : id == 13 ? 0xFF20E080 : 0xFFC060FF;
                    float w = id == 10 ? 0.11f : id == 8 ? 0.1f : 0.06f;
                    float h = id == 10 ? 0.015f : id == 8 ? 0.1f : 0.16f;
                    float d = id == 8 ? 0.02f : id == 10 ? 0.07f : 0.06f;
                    chunk(ms, c, MathHelper.cos(a) * r, Math.max(0.05f, y), MathHelper.sin(a) * r, w, h, d,
                            p * 10 + i, id == 10 ? MathHelper.sin(p * 12 + i) : 0.4f, withAlpha(col, fade));
                    if (i % 5 == 0) glow(ms, c, cam, MathHelper.cos(a) * r, Math.max(0.05f, y), MathHelper.sin(a) * r, 0.3f, withAlpha(col, fade * 0.5f));
                }
            }
            case 11 -> { // плазменная сфера с орбитами
                float radius = MathHelper.sin(p * MathHelper.PI) * 1.6f;
                for (int orbit = 0; orbit != 3; orbit++) {
                    for (int i = 0; i != 30; i++) {
                        float a = i * MathHelper.TAU / 30 + p * (9 + orbit * 3);
                        float x = MathHelper.cos(a) * radius, y = MathHelper.sin(a) * radius;
                        glow(ms, c, cam, orbit == 2 ? 0 : x, 1.2f + (orbit == 1 ? 0 : y), orbit == 0 ? y * 0.3f : orbit == 1 ? y : x,
                                0.05f + i * 0.005f, withAlpha(0xFF30C0FF, fade));
                    }
                }
                glow(ms, c, cam, 0, 1.2f, 0, radius * 0.9f, withAlpha(0xFFB0F0FF, 0.7f * fade));
            }
            default -> { // неоновый луч и полярная звезда
                int col = id == 7 ? 0xFFD500F9 : id == 22 ? 0xFF80D8FF : accent;
                float width = MathHelper.sin(p * MathHelper.PI) * 0.35f;
                VertexConsumer beam = c.getBuffer(RenderLayers.lightning());
                Matrix4f m = ms.peek().getPositionMatrix();
                drawGlowBox(beam, m, 0, 6, 0, width, 6, width, withAlpha(col, 0.45f * fade));
                drawGlowBox(beam, m, 0, 6, 0, width * 0.35f, 6, width * 0.35f, withAlpha(0xFFFFFFFF, fade));
                for (int i = 0; i != 5; i++) {
                    float t = (p * 2 + i * 0.2f) % 1.0f;
                    ring(ms, c, t * 5, 0.5f + width * 2, 0.1f, withAlpha(col, (1 - t) * fade));
                }
                if (id == 22) {
                    for (int i = 0; i != 40; i++) {
                        float a = i / 40.0f * MathHelper.TAU;
                        float r = (i % 5 == 0 ? 2.0f : 0.6f) * out;
                        glow(ms, c, cam, MathHelper.cos(a) * r, 3.5f + MathHelper.sin(a) * r, 0, 0.2f, withAlpha(0xFFFFFFFF, fade));
                    }
                }
            }
        }
    }

private static void drawBillboard(MatrixStack matrices, VertexConsumer vc, Quaternionf camRot, float x, float y, float z, float size, int argb) {
matrices.push();
matrices.translate(x, y, z);
matrices.multiply(camRot);
Matrix4f mat = matrices.peek().getPositionMatrix();
int a = (argb >>> 24) & 0xFF;
int r = (argb >>> 16) & 0xFF;
int g = (argb >>> 8) & 0xFF;
int b = argb & 0xFF;
vc.vertex(mat, -size, -size, 0.0f).color(r, g, b, a).texture(0.0f, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0.0f, 0.0f, 1.0f);
vc.vertex(mat, size, -size, 0.0f).color(r, g, b, a).texture(1.0f, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0.0f, 0.0f, 1.0f);
vc.vertex(mat, size, size, 0.0f).color(r, g, b, a).texture(1.0f, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0.0f, 0.0f, 1.0f);
vc.vertex(mat, -size, size, 0.0f).color(r, g, b, a).texture(0.0f, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0.0f, 0.0f, 1.0f);
matrices.pop();
}
private static void drawRing(VertexConsumer vc, Matrix4f mat, float y, float rIn, float rOut, int col) {
int segs = 36;
for (int i = 0; i != segs; i++) {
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
private static void texQuad(VertexConsumer vc, Matrix4f mat,
float x1, float y1, float z1, float x2, float y2, float z2,
float x3, float y3, float z3, float x4, float y4, float z4,
int r, int g, int b, int a, float nx, float ny, float nz) {
vc.vertex(mat, x1, y1, z1).color(r, g, b, a).texture(0.0f, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nx, ny, nz);
vc.vertex(mat, x2, y2, z2).color(r, g, b, a).texture(0.0f, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nx, ny, nz);
vc.vertex(mat, x3, y3, z3).color(r, g, b, a).texture(1.0f, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nx, ny, nz);
vc.vertex(mat, x4, y4, z4).color(r, g, b, a).texture(1.0f, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nx, ny, nz);
}
private static void drawGlowBox(VertexConsumer vc, Matrix4f mat, float cx, float cy, float cz, float hx, float hy, float hz, int col) {
float x0 = cx - hx, x1 = cx + hx, y0 = cy - hy, y1 = cy + hy, z0 = cz - hz, z1 = cz + hz;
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
public static Text styled(String s) {
return SunFont.styled(s);
}
}
