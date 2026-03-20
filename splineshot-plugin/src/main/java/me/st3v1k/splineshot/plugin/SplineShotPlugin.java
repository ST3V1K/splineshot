package me.st3v1k.splineshot.plugin;

import com.github.retrooper.packetevents.PacketEvents;
import io.github.retrooper.packetevents.factory.spigot.SpigotPacketEventsBuilder;
import lombok.Getter;
import me.st3v1k.splineshot.api.SplineShotAPI;
import me.st3v1k.splineshot.api.cinematic.CinematicManager;
import me.st3v1k.splineshot.plugin.camera.CinematicManagerImpl;
import me.st3v1k.splineshot.plugin.command.CommandManager;
import me.st3v1k.splineshot.plugin.listener.PacketInterceptor;
import me.st3v1k.splineshot.plugin.listener.PlayerListener;
import me.st3v1k.splineshot.plugin.scheduler.BukkitSchedulerAdapter;
import me.st3v1k.splineshot.plugin.scheduler.FoliaSchedulerAdapter;
import me.st3v1k.splineshot.plugin.scheduler.SchedulerAdapter;
import me.st3v1k.splineshot.plugin.storage.CinematicStorage;
import me.st3v1k.splineshot.plugin.storage.YamlCinematicStorage;
import me.st3v1k.splineshot.plugin.trigger.TriggerLoader;
import me.st3v1k.splineshot.plugin.trigger.TriggerRegistryImpl;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.platform.bukkit.BukkitAudiences;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class SplineShotPlugin extends JavaPlugin {

    @Getter
    private static final boolean isFolia;
    @Getter
    private static SplineShotPlugin instance;

    @Getter
    private MessageParser messageParser;
    @Getter
    private ConfigManager configManager;
    @Getter
    private CinematicStorage cinematicStorage;
    @Getter
    private CinematicManager cinematicManager;
    @Getter
    private SchedulerAdapter schedulerAdapter;
    @Getter
    private CommandManager commandManager;

    /** Cross-platform Adventure audience provider. Always use this for sending Component messages. */
    @Getter
    private BukkitAudiences audiences;

    @Getter
    private TriggerRegistryImpl triggerRegistry;

    @Getter
    private TriggerLoader triggerLoader;

    @Override
    public void onLoad() {
        PacketEvents.setAPI(SpigotPacketEventsBuilder.build(this));
        PacketEvents.getAPI().load();
    }

    @Override
    public void onEnable() {
        instance = this;
        PacketEvents.getAPI().init();

        // Must be created before anything that sends messages
        audiences = BukkitAudiences.create(this);

        saveDefaultConfig();

        configManager = new ConfigManager(this);
        messageParser = new MessageParser(this);
        schedulerAdapter = isFolia ? new FoliaSchedulerAdapter(this) : new BukkitSchedulerAdapter(this);
        cinematicStorage = new YamlCinematicStorage(this);
        cinematicManager = new CinematicManagerImpl(this);

        SplineShotAPI.register(cinematicManager);

        // Trigger system — must be after cinematicManager is set
        triggerRegistry = new TriggerRegistryImpl(this);
        SplineShotAPI.registerTriggerRegistry(triggerRegistry);
        triggerLoader = new TriggerLoader(this);
        triggerLoader.load();

        // Suppress outbound SPECTATOR gamemode packets for cinematic players
        PacketEvents.getAPI().getEventManager().registerListener(new PacketInterceptor(this));

        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
        commandManager = new CommandManager(this);

        // Repeating task — sends a blank action bar every 2 s to suppress the
        // hotbar text area for players whose HUD is hidden during a cinematic.
        schedulerAdapter.runLocationTimer(
                getServer().getWorlds().getFirst().getSpawnLocation(),
                this::tickHudSuppression, 1L, 40L);

        getLogger().info("SplineShot by ST3V1K enabled. Folia=" + isFolia);
    }

    @Override
    public void onDisable() {
        schedulerAdapter.cancelAll();
        if (triggerRegistry != null) triggerRegistry.unregisterAll();
        if (audiences != null) audiences.close();
        PacketEvents.getAPI().terminate();
        getLogger().info("SplineShot by ST3V1K disabled.");
    }

    /** Returns an Audience wrapping the given sender, routing through BukkitAudiences. */
    public Audience audience(CommandSender sender) {
        return audiences.sender(sender);
    }

    /** Convenience — sends a Component to a sender via BukkitAudiences. */
    public void sendMessage(CommandSender sender, Component component) {
        audiences.sender(sender).sendMessage(component);
    }

    public void debug(String message) {
        if (getConfig().getBoolean("debug", false)) {
            getLogger().fine(message);
        }
    }

    /**
     * Sends a blank action bar every 40 ticks to suppress the hotbar text area
     * for players in a cinematic. Also clears the title area on start (handled
     * in CinematicManagerImpl); this keeps both clear for the duration.
     */
    private void tickHudSuppression() {
        if (!configManager.isHideHud()) return;
        for (Player player : getServer().getOnlinePlayers()) {
            if (cinematicManager.isPlaying(player)) {
                audiences.player(player).sendActionBar(Component.empty());
            }
        }
    }

    /**
     * Hides the HUD for a player entering a cinematic — clears title and action bar.
     */
    public void hideHud(Player player) {
        audiences.player(player).showTitle(Title.title(Component.empty(), Component.empty()));
        audiences.player(player).sendActionBar(Component.empty());
    }

    static {
        boolean folia;
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            folia = true;
        } catch (ClassNotFoundException e) {
            folia = false;
        }
        isFolia = folia;
    }
}
