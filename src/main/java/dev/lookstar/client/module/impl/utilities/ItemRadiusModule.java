package dev.lookstar.client.module.impl.utilities;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.WorldRenderEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.restriction.ModuleVisibilityRule;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.render.WorldRenderQueue;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.awt.*;

@ModuleMetadata(name = "ItemRadius", description = "Показывает радиусы действия предметов и игроков рядом", category = ModuleCategory.UTILITIES)
public class ItemRadiusModule extends ClientModule {

    public NumberSetting circleHeight = new NumberSetting("Высота круга", 0.15, 0.15, 2.0);
    public ColorSetting targetFoundColor = new ColorSetting("Цвет в радиусе", new Color(255, 0, 0, 200));
    public BooleanSetting boxFill = new BooleanSetting("Заливка", true);
    public NumberSetting boxFillAlpha = new NumberSetting("Сила заливки", 60, 60, 255);

    public BooleanSetting enderEyeProjection = new BooleanSetting("Дезка", true);
    public ColorSetting enderEyeColor = new ColorSetting("Цвет дезки", new Color(200, 100, 255, 200));
    public BooleanSetting sugarProjection = new BooleanSetting("Явка", true);
    public ColorSetting sugarColor = new ColorSetting("Цвет явки", new Color(255, 255, 255, 200));
    public BooleanSetting fireChargeProjection = new BooleanSetting("смерч", true);
    public ColorSetting fireChargeColor = new ColorSetting(" Цвет смерча", new Color(255, 100, 0, 200));
    public BooleanSetting potionProjection = new BooleanSetting("Зелья", true);
    public ColorSetting potionColor = new ColorSetting("Цвет зелий", new Color(120, 0, 255, 200));
    public BooleanSetting snowballProjection = new BooleanSetting("Снежок", true);
    public ColorSetting snowballColor = new ColorSetting("Цвет снежка", new Color(0, 200, 255, 200));
    public BooleanSetting netheriteScrapProjection = new BooleanSetting("Трапка", true);
    public ColorSetting netheriteScrapColor = new ColorSetting("Цвет трапки", new Color(80, 80, 80, 200));
    public BooleanSetting driedKelpProjection = new BooleanSetting("Пласт", true);
    public ColorSetting driedKelpColor = new ColorSetting("Цвет пласта", new Color(0, 255, 100, 200));

    public ItemRadiusModule() {
        this.restriction = new ModuleVisibilityRule("funtime", "singleplayer", "Unknown", "thunderhack", "space-times", "skytime", "funsky", "gulpvp");
        addSettings(circleHeight, targetFoundColor, boxFill, boxFillAlpha, potionProjection, potionColor, snowballProjection, snowballColor, enderEyeProjection, enderEyeColor, sugarProjection, sugarColor, fireChargeProjection, fireChargeColor, netheriteScrapProjection, netheriteScrapColor, driedKelpProjection, driedKelpColor);
    }

    @SubscribeEvent
    public void onRender3D(WorldRenderEvent event) {
        if (event.getStage() != WorldRenderEvent.Stage.AFTER_LEVEL) return;
        if (mc.player == null || mc.level == null) return;
        LocalPlayer player = mc.player;

        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty()) return;

        float partialTicks = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);

        Item item = stack.getItem();
        PoseStack poseStack = event.getMatrices();
        Vec3 cameraPos = mc.gameRenderer.getMainCamera().position();
        Matrix4f matrix = poseStack.last().pose();
        MultiBufferSource.BufferSource source = mc.renderBuffers().bufferSource();

        float radius = -1;
        Color color = null;
        Vec3 pos = null;
        AABB box = null;
        boolean isKelp = false;

        if (potionProjection.isEnabled() && (item == Items.SPLASH_POTION || item == Items.LINGERING_POTION)) {
            HitResult hit = traceProjectile(-20.0f, 0.5f, 0.05f, partialTicks);
            if (hit != null) {
                radius = 4.0f;
                pos = hit.getLocation().add(0, circleHeight.getValue(), 0);
                color = isPlayerInside(hit.getLocation(), radius) ? targetFoundColor.getColor() : potionColor.getColor();
            }
        } else if (snowballProjection.isEnabled() && item == Items.SNOWBALL) {
            HitResult hit = traceProjectile(0.0f, 1.5f, 0.03f, partialTicks);
            if (hit != null) {
                radius = 7.0f;
                pos = hit.getLocation().add(0, circleHeight.getValue(), 0);
                color = isPlayerInside(hit.getLocation(), radius) ? targetFoundColor.getColor() : snowballColor.getColor();
            }
        } else if (enderEyeProjection.isEnabled() && item == Items.ENDER_EYE) {
            radius = 10.0f;
            pos = getFloorPos(player, circleHeight.getValue(), partialTicks);
            color = isPlayerInside(pos, radius) ? targetFoundColor.getColor() : enderEyeColor.getColor();
        } else if (sugarProjection.isEnabled() && item == Items.SUGAR) {
            radius = 10.0f;
            pos = getFloorPos(player, circleHeight.getValue(), partialTicks);
            color = isPlayerInside(pos, radius) ? targetFoundColor.getColor() : sugarColor.getColor();
        } else if (fireChargeProjection.isEnabled() && item == Items.FIRE_CHARGE) {
            radius = 10.0f;
            pos = getFloorPos(player, circleHeight.getValue(), partialTicks);
            color = isPlayerInside(pos, radius) ? targetFoundColor.getColor() : fireChargeColor.getColor();
        } else if (netheriteScrapProjection.isEnabled() && item == Items.NETHERITE_SCRAP) {
            box = getNetheriteScrapBox(player, partialTicks);
            color = isPlayerInsideBox(box) ? targetFoundColor.getColor() : netheriteScrapColor.getColor();
        } else if (driedKelpProjection.isEnabled() && item == Items.DRIED_KELP) {
            isKelp = true;
            color = driedKelpColor.getColor();
        }

        if (color == null) return;
        float alpha = boxFillAlpha.getValue() / 255f;

        if (boxFill.isEnabled()) {
            VertexConsumer fillBuffer = source.getBuffer(RenderTypes.debugFilledBox());
            if (isKelp) {
                drawKelpProjection(matrix, fillBuffer, null, cameraPos, player, true, alpha, partialTicks);
            } else if (box != null) {
                drawFilledBox(matrix, fillBuffer, cameraPos, box, color, alpha);
            } else {
                drawFilledCircle(matrix, fillBuffer, cameraPos, pos, radius, color, alpha);
            }
            source.endBatch(RenderTypes.debugFilledBox());
        }

        VertexConsumer lineBuffer = source.getBuffer(RenderTypes.secondaryBlockOutline());
        if (isKelp) {
            drawKelpProjection(matrix, null, lineBuffer, cameraPos, player, false, 1f, partialTicks);
        } else if (box != null) {
            drawBoxOutline(lineBuffer, matrix, cameraPos, box, color);
        } else {
            drawCircle(lineBuffer, matrix, cameraPos, pos, radius, color);
        }
        source.endBatch();
    }

    private boolean isVisibleToDetector(Player p) {
        if (p == null || !p.isAlive()) return true;

        if (p == mc.player) return true;

        if (!p.isInvisible()) return false;

        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
                if (!p.getItemBySlot(slot).isEmpty()) {
                    return false;
                }
            }
        }


        return true;
    }

    private boolean isPlayerInside(Vec3 center, float radius) {
        if (ClientModule.mc.level == null) return false;
        for (AbstractClientPlayer p : ClientModule.mc.level.players()) {
            if (isVisibleToDetector(p)) continue;
            if (p.distanceToSqr(center.x, p.getY(), center.z) <= (radius * radius)) return true;
        }
        return false;
    }

    private boolean isPlayerInsideBox(AABB box) {
        if (ClientModule.mc.level == null) return false;
        for (AbstractClientPlayer p : ClientModule.mc.level.players()) {
            if (isVisibleToDetector(p)) continue;
            if (box.intersects(p.getBoundingBox())) return true;
        }
        return false;
    }


    private void drawKelpProjection(Matrix4f matrix, VertexConsumer fillBuf, VertexConsumer lineBuf,
                                    Vec3 camera, LocalPlayer player,
                                    boolean fill, float alpha, float pt) {

        float yaw = player.getYRot();
        float pitch = player.getXRot();

        yaw = ((yaw % 360) + 360) % 360;

        Vec3 eyePos = new Vec3(
                Mth.lerp(pt, player.xo, player.getX()),
                Mth.lerp(pt, player.yo, player.getY()) + player.getEyeHeight(),
                Mth.lerp(pt, player.zo, player.getZ())
        );

        Vec3 look = player.getLookAngle();
        Vec3 rawLook = eyePos.add(look.scale(3.0));

        double startX = Math.floor(rawLook.x);
        double startY = Math.floor(rawLook.y) - 2;
        double startZ = Math.floor(rawLook.z);


        // \ud83d\udd25 КЛЮЧ: если смотришь вверх/вниз — НИКАКИХ диагоналей
        boolean verticalView = Math.abs(pitch) > 50.0f;

        // направление по yaw (8 направлений)
        double rad = Math.toRadians(yaw);

        int stepX = (int) Math.round(-Math.sin(rad));
        int stepZ = (int) Math.round(Math.cos(rad));

        boolean isDiagonal = !verticalView && stepX != 0 && stepZ != 0;
        if (isDiagonal) {
            stepX = (yaw > 180) ? 1 : -1;
            stepZ = (yaw > 90 && yaw < 270) ? 1 : -1;

            for (int i = -2; i <= 2; i++) {
                double x = startX + (i * stepX);
                double z = startZ + (i * stepZ);

                AABB part = new AABB(
                        x,
                        startY,
                        z,
                        x + 1,
                        startY + 5,
                        z + 1
                );

                Color c = isPlayerInsideBox(part)
                        ? targetFoundColor.getColor()
                        : driedKelpColor.getColor();

                if (fill && fillBuf != null) {
                    drawFilledBox(matrix, fillBuf, camera, part, c, alpha);
                } else if (!fill && lineBuf != null) {
                    drawBoxOutline(lineBuf, matrix, camera, part, c);
                }
            }
        } else {
            Vec3 snappedCenter = new Vec3(
                    startX + 0.5,
                    startY + 2.5,
                    startZ + 0.5
            );

            AABB wall = getKelpWallBox(player, snappedCenter);

            Color c = isPlayerInsideBox(wall)
                    ? targetFoundColor.getColor()
                    : driedKelpColor.getColor();

            if (fill && fillBuf != null) {
                drawFilledBox(matrix, fillBuf, camera, wall, c, alpha);
            } else if (!fill && lineBuf != null) {
                drawBoxOutline(lineBuf, matrix, camera, wall, c);
            }
        }
    }


    private AABB getKelpWallBox(Player player, Vec3 center) {
        Direction dir = Direction.orderedByNearest(player)[0];
        double hs = 2.5;
        double t = 1.0;
        double minX, minY, minZ, maxX, maxY, maxZ;
        if (dir.getAxis() == Direction.Axis.Y) {
            minX = center.x - hs;
            maxX = center.x + hs;
            minY = center.y - t;
            maxY = center.y + t;
            minZ = center.z - hs;
            maxZ = center.z + hs;
        } else if (dir.getAxis() == Direction.Axis.X) {
            minX = center.x - t;
            maxX = center.x + t;
            minY = center.y - hs;
            maxY = center.y + hs;
            minZ = center.z - hs;
            maxZ = center.z + hs;
        } else {
            minX = center.x - hs;
            maxX = center.x + hs;
            minY = center.y - hs;
            maxY = center.y + hs;
            minZ = center.z - t;
            maxZ = center.z + t;
        }
        return new AABB(minX, minY, minZ, maxX, maxY, maxZ);
    }

    private void drawFilledBox(Matrix4f mat, VertexConsumer vc, Vec3 camera, AABB box, Color c, float alpha) {
        float x1 = (float) (box.minX - camera.x);
        float y1 = (float) (box.minY - camera.y);
        float z1 = (float) (box.minZ - camera.z);
        float x2 = (float) (box.maxX - camera.x);
        float y2 = (float) (box.maxY - camera.y);
        float z2 = (float) (box.maxZ - camera.z);
        float r = c.getRed() / 255f;
        float g = c.getGreen() / 255f;
        float b = c.getBlue() / 255f;
        WorldRenderQueue.quad(vc, mat, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, r, g, b, alpha);
        WorldRenderQueue.quad(vc, mat, x1, y1, z2, x2, y1, z2, x2, y1, z1, x1, y1, z1, r, g, b, alpha);
        WorldRenderQueue.quad(vc, mat, x1, y2, z1, x1, y2, z2, x2, y2, z2, x2, y2, z1, r, g, b, alpha);
        WorldRenderQueue.quad(vc, mat, x2, y2, z1, x2, y2, z2, x1, y2, z2, x1, y2, z1, r, g, b, alpha);
        WorldRenderQueue.quad(vc, mat, x1, y1, z1, x1, y2, z1, x2, y2, z1, x2, y1, z1, r, g, b, alpha);
        WorldRenderQueue.quad(vc, mat, x2, y1, z1, x2, y2, z1, x1, y2, z1, x1, y1, z1, r, g, b, alpha);
        WorldRenderQueue.quad(vc, mat, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2, r, g, b, alpha);
        WorldRenderQueue.quad(vc, mat, x1, y2, z2, x2, y2, z2, x2, y1, z2, x1, y1, z2, r, g, b, alpha);
        WorldRenderQueue.quad(vc, mat, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1, r, g, b, alpha);
        WorldRenderQueue.quad(vc, mat, x1, y2, z1, x1, y2, z2, x1, y1, z2, x1, y1, z1, r, g, b, alpha);
        WorldRenderQueue.quad(vc, mat, x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z2, r, g, b, alpha);
        WorldRenderQueue.quad(vc, mat, x2, y1, z2, x2, y2, z2, x2, y2, z1, x2, y1, z1, r, g, b, alpha);
    }


    private void drawBoxOutline(VertexConsumer buffer, Matrix4f matrix, Vec3 camera, AABB box, Color color) {
        float x1 = (float) (box.minX - camera.x);
        float y1 = (float) (box.minY - camera.y);
        float z1 = (float) (box.minZ - camera.z);
        float x2 = (float) (box.maxX - camera.x);
        float y2 = (float) (box.maxY - camera.y);
        float z2 = (float) (box.maxZ - camera.z);
        int c = color.getRGB();
        drawLine(buffer, matrix, x1, y1, z1, x2, y1, z1, c);
        drawLine(buffer, matrix, x2, y1, z1, x2, y1, z2, c);
        drawLine(buffer, matrix, x2, y1, z2, x1, y1, z2, c);
        drawLine(buffer, matrix, x1, y1, z2, x1, y1, z1, c);
        drawLine(buffer, matrix, x1, y2, z1, x2, y2, z1, c);
        drawLine(buffer, matrix, x2, y2, z1, x2, y2, z2, c);
        drawLine(buffer, matrix, x2, y2, z2, x1, y2, z2, c);
        drawLine(buffer, matrix, x1, y2, z2, x1, y2, z1, c);
        drawLine(buffer, matrix, x1, y1, z1, x1, y2, z1, c);
        drawLine(buffer, matrix, x2, y1, z1, x2, y2, z1, c);
        drawLine(buffer, matrix, x2, y1, z2, x2, y2, z2, c);
        drawLine(buffer, matrix, x1, y1, z2, x1, y2, z2, c);
    }

    private void drawLine(VertexConsumer buffer, Matrix4f matrix, float x1, float y1, float z1, float x2, float y2, float z2, int color) {
        buffer.addVertex(matrix, x1, y1, z1).setColor(color).setNormal(0, 1, 0).setLineWidth(2.0f);
        buffer.addVertex(matrix, x2, y2, z2).setColor(color).setNormal(0, 1, 0).setLineWidth(2.0f);
    }

    private void drawCircle(VertexConsumer buffer, Matrix4f matrix, Vec3 camera, Vec3 center, float radius, Color color) {
        int segments = 90;
        double step = Math.PI * 2 / segments;
        float x = (float) (center.x - camera.x);
        float y = (float) (center.y - camera.y);
        float z = (float) (center.z - camera.z);
        int argb = color.getRGB();
        for (int i = 0; i < segments; i++) {
            float x1 = x + (float) (Math.cos(i * step) * radius);
            float z1 = z + (float) (Math.sin(i * step) * radius);
            float x2 = x + (float) (Math.cos((i + 1) * step) * radius);
            float z2 = z + (float) (Math.sin((i + 1) * step) * radius);
            buffer.addVertex(matrix, x1, y, z1).setColor(argb).setNormal(0, 1, 0).setLineWidth(2.0f);
            buffer.addVertex(matrix, x2, y, z2).setColor(argb).setNormal(0, 1, 0).setLineWidth(2.0f);
        }
    }

    private void drawFilledCircle(Matrix4f matrix, VertexConsumer vc, Vec3 camera, Vec3 center, float radius, Color c, float alpha) {
        float x = (float) (center.x - camera.x);
        float y = (float) (center.y - camera.y);
        float z = (float) (center.z - camera.z);
        float r = c.getRed() / 255f;
        float g = c.getGreen() / 255f;
        float b = c.getBlue() / 255f;
        int segments = 90;
        double step = Math.PI * 2 / segments;
        for (int i = 0; i < segments; i++) {
            float x1 = x + (float) (Math.cos(i * step) * radius);
            float z1 = z + (float) (Math.sin(i * step) * radius);
            float x2 = x + (float) (Math.cos((i + 1) * step) * radius);
            float z2 = z + (float) (Math.sin((i + 1) * step) * radius);
            vc.addVertex(matrix, x, y, z).setColor(r, g, b, alpha).setNormal(0, -1, 0);
            vc.addVertex(matrix, x1, y, z1).setColor(r, g, b, alpha).setNormal(0, -1, 0);
            vc.addVertex(matrix, x2, y, z2).setColor(r, g, b, alpha).setNormal(0, -1, 0);
            vc.addVertex(matrix, x2, y, z2).setColor(r, g, b, alpha).setNormal(0, -1, 0);
            vc.addVertex(matrix, x, y, z).setColor(r, g, b, alpha).setNormal(0, 1, 0);
            vc.addVertex(matrix, x2, y, z2).setColor(r, g, b, alpha).setNormal(0, 1, 0);
            vc.addVertex(matrix, x1, y, z1).setColor(r, g, b, alpha).setNormal(0, 1, 0);
            vc.addVertex(matrix, x1, y, z1).setColor(r, g, b, alpha).setNormal(0, 1, 0);
        }
    }

    private Vec3 getFloorPos(Player player, double offset, float pt) {
        double x = Mth.lerp(pt, player.xo, player.getX());
        double y = Mth.lerp(pt, player.yo, player.getY());
        double z = Mth.lerp(pt, player.zo, player.getZ());
        return new Vec3(x, Math.floor(y) + offset, z);
    }

    private HitResult traceProjectile(float pitchOffset, float speed, float gravity, float pt) {
        Player player = ClientModule.mc.player;
        if (player == null || ClientModule.mc.level == null) return null;
        double eyeX = Mth.lerp(pt, player.xo, player.getX());
        double eyeY = Mth.lerp(pt, player.yo, player.getY()) + player.getEyeHeight();
        double eyeZ = Mth.lerp(pt, player.zo, player.getZ());

        Vec3 pos = new Vec3(eyeX, eyeY - 0.1, eyeZ);
        float pitch = player.getXRot();
        float yaw = player.getYRot();
        double vx = -Mth.sin(yaw * 0.017453292F) * Mth.cos(pitch * 0.017453292F);
        double vy = -Mth.sin((pitch + pitchOffset) * 0.017453292F);
        double vz = Mth.cos(yaw * 0.017453292F) * Mth.cos(pitch * 0.017453292F);
        Vec3 velocity = new Vec3(vx, vy, vz).normalize().scale(speed);
        velocity = velocity.add(player.getDeltaMovement().x, player.onGround() ? 0 : player.getDeltaMovement().y, player.getDeltaMovement().z);
        for (int i = 0; i < 200; i++) {
            Vec3 nextPos = pos.add(velocity);
            BlockHitResult blockHit = ClientModule.mc.level.clip(new ClipContext(pos, nextPos, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (blockHit.getType() != HitResult.Type.MISS) return blockHit;
            pos = nextPos;
            velocity = velocity.scale(0.99).subtract(0, gravity, 0);
        }
        return null;
    }

    private AABB getNetheriteScrapBox(Player player, float pt) {
        double x = Mth.lerp(pt, player.xo, player.getX());
        double y = Mth.lerp(pt, player.yo, player.getY());
        double z = Mth.lerp(pt, player.zo, player.getZ());
        double blockX = Math.floor(x);
        double blockY = Math.floor(y);
        double blockZ = Math.floor(z);
        return new AABB(blockX - 1.0, blockY, blockZ - 1.0, blockX + 2.0, blockY + 3.0, blockZ + 2.0);
    }
}


