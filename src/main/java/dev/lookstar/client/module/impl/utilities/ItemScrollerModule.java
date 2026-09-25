package dev.lookstar.client.module.impl.utilities;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.HandledScreenEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.restriction.ModuleVisibilityRule;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.util.inventory.InventoryActions;
import dev.lookstar.client.util.inventory.PlayerInteractionHelper;
import dev.lookstar.client.util.math.ElapsedTimer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;


@SuppressWarnings("unused")
@ModuleMetadata(name = "ItemScroller", description = "Fast item scrolling", category = ModuleCategory.UTILITIES)
public class ItemScrollerModule extends ClientModule {

    private final NumberSetting delay = new NumberSetting("Scroll Delay", 0, 0, 200);
    private final ElapsedTimer scrollCounter = new ElapsedTimer();

    public ItemScrollerModule() {
        this.restriction = ModuleVisibilityRule.Group.BLOCK_ASTRUM_ATLANTIS.rule();
        addSettings(delay);
    }

    @SubscribeEvent
    public void onContainerTickEvent(HandledScreenEvent e) {
        if (mc.player == null) {
            return;
        }

        boolean shiftPressed = PlayerInteractionHelper.isKey(mc.options.keyShift);
        boolean lmbPressed = PlayerInteractionHelper.isKey(mc.options.keyAttack);
        boolean qPressed = PlayerInteractionHelper.isKey(mc.options.keyDrop);

        Slot hoverSlot = e.getSlot();

        if (!shiftPressed || hoverSlot == null || !hoverSlot.hasItem()) {
            return;
        }

        ClickType actionType = null;
        int button = 0;

        if (lmbPressed) {
            actionType = ClickType.QUICK_MOVE;
        } else if (qPressed) {
            actionType = ClickType.THROW;
            button = 1;
        }

        if (actionType != null && scrollCounter.everyMs((long) delay.getValue())) {
            InventoryActions.click(hoverSlot.index, button, actionType);
        }
    }
}