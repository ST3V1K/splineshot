package me.st3v1k.splineshot.plugin.trigger;

import me.st3v1k.splineshot.plugin.SplineShotPlugin;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.List;
import java.util.logging.Level;

/**
 * Reads {@code triggers.yml} and registers the resulting {@link AbstractTrigger}s with the
 * {@link TriggerRegistryImpl}.
 *
 * <p>Called once on enable and again on {@code /ss reload}.  Only built-in triggers
 * (REGION_ENTER, BLOCK_INTERACT, COMMAND) are loaded from YAML; triggers registered
 * programmatically by external plugins are not touched during reload.
 */
public final class TriggerLoader {

    private final SplineShotPlugin plugin;

    public TriggerLoader(SplineShotPlugin plugin) {
        this.plugin = plugin;
    }

    /** Load (or reload) all triggers from triggers.yml. */
    public void load() {
        File file = new File(plugin.getDataFolder(), "triggers.yml");
        if (!file.exists()) {
            plugin.saveResource("triggers.yml", false);
        }

        // Unregister only built-in triggers (leave external ones intact)
        TriggerRegistryImpl registry = plugin.getTriggerRegistry();
        registry.unregisterAll();

        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = config.getConfigurationSection("triggers");
        if (root == null || root.getKeys(false).isEmpty()) {
            plugin.getLogger().info("No triggers configured in triggers.yml.");
            return;
        }

        int loaded = 0;
        for (String id : root.getKeys(false)) {
            ConfigurationSection sec = root.getConfigurationSection(id);
            if (sec == null) continue;
            try {
                AbstractTrigger trigger = buildTrigger(id, sec);
                if (trigger == null) continue;
                TriggerStateManager.load(plugin, id, trigger);
                registry.register(trigger);
                loaded++;
            } catch (Exception e) {
                plugin.getLogger().log(Level.WARNING,
                        "Failed to load trigger '" + id + "': " + e.getMessage(), e);
            }
        }
        plugin.getLogger().info("Loaded " + loaded + " trigger(s) from triggers.yml.");
    }

    private AbstractTrigger buildTrigger(String id, ConfigurationSection sec) {
        String type = sec.getString("type", "").toUpperCase();
        String cinematicId = sec.getString("cinematic", "");
        if (cinematicId.isBlank()) {
            plugin.getLogger().warning("Trigger '" + id + "' has no 'cinematic' — skipping.");
            return null;
        }

        // Common options
        int cooldown = sec.getInt("cooldown", 0);
        boolean once = sec.getBoolean("once", false);
        String permission = sec.getString("permission", "");
        boolean cancelIfPlaying = sec.getBoolean("cancel-if-playing", true);
        double speed = sec.getDouble("speed", 1.0);

        return switch (type) {
            case "REGION_ENTER" ->
                    buildRegionEnter(id, cinematicId, sec, cooldown, once, permission, cancelIfPlaying, speed);
            case "BLOCK_INTERACT" ->
                    buildBlockInteract(id, cinematicId, sec, cooldown, once, permission, cancelIfPlaying, speed);
            case "COMMAND" ->
                    new CommandTrigger(id, cinematicId, plugin, cooldown, once, permission, cancelIfPlaying, speed);
            default -> {
                plugin.getLogger().warning("Trigger '" + id + "' has unknown type '" + type + "' — skipping.");
                yield null;
            }
        };
    }

    private RegionEnterTrigger buildRegionEnter(String id, String cinematicId,
                                                ConfigurationSection sec,
                                                int cooldown, boolean once,
                                                String permission, boolean cancelIfPlaying,
                                                double speed) {
        String worldName = sec.getString("world", "");
        World world = requireWorld(id, worldName);

        List<Double> min = sec.getDoubleList("min");
        List<Double> max = sec.getDoubleList("max");
        if (min.size() < 3) throw new IllegalArgumentException("'min' must have 3 values [x, y, z]");
        if (max.size() < 3) throw new IllegalArgumentException("'max' must have 3 values [x, y, z]");

        return new RegionEnterTrigger(id, cinematicId, plugin, cooldown, once, permission, cancelIfPlaying,
                speed, world, min.get(0), min.get(1), min.get(2), max.get(0), max.get(1), max.get(2));
    }

    private BlockInteractTrigger buildBlockInteract(String id, String cinematicId,
                                                    ConfigurationSection sec,
                                                    int cooldown, boolean once,
                                                    String permission, boolean cancelIfPlaying,
                                                    double speed) {
        String worldName = sec.getString("world", "");
        World world = requireWorld(id, worldName);

        int x = sec.getInt("x");
        int y = sec.getInt("y");
        int z = sec.getInt("z");

        return new BlockInteractTrigger(id, cinematicId, plugin, cooldown, once, permission, cancelIfPlaying,
                speed, world, x, y, z);
    }

    private World requireWorld(String triggerId, String worldName) {
        if (worldName.isBlank())
            throw new IllegalArgumentException("'world' is required");
        World world = plugin.getServer().getWorld(worldName);
        if (world == null)
            throw new IllegalArgumentException("World '" + worldName + "' not found");
        return world;
    }
}
