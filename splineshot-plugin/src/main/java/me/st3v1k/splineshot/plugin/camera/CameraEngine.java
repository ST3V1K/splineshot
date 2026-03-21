package me.st3v1k.splineshot.plugin.camera;

import lombok.RequiredArgsConstructor;
import me.st3v1k.splineshot.action.CommandAction;
import me.st3v1k.splineshot.action.KeyframeAction;
import me.st3v1k.splineshot.action.SoundAction;
import me.st3v1k.splineshot.action.TitleAction;
import me.st3v1k.splineshot.api.event.KeyframeActionEvent;
import me.st3v1k.splineshot.keyframe.Keyframe;
import me.st3v1k.splineshot.path.CameraPath;
import me.st3v1k.splineshot.plugin.SplineShotPlugin;
import me.st3v1k.splineshot.plugin.scheduler.ScheduledTask;
import me.st3v1k.splineshot.subtitle.SubtitleEntry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Drives a single player's cinematic.
 *
 * <p>Spawns an invisible TextDisplay, sets the player's spectator target to it, then
 * teleports the display every tick. The client interpolates between positions at its own
 * framerate via {@code teleportDuration}.
 *
 * <p>Keyframe actions ({@link KeyframeAction}) are fired when the camera crosses a
 * keyframe boundary. A cancellable {@link KeyframeActionEvent} is called first so
 * external plugins can intercept any action.
 *
 * <p>Subtitle entries are dispatched via a forward-walking pointer into the sorted
 * {@link me.st3v1k.splineshot.subtitle.SubtitleEntry} list — O(1) per tick.
 */
@RequiredArgsConstructor
public class CameraEngine {

    private final SplineShotPlugin plugin;
    private final ActiveCinematicImpl cinematic;
    private final Runnable onFinish;
    private final Consumer<Boolean> npcVisibilityCallback;

    private TextDisplay display;
    private ScheduledTask task;
    private double[][] points;
    private int lastKeyframeIndex = -1;
    /** Forward pointer into the subtitle list — never resets mid-playback. */
    private int subtitlePointer = 0;
    /**
     * Pre-computed {@link Title} objects for each subtitle entry, built at {@link #start()} time
     * on the region thread to avoid triggering JVM class loading inside the tick loop.
     */
    private List<Title> precomputedSubtitles;
    /**
     * Pre-computed {@link Title} objects for each {@link TitleAction}, keyed by the action
     * instance. Built at {@link #start()} time for the same reason as subtitle pre-computation
     * (pitfall #5: Title.Times.times triggers class loading on first call).
     */
    private Map<KeyframeAction, Title> precomputedActionTitles;

    // ── Lifecycle ────────────────────────────────────────────────────────────────

    public void start() {
        CameraPath path = cinematic.getPath();
        List<Keyframe> keyframes = path.getKeyframes();
        if (keyframes.isEmpty()) return;

        Player player = cinematic.getPlayer();
        points = path.buildPoints();

        Location first = interpolatedLocation(path.tickToT(0));
        int interpDuration = plugin.getConfigManager().getInterpolationDuration();

        display = player.getWorld().spawn(first, TextDisplay.class, e -> {
            e.setPersistent(false);
            e.setInvisible(true);
            e.setShadowed(false);
            e.setTeleportDuration(interpDuration);
        });

        player.setSpectatorTarget(display);

        // Fire kf[0] actions immediately
        fireActions(keyframes.getFirst(), path, player, 0);

        // Pre-compute Title objects now so tick() never triggers class loading (pitfall #5)
        precomputedSubtitles = new ArrayList<>(path.getSubtitles().size());
        for (SubtitleEntry sub : path.getSubtitles()) {
            precomputedSubtitles.add(Title.title(
                    Component.text(" "),
                    plugin.getMessageParser().parseString(sub.text(), Map.of()),
                    makeTimes(sub.fadeIn(), sub.stay(), sub.fadeOut())));
        }

        precomputedActionTitles = new HashMap<>();
        for (Keyframe kf : keyframes) {
            for (KeyframeAction action : kf.actions()) {
                if (action instanceof TitleAction(String title, String subtitle, int fadeIn, int stay, int fadeOut)) {
                    precomputedActionTitles.put(action, Title.title(
                            title.isEmpty() ? Component.empty()
                                    : plugin.getMessageParser().parseString(title, Map.of()),
                            subtitle.isEmpty() ? Component.empty()
                                    : plugin.getMessageParser().parseString(subtitle, Map.of()),
                            makeTimes(fadeIn, stay, fadeOut)));
                }
            }
        }

        task = plugin.getSchedulerAdapter().runLocationTimer(first, this::tick, 1L, 1L);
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
        subtitlePointer = 0;
    }

    // ── Tick ─────────────────────────────────────────────────────────────────────

    private void tick() {
        Player player = cinematic.getPlayer();
        if (!player.isOnline() || display == null || display.isDead()) {
            stop();
            return;
        }

        cinematic.tick();
        double elapsed = cinematic.getElapsedTime();
        CameraPath path = cinematic.getPath();

        // Keyframe crossings — visibility overrides + actions
        int newIdx = path.currentKeyframeIndex(elapsed);
        if (newIdx != lastKeyframeIndex) {
            lastKeyframeIndex = newIdx;
            Keyframe kf = path.getKeyframes().get(newIdx);
            applyKeyframeOverrides(kf, path, player);
            if (newIdx > 0) {
                fireActions(kf, path, player, newIdx);
            }
        }

        // Subtitle track — walk forward pointer through sorted entries
        List<SubtitleEntry> subs = path.getSubtitles();
        while (subtitlePointer < subs.size()
                && subs.get(subtitlePointer).tick() <= elapsed) {
            sendSubtitle(player, subtitlePointer++);
        }

        if (cinematic.isFinished()) {
            if (path.isLoop()) {
                lastKeyframeIndex = -1;
                subtitlePointer = 0;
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

    // ── Actions ───────────────────────────────────────────────────────────────────

    private void fireActions(Keyframe kf, CameraPath path, Player player, int kfIndex) {
        for (KeyframeAction action : kf.actions()) {
            KeyframeActionEvent event = new KeyframeActionEvent(player, path, kfIndex, action);
            plugin.getServer().getPluginManager().callEvent(event);
            if (event.isCancelled()) continue;
            executeAction(action, player);
        }
    }

    private void executeAction(KeyframeAction action, Player player) {
        switch (action) {
            case CommandAction a -> {
                String cmd = a.command().replace("{player}", player.getName());
                plugin.getServer().dispatchCommand(plugin.getServer().getConsoleSender(), cmd);
            }
            case SoundAction a -> {
                try {
                    Sound sound = Sound.valueOf(a.sound().toUpperCase().replace(".", "_").replace(":", "_"));
                    player.playSound(player.getLocation(), sound, a.volume(), a.pitch());
                } catch (IllegalArgumentException ignored) {
                    try {
                        NamespacedKey key = NamespacedKey.fromString(a.sound());
                        if (key != null) {
                            Sound sound = org.bukkit.Registry.SOUNDS.get(key);
                            if (sound != null) {
                                player.playSound(player.getLocation(), sound, a.volume(), a.pitch());
                            } else {
                                plugin.debug("Unknown sound key: " + a.sound());
                            }
                        }
                    } catch (Exception ex) {
                        plugin.debug("Invalid sound: " + a.sound());
                    }
                }
            }
            case TitleAction ignored -> {
                Title title = precomputedActionTitles.get(action);
                if (title != null) player.showTitle(title);
            }
        }
    }

    // ── Subtitles ─────────────────────────────────────────────────────────────────

    private void sendSubtitle(Player player, int index) {
        if (precomputedSubtitles == null || index >= precomputedSubtitles.size()) return;
        player.showTitle(precomputedSubtitles.get(index));
    }

    // ── Keyframe overrides ────────────────────────────────────────────────────────

    private void applyKeyframeOverrides(Keyframe kf, CameraPath path, Player viewer) {
        if (kf.showPlayers() != null) {
            boolean show = kf.showPlayers();
            for (Player other : plugin.getServer().getOnlinePlayers()) {
                if (other.equals(viewer)) continue;
                if (show) viewer.showPlayer(plugin, other);
                else viewer.hidePlayer(plugin, other);
            }
        }
        if (kf.showCinematicPlayer() != null && npcVisibilityCallback != null) {
            npcVisibilityCallback.accept(kf.showCinematicPlayer());
        }
    }

    // ── Location ─────────────────────────────────────────────────────────────────

    private Location interpolatedLocation(double t) {
        CameraPath path = cinematic.getPath();
        double[] pos = path.segmentInterpolate(t, points);
        return new Location(cinematic.getPlayer().getWorld(),
                pos[0], pos[1], pos[2],
                (float) pos[3], (float) pos[4]);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────────

    private static Title.Times makeTimes(int fadeIn, int stay, int fadeOut) {
        return Title.Times.times(
                Duration.ofMillis(fadeIn * 50L),
                Duration.ofMillis(stay * 50L),
                Duration.ofMillis(fadeOut * 50L));
    }
}
