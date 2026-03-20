package me.st3v1k.splineshot.keyframe;

import me.st3v1k.splineshot.interpolation.Interpolator;

/**
 * A single camera position/orientation sample on a {@code CameraPath}.
 *
 * <p>All three per-keyframe overrides are {@link Boolean}/{@link Interpolator} boxes so
 * that {@code null} means "inherit from the path-level setting".  When the camera enters
 * this keyframe's segment the non-null values are applied.
 *
 * <p>{@code tickOffset} is the absolute tick (from cinematic start) at which the camera
 * reaches this keyframe.  If any keyframe beyond the first has a non-zero value, custom
 * per-segment timing activates in {@link me.st3v1k.splineshot.path.CameraPath#tickToT}.
 *
 * <p>{@code interpolation} overrides the path-level algorithm for the segment
 * <em>from this keyframe to the next</em>.
 */
public record Keyframe(
        double x, double y, double z,
        float yaw, float pitch,
        long tickOffset,
        Interpolator interpolation,     // null = inherit from CameraPath
        Boolean showPlayers,            // null = inherit from CameraPath
        Boolean showCinematicPlayer     // null = inherit from CameraPath
) {
    /**
     * Convenience constructor — all per-keyframe overrides inherit from the path.
     * Keeps every existing call-site working without changes.
     */
    public Keyframe(double x, double y, double z, float yaw, float pitch, long tickOffset) {
        this(x, y, z, yaw, pitch, tickOffset, null, null, null);
    }
}