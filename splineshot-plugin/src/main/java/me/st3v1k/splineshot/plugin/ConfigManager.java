package me.st3v1k.splineshot.plugin;

import me.st3v1k.splineshot.interpolation.BezierInterpolator;
import me.st3v1k.splineshot.interpolation.CatmullRomInterpolator;
import me.st3v1k.splineshot.interpolation.HermiteInterpolator;
import me.st3v1k.splineshot.interpolation.Interpolator;
import me.st3v1k.splineshot.interpolation.LinearInterpolator;
import org.bukkit.GameMode;

public final class ConfigManager {

    private final SplineShotPlugin plugin;

    // Defaults
    private String defaultInterpolation;
    private long defaultDuration;
    private boolean restorePosition;
    private boolean restoreGamemode;
    private GameMode cinematicGamemode;
    private boolean hideHud;
    private int interpolationDuration;
    private boolean defaultShowPlayers;
    private boolean defaultShowCinematicPlayer;

    public ConfigManager(SplineShotPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        plugin.reloadConfig();
        var cfg = plugin.getConfig();

        defaultInterpolation = cfg.getString("defaults.interpolation", "CATMULL_ROM");
        defaultDuration = cfg.getLong("defaults.duration", 100L);
        restorePosition = cfg.getBoolean("defaults.restore-position", true);
        restoreGamemode = cfg.getBoolean("defaults.restore-gamemode", true);
        interpolationDuration = cfg.getInt("camera.interpolation-duration", 3);
        defaultShowPlayers = cfg.getBoolean("defaults.show-players", true);
        defaultShowCinematicPlayer = cfg.getBoolean("defaults.show-cinematic-player", true);
        hideHud = cfg.getBoolean("defaults.hide-hud", true);

        String gmStr = cfg.getString("defaults.cinematic-gamemode", "SPECTATOR");
        try {
            cinematicGamemode = GameMode.valueOf(gmStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Invalid cinematic-gamemode '" + gmStr + "', defaulting to SPECTATOR.");
            cinematicGamemode = GameMode.SPECTATOR;
        }
    }

    public Interpolator createDefaultInterpolator() {
        return switch (defaultInterpolation.toUpperCase()) {
            case "BEZIER" -> new BezierInterpolator();
            case "HERMITE" -> new HermiteInterpolator();
            case "LINEAR" -> new LinearInterpolator();
            default -> new CatmullRomInterpolator();
        };
    }

    public long getDefaultDuration() {
        return defaultDuration;
    }

    public boolean isRestorePosition() {
        return restorePosition;
    }

    public boolean isRestoreGamemode() {
        return restoreGamemode;
    }

    public GameMode getCinematicGamemode() {
        return cinematicGamemode;
    }

    public boolean isHideHud() {
        return hideHud;
    }

    public int getInterpolationDuration() {
        return interpolationDuration;
    }

    public boolean isDefaultShowPlayers() {
        return defaultShowPlayers;
    }

    public boolean isDefaultShowCinematicPlayer() {
        return defaultShowCinematicPlayer;
    }
}
