package com.sunvisuals;

import com.sunvisuals.core.VisualConfig;
import com.sunvisuals.render.AtmosphereAndTargetRenderer;
import com.sunvisuals.render.CosmeticsRenderer;
import com.sunvisuals.render.KillEffectsRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Locale;

public class SunVisualsClient implements ClientModInitializer {

    private static KeyBinding openGuiKey;

    private static int lastAttackedEntityId = -1;
    private static String lastAttackedName = "";
    private static Vec3d lastAttackedPos = null;
    private static float lastKnownHealth = 20.0f;
    private static boolean lastAttackedWasPlayer = false;
    private static long lastAttackTimeMs = 0L;
    private static int lastTriggeredDeadId = -1;

    private static int draggingHudId = 0;
    private static int dragOffsetX = 0;
    private static int dragOffsetY = 0;

    @Override
    public void onInitializeClient() {
        VisualConfig.load();
        SunMediaTracker.init();

        KeyBinding.Category sunCategory = KeyBinding.Category.create(Identifier.of("sunvisuals", "main"));
        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.sunvisuals.open_gui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                sunCategory
        ));

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient() && entity instanceof LivingEntity living && living != player) {
                AtmosphereAndTargetRenderer.onPlayerAttackEntity(living);
                lastAttackedEntityId = living.getId();
                lastAttackedName = living.getName().getString();
                lastAttackedPos = living.getEntityPos();
                lastKnownHealth = living.getHealth();
                lastAttackedWasPlayer = (living instanceof PlayerEntity);
                lastAttackTimeMs = System.currentTimeMillis();
                if (lastTriggeredDeadId == living.getId()) {
                    lastTriggeredDeadId = -1;
                }
            }
            return ActionResult.PASS;
        });

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || message == null) return;
            checkChatKillMessage(message.getString());
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new CsGuiScreen());
                } else if (client.currentScreen instanceof CsGuiScreen) {
                    client.setScreen(null);
                }
            }

            if (client.world != null && client.player != null) {
                long now = System.currentTimeMillis();
                if (lastAttackedEntityId != -1 && (now - lastAttackTimeMs) < 7000L && lastTriggeredDeadId != lastAttackedEntityId) {
                    Entity target = client.world.getEntityById(lastAttackedEntityId);

                    if (target instanceof LivingEntity living) {
                        lastAttackedPos = living.getEntityPos();
                        lastKnownHealth = living.getHealth();

                        if (living.isDead() || living.getHealth() <= 0.0f) {
                            lastTriggeredDeadId = lastAttackedEntityId;
                            KillEffectsRenderer.spawnAt(lastAttackedPos, lastAttackedName, lastAttackedWasPlayer);
                        } else if (living.isRemoved() && lastAttackedWasPlayer && lastAttackedPos != null) {
                            if (isConfirmedPlayerDeath(client, lastAttackedPos, lastKnownHealth, now - lastAttackTimeMs)) {
                                lastTriggeredDeadId = lastAttackedEntityId;
                                KillEffectsRenderer.spawnAt(lastAttackedPos, lastAttackedName, true);
                            }
                        }
                    } else if (lastAttackedWasPlayer && lastAttackedPos != null) {
                        if (isConfirmedPlayerDeath(client, lastAttackedPos, lastKnownHealth, now - lastAttackTimeMs)) {
                            lastTriggeredDeadId = lastAttackedEntityId;
                            KillEffectsRenderer.spawnAt(lastAttackedPos, lastAttackedName, true);
                        }
                    }
                }

                AtmosphereAndTargetRenderer.tickClientEffects(client);
            }
        });

        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            if (context.matrices() == null || context.consumers() == null) return;
            Vec3d cameraPos = context.worldState().cameraRenderState.pos;
            float tickDelta = 1.0f;
            if (MinecraftClient.getInstance() != null) {
                tickDelta = MinecraftClient.getInstance().getRenderTickCounter().getTickProgress(false);
            }

            AtmosphereAndTargetRenderer.renderAll(context.matrices(), context.consumers(), cameraPos, tickDelta);
            CosmeticsRenderer.renderAllPlayersInWorld(context.matrices(), context.consumers(), cameraPos, tickDelta);
            KillEffectsRenderer.renderWorld(context.matrices(), context.consumers(), cameraPos);
            SunMediaTracker.renderWorldLyricsInFrontOfPlayer(context.matrices(), context.consumers(), cameraPos, tickDelta);
            CsGuiScreen.renderWorld3DPreviewIfNeeded(context.matrices(), context.consumers());
        });
    }

    private static boolean isConfirmedPlayerDeath(MinecraftClient client, Vec3d pos, float lastHp, long sinceAttackMs) {
        if (client.world == null || pos == null || sinceAttackMs > 4500L) return false;
        Box lootBox = new Box(pos.x - 2.5, pos.y - 1.5, pos.z - 2.5, pos.x + 2.5, pos.y + 2.5, pos.z + 2.5);
        List drops = client.world.getEntitiesByClass(ItemEntity.class, lootBox, item -> item.age <= 6);
        if (!drops.isEmpty()) {
            return true;
        }
        return lastHp <= 5.0f && sinceAttackMs <= 1800L;
    }

    private static void checkChatKillMessage(String rawText) {
        if (rawText == null || rawText.isEmpty() || lastAttackedEntityId == -1 || lastTriggeredDeadId == lastAttackedEntityId) {
            return;
        }
        if (System.currentTimeMillis() - lastAttackTimeMs > 8000L || lastAttackedName.isEmpty() || lastAttackedPos == null) {
            return;
        }
        String lower = rawText.toLowerCase(Locale.ROOT);
        String targetLower = lastAttackedName.toLowerCase(Locale.ROOT);
        if (!lower.contains(targetLower)) return;

        boolean hasKillWord = lower.contains("убил")
                || lower.contains("погиб")
                || lower.contains("умер")
                || lower.contains("пал от")
                || lower.contains("killed")
                || lower.contains("slain")
                || lower.contains("died");

        if (hasKillWord) {
            lastTriggeredDeadId = lastAttackedEntityId;
            KillEffectsRenderer.spawnAt(lastAttackedPos, lastAttackedName, lastAttackedWasPlayer);
        }
    }

    public static boolean handleHudMouseClick(double mx, double my, int screenW, int screenH) {
        VisualConfig cfg = VisualConfig.INSTANCE;
        int ix = (cfg.dynamicIslandX >= 0) ? cfg.dynamicIslandX : (screenW / 2 - 110);
        int iy = (cfg.dynamicIslandY >= 0) ? cfg.dynamicIslandY : 8;
        if (cfg.dynamicIslandEnabled && mx >= ix && mx <= ix + 220 && my >= iy && my <= iy + 22) {
            draggingHudId = 1;
            dragOffsetX = (int) mx - ix;
            dragOffsetY = (int) my - iy;
            return true;
        }

        int tx = (cfg.targetHudX >= 0) ? cfg.targetHudX : (screenW / 2 + 16);
        int ty = (cfg.targetHudY >= 0) ? cfg.targetHudY : (screenH / 2 + 16);
        if (cfg.targetHudEnabled && mx >= tx && mx <= tx + 135 && my >= ty && my <= ty + 42) {
            draggingHudId = 2;
            dragOffsetX = (int) mx - tx;
            dragOffsetY = (int) my - ty;
            return true;
        }

        int px = (cfg.cornerPetX >= 0) ? cfg.cornerPetX : (screenW - 58);
        int py = (cfg.cornerPetY >= 0) ? cfg.cornerPetY : (screenH - 58);
        if (cfg.selectedPet != 0 && mx >= px && mx <= px + 48 && my >= py && my <= py + 48) {
            draggingHudId = 3;
            dragOffsetX = (int) mx - px;
            dragOffsetY = (int) my - py;
            return true;
        }
        return false;
    }

    public static void handleHudMouseDrag(double mx, double my) {
        if (draggingHudId == 0) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        int sw = (mc != null && mc.getWindow() != null) ? mc.getWindow().getScaledWidth() : 854;
        int sh = (mc != null && mc.getWindow() != null) ? mc.getWindow().getScaledHeight() : 480;
        VisualConfig cfg = VisualConfig.INSTANCE;

        if (draggingHudId == 1) {
cfg.dynamicIslandX = MathHelper.clamp((int) mx - dragOffsetX, 4, Math.max(10, sw - 120));
cfg.dynamicIslandY = MathHelper.clamp((int) my - dragOffsetY, 4, Math.max(10, sh - 24));
} else if (draggingHudId == 2) {
cfg.targetHudX = MathHelper.clamp((int) mx - dragOffsetX, 4, Math.max(10, sw - 135));
cfg.targetHudY = MathHelper.clamp((int) my - dragOffsetY, 4, Math.max(10, sh - 42));
} else if (draggingHudId == 3) {
cfg.cornerPetX = MathHelper.clamp((int) mx - dragOffsetX, 4, Math.max(10, sw - 48));
cfg.cornerPetY = MathHelper.clamp((int) my - dragOffsetY, 4, Math.max(10, sh - 48));
}
}
public static void handleHudMouseRelease() {
if (draggingHudId != 0) {
draggingHudId = 0;
VisualConfig.save();
}
}
}
