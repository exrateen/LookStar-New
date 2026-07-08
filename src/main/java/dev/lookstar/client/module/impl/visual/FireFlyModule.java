//package dev.lookstar.client.module.impl.visual;
//
//import com.mojang.blaze3d.vertex.PoseStack;
//import com.mojang.blaze3d.vertex.VertexConsumer;
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.game.ClientTickEvent;
//import dev.lookstar.client.event.payload.render.WorldRenderEvent;
//import dev.lookstar.client.module.api.ClientModule;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.module.api.ModuleMetadata;
//import dev.lookstar.client.module.setting.impl.NumberSetting;
//import dev.lookstar.client.render.LookStarRenderPipelines;
//import dev.lookstar.client.util.color.ColorUtil;
//import net.minecraft.client.Minecraft;
//import net.minecraft.client.renderer.MultiBufferSource;
//import net.minecraft.client.renderer.rendertype.RenderType;
//import net.minecraft.resources.Identifier;
//import net.minecraft.util.Mth;
//import net.minecraft.world.phys.Vec3;
//import org.joml.Matrix4f;
//
//import java.util.*;
//
//@ModuleMetadata(
//        name = "FireFly",
//        description = "Particles",
//        category = ModuleCategory.VISUAL
//)
//public class FireFlyModule extends ClientModule {
//
//    public final NumberSetting count = new NumberSetting("Count", 5, 120, 25);
//
//    private static final float SPEED = 0.25f;
//    private static final float SPAWN_RADIUS = 18f;
//    private static final int TRAIL_LENGTH = 18;
//
//    private static final Identifier TEXTURE =
//            Identifier.fromNamespaceAndPath("lookstar", "textures/effects/target_marker/ghost_particle.png");
//
//    // ================= DATA =================
//
//    private static class TrailPoint {
//        double x, y, z;
//        TrailPoint(double x, double y, double z) {
//            this.x = x; this.y = y; this.z = z;
//        }
//    }
//
//    private static class FireFly {
//        double x, y, z, px, py, pz;
//        double vx, vy, vz;
//
//        long spawnTime = System.currentTimeMillis();
//        LinkedList<TrailPoint> trail = new LinkedList<>();
//
//        FireFly(double x, double y, double z, double vx, double vy, double vz) {
//            this.x = this.px = x;
//            this.y = this.py = y;
//            this.z = this.pz = z;
//            this.vx = vx;
//            this.vy = vy;
//            this.vz = vz;
//        }
//
//        void update(Vec3 player) {
//            px = x; py = y; pz = z;
//
//            double dx = player.x - x;
//            double dy = player.y + 1.2 - y;
//            double dz = player.z - z;
//
//            double dist = Math.sqrt(dx*dx + dy*dy + dz*dz);
//
//            if (dist > SPAWN_RADIUS && dist > 0.0001) {
//                vx += dx / dist * 0.01;
//                vy += dy / dist * 0.01;
//                vz += dz / dist * 0.01;
//            }
//
//            vx *= 0.96;
//            vy *= 0.96;
//            vz *= 0.96;
//
//            x += vx;
//            y += vy;
//            z += vz;
//
//            trail.addFirst(new TrailPoint(x, y, z));
//            if (trail.size() > TRAIL_LENGTH) {
//                trail.removeLast();
//            }
//        }
//
//        float alpha() {
//            return Math.min(1f, (System.currentTimeMillis() - spawnTime) / 800f);
//        }
//    }
//
//    private final List<FireFly> flies = new ArrayList<>();
//    private final Random random = new Random();
//
//    @Override
//    public void toggle() {
//        super.toggle();
//        flies.clear();
//    }
//
//    // ================= TICK =================
//
//    @SubscribeEvent
//    public void onTick(ClientTickEvent e) {
//        Minecraft mc = Minecraft.getInstance();
//        if (mc.player == null) return;
//
//        Vec3 pos = mc.player.position();
//
//        for (FireFly f : flies) {
//            f.update(pos);
//        }
//
//        // DESPAWN FIX
//        flies.removeIf(f -> {
//            Vec3 p = mc.player.position();
//            double dx = f.x - p.x;
//            double dy = f.y - p.y;
//            double dz = f.z - p.z;
//            return dx*dx + dy*dy + dz*dz > 70 * 70;
//        });
//
//        // SPAWN FIX (strict control)
//        int target = (int) count.getValue();
//
//        if (flies.size() < target) {
//            for (int i = flies.size(); i < target; i++) {
//                spawn(pos);
//            }
//        }
//    }
//
//    private void spawn(Vec3 pos) {
//        double a = random.nextDouble() * Math.PI * 2;
//        double r = random.nextDouble() * SPAWN_RADIUS;
//
//        double x = pos.x + Math.cos(a) * r;
//        double y = pos.y + random.nextDouble() * 3;
//        double z = pos.z + Math.sin(a) * r;
//
//        double vx = (random.nextDouble() - 0.5) * SPEED;
//        double vy = (random.nextDouble() - 0.5) * SPEED;
//        double vz = (random.nextDouble() - 0.5) * SPEED;
//
//        flies.add(new FireFly(x, y, z, vx, vy, vz));
//    }
//
//    // ================= RENDER =================
//
//    @SubscribeEvent
//    public void onRender(WorldRenderEvent e) {
//        Minecraft mc = Minecraft.getInstance();
//        if (mc.player == null || flies.isEmpty()) return;
//
//        PoseStack stack = e.getStack();
//        Vec3 cam = mc.gameRenderer.getMainCamera().position();
//        float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
//
//        MultiBufferSource.BufferSource buffer =
//                MultiBufferSource.immediate(new com.mojang.blaze3d.vertex.ByteBufferBuilder(1024 * 1024));
//
//        RenderType type = LookStarRenderPipelines.PARTICLES.apply(TEXTURE);
//        VertexConsumer buf = buffer.getBuffer(type);
//
//        stack.pushPose();
//        stack.translate(-cam.x, -cam.y, -cam.z);
//
//        for (FireFly f : flies) {
//
//            float a = f.alpha();
//            if (a < 0.05f) continue;
//
//            int color = ColorUtil.replAlpha(0xFFFFAA, (int)(a * 255));
//
//            double x = Mth.lerp(pt, f.px, f.x);
//            double y = Mth.lerp(pt, f.py, f.y);
//            double z = Mth.lerp(pt, f.pz, f.z);
//
//            float size = 0.06f;
//
//            stack.pushPose();
//            stack.translate(x, y, z);
//            stack.mulPose(mc.gameRenderer.getMainCamera().rotation());
//            stack.scale(size, size, size);
//
//            Matrix4f m = stack.last().pose();
//
//            buf.addVertex(m, -1, -1, 0).setUv(0,1).setColor(color);
//            buf.addVertex(m,  1, -1, 0).setUv(1,1).setColor(color);
//            buf.addVertex(m,  1,  1, 0).setUv(1,0).setColor(color);
//            buf.addVertex(m, -1,  1, 0).setUv(0,0).setColor(color);
//
//            stack.popPose();
//        }
//
//        stack.popPose();
//        buffer.endBatch(type);
//    }
//}