package com.sunvisuals.mixin;

import com.sunvisuals.SunVisualsClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin extends Screen {

    protected ChatScreenMixin(Text title) {
        super(title);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void onChatMouseClicked(Click click, boolean doubled, CallbackInfoReturnable<Boolean> cir) {
        if (click.button() == 0 && SunVisualsClient.handleHudMouseClick(click.x(), click.y(), this.width, this.height)) {
            cir.setReturnValue(true);
        }
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        SunVisualsClient.handleHudMouseDrag(click.x(), click.y());
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        SunVisualsClient.handleHudMouseRelease();
        return super.mouseReleased(click);
    }
}
