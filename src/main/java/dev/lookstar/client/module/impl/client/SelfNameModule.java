package dev.lookstar.client.module.impl.client;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.EntityNameTagEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.phys.Vec3;

@ModuleMetadata(name = "SelfName", description = "Показывает ваш ник над персонажем", category = ModuleCategory.CLIENT)
public class SelfNameModule extends ClientModule {

    @SubscribeEvent
    public void onEntityNameTag(EntityNameTagEvent event) {

        if (mc.player == null) {
            return;
        }

        if (event.getEntity() != mc.player) {
            return;
        }

        if (mc.options.getCameraType().isFirstPerson()) {
            return;
        }

        if (!Minecraft.renderNames()) {
            return;
        }

        if (event.getEntity().isInvisible()) {
            return;
        }

        Vec3 attachment = event.getEntity()
                .getAttachments()
                .getNullable(
                        EntityAttachment.NAME_TAG,
                        0,
                        event.getEntity().getYRot(event.getTickProgress())
                );

        if (attachment == null) {
            return;
        }

        float scale = 1.0F;

        ClientModule module = dev.lookstar.client.LookStarClient.getInstance()
                .getModuleRegistry()
                .getModule(ScaleF5Module.class);

        if (module instanceof ScaleF5Module scaleModule && scaleModule.isState()) {
            scale = scaleModule.getVisualScale();
        }

        event.getState().nameTag = event.getEntity().getDisplayName();

        event.getState().nameTagAttachment = new Vec3(
                attachment.x,
                attachment.y * scale,
                attachment.z
        );
    }
}