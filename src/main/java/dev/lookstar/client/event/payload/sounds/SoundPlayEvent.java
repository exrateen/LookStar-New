package dev.lookstar.client.event.payload.sounds;

import dev.lookstar.client.event.LookStarEvent;
import dev.lookstar.client.mixin.client.AbstractSoundInstanceAccessor;
import net.minecraft.client.resources.sounds.SoundInstance;

public class SoundPlayEvent extends LookStarEvent {
    private final SoundInstance sound;

    public SoundPlayEvent(final SoundInstance sound) {
        this.sound = sound;
    }

    public SoundInstance getSound() {
        return this.sound;
    }

    public void setVolume(float newVolume) {
        // Проверяем, что объект является изменяемой реализацией абстрактного звука
        if (this.sound instanceof AbstractSoundInstanceAccessor accessor) {
            accessor.setVolumeRaw(newVolume);
        }
    }
}
