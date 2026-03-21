package me.st3v1k.splineshot.action;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Plays a sound at the watching player's location when the camera crosses this keyframe.
 *
 * <p>{@code sound} is a Minecraft namespaced resource key, e.g.
 * {@code "entity.experience_orb.pickup"} or {@code "minecraft:ui.toast.challenge_complete"}.
 */
public record SoundAction(String sound, float volume, float pitch) implements KeyframeAction {
    @Override
    public String typeName() {
        return "SOUND";
    }

    @Override
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("type", typeName());
        map.put("sound", sound());
        map.put("volume", (double) volume());
        map.put("pitch", (double) pitch());
        return map;
    }
}
