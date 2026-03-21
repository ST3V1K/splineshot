package me.st3v1k.splineshot.interpolation;

public interface Interpolator {
    double[] interpolate(double[][] points, double t);

    String getName();

    static Interpolator fromName(String name) {
        return switch (name.toUpperCase()) {
            case "BEZIER" -> new BezierInterpolator();
            case "CATMULL_ROM" -> new CatmullRomInterpolator();
            case "HERMITE" -> new HermiteInterpolator();
            case "LINEAR" -> new LinearInterpolator();
            default -> throw new IllegalStateException("Unknown interpolator name " + name.toUpperCase());
        };
    }
}
