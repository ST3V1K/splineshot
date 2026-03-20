package me.st3v1k.splineshot.path;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.st3v1k.splineshot.interpolation.Interpolator;
import me.st3v1k.splineshot.keyframe.Keyframe;

import java.util.List;

@Getter
@RequiredArgsConstructor
public class CameraPath {
    private final List<Keyframe> keyframes;
    private final Interpolator interpolator;
    private final long durationTicks;
    /** Whether other players are visible during this cinematic. Overrides showCinematicPlayer. */
    private final boolean showPlayers;
    /** Whether a fake NPC of the cinematic player is shown. Only applies if showPlayers is true. */
    private final boolean showCinematicPlayer;
}
