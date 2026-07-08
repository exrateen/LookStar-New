package dev.lookstar.client.module.impl.utilities;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.network.ItemPickupEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.util.chat.ChatTextFormatter;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.HashMap;
import java.util.Map;

@ModuleMetadata(name = "ItemPickup", description = "Показывает подобранные предметы", category = ModuleCategory.UTILITIES)
public class ItemPickupModule extends ClientModule {

    private final BooleanSetting onlyDonation = new BooleanSetting("Только донат предметы", false);

    private final Map<String, Long> pickupCache = new HashMap<>();

    public ItemPickupModule() {
        addSettings(onlyDonation);
    }

    @SubscribeEvent
    public void onItemPickup(ItemPickupEvent event) {

        if (mc.player == null) return;

        ItemStack stack = event.getStack();
        if (stack.isEmpty()) return;

        boolean isCustom = stack.has(DataComponents.CUSTOM_NAME) || stack.getHoverName().getStyle().getColor() != null || stack.getHoverName().getSiblings().stream().anyMatch(sibling -> sibling.getStyle().getColor() != null);

        if (onlyDonation.isEnabled() && !isCustom) {
            return;
        }

        String key = stack.getItem() + ":" + stack.getCount();
        long now = System.currentTimeMillis();

        if (pickupCache.containsKey(key) && now - pickupCache.get(key) < 300) {
            return;
        }

        pickupCache.put(key, now);

        sendPickupMessage(stack);
    }

    private boolean isDonationItem(ItemStack stack) {

        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return false;

        CompoundTag nbt = data.copyTag();
        if (nbt.isEmpty()) return false;

        if (nbt.contains("PublicBukkitValues")) {

            CompoundTag pbv = nbt.getCompoundOrEmpty("PublicBukkitValues");

            if (pbv.contains("don-item")
                    || pbv.contains("minecraft:don-item")
                    || pbv.contains("ftid")
                    || pbv.contains("minecraft:ftid")) {
                return true;
            }
        }

        return nbt.contains("don-item")
                || nbt.contains("ftid")
                || nbt.contains("effects")
                || nbt.contains("minecraft:effects");
    }

    private void sendPickupMessage(ItemStack stack) {

        MutableComponent message = ChatTextFormatter.getClientPrefix();

        boolean donation = isDonationItem(stack);

        message.append(Component.literal("Вы подобрали ")
                .withStyle(ChatFormatting.GRAY));

        message.append(Component.literal(stack.getCount() + "x ")
                .withStyle(ChatFormatting.GREEN));

        message.append(stack.getHoverName().copy().withStyle(style ->
                style.withBold(true).withColor(donation ? ChatFormatting.GOLD : ChatFormatting.WHITE)
        ));

        if (donation) {
            message.append(Component.literal(" [ДОНАТ]")
                    .withStyle(ChatFormatting.GOLD));
        }

        mc.execute(() -> mc.gui.getChat().addMessage(message));
    }
}

//package dev.lookstar.client.module.impl.utilities;
//
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.network.ItemPickupEvent;
//import dev.lookstar.client.module.api.ClientModule;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.module.api.ModuleMetadata;
//import dev.lookstar.client.module.setting.impl.BooleanSetting;
//import dev.lookstar.client.util.chat.ChatTextFormatter;
//import net.minecraft.ChatFormatting;
//import net.minecraft.core.component.DataComponents;
//import net.minecraft.network.chat.Component;
//import net.minecraft.network.chat.MutableComponent;
//import net.minecraft.world.item.ItemStack;
//
//import java.util.HashMap;
//import java.util.Map;
//
//@ModuleMetadata(name = "ItemPickup", description = "Показывает подобранные предметы", category = ModuleCategory.UTILITIES)
//public class ItemPickupModule extends ClientModule {
//
//    private final BooleanSetting onlyDonation = new BooleanSetting("Только донат предметы", false);
//
//    private final Map<String, Long> pickupCache = new HashMap<>();
//
//    public ItemPickupModule() {
//        addSettings(onlyDonation);
//    }
//
//    @SubscribeEvent
//    public void onItemPickup(ItemPickupEvent event) {
//
//        if (mc.player == null) return;
//
//        ItemStack stack = event.getStack();
//        if (stack.isEmpty()) return;
//
//        boolean isCustom = stack.has(DataComponents.CUSTOM_NAME) || stack.getHoverName().getStyle().getColor() != null || stack.getHoverName().getSiblings().stream().anyMatch(sibling -> sibling.getStyle().getColor() != null);
//
//        if (onlyDonation.isEnabled() && !isCustom) {
//            return;
//        }
//
//        String key = stack.getItem() + ":" + stack.getCount();
//        long now = System.currentTimeMillis();
//
//        if (pickupCache.containsKey(key) && now - pickupCache.get(key) < 300) {
//            return;
//        }
//
//        pickupCache.put(key, now);
//
//        sendPickupMessage(stack);
//    }
//
//    private void sendPickupMessage(ItemStack stack) {
//
//        MutableComponent message = ChatTextFormatter.getClientPrefix();
//
//        message.append(Component.literal("Вы подобрали ").withStyle(ChatFormatting.GRAY));
//
//        message.append(Component.literal(stack.getCount() + "x ").withStyle(ChatFormatting.GREEN));
//
//        message.append(stack.getHoverName().copy().withStyle(style -> style.withBold(true).withColor(ChatFormatting.WHITE)));
//
//        mc.execute(() -> mc.gui.getChat().addMessage(message));
//    }
//}