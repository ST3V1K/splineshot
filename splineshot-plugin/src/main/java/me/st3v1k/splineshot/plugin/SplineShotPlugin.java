package me.st3v1k.splineshot.plugin;

import lombok.Getter;
import org.bukkit.plugin.java.JavaPlugin;

public final class SplineShotPlugin extends JavaPlugin {

    @Getter
    private static final boolean isFolia;

    @Getter
    private static SplineShotPlugin instance;

    @Getter
    private static MessageParser messageParser;

    @Override
    public void onEnable() {
        instance = this;
        messageParser = new MessageParser(this);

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
