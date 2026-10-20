package dev.lookstar.client.module.impl.utilities;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.game.ClientTickEvent;
import dev.lookstar.client.gui.screen.WastedScreen;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.util.chat.ChatTextFormatter;
import dev.lookstar.client.util.lang.TranslationManager;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

@ModuleMetadata(name = "DeathCords", description = "Отправляет координаты смерти в чат", category = ModuleCategory.UTILITIES)
public class DeathCordsModule extends ClientModule {

    private boolean death = true;

    @SubscribeEvent
    public void onTick(ClientTickEvent event) {
        if (mc.player == null) return;

        boolean isDeathScreen = mc.screen instanceof DeathScreen || mc.screen instanceof WastedScreen;

        if (!isDeathScreen) {
            death = true;
        } else if (death) {
            int x = (int) mc.player.getX();
            int y = (int) mc.player.getY();
            int z = (int) mc.player.getZ();

            MutableComponent message = ChatTextFormatter.getClientPrefix().append(Component.literal(TranslationManager.translateSpaced("lookstar.module.deathcords.coords", "Координаты смерти: ")).withStyle(ChatFormatting.YELLOW)).append(Component.literal(x + " " + y + " " + z).withStyle(ChatFormatting.GREEN));

            mc.gui.getChat().addMessage(message);
            death = false;
        }
    }
}