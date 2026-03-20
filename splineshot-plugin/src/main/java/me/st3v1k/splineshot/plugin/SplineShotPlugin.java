package me.st3v1k.splineshot.plugin;

import com.github.retrooper.packetevents.PacketEvents;
import io.github.retrooper.packetevents.factory.spigot.SpigotPacketEventsBuilder;
import lombok.Getter;
import me.st3v1k.splineshot.api.SplineShotAPI;
import me.st3v1k.splineshot.api.cinematic.CinematicManager;
import me.st3v1k.splineshot.plugin.camera.CinematicManagerImpl;
import me.st3v1k.splineshot.plugin.command.CommandManager;
import me.st3v1k.splineshot.plugin.listener.PlayerListener;
import me.st3v1k.splineshot.plugin.scheduler.BukkitSchedulerAdapter;
import me.st3v1k.splineshot.plugin.scheduler.FoliaSchedulerAdapter;
import me.st3v1k.splineshot.plugin.scheduler.SchedulerAdapter;
import me.st3v1k.splineshot.plugin.storage.CinematicStorage;
import me.st3v1k.splineshot.plugin.storage.YamlCinematicStorage;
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

    @Override
    public void onLoad() {
        PacketEvents.setAPI(SpigotPacketEventsBuilder.build(this));
        PacketEvents.getAPI().load();
    }

    @Override
    public void onEnable() {
        instance = this;
        PacketEvents.getAPI().init();

        saveDefaultConfig();

        configManager = new ConfigManager(this);
        messageParser = new MessageParser(this);
        schedulerAdapter = isFolia
                ? new FoliaSchedulerAdapter(this)
                : new BukkitSchedulerAdapter(this);
        cinematicStorage = new YamlCinematicStorage(this);

        cinematicManager = new CinematicManagerImpl(this);
        SplineShotAPI.register(cinematicManager);

        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
        commandManager = new CommandManager(this);

        getLogger().info("SplineShot by ST3V1K enabled. Folia=" + isFolia);
    }

    @Override
    public void onDisable() {
        schedulerAdapter.cancelAll();
        PacketEvents.getAPI().terminate();
        getLogger().info("SplineShot by ST3V1K disabled.");
    }

    public void debug(String message) {
        if (getConfig().getBoolean("debug", false)) {
            getLogger().info("[DEBUG] " + message);
        }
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
