package me.st3v1k.splineshot.plugin.storage;

import me.st3v1k.splineshot.action.KeyframeAction;
import me.st3v1k.splineshot.easing.EasingFunction;
import me.st3v1k.splineshot.interpolation.Interpolator;
import me.st3v1k.splineshot.keyframe.Keyframe;
import me.st3v1k.splineshot.path.CameraPath;
import me.st3v1k.splineshot.subtitle.SubtitleEntry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Converts CameraPath ↔ YAML. */
public final class CinematicSerializer {

    private CinematicSerializer() {
    }

    public static void serialize(CameraPath path, YamlConfiguration config) {
        config.set("interpolation", path.getInterpolator().getName());
        config.set("duration-ticks", path.getDurationTicks());
        config.set("show-players", path.isShowPlayers());
        config.set("show-cinematic-player", path.isShowCinematicPlayer());
        config.set("show-npc-to-others", path.isShowNpcToOthers());
        config.set("close-loop", path.isCloseLoop());
        config.set("loop", path.isLoop());

        // Store keyframes as a proper YAML list (sequence of maps)
        List<Map<String, Object>> kfList = new ArrayList<>();
        for (Keyframe kf : path.getKeyframes()) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("x", kf.x());
            map.put("y", kf.y());
            map.put("z", kf.z());
            map.put("yaw", (double) kf.yaw());
            map.put("pitch", (double) kf.pitch());
            map.put("tick-offset", kf.tickOffset());
            // Only write overrides that are explicitly set (null = omit = inherit)
            if (kf.interpolation() != null) map.put("interpolation", kf.interpolation().getName());
            if (kf.easing() != null) map.put("easing", kf.easing().name());
            if (kf.showPlayers() != null) map.put("show-players", kf.showPlayers());
            if (kf.showCinematicPlayer() != null) map.put("show-cinematic-player", kf.showCinematicPlayer());
            // Actions as a nested list — omit the key entirely when there are none
            if (!kf.actions().isEmpty()) {
                List<Map<String, Object>> actList = new ArrayList<>();
                for (KeyframeAction action : kf.actions()) {
                    actList.add(action.toMap());
                }
                map.put("actions", actList);
            }
            kfList.add(map);
        }
        config.set("keyframes", kfList);

        // Subtitle track
        config.set("subtitles", path.getSubtitles().stream().map(sub -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("tick", sub.tick());
            map.put("text", sub.text());
            map.put("fade-in", sub.fadeIn());
            map.put("stay", sub.stay());
            map.put("fade-out", sub.fadeOut());
            return map;
        }).toList());
    }

    public static CameraPath deserialize(ConfigurationSection config) {
        String interpolationType = config.getString("interpolation", "CATMULL_ROM");
        long durationTicks = config.getLong("duration-ticks", 100L);
        Interpolator interpolator = Interpolator.fromName(interpolationType);

        // Keyframes are stored as a YAML list — each entry is a Map<?,?>
        List<Keyframe> keyframes = new ArrayList<>();
        for (Map<?, ?> kfMap : config.getMapList("keyframes")) {
            // Per-keyframe overrides: absent key → null → inherit from path
            Interpolator kfInterp = kfMap.containsKey("interpolation")
                    ? Interpolator.fromName((String) kfMap.get("interpolation")) : null;
            EasingFunction kfEasing = kfMap.containsKey("easing")
                    ? EasingFunction.fromName((String) kfMap.get("easing")) : null;
            Boolean kfShowPlayers = kfMap.containsKey("show-players")
                    ? (Boolean) kfMap.get("show-players") : null;
            Boolean kfShowCinematicPlayer = kfMap.containsKey("show-cinematic-player")
                    ? (Boolean) kfMap.get("show-cinematic-player") : null;

            // Actions are a nested list inside each keyframe map
            List<KeyframeAction> kfActions = new ArrayList<>();
            Object rawActions = kfMap.get("actions");
            if (rawActions instanceof List<?> actionList) {
                for (Object entry : actionList) {
                    if (entry instanceof Map<?, ?> actMap) {
                        KeyframeAction act = KeyframeAction.fromMap(actMap);
                        if (act != null) kfActions.add(act);
                    }
                }
            }

            keyframes.add(new Keyframe(
                    (double) kfMap.get("x"),
                    (double) kfMap.get("y"),
                    (double) kfMap.get("z"),
                    ((Number) kfMap.get("yaw")).floatValue(),
                    ((Number) kfMap.get("pitch")).floatValue(),
                    ((Number) kfMap.get("tick-offset")).longValue(),
                    kfInterp,
                    kfEasing,
                    kfShowPlayers,
                    kfShowCinematicPlayer,
                    kfActions
            ));
        }

        boolean showPlayers = config.getBoolean("show-players", true);
        boolean showCinematicPlayer = config.getBoolean("show-cinematic-player", true);
        boolean showNpcToOthers = config.getBoolean("show-npc-to-others", false);
        boolean closeLoop = config.getBoolean("close-loop", false);
        boolean loop = config.getBoolean("loop", false);

        // Subtitle track
        List<SubtitleEntry> subtitleEntries = new ArrayList<>();
        config.getMapList("subtitles").forEach(m -> subtitleEntries.add(new SubtitleEntry(
                ((Number) m.get("tick")).longValue(),
                (String) Objects.requireNonNullElse(m.get("text"), ""),
                (int) Objects.requireNonNullElse(m.get("fade-in"), SubtitleEntry.DEFAULT_FADE_IN),
                (int) Objects.requireNonNullElse(m.get("stay"), SubtitleEntry.DEFAULT_STAY),
                (int) Objects.requireNonNullElse(m.get("fade-out"), SubtitleEntry.DEFAULT_FADE_OUT)
        )));

        return new CameraPath(keyframes, interpolator, durationTicks,
                showPlayers, showCinematicPlayer, showNpcToOthers, closeLoop,
                loop, subtitleEntries);
    }
}