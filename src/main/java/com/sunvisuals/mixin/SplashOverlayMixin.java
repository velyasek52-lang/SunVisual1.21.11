package com.sunvisuals.mixin;

import com.sunvisuals.SunFont;
import com.sunvisuals.SunRender2D;
import com.sunvisuals.core.VisualConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.SplashOverlay;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SplashOverlay.class)
public class SplashOverlayMixin {

    @Shadow
    private float progress;

    @Inject(method = "render", at = @At("TAIL"))
    private void onRenderSplashTail(DrawContext ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.textRenderer == null) return;

        int sw = ctx.getScaledWindowWidth();
        int sh = ctx.getScaledWindowHeight();
        int accent = (VisualConfig.INSTANCE != null) ? VisualConfig.INSTANCE.accentColor : 0xFF00E5FF;

        ctx.fill(0, 0, sw, sh, 0xFF080A10);

        int barW = Math.min(280, sw - 60);
        int barX = (sw - barW) / 2;
        int barY = sh / 2 + 18;

        SunFont.drawScaledText(ctx, client, "SUNVISUALS", sw / 2, sh / 2 - 22, 1.45f, 0xFFFFFFFF, true);

        float clamped = MathHelper.clamp(this.progress, 0.0f, 1.0f);
        SunRender2D.drawRoundedRect(ctx, barX, barY, barW, 5, 3, 0xFF141926);
        int fillW = Math.max(6, (int) (barW * clamped));
        SunRender2D.drawRoundedRect(ctx, barX, barY, fillW, 5, 3, accent);

        int pct = (int) (clamped * 100.0f);
        SunFont.drawScaledText(ctx, client, "Загрузка... " + pct + "%", sw / 2, barY + 12, 0.80f, 0xFFB0B8C8, true);
    }
}
