package me.st3v1k.splineshot.plugin.storage;

import me.st3v1k.splineshot.path.CameraPath;
import me.st3v1k.splineshot.plugin.SplineShotPlugin;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Level;

public class YamlCinematicStorage implements CinematicStorage {

    private final SplineShotPlugin plugin;
    private final File folder;
    private final Map<String, CameraPath> cache = new HashMap<>();

    public YamlCinematicStorage(SplineShotPlugin plugin) {
        this.plugin = plugin;
        String folderName = plugin.getConfig().getString("storage.folder", "cinematics");
        this.folder = new File(plugin.getDataFolder(), folderName);
        if (!folder.exists()) folder.mkdirs();
        reload();
    }

    @Override
    public Optional<CameraPath> load(String id) {
        return Optional.ofNullable(cache.get(id.toLowerCase()));
    }

    @Override
    public void save(String id, CameraPath path) {
        String key = id.toLowerCase();
        cache.put(key, path);

        File file = fileFor(key);
        YamlConfiguration config = new YamlConfiguration();
        CinematicSerializer.serialize(path, config);
        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to save cinematic: " + id, e);
        }
    }

    @Override
    public boolean delete(String id) {
        String key = id.toLowerCase();
        cache.remove(key);
        File file = fileFor(key);
        return file.exists() && file.delete();
    }

    @Override
    public Set<String> list() {
        return Collections.unmodifiableSet(cache.keySet());
    }

    @Override
    public void reload() {
        cache.clear();
        File[] files = folder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null) return;

        for (File file : files) {
            String id = file.getName().replace(".yml", "");
            YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
            try {
                cache.put(id, CinematicSerializer.deserialize(config));
            } catch (Exception e) {
                plugin.getLogger().log(Level.WARNING, "Failed to load cinematic: " + id, e);
            }
        }
        plugin.getLogger().info("Loaded " + cache.size() + " cinematic(s).");
    }

    private File fileFor(String id) {
        return new File(folder, id + ".yml");
    }
}
