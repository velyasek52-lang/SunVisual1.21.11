package com.sunvisuals.mixin;

import com.sunvisuals.SunVisualsClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.SplashOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SplashOverlay.class)
public class SplashOverlayMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void onRenderSplash(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (SunVisualsClient.cfg.customLoading) {
            SunVisualsClient.renderCustomLoadingOverlay(context, MinecraftClient.getInstance());
        }
    }
}
