package com.sunvisuals.mixin;

import com.sunvisuals.SunAnimatedBg;
import com.sunvisuals.SunFont;
import com.sunvisuals.SunRender2D;
import com.sunvisuals.core.VisualConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.world.LevelLoadingScreen;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelLoadingScreen.class)
public abstract class LevelLoadingScreenMixin extends Screen {

    protected LevelLoadingScreenMixin(Text title) {
        super(title);
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void onRenderWorldLoading(DrawContext ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!VisualConfig.INSTANCE.smoothWorldLoadingEnabled) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        SunAnimatedBg.render(ctx, this.width, this.height, 255);
        ctx.fill(0, 0, this.width, this.height, 0x99080A12);

        int boxW = 240;
        int boxH = 74;
        int bx = (this.width - boxW) / 2;
        int by = (this.height - boxH) / 2;

        SunRender2D.drawGlassPanel(ctx, bx, by, boxW, boxH, 14, 0xE60B0D14);
        SunFont.drawScaledText(ctx, mc, "Заходим в мир...", bx + boxW / 2, by + 20, 1.15f, 0xFFFFFFFF, true);

        float wave = (float) ((System.currentTimeMillis() % 1400L) / 1400.0);
        int barW = 190;
        int barX = bx + (boxW - barW) / 2;
        int barY = by + 46;

        SunRender2D.drawRoundedRect(ctx, barX, barY, barW, 5, 3, 0xFF1A1E29);
        int sliderW = 68;
        int sliderX = barX + (int) ((barW - sliderW) * (0.5f - 0.5f * MathHelper.cos(wave * MathHelper.TAU)));
        SunRender2D.drawRoundedRect(ctx, sliderX, barY, sliderW, 5, 3, VisualConfig.INSTANCE.accentColor);

        ci.cancel();
    }
}
