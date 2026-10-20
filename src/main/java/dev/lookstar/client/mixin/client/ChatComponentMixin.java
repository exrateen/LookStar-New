package dev.lookstar.client.mixin.client;

import dev.lookstar.client.hooks.ChatComponentHooks;
import net.minecraft.client.GuiMessageTag;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin {

    @Shadow
    public int chatScrollbarPos;

    @Shadow
    public abstract int getWidth();

    @Shadow
    public abstract int getLineHeight();

    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;IIIZZ)V", at = @At("HEAD"))
    private void lstar$captureChatFrame(GuiGraphics graphics, Font font, int tickCount, int mouseX, int mouseY, boolean focused, boolean insertionMode, CallbackInfo ci) {
        ChatComponentHooks.renderStart(graphics, tickCount, this.getWidth(), this.getLineHeight());
    }

    @Redirect(method = "render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;IIIZZ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent;render(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IIZ)V"))
    private void lstar$drawChat(ChatComponent instance, ChatComponent.ChatGraphicsAccess chatGraphicsAccess, int i, int j, boolean bl) {
        ChatComponentHooks.drawLines(instance, chatGraphicsAccess, i, j, bl, this.chatScrollbarPos);
    }

    @Redirect(method = "render(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IIZ)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent;forEachLine(Lnet/minecraft/client/gui/components/ChatComponent$AlphaCalculator;Lnet/minecraft/client/gui/components/ChatComponent$LineConsumer;)I"))
    private int lstar$animateChatLines(ChatComponent instance, ChatComponent.AlphaCalculator alphaCalculator, ChatComponent.LineConsumer lineConsumer) {
        return ChatComponentHooks.forEachLine(instance, alphaCalculator, lineConsumer);
    }

    @Inject(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V", at = @At("TAIL"))
    private void lstar$onChatMessageAdded(Component message, MessageSignature signature, GuiMessageTag tag, CallbackInfo ci) {
        ChatComponentHooks.addMessageEnd(message);
    }
}
