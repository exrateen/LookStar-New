package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.game.WorldJoinEvent;
import dev.lookstar.client.event.payload.network.ChatSendEvent;
import dev.lookstar.client.event.payload.network.ItemPickupEvent;
import dev.lookstar.client.event.payload.player.TotemPopEvent;
import dev.lookstar.client.util.chat.ChatTextFormatter;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public final class ClientPacketListenerHooks {

    private static int lastItemId = -1;

    private ClientPacketListenerHooks() {
    }

    public static void sendChat(@NonNull String message, @NonNull CallbackInfo ci) {
        if (LookStarClient.getInstance().getCommandRegistry() == null) {
            return;
        }

        ChatSendEvent event = new ChatSendEvent(message.startsWith(ChatTextFormatter.COMMAND_PREFIX), message);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            ci.cancel();
            return;
        }

        if (event.isCmd()) {
            String msg = event.getMessage();

            if (msg.startsWith(ChatTextFormatter.COMMAND_PREFIX + "/")) {
                return;
            }

            if (LookStarClient.getInstance().getCommandRegistry().handleCommand(msg)) {
                ci.cancel();
            }
        }
    }

    public static void sendCommand(@NonNull String command, @NonNull CallbackInfo ci) {
        if (LookStarClient.getInstance().getCommandRegistry() == null) {
            return;
        }

        ChatSendEvent event = new ChatSendEvent(true, command);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            ci.cancel();
            return;
        }

        if (command.startsWith(ChatTextFormatter.COMMAND_PREFIX)
                && !command.startsWith(ChatTextFormatter.COMMAND_PREFIX + "/")
                && LookStarClient.getInstance().getCommandRegistry().handleCommand(command)) {
            ci.cancel();
        }
    }

    public static void entityEventEnd(@Nullable ClientLevel level, @NonNull ClientboundEntityEventPacket packet) {
        if (packet.getEventId() != 35) {
            return;
        }

        if (level == null) {
            return;
        }

        Entity entity = packet.getEntity(level);

        if (entity instanceof Player player) {
            LookStarClient.getInstance().getEventBus().post(new TotemPopEvent(player));
        }
    }

    public static void takeItemEntityStart(
            @Nullable ClientLevel level,
            @Nullable LocalPlayer player,
            @NonNull ClientboundTakeItemEntityPacket packet
    ) {
        if (player == null) {
            return;
        }

        if (packet.getPlayerId() != player.getId()) {
            return;
        }

        if (packet.getItemId() == lastItemId) {
            return;
        }
        lastItemId = packet.getItemId();

        if (level == null) {
            return;
        }

        Entity entity = level.getEntity(packet.getItemId());

        if (!(entity instanceof ItemEntity itemEntity)) {
            return;
        }

        ItemStack stack = itemEntity.getItem().copy();

        if (stack.isEmpty()) {
            return;
        }

        LookStarClient.getInstance().getEventBus().post(new ItemPickupEvent(stack));
    }

    public static void loginEnd() {
        LookStarClient.getInstance().getEventBus().post(new WorldJoinEvent());
    }
}
