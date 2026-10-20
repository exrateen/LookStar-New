package dev.lookstar.client.hooks;

import dev.lookstar.client.module.impl.visual.playerhat.HaloFeatureRenderer;
import dev.lookstar.client.module.impl.visual.playerhat.PlayerHatFeatureRenderer;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.jspecify.annotations.NonNull;

import java.util.function.Consumer;

public final class AvatarRendererHooks {

    private AvatarRendererHooks() {
    }

    public static void constructorEnd(
            @NonNull LivingEntityRenderer<AbstractClientPlayer, AvatarRenderState, PlayerModel> renderer,
            @NonNull Consumer<RenderLayer<AvatarRenderState, PlayerModel>> layerAdder
    ) {
        layerAdder.accept(new PlayerHatFeatureRenderer(renderer));
        layerAdder.accept(new HaloFeatureRenderer(renderer));
    }
}
