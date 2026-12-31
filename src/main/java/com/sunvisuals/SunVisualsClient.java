package com.sunvisuals;

import com.sunvisuals.core.VisualConfig;
import com.sunvisuals.render.AtmosphereAndTargetRenderer;
import com.sunvisuals.render.KillEffectsRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

public class SunVisualsClient implements ClientModInitializer {

    private static KeyBinding openGuiKey;

    private static int lastAttackedEntityId = -1;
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
                lastAttackTimeMs = System.currentTimeMillis();
            }
            return ActionResult.PASS;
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
                if (lastAttackedEntityId != -1 && System.currentTimeMillis() - lastAttackTimeMs < 8000L) {
                    Entity target = client.world.getEntityById(lastAttackedEntityId);
                    if (target instanceof LivingEntity living) {
                        if ((living.isDead() || living.getHealth() <= 0.0f) && lastTriggeredDeadId != living.getId()) {
                            lastTriggeredDeadId = living.getId();
                            KillEffectsRenderer.spawn(living);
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
            KillEffectsRenderer.renderWorld(context.matrices(), context.consumers(), cameraPos);
            SunMediaTracker.renderWorldLyricsInFrontOfPlayer(context.matrices(), context.consumers(), cameraPos, tickDelta);
            CsGuiScreen.renderWorld3DPreviewIfNeeded(context.matrices(), context.consumers());
        });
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
