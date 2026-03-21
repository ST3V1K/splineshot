package me.st3v1k.splineshot.interpolation;

public class CatmullRomInterpolator implements Interpolator {

    @Override
    public double[] interpolate(double[][] points, double t) {
        if (points.length < 2) return points[0];

        double scaled = t * (points.length - 1);
        int i = (int) Math.floor(scaled);
        double local = scaled - i;

        if (i >= points.length - 1) return points[points.length - 1];

        // Clamp indices for phantom points at boundaries
        int p0 = Math.max(0, i - 1);
        int p1 = i;
        int p2 = Math.min(points.length - 1, i + 1);
        int p3 = Math.min(points.length - 1, i + 2);

        double t2 = local * local;
        double t3 = t2 * local;

        double[] result = new double[points[0].length];
        for (int j = 0; j < result.length; j++) {
            double v0 = points[p0][j];
            double v1 = points[p1][j];
            double v2 = points[p2][j];
            double v3 = points[p3][j];

            result[j] = 0.5 * (
                    (2 * v1) +
                            (-v0 + v2) * local +
                            (2 * v0 - 5 * v1 + 4 * v2 - v3) * t2 +
                            (-v0 + 3 * v1 - 3 * v2 + v3) * t3
            );
        }
        return result;
    }

    @Override
    public String getName() {
        return "CATMULL_ROM";
    }
}
