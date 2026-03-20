package me.st3v1k.splineshot.api.cinematic;

import org.bukkit.entity.Player;

import java.util.Optional;
import java.util.UUID;

public interface CinematicManager {
    void play(Player player, String cinematicId);

    /**
     * Play a cinematic at a custom speed multiplier.
     *
     * @param speedMultiplier {@code 1.0} = normal speed, {@code 2.0} = twice as fast,
     *                        {@code 0.5} = half speed. Must be > 0.
     */
    void play(Player player, String cinematicId, double speedMultiplier);

    void stop(Player player);

    boolean isPlaying(Player player);

    Optional<ActiveCinematic> getActive(UUID playerUuid);
}
