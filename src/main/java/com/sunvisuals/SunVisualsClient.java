package com.sunvisuals;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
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
        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("sunvisuals", "main"));
        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.sunvisuals.gui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                category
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
            if (world.isClient() && entity instanceof LivingEntity living) {
                currentTarget = living;
                lastHitTime = System.currentTimeMillis();

                if (hitParticlesEnabled) {
                    for (int i = 0; i < 8; i++) {
                        double offsetX = (Math.random() - 0.5) * 0.8;
                        double offsetY = Math.random() * living.getHeight();
                        double offsetZ = (Math.random() - 0.5) * 0.8;
                        world.addParticleClient(ParticleTypes.END_ROD,
                                living.getX() + offsetX,
                                living.getY() + offsetY,
                                living.getZ() + offsetZ,
                                0.0, 0.05, 0.0);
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
        drawOutline(context, hudX, hudY, width, height, 0xFFFFAA00);

        context.fill(hudX + 6, hudY + 6, hudX + 36, hudY + 36, 0xFF2B2D42);
        String initial = target.getName().getString().isEmpty() ? "?" : target.getName().getString().substring(0, 1).toUpperCase();
        context.drawCenteredTextWithShadow(client.textRenderer, initial, hudX + 21, hudY + 17, 0xFFFFAA00);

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

    public static void drawOutline(DrawContext context, int x, int y, int w, int h, int color) {
        context.fill(x, y, x + w, y + 1, color);
        context.fill(x, y + h - 1, x + w, y + h, color);
        context.fill(x, y, x + 1, y + h, color);
        context.fill(x + w - 1, y, x + w, y + h, color);
    }

    public static class VisualsGuiScreen extends Screen {
        private boolean draggingHud = false;
        private int dragOffsetX = 0;
        private int dragOffsetY = 0;

        public VisualsGuiScreen() {
            super(Text.literal("SunVisuals"));
        }

        @Override
        protected void init() {
            int centerX = this.width / 2;
            int startY = this.height / 2 - 45;

            this.addDrawableChild(ButtonWidget.builder(getToggleText("Target HUD", targetHudEnabled), button -> {
                targetHudEnabled = !targetHudEnabled;
                button.setMessage(getToggleText("Target HUD", targetHudEnabled));
            }).dimensions(centerX - 80, startY, 160, 20).build());

            this.addDrawableChild(ButtonWidget.builder(getToggleText("Custom Hit Color", hitColorEnabled), button -> {
                hitColorEnabled = !hitColorEnabled;
                button.setMessage(getToggleText("Custom Hit Color", hitColorEnabled));
            }).dimensions(centerX - 80, startY + 26, 160, 20).build());

            this.addDrawableChild(ButtonWidget.builder(getToggleText("Hit Particles", hitParticlesEnabled), button -> {
                hitParticlesEnabled = !hitParticlesEnabled;
                button.setMessage(getToggleText("Hit Particles", hitParticlesEnabled));
            }).dimensions(centerX - 80, startY + 52, 160, 20).build());
        }

        private Text getToggleText(String name, boolean state) {
            return Text.literal(name + ": " + (state ? "§aON" : "§cOFF"));
        }

        @Override
        public void render(DrawContext context, int mouseX, int mouseY, float delta) {
            int centerX = this.width / 2;
            int startY = this.height / 2 - 70;

            context.fill(centerX - 95, startY - 10, centerX + 95, startY + 115, 0xC012121A);
            drawOutline(context, centerX - 95, startY - 10, 190, 125, 0xFFFFAA00);
            context.drawCenteredTextWithShadow(this.textRenderer, "§6§lSunVisuals 1.21.11", centerX, startY, 0xFFFFFFFF);
            context.drawCenteredTextWithShadow(this.textRenderer, "§7(Перетащи Target HUD мышкой)", centerX, startY + 100, 0xFFAAAAAA);

            super.render(context, mouseX, mouseY, delta);
        }

        @Override
        public boolean mouseClicked(Click click, boolean doubled) {
            double mouseX = click.x();
            double mouseY = click.y();
            if (click.button() == 0 && targetHudEnabled) {
                if (mouseX >= hudX && mouseX <= hudX + 135 &&
                    mouseY >= hudY && mouseY <= hudY + 42) {
                    draggingHud = true;
                    dragOffsetX = (int) mouseX - hudX;
                    dragOffsetY = (int) mouseY - hudY;
                    return true;
                }
            }
            return super.mouseClicked(click, doubled);
        }

        @Override
        public boolean mouseDragged(Click click, double deltaX, double deltaY) {
            if (draggingHud) {
                hudX = (int) click.x() - dragOffsetX;
                hudY = (int) click.y() - dragOffsetY;
                return true;
            }
            return super.mouseDragged(click, deltaX, deltaY);
        }

        @Override
        public boolean mouseReleased(Click click) {
            draggingHud = false;
            return super.mouseReleased(click);
        }

        @Override
        public boolean shouldPause() {
            return false;
        }
    }
}
