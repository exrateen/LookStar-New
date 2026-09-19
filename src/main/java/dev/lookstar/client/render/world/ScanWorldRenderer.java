package dev.lookstar.client.render.world;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import dev.lookstar.client.render.pipeline.ScanWorldPipeline;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.awt.Color;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Состояние и запуск сканирующей волны. Копирует depth-аттачмент во
 * вспомогательную текстуру (сэмплить привязанный к пассу depth нельзя)
 * и отдаёт всё в {@link ScanWorldPipeline}.
 * Порт ScanWorldRenderer из другого клиента.
 */
public final class ScanWorldRenderer {

    /** Одновременных волн может быть несколько (интервал + тотемы + киллы). */
    private static final int MAX_SCANS = 12;

    private record Scan(Vec3 center, long startTime) {
    }

    private final Minecraft mc = Minecraft.getInstance();
    private final List<Scan> scans = new CopyOnWriteArrayList<>();

    private GpuTexture depthTexture;
    private GpuTextureView depthTextureView;
    private int lastWidth;
    private int lastHeight;

    public void startScan(Vec3 center) {
        if (scans.size() >= MAX_SCANS) {
            scans.remove(0); // самая старая волна уступает место новой
        }
        scans.add(new Scan(center, System.currentTimeMillis()));
    }

    public void stopScan() {
        scans.clear();
    }

    public void render(Matrix4f viewMatrix, Matrix4f projectionMatrix,
                       float duration, float width, float maxRadius, float fadeOutPortion,
                       Color outerColor, Color midColor, Color innerColor, Color scanlineColor) {
        if (scans.isEmpty()) return;

        long now = System.currentTimeMillis();
        float safeDuration = Math.max(duration, 0.001f);

        scans.removeIf(s -> (now - s.startTime()) / 1000.0f > safeDuration);
        if (scans.isEmpty()) return;

        RenderTarget fb = mc.getMainRenderTarget();
        if (fb == null || fb.getDepthTexture() == null || fb.getColorTextureView() == null) return;

        int widthPx = fb.width;
        int heightPx = fb.height;

        ensureDepthTexture(widthPx, heightPx);

        // depth копируется один раз на кадр — все волны сэмплят одну копию
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        encoder.copyTextureToTexture(
                fb.getDepthTexture(),
                depthTexture,
                0, 0, 0, 0, 0,
                widthPx, heightPx
        );

        Matrix4f invView = new Matrix4f(viewMatrix).invert();
        Matrix4f invProj = new Matrix4f(projectionMatrix).invert();
        Vec3 cameraPos = mc.gameRenderer.getMainCamera().position();

        float fadeStart = 1.0f - Math.max(0.01f, Math.min(fadeOutPortion, 0.95f));

        for (Scan scan : scans) {
            float elapsed = (now - scan.startTime()) / 1000.0f;
            float progress = elapsed / safeDuration;
            float radius = progress * maxRadius;

            float fade = 1.0f;
            if (progress >= fadeStart) {
                float t = (progress - fadeStart) / (1.0f - fadeStart);
                t = Math.max(0.0f, Math.min(t, 1.0f));
                fade = 1.0f - t;
                fade = fade * fade; // мягче затухание
            }

            ScanWorldPipeline.render(
                    fb.getColorTextureView(),
                    depthTextureView,
                    widthPx,
                    heightPx,
                    cameraPos,
                    scan.center(),
                    invView,
                    invProj,
                    radius,
                    width,
                    fade,
                    outerColor,
                    midColor,
                    innerColor,
                    scanlineColor
            );
        }
    }

    private void ensureDepthTexture(int width, int height) {
        if (depthTexture != null && width == lastWidth && height == lastHeight) {
            return;
        }

        cleanupDepthTexture();

        depthTexture = RenderSystem.getDevice().createTexture(
                () -> "lookstar:scanworld_depth_copy",
                GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST,
                TextureFormat.DEPTH32,
                width, height, 1, 1
        );
        depthTextureView = RenderSystem.getDevice().createTextureView(depthTexture);

        lastWidth = width;
        lastHeight = height;
    }

    private void cleanupDepthTexture() {
        if (depthTextureView != null) {
            depthTextureView.close();
            depthTextureView = null;
        }
        if (depthTexture != null) {
            depthTexture.close();
            depthTexture = null;
        }
    }

    public void close() {
        cleanupDepthTexture();
        scans.clear();
    }
}
