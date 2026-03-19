package me.st3v1k.splineshot.api.cinematic;

import me.st3v1k.splineshot.path.CameraPath;

public interface ActiveCinematic {
    CameraPath getPath();

    long getElapsedTicks();

    double getProgress();
}
