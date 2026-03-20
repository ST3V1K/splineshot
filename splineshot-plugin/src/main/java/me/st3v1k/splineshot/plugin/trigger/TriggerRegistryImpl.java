package me.st3v1k.splineshot.plugin.trigger;

import me.st3v1k.splineshot.api.trigger.CinematicTrigger;
import me.st3v1k.splineshot.api.trigger.TriggerRegistry;
import me.st3v1k.splineshot.plugin.SplineShotPlugin;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Manages the lifecycle of all registered {@link CinematicTrigger}s.
 *
 * <p>Uses a {@link LinkedHashMap} to preserve insertion order so that
 * {@code /ss triggers} lists in the same order triggers were loaded.
 */
public class TriggerRegistryImpl implements TriggerRegistry {

    private final SplineShotPlugin plugin;
    private final Map<String, CinematicTrigger> triggers = new LinkedHashMap<>();

    public TriggerRegistryImpl(SplineShotPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void register(CinematicTrigger trigger) {
        // Unregister existing one with same ID so listeners don't double-up
        unregister(trigger.getId());
        triggers.put(trigger.getId(), trigger);
        trigger.register(plugin);
        plugin.debug("Registered trigger: " + trigger.getId()
                + " → " + trigger.getCinematicId());
    }

    @Override
    public void unregister(String id) {
        CinematicTrigger existing = triggers.remove(id);
        if (existing != null) {
            existing.unregister();
            plugin.debug("Unregistered trigger: " + id);
        }
    }

    @Override
    public Optional<CinematicTrigger> get(String id) {
        return Optional.ofNullable(triggers.get(id));
    }

    @Override
    public Set<String> ids() {
        return Set.copyOf(triggers.keySet());
    }

    @Override
    public void unregisterAll() {
        triggers.values().forEach(CinematicTrigger::unregister);
        triggers.clear();
    }
}
