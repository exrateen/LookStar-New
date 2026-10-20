package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.input.MouseButtonEvent;
import net.minecraft.client.Minecraft;
import org.jspecify.annotations.NonNull;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public final class MouseHandlerHooks {

    private MouseHandlerHooks() {
    }

    public static void onButtonStart(int button, int action, @NonNull CallbackInfo ci) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();

        double x = mc.mouseHandler.xpos() * (double) mc.getWindow().getGuiScaledWidth() / mc.getWindow().getScreenWidth();
        double y = mc.mouseHandler.ypos() * (double) mc.getWindow().getGuiScaledHeight() / mc.getWindow().getScreenHeight();

        MouseButtonEvent event = new MouseButtonEvent(button, action, 0, x, y);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            ci.cancel();
        }
    }
}
