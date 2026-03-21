package me.st3v1k.splineshot.path;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.st3v1k.splineshot.easing.EasingFunction;
import me.st3v1k.splineshot.interpolation.Interpolator;
import me.st3v1k.splineshot.keyframe.Keyframe;
import me.st3v1k.splineshot.subtitle.SubtitleEntry;

import java.util.List;

@Getter
@RequiredArgsConstructor
public class CameraPath {
    private final List<Keyframe> keyframes;
    private final Interpolator interpolator;
    private final long durationTicks;
    /** Whether other players are visible during this cinematic. Overrides showCinematicPlayer. */
    private final boolean showPlayers;
    /** Whether a fake NPC of the cinematic player is shown. Only applies if showPlayers is true. */
    private final boolean showCinematicPlayer;
    /**
     * Whether the fake NPC representing the cinematic player is also visible to other online players.
     * When false (default) only the viewer sees their own NPC body; other players see the real
     * player entity disappear into spectator mode as normal.
     */
    private final boolean showNpcToOthers;
    /**
     * When true the runtime points array has the first keyframe appended as an
     * extra last point, so the spline curves smoothly back to the start position.
     * The stored keyframe list is never modified.
     */
    private final boolean closeLoop;
    /**
     * When true the cinematic restarts from the beginning instead of ending.
     * Works independently of closeLoop; combine both for a seamless loop.
     */
    private final boolean loop;
    /**
     * Timed subtitle track. Entries are stored sorted by tick in ascending order.
     * {@code CameraEngine} walks this list and fires each entry once per playback.
     */
    private final List<SubtitleEntry> subtitles;

    // ── Point matrix ─────────────────────────────────────────────────────────────

    /**
     * Builds the interpolation-ready point matrix for this path.
     *
     * <p>For open paths this is a straightforward [n × 5] array of
     * {x, y, z, yaw, pitch} with yaw unwrapped so every consecutive pair
     * takes the shortest-arc rotation.
     *
     * <p>For {@code closeLoop} paths the array is extended to [(n+3) × 5]:
     * <pre>
     *   index  0      : copy of kf[n-1]   ← phantom "before start" for tangents
     *   index  1..n   : kf[0] … kf[n-1]  ← real keyframes
     *   index  n+1    : copy of kf[0]     ← closing point back at start
     *   index  n+2    : copy of kf[1]     ← phantom "after end" for tangents
     * </pre>
     */
    public double[][] buildPoints() {
        int n = keyframes.size();
        double[][] raw = new double[n][5];
        for (int i = 0; i < n; i++) {
            Keyframe kf = keyframes.get(i);
            raw[i] = new double[]{kf.x(), kf.y(), kf.z(), kf.yaw(), kf.pitch()};
        }

        double[][] points;
        if (closeLoop && n >= 2) {
            points = new double[n + 3][5];
            points[0] = raw[n - 1].clone();
            for (int i = 0; i < n; i++) {
                points[i + 1] = raw[i].clone();
            }
            points[n + 1] = raw[0].clone();
            points[n + 2] = raw[1 % n].clone();
        } else {
            points = raw;
        }

        // Unwrap yaw so every consecutive segment takes the shortest arc.
        for (int i = 1; i < points.length; i++) {
            double delta = points[i][3] - points[i - 1][3];
            while (delta > 180.0) delta -= 360.0;
            while (delta < -180.0) delta += 360.0;
            points[i][3] = points[i - 1][3] + delta;
        }

        return points;
    }

    /**
     * Maps a progress value {@code t ∈ [0, 1]} to the sub-range of the
     * extended array produced by {@link #buildPoints()}.
     *
     * <p>For open paths this is the identity ({@code return t}).
     * For close-loop paths: {@code (1 + t × n) / (n + 2)}.
     */
    public double remapProgress(double t) {
        if (!closeLoop || keyframes.size() < 2) return t;
        int n = keyframes.size();
        return (1.0 + t * n) / (n + 2.0);
    }

    // ── Per-segment interpolation ─────────────────────────────────────────────────

    /**
     * Returns {@code true} if any keyframe has a non-null {@code interpolation} override,
     * meaning per-segment interpolation is active.
     */
    public boolean hasCustomInterpolators() {
        return keyframes.stream().anyMatch(kf -> kf.interpolation() != null);
    }

    /**
     * Evaluates the path at {@code t ∈ [0, 1]}, using per-keyframe interpolation
     * overrides when set.
     *
     * <p>When no keyframe has an {@code interpolation} override this is equivalent to
     * {@code path.getInterpolator().interpolate(points, remapProgress(t))} — zero
     * overhead compared to before.
     *
     * <p>When overrides are present the method:
     * <ol>
     *   <li>Determines which segment {@code t} falls in.</li>
     *   <li>Selects the segment's interpolator ({@code kf[i].interpolation ?? path.interpolator}).</li>
     *   <li>Extracts a 4-point neighbourhood from {@code points} so CatmullRom/Hermite
     *       still receive proper tangent context.</li>
     *   <li>Remaps the local segment progress to {@code (1 + localT) / 3} so the
     *       interpolator evaluates the middle segment of the 4-point sub-array.</li>
     * </ol>
     */
    public double[] segmentInterpolate(double t, double[][] points) {
        if (!hasCustomInterpolators()) {
            return interpolator.interpolate(points, remapProgress(t));
        }

        int n = keyframes.size();
        if (n < 2) return interpolator.interpolate(points, remapProgress(t));

        int numSegments = closeLoop ? n : n - 1;
        double scaled = t * numSegments;
        int segIdx = Math.min((int) Math.floor(scaled), numSegments - 1);
        double localT = scaled - segIdx;

        Interpolator segInterp = keyframes.get(segIdx).interpolation() != null
                ? keyframes.get(segIdx).interpolation()
                : interpolator;

        // In the extended close-loop array the real data starts at index 1 (phantom pre at 0).
        int dataOffset = (closeLoop && n >= 2) ? 1 : 0;
        int p1 = dataOffset + segIdx;
        int p2 = p1 + 1;
        int p0 = Math.max(0, p1 - 1);
        int p3 = Math.min(points.length - 1, p1 + 2);

        double[][] neighborhood = {points[p0], points[p1], points[p2], points[p3]};
        // Remap so the interpolator evaluates the middle segment [index 1→2] of the 4-point array.
        double remapped = (1.0 + localT) / 3.0;
        return segInterp.interpolate(neighborhood, remapped);
    }

    // ── Custom timing + easing ────────────────────────────────────────────────────

    /**
     * Returns {@code true} if any keyframe beyond the first has a non-zero
     * {@code tickOffset}, enabling per-segment speed control via {@link #tickToT}.
     */
    public boolean hasCustomTiming() {
        return keyframes.stream().skip(1).anyMatch(kf -> kf.tickOffset() > 0);
    }

    /**
     * Returns {@code true} if any keyframe has an explicit {@link EasingFunction} set.
     */
    public boolean hasCustomEasing() {
        return keyframes.stream().anyMatch(kf -> kf.easing() != null);
    }

    /**
     * Maps {@code elapsedTime} (in ticks, may be fractional due to speed multiplier) to
     * an interpolation-space {@code t ∈ [0, 1]}.
     *
     * <p>Per-segment easing is applied to the local progress within each segment before
     * combining into the global {@code t}. This controls the speed profile along the spline
     * without changing its geometric shape.
     *
     * <p>With uniform timing and no easing this reduces to {@code elapsedTime / durationTicks}.
     */
    public double tickToT(double elapsedTime) {
        int n = keyframes.size();
        if (n < 2) return 0.0;

        // Fast path: no custom timing, no easing
        if (!hasCustomTiming() && !hasCustomEasing()) {
            return Math.min(1.0, elapsedTime / durationTicks);
        }

        int numSegments = closeLoop ? n : n - 1;
        double T = Math.min(Math.max(elapsedTime, 0), durationTicks);

        for (int i = 0; i < numSegments; i++) {
            double segStart, segEnd;
            if (hasCustomTiming()) {
                segStart = keyframes.get(i).tickOffset();
                int nextIdx = i + 1;
                segEnd = (nextIdx < n && keyframes.get(nextIdx).tickOffset() > 0)
                        ? keyframes.get(nextIdx).tickOffset()
                        : durationTicks;
            } else {
                // Uniform segment distribution
                segStart = (double) durationTicks * i / numSegments;
                segEnd = (double) durationTicks * (i + 1) / numSegments;
            }

            if (T <= segEnd || i == numSegments - 1) {
                double localT = segEnd > segStart
                        ? (T - segStart) / (segEnd - segStart)
                        : 1.0;
                localT = Math.min(1.0, Math.max(0.0, localT));

                // Apply per-segment easing — shapes the speed profile within this segment
                EasingFunction ef = keyframes.get(i).effectiveEasing();
                localT = ef.apply(localT);

                return (i + localT) / numSegments;
            }
        }
        return 1.0;
    }

    /**
     * Returns the index of the most recently entered keyframe for the given elapsed time.
     * Used by {@code CameraEngine} to detect segment boundary crossings.
     *
     * @param elapsedTime elapsed ticks (fractional due to speed multiplier)
     */
    public int currentKeyframeIndex(double elapsedTime) {
        int n = keyframes.size();
        if (n == 0) return 0;
        if (!hasCustomTiming()) {
            int numSegments = closeLoop ? n : Math.max(1, n - 1);
            double progress = Math.min(1.0, elapsedTime / durationTicks);
            return Math.min(n - 1, (int) (progress * numSegments));
        }
        for (int i = n - 1; i >= 0; i--) {
            if (keyframes.get(i).tickOffset() <= elapsedTime) return i;
        }
        return 0;
    }
}