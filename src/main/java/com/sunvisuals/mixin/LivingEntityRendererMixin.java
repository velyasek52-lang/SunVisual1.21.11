package com.sunvisuals.mixin;

import com.sunvisuals.SunVisualsClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin {
    @ModifyVariable(method = "getOverlay", at = @At("STORE"), ordinal = 0)
    private static int customHitColor(int original) {
        if (SunVisualsClient.hitColorEnabled && original == OverlayTexture.getUv(0.0F, true)) {
            return OverlayTexture.packUv(8, 3);
        }
        return original;
    }
}
