package dev.lookstar.client.module.impl.pvp;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.input.KeyInputEvent;
import dev.lookstar.client.event.payload.render.ContainerClickEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.service.CombatStateService;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

@ModuleMetadata(
        name = "SlotLock",
        description = "Блокирует выбрасывание предметов",
        category = ModuleCategory.PVP
)
public class SlotLockModule extends ClientModule {

    private final BooleanSetting onlyInPvp = new BooleanSetting("Только в PvP", false);
    private final BooleanSetting protectSword = new BooleanSetting("Защита мечей", true);
    private final BooleanSetting lockInventory = new BooleanSetting("Блокировать инвентарь", false);
    private final BooleanSetting protectHeads = new BooleanSetting("Защита сфер", true);
    private final BooleanSetting protectEnchantedTotem = new BooleanSetting("Защита талисмана", true);


    private final BooleanSetting[] slots = new BooleanSetting[9];

    public SlotLockModule() {
        addSettings(onlyInPvp, protectSword, protectHeads, protectEnchantedTotem, lockInventory);

        for (int i = 0; i < 9; i++) {
            slots[i] = new BooleanSetting("Слот " + (i + 1), false);
            slots[i].withTranslationKey("lookstar.setting.slot_" + (i + 1));
            addSettings(slots[i]);
        }
    }

    @SubscribeEvent
    public void onInventoryClick(ContainerClickEvent event) {

        if (mc.player == null) {
            return;
        }

        if (!lockInventory.isEnabled()) {
            return;
        }

        if (event.getClickType() == ClickType.THROW) {
            event.cancel();
        }
    }

    @SubscribeEvent
    public void onKeyPress(KeyInputEvent event) {

        if (event.isReleased()) {
            return;
        }

        if (mc.player == null) {
            return;
        }

        if (onlyInPvp.isEnabled() && !CombatStateService.INSTANCE.isInPvp()) {
            return;
        }

        KeyEvent keyEvent = new KeyEvent(event.getKeyCode(), 0, event.getModifiers());

        if (!mc.options.keyDrop.matches(keyEvent)) {
            return;
        }

        ItemStack stack = mc.player.getInventory().getSelectedItem();

        if (stack.isEmpty()) {
            return;
        }

        if (protectSword.isEnabled() && stack.is(ItemTags.SWORDS)) {

            event.cancel();
            return;
        }

        if (protectHeads.isEnabled() && stack.is(Items.PLAYER_HEAD)) {
            event.cancel();
            return;
        }

        if (protectEnchantedTotem.isEnabled() && stack.is(Items.TOTEM_OF_UNDYING) && stack.isEnchanted()) {

            event.cancel();
            return;
        }

        int currentSlot = mc.player.getInventory().getSelectedSlot();

        if (currentSlot >= 0 && currentSlot < 9 && slots[currentSlot].isEnabled()) {
            event.cancel();
        }
    }
}
