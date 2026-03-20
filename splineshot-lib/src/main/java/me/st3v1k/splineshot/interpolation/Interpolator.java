package me.st3v1k.splineshot.interpolation;

public interface Interpolator {
    double[] interpolate(double[][] points, double t);

    static Interpolator fromName(String name) {
        return switch (name.toUpperCase()) {
            case "BEZIER" -> new BezierInterpolator();
            case "HERMITE" -> new HermiteInterpolator();
            case "LINEAR" -> new LinearInterpolator();
            case "CATMULL_ROM" -> new CatmullRomInterpolator();
            default -> throw new IllegalArgumentException("Unknown interpolation: " + name);
        };
    }
}
