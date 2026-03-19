package me.st3v1k.splineshot.api;

import me.st3v1k.splineshot.api.cinematic.CinematicManager;

public final class SplineShotAPI {
    private static CinematicManager cinematicManager;

    private SplineShotAPI() {
    }

    public static CinematicManager getCinematicManager() {
        if (cinematicManager == null) throw new IllegalStateException("SplineShot is not loaded.");
        return cinematicManager;
    }

    public static void register(CinematicManager manager) {
        cinematicManager = manager;
    }
}
