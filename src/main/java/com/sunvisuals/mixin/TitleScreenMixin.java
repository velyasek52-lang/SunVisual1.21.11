package com.sunvisuals.mixin;

import com.sunvisuals.SunMenus;
import com.sunvisuals.core.VisualConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public class TitleScreenMixin {
    @Inject(method = "init", at = @At("HEAD"), cancellable = true)
    private void onInit(CallbackInfo ci) {
        if (!VisualConfig.INSTANCE.customMainMenuEnabled) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (VisualConfig.INSTANCE.clockScreenEnabled && !SunMenus.pressAnyKeyPassed) {
            client.setScreen(new SunMenus.PressAnyKeyScreen());
        } else {
            client.setScreen(new SunMenus.SunMainMenuScreen());
        }
        ci.cancel();
    }
}
