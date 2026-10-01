package dev.lookstar.client;

import dev.lookstar.client.command.CommandRegistry;
import dev.lookstar.client.config.ConfigManager;
import dev.lookstar.client.event.bus.EventBus;
import dev.lookstar.client.friend.FriendManager;
import dev.lookstar.client.hud.notifications.NotificationManager;
import dev.lookstar.client.irc.IrcManager;
import dev.lookstar.client.module.registry.ModuleRegistry;
import dev.lookstar.client.rpc.RpcManager;
import dev.lookstar.client.service.DiscordAvatarService;
import dev.lookstar.client.service.GifCacheService;
import dev.lookstar.client.service.ModuleKeybindListener;
import dev.lookstar.client.service.PotionEffectService;

import dev.lookstar.client.theme.ThemeManager;
import dev.lookstar.client.util.activity.ActivityTracker;
import dev.lookstar.client.util.events.EventManager;
import dev.lookstar.client.util.lang.TranslationManager;
import dev.lookstar.client.util.music.MusicTracker;
import dev.lookstar.client.util.player.PlayerToServerUtil;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class LookStarClient implements ClientModInitializer {

    public static final String MOD_ID = "lookstar";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static volatile LookStarClient instance;

    private volatile Services services;

    public LookStarClient() {

        if (instance != null) {
            throw new IllegalStateException("LookStar entrypoint was constructed more than once");
        }

        instance = this;
    }

    public static LookStarClient getInstance() {

        LookStarClient current = instance;

        if (current == null) {
            throw new IllegalStateException("LookStar has not been constructed yet");
        }

        return current;
    }

    public static boolean isInitialized() {
        return instance != null && instance.services != null;
    }

    private static Services createServices() {

        EventBus eventBus = new EventBus();
        ThemeManager themeManager = new ThemeManager();
        CommandRegistry commandRegistry = new CommandRegistry();
        ModuleRegistry moduleRegistry = new ModuleRegistry();
        ConfigManager configManager = new ConfigManager();
        FriendManager friendManager = new FriendManager();
        ModuleKeybindListener moduleKeybindListener = new ModuleKeybindListener(moduleRegistry);
        NotificationManager notificationManager = new NotificationManager();
        EventManager eventManager = new EventManager();
        IrcManager ircManager = new IrcManager();
        RpcManager rpcManager = new RpcManager();
        PlayerToServerUtil playerToServerUtil = new PlayerToServerUtil();
        PotionEffectService potionEffectService = new PotionEffectService();
        GifCacheService gifStorageService = new GifCacheService();
        DiscordAvatarService discordAvatarService = new DiscordAvatarService();
        ActivityTracker activityTracker = new ActivityTracker();
        MusicTracker musicTracker = new MusicTracker();

        return new Services(
                eventBus,
                moduleRegistry,
                configManager,
                themeManager,
                commandRegistry,
                moduleKeybindListener,
                notificationManager,
                eventManager,
                friendManager,
                ircManager,
                rpcManager,
                playerToServerUtil,
                potionEffectService,
                gifStorageService,
                discordAvatarService,
                activityTracker,
                musicTracker
        );
    }

    private static void subscribeEventHandlers(Services services) {

        services.eventBus().subscribe(services.moduleRegistry());
        services.eventBus().subscribe(services.moduleKeybindListener());
        services.eventBus().subscribe(services.potionEffectService());
        services.eventBus().subscribe(services.discordAvatarService());
    }

    @Override
    public void onInitializeClient() {

        if (services != null) {
            throw new IllegalStateException("LookStar client services are already initialized");
        }

        this.services = createServices();

        subscribeEventHandlers(this.services);

        this.services.gifStorageService().preloadGifs();

        // One launch per client start. Must happen before the shutdown hook below,
        // otherwise endSession() has nothing to flush.
        this.services.activityTracker().startSession();

        TranslationManager.preloadAll();


        Minecraft.getInstance().execute(() -> this.services.configManager().loadConfig(this.services.configManager().getCurrentConfigName()));
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            this.services.activityTracker().close();
            this.services.musicTracker().shutdown();
        }));
//        Runtime.getRuntime().addShutdownHook(new Thread(() -> this.services.activityTracker().close()));


        this.services.ircManager().start();
        this.services.rpcManager().start();
        this.services.playerToServerUtil().connectionToServer(10);

        LOGGER.info("{} client initialized", MOD_ID);
    }

    public EventBus getEventBus() {
        return services().eventBus();
    }

    public ModuleRegistry getModuleRegistry() {
        return services().moduleRegistry();
    }

    public ConfigManager getConfigManager() {
        return services().configManager();
    }

    public ThemeManager getThemeManager() {
        return services().themeManager();
    }

    public CommandRegistry getCommandRegistry() {
        return services().commandRegistry();
    }

    public NotificationManager getNotificationManager() {
        return services().notificationManager();
    }

    public EventManager getEventManager() {
        return services().eventManager();
    }

    public FriendManager getFriendManager() {
        return services().friendManager();
    }

    public IrcManager getIrcManager() {
        return services().ircManager();
    }

    public RpcManager getRpcManager() {
        return services().rpcManager();
    }

    public PlayerToServerUtil getPlayerToServerUtil() {
        return services().playerToServerUtil();
    }

    public PotionEffectService getPotionEffectService() {
        return services().potionEffectService();
    }

    public GifCacheService getGifStorageService() {
        return services().gifStorageService();
    }

    public DiscordAvatarService getDiscordAvatarService() {
        return services().discordAvatarService();
    }

    public ActivityTracker getActivityTracker() {
        return services().activityTracker();
    }

    public MusicTracker getMusicTracker() {
        return services().musicTracker();
    }



    private Services services() {

        Services current = services;

        if (current == null) {
            throw new IllegalStateException("LookStar client services are not initialized yet");
        }

        return current;
    }

    private record Services(
            EventBus eventBus,
            ModuleRegistry moduleRegistry,
            ConfigManager configManager,
            ThemeManager themeManager,
            CommandRegistry commandRegistry,
            ModuleKeybindListener moduleKeybindListener,
            NotificationManager notificationManager,
            EventManager eventManager,
            FriendManager friendManager,
            IrcManager ircManager,
            RpcManager rpcManager,
            PlayerToServerUtil playerToServerUtil,
            PotionEffectService potionEffectService,
            GifCacheService gifStorageService,
            DiscordAvatarService discordAvatarService,
            ActivityTracker activityTracker,
            MusicTracker musicTracker
    ) {
    }
}
