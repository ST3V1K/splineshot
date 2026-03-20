package me.st3v1k.splineshot.api.builder;

import me.st3v1k.splineshot.interpolation.Interpolator;
import me.st3v1k.splineshot.keyframe.Keyframe;
import me.st3v1k.splineshot.path.CameraPath;

import java.util.ArrayList;
import java.util.List;

public class CinematicBuilder {
    private final List<Keyframe> keyframes = new ArrayList<>();
    private Interpolator interpolator;
    private long durationTicks = 100L;
    private boolean showPlayers = true;
    private boolean showCinematicPlayer = true;
    private boolean showNpcToOthers = false;
    private boolean closeLoop = false;
    private boolean loop = false;

    public CinematicBuilder addKeyframe(Keyframe keyframe) {
        keyframes.add(keyframe);
        return this;
    }

    public CinematicBuilder interpolator(Interpolator interpolator) {
        this.interpolator = interpolator;
        return this;
    }

    public CinematicBuilder duration(long ticks) {
        this.durationTicks = ticks;
        return this;
    }

    public CinematicBuilder showPlayers(boolean showPlayers) {
        this.showPlayers = showPlayers;
        return this;
    }

    public CinematicBuilder showCinematicPlayer(boolean showCinematicPlayer) {
        this.showCinematicPlayer = showCinematicPlayer;
        return this;
    }

    /** Whether the NPC body is also shown to other online players, not just the viewer. */
    public CinematicBuilder showNpcToOthers(boolean showNpcToOthers) {
        this.showNpcToOthers = showNpcToOthers;
        return this;
    }

    /** Append a copy of the first keyframe as the last point at runtime so the path closes smoothly. */
    public CinematicBuilder closeLoop(boolean closeLoop) {
        this.closeLoop = closeLoop;
        return this;
    }

    /** Restart from the beginning instead of ending. Combine with closeLoop for a seamless loop. */
    public CinematicBuilder loop(boolean loop) {
        this.loop = loop;
        return this;
    }

    public CameraPath build() {
        return new CameraPath(List.copyOf(keyframes), interpolator, durationTicks,
                showPlayers, showCinematicPlayer, showNpcToOthers, closeLoop, loop);
    }
}