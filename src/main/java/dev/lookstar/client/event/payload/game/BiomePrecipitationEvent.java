package dev.lookstar.client.event.payload.game;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.world.level.biome.Biome;

 
public final class BiomePrecipitationEvent extends LookStarEvent {
    private Biome.Precipitation precipitation;

    public Biome.Precipitation getPrecipitation() {
        return this.precipitation;
    }

    public void setPrecipitation(Biome.Precipitation precipitation) {
        this.precipitation = precipitation;
        cancel();
    }
}
