package com.sunvisuals;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;

public class SunVisualsClient implements ClientModInitializer {
    public static boolean targetHudEnabled = true;
    public static boolean hitColorEnabled = true;
    public static boolean hitParticlesEnabled = true;

    public static int hudX = 20;
    public static int hudY = 20;

    public static LivingEntity currentTarget = null;
    public static long lastHitTime = 0;

    private static KeyBinding openGuiKey;

    @Override
    public void onInitializeClient() {
        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.sunvisuals.gui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "category.sunvisuals"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.wasPressed()) {
                client.setScreen(new VisualsGuiScreen());
            }
            if (currentTarget != null && (!currentTarget.isAlive() || System.currentTimeMillis() - lastHitTime > 4000)) {
                currentTarget = null;
            }
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient && entity instanceof LivingEntity living) {
                currentTarget = living;
                lastHitTime = System.currentTimeMillis();

                if (hitParticlesEnabled) {
                    for (int i = 0; i < 8; i++) {
                        double offsetX = (Math.random() - 0.5) * 0.8;
                        double offsetY = Math.random() * living.getHeight();
                        double offsetZ = (Math.random() - 0.5) * 0.8;
                        world.addParticle(ParticleTypes.END_ROD,
                                living.getX() + offsetX,
                                living.getY() + offsetY,
                                living.getZ() + offsetZ,
                                0, 0.05, 0);
                    }
                }
            }
            return ActionResult.PASS;
        });

        HudRenderCallback.EVENT.register((drawContext, renderTickCounter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null || !targetHudEnabled) return;

            LivingEntity targetToRender = currentTarget;
            if (targetToRender == null && client.currentScreen instanceof VisualsGuiScreen) {
                targetToRender = client.player;
            }

            if (targetToRender != null) {
                renderTargetHud(drawContext, client, targetToRender);
            }
        });
    }

    private void renderTargetHud(DrawContext context, MinecraftClient client, LivingEntity target) {
        int width = 135;
        int height = 42;

        context.fill(hudX, hudY, hudX + width, hudY + height, 0xB012121A);
        context.drawBorder(hudX, hudY, width, height, 0xFFFFAA00);

        if (target instanceof AbstractClientPlayerEntity playerTarget) {
            PlayerSkinDrawer.draw(context, playerTarget.getSkinTextures(), hudX + 6, hudY + 6, 30);
        } else {
            context.fill(hudX + 6, hudY + 6, hudX + 36, hudY + 36, 0xFF2B2D42);
        }

        String name = target.getName().getString();
        context.drawTextWithShadow(client.textRenderer, name, hudX + 42, hudY + 8, 0xFFFFFFFF);

        float hp = Math.max(0, target.getHealth());
        float maxHp = Math.max(1, target.getMaxHealth());
        float ratio = Math.min(1.0f, hp / maxHp);

        int barX = hudX + 42;
        int barY = hudY + 24;
        int barWidth = 85;
        int barHeight = 8;

        context.fill(barX, barY, barX + barWidth, barY + barHeight, 0xFF2A2A35);
        context.fill(barX, barY, barX + (int)(barWidth * ratio), barY + barHeight, 0xFFFFAA00);

        String hpText = String.format("%.1f HP", hp);
        context.drawTextWithShadow(client.textRenderer, hpText, barX + 24, barY, 0xFFFFFFFF);
    }
}
