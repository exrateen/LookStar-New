package dev.lookstar.client.module.impl.utilities;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.game.ClientTickEvent;
import dev.lookstar.client.gui.screen.WastedScreen;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.util.chat.ChatTextFormatter;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

@ModuleMetadata(name = "DeathCords", description = "Отправляет координаты смерти в чат", category = ModuleCategory.UTILITIES)
public class DeathCordsModule extends ClientModule {

    private boolean death = true;

    public DeathCordsModule() {
    }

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

            MutableComponent message = ChatTextFormatter.getClientPrefix().append(Component.literal("Координаты смерти: ").withStyle(ChatFormatting.YELLOW)).append(Component.literal(x + " " + y + " " + z).withStyle(ChatFormatting.GREEN));

            mc.gui.getChat().addMessage(message);
            death = false;
        }
    }
}

//package dev.lookstar.client.module.impl.utilities;
//
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.game.ClientTickEvent;
//import dev.lookstar.client.gui.screen.WastedScreen;
//import dev.lookstar.client.module.api.ClientModule;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.module.api.ModuleMetadata;
//import dev.lookstar.client.util.chat.ChatColorParser;
//import net.minecraft.client.gui.screens.DeathScreen;
//
//@ModuleMetadata(name = "DeathCords", description = "Отправляет координаты смерти в чат", category = ModuleCategory.UTILITIES)
//public class DeathCordsModule extends ClientModule {
//
//    private boolean death = true;
//
//    public DeathCordsModule() {
//    }
//
//    @SubscribeEvent
//    public void onTick(ClientTickEvent event) {
//        if (mc.player == null) return;
//
//        boolean isDeathScreen = mc.screen instanceof DeathScreen || mc.screen instanceof WastedScreen;
//
//        if (!isDeathScreen) {
//            death = true;
//        } else if (death) {
//            int x = (int) mc.player.getX();
//            int y = (int) mc.player.getY();
//            int z = (int) mc.player.getZ();
//            mc.gui.getChat().addMessage(ChatColorParser.parse(
//                    "&#FFFFFF&lʟ&#F3F3F3&lᴏ&#E7E7E7&lᴏ&#DBDBDB&lᴋ&#CFCFCF&lꜱ&#C4C4C4&lᴛ&#B8B8B8&lᴀ&#ACACAC&lʀ &#949494&l» &eКоординаты смерти: &a" + x + " " + y + " " + z
//            ));
//            death = false;
//        }
//    }
//}