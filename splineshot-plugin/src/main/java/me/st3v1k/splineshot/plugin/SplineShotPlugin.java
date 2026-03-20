package me.st3v1k.splineshot.plugin;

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

    @Getter private static boolean isFolia;
    @Getter private static SplineShotPlugin instance;

    @Getter private MessageParser messageParser;
    @Getter private ConfigManager configManager;
    @Getter private CinematicStorage cinematicStorage;
    @Getter private CinematicManager cinematicManager;
    @Getter private SchedulerAdapter schedulerAdapter;
    @Getter private CommandManager commandManager;

    @Override
    public void onEnable() {
        instance = this;

        saveDefaultConfig();

        configManager = new ConfigManager(this);
        messageParser = new MessageParser(this);
        schedulerAdapter = isFolia
                ? new FoliaSchedulerAdapter(this)
                : new BukkitSchedulerAdapter(this);
        cinematicStorage = new YamlCinematicStorage(this);

        CinematicManagerImpl impl = new CinematicManagerImpl(this);
        cinematicManager = impl;
        SplineShotAPI.register(impl);

        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
        commandManager = new CommandManager(this);

        getLogger().info("SplineShot by ST3V1K enabled. Folia=" + isFolia);
    }

    @Override
    public void onDisable() {
        schedulerAdapter.cancelAll();
        getLogger().info("SplineShot by ST3V1K disabled.");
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
