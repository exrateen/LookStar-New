package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.input.KeyInputEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.jspecify.annotations.NonNull;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public final class KeyboardHandlerHooks {

    private KeyboardHandlerHooks() {
    }

    public static void keyPressStart(@NonNull KeyEvent input, int action, @NonNull CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();

        if (mc.screen != null || !LookStarClient.isInitialized()) {
            return;
        }

        KeyInputEvent event = new KeyInputEvent(input.key(), action, 0);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            ci.cancel();
        }
    }
}
