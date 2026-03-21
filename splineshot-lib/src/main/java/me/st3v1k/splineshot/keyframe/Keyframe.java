package me.st3v1k.splineshot.keyframe;

import me.st3v1k.splineshot.action.KeyframeAction;
import me.st3v1k.splineshot.easing.EasingFunction;
import me.st3v1k.splineshot.interpolation.Interpolator;

import java.util.List;

/**
 * A single camera position/orientation sample on a {@code CameraPath}.
 *
 * <p>Nullable overrides ({@code interpolation}, {@code easing}, {@code showPlayers},
 * {@code showCinematicPlayer}) mean {@code null} = "inherit from path-level setting".
 *
 * <p>{@code actions} is a list of side-effects that fire when the camera enters this
 * keyframe's segment. An empty list means no actions (never null).
 */
public record Keyframe(
        double x, double y, double z,
        float yaw, float pitch,
        long tickOffset,
        Interpolator interpolation,     // null = inherit from CameraPath
        EasingFunction easing,          // null = NONE (constant speed)
        Boolean showPlayers,            // null = inherit from CameraPath
        Boolean showCinematicPlayer,    // null = inherit from CameraPath
        List<KeyframeAction> actions    // never null, empty = no actions
) {
    /** Compact constructor — normalise so actions is always non-null. */
    public Keyframe {
        actions = actions != null ? List.copyOf(actions) : List.of();
    }

    /**
     * Convenience constructor — all per-keyframe overrides inherit, no actions.
     * Keeps every existing 6-arg call-site working without changes.
     */
    public Keyframe(double x, double y, double z, float yaw, float pitch, long tickOffset) {
        this(x, y, z, yaw, pitch, tickOffset, null, null, null, null, List.of());
    }

    /** Returns the effective easing function, defaulting to {@link EasingFunction#NONE}. */
    public EasingFunction effectiveEasing() {
        return easing != null ? easing : EasingFunction.NONE;
    }
}
