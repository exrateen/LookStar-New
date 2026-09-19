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
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.render.LookStarRenderPipelines;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@ModuleMetadata(name = "Trajectory", description = "Показывает траекторию полета бросаемых предметов", category = ModuleCategory.UTILITIES)
public class TrajectoryModule extends ClientModule {

    public ModeSetting renderMode = new ModeSetting("Режим", "Линии", "Линии", "Прицел", "Хит");
    public BooleanSetting renderOffhand = new BooleanSetting("Offhand", true);
    public BooleanSetting bow = new BooleanSetting("Лук", true);
    public BooleanSetting crossbow = new BooleanSetting("Арбалет", true);
    public BooleanSetting trident = new BooleanSetting("Трезубец", true);
    public BooleanSetting snowball = new BooleanSetting("Снежок", true);
    public BooleanSetting egg = new BooleanSetting("Яйца", true);
    public BooleanSetting enderPearl = new BooleanSetting("Пёрка", true);
    public BooleanSetting potion = new BooleanSetting("Зелье", true);
    public BooleanSetting xpBottle = new BooleanSetting("Опыт", true);
    public BooleanSetting fishingRod = new BooleanSetting("Удочка", true);
    public BooleanSetting itemColors = new BooleanSetting("Цвет предмета", true);
    public NumberSetting markerSize = new NumberSetting("Размер", 0.35, 0.35, 2.0);
    public NumberSetting lineWidth = new NumberSetting("Толщина линии", 1.0, 1.0, 10.0);
    public ColorSetting trajectoryColor = new ColorSetting("Цвет", new Color(0, 255, 200, 255));

    private static final Identifier CROSSHAIR_TEXTURE = Identifier.fromNamespaceAndPath("lookstar", "textures/trajectory/crosshair.png");
    private static final Identifier HIT_TEXTURE = Identifier.fromNamespaceAndPath("lookstar", "textures/trajectory/hit.png");

    public TrajectoryModule() {
        this.restriction = new ModuleVisibilityRule("space-times", "funtime", "Unknown", "singleplayer");
        addSettings(renderMode, renderOffhand, bow, crossbow, trident, snowball, egg, enderPearl, potion, xpBottle, fishingRod, itemColors, markerSize, lineWidth, trajectoryColor);
    }

    @SubscribeEvent
    public void onRender3D(WorldRenderEvent event) {
        if (event.getStage() != WorldRenderEvent.Stage.AFTER_LEVEL) return;
        if (mc.player == null || mc.level == null) return;


        float partialTicks = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Player player = mc.player;

        renderHand(event, player, player.getMainHandItem(), InteractionHand.MAIN_HAND, partialTicks);
        if (renderOffhand.isEnabled()) {
            renderHand(event, player, player.getOffhandItem(), InteractionHand.OFF_HAND, partialTicks);
        }
    }

    private void renderHand(WorldRenderEvent event, Player player, ItemStack stack, InteractionHand hand, float partialTicks) {
        if (stack.isEmpty() || !isItemEnabled(stack.getItem()))
            return;

        List<ProjectileSpec> specs = getProjectileSpecs(player, stack, hand, partialTicks);
        if (specs.isEmpty())
            return;

        MultiBufferSource.BufferSource bufferSource = ClientModule.mc.renderBuffers().bufferSource();
        PoseStack matrices = event.getMatrices();
        Matrix4f matrix = matrices.last().pose();
        Vec3 camera = ClientModule.mc.gameRenderer.getMainCamera().position();

        if (renderMode.is("Прицел") || renderMode.is("Хит")) {
            Identifier texture = renderMode.is("Прицел") ? CROSSHAIR_TEXTURE : HIT_TEXTURE;
            RenderType layer = LookStarRenderPipelines.WORLD_PARTICLES_GLOW.apply(texture);

            for (ProjectileSpec spec : specs) {
                PreviewImpact impact = calculateTrajectory(ClientModule.mc.level, player, spec);

                if (!impact.hasHit)
                    continue;

                drawTextureMarker(bufferSource, layer, matrix, camera, impact.pos, impact.color, impact.side());
            }

            bufferSource.endBatch(layer);
            return;
        }

        VertexConsumer buffer = bufferSource.getBuffer(RenderTypes.lines());

        for (ProjectileSpec spec : specs) {
            PreviewImpact impact = calculateTrajectory(ClientModule.mc.level, player, spec);

            if (!impact.hasHit)
                continue;

            drawHighVisibilityMarker(buffer, matrix, camera, impact.pos, impact.color, impact.side());
        }

        bufferSource.endBatch(RenderTypes.lines());
    }

    private void drawTextureMarker(MultiBufferSource.BufferSource bufferSource, RenderType layer, Matrix4f matrix, Vec3 cameraPos, Vec3 hitPos, Color color, Direction side) {
        double offset = 0.02;
        double posX = hitPos.x + (side.getStepX() * offset);
        double posY = hitPos.y + (side.getStepY() * offset);
        double posZ = hitPos.z + (side.getStepZ() * offset);

        float x = (float) (posX - cameraPos.x);
        float y = (float) (posY - cameraPos.y);
        float z = (float) (posZ - cameraPos.z);

        Quaternionf rotation = new Quaternionf();
        if (side.getAxis().isVertical()) {
            float angle = (side == Direction.DOWN) ? -90f : 90f;
            rotation.rotationX((float) Math.toRadians(angle));
        } else {
            rotation.rotationY((float) Math.toRadians(-side.toYRot()));
        }

        float size = markerSize.getValue();
        Vector3f v1 = new Vector3f(-size, -size, 0).rotate(rotation).add(x, y, z);
        Vector3f v2 = new Vector3f(size, -size, 0).rotate(rotation).add(x, y, z);
        Vector3f v3 = new Vector3f(size, size, 0).rotate(rotation).add(x, y, z);
        Vector3f v4 = new Vector3f(-size, size, 0).rotate(rotation).add(x, y, z);

        VertexConsumer buffer = bufferSource.getBuffer(layer);
        int r = color.getRed(), g = color.getGreen(), b = color.getBlue(), a = color.getAlpha();
        buffer.addVertex(matrix, v1.x(), v1.y(), v1.z()).setUv(0, 0).setColor(r, g, b, a);
        buffer.addVertex(matrix, v2.x(), v2.y(), v2.z()).setUv(1, 0).setColor(r, g, b, a);
        buffer.addVertex(matrix, v3.x(), v3.y(), v3.z()).setUv(1, 1).setColor(r, g, b, a);
        buffer.addVertex(matrix, v4.x(), v4.y(), v4.z()).setUv(0, 1).setColor(r, g, b, a);
    }

    private List<ProjectileSpec> getProjectileSpecs(Player player, ItemStack stack, InteractionHand hand, float pt) {
        Item item = stack.getItem();
        Vec3 start = getProjectileStart(player, pt);
        Color color = getProjectileColor(item);

        if (item instanceof BowItem) {
            float pull = 1.0f;
            if (isUsingHand(player, hand)) {
                pull = BowItem.getPowerForTime((int) player.getTicksUsingItem(pt));
                if (pull < 0.1f) return List.of();
            }

            Vec3 velocity = shootFromRotation(player, pt, 0.0f, pull * 3.0f);
            return List.of(new ProjectileSpec(start, velocity, 0.05, 0.99, 0.6, PhysicsType.ARROW, false, false, color));
        } else if (item instanceof CrossbowItem) {
            return getCrossbowSpecs(player, stack, start, pt, color);
        } else if (item instanceof SnowballItem || item instanceof EggItem || item instanceof EnderpearlItem) {
            Vec3 velocity = shootFromRotation(player, pt, 0.0f, 1.5f);
            return List.of(new ProjectileSpec(start, velocity, 0.03, 0.99, 0.8, PhysicsType.THROWABLE, false, true, color));
        } else if (item instanceof ThrowablePotionItem) {
            Vec3 velocity = shootFromRotation(player, pt, -20.0f, 0.5f);
            return List.of(new ProjectileSpec(start, velocity, 0.05, 0.99, 0.8, PhysicsType.THROWABLE, false, true, color));
        } else if (item instanceof ExperienceBottleItem) {
            Vec3 velocity = shootFromRotation(player, pt, -20.0f, 0.7f);
            return List.of(new ProjectileSpec(start, velocity, 0.07, 0.99, 0.8, PhysicsType.THROWABLE, false, true, color));
        } else if (item instanceof FishingRodItem) {
            return List.of(getFishingHookSpec(player, pt, color));
        } else if (item instanceof TridentItem) {
            if (stack.nextDamageWillBreak()) return List.of();
            if (EnchantmentHelper.getTridentSpinAttackStrength(stack, player) > 0.0f) return List.of();
            if (isUsingHand(player, hand) && player.getTicksUsingItem(pt) < TridentItem.THROW_THRESHOLD_TIME)
                return List.of();

            Vec3 velocity = shootFromRotation(player, pt, 0.0f, 2.5f);
            return List.of(new ProjectileSpec(start, velocity, 0.05, 0.99, 0.99, PhysicsType.ARROW, false, false, color));
        }
        return List.of();
    }

    private List<ProjectileSpec> getCrossbowSpecs(Player player, ItemStack stack, Vec3 start, float pt, Color color) {
        ChargedProjectiles charged = stack.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);

        if (charged.isEmpty())
            return List.of();

        List<ItemStack> projectiles = charged.getItems();
        List<ProjectileSpec> specs = new ArrayList<>();

        if (projectiles.size() == 3) {
            float[] offsets = {-10.0F, 0.0F, 10.0F};

            for (int i = 0; i < 3; i++) {
                ItemStack projectile = projectiles.get(i);

                if (projectile.is(Items.FIREWORK_ROCKET))
                    continue;

                Vec3 velocity = shootCrossbow(player, pt, offsets[i]);

                specs.add(new ProjectileSpec(start, velocity, 0.05, 0.99, 0.6, PhysicsType.ARROW, false, false, color));
            }

            return specs;
        }

        for (ItemStack projectile : projectiles) {
            if (projectile.is(Items.FIREWORK_ROCKET))
                continue;

            Vec3 velocity = shootCrossbow(player, pt, 0.0F);

            specs.add(new ProjectileSpec(start, velocity, 0.05, 0.99, 0.6, PhysicsType.ARROW, false, false, color));
        }

        return specs;
    }

    private ProjectileSpec getFishingHookSpec(Player player, float pt, Color color) {
        float pitch = Mth.lerp(pt, player.xRotO, player.getXRot());
        float yaw = Mth.lerp(pt, player.yRotO, player.getYRot());
        float cosYaw = Mth.cos(-yaw * ((float) Math.PI / 180.0f) - (float) Math.PI);
        float sinYaw = Mth.sin(-yaw * ((float) Math.PI / 180.0f) - (float) Math.PI);
        float negPitchCos = -Mth.cos(-pitch * ((float) Math.PI / 180.0f));
        float pitchSin = Mth.sin(-pitch * ((float) Math.PI / 180.0f));

        double playerX = Mth.lerp(pt, player.xo, player.getX());
        double playerY = Mth.lerp(pt, player.yo, player.getY()) + player.getEyeHeight();
        double playerZ = Mth.lerp(pt, player.zo, player.getZ());
        Vec3 start = new Vec3(playerX - sinYaw * 0.3, playerY, playerZ - cosYaw * 0.3);

        Vec3 velocity = new Vec3(-sinYaw, Mth.clamp(-(pitchSin / negPitchCos), -5.0f, 5.0f), -cosYaw);
        double length = velocity.length();
        velocity = velocity.multiply(0.6 / length + 0.5, 0.6 / length + 0.5, 0.6 / length + 0.5);
        return new ProjectileSpec(start, velocity, 0.03, 0.92, 0.92, PhysicsType.FISHING, true, false, color);
    }

    private Vec3 getProjectileStart(Player player, float pt) {
        double x = Mth.lerp(pt, player.xo, player.getX());
        double y = Mth.lerp(pt, player.yo, player.getY()) + player.getEyeHeight() - 0.1;
        double z = Mth.lerp(pt, player.zo, player.getZ());
        return new Vec3(x, y, z);
    }

    private Vec3 shootFromRotation(Player player, float pt, float pitchOffset, float power) {
        float pitch = Mth.lerp(pt, player.xRotO, player.getXRot());
        float yaw = Mth.lerp(pt, player.yRotO, player.getYRot());
        float x = -Mth.sin(yaw * ((float) Math.PI / 180.0f)) * Mth.cos(pitch * ((float) Math.PI / 180.0f));
        float y = -Mth.sin((pitch + pitchOffset) * ((float) Math.PI / 180.0f));
        float z = Mth.cos(yaw * ((float) Math.PI / 180.0f)) * Mth.cos(pitch * ((float) Math.PI / 180.0f));
        Vec3 velocity = new Vec3(x, y, z).normalize().scale(power);

        Vec3 movement = player.getKnownMovement();
        velocity = velocity.add(movement.x, player.onGround() ? 0.0 : movement.y, movement.z);

        return velocity;
    }

    private Vec3 shootCrossbow(Player player, float pt, float yawOffset) {
        Vec3 up = player.getUpVector(pt);
        Vec3 view = player.getViewVector(pt);
        Vector3f vector = view.toVector3f();
        if (yawOffset != 0.0f) {
            vector.rotate(new Quaternionf().setAngleAxis(yawOffset * ((float) Math.PI / 180.0f), up.x, up.y, up.z));
        }
        return new Vec3(vector.x(), vector.y(), vector.z()).normalize().scale((float) 3.15);
    }

    private boolean isUsingHand(Player player, InteractionHand hand) {
        return player.isUsingItem() && player.getUsedItemHand() == hand;
    }

    private Color getProjectileColor(Item item) {
        if (!itemColors.isEnabled()) return trajectoryColor.getColor();
        if (item instanceof BowItem || item instanceof CrossbowItem) return new Color(85, 220, 255, 255);
        if (item instanceof TridentItem) return new Color(75, 170, 255, 255);
        if (item instanceof EnderpearlItem) return new Color(185, 95, 255, 255);
        if (item instanceof ThrowablePotionItem) return new Color(255, 105, 205, 255);
        if (item instanceof ExperienceBottleItem) return new Color(180, 255, 90, 255);
        if (item instanceof FishingRodItem) return new Color(70, 190, 255, 255);
        if (item instanceof EggItem) return new Color(255, 230, 150, 255);
        if (item instanceof SnowballItem) return new Color(235, 250, 255, 255);
        return trajectoryColor.getColor();
    }


    private void drawHighVisibilityMarker(VertexConsumer buffer, Matrix4f matrix, Vec3 cameraPos, Vec3 hitPos, Color color, Direction side) {
        double offset = 0.02;
        double posX = hitPos.x + (side.getStepX() * offset);
        double posY = hitPos.y + (side.getStepY() * offset);
        double posZ = hitPos.z + (side.getStepZ() * offset);

        float x = (float) (posX - cameraPos.x);
        float y = (float) (posY - cameraPos.y);
        float z = (float) (posZ - cameraPos.z);

        Quaternionf rotation = new Quaternionf();
        if (side.getAxis().isVertical()) {
            float angle = (side == Direction.DOWN) ? -90f : 90f;
            rotation.rotationX((float) Math.toRadians(angle));
        } else {
            rotation.rotationY((float) Math.toRadians(-side.toYRot()));
        }

        float radius = markerSize.getValue();
        float thickness = lineWidth.getValue();
        int r = color.getRed(), g = color.getGreen(), b = color.getBlue(), a = color.getAlpha();
        drawCrossAndCircle(buffer, matrix, rotation, x, y, z, radius, r, g, b, a, thickness);
    }

    private void drawCrossAndCircle(VertexConsumer buffer, Matrix4f matrix, Quaternionf rotation, float x, float y, float z, float radius, int r, int g, int b, int a, float thickness) {
        Vector3f v1 = new Vector3f(-radius, 0, 0).rotate(rotation).add(x, y, z);
        Vector3f v2 = new Vector3f(radius, 0, 0).rotate(rotation).add(x, y, z);
        vertexLine(buffer, matrix, v1, v2, r, g, b, a, thickness);

        Vector3f v3 = new Vector3f(0, -radius, 0).rotate(rotation).add(x, y, z);
        Vector3f v4 = new Vector3f(0, radius, 0).rotate(rotation).add(x, y, z);
        vertexLine(buffer, matrix, v3, v4, r, g, b, a, thickness);

        int segments = 24;
        Vector3f lastPoint = null;
        for (int i = 0; i <= segments; i++) {
            float angle = (float) (i * (Math.PI * 2) / segments);
            Vector3f currentPoint = new Vector3f((float) Math.cos(angle) * radius, (float) Math.sin(angle) * radius, 0).rotate(rotation).add(x, y, z);
            if (lastPoint != null) vertexLine(buffer, matrix, lastPoint, currentPoint, r, g, b, a, thickness);
            lastPoint = currentPoint;
        }
    }

    private void vertexLine(VertexConsumer buffer, Matrix4f matrix, Vector3f start, Vector3f end, int r, int g, int b, int a, float width) {
        buffer.addVertex(matrix, start.x(), start.y(), start.z()).setColor(r, g, b, a).setNormal(0, 1, 0).setLineWidth(width);
        buffer.addVertex(matrix, end.x(), end.y(), end.z()).setColor(r, g, b, a).setNormal(0, 1, 0).setLineWidth(width);
    }

    private PreviewImpact calculateTrajectory(Level level, Player player, ProjectileSpec spec) {
        Vec3 pos = spec.startPos;
        Vec3 velocity = spec.velocity;

        List<Vec3> path = new ArrayList<>();
        path.add(pos);

        for (int i = 0; i < 500; i++) {

            ImpactHit hit = findImpact(level, player, pos, velocity, i);
            if (hit != null) {
                path.add(hit.pos);
                return new PreviewImpact(hit.pos, true, hit.side, List.copyOf(path), hit.type, hit.entityBox, spec.color, spec.dashed);
            }

            pos = pos.add(velocity);
            path.add(pos);

            if (spec.stopsInWater && isInWater(level, pos)) {
                return new PreviewImpact(pos, true, Direction.UP, List.copyOf(path), ImpactType.WATER, null, spec.color, spec.dashed);
            }

            velocity = applyForces(level, pos, velocity, spec);

            if (pos.y < level.getMinY()) {
                break;
            }
        }

        return new PreviewImpact(pos, false, Direction.UP, List.copyOf(path), ImpactType.NONE, null, spec.color, spec.dashed);
    }

    private ImpactHit findImpact(Level level, Player player, Vec3 pos, Vec3 velocity, int tick) {
        Vec3 nextPos = pos.add(velocity);
        BlockHitResult blockHit = level.clipIncludingBorder(new ClipContext(pos, nextPos, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 traceEnd = blockHit.getType() == HitResult.Type.MISS ? nextPos : blockHit.getLocation();

        EntityHit entityHit = findEntityHit(level, player, pos, traceEnd, velocity, tick);
        if (entityHit != null) {
            return new ImpactHit(entityHit.pos, Direction.UP, ImpactType.ENTITY, entityHit.entity.getBoundingBox());
        }

        if (blockHit.getType() != HitResult.Type.MISS) {
            return new ImpactHit(blockHit.getLocation(), blockHit.getDirection(), ImpactType.BLOCK, null);
        }

        return null;
    }

    private EntityHit findEntityHit(Level level, Player player, Vec3 pos, Vec3 traceEnd, Vec3 velocity, int tick) {
        float margin = getEntityHitMargin(tick);
        AABB scanBox = new AABB(pos, pos).expandTowards(velocity).inflate(1.0);
        Entity closestEntity = null;
        Vec3 closestPos = null;
        double closestDistance = Double.MAX_VALUE;

        for (Entity entity : level.getEntities(player, scanBox, entity -> canHitEntity(player, entity))) {
            Optional<Vec3> hit = entity.getBoundingBox().inflate(margin).clip(pos, traceEnd);
            if (hit.isPresent()) {
                Vec3 hitPos = hit.get();
                double distance = pos.distanceToSqr(hitPos);
                if (distance < closestDistance) {
                    closestDistance = distance;
                    closestEntity = entity;
                    closestPos = hitPos;
                }
            }
        }

        return closestEntity == null ? null : new EntityHit(closestEntity, closestPos);
    }

    private boolean canHitEntity(Player player, Entity entity) {
        return entity.canBeHitByProjectile()
                && entity.getRootVehicle() != player.getRootVehicle();
    }

    private float getEntityHitMargin(int tick) {
        return Math.max(0.0f, Math.min(0.3f, (tick - 2) / 20.0f));
    }

    private Vec3 applyForces(Level level, Vec3 pos, Vec3 velocity, ProjectileSpec spec) {
        double drag = isInWater(level, pos) ? spec.waterDrag : spec.drag;

        velocity = velocity.scale(drag);

        return velocity.subtract(0.0, spec.gravity, 0.0);
    }

    private boolean isInWater(Level level, Vec3 pos) {
        return level.getFluidState(BlockPos.containing(pos)).is(FluidTags.WATER);
    }

    private boolean isItemEnabled(Item item) {
        if (item instanceof BowItem) return bow.isEnabled();
        if (item instanceof CrossbowItem) return crossbow.isEnabled();
        if (item instanceof TridentItem) return trident.isEnabled();
        if (item instanceof SnowballItem) return snowball.isEnabled();
        if (item instanceof EggItem) return egg.isEnabled();
        if (item instanceof EnderpearlItem) return enderPearl.isEnabled();
        if (item instanceof ThrowablePotionItem) return potion.isEnabled();
        if (item instanceof ExperienceBottleItem) return xpBottle.isEnabled();
        if (item instanceof FishingRodItem) return fishingRod.isEnabled();
        return false;
    }

    private enum PhysicsType {
        ARROW,
        THROWABLE,
        FISHING
    }

    private enum ImpactType {
        NONE,
        BLOCK,
        ENTITY,
        WATER
    }

    private record ProjectileSpec(Vec3 startPos, Vec3 velocity, double gravity, double drag, double waterDrag,
                                  PhysicsType physics, boolean stopsInWater, boolean dashed, Color color) {
    }

    private record PreviewImpact(Vec3 pos, boolean hasHit, Direction side, List<Vec3> path, ImpactType type,
                                 AABB entityBox, Color color, boolean dashed) {
    }

    private record ImpactHit(Vec3 pos, Direction side, ImpactType type, AABB entityBox) {
    }

    private record EntityHit(Entity entity, Vec3 pos) {
    }
}