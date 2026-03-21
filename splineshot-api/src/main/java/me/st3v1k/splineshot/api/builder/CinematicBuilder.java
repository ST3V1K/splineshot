package me.st3v1k.splineshot.api.builder;

import me.st3v1k.splineshot.interpolation.Interpolator;
import me.st3v1k.splineshot.keyframe.Keyframe;
import me.st3v1k.splineshot.path.CameraPath;
import me.st3v1k.splineshot.subtitle.SubtitleEntry;

import java.util.ArrayList;
import java.util.Comparator;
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
    private final List<SubtitleEntry> subtitleEntries = new ArrayList<>();

    public CinematicBuilder addKeyframe(Keyframe keyframe) {
        keyframes.add(keyframe);
        return this;
    }

    /** Replace the entire keyframe list. */
    public CinematicBuilder keyframes(List<Keyframe> kfs) {
        keyframes.clear();
        if (kfs != null) keyframes.addAll(kfs);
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

    /** Add a single timed subtitle entry to the track. */
    public CinematicBuilder addSubtitle(SubtitleEntry entry) {
        subtitleEntries.add(entry);
        return this;
    }

    /** Replace the entire subtitle track. */
    public CinematicBuilder subtitles(List<SubtitleEntry> entries) {
        subtitleEntries.clear();
        if (entries != null) subtitleEntries.addAll(entries);
        return this;
    }

    public CameraPath build() {
        // Keep subtitles sorted by tick so CameraEngine can walk them with a pointer
        List<SubtitleEntry> sortedSubs = subtitleEntries.stream()
                .sorted(Comparator.comparingLong(SubtitleEntry::tick))
                .toList();
        return new CameraPath(List.copyOf(keyframes), interpolator, durationTicks,
                showPlayers, showCinematicPlayer, showNpcToOthers, closeLoop, loop,
                sortedSubs);
    }
}