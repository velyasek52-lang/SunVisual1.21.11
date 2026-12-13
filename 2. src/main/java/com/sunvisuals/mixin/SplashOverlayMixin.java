package com.sunvisuals.mixin;

import com.sunvisuals.SunModels3D;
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

        float rise = Math.min(1.0f, elapsed / 1200.0f);
        float ease = 1.0f - (float) Math.pow(1.0f - rise, 3.0);
        int liftOffset = (int) ((1.0f - rise) * 85);
        int hy = cy + 28 + liftOffset;

        SunVisualsClient.drawSmoothRect(ctx, cx - 44, hy - 44, 88, 88, 44, SunModels3D.withAlpha((int) (ease * 55), accent));
        int handFill = SunModels3D.withAlpha((int) (ease * 235), 0x161823);
        int handEdge = SunModels3D.withAlpha((int) (ease * 180), accent);

        SunVisualsClient.drawSmoothRect(ctx, cx - 10, hy + 34, 20, 48, 8, handFill);
        SunVisualsClient.drawSmoothRect(ctx, cx - 22, hy + 14, 44, 26, 11, handFill);
        ctx.fill(cx - 21, hy + 38, cx + 21, hy + 39, handEdge);

        SunVisualsClient.drawSmoothRect(ctx, cx - 32, hy + 8, 12, 18, 6, handFill);
        SunVisualsClient.drawSmoothRect(ctx, cx - 22, hy + 2, 9, 16, 4, handFill);
        SunVisualsClient.drawSmoothRect(ctx, cx - 10, hy - 1, 9, 18, 4, handFill);
        SunVisualsClient.drawSmoothRect(ctx, cx + 2, hy + 1, 9, 16, 4, handFill);
        SunVisualsClient.drawSmoothRect(ctx, cx + 14, hy + 5, 9, 14, 4, handFill);

        double t = System.currentTimeMillis() / 1000.0;
        int logoY = hy - 22 + (int) (Math.sin(t * 2.4) * 4);
        double rot = t * 1.8;

        for (int i = 0; i < 24; i++) {
            double a = rot + (Math.PI * 2 * i) / 24.0;
            int ox = cx + (int) (Math.cos(a) * 28);
            int oy = logoY + (int) (Math.sin(a) * 9);
            ctx.fill(ox - 1, oy - 1, ox + 1, oy + 1, SunModels3D.withAlpha((int) (ease * 170), (i % 3 == 0) ? 0xFFFFFFFF : accent));
        }

        float spinScale = (float) Math.abs(Math.cos(rot * 0.85));
        int badgeW = Math.max(8, (int) (26 * spinScale));
        int badgeH = 26;
        SunVisualsClient.drawSmoothRect(ctx, cx - badgeW / 2 - 2, logoY - badgeH / 2 - 2, badgeW + 4, badgeH + 4, 8, SunModels3D.withAlpha((int) (ease * 80), accent));
        SunVisualsClient.drawSmoothRect(ctx, cx - badgeW / 2, logoY - badgeH / 2, badgeW, badgeH, 7, SunModels3D.withAlpha((int) (ease * 245), 0x0E1018));
        if (badgeW >= 12) {
            SunModels3D.drawPlayerBadge2D(ctx, cx - badgeW / 2 + 3, logoY - badgeH / 2 + 3, Math.min(badgeW - 6, 20), accent);
        }

        SunVisualsClient.drawCleanText(ctx, client, "Здравствуйте, юзер!", cx, cy - 82, 0xFFFFFFFF, true);

        int barW = 190, barH = 5;
        int bx = cx - barW / 2, by = cy + 82;
        SunVisualsClient.drawSmoothRect(ctx, bx, by, barW, barH, 3, 0xFF1A1B26);
        float prog = Math.min(1.0f, (elapsed % 3200L) / 3200.0f);
        int fillW = Math.max(8, (int) (barW * prog));
        SunVisualsClient.drawSmoothRect(ctx, bx, by, fillW, barH, 3, accent);
    }
}
