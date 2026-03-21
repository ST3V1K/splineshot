package me.st3v1k.splineshot.subtitle;

/**
 * A timed text entry on a cinematic's subtitle track.
 *
 * <p>At {@code tick} ticks after the cinematic starts (respecting the speed multiplier),
 * the {@code text} is sent to the watching player as a subtitle (bottom title line)
 * using MiniMessage formatting.
 *
 * <p>Timing fields are in ticks (20 ticks = 1 second):
 * <ul>
 *   <li>{@code fadeIn}  — ticks to fade in from transparent.</li>
 *   <li>{@code stay}    — ticks to hold at full opacity.</li>
 *   <li>{@code fadeOut} — ticks to fade out to transparent.</li>
 * </ul>
 */
public record SubtitleEntry(long tick, String text, int fadeIn, int stay, int fadeOut) {
    /** Default timing — quick fade-in, 3-second hold, quick fade-out. */
    public static final int DEFAULT_FADE_IN = 5;
    public static final int DEFAULT_STAY = 60;
    public static final int DEFAULT_FADE_OUT = 10;
}
