package me.st3v1k.splineshot.path;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.st3v1k.splineshot.interpolation.Interpolator;
import me.st3v1k.splineshot.keyframe.Keyframe;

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
     * The phantom entries give algorithms like CatmullRom and Hermite the
     * neighbouring points they need to compute correct tangents at the seam,
     * so the first and last keyframes interpolate with the same quality as
     * every interior segment.  Use {@link #remapProgress(double)} to map a
     * [0, 1] progress value to the correct sub-range of this extended array.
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
            // [kf[n-1], kf[0], kf[1], ..., kf[n-1], kf[0], kf[1]]
            //   0         1      2    ...    n         n+1    n+2
            points = new double[n + 3][5];
            points[0] = raw[n - 1].clone();          // phantom pre
            for (int i = 0; i < n; i++) {
                points[i + 1] = raw[i].clone();
            }
            points[n + 1] = raw[0].clone();          // closing point (= start)
            points[n + 2] = raw[1 % n].clone();      // phantom post
        } else {
            points = raw;
        }

        // Unwrap yaw so every consecutive segment takes the shortest arc.
        // Idempotent on sequences that are already normalized.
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
     *
     * <p>For close-loop paths the data occupies indices 1..(n+1) inside an
     * (n+3)-element array.  The interpolators map {@code t} via
     * {@code scaled = t * (length − 1)}, so to land on index 1 at
     * {@code t=0} and index {@code n+1} at {@code t=1}:
     * <pre>
     *   scaled = 1 + t_original × n
     *   t_remapped = (1 + t_original × n) / (n + 2)
     * </pre>
     */
    public double remapProgress(double t) {
        if (!closeLoop || keyframes.size() < 2) return t;
        int n = keyframes.size();
        return (1.0 + t * n) / (n + 2.0);
    }
}