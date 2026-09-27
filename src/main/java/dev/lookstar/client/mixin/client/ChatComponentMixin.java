package dev.lookstar.client.mixin.client;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.ChatAdditionEvent;
import dev.lookstar.client.event.payload.render.RenderChatEvent;
import dev.lookstar.client.event.payload.render.RenderChatLineEvent;
import dev.lookstar.client.util.chat.AnimatedChatGraphicsAccess;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.GuiMessageTag;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin {

    @Shadow
    public int chatScrollbarPos;

    @Shadow
    public int getWidth() {
        throw new AssertionError();
    }

    @Shadow
    public int getLineHeight() {
        throw new AssertionError();
    }

    @Unique
    private GuiGraphics lstar$graphics;

    @Unique
    private int lstar$tickCount;

    @Unique
    private int lstar$chatWidth;

    @Unique
    private int lstar$lineHeight;

    @Unique
    private int lstar$pass;

    @Unique
    private AnimatedChatGraphicsAccess lstar$access;

    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;IIIZZ)V", at = @At("HEAD"))
    private void lstar$captureChatFrame(GuiGraphics graphics, Font font, int tickCount, int mouseX, int mouseY, boolean focused, boolean insertionMode, CallbackInfo ci) {
        this.lstar$graphics = graphics;
        this.lstar$tickCount = tickCount;
        this.lstar$chatWidth = this.getWidth();
        this.lstar$lineHeight = this.getLineHeight();
        this.lstar$pass = 0;
    }

    @Redirect(method = "render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;IIIZZ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent;render(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IIZ)V"))
    private void lstar$drawChat(ChatComponent instance, ChatComponent.ChatGraphicsAccess chatGraphicsAccess, int i, int j, boolean bl) {
        AnimatedChatGraphicsAccess animated = new AnimatedChatGraphicsAccess(chatGraphicsAccess);
        this.lstar$access = animated;

        try {
            if (LookStarClient.isInitialized()) {
                RenderChatEvent event = new RenderChatEvent(this.lstar$graphics, j, bl, this.lstar$chatWidth, this.lstar$lineHeight, this.chatScrollbarPos);
                LookStarClient.getInstance().getEventBus().post(event);
                animated.setBaseOffset(event.getOffsetX(), event.getOffsetY());
            }

            instance.render(animated, i, j, bl);
        } finally {
            this.lstar$access = null;
        }
    }

    @Redirect(method = "render(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IIZ)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent;forEachLine(Lnet/minecraft/client/gui/components/ChatComponent$AlphaCalculator;Lnet/minecraft/client/gui/components/ChatComponent$LineConsumer;)I"))
    private int lstar$animateChatLines(ChatComponent instance, ChatComponent.AlphaCalculator alphaCalculator, ChatComponent.LineConsumer lineConsumer) {
        AnimatedChatGraphicsAccess access = this.lstar$access;

        if (access == null) {
            return instance.forEachLine(alphaCalculator, lineConsumer);
        }

        RenderChatLineEvent.Pass pass = this.lstar$pass++ == 0 ? RenderChatLineEvent.Pass.BACKGROUND : RenderChatLineEvent.Pass.TEXT;

        return instance.forEachLine(alphaCalculator, (line, index, alpha) -> {
            this.lstar$beginChatLine(access, line, index, alpha, pass);

            try {
                lineConsumer.accept(line, index, alpha);
            } finally {
                access.resetLine();
            }
        });
    }

    @Inject(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V", at = @At("TAIL"))
    private void lstar$onChatMessageAdded(Component message, MessageSignature signature, GuiMessageTag tag, CallbackInfo ci) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        LookStarClient.getInstance().getEventBus().post(new ChatAdditionEvent(message));
    }

    @Unique
    private void lstar$beginChatLine(AnimatedChatGraphicsAccess access, GuiMessage.Line line, int index, float alpha, RenderChatLineEvent.Pass pass) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        RenderChatLineEvent event = new RenderChatLineEvent(this.lstar$graphics, line, this.lstar$tickCount, index, alpha, pass, this.lstar$chatWidth, this.lstar$lineHeight);
        LookStarClient.getInstance().getEventBus().post(event);

        access.setTextOnly(event.isTextOnly());
        access.setLineOffset(event.getXOffset());
        access.setLineAlphaScale(event.getAlphaScale());
    }
}
