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

    public boolean isFinished() {
        return elapsedTicks >= path.getDurationTicks();
    }

    @Override
    public double getProgress() {
        return (double) elapsedTicks / path.getDurationTicks();
    }
}