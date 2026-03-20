package me.st3v1k.splineshot.keyframe;

import me.st3v1k.splineshot.easing.EasingFunction;
import me.st3v1k.splineshot.interpolation.Interpolator;

/**
 * A single camera position/orientation sample on a {@code CameraPath}.
 *
 * <p>All per-keyframe overrides are nullable: {@code null} means "inherit from the
 * path-level setting". When the camera enters this keyframe's segment the non-null
 * values are applied.
 *
 * <p>{@code tickOffset} — absolute tick from cinematic start at which the camera reaches
 * this keyframe. Non-zero values beyond kf[0] activate custom per-segment timing.
 *
 * <p>{@code interpolation} — overrides the path-level algorithm for the segment
 * <em>from this keyframe to the next</em>.
 *
 * <p>{@code easing} — speed profile for the segment leaving this keyframe.
 * Controls how fast the camera accelerates/decelerates through the segment without
 * changing the spline shape. {@code null} is equivalent to {@link EasingFunction#NONE}.
 */
public record Keyframe(
        double x, double y, double z,
        float yaw, float pitch,
        long tickOffset,
        Interpolator interpolation,     // null = inherit from CameraPath
        EasingFunction easing,          // null = NONE (constant speed)
        Boolean showPlayers,            // null = inherit from CameraPath
        Boolean showCinematicPlayer     // null = inherit from CameraPath
) {
    /**
     * Convenience constructor — all per-keyframe overrides inherit from the path.
     * Keeps every existing call-site working without changes.
     */
    public Keyframe(double x, double y, double z, float yaw, float pitch, long tickOffset) {
        this(x, y, z, yaw, pitch, tickOffset, null, null, null, null);
    }

    /** Returns the effective easing function, defaulting to {@link EasingFunction#NONE}. */
    public EasingFunction effectiveEasing() {
        return easing != null ? easing : EasingFunction.NONE;
    }
}
