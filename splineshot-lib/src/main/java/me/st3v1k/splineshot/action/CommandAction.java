package me.st3v1k.splineshot.action;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Runs a command as the console when the camera crosses this keyframe.
 *
 * <p>{@code {player}} in the command string is replaced with the watching player's name.
 * Example: {@code "say {player} has reached the checkpoint!"}
 */
public record CommandAction(String command) implements KeyframeAction {
    @Override
    public String typeName() {
        return "COMMAND";
    }

    @Override
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("type", typeName());
        map.put("command", command());
        return map;
    }
}
