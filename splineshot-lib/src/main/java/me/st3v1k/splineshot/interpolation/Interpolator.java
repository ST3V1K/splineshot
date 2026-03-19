package me.st3v1k.splineshot.interpolation;

public interface Interpolator {
    double[] interpolate(double[][] points, double t);
}
