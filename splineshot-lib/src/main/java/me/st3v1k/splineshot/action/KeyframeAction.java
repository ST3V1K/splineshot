package me.st3v1k.splineshot.action;

import me.st3v1k.splineshot.subtitle.SubtitleEntry;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Objects;

/**
 * A side-effect payload attached to a {@link me.st3v1k.splineshot.keyframe.Keyframe}.
 * Executed by {@code CameraEngine} when the camera crosses that keyframe's boundary.
 *
 * <p>Three concrete types are provided:
 * <ul>
 *   <li>{@link CommandAction} — runs a console command with {@code {player}} substitution.</li>
 *   <li>{@link SoundAction} — plays a sound at the player's location.</li>
 *   <li>{@link TitleAction} — sends a title/subtitle using MiniMessage formatting.</li>
 * </ul>
 *
 * <p>Before any action executes, {@code CameraEngine} fires a cancellable
 * {@link me.st3v1k.splineshot.api.event.KeyframeActionEvent} so external plugins can
 * intercept or override any action without modifying cinematics files.
 */
public sealed interface KeyframeAction permits CommandAction, SoundAction, TitleAction {
    /** The YAML {@code type} string used to identify this action during serialization. */
    String typeName();

    Map<String, Object> toMap();

    @Nullable
    static KeyframeAction fromMap(Map<?, ?> map) {
        String type = Objects.requireNonNullElse((String) map.get("type"), "").toUpperCase();
        return switch (type) {
            case "COMMAND" -> new CommandAction(
                    (String) Objects.requireNonNullElse(map.get("command"), ""));
            case "SOUND" -> new SoundAction(
                    (String) Objects.requireNonNullElse(map.get("sound"), ""),
                    map.containsKey("volume") ? ((Number) map.get("volume")).floatValue() : 1.0f,
                    map.containsKey("pitch") ? ((Number) map.get("pitch")).floatValue() : 1.0f);
            case "TITLE" -> new TitleAction(
                    (String) Objects.requireNonNullElse(map.get("title"), ""),
                    (String) Objects.requireNonNullElse(map.get("subtitle"), ""),
                    (int) Objects.requireNonNullElse(map.get("fade-in"), SubtitleEntry.DEFAULT_FADE_IN),
                    (int) Objects.requireNonNullElse(map.get("stay"), SubtitleEntry.DEFAULT_STAY),
                    (int) Objects.requireNonNullElse(map.get("fade-out"), SubtitleEntry.DEFAULT_FADE_OUT));
            default -> null;
        };
    }
}
