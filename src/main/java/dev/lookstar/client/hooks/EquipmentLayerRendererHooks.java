package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.ArmorColorEvent;
import dev.lookstar.client.event.payload.render.ArmorLightEvent;
import dev.lookstar.client.event.payload.render.ArmorOverlayEvent;
import dev.lookstar.client.event.payload.render.ArmorRenderTypeEvent;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.NonNull;

public final class EquipmentLayerRendererHooks {

    private static final ThreadLocal<Boolean> IS_TAKING_DAMAGE = ThreadLocal.withInitial(() -> false);

    private EquipmentLayerRendererHooks() {
    }

    public static void renderLayersStart(@NonNull Object renderState) {
        IS_TAKING_DAMAGE.set(renderState instanceof LivingEntityRenderState state && state.hasRedOverlay);
    }

    public static int armorOverlay() {
        if (!LookStarClient.isInitialized()) {
            return OverlayTexture.NO_OVERLAY;
        }

        ArmorOverlayEvent event = new ArmorOverlayEvent(IS_TAKING_DAMAGE.get(), OverlayTexture.NO_OVERLAY);
        LookStarClient.getInstance().getEventBus().post(event);
        return event.getOverlay();
    }

    @NonNull
    public static RenderType armorCutoutNoCull(@NonNull Identifier identifier) {
        RenderType renderType = RenderTypes.armorCutoutNoCull(identifier);
        if (!LookStarClient.isInitialized()) {
            return renderType;
        }

        ArmorRenderTypeEvent event = new ArmorRenderTypeEvent(identifier, IS_TAKING_DAMAGE.get(), renderType);
        LookStarClient.getInstance().getEventBus().post(event);
        return event.getRenderType();
    }

    public static int layerLight(int light) {
        if (!LookStarClient.isInitialized()) {
            return light;
        }

        ArmorLightEvent event = new ArmorLightEvent(light);
        LookStarClient.getInstance().getEventBus().post(event);
        return event.getLight();
    }

    public static int layerColor(int original, @NonNull ItemStack stack) {
        ArmorColorEvent event = new ArmorColorEvent(stack, original);
        LookStarClient.getInstance().getEventBus().post(event);
        return event.getColor();
    }
}
