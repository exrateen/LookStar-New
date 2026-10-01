package dev.redstones.mediaplayerinfo;

import org.jspecify.annotations.NonNull;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.Serializable;
import java.util.Arrays;
import java.util.Objects;
import javax.imageio.ImageIO;

public record MediaInfo(String title, String artist, byte[] artworkPng, long position, long duration, boolean playing) implements Serializable {

    public BufferedImage getArtwork() {
        try {
            return ImageIO.read(new ByteArrayInputStream(this.artworkPng));
        } catch (Exception e) {
            return null;
        }
    }

    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || this.getClass() != o.getClass()) {
            return false;
        }
        MediaInfo mediaInfo = (MediaInfo) o;
        return this.position == mediaInfo.position && this.duration == mediaInfo.duration && this.playing == mediaInfo.playing && Objects.equals(this.title, mediaInfo.title) && Objects.equals(this.artist, mediaInfo.artist) && Arrays.equals(this.artworkPng, mediaInfo.artworkPng);
    }

    public int hashCode() {
        int result = Objects.hash(this.title, this.artist, this.position, this.duration, this.playing);
        result = 31 * result + Arrays.hashCode(this.artworkPng);
        return result;
    }

    public @NonNull String toString() {
        return "MediaInfo{title='" + this.title + "', artist='" + this.artist + "', position=" + this.position + ", duration=" + this.duration + ", playing=" + this.playing + "}";
    }
}

