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

    /** How many particles per keyframe look-vector arrow. */
    private static final int KEYFRAME_LOOK_STEPS = 7;
    /** Length of each keyframe look-vector arrow in blocks. */
    private static final double KEYFRAME_LOOK_LENGTH = 1.8;

    /** How many particles per interpolated path look-arrow. */
    private static final int PATH_LOOK_STEPS = 4;
    /** Length of each interpolated path look-arrow in blocks. */
    private static final double PATH_LOOK_LENGTH = 1.0;
    /** Minimum travel distance (blocks) between interpolated look-arrows. */
    private static final double LOOK_INTERVAL = 2.5;

    /** Ticks between particle bursts. */
    private static final int FIRE_PERIOD = 3;

    /** Total visualizer lifetime in ticks (10 s). */
    private static final int DURATION_TICKS = 200;

    // ── particle styles ──────────────────────────────────────────────────────────

    /** Large gold DUST for keyframe origin markers. */
    private static final Particle.DustOptions KEYFRAME_DUST =
            new Particle.DustOptions(Color.fromRGB(255, 200, 0), 1.3f);

    /** Smaller red DUST for keyframe look-vector arrows. */
    private static final Particle.DustOptions KEYFRAME_LOOK_DUST =
            new Particle.DustOptions(Color.fromRGB(255, 70, 70), 0.45f);

    /** Smaller orange DUST for interpolated path look-arrows. */
    private static final Particle.DustOptions PATH_LOOK_DUST =
            new Particle.DustOptions(Color.fromRGB(255, 140, 0), 0.35f);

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

    /** Pre-baked look-vector arrows at each keyframe (red). */
    private List<List<Location>> lookVectors;

    /** Pre-baked look-arrows sampled every ~{@value #LOOK_INTERVAL} blocks (orange). */
    private List<List<Location>> pathLookArrows;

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

        // Red look vectors at each keyframe
        for (List<Location> arrow : lookVectors) {
            for (Location pt : arrow) {
                player.spawnParticle(Particle.DUST, pt, 1, 0, 0, 0, 0, KEYFRAME_LOOK_DUST);
            }
        }

        // Orange look arrows interpolated every ~2.5 blocks along the path
        for (List<Location> arrow : pathLookArrows) {
            for (Location pt : arrow) {
                player.spawnParticle(Particle.DUST, pt, 1, 0, 0, 0, 0, PATH_LOOK_DUST);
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
        // Unwrap yaw (index 3) — same fix as CameraEngine to ensure the visualizer
        // reflects the actual interpolated rotation, not the raw wrapped values.
        for (int i = 1; i < points.length; i++) {
            double delta = points[i][3] - points[i - 1][3];
            while (delta > 180.0) delta -= 360.0;
            while (delta < -180.0) delta += 360.0;
            points[i][3] = points[i - 1][3] + delta;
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

        // ── Keyframe markers + per-keyframe look vectors ──────────────────────
        keyframeOrigins = new ArrayList<>(keyframes.size());
        lookVectors = new ArrayList<>(keyframes.size());

        for (Keyframe kf : keyframes) {
            keyframeOrigins.add(new Location(world, kf.x(), kf.y(), kf.z()));
            lookVectors.add(buildLookArrow(world,
                    kf.x(), kf.y(), kf.z(), kf.yaw(), kf.pitch(),
                    KEYFRAME_LOOK_STEPS, KEYFRAME_LOOK_LENGTH));
        }

        // ── Interpolated look arrows every ~LOOK_INTERVAL blocks ─────────────
        // Walk the already-sampled path and emit an arrow whenever we've moved
        // at least LOOK_INTERVAL blocks from the last arrow.
        pathLookArrows = new ArrayList<>();
        double accumDist = LOOK_INTERVAL; // start at threshold so first sample fires
        Location firstLoc = pathSamples.getFirst().location();
        double[] prevPos = new double[]{firstLoc.getX(), firstLoc.getY(), firstLoc.getZ()};

        for (int i = 1; i <= PATH_SAMPLES; i++) {
            double t = (double) i / PATH_SAMPLES;
            double[] pos = path.getInterpolator().interpolate(points, t);

            double dx = pos[0] - prevPos[0];
            double dy = pos[1] - prevPos[1];
            double dz = pos[2] - prevPos[2];
            accumDist += Math.sqrt(dx * dx + dy * dy + dz * dz);
            prevPos = pos;

            if (accumDist >= LOOK_INTERVAL) {
                accumDist = 0;
                pathLookArrows.add(buildLookArrow(world,
                        pos[0], pos[1], pos[2],
                        (float) pos[3], (float) pos[4],
                        PATH_LOOK_STEPS, PATH_LOOK_LENGTH));
            }
        }
    }

    /**
     * Builds a look-direction arrow from a world position and camera angles.
     *
     * @param steps  number of particle positions along the arrow
     * @param length total arrow length in blocks
     */
    private List<Location> buildLookArrow(World world,
                                          double x, double y, double z,
                                          float yaw, float pitch,
                                          int steps, double length) {
        double yawRad = Math.toRadians(yaw);
        double pitchRad = Math.toRadians(pitch);
        double dirX = -Math.sin(yawRad) * Math.cos(pitchRad);
        double dirY = -Math.sin(pitchRad);
        double dirZ = Math.cos(yawRad) * Math.cos(pitchRad);

        double stepLen = length / steps;
        List<Location> pts = new ArrayList<>(steps);
        for (int i = 1; i <= steps; i++) {
            double d = stepLen * i;
            pts.add(new Location(world, x + dirX * d, y + dirY * d, z + dirZ * d));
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