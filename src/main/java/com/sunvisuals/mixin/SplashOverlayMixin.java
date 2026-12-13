package com.sunvisuals.mixin;

import com.sunvisuals.SunVisualsClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.SplashOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SplashOverlay.class)
public class SplashOverlayMixin {

    @Unique
    private static final long SUN_SPLASH_START = System.currentTimeMillis();

    @Inject(method = "render", at = @At("TAIL"))
    private void onRenderSunSplash(DrawContext ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!SunVisualsClient.cfg.customMenu) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) return;

        int w = ctx.getScaledWindowWidth();
        int h = ctx.getScaledWindowHeight();
        int cx = w / 2;
        int cy = h / 2;
        int accent = SunVisualsClient.getAccentColor();
        long elapsed = System.currentTimeMillis() - SUN_SPLASH_START;

        ctx.fill(0, 0, w, h, 0xFF07080C);
        SunVisualsClient.drawCleanText(ctx, client, "Здравствуйте, юзер!", cx, cy - 16, 0xFFFFFFFF, true);

        int barW = 190, barH = 6;
        int bx = cx - barW / 2, by = cy + 12;
        SunVisualsClient.drawSmoothRect(ctx, bx, by, barW, barH, 3, 0xFF1A1B26);
        float prog = Math.min(1.0f, (elapsed % 3200L) / 3200.0f);
        int fillW = Math.max(8, (int) (barW * prog));
        SunVisualsClient.drawSmoothRect(ctx, bx, by, fillW, barH, 3, accent);
    }
}
