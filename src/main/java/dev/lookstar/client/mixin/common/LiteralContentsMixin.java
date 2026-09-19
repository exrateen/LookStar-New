package dev.lookstar.client.mixin.common;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.TextTransformEvent;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.contents.PlainTextContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

 
@Mixin(PlainTextContents.LiteralContents.class)
public class LiteralContentsMixin {

    @ModifyVariable(method = "visit(Lnet/minecraft/network/chat/FormattedText$ContentConsumer;)Ljava/util/Optional;", at = @At("HEAD"), argsOnly = true)
    private <T> FormattedText.ContentConsumer<T> lstar$replaceVisit(FormattedText.ContentConsumer<T> consumer) {
        return text -> consumer.accept(lookstar$transform(text, TextTransformEvent.Context.FORMATTED_TEXT));
    }

    @ModifyVariable(method = "visit(Lnet/minecraft/network/chat/FormattedText$StyledContentConsumer;Lnet/minecraft/network/chat/Style;)Ljava/util/Optional;", at = @At("HEAD"), argsOnly = true)
    private <T> FormattedText.StyledContentConsumer<T> lstar$replaceStyledVisit(FormattedText.StyledContentConsumer<T> consumer) {
        return (style, text) -> consumer.accept(style, lookstar$transform(text, TextTransformEvent.Context.STYLED_TEXT));
    }

    @Unique
    private String lookstar$transform(String text, TextTransformEvent.Context context) {
        if (!LookStarClient.isInitialized()) {
            return text;
        }

        TextTransformEvent event = new TextTransformEvent(text, context);
        LookStarClient.getInstance().getEventBus().post(event);
        return event.getText();
    }
}
