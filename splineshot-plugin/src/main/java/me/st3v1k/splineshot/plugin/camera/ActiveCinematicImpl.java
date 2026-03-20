package me.st3v1k.splineshot.plugin.camera;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.st3v1k.splineshot.api.cinematic.ActiveCinematic;
import me.st3v1k.splineshot.path.CameraPath;
import org.bukkit.entity.Player;

@RequiredArgsConstructor
public class ActiveCinematicImpl implements ActiveCinematic {

    @Getter
    private final Player player;
    @Getter
    private final CameraPath path;
    @Getter
    private long elapsedTicks = 0;

    public void tick() {
        elapsedTicks++;
    }

    /** Resets progress to zero so CameraEngine can restart the cinematic for looping. */
    public void resetForLoop() {
        elapsedTicks = 0;
    }

    public boolean isFinished() {
        return elapsedTicks >= path.getDurationTicks();
    }

    @Override
    public double getProgress() {
        return (double) elapsedTicks / path.getDurationTicks();
    }
}