package me.st3v1k.splineshot.plugin;

import lombok.Getter;
import me.st3v1k.splineshot.api.cinematic.ActiveCinematic;
import me.st3v1k.splineshot.api.cinematic.CinematicManager;
import me.st3v1k.splineshot.plugin.command.CommandManager;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Optional;
import java.util.UUID;

public final class SplineShotPlugin extends JavaPlugin {

    @Getter
    private static final boolean isFolia;

    @Getter
    private static SplineShotPlugin instance;

    @Getter
    private static MessageParser messageParser;

    @Getter
    private static CinematicManager cinematicManager;

    @Getter
    private static CommandManager commandManager;

    @Override
    public void onEnable() {
        instance = this;
        messageParser = new MessageParser(this);
        cinematicManager = new CinematicManager() {
            @Override
            public void play(Player player, String cinematicId) {
            }

            @Override
            public void stop(Player player) {
            }

            @Override
            public boolean isPlaying(Player player) {
                return false;
            }

            @Override
            public Optional<ActiveCinematic> getActive(UUID playerUuid) {
                return Optional.empty();
            }
        };
        commandManager = new CommandManager(this);

        saveDefaultConfig();

        getLogger().info(this + " by ST3V1K enabled.");
    }

    @Override
    public void onDisable() {
        getLogger().info(this + " by ST3V1K disabled.");
    }

    static {
        boolean foliaAvailable;
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            foliaAvailable = true;
        } catch (ClassNotFoundException e) {
            foliaAvailable = false;
        }
        isFolia = foliaAvailable;
    }
}
