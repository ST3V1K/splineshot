package me.st3v1k.splineshot.plugin.camera;

import lombok.Getter;
import me.st3v1k.splineshot.api.cinematic.ActiveCinematic;
import me.st3v1k.splineshot.path.CameraPath;
import org.bukkit.entity.Player;

public class ActiveCinematicImpl implements ActiveCinematic {

    @Getter
    private final Player player;
    @Getter
    private final CameraPath path;
    @Getter
    private final double speedMultiplier;

    /**
     * Elapsed time in fractional ticks. Incremented by {@code speedMultiplier} each server tick.
     * Fractional values arise when the multiplier is not 1.0 (e.g. 0.5× increments by 0.5/tick).
     */
    private double elapsedTime = 0.0;

    public ActiveCinematicImpl(Player player, CameraPath path) {
        this(player, path, 1.0);
    }

    public ActiveCinematicImpl(Player player, CameraPath path, double speedMultiplier) {
        this.player = player;
        this.path = path;
        this.speedMultiplier = Math.max(0.01, speedMultiplier); // guard against zero/negative
    }

    public void tick() {
        elapsedTime += speedMultiplier;
    }

    /** Resets progress to zero so CameraEngine can restart the cinematic for looping. */
    public void resetForLoop() {
        elapsedTime = 0.0;
    }

    /** Elapsed time as a fractional tick count. Use this for all time-based calculations. */
    public double getElapsedTime() {
        return elapsedTime;
    }

    /** Elapsed ticks truncated to long — kept for {@link ActiveCinematic} API compatibility. */
    @Override
    public long getElapsedTicks() {
        return (long) elapsedTime;
    }

    public boolean isFinished() {
        return elapsedTime >= path.getDurationTicks();
    }

    @Override
    public double getProgress() {
        return elapsedTime / path.getDurationTicks();
    }
}
