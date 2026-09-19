package dev.lookstar.client.render.texture.gif;

import com.mojang.blaze3d.platform.NativeImage;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.render.gui.GuiRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageInputStream;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

public class GifTexture {

    private final List<Identifier> frameIds = new ArrayList<>();
    private final List<Integer> delays = new ArrayList<>();
    private int totalDuration = 0;
    private long startTime = -1;
    private volatile boolean loaded = false;
    private int width = 0;
    private int height = 0;

    public GifTexture(InputStream stream) {
        load(stream);
    }

    private void load(InputStream stream) {
        try {
            ImageInputStream iis = ImageIO.createImageInputStream(stream);
            Iterator<ImageReader> readers = ImageIO.getImageReadersByFormatName("gif");
            if (!readers.hasNext()) return;

            ImageReader reader = readers.next();
            reader.setInput(iis, false);

            int frameCount = reader.getNumImages(true);
            String uid = UUID.randomUUID().toString().replace("-", "").substring(0, 8);

            // GIF metadata for full canvas size
            IIOMetadataNode globalMeta = null;
            try {
                globalMeta = (IIOMetadataNode) reader.getStreamMetadata()
                        .getAsTree(reader.getStreamMetadata().getNativeMetadataFormatName());
            } catch (Exception ignored) {
            }

            // Determine canvas size from first frame
            BufferedImage firstFrame = reader.read(0);
            int canvasW = firstFrame.getWidth();
            int canvasH = firstFrame.getHeight();
            if (globalMeta != null) {
                IIOMetadataNode ld = findNode(globalMeta, "LogicalScreenDescriptor");
                if (ld != null) {
                    try {
                        canvasW = Integer.parseInt(ld.getAttribute("logicalScreenWidth"));
                    } catch (Exception ignored) {
                    }
                    try {
                        canvasH = Integer.parseInt(ld.getAttribute("logicalScreenHeight"));
                    } catch (Exception ignored) {
                    }
                }
            }
            width = canvasW;
            height = canvasH;

            List<int[]> pixelData = new ArrayList<>();
            BufferedImage canvas = new BufferedImage(canvasW, canvasH, BufferedImage.TYPE_INT_ARGB);
            BufferedImage prevCanvas = null;

            for (int i = 0; i < frameCount; i++) {
                BufferedImage rawFrame = (i == 0) ? firstFrame : reader.read(i);
                IIOMetadataNode frameMeta = null;
                try {
                    frameMeta = (IIOMetadataNode) reader.getImageMetadata(i)
                            .getAsTree(reader.getImageMetadata(i).getNativeMetadataFormatName());
                } catch (Exception ignored) {
                }

                // Frame offset inside canvas
                int fx = 0;
                int fy = 0;
                String disposal = "none";
                if (frameMeta != null) {
                    IIOMetadataNode id = findNode(frameMeta, "ImageDescriptor");
                    if (id != null) {
                        try {
                            fx = Integer.parseInt(id.getAttribute("imageLeftPosition"));
                        } catch (Exception ignored) {
                        }
                        try {
                            fy = Integer.parseInt(id.getAttribute("imageTopPosition"));
                        } catch (Exception ignored) {
                        }
                    }
                    IIOMetadataNode gce = findNode(frameMeta, "GraphicControlExtension");
                    if (gce != null) disposal = gce.getAttribute("disposalMethod");
                }

                // Save canvas state before drawing if we might need to restore it
                if ("restoreToPrevious".equalsIgnoreCase(disposal)) {
                    prevCanvas = copyImage(canvas);
                }

                // Draw raw frame onto canvas at offset
                Graphics2D g = canvas.createGraphics();
                g.drawImage(rawFrame, fx, fy, null);
                g.dispose();

                // Store composited canvas pixels
                pixelData.add(canvas.getRGB(0, 0, canvasW, canvasH, null, 0, canvasW));
                delays.add(readDelay(reader, i));
                frameIds.add(Identifier.fromNamespaceAndPath(LookStarClient.MOD_ID, "gif/" + uid + "/" + i));

                // Apply disposal method for next frame
                Graphics2D gc = canvas.createGraphics();
                gc.setComposite(java.awt.AlphaComposite.Clear);
                if ("restoreToBackgroundColor".equalsIgnoreCase(disposal)) {
                    gc.fillRect(fx, fy, rawFrame.getWidth(), rawFrame.getHeight());
                } else if ("restoreToPrevious".equalsIgnoreCase(disposal) && prevCanvas != null) {
                    gc.setComposite(java.awt.AlphaComposite.Src);
                    gc.drawImage(prevCanvas, 0, 0, null);
                }
                gc.dispose();
            }

            reader.dispose();
            for (int d : delays) totalDuration += d;

            // Upload to GPU on render thread
            final int uploadW = canvasW;
            final int uploadH = canvasH;
            Minecraft.getInstance().execute(() -> {
                for (int i = 0; i < pixelData.size(); i++) {
                    int[] px = pixelData.get(i);

                    NativeImage img = new NativeImage(NativeImage.Format.RGBA, uploadW, uploadH, false);
                    for (int y = 0; y < uploadH; y++) {
                        for (int x = 0; x < uploadW; x++) {
                            img.setPixel(x, y, px[y * uploadW + x]);
                        }
                    }

                    final int idx = i;
                    DynamicTexture tex = new DynamicTexture(() -> "lookstar:gif_" + uid + "_" + idx, img);
                    tex.upload();
                    Minecraft.getInstance().getTextureManager().register(frameIds.get(idx), tex);
                }
                loaded = true;
            });

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private int readDelay(ImageReader reader, int index) {
        try {
            IIOMetadataNode root = (IIOMetadataNode) reader.getImageMetadata(index)
                    .getAsTree(reader.getImageMetadata(index).getNativeMetadataFormatName());
            IIOMetadataNode gce = findNode(root, "GraphicControlExtension");
            if (gce != null) {
                int cs = Integer.parseInt(gce.getAttribute("delayTime"));
                return Math.max(cs * 10, 20);
            }
        } catch (Exception ignored) {
        }
        return 100;
    }

    private IIOMetadataNode findNode(IIOMetadataNode root, String name) {
        for (int i = 0; i < root.getLength(); i++) {
            if (root.item(i).getNodeName().equalsIgnoreCase(name))
                return (IIOMetadataNode) root.item(i);
            if (root.item(i) instanceof IIOMetadataNode child) {
                IIOMetadataNode found = findNode(child, name);
                if (found != null) return found;
            }
        }
        return null;
    }

    private BufferedImage copyImage(BufferedImage src) {
        BufferedImage copy = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = copy.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return copy;
    }

    public Identifier currentFrame() {
        if (!loaded || frameIds.isEmpty()) return null;
        if (frameIds.size() == 1) return frameIds.get(0);
        if (startTime == -1) startTime = System.currentTimeMillis();

        long elapsed = (System.currentTimeMillis() - startTime) % totalDuration;
        int acc = 0;
        for (int i = 0; i < frameIds.size(); i++) {
            acc += delays.get(i);
            if (elapsed < acc) return frameIds.get(i);
        }
        return frameIds.get(frameIds.size() - 1);
    }

    public void draw(float x, float y, float w, float h, int color) {
        Identifier frame = currentFrame();
        if (frame == null) return;

        // Создаем массив из 4 одинаковых цветов для всех углов (тинт-градиент)
        // Если передан белый цвет, гифка рендерится без синевы и посторонних оттенков
        int[] colors = new int[]{color, color, color, color};

        GuiRenderer.drawRawTexture(frame, x, y, w, h, 0.0f, 0.0f, 1.0f, 1.0f, colors, new float[]{0.0f, 0.0f, 0.0f, 0.0f}, 1.0f);
        GuiRenderer.flushTextures();
    }

    public void draw(float x, float y, float w, float h, float alpha) {
        int a = (int) (Math.min(Math.max(alpha, 0f), 1f) * 255) & 0xFF;
        // Передаем чистый белый цвет с нужной прозрачностью (ARGB)
        int color = (a << 24) | 0x00FFFFFF;
        draw(x, y, w, h, color);
    }

    public void reset() {
        startTime = System.currentTimeMillis();
    }

    public boolean isLoaded() {
        return loaded;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public void destroy() {
        Minecraft mc = Minecraft.getInstance();
        List<Identifier> copy = new ArrayList<>(frameIds);
        mc.execute(() -> copy.forEach(mc.getTextureManager()::release));
        frameIds.clear();
        delays.clear();
        loaded = false;
    }
}
