package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.ChatAdditionEvent;
import dev.lookstar.client.event.payload.render.ChatRenderEvent;
import dev.lookstar.client.event.payload.render.RenderChatEvent;
import dev.lookstar.client.event.payload.render.RenderChatLineEvent;
import dev.lookstar.client.util.chat.AnimatedChatGraphicsAccess;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

public final class ChatComponentHooks {

    private static GuiGraphics graphics;
    private static int tickCount;
    private static int chatWidth;
    private static int lineHeight;
    private static int pass;
    private static AnimatedChatGraphicsAccess access;

    private ChatComponentHooks() {
    }

    public static void renderStart(@NonNull GuiGraphics frameGraphics, int frameTickCount, int width, int height) {
        graphics = frameGraphics;
        tickCount = frameTickCount;
        chatWidth = width;
        lineHeight = height;
        pass = 0;
    }

    public static void drawLines(
            @NonNull ChatComponent chat,
            ChatComponent.ChatGraphicsAccess base,
            int x,
            int y,
            boolean active,
            int scrollbarPos
    ) {
        AnimatedChatGraphicsAccess animated = new AnimatedChatGraphicsAccess(base);
        access = animated;

        try {
            if (LookStarClient.isInitialized()) {
                RenderChatEvent event = new RenderChatEvent(graphics, y, active, chatWidth, lineHeight, scrollbarPos);
                LookStarClient.getInstance().getEventBus().post(event);
                animated.setBaseOffset(event.getOffsetX(), event.getOffsetY());
            }

            chat.render(animated, x, y, active);
        } finally {
            access = null;
        }
    }

    public static int forEachLine(
            @NonNull ChatComponent chat,
            ChatComponent.AlphaCalculator alphaCalculator,
            ChatComponent.LineConsumer lineConsumer
    ) {
        AnimatedChatGraphicsAccess current = access;

        if (current == null) {
            return chat.forEachLine(alphaCalculator, lineConsumer);
        }

        RenderChatLineEvent.Pass passType = pass++ == 0 ? RenderChatLineEvent.Pass.BACKGROUND : RenderChatLineEvent.Pass.TEXT;

        return chat.forEachLine(alphaCalculator, (line, index, alpha) -> {
            beginChatLine(current, line, index, alpha, passType);

            try {
                lineConsumer.accept(line, index, alpha);
            } finally {
                current.resetLine();
            }
        });
    }

    private static void beginChatLine(
            @NonNull AnimatedChatGraphicsAccess target,
            GuiMessage.Line line,
            int index,
            float alpha,
            RenderChatLineEvent.Pass passType
    ) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        RenderChatLineEvent event = new RenderChatLineEvent(graphics, line, tickCount, index, alpha, passType, chatWidth, lineHeight);
        LookStarClient.getInstance().getEventBus().post(event);

        target.setTextOnly(event.isTextOnly());
        target.setLineOffset(event.getXOffset());
        target.setLineAlphaScale(event.getAlphaScale());
    }

    public static void addMessageEnd(@NonNull Component message) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        LookStarClient.getInstance().getEventBus().post(new ChatAdditionEvent(message));
    }

    public static void screenRenderEnd(@NonNull GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        LookStarClient.getInstance().getEventBus().post(new ChatRenderEvent(graphics, mouseX, mouseY, partialTicks));
    }
}
