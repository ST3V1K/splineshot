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
import java.util.function.Consumer;

/**
 * Drives a single player's cinematic.
 *
 * <p>Spawns an invisible TextDisplay, sets the player's spectator target to it, then
 * teleports the display every tick. The client interpolates between positions at its own
 * framerate via {@code teleportDuration}.
 *
 * <p>Per-keyframe overrides ({@code interpolation}, {@code showPlayers},
 * {@code showCinematicPlayer}) are applied whenever the camera crosses into a new
 * keyframe's segment — see {@link #applyKeyframeOverrides}.
 */
@RequiredArgsConstructor
public class CameraEngine {

    private final SplineShotPlugin plugin;
    private final ActiveCinematicImpl cinematic;
    private final Runnable onFinish;
    /**
     * Called with {@code true} to show the cinematic NPC, {@code false} to hide/remove it.
     * Provided by {@link me.st3v1k.splineshot.plugin.camera.CinematicManagerImpl} at construction.
     * May be {@code null} if no NPC is in use for this cinematic.
     */
    private final Consumer<Boolean> npcVisibilityCallback;

    private TextDisplay display;
    private ScheduledTask task;
    private double[][] points;
    /** Index of the last keyframe whose segment has been entered. Used for override detection. */
    private int lastKeyframeIndex = -1;

    public void start() {
        CameraPath path = cinematic.getPath();
        List<Keyframe> keyframes = path.getKeyframes();
        if (keyframes.isEmpty()) return;

        Player player = cinematic.getPlayer();

        // Delegate all point-matrix construction (yaw unwrap + close-loop phantoms) to CameraPath
        points = path.buildPoints();

        Location first = interpolatedLocation(path.tickToT(0));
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
        double elapsed = cinematic.getElapsedTime();
        CameraPath path = cinematic.getPath();

        // Detect keyframe boundary crossings and apply per-keyframe overrides.
        // lastKeyframeIndex starts at -1 so index 0 would fire, but we skip it
        // (kf[0] was already resolved at start by CinematicManagerImpl).
        int newIdx = path.currentKeyframeIndex(elapsed);
        if (newIdx != lastKeyframeIndex) {
            lastKeyframeIndex = newIdx;
            if (newIdx > 0) {
                applyKeyframeOverrides(path.getKeyframes().get(newIdx), path, player);
            }
        }

        if (cinematic.isFinished()) {
            if (path.isLoop()) {
                lastKeyframeIndex = -1; // reset so overrides re-fire on loop restart
                cinematic.resetForLoop();
                return;
            }
            stop();
            onFinish.run();
            return;
        }

        Location next = interpolatedLocation(path.tickToT(elapsed));
        plugin.getSchedulerAdapter().teleport(display, next);
    }

    /**
     * Applies a keyframe's visibility overrides only when they are explicitly set (non-null).
     *
     * <p><b>Sticky semantics:</b> a null value means "don't change the current state",
     * not "inherit the path default". This means once players are hidden they stay hidden
     * until a later keyframe explicitly sets {@code show-players: true}, matching the
     * intuitive expectation for cinematic tooling.
     *
     * <p>{@code showCinematicPlayer} spawns or removes the fake NPC via the callback
     * provided by {@link me.st3v1k.splineshot.plugin.camera.CinematicManagerImpl}.
     */
    private void applyKeyframeOverrides(Keyframe kf, CameraPath path, Player viewer) {
        boolean show = kf.showPlayers() != null ? kf.showPlayers() : path.isShowPlayers();
        for (Player other : plugin.getServer().getOnlinePlayers()) {
            if (other.equals(viewer)) continue;
            if (show) viewer.showPlayer(plugin, other);
            else viewer.hidePlayer(plugin, other);
        }

        boolean showNpc = kf.showCinematicPlayer() != null ? kf.showCinematicPlayer() : path.isShowCinematicPlayer();
        npcVisibilityCallback.accept(showNpc);
    }

    private Location interpolatedLocation(double t) {
        CameraPath path = cinematic.getPath();
        // segmentInterpolate handles both the global case and per-keyframe interpolation overrides.
        double[] pos = path.segmentInterpolate(t, points);
        // TextDisplay pivot is at feet; camera renders at eye level (~1.62).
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