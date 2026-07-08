package dev.lookstar.client.module.impl.visual;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.game.ClientTickEvent;
import dev.lookstar.client.event.payload.render.WorldRenderEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.util.color.ColorUtil;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@ModuleMetadata(name = "LineGlyphs", description = "Светящиеся линии вокруг игрока", category = ModuleCategory.VISUAL)
@Environment(EnvType.CLIENT)
public class LineGlyphs extends ClientModule {

    private final NumberSetting count  = new NumberSetting("Количество",5f, 10f, 200f);
    private final BooleanSetting slow = new BooleanSetting("Медленно",false);
    private final ModeSetting colorMode = new ModeSetting("Режим", "Радуга","Радуга", "Одиночный");
    private final ColorSetting singleColor = new ColorSetting("Цвет", Color.WHITE);

    private static final int BUFFER_SIZE = 262144;
    private ClientLevel lastLevel;

    private static final RenderPipeline LINE_STRIP_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                    .withLocation(Identifier.fromNamespaceAndPath("lookstar", "pipeline/world/lineglyphs_strip"))
                    .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, Mode.DEBUG_LINE_STRIP)
                    .withCull(false)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withBlend(BlendFunction.LIGHTNING)
                    .build());

    private static final RenderPipeline LINES_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                    .withLocation(Identifier.fromNamespaceAndPath("lookstar", "pipeline/world/lineglyphs_lines"))
                    .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, Mode.DEBUG_LINES)
                    .withCull(false)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withBlend(BlendFunction.LIGHTNING)
                    .build());

    private static final RenderType LINE_STRIP_LAYER = RenderType.create(
            "lookstar:lineglyphs_strip",
            RenderSetup.builder(LINE_STRIP_PIPELINE)
                    .bufferSize(BUFFER_SIZE)
                    .createRenderSetup());

    private static final RenderType LINES_LAYER = RenderType.create(
            "lookstar:lineglyphs_lines",
            RenderSetup.builder(LINES_PIPELINE)
                    .bufferSize(BUFFER_SIZE)
                    .createRenderSetup());

    private final List<Glyph> glyphs = new ArrayList<>();
    private final Random rand = new Random(93882L);

    public LineGlyphs() {
        this.addSettings(count, slow, colorMode,singleColor);
    }

    @Override
    public void onEnable() {
        glyphs.clear();
        super.onEnable();
    }

    @Override
    public void onDisable() {
        glyphs.clear();
        super.onDisable();
    }

    @SubscribeEvent
    public void onTick(ClientTickEvent event) {
        if (mc.player == null) return;

        if (mc.level != lastLevel) {
            lastLevel = mc.level;
            glyphs.clear();
        }
    }

    @SubscribeEvent
    public void onRender3D(WorldRenderEvent event) {
        if (mc.player == null || mc.level == null) return;

        glyphs.removeIf(Glyph::isDead);
        int cap = (int) count.getValue();
        int attempts = 8;
        while (attempts-- > 0 && glyphs.size() < cap) {
            glyphs.add(new Glyph(spawnPos(), rand.nextInt(7, 13)));
        }
        glyphs.forEach(Glyph::tick);

        if (glyphs.isEmpty()) return;

        PoseStack ms = event.getMatrices();
        Vec3 cam = mc.gameRenderer.getMainCamera().position();

        ByteBufferBuilder allocator = new ByteBufferBuilder(BUFFER_SIZE);

        try (allocator) {
            BufferSource immediate = MultiBufferSource.immediate(allocator);
            drawAll(ms, cam, immediate);
            immediate.endBatch();
        }
    }


    private void drawAll(PoseStack ms, Vec3 cam, BufferSource immediate) {
        int idx = 0;
        for (Glyph g : glyphs) {
            List<Vec3> pts = g.getPoints();
            if (pts.size() < 2) { idx++; continue; }

            Matrix4f mat = ms.last().pose();

            VertexConsumer strip = immediate.getBuffer(LINE_STRIP_LAYER);
            int ci = idx;
            int step = 0;
            for (Vec3 p : pts) {
                float apc = g.alpha() * (0.25f + (float) step / pts.size() / 1.75f);
                int c = stateColorInt(ci, apc);
                strip.addVertex(mat,
                        (float)(p.x - cam.x),
                        (float)(p.y - cam.y),
                        (float)(p.z - cam.z))
                        .setColor((c >> 16) & 0xFF, (c >> 8) & 0xFF, c & 0xFF, (c >> 24) & 0xFF);
                ci += 180;
                step++;
            }

            VertexConsumer dots = immediate.getBuffer(LINES_LAYER);
            ci = idx;
            step = 0;
            for (Vec3 p : pts) {
                float apc = g.alpha() * (0.25f + (float) step / pts.size() / 1.75f);
                int c = stateColorInt(ci, apc);
                dots.addVertex(mat,
                        (float)(p.x - cam.x),
                        (float)(p.y - cam.y),
                        (float)(p.z - cam.z))
                        .setColor((c >> 16) & 0xFF, (c >> 8) & 0xFF, c & 0xFF, (c >> 24) & 0xFF);
                ci += 180;
                step++;
            }

            idx++;
        }
    }

    private int stateColorInt(int index, float alphaPC) {
        int base;
        if ("Радуга".equals(colorMode.getCurrentMode())) {
            float hue = ((System.currentTimeMillis() / 20f + index * 2f) % 360f) / 360f;
            base = Color.getHSBColor(hue, 1f, 1f).getRGB();
        } else {
            base = singleColor.getColor().getRGB();
        }

        int a = Math.max(0, Math.min(255, (int)(alphaPC * 255f)));
        return ColorUtil.reAlphaInt(base, a);
    }

    private int[] spawnPos() {
        double fov = mc.options.fov().get();
        double yaw = 0;
        if (mc.player != null) {
            yaw = Math.toRadians(rand.nextInt(
                    (int)(mc.player.getYRot() - fov * 0.75),
                    (int)(mc.player.getYRot() + fov * 0.75)));
        }
        double dst = rand.nextInt(6, 24);
        int dx = (int)(-(Math.sin(yaw) * dst));
        int dy = rand.nextInt(0, 12);
        int dz = (int)(Math.cos(yaw) * dst);
        Vec3 eye = mc.player.getEyePosition();
        return new int[]{(int)eye.x + dx, (int)eye.y + dy, (int)eye.z + dz};
    }

    private int[] randXY() {
        return new int[]{rand.nextInt(0, 4) * 90, rand.nextInt(-1, 2) * 90};
    }

    private int[] nextDir(int[] prev) {
        int a = prev[0], b = prev[1];
        int nb = b;
        for (int i = 150; i > 0 && Math.abs(nb - b) != 90; i--) nb = rand.nextInt(-2, 2) * 90;
        int na = a;
        for (int i = 5; i > 0 && Math.abs(na - a) != 90; i--) na = rand.nextInt(0, 4) * 90;
        return new int[]{na, nb};
    }

    private int[] step(int[] pos, int[] dir, int r) {
        double yaw   = Math.toRadians(dir[0]);
        double pitch = Math.toRadians(dir[1]);
        double r1 = r;
        int ry = (int)(Math.sin(pitch) * r1);
        if (pitch != 0) r1 = 0;
        int rx = (int)(-(Math.sin(yaw) * r1));
        int rz = (int)(Math.cos(yaw) * r1);
        return new int[]{pos[0] + rx, pos[1] + ry, pos[2] + rz};
    }

    private static class SimpleAnim {
        private double value;
        private double target;
        private double speed; // единиц в миллисекунду
        private long lastTime;

        SimpleAnim(double initial) {
            this.value = initial;
            this.target = initial;
            this.lastTime = System.currentTimeMillis();
        }

        void run(double target, double durationMs) {
            this.target = target;
            double dist = Math.abs(target - value);
            this.speed = dist / Math.max(1, durationMs);
            this.lastTime = System.currentTimeMillis();
        }

        void update() {
            long now = System.currentTimeMillis();
            double dt = now - lastTime;
            lastTime = now;
            double delta = speed * dt;
            if (value < target) {
                value = Math.min(value + delta, target);
            } else if (value > target) {
                value = Math.max(value - delta, target);
            }
        }

        double getValue() { return value; }
        boolean isFinished() { return Math.abs(value - target) < 0.001; }
    }

    private class Glyph {
        final List<int[]> nodes = new ArrayList<>();
        private int[] dir;
        private int stepsLeft;
        private int ticksLeft;
        private int lastSet;
        private boolean dying = false;
        private final SimpleAnim anim;

        Glyph(int[] spawn, int steps) {
            nodes.add(spawn);
            dir = randXY();
            stepsLeft = steps;
            anim = new SimpleAnim(0.0);
            anim.run(1.0, 600);
        }

        void tick() {
            anim.update();
            if (stepsLeft == 0) {
                if (!dying) {
                    dying = true;
                    anim.run(0.0, 400);
                }
                return;
            }
            if (ticksLeft > 0) {
                ticksLeft -= slow.isEnabled() ? 1 : 2;
                if (ticksLeft < 0) ticksLeft = 0;
                return;
            }
            dir = nextDir(dir);
            lastSet = ticksLeft = rand.nextInt(0, 3);
            nodes.add(step(nodes.getLast(), dir, Math.max(1, ticksLeft)));
            stepsLeft--;
        }

        float alpha() { return (float) anim.getValue(); }

        boolean isDead() {
            return stepsLeft == 0 && anim.getValue() < 0.01 && anim.isFinished();
        }

        List<Vec3> getPoints() {
            List<Vec3> out = new ArrayList<>();
            for (int i = 0; i < nodes.size(); i++) {
                int[] n = nodes.get(i);
                double x = n[0], y = n[1], z = n[2];

                if (i == nodes.size() - 1 && nodes.size() >= 2) {
                    int[] prev = nodes.get(i - 1);
                    float adv = lastSet > 0 ? Math.max(0, Math.min(1, 1f - (float) ticksLeft / lastSet)) : 1f;
                    x = lerp(prev[0], x, adv);
                    y = lerp(prev[1], y, adv);
                    z = lerp(prev[2], z, adv);
                }
                out.add(new Vec3(x, y, z));
            }
            return out;
        }

        private double lerp(double a, double b, float t) { return a + (b - a) * t; }
    }
}
