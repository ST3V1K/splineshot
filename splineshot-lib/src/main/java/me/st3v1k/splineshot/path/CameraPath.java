package me.st3v1k.splineshot.path;

import me.st3v1k.splineshot.interpolation.Interpolator;
import me.st3v1k.splineshot.keyframe.Keyframe;

import java.util.List;

public class CameraPath {
    private final List<Keyframe> keyframes;
    private final Interpolator interpolator;
    private final long durationTicks;

    public CameraPath(List<Keyframe> keyframes, Interpolator interpolator, long durationTicks) {
        this.keyframes = keyframes;
        this.interpolator = interpolator;
        this.durationTicks = durationTicks;
    }

    public List<Keyframe> getKeyframes() {
        return keyframes;
    }

    public Interpolator getInterpolator() {
        return interpolator;
    }

    public long getDurationTicks() {
        return durationTicks;
    }
}
