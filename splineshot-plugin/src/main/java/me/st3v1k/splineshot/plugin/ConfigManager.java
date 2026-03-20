package me.st3v1k.splineshot.plugin;

import lombok.Getter;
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
    @Getter
    private long defaultDuration;
    @Getter
    private boolean restorePosition;
    @Getter
    private boolean restoreGamemode;
    @Getter
    private GameMode cinematicGamemode;
    @Getter
    private boolean hideHud;
    @Getter
    private int interpolationDuration;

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
}
