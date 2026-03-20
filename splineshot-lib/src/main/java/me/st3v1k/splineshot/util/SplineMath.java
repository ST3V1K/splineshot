package me.st3v1k.splineshot.util;

public final class SplineMath {

    private SplineMath() {
    }

    /** Linearly interpolate between a and b by t ∈ [0,1]. */
    public static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    /** Interpolate angle (degrees) taking the shortest path around the circle. */
    public static float lerpAngle(float a, float b, float t) {
        float diff = b - a;
        // Wrap to [-180, 180]
        while (diff > 180f) diff -= 360f;
        while (diff < -180f) diff += 360f;
        return a + diff * t;
    }

    /** Clamp value between min and max. */
    public static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    /** Map t ∈ [0,1] through a smooth cubic ease-in-out curve. */
    public static double smoothStep(double t) {
        t = clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** Map t ∈ [0,1] through a smoother quintic ease curve (Ken Perlin). */
    public static double smootherStep(double t) {
        t = clamp(t, 0, 1);
        return t * t * t * (t * (t * 6 - 15) + 10);
    }
}
