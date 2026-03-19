package me.st3v1k.splineshot.api.cinematic;

import org.bukkit.entity.Player;

import java.util.Optional;
import java.util.UUID;

public interface CinematicManager {
    void play(Player player, String cinematicId);

    void stop(Player player);

    boolean isPlaying(Player player);

    Optional<ActiveCinematic> getActive(UUID playerUuid);
}
