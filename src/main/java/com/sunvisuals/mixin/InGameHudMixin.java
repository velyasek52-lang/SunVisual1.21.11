package com.sunvisuals.mixin;

import com.sunvisuals.SunVisualsClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class InGameHudMixin {

    @Inject(method = "renderHotbar", at = @At("HEAD"), cancellable = true)
    private void onRenderHotbar(DrawContext ctx, RenderTickCounter tickCounter, CallbackInfo ci) {
        if (!SunVisualsClient.cfg.customHotbar) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || !(client.getCameraEntity() instanceof PlayerEntity player)) return;

        ci.cancel();

        int sw = ctx.getScaledWindowWidth();
        int sh = ctx.getScaledWindowHeight();
        int barW = 182;
        int barH = 22;
        int x = sw / 2 - barW / 2;
        int y = sh - barH - 3;

        // Тонкая белая обводка 1px + глубокий чёрный фон хотбара
        ctx.fill(x - 1, y - 1, x + barW + 1, y + barH + 1, 0xCCFFFFFF);
        ctx.fill(x, y, x + barW, y + barH, 0xEB07080C);

     int selected = player.getInventory().getSelectedSlot();
        int accent = SunVisualsClient.getAccentColor();

        for (int i = 0; i < 9; i++) {
            int sx = x + 1 + i * 20;
            int sy = y + 1;
            if (i == selected) {
                ctx.fill(sx, sy, sx + 20, sy + 20, 0x38FFFFFF);
                ctx.fill(sx, sy, sx + 20, sy + 1, accent);
                ctx.fill(sx, sy + 19, sx + 20, sy + 20, accent);
            }

            ItemStack stack = player.getInventory().getStack(i);
            if (!stack.isEmpty()) {
                ctx.drawItem(player, stack, sx + 2, sy + 2, i + 1);
                ctx.drawStackOverlay(client.textRenderer, stack, sx + 2, sy + 2);
            }
        }

        // Левая рука (Offhand), если в ней есть предмет
        ItemStack offhand = player.getOffHandStack();
        if (!offhand.isEmpty()) {
            int ox = x - 26;
            ctx.fill(ox - 1, y - 1, ox + 21, y + barH + 1, 0xCCFFFFFF);
            ctx.fill(ox, y, ox + 20, y + barH, 0xEB07080C);
            ctx.drawItem(player, offhand, ox + 2, y + 3, 10);
            ctx.drawStackOverlay(client.textRenderer, offhand, ox + 2, y + 3);
        }
    }
}
