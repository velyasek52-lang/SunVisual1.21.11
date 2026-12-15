package com.sunvisuals.mixin;

import com.sunvisuals.SunFont;
import com.sunvisuals.SunModels3D;
import com.sunvisuals.SunVisualsClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.SplashOverlay;
import net.minecraft.resource.ResourceReload;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;
import java.util.function.Consumer;

@Mixin(SplashOverlay.class)
public abstract class SplashOverlayMixin {

    @Shadow @Final private MinecraftClient client;
    @Shadow @Final private ResourceReload reload;
    @Shadow @Final private Consumer<Optional<Throwable>> exceptionHandler;
    @Shadow @Final private boolean reloading;
    @Shadow private float progress;
    @Shadow private long reloadCompleteTime;
    @Shadow private long reloadStartTime;

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void renderCustomSunSplash(DrawContext ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        int sw = this.client.getWindow().getScaledWidth();
        int sh = this.client.getWindow().getScaledHeight();
        long now = Util.getMeasuringTimeMs();

        if (this.reloading && this.reloadStartTime == -1L) {
            this.reloadStartTime = now;
        }

        float fadeOut = this.reloadCompleteTime > -1L ? (float) (now - this.reloadCompleteTime) / 600.0F : -1.0F;
        if (fadeOut >= 1.0F) {
            this.client.setOverlay(null);
            ci.cancel();
            return;
        }

        float targetProgress = this.reload.getProgress();
        this.progress = MathHelper.clamp(this.progress * 0.90F + targetProgress * 0.10F, 0.0F, 1.0F);
        int alpha = (int) ((1.0F - MathHelper.clamp(fadeOut, 0.0F, 1.0F)) * 255.0F);
        int accent = SunVisualsClient.getAccentColor();

        // Тёмный премиум-фон загрузки
        ctx.fill(0, 0, sw, sh, SunModels3D.withAlpha(alpha, 0xFF07080C));

        int cx = sw / 2;
        int cy = sh / 2;

        // Пульсирующее лого Солнца в центре
        int pulse = (int) (Math.abs(Math.sin(now * 0.004)) * 4);
        SunModels3D.drawPlayerBadge2D(ctx, cx - 22 - pulse / 2, cy - 58 - pulse / 2, 44 + pulse, accent);

        // Название и подпись
        SunFont.drawText(ctx, this.client, "SUN VISUALS", cx - SunFont.getWidth(this.client, "SUN VISUALS") / 2, cy - 4, SunModels3D.withAlpha(alpha, 0xFFFFFFFF));
        String sub = "Загрузка модулей 1.21.11...";
        SunFont.drawText(ctx, this.client, sub, cx - SunFont.getWidth(this.client, sub) / 2, cy + 10, SunModels3D.withAlpha(alpha, 0xFF94A3B8));

        // Плавная полоса прогресса в цвет темы + проценты
        int barW = 210;
        int barH = 7;
        int barX = cx - barW / 2;
        int barY = cy + 28;
        SunVisualsClient.drawSmoothRect(ctx, barX, barY, barW, barH, 3, SunModels3D.withAlpha(alpha, 0xFF161923));
        int fillW = Math.max(8, (int) (barW * this.progress));
        SunVisualsClient.drawSmoothRect(ctx, barX, barY, fillW, barH, 3, SunModels3D.withAlpha(alpha, accent));

        String pct = (int) (this.progress * 100) + "%";
        SunFont.drawText(ctx, this.client, pct, cx - SunFont.getWidth(this.client, pct) / 2, barY + 13, SunModels3D.withAlpha(alpha, accent));

        if (this.reload.isComplete() && this.reloadCompleteTime == -1L) {
            this.reloadCompleteTime = now;
            try {
                this.reload.throwException();
                this.exceptionHandler.accept(Optional.empty());
            } catch (Throwable t) {
                this.exceptionHandler.accept(Optional.of(t));
            }
            if (this.client.currentScreen != null) {
                this.client.currentScreen.init(sw, sh);
            }
        }

        ci.cancel();
    }
}
