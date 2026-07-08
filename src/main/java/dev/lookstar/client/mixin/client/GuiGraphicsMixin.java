package dev.lookstar.client.mixin.client;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.ItemCooldownDecorationEvent;
import dev.lookstar.client.event.payload.render.RenderItemUnderEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsMixin {

    @Inject(method = "renderItem(Lnet/minecraft/world/item/ItemStack;III)V", at = @At("HEAD"))
    private void onRenderItemPre(ItemStack itemStack, int x, int y, int seed, CallbackInfo ci) {
        if (!LookStarClient.isInitialized() || itemStack == null || itemStack.isEmpty()) return;

        LookStarClient.getInstance().getEventBus().post(new RenderItemUnderEvent((GuiGraphics) (Object) this, itemStack, x, y, RenderItemUnderEvent.Phase.PRE));
    }

    @Inject(method = "renderItem(Lnet/minecraft/world/item/ItemStack;III)V", at = @At("TAIL"))
    private void onRenderItemPost(ItemStack itemStack, int x, int y, int seed, CallbackInfo ci) {
        if (!LookStarClient.isInitialized() || itemStack == null || itemStack.isEmpty()) return;

        LookStarClient.getInstance().getEventBus().post(new RenderItemUnderEvent((GuiGraphics) (Object) this, itemStack, x, y, RenderItemUnderEvent.Phase.POST));
    }

    @Inject(method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V", at = @At("HEAD"))
    private void onDecorationsPre(Font font, ItemStack stack, int x, int y, CallbackInfo ci) {
        if (!LookStarClient.isInitialized()) return;
        LookStarClient.getInstance().getEventBus().post(new ItemCooldownDecorationEvent(
                (GuiGraphics) (Object) this, font, stack, x, y, ItemCooldownDecorationEvent.Phase.PRE
        ));
    }

    // POST: Срабатывает после отрисовки ванильного кулдауна
    @Inject(
            method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            at = @At("TAIL")
    )
    private void onDecorationsPost(Font font, ItemStack stack, int x, int y, String string, CallbackInfo ci) {
        if (!LookStarClient.isInitialized()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getCooldowns().isOnCooldown(stack)) {
            LookStarClient.getInstance().getEventBus().post(new ItemCooldownDecorationEvent(
                    (GuiGraphics) (Object) this, font, stack, x, y, ItemCooldownDecorationEvent.Phase.POST
            ));
        }
    }
}

