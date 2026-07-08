package dev.lookstar.client.module.impl.pvp;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.player.StatusEffectQueryEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffects;

@ModuleMetadata(name = "NoWitherHearts", description = "Оставляет сердца красными даже при эффекте иссушения", category = ModuleCategory.PVP)
public class NoWitherHeartsModule extends ClientModule {

    @SubscribeEvent
    public void onStatusEffectQuery(StatusEffectQueryEvent event) {
        if (event.getEffect().value() == MobEffects.WITHER.value() && event.getEntity() instanceof LocalPlayer) {
            event.setResult(false);
        }
    }
}
