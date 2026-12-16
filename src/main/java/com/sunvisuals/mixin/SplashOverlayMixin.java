package com.sunvisuals.mixin;

import com.sunvisuals.SunFont;
import com.sunvisuals.SunModels3D;
import com.sunvisuals.SunVisualsClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Overlay;
import net.minecraft.client.gui.screen.SplashOverlay;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(MinecraftClient.class)
public abstract class SplashOverlayMixin {

    @Redirect(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/screen/Overlay;render(Lnet/minecraft/client/gui/DrawContext;IIF)V"
            )
    )
    private void redirectSplashOverlayRender(Overlay overlay, DrawContext ctx, int mouseX, int mouseY, float delta) {
        overlay.render(ctx, mouseX, mouseY, delta);

        if (overlay instanceof SplashOverlay) {
            MinecraftClient client = (MinecraftClient) (Object) this;
            int sw = client.getWindow().getScaledWidth();
            int sh = client.getWindow().getScaledHeight();
            long now = Util.getMeasuringTimeMs();
            int accent = SunVisualsClient.getAccentColor() | 0xFF000000;

            ctx.fill(0, 0, sw, sh, 0xFF07080C);

            int cx = sw / 2;
            int cy = sh / 2;

            int pulse = (int) (Math.abs(Math.sin(now * 0.004)) * 6);
            SunModels3D.drawPlayerBadge2D(ctx, cx - 26 - pulse / 2, cy - 68 - pulse / 2, 52 + pulse, accent);

            SunFont.drawScaledText(ctx, client, "SUN VISUALS", cx, cy - 4, 1.45f, 0xFFFFFFFF, true);
            String sub = "Загрузка клиента 1.21.11...";
            SunFont.drawText(ctx, client, sub, cx - SunFont.getWidth(client, sub) / 2, cy + 16, 0xFF94A3B8);

            int barW = 230;
            int barH = 8;
            int barX = cx - barW / 2;
            int barY = cy + 36;
            SunVisualsClient.drawSmoothRect(ctx, barX, barY, barW, barH, 4, 0xFF161923);

            float cycle = (float) ((now % 1600L) / 1600.0);
            int runnerW = 84;
            int runnerX = barX + (int) ((barW - runnerW) * (0.5 - 0.5 * Math.cos(cycle * Math.PI * 2.0)));
            SunVisualsClient.drawSmoothRect(ctx, runnerX, barY, runnerW, barH, 4, accent);
        }
    }
}
