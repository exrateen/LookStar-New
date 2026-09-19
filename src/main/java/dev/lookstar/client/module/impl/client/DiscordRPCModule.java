package dev.lookstar.client.module.impl.client;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;

@ModuleMetadata(name = "DiscordRPC", description = "Показывает статус LookStar в дискорде", category = ModuleCategory.CLIENT)
public class DiscordRPCModule extends ClientModule {

    @Override
    public void onDisable() {
        LookStarClient.getInstance().getRpcManager().clearPresence();
        super.onDisable();
    }

}
