package me.st3v1k.splineshot.plugin.trigger;

import me.st3v1k.splineshot.plugin.SplineShotPlugin;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Persists per-trigger, per-player "once-fired" state to {@code trigger-state.yml}.
 *
 * <p>Cooldowns are intentionally <em>not</em> persisted (they are in-memory only and
 * expire naturally). Only the "once" flag needs disk storage since it must survive restarts.
 */
public final class TriggerStateManager {

    private TriggerStateManager() {
    }

    private static File stateFile(SplineShotPlugin plugin) {
        return new File(plugin.getDataFolder(), "trigger-state.yml");
    }

    /**
     * Loads once-fired UUIDs for {@code triggerId} from disk and injects them into
     * {@code trigger} via {@link AbstractTrigger#loadFiredOnce}.
     * Called once per trigger at load time.
     */
    public static void load(SplineShotPlugin plugin, String triggerId, AbstractTrigger trigger) {
        File file = stateFile(plugin);
        if (!file.exists()) return;

        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        List<String> raw = cfg.getStringList(triggerId + ".fired-once");

        Set<UUID> uuids = new HashSet<>();
        for (String s : raw) {
            try {
                uuids.add(UUID.fromString(s));
            } catch (IllegalArgumentException ignored) {
                plugin.getLogger().warning("Invalid UUID in trigger-state.yml for trigger '"
                        + triggerId + "': " + s);
            }
        }
        trigger.loadFiredOnce(uuids);
    }

    /**
     * Saves the once-fired UUIDs for a single trigger to disk.
     * Called immediately when a player fires an {@code once=true} trigger so state is
     * not lost even if the server crashes before a clean shutdown.
     */
    public static void save(SplineShotPlugin plugin, String triggerId, AbstractTrigger trigger) {
        File file = stateFile(plugin);

        // Load existing file so we don't overwrite state for other triggers
        YamlConfiguration cfg = file.exists()
                ? YamlConfiguration.loadConfiguration(file)
                : new YamlConfiguration();

        cfg.set(triggerId + ".fired-once",
                trigger.getFiredOnce().stream().map(UUID::toString).toList());

        try {
            cfg.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE,
                    "Failed to save trigger state for '" + triggerId + "'", e);
        }
    }
}
