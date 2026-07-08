package dev.lookstar.client.module.impl.visual;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.game.WindowTitleEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.service.ClientUserProfile;

@ModuleMetadata(name = "CustomTitle", description = "Меняет заголовок окна Minecraft", category = ModuleCategory.VISUAL)
public class CustomTitleModule extends ClientModule {

    @Override
    public void onEnable() {
        super.onEnable();
        mc.getWindow().setTitle("");
    }

    @Override
    public void onDisable() {
        super.onDisable();
        mc.getWindow().setTitle("Minecraft " + mc.getLaunchedVersion());
    }

    @SubscribeEvent
    public void onWindowTitle(WindowTitleEvent event) {
        String name = ClientUserProfile.getUsername();
        String role = ClientUserProfile.getUserRole();
        String build = ClientUserProfile.getBuildDate();
        String client = ClientUserProfile.getClientName();

        event.setTitle(String.format("%s | Build %s | %s: %s", client, build, role, name));
    }
}
