package com.sunvisuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class VisualsGuiScreen extends Screen {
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

        this.addDrawableChild(ButtonWidget.builder(getToggleText("Target HUD", SunVisualsClient.targetHudEnabled), button -> {
            SunVisualsClient.targetHudEnabled = !SunVisualsClient.targetHudEnabled;
            button.setMessage(getToggleText("Target HUD", SunVisualsClient.targetHudEnabled));
        }).dimensions(centerX - 80, startY, 160, 20).build());

        this.addDrawableChild(ButtonWidget.builder(getToggleText("Custom Hit Color", SunVisualsClient.hitColorEnabled), button -> {
            SunVisualsClient.hitColorEnabled = !SunVisualsClient.hitColorEnabled;
            button.setMessage(getToggleText("Custom Hit Color", SunVisualsClient.hitColorEnabled));
        }).dimensions(centerX - 80, startY + 26, 160, 20).build());

        this.addDrawableChild(ButtonWidget.builder(getToggleText("Hit Particles", SunVisualsClient.hitParticlesEnabled), button -> {
            SunVisualsClient.hitParticlesEnabled = !SunVisualsClient.hitParticlesEnabled;
            button.setMessage(getToggleText("Hit Particles", SunVisualsClient.hitParticlesEnabled));
        }).dimensions(centerX - 80, startY + 52, 160, 20).build());
    }

    private Text getToggleText(String name, boolean state) {
        return Text.literal(name + ": " + (state ? "§aON" : "§cOFF"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        int centerX = this.width / 2;
        int startY = this.height / 2 - 70;

        context.fill(centerX - 95, startY - 10, centerX + 95, startY + 115, 0xC012121A);
        context.drawBorder(centerX - 95, startY - 10, 190, 125, 0xFFFFAA00);
        context.drawCenteredTextWithShadow(this.textRenderer, "§6§lSunVisuals 1.21.11", centerX, startY, 0xFFFFFFFF);
        context.drawCenteredTextWithShadow(this.textRenderer, "§7(Перетащи Target HUD мышкой)", centerX, startY + 100, 0xFFAAAAAA);

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && SunVisualsClient.targetHudEnabled) {
            if (mouseX >= SunVisualsClient.hudX && mouseX <= SunVisualsClient.hudX + 135 &&
                mouseY >= SunVisualsClient.hudY && mouseY <= SunVisualsClient.hudY + 42) {
                draggingHud = true;
                dragOffsetX = (int) mouseX - SunVisualsClient.hudX;
                dragOffsetY = (int) mouseY - SunVisualsClient.hudY;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (draggingHud) {
            SunVisualsClient.hudX = (int) mouseX - dragOffsetX;
            SunVisualsClient.hudY = (int) mouseY - dragOffsetY;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingHud = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
