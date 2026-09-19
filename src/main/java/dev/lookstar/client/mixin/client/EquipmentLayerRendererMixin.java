package dev.lookstar.client.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.ArmorColorEvent;
import dev.lookstar.client.event.payload.render.ArmorLightEvent;
import dev.lookstar.client.event.payload.render.ArmorOverlayEvent;
import dev.lookstar.client.event.payload.render.ArmorRenderTypeEvent;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EquipmentLayerRenderer.class)
public class EquipmentLayerRendererMixin {

    @Unique
    private final ThreadLocal<Boolean> lookstar$isTakingDamage = ThreadLocal.withInitial(() -> false);

    @Inject(
            method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V",
            at = @At("HEAD")
    )
    private void lookstar$captureState(EquipmentClientInfo.LayerType layerType, ResourceKey<?> resourceKey, Model<?> model, Object object, ItemStack itemStack, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int light, Identifier identifier, int outlineColor, int k, CallbackInfo ci) {
        lookstar$isTakingDamage.set(object instanceof LivingEntityRenderState state && state.hasRedOverlay);
    }

    @Redirect(
            method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V",
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/client/renderer/texture/OverlayTexture;NO_OVERLAY:I",
                    opcode = Opcodes.GETSTATIC)
    )
    private int lookstar$redirectArmorOverlay() {
        if (!LookStarClient.isInitialized()) {
            return OverlayTexture.NO_OVERLAY;
        }

        ArmorOverlayEvent event = new ArmorOverlayEvent(lookstar$isTakingDamage.get(), OverlayTexture.NO_OVERLAY);
        LookStarClient.getInstance().getEventBus().post(event);
        return event.getOverlay();
    }

    @Redirect(
            method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;armorCutoutNoCull(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/rendertype/RenderType;"
            )
    )
    private RenderType lookstar$changeRenderType(Identifier identifier) {
        RenderType renderType = RenderTypes.armorCutoutNoCull(identifier);
        if (!LookStarClient.isInitialized()) {
            return renderType;
        }

        ArmorRenderTypeEvent event = new ArmorRenderTypeEvent(identifier, lookstar$isTakingDamage.get(), renderType);
        LookStarClient.getInstance().getEventBus().post(event);
        return event.getRenderType();
    }

    @ModifyVariable(
            method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V",
            at = @At(
                    value = "INVOKE",
                    target = "Ljava/util/function/Function;apply(Ljava/lang/Object;)Ljava/lang/Object;",
                    ordinal = 1
            ),
            argsOnly = true,
            ordinal = 0
    )
    private int lookstar$brightOnlyTrim(int light) {
        if (!LookStarClient.isInitialized()) {
            return light;
        }

        ArmorLightEvent event = new ArmorLightEvent(light);
        LookStarClient.getInstance().getEventBus().post(event);
        return event.getLight();
    }
    @ModifyExpressionValue(method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/layers/EquipmentLayerRenderer;getColorForLayer(Lnet/minecraft/client/resources/model/EquipmentClientInfo$Layer;I)I"))
    private int lookstar$modifyArmorColor(int original, @Local(argsOnly = true) ItemStack stack) {
        ArmorColorEvent event = new ArmorColorEvent(stack, original);
        LookStarClient.getInstance().getEventBus().post(event);
        return event.getColor();
    }
}