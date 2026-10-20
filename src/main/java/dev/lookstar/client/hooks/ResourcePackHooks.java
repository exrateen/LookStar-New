package dev.lookstar.client.hooks;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.protocol.common.ServerboundResourcePackPacket;
import org.jspecify.annotations.NonNull;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

public final class ResourcePackHooks {

    private ResourcePackHooks() {
    }

    public static void handleStart(@NonNull UUID packId, @NonNull CallbackInfo ci) {
        ServerData serverData = Minecraft.getInstance().getCurrentServer();

        if (serverData == null || serverData.getResourcePackStatus() != ServerData.ServerPackStatus.DISABLED) {
            return;
        }

        if (Minecraft.getInstance().getConnection() != null) {
            Minecraft.getInstance().getConnection().send(new ServerboundResourcePackPacket(packId, ServerboundResourcePackPacket.Action.SUCCESSFULLY_LOADED));
        }

        ci.cancel();
    }
}
