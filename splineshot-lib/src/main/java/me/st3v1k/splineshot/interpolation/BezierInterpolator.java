package me.st3v1k.splineshot.interpolation;

public class BezierInterpolator implements Interpolator {

    @Override
    public double[] interpolate(double[][] points, double t) {
        if (points.length == 0) throw new IllegalArgumentException("Need at least one point");
        if (points.length == 1) return points[0];

        // De Casteljau's algorithm
        double[][] working = new double[points.length][];
        for (int i = 0; i < points.length; i++) {
            working[i] = points[i].clone();
        }

        for (int step = 1; step < points.length; step++) {
            for (int i = 0; i < points.length - step; i++) {
                for (int j = 0; j < working[0].length; j++) {
                    working[i][j] = (1 - t) * working[i][j] + t * working[i + 1][j];
                }
            }
        }
        return working[0];
    }

    @Override
    public String getName() {
        return "BEZIER";
    }
}
