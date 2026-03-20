package me.st3v1k.splineshot.api.trigger;

import java.util.Optional;
import java.util.Set;

/**
 * Manages the lifecycle of {@link CinematicTrigger}s.
 *
 * <p>Obtain the registry via {@link me.st3v1k.splineshot.api.SplineShotAPI#getTriggerRegistry()}.
 *
 * <p>Built-in triggers (REGION_ENTER, BLOCK_INTERACT, COMMAND) are loaded from
 * {@code triggers.yml} on enable and on {@code /ss reload}. External plugins can register
 * their own triggers at any time; they survive reloads unless explicitly unregistered.
 */
public interface TriggerRegistry {

    /**
     * Register a trigger. If a trigger with the same ID already exists it is first unregistered.
     * Calls {@link CinematicTrigger#register(org.bukkit.plugin.Plugin)} before adding.
     */
    void register(CinematicTrigger trigger);

    /**
     * Unregister and remove the trigger with the given ID.
     * Calls {@link CinematicTrigger#unregister()} if found.
     */
    void unregister(String id);

    /** Returns the trigger with the given ID, or empty if not registered. */
    Optional<CinematicTrigger> get(String id);

    /** Returns an immutable snapshot of all currently registered trigger IDs. */
    Set<String> ids();

    /**
     * Unregister and remove all triggers.
     * Called internally on reload and plugin disable.
     */
    void unregisterAll();
}
