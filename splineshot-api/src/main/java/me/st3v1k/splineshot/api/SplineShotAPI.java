package me.st3v1k.splineshot.api;

import me.st3v1k.splineshot.api.cinematic.CinematicManager;
import me.st3v1k.splineshot.api.trigger.TriggerRegistry;

public final class SplineShotAPI {
    private static CinematicManager cinematicManager;
    private static TriggerRegistry triggerRegistry;

    private SplineShotAPI() {
    }

    public static CinematicManager getCinematicManager() {
        if (cinematicManager == null) throw new IllegalStateException("SplineShot is not loaded.");
        return cinematicManager;
    }

    public static TriggerRegistry getTriggerRegistry() {
        if (triggerRegistry == null) throw new IllegalStateException("SplineShot is not loaded.");
        return triggerRegistry;
    }

    public static void register(CinematicManager manager) {
        cinematicManager = manager;
    }

    public static void registerTriggerRegistry(TriggerRegistry registry) {
        triggerRegistry = registry;
    }
}
