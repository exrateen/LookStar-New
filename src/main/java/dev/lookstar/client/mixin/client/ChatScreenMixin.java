package dev.lookstar.client.mixin.client;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.ChatRenderEvent;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatScreen.class)
public class ChatScreenMixin {

    @Inject(method = "render", at = @At("TAIL"))
    private void onRender(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks, CallbackInfo ci) {

        LookStarClient.getInstance()
                .getEventBus()
                .post(new ChatRenderEvent(graphics, mouseX, mouseY, partialTicks));
    }
}