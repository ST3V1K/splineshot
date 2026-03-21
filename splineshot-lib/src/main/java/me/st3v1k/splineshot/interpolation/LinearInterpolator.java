package me.st3v1k.splineshot.interpolation;

public class LinearInterpolator implements Interpolator {

    @Override
    public double[] interpolate(double[][] points, double t) {
        if (points.length < 2) return points[0];

        double scaled = t * (points.length - 1);
        int i = (int) Math.floor(scaled);
        double local = scaled - i;

        if (i >= points.length - 1) return points[points.length - 1];

        double[] a = points[i];
        double[] b = points[i + 1];
        double[] result = new double[a.length];
        for (int j = 0; j < a.length; j++) {
            result[j] = a[j] + (b[j] - a[j]) * local;
        }
        return result;
    }

    @Override
    public String getName() {
        return "LINEAR";
    }
}
