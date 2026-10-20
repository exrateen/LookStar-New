package dev.lookstar.client.module.impl.utilities;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.game.ClientTickEvent;
import dev.lookstar.client.event.payload.player.TotemPopEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.util.chat.ChatTextFormatter;
import dev.lookstar.client.util.lang.TranslationManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@ModuleMetadata(name = "TotemTracker", description = "Считает срабатывания тотемов у игроков", category = ModuleCategory.UTILITIES)
public class TotemTrackerModule extends ClientModule {

    private final Map<UUID, Integer> popCounts = new HashMap<>();
    private Level trackedWorld;

    @Override
    public void onEnable() {
        super.onEnable();
        popCounts.clear();
        trackedWorld = null;
    }

    @Override
    public void onDisable() {
        popCounts.clear();
        super.onDisable();
    }

    @SubscribeEvent
    public void onTick(ClientTickEvent event) {
        if (mc.level == null || mc.player == null) return;

        if (trackedWorld != mc.level) {
            popCounts.clear();
            trackedWorld = mc.level;
        }

        if (mc.player.tickCount % 40 == 0) {
            popCounts.keySet().removeIf(uuid -> {
                Player p = mc.level.getPlayerByUUID(uuid);
                return p == null || !p.isAlive();
            });
        }
    }

    @SubscribeEvent
    public void onTotemPop(TotemPopEvent event) {
        Player player = event.getPlayer();
        if (player == null) return;

        UUID uuid = player.getUUID();
        int count = popCounts.getOrDefault(uuid, 0) + 1;
        popCounts.put(uuid, count);

        boolean enchanted = isEnchantedTotem(player.getItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND)) || isEnchantedTotem(player.getItemInHand(net.minecraft.world.InteractionHand.OFF_HAND));

        sendPopMessage(player, count, enchanted);
    }

    private void sendPopMessage(Player player, int count, boolean enchanted) {
        if (mc.player == null) return;

        boolean self = player.getUUID().equals(mc.player.getUUID());

        MutableComponent msg = ChatTextFormatter.getClientPrefix();

        if (self) {
            msg.append(Component.literal(TranslationManager.translateSpaced("lookstar.module.totemtracker.you", "Вам ")).withStyle(ChatFormatting.GRAY)).append(Component.literal(TranslationManager.translateSpaced("lookstar.module.totemtracker.popped", "сбили ")).withStyle(ChatFormatting.WHITE));
        } else {
            String name = player.isInvisible() ? TranslationManager.translatePresent("lookstar.module.totemtracker.someone", "Кто-то") : player.getGameProfile().name();
            msg.append(Component.literal(name).withStyle(ChatFormatting.GOLD)).append(Component.literal(TranslationManager.translateSpaced("lookstar.module.totemtracker.popped_by", " сбил ")).withStyle(ChatFormatting.GRAY));
        }

        if (enchanted) {
            msg.append(Component.literal(TranslationManager.translateSpaced("lookstar.module.totemtracker.enchanted", "зачарованный ")).withStyle(ChatFormatting.LIGHT_PURPLE));
        } else {
            msg.append(Component.literal(TranslationManager.translateSpaced("lookstar.module.totemtracker.plain", "обычный ")).withStyle(ChatFormatting.YELLOW));
        }

        msg.append(Component.literal(TranslationManager.translateSpaced("lookstar.module.totemtracker.totem", "тотем ")).withStyle(ChatFormatting.GRAY)).append(Component.literal("(" + count + ")").withStyle(ChatFormatting.RED));

        mc.gui.getChat().addMessage(msg);
    }

    private boolean isEnchantedTotem(ItemStack stack) {
        return !stack.isEmpty() && stack.is(Items.TOTEM_OF_UNDYING) && stack.isEnchanted();
    }
}