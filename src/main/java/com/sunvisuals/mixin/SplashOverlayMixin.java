package com.sunvisuals.mixin;

import com.sunvisuals.SunMenus;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.SplashOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SplashOverlay.class)
public class SplashOverlayMixin {

    @Shadow
    private float progress;

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void onRenderSplashHead(DrawContext ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (SunMenus.splashCompletedOnce) {
            SunMenus.renderCustomSplash(ctx, ctx.getScaledWindowWidth(), ctx.getScaledWindowHeight(), this.progress, 1.0f);
            ci.cancel();
        }
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void onRenderSplashTail(DrawContext ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!SunMenus.splashCompletedOnce) {
            SunMenus.renderCustomSplash(ctx, ctx.getScaledWindowWidth(), ctx.getScaledWindowHeight(), this.progress, 1.0f);
        }
    }
}
