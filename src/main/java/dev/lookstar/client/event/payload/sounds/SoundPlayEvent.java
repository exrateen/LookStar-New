package dev.lookstar.client.event.payload.sounds;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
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
        if (this.sound instanceof AbstractSoundInstance instance) {
            instance.volume = newVolume;
        }
    }
}
