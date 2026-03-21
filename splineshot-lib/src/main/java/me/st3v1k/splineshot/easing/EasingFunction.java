package me.st3v1k.splineshot.easing;

import me.st3v1k.splineshot.util.SplineMath;

/**
 * Speed-profile easing functions applied per segment of a {@link me.st3v1k.splineshot.path.CameraPath}.
 *
 * <p>Easing is set on a {@link me.st3v1k.splineshot.keyframe.Keyframe} and controls how fast the
 * camera accelerates/decelerates through the segment that <em>leaves</em> that keyframe.
 * It operates on the normalised local time {@code t ∈ [0, 1]} within the segment before
 * the position is evaluated — so the spline shape is unchanged; only the speed profile
 * along it varies.
 *
 * <ul>
 *   <li>{@link #NONE} — constant speed (default, equivalent to no easing).</li>
 *   <li>{@link #EASE_IN} — slow start, fast finish (cubic).</li>
 *   <li>{@link #EASE_OUT} — fast start, slow finish (cubic).</li>
 *   <li>{@link #EASE_IN_OUT} — slow at both ends, fast in the middle (cubic smoothstep).</li>
 *   <li>{@link #EASE_IN_OUT_SMOOTH} — same as EASE_IN_OUT but smoother (quintic, Ken Perlin).</li>
 * </ul>
 */
public enum EasingFunction {

    /** No easing — constant speed. */
    NONE {
        @Override
        public double apply(double t) {
            return t;
        }
    },

    /** Starts slow, finishes fast. Cubic: t³. */
    EASE_IN {
        @Override
        public double apply(double t) {
            t = SplineMath.clamp(t, 0, 1);
            return t * t * t;
        }
    },

    /** Starts fast, finishes slow. Cubic: 1 − (1−t)³. */
    EASE_OUT {
        @Override
        public double apply(double t) {
            t = SplineMath.clamp(t, 0, 1);
            double inv = 1.0 - t;
            return 1.0 - inv * inv * inv;
        }
    },

    /** Slow at both ends, fast in the middle. Cubic smoothstep: 3t² − 2t³. */
    EASE_IN_OUT {
        @Override
        public double apply(double t) {
            return SplineMath.smoothStep(t);
        }
    },

    /** Smoother version of EASE_IN_OUT. Quintic (Ken Perlin): 6t⁵ − 15t⁴ + 10t³. */
    EASE_IN_OUT_SMOOTH {
        @Override
        public double apply(double t) {
            return SplineMath.smootherStep(t);
        }
    };

    /**
     * Applies this easing function to a normalised time value {@code t ∈ [0, 1]}.
     * Input is clamped to {@code [0, 1]} before evaluation.
     */
    public abstract double apply(double t);

    public static EasingFunction fromName(String name) {
        try {
            return EasingFunction.valueOf(name.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown easing function: " + name +
                    ". Valid values: NONE, EASE_IN, EASE_OUT, EASE_IN_OUT, EASE_IN_OUT_SMOOTH");
        }
    }
}
