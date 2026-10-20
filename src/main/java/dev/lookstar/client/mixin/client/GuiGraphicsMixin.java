package dev.lookstar.client.mixin.client;

import dev.lookstar.client.hooks.GuiGraphicsHooks;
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
        GuiGraphicsHooks.renderItemStart((GuiGraphics) (Object) this, itemStack, x, y);
    }

    @Inject(method = "renderItem(Lnet/minecraft/world/item/ItemStack;III)V", at = @At("TAIL"))
    private void onRenderItemPost(ItemStack itemStack, int x, int y, int seed, CallbackInfo ci) {
        GuiGraphicsHooks.renderItemEnd((GuiGraphics) (Object) this, itemStack, x, y);
    }

    @Inject(method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V", at = @At("HEAD"))
    private void onDecorationsPre(Font font, ItemStack stack, int x, int y, CallbackInfo ci) {
        GuiGraphicsHooks.decorationsStart((GuiGraphics) (Object) this, font, stack, x, y);
    }

    @Inject(method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V", at = @At("TAIL"))
    private void onDecorationsPost(Font font, ItemStack stack, int x, int y, String string, CallbackInfo ci) {
        GuiGraphicsHooks.decorationsEnd((GuiGraphics) (Object) this, font, stack, x, y);
    }
}
