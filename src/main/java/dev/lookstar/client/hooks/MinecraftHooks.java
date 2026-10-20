package dev.lookstar.client.hooks;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.game.ClientTickEvent;
import dev.lookstar.client.event.payload.game.QuitWorldEvent;
import dev.lookstar.client.render.texture.LookStarTextureLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;

public final class MinecraftHooks {

    private static final Logger LOGGER = LogUtils.getLogger();

    private MinecraftHooks() {
    }

    public static void constructorEnd() {
        LookStarTextureLoader.registerAll(Minecraft.getInstance().getTextureManager());
        setWindowIcon();
    }

    public static void tickEnd() {
        LookStarClient.getInstance().getEventBus().post(ClientTickEvent.get());
    }

    public static boolean disconnectStart(@Nullable Component reason, @NonNull CallbackInfo ci) {
        if (!LookStarClient.isInitialized()) {
            return false;
        }

        QuitWorldEvent event = new QuitWorldEvent(reason);
        LookStarClient.getInstance().getEventBus().post(event);
        boolean cancelled = event.isCancelled();

        if (cancelled) {
            ci.cancel();
        }

        return cancelled;
    }

    private static void setWindowIcon() {
        long windowHandle = Minecraft.getInstance().getWindow().handle();

        if (GLFW.glfwGetPlatform() == GLFW.GLFW_PLATFORM_WAYLAND) {
            return;
        }

        try (InputStream is = LookStarClient.class.getResourceAsStream("/assets/lookstar/icon.png")) {
            if (is == null) {
                LOGGER.warn("[LookStar] Icon not found in resources: /assets/lookstar/icon.png");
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
            LOGGER.error("[LookStar] Failed to load custom window icon", e);
        }
    }
}
