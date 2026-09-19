package dev.lookstar.client.mixin.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.game.ClientTickEvent;
import dev.lookstar.client.event.payload.game.QuitWorldEvent;
import dev.lookstar.client.render.texture.LookStarTextureLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.main.GameConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;

 
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {

    @Unique
    private static final Logger lookstar$LOGGER = LogUtils.getLogger();

    @Inject(method = "tick", at = @At("TAIL"))
    private void onTick(CallbackInfo ci) {
        LookStarClient.getInstance().getEventBus().post(new ClientTickEvent());
    }

    @Inject(method = "disconnectFromWorld", at = @At("HEAD"), cancellable = true)
    private void onDisconnectFromWorld(Component reason, CallbackInfo ci) {
        if (!LookStarClient.isInitialized()) {
            return;
        }
        QuitWorldEvent event = new QuitWorldEvent(reason);
        LookStarClient.getInstance().getEventBus().post(event);
        if (event.isCancelled()) {
            ci.cancel();
        }
    }

    @Inject(method = "<init>", at = @At(value = "RETURN"))
    private void onInitFinished(GameConfig gameConfig, CallbackInfo ci) {
        LookStarTextureLoader.registerAll(Minecraft.getInstance().getTextureManager());
        lookstar$setCustomIcon();
    }

    @Unique
    private void lookstar$setCustomIcon() {
        long windowHandle = Minecraft.getInstance().getWindow().handle();

        if (GLFW.glfwGetPlatform() == GLFW.GLFW_PLATFORM_WAYLAND) {
            return;
        }

        try (InputStream is = LookStarClient.class.getResourceAsStream("/assets/lookstar/icon.png")) {
            if (is == null) {
                lookstar$LOGGER.warn("[LookStar] Icon not found in resources: /assets/lookstar/icon.png");
                return;
            }

            try (NativeImage nativeImage = NativeImage.read(is)) {
                int width = nativeImage.getWidth();
                int height = nativeImage.getHeight();

                ByteBuffer pixels = MemoryUtil.memAlloc(width * height * 4);
                try {
                    for (int y = 0; y < height; y++) {
                        for (int x = 0; x < width; x++) {
                            int pixel = nativeImage.getPixel(x, y);

                            pixels.put((byte) ARGB.red(pixel));
                            pixels.put((byte) ARGB.green(pixel));
                            pixels.put((byte) ARGB.blue(pixel));
                            pixels.put((byte) ARGB.alpha(pixel));
                        }
                    }
                    pixels.flip();

                    try (MemoryStack stack = MemoryStack.stackPush()) {
                        GLFWImage image = GLFWImage.malloc(stack);
                        GLFWImage.Buffer imageBuffer = GLFWImage.create(image.address(), 1);

                        image.set(width, height, pixels);
                        GLFW.glfwSetWindowIcon(windowHandle, imageBuffer);
                    }
                } finally {
                    MemoryUtil.memFree(pixels);
                }
            }
        } catch (IOException e) {
            lookstar$LOGGER.error("[LookStar] Failed to load custom window icon", e);
        }
    }
}
