package com.sunvisuals;

import com.sunvisuals.core.VisualConfig;
import com.sunvisuals.render.AtmosphereAndTargetRenderer;
import com.sunvisuals.render.CosmeticsRenderer;
import com.sunvisuals.render.KillEffectsRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

public class SunVisualsClient implements ClientModInitializer {

    private static KeyBinding openGuiKey;
    private static int lastAttackedEntityId = -1;
    private static long lastAttackTimeMs = 0L;
    private static int lastTriggeredDeadId = -1;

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
                AtmosphereAndTargetRenderer.onAttackEntity(living);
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

                AtmosphereAndTargetRenderer.tick(client);
                CosmeticsRenderer.tick(client);
            }
        });

        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            if (context.matrices() == null || context.consumers() == null) return;
            Vec3d cameraPos = context.worldState().cameraRenderState.pos;
            float tickDelta = 1.0f;
            if (net.minecraft.client.MinecraftClient.getInstance() != null) {
                tickDelta = net.minecraft.client.MinecraftClient.getInstance().getRenderTickCounter().getTickProgress(false);
            }

            AtmosphereAndTargetRenderer.renderWorldEffects(context.matrices(), context.consumers(), cameraPos, tickDelta);
            KillEffectsRenderer.renderWorld(context.matrices(), context.consumers(), cameraPos);
            SunMediaTracker.renderWorldLyricsInFrontOfPlayer(context.matrices(), context.consumers(), cameraPos, tickDelta);
            CsGuiScreen.renderWorld3DPreviewIfNeeded(context.matrices(), context.consumers());
        });
    }
}
