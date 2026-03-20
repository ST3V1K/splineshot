package me.st3v1k.splineshot.plugin.camera;

import lombok.RequiredArgsConstructor;
import me.st3v1k.splineshot.keyframe.Keyframe;
import me.st3v1k.splineshot.path.CameraPath;
import me.st3v1k.splineshot.plugin.SplineShotPlugin;
import me.st3v1k.splineshot.plugin.scheduler.ScheduledTask;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;

import java.util.List;

/**
 * Drives a single player's cinematic.
 *
 * Spawns an invisible TextDisplay entity, sets the player's spectator target to it,
 * then teleports the display each tick. The client interpolates the display entity's
 * movement at its own framerate via teleport_duration — producing smooth motion
 * regardless of server TPS without any NMS.
 *
 * teleport_duration is set to 3 ticks (or config value) — the client will smoothly
 * glide between each server-tick position update.
 */
@RequiredArgsConstructor
public class CameraEngine {

    private final SplineShotPlugin plugin;
    private final ActiveCinematicImpl cinematic;
    private final Runnable onFinish;

    private TextDisplay display;
    private ScheduledTask task;
    private double[][] points;

    public void start() {
        CameraPath path = cinematic.getPath();
        List<Keyframe> keyframes = path.getKeyframes();
        if (keyframes.isEmpty()) return;

        Player player = cinematic.getPlayer();

        // Pre-build point matrix once
        points = new double[keyframes.size()][5];
        for (int i = 0; i < keyframes.size(); i++) {
            Keyframe kf = keyframes.get(i);
            points[i] = new double[]{kf.x(), kf.y(), kf.z(), kf.yaw(), kf.pitch()};
        }
        // Unwrap yaw (index 3) so interpolation always takes the shortest arc.
        // Handles cinematics created before the addkeyframe normalization was added.
        for (int i = 1; i < points.length; i++) {
            double delta = points[i][3] - points[i - 1][3];
            while (delta > 180.0) delta -= 360.0;
            while (delta < -180.0) delta += 360.0;
            points[i][3] = points[i - 1][3] + delta;
        }

        Location first = interpolatedLocation(0.0);
        int interpolationDuration = plugin.getConfigManager().getInterpolationDuration();

        // Spawn invisible TextDisplay — client interpolates its movement at full framerate
        display = player.getWorld().spawn(first, TextDisplay.class, e -> {
            e.setPersistent(false);
            e.setInvisible(true);
            e.setShadowed(false);
            e.setTeleportDuration(interpolationDuration);
        });

        // Point the player's camera at the display entity
        player.setSpectatorTarget(display);

        task = plugin.getSchedulerAdapter().runLocationTimer(first, this::tick, 1L, 1L);
    }

    private void tick() {
        Player player = cinematic.getPlayer();
        if (!player.isOnline() || display == null || display.isDead()) {
            stop();
            return;
        }

        cinematic.tick();

        if (cinematic.isFinished()) {
            stop();
            onFinish.run();
            return;
        }

        Location next = interpolatedLocation(cinematic.getProgress());
        plugin.getSchedulerAdapter().teleport(display, next);
    }

    private Location interpolatedLocation(double t) {
        double[] pos = cinematic.getPath().getInterpolator().interpolate(points, t);
        // TextDisplay pivot is at its feet, but the camera renders at eye level (~1.62).
        // Add eye height so the stored Y represents the actual camera view position.
        double eyeHeight = cinematic.getPlayer().getEyeHeight();
        return new Location(
                cinematic.getPlayer().getWorld(),
                pos[0], pos[1] + eyeHeight, pos[2],
                (float) pos[3], (float) pos[4]
        );
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        Player player = cinematic.getPlayer();
        if (player.isOnline()) {
            player.setSpectatorTarget(null);
        }
        if (display != null && !display.isDead()) {
            display.remove();
            display = null;
        }
    }
}