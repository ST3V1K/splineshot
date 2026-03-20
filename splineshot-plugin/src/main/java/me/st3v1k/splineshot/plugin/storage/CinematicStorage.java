package me.st3v1k.splineshot.plugin.storage;

import me.st3v1k.splineshot.path.CameraPath;

import java.util.Optional;
import java.util.Set;

public interface CinematicStorage {
    /** Load a cinematic by id. Empty if not found. */
    Optional<CameraPath> load(String id);

    /** Persist a cinematic under the given id. */
    void save(String id, CameraPath path);

    /** Delete a cinematic. Returns true if it existed. */
    boolean delete(String id);

    /** List all known cinematic ids. */
    Set<String> list();

    /** Reload all cinematics from disk (for /reload support). */
    void reload();
}
