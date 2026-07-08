package dev.lookstar.client.module.impl.client;

import dev.firstdark.rpc.DiscordRpc;
import dev.firstdark.rpc.enums.ActivityType;
import dev.firstdark.rpc.handlers.RPCEventHandler;
import dev.firstdark.rpc.models.DiscordRichPresence;
import dev.firstdark.rpc.models.User;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.service.ClientUserProfile;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@ModuleMetadata(name = "DiscordRPC", description = "Показывает статус LookStar в Discord Rich Presence", category = ModuleCategory.CLIENT)
public class DiscordRPCModule extends ClientModule {

    private static final String CLIENT_ID = "1479605107955073075";
    private static final String DOWNLOAD_URL = "https://t.me/LookStarVisual";

    private DiscordRpc rpc;
    private long startTimestamp;
    private ScheduledExecutorService updateExecutor;

    @Override
    public void onEnable() {
        super.onEnable();
        startTimestamp = System.currentTimeMillis() / 1000L;
        rpc = new DiscordRpc();

        RPCEventHandler handler = new RPCEventHandler() {
            @Override
            public void ready(User user) {
                updatePresence();
            }
        };

        try {
            rpc.init(CLIENT_ID, handler, false);

            updateExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
                Thread thread = new Thread(r, "LookStar-RPC-Updater");
                thread.setDaemon(true);
                return thread;
            });
            updateExecutor.scheduleAtFixedRate(() -> {
                if (this.isState() && rpc != null) updatePresence();
            }, 15, 15, TimeUnit.SECONDS);

        } catch (Exception e) {
            LookStarClient.LOGGER.warn("Discord RPC error", e);
        }
    }

    public void updatePresence() {
        if (rpc == null) return;


        String userRole = ClientUserProfile.getUserRole();
        String username = ClientUserProfile.getUsername();

        DiscordRichPresence.RPCButton downloadBtn = DiscordRichPresence.RPCButton.of("Download", DOWNLOAD_URL);

        DiscordRichPresence presence = DiscordRichPresence.builder()

                .details("Role: " + userRole)
                .state("Username: " + username)
                .startTimestamp(startTimestamp)
                .largeImageKey("logo")
                .largeImageText(ClientUserProfile.getClientName() + " | Build: " + ClientUserProfile.getBuildDate())
                .activityType(ActivityType.PLAYING)
                .button(downloadBtn)
                .build();

        rpc.updatePresence(presence);
    }

    @Override
    public void onDisable() {
        super.onDisable();
        if (updateExecutor != null) {
            updateExecutor.shutdownNow();
            updateExecutor = null;
        }
        if (rpc != null) {
            rpc.shutdown();
            rpc = null;
        }
    }
}
