package dev.lookstar.client.mixin.client;

import dev.lookstar.client.hooks.MinecraftHooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.main.GameConfig;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {

    @Inject(method = "tick", at = @At("TAIL"))
    private void onTick(CallbackInfo ci) {
        MinecraftHooks.tickEnd();
    }

    @Inject(method = "disconnectFromWorld", at = @At("HEAD"), cancellable = true)
    private void onDisconnectFromWorld(Component reason, CallbackInfo ci) {
        MinecraftHooks.disconnectStart(reason, ci);
    }

    @Inject(method = "<init>", at = @At(value = "RETURN"))
    private void onInitFinished(GameConfig gameConfig, CallbackInfo ci) {
        MinecraftHooks.constructorEnd();
    }
}
