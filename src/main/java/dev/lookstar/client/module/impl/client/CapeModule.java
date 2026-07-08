package dev.lookstar.client.module.impl.client;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.PlayerSkinEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import net.minecraft.client.Minecraft;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;

@ModuleMetadata(name = "Cape", description = "Включает кастомный плащ и элитру LookStar для вашего персонажа", category = ModuleCategory.CLIENT)
public class CapeModule extends ClientModule {

    private static final Identifier LOOKSTAR_CAPE_ID = Identifier.fromNamespaceAndPath("lookstar", "capes/lookstar_cape");
    private static final ClientAsset.Texture LOOKSTAR_CAPE_TEXTURE = new ClientAsset.ResourceTexture(LOOKSTAR_CAPE_ID);

    @SubscribeEvent
    public void onPlayerSkin(PlayerSkinEvent event) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || !event.getPlayer().getUUID().equals(client.player.getUUID())) {
            return;
        }

        PlayerSkin old = event.getSkin();
        ClientAsset.Texture elytraTexture = old.elytra() == null ? LOOKSTAR_CAPE_TEXTURE : old.elytra();

        event.setSkin(new PlayerSkin(old.body(), LOOKSTAR_CAPE_TEXTURE, elytraTexture, old.model(), old.secure()));
    }
}
