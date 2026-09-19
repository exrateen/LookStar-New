package dev.lookstar.client.mixin.client;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.TextTransformEvent;
import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

 
@Mixin(EditBox.class)
public class EditBoxMixin {

    @ModifyVariable(method = "renderWidget", at = @At("STORE"), ordinal = 0)
    private String onRenderValue(String text) {
        if (!LookStarClient.isInitialized()) {
            return text;
        }

        TextTransformEvent event = new TextTransformEvent(text, TextTransformEvent.Context.EDIT_BOX);
        LookStarClient.getInstance().getEventBus().post(event);
        return event.getText();
    }
}
