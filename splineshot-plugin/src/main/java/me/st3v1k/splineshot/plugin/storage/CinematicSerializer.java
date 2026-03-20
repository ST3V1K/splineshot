package me.st3v1k.splineshot.plugin.storage;

import me.st3v1k.splineshot.interpolation.BezierInterpolator;
import me.st3v1k.splineshot.interpolation.CatmullRomInterpolator;
import me.st3v1k.splineshot.interpolation.HermiteInterpolator;
import me.st3v1k.splineshot.interpolation.Interpolator;
import me.st3v1k.splineshot.interpolation.LinearInterpolator;
import me.st3v1k.splineshot.keyframe.Keyframe;
import me.st3v1k.splineshot.path.CameraPath;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.List;

/** Converts CameraPath ↔ YAML. */
public final class CinematicSerializer {

    private CinematicSerializer() {
    }

    public static void serialize(CameraPath path, YamlConfiguration config) {
        config.set("interpolation", interpolatorName(path.getInterpolator()));
        config.set("duration-ticks", path.getDurationTicks());
        config.set("show-players", path.isShowPlayers());
        config.set("show-cinematic-player", path.isShowCinematicPlayer());
        config.set("close-loop", path.isCloseLoop());
        config.set("loop", path.isLoop());

        // Store each keyframe as a nested section: keyframes.0.x, keyframes.0.y, ...
        // This round-trips correctly through YamlConfiguration.loadConfiguration()
        config.set("keyframes", null); // clear any previous value
        List<Keyframe> keyframes = path.getKeyframes();
        for (int i = 0; i < keyframes.size(); i++) {
            Keyframe kf = keyframes.get(i);
            ConfigurationSection section = config.createSection("keyframes." + i);
            section.set("x", kf.x());
            section.set("y", kf.y());
            section.set("z", kf.z());
            section.set("yaw", (double) kf.yaw());
            section.set("pitch", (double) kf.pitch());
            section.set("tick-offset", kf.tickOffset());
        }
    }

    public static CameraPath deserialize(ConfigurationSection config) {
        String interpolationType = config.getString("interpolation", "CATMULL_ROM");
        long durationTicks = config.getLong("duration-ticks", 100L);
        Interpolator interpolator = interpolatorFromName(interpolationType);

        List<Keyframe> keyframes = new ArrayList<>();
        ConfigurationSection kfRoot = config.getConfigurationSection("keyframes");
        if (kfRoot != null) {
            // Keys are "0", "1", "2", ... — sort numerically
            kfRoot.getKeys(false).stream()
                    .sorted((a, b) -> {
                        try {
                            return Integer.compare(Integer.parseInt(a), Integer.parseInt(b));
                        } catch (NumberFormatException e) {
                            return a.compareTo(b);
                        }
                    })
                    .forEach(key -> {
                        ConfigurationSection kf = kfRoot.getConfigurationSection(key);
                        if (kf != null) {
                            keyframes.add(new Keyframe(
                                    kf.getDouble("x"),
                                    kf.getDouble("y"),
                                    kf.getDouble("z"),
                                    (float) kf.getDouble("yaw"),
                                    (float) kf.getDouble("pitch"),
                                    kf.getLong("tick-offset")
                            ));
                        }
                    });
        }
        boolean showPlayers = config.getBoolean("show-players", true);
        boolean showCinematicPlayer = config.getBoolean("show-cinematic-player", true);
        boolean closeLoop = config.getBoolean("close-loop", false);
        boolean loop = config.getBoolean("loop", false);
        return new CameraPath(keyframes, interpolator, durationTicks,
                showPlayers, showCinematicPlayer, closeLoop, loop);
    }

    private static String interpolatorName(Interpolator interpolator) {
        return switch (interpolator) {
            case CatmullRomInterpolator ignored -> "CATMULL_ROM";
            case BezierInterpolator ignored -> "BEZIER";
            case HermiteInterpolator ignored -> "HERMITE";
            default -> "LINEAR";
        };
    }

    private static Interpolator interpolatorFromName(String name) {
        return switch (name.toUpperCase()) {
            case "BEZIER" -> new BezierInterpolator();
            case "HERMITE" -> new HermiteInterpolator();
            case "LINEAR" -> new LinearInterpolator();
            default -> new CatmullRomInterpolator();
        };
    }
}