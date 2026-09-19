package dev.lookstar.client.rpc;

import dev.firstdark.rpc.DiscordRpc;
import dev.firstdark.rpc.enums.ActivityType;
import dev.firstdark.rpc.handlers.RPCEventHandler;
import dev.firstdark.rpc.models.DiscordRichPresence;
import dev.firstdark.rpc.models.User;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.module.impl.client.DiscordRPCModule;
import dev.lookstar.client.service.ClientUserProfile;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class RpcManager {

    private static final String CLIENT_ID = "1479605107955073075";
    private static final String DOWNLOAD_URL = "https://t.me/LookStarVisual";

    private DiscordRpc rpc;
    private long startTimestamp;
    private ScheduledExecutorService updateExecutor;
    private long lastInitFailLog = 0;

    public void start() {
        updateExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread thread = new Thread(r, "LookStar-RPC-Updater");
            thread.setDaemon(true);
            return thread;
        });
        updateExecutor.scheduleAtFixedRate(this::tryUpdatePresence, 1, 5, TimeUnit.SECONDS);
    }

    public void stop() {
        if (updateExecutor != null) {
            updateExecutor.shutdownNow();
            updateExecutor = null;
        }
        shutdownConnection();
    }

    public void clearPresence() {
        shutdownConnection();
    }

    private void shutdownConnection() {
        if (rpc != null) {
            rpc.shutdown();
            rpc = null;
        }
    }

    private void tryUpdatePresence() {
        try {
            DiscordRPCModule module = LookStarClient.getInstance().getModuleRegistry().getModule(DiscordRPCModule.class);
            boolean enabled = module != null && module.isState();

            if (enabled) {
                connect();
                if (rpc != null) {
                    updatePresence();
                }
            } else {
                shutdownConnection();
            }
        } catch (Exception e) {
            LookStarClient.LOGGER.warn("Discord RPC update error", e);
        }
    }

    private void connect() {
        if (rpc != null) return;

        startTimestamp = System.currentTimeMillis() / 1000L;

        try {
            DiscordRpc newRpc = new DiscordRpc();
            newRpc.init(CLIENT_ID, new RPCEventHandler() {
                @Override
                public void ready(User user) {
                    LookStarClient.getInstance().getDiscordAvatarService().update(user);
                    ClientUserProfile.setDiscordUser(user);
                    tryUpdatePresence();
                }
            }, false);
            rpc = newRpc;
        } catch (Exception e) {
            long now = System.currentTimeMillis();
            if (now - lastInitFailLog > 60000) {
                LookStarClient.LOGGER.warn("Discord RPC error", e);
                lastInitFailLog = now;
            }
            rpc = null;
        }
    }

    private void updatePresence() {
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
}
