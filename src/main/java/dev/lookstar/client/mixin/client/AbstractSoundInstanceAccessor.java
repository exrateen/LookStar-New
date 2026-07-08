package dev.lookstar.client.mixin.client;

import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractSoundInstance.class)
public interface AbstractSoundInstanceAccessor {

    @Accessor("volume")
    void setVolumeRaw(float volume);

    @Accessor("pitch")
    void setPitchRaw(float pitch);
}