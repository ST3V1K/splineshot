package me.st3v1k.splineshot.interpolation;

public class HermiteInterpolator implements Interpolator {

    private final double tension;
    private final double bias;

    public HermiteInterpolator(double tension, double bias) {
        this.tension = tension;
        this.bias = bias;
    }

    public HermiteInterpolator() {
        this(0.0, 0.0);
    }

    @Override
    public double[] interpolate(double[][] points, double t) {
        if (points.length < 2) return points[0];

        double scaled = t * (points.length - 1);
        int i = (int) Math.floor(scaled);
        double local = scaled - i;

        if (i >= points.length - 1) return points[points.length - 1];

        int p0 = Math.max(0, i - 1);
        int p1 = i;
        int p2 = Math.min(points.length - 1, i + 1);
        int p3 = Math.min(points.length - 1, i + 2);

        double t2 = local * local;
        double t3 = t2 * local;

        double h1 = 2 * t3 - 3 * t2 + 1;
        double h2 = -2 * t3 + 3 * t2;
        double h3 = t3 - 2 * t2 + local;
        double h4 = t3 - t2;

        double[] result = new double[points[0].length];
        for (int j = 0; j < result.length; j++) {
            double v0 = points[p0][j];
            double v1 = points[p1][j];
            double v2 = points[p2][j];
            double v3 = points[p3][j];

            double m1 = ((v1 - v0) * (1 + bias) * (1 - tension) / 2)
                    + ((v2 - v1) * (1 - bias) * (1 - tension) / 2);
            double m2 = ((v2 - v1) * (1 + bias) * (1 - tension) / 2)
                    + ((v3 - v2) * (1 - bias) * (1 - tension) / 2);

            result[j] = h1 * v1 + h2 * v2 + h3 * m1 + h4 * m2;
        }
        return result;
    }

    @Override
    public String getName() {
        return "HERMITE";
    }
}
