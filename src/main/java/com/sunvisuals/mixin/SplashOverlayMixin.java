package com.sunvisuals.mixin;

import com.sunvisuals.SunFont;
import com.sunvisuals.SunModels3D;
import com.sunvisuals.SunVisualsClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.SplashOverlay;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class SplashOverlayMixin {

    @Shadow @Final private MinecraftClient client;

    @Inject(method = "render", at = @At("RETURN"), require = 0)
    private void renderCustomLoadingOverlay(RenderTickCounter tickCounter, boolean tick, CallbackInfo ci) {
        if (this.client == null || !(this.client.getOverlay() instanceof SplashOverlay)) return;

        DrawContext ctx = new DrawContext(this.client, this.client.getBufferBuilders().getEntityVertexConsumers());
        int sw = this.client.getWindow().getScaledWidth();
        int sh = this.client.getWindow().getScaledHeight();
        long now = Util.getMeasuringTimeMs();
        int accent = SunVisualsClient.getAccentColor();

        ctx.fill(0, 0, sw, sh, 0xFF07080C);

        int cx = sw / 2;
        int cy = sh / 2;

        int pulse = (int) (Math.abs(Math.sin(now * 0.004)) * 5);
        SunModels3D.drawPlayerBadge2D(ctx, cx - 24 - pulse / 2, cy - 64 - pulse / 2, 48 + pulse, accent);

        SunFont.drawScaledText(ctx, this.client, "SUN VISUALS", cx, cy - 4, 1.35f, 0xFFFFFFFF, true);
        String sub = "Загрузка модулей 1.21.11...";
        SunFont.drawText(ctx, this.client, sub, cx - SunFont.getWidth(this.client, sub) / 2, cy + 14, 0xFF94A3B8);

        int barW = 220;
        int barH = 7;
        int barX = cx - barW / 2;
        int barY = cy + 32;
        SunVisualsClient.drawSmoothRect(ctx, barX, barY, barW, barH, 3, 0xFF161923);

        float animProg = (float) ((now % 1800L) / 1800.0);
        int runnerW = 75;
        int runnerX = barX + (int) ((barW - runnerW) * (0.5 - 0.5 * Math.cos(animProg * Math.PI * 2.0)));
        SunVisualsClient.drawSmoothRect(ctx, runnerX, barY, runnerW, barH, 3, accent);
    }
}
