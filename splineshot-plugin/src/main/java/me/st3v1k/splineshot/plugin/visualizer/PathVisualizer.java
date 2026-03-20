package me.st3v1k.splineshot.plugin.visualizer;

import lombok.RequiredArgsConstructor;
import me.st3v1k.splineshot.keyframe.Keyframe;
import me.st3v1k.splineshot.path.CameraPath;
import me.st3v1k.splineshot.plugin.SplineShotPlugin;
import me.st3v1k.splineshot.plugin.scheduler.ScheduledTask;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Renders a per-player particle preview of a {@link CameraPath}.
 *
 * <p>Three layers are shown:
 * <ol>
 *   <li>Spline curve — a dense chain of DUST particles coloured with a
 *       blue → purple gradient so the path direction is immediately obvious.</li>
 *   <li>Keyframe markers — large gold DUST clusters at each recorded position,
 *       numbered implicitly by order of appearance.</li>
 *   <li>Look-vector arrows — six red DUST particles extending from each keyframe
 *       in the camera's facing direction (yaw / pitch → world vector).</li>
 * </ol>
 *
 * <p>Particles are sent only to the requesting player via
 * {@link Player#spawnParticle} so the preview never disturbs others.
 *
 * <p>The visualizer fires every {@value #FIRE_PERIOD} ticks and auto-cancels
 * after {@value #DURATION_TICKS} ticks ({@value #DURATION_TICKS}/20 s).
 */
@RequiredArgsConstructor
public class PathVisualizer {

    // ── tunables ────────────────────────────────────────────────────────────────

    /** Number of interpolation samples along the whole spline. */
    private static final int PATH_SAMPLES = 200;

    /** How many particles to place along each look-vector arrow. */
    private static final int LOOK_STEPS = 7;

    /** Length of each look-vector arrow in blocks. */
    private static final double LOOK_LENGTH = 1.8;

    /** Ticks between particle bursts. */
    private static final int FIRE_PERIOD = 3;

    /** Total visualizer lifetime in ticks (10 s). */
    private static final int DURATION_TICKS = 200;

    // ── particle styles ──────────────────────────────────────────────────────────

    /** Large gold DUST for keyframe origin markers. */
    private static final Particle.DustOptions KEYFRAME_DUST =
            new Particle.DustOptions(Color.fromRGB(255, 200, 0), 1.3f);

    /** Smaller red DUST for look-vector arrows. */
    private static final Particle.DustOptions LOOK_DUST =
            new Particle.DustOptions(Color.fromRGB(255, 70, 70), 0.45f);

    // ── state ───────────────────────────────────────────────────────────────────

    private final SplineShotPlugin plugin;
    private final Player player;
    private final CameraPath path;

    private ScheduledTask task;
    private int elapsed = 0;

    /** Pre-baked path samples: location + gradient-coloured DustOptions. */
    private List<PathSample> pathSamples;

    /** Pre-baked keyframe origin locations. */
    private List<Location> keyframeOrigins;

    /** Pre-baked look-vector particle chains, one list per keyframe. */
    private List<List<Location>> lookVectors;

    // ── lifecycle ────────────────────────────────────────────────────────────────

    /**
     * Precomputes all particle positions and starts the repeating display task.
     */
    public void start() {
        precompute(player.getWorld());
        task = plugin.getSchedulerAdapter().runLocationTimer(
                player.getLocation(), this::tick, 1L, FIRE_PERIOD);
    }

    /**
     * Cancels the display task immediately.
     */
    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    public boolean isRunning() {
        return task != null;
    }

    // ── internal ────────────────────────────────────────────────────────────────

    private void tick() {
        if (!player.isOnline() || pathSamples == null) {
            stop();
            return;
        }

        elapsed += FIRE_PERIOD;
        if (elapsed > DURATION_TICKS) {
            stop();
            return;
        }

        // Spline curve
        for (PathSample s : pathSamples) {
            player.spawnParticle(Particle.DUST, s.location(), 1, 0, 0, 0, 0, s.dust());
        }

        // Keyframe markers — 3-particle cluster so they stand out
        for (Location loc : keyframeOrigins) {
            player.spawnParticle(Particle.DUST, loc, 4, 0.08, 0.08, 0.08, 0, KEYFRAME_DUST);
        }

        // Look vectors
        for (List<Location> arrow : lookVectors) {
            for (Location pt : arrow) {
                player.spawnParticle(Particle.DUST, pt, 1, 0, 0, 0, 0, LOOK_DUST);
            }
        }
    }

    /**
     * Pre-bakes every particle position so the tick loop stays cheap.
     */
    private void precompute(World world) {
        List<Keyframe> keyframes = path.getKeyframes();
        if (keyframes.isEmpty()) return;

        // Build point matrix once
        double[][] points = new double[keyframes.size()][5];
        for (int i = 0; i < keyframes.size(); i++) {
            Keyframe kf = keyframes.get(i);
            points[i] = new double[]{kf.x(), kf.y(), kf.z(), kf.yaw(), kf.pitch()};
        }

        // ── Spline curve with blue→purple gradient ────────────────────────────
        pathSamples = new ArrayList<>(PATH_SAMPLES + 1);
        for (int i = 0; i <= PATH_SAMPLES; i++) {
            double t = (double) i / PATH_SAMPLES;
            double[] pos = path.getInterpolator().interpolate(points, t);
            pathSamples.add(new PathSample(
                    new Location(world, pos[0], pos[1], pos[2]),
                    gradientDust(t)));
        }

        // ── Keyframe markers + look vectors ───────────────────────────────────
        keyframeOrigins = new ArrayList<>(keyframes.size());
        lookVectors = new ArrayList<>(keyframes.size());

        for (Keyframe kf : keyframes) {
            keyframeOrigins.add(new Location(world, kf.x(), kf.y(), kf.z()));
            lookVectors.add(buildLookVector(world, kf));
        }
    }

    /**
     * Converts a keyframe's yaw/pitch into a world-space look vector and
     * returns a chain of {@link #LOOK_STEPS} evenly-spaced sample locations.
     *
     * <p>Minecraft yaw: 0 = south (+Z), 90 = west (−X), −90 / 270 = east (+X).
     */
    private List<Location> buildLookVector(World world, Keyframe kf) {
        double yawRad = Math.toRadians(kf.yaw());
        double pitchRad = Math.toRadians(kf.pitch());
        double dirX = -Math.sin(yawRad) * Math.cos(pitchRad);
        double dirY = -Math.sin(pitchRad);
        double dirZ = Math.cos(yawRad) * Math.cos(pitchRad);

        double stepLen = LOOK_LENGTH / LOOK_STEPS;
        List<Location> pts = new ArrayList<>(LOOK_STEPS);
        for (int i = 1; i <= LOOK_STEPS; i++) {
            double d = stepLen * i;
            pts.add(new Location(world,
                    kf.x() + dirX * d,
                    kf.y() + dirY * d,
                    kf.z() + dirZ * d));
        }
        return pts;
    }

    /**
     * Produces a gradient DUST colour for a normalised path position.
     *
     * <p>Blue (#1E90FF) at {@code t=0} through cyan (#00D4FF) at {@code t=0.5}
     * to purple (#9400D3) at {@code t=1}, giving an instant visual sense of
     * travel direction along the spline.
     */
    private static Particle.DustOptions gradientDust(double t) {
        // Endpoints
        int r0 = 30, g0 = 144, b0 = 255;   // dodger blue
        int r1 = 148, g1 = 0, b1 = 211;    // dark violet

        int r = (int) Math.round(r0 + (r1 - r0) * t);
        int g = (int) Math.round(g0 + (g1 - g0) * t);
        int b = (int) Math.round(b0 + (b1 - b0) * t);
        return new Particle.DustOptions(Color.fromRGB(r, g, b), 0.5f);
    }

    /** Pairs a world location with its pre-computed particle colour. */
    private record PathSample(Location location, Particle.DustOptions dust) {}
}