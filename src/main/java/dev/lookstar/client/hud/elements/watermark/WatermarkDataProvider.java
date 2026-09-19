package dev.lookstar.client.hud.elements.watermark;

import dev.lookstar.client.module.impl.utilities.StreamerModeModule;
import dev.lookstar.client.service.ClientUserProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

import java.util.function.Supplier;

public class WatermarkDataProvider {
    private final Minecraft mc = Minecraft.getInstance();
    private final Supplier<StreamerModeModule> streamerMode;

    public WatermarkDataProvider(Supplier<StreamerModeModule> streamerMode) {
        this.streamerMode = streamerMode;
    }

    public String getUserName() {
        return ClientUserProfile.getUsername();
    }

    public String getFps() {
        return mc.getFps() + "fps";
    }

    public String getPing() {
        if (mc.getConnection() == null || mc.player == null) {
            return null;
        }
        var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
        return (info != null) ? info.getLatency() + "ms" : "--ms";
    }

    public String getCoords() {
        LocalPlayer player = mc.player;
        if (player == null) {
            return null;
        }
        var streamerModule = streamerMode.get();
        boolean isStreamerModeActive = streamerModule != null && streamerModule.isState() && streamerModule.hideCoords.isEnabled();

        if (isStreamerModeActive) {
            return "****, **, ****";
        }
        return String.format("%.0f, %.0f, %.0f", player.getX(), player.getY(), player.getZ());
    }

    public String getBps() {
        LocalPlayer player = mc.player;
        if (player == null) {
            return null;
        }
        double deltaX = player.getX() - player.xo;
        double deltaZ = player.getZ() - player.zo;
        double speed = Math.sqrt(deltaX * deltaX + deltaZ * deltaZ) * 20;
        return String.format("%.2fbps", speed);
    }
}
