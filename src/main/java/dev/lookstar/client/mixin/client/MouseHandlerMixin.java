package dev.lookstar.client.mixin.client;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.input.MouseButtonEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

 
@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
    @Unique
    private static final Minecraft mc = Minecraft.getInstance();

    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void onMouseButtonInject(long window, MouseButtonInfo input, int action, CallbackInfo ci) {
        int button = input.button();

        double x = mc.mouseHandler.xpos() * (double) mc.getWindow().getGuiScaledWidth() / mc.getWindow().getScreenWidth();
        double y = mc.mouseHandler.ypos() * (double) mc.getWindow().getGuiScaledHeight() / mc.getWindow().getScreenHeight();

        MouseButtonEvent event = new MouseButtonEvent(button, action, 0, x, y);
        LookStarClient.getInstance().getEventBus().post(event);
        if (event.isCancelled()) {
            ci.cancel();
        }
    }
}
