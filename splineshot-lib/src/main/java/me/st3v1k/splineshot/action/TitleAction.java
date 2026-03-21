package me.st3v1k.splineshot.action;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Sends a title + subtitle to the watching player using MiniMessage formatting.
 *
 * <p>Either {@code title} or {@code subtitle} may be empty — pass {@code ""} to suppress
 * that line. Both support the full MiniMessage tag set including gradients and hover events.
 *
 * <p>Timing is in ticks: fade-in, stay, fade-out (20 ticks = 1 second).
 */
public record TitleAction(
        String title,
        String subtitle,
        int fadeIn,
        int stay,
        int fadeOut
) implements KeyframeAction {
    @Override
    public String typeName() {
        return "TITLE";
    }

    @Override
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("type", typeName());
        map.put("title", title());
        map.put("subtitle", subtitle());
        map.put("fade-in", fadeIn());
        map.put("stay", stay());
        map.put("fade-out", fadeOut());
        return map;
    }
}
