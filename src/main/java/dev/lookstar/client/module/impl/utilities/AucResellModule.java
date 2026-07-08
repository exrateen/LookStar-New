package dev.lookstar.client.module.impl.utilities;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;

import java.util.Locale;

@ModuleMetadata(name = "AucResell", description = "Автоматически перевыставляет лоты на аукционе", category = ModuleCategory.UTILITIES)
public class AucResellModule extends ClientModule {

    public final ModeSetting mode = new ModeSetting("Mode", "Игрок", "Игрок", "Князь");
    private final String[] MODE_121_AUCTION_KEYWORDS = {"хранилищ", "мои товары", "склад", "лоты"};
    private long mainTimer = 0L;
    private long actionTimer = 0L;
    private int stage = 0;

    public AucResellModule() {
        addSettings(mode);
    }

    @Override
    public void onEnable() {
        super.onEnable();
        this.stage = 0;

        this.mainTimer = System.currentTimeMillis() - 66000L;
    }

    @SubscribeEvent
    public void onUpdate(LocalPlayerTickEvent event) {
        if (event.getStage() != LocalPlayerTickEvent.Stage.PRE) return;

        if (mc.player == null) return;
        if (mc.screen != null && !(mc.screen instanceof ContainerScreen)) {
            return;
        }
        LocalPlayer player = mc.player;

        if (mode.is("Князь")) {
            if (System.currentTimeMillis() - mainTimer >= 65000L) {
                player.connection.sendCommand("ah resell");
                mainTimer = System.currentTimeMillis();
            }
        } else {
            handlePlayerMode(player);
        }
    }

    private void handlePlayerMode(LocalPlayer player) {
        long now = System.currentTimeMillis();
        long elapsed = now - actionTimer;

        if (stage == 0) {
            if (now - mainTimer >= 65000L) {
                player.connection.sendCommand("ah");
                mainTimer = now;
                actionTimer = now;
                stage = 1;
            }
        } else if (elapsed > 5000L) {
            stage = 0;
        } else if (stage == 1) {
            if (ClientModule.mc.screen != null && elapsed > 500L) {
                if (clickSlotByKeywords(player, MODE_121_AUCTION_KEYWORDS)) {
                    stage = 2;
                    actionTimer = now;
                }
            }
        } else if (stage == 2) {
            if (ClientModule.mc.screen != null && elapsed > 500L) {
                if (clickSlotByKeywords(player, new String[]{"выставить", "resell"})) {
                    stage = 3;
                    actionTimer = now;
                }
            }
        } else if (stage == 3) {
            if (elapsed > 300L) {
                player.closeContainer();
                stage = 0;
            }
        }
    }

    private boolean clickSlotByKeywords(LocalPlayer player, String[] keywords) {
        if (ClientModule.mc.gameMode == null) return false;
        var handler = player.containerMenu;

        for (Slot slot : handler.slots) {
            if (slot.index >= handler.slots.size() - 36) continue;
            if (slot.hasItem()) {
                String name = slot.getItem().getHoverName().getString().toLowerCase(Locale.ROOT);
                for (String k : keywords) {
                    if (name.contains(k)) {
                        ClientModule.mc.gameMode.handleInventoryMouseClick(handler.containerId, slot.index, 0, ClickType.PICKUP, player);
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
