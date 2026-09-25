package dev.lookstar.client.mixin.client;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.network.ChatSendEvent;
import dev.lookstar.client.event.payload.network.ItemPickupEvent;
import dev.lookstar.client.event.payload.player.TotemPopEvent;
import dev.lookstar.client.util.chat.ChatTextFormatter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

 
@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {

    @Shadow
    private ClientLevel level;

    @Unique
    private int lastItemId = -1;

    @Inject(method = "sendChat", at = @At("HEAD"), cancellable = true)
    private void lookstar$onSendChat(String message, CallbackInfo ci) {
        if (lookstar$handle(message)) {
            ci.cancel();
        }
    }

    @Inject(method = "sendCommand", at = @At("HEAD"), cancellable = true)
    private void lookstar$onSendCommand(String command, CallbackInfo ci) {
        if (LookStarClient.getInstance().getCommandRegistry() == null) return;

        ChatSendEvent event = new ChatSendEvent(true, command);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            ci.cancel();
            return;
        }

        if (command.startsWith(ChatTextFormatter.COMMAND_PREFIX)
                && !command.startsWith(ChatTextFormatter.COMMAND_PREFIX + "/")) {
            boolean handled = LookStarClient.getInstance().getCommandRegistry().handleCommand(command);
            if (handled) {
                ci.cancel();
            }
        }
    }

    @Inject(method = "handleEntityEvent", at = @At("TAIL"))
    private void lookstar$trackTotemPop(ClientboundEntityEventPacket packet, CallbackInfo ci) {
        if (packet.getEventId() != 35) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }

        Entity entity = packet.getEntity(mc.level);

        if (entity instanceof Player player) {
            LookStarClient.getInstance().getEventBus().post(new TotemPopEvent(player));
        }
    }

    @Inject(method = "handleTakeItemEntity", at = @At("HEAD"))
    private void lookstar$onTakeItemEntity(ClientboundTakeItemEntityPacket packet, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();

        if (mc.player == null) return;

        if (packet.getPlayerId() != mc.player.getId()) {
            return;
        }

        if (packet.getItemId() == lastItemId) {
            return;
        }
        lastItemId = packet.getItemId();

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

    @Unique
    private boolean lookstar$handle(String message) {
        if (LookStarClient.getInstance().getCommandRegistry() == null) {
            return false;
        }

        ChatSendEvent event = new ChatSendEvent(message.startsWith(ChatTextFormatter.COMMAND_PREFIX), message);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            return true;
        }

        if (event.isCmd()) {
            String msg = event.getMessage();
            if (msg.startsWith(ChatTextFormatter.COMMAND_PREFIX + "/")) {
                return false;
            }
            return LookStarClient.getInstance().getCommandRegistry().handleCommand(msg);
        }

        return false;
    }
}
