package dev.lookstar.client.render.chams;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.player.Player;

import java.util.Set;
import java.util.UUID;

public abstract class ChamsCapturedPlayer extends RemotePlayer {

    public int tickCount = 0;

    public float statePitch;
    public float glidingProcess;
    public float flyingRotation;

    public PlayerModel model;
    public AvatarRenderState state;

    public ChamsCapturedPlayer(final ClientLevel world, final Player original, final String profileName) {
        super(world, new GameProfile(UUID.randomUUID(), profileName));

        this.copyPosition(original);

        this.yBodyRot = original.yBodyRot;
        this.yHeadRot = original.yHeadRot;

        Minecraft client = Minecraft.getInstance();

        this.state = (AvatarRenderState) client.getEntityRenderDispatcher().getRenderer(this).createRenderState(this, 0F);

        this.flyingRotation = state.flyingYRot;
        this.statePitch = state.xRot;
        this.glidingProcess = state.fallFlyingScale();

        PlayerModel originalModel = (PlayerModel) ((LivingEntityRenderer<?, ?, ?>) client.getEntityRenderDispatcher().getRenderer(original)).getModel();

        this.model = new PlayerModel(client.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);

        copyModelPartTransform(this.model.head, originalModel.head);
        copyModelPartTransform(this.model.hat, originalModel.hat);
        copyModelPartTransform(this.model.body, originalModel.body);
        copyModelPartTransform(this.model.leftArm, originalModel.leftArm);
        copyModelPartTransform(this.model.rightArm, originalModel.rightArm);
        copyModelPartTransform(this.model.leftLeg, originalModel.leftLeg);
        copyModelPartTransform(this.model.rightLeg, originalModel.rightLeg);
    }

    protected void copyModelPartTransform(final ModelPart target, final ModelPart source) {
        target.xRot = source.xRot;
        target.yRot = source.yRot;
        target.zRot = source.zRot;

        target.x = source.x;
        target.y = source.y;
        target.z = source.z;

        target.xScale = source.xScale;
        target.yScale = source.yScale;
        target.zScale = source.zScale;
    }

    public void tickAge(final Set<? extends ChamsCapturedPlayer> container, final double lifeTime) {
        tickCount++;

        if (tickCount >= lifeTime) {
            remove(RemovalReason.DISCARDED);
            container.remove(this);
        }
    }

    @Override
    public boolean isSpectator() {
        return false;
    }

    @Override
    public boolean isCreative() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }
}
