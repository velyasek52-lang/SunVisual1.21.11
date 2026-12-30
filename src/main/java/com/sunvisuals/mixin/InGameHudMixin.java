package com.sunvisuals.mixin;

import com.sunvisuals.SunMediaTracker;
import com.sunvisuals.SunRender2D;
import com.sunvisuals.render.AtmosphereAndTargetRenderer;
import com.sunvisuals.render.CosmeticsRenderer;
import com.sunvisuals.render.PvpHelpersRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class InGameHudMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void onRenderHud(DrawContext ctx, RenderTickCounter tickCounter, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        SunMediaTracker.renderDynamicIsland(ctx, client);
        AtmosphereAndTargetRenderer.renderHuds(ctx, client);
        PvpHelpersRenderer.renderAll(ctx, client);
        CosmeticsRenderer.renderCornerAiPetHud(ctx, client);
        SunRender2D.renderGuiShatter(ctx, 0.016f);
    }
}
