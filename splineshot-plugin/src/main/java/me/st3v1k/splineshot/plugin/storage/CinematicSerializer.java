package me.st3v1k.splineshot.plugin.storage;

import me.st3v1k.splineshot.easing.EasingFunction;
import me.st3v1k.splineshot.interpolation.BezierInterpolator;
import me.st3v1k.splineshot.interpolation.CatmullRomInterpolator;
import me.st3v1k.splineshot.interpolation.HermiteInterpolator;
import me.st3v1k.splineshot.interpolation.Interpolator;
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
        config.set("show-npc-to-others", path.isShowNpcToOthers());
        config.set("close-loop", path.isCloseLoop());
        config.set("loop", path.isLoop());

        // Store each keyframe as a nested section: keyframes.0.x, keyframes.0.y, ...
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
            // Only write overrides that are explicitly set (null = omit = inherit)
            if (kf.interpolation() != null) section.set("interpolation", interpolatorName(kf.interpolation()));
            if (kf.easing() != null) section.set("easing", kf.easing().name());
            if (kf.showPlayers() != null) section.set("show-players", kf.showPlayers());
            if (kf.showCinematicPlayer() != null) section.set("show-cinematic-player", kf.showCinematicPlayer());
        }
    }

    public static CameraPath deserialize(ConfigurationSection config) {
        String interpolationType = config.getString("interpolation", "CATMULL_ROM");
        long durationTicks = config.getLong("duration-ticks", 100L);
        Interpolator interpolator = Interpolator.fromName(interpolationType);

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
                            // Per-keyframe overrides: absent key → null → inherit from path
                            Interpolator kfInterp = kf.isSet("interpolation")
                                    ? Interpolator.fromName(kf.getString("interpolation", "CATMULL_ROM")) : null;
                            EasingFunction kfEasing = kf.isSet("easing")
                                    ? easingFromName(kf.getString("easing", "NONE")) : null;
                            Boolean kfShowPlayers = kf.isSet("show-players")
                                    ? kf.getBoolean("show-players") : null;
                            Boolean kfShowCinematicPlayer = kf.isSet("show-cinematic-player")
                                    ? kf.getBoolean("show-cinematic-player") : null;
                            keyframes.add(new Keyframe(
                                    kf.getDouble("x"),
                                    kf.getDouble("y"),
                                    kf.getDouble("z"),
                                    (float) kf.getDouble("yaw"),
                                    (float) kf.getDouble("pitch"),
                                    kf.getLong("tick-offset"),
                                    kfInterp,
                                    kfEasing,
                                    kfShowPlayers,
                                    kfShowCinematicPlayer
                            ));
                        }
                    });
        }
        boolean showPlayers = config.getBoolean("show-players", true);
        boolean showCinematicPlayer = config.getBoolean("show-cinematic-player", true);
        boolean showNpcToOthers = config.getBoolean("show-npc-to-others", false);
        boolean closeLoop = config.getBoolean("close-loop", false);
        boolean loop = config.getBoolean("loop", false);
        return new CameraPath(keyframes, interpolator, durationTicks,
                showPlayers, showCinematicPlayer, showNpcToOthers, closeLoop, loop);
    }

    public static String interpolatorName(Interpolator interpolator) {
        return switch (interpolator) {
            case CatmullRomInterpolator ignored -> "CATMULL_ROM";
            case BezierInterpolator ignored -> "BEZIER";
            case HermiteInterpolator ignored -> "HERMITE";
            default -> "LINEAR";
        };
    }

    public static EasingFunction easingFromName(String name) {
        try {
            return EasingFunction.valueOf(name.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown easing function: " + name +
                    ". Valid values: NONE, EASE_IN, EASE_OUT, EASE_IN_OUT, EASE_IN_OUT_SMOOTH");
        }
    }
}