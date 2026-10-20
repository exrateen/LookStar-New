package dev.lookstar.client.hooks;

import dev.lookstar.client.gui.mainmenu.MainMenuScreen;
import net.minecraft.client.Minecraft;
import org.jspecify.annotations.NonNull;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public final class TitleScreenHooks {

    private TitleScreenHooks() {
    }

    public static void initStart(@NonNull CallbackInfo ci) {
        Minecraft.getInstance().setScreen(new MainMenuScreen());
        ci.cancel();
    }
}
