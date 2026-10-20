package dev.lookstar.client.hooks;

import com.mojang.blaze3d.platform.Window;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.game.WindowTitleEvent;
import dev.lookstar.client.util.dwm.DarkWindowUtil;
import org.jspecify.annotations.NonNull;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public final class WindowHooks {

    private WindowHooks() {
    }

    public static void setTitleStart(@NonNull Window window, @NonNull String title, @NonNull CallbackInfo ci) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        WindowTitleEvent event = new WindowTitleEvent(title);
        LookStarClient.getInstance().getEventBus().post(event);

        if (!title.equals(event.getTitle())) {
            window.setTitle(event.getTitle());
            ci.cancel();
        }
    }

    public static void constructorEnd(@NonNull Window window) {
        DarkWindowUtil.applyDarkMode(window);
    }
}
