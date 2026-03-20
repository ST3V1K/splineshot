package me.st3v1k.splineshot.plugin.camera;

import lombok.RequiredArgsConstructor;
import me.st3v1k.splineshot.api.cinematic.ActiveCinematic;
import me.st3v1k.splineshot.api.cinematic.CinematicManager;
import me.st3v1k.splineshot.api.event.CinematicStartEvent;
import me.st3v1k.splineshot.api.event.CinematicStopEvent;
import me.st3v1k.splineshot.path.CameraPath;
import me.st3v1k.splineshot.plugin.SplineShotPlugin;
import me.st3v1k.splineshot.plugin.npc.CinematicNpc;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

@RequiredArgsConstructor
public class CinematicManagerImpl implements CinematicManager {

    private final SplineShotPlugin plugin;
    private final Map<UUID, CameraEngine> engines = new HashMap<>();
    private final Map<UUID, ActiveCinematicImpl> activeCinematics = new HashMap<>();
    private final Map<UUID, CinematicNpc> npcs = new HashMap<>();
    private final Map<UUID, GameMode> savedGameModes = new HashMap<>();
    private final Map<UUID, Location> savedLocations = new HashMap<>();

    @Override
    public void play(Player player, String cinematicId) {
        plugin.getCinematicStorage().load(cinematicId).ifPresentOrElse(
                path -> startCinematic(player, cinematicId, path),
                () -> plugin.getLogger().warning("Cinematic not found: " + cinematicId)
        );
    }

    private void startCinematic(Player player, String id, CameraPath path) {
        ActiveCinematicImpl active = new ActiveCinematicImpl(player, path);

        CinematicStartEvent event = new CinematicStartEvent(player, active);
        plugin.getServer().getPluginManager().callEvent(event);
        if (event.isCancelled()) return;

        savedGameModes.put(player.getUniqueId(), player.getGameMode());
        savedLocations.put(player.getUniqueId(), player.getLocation().clone());

        player.setGameMode(GameMode.SPECTATOR);

        // Resolve initial visibility: kf[0] overrides take precedence over path defaults.
        List<me.st3v1k.splineshot.keyframe.Keyframe> keyframes = path.getKeyframes();
        boolean initialShowPlayers = path.isShowPlayers();
        boolean initialShowCinematicPlayer = path.isShowCinematicPlayer();
        if (!keyframes.isEmpty()) {
            me.st3v1k.splineshot.keyframe.Keyframe kf0 = keyframes.get(0);
            if (kf0.showPlayers() != null) initialShowPlayers = kf0.showPlayers();
            if (kf0.showCinematicPlayer() != null) initialShowCinematicPlayer = kf0.showCinematicPlayer();
        }

        // Hide all other players if the resolved initial setting says so
        if (!initialShowPlayers) {
            for (Player other : plugin.getServer().getOnlinePlayers()) {
                if (!other.equals(player)) {
                    player.hidePlayer(plugin, other);
                }
            }
        }

        // Spawn NPC of the cinematic player if both resolved flags allow it
        if (initialShowPlayers && initialShowCinematicPlayer) {
            Location npcLocation = savedLocations.get(player.getUniqueId());
            CinematicNpc npc = new CinematicNpc(player,
                    CinematicNpc.generateEntityId(), UUID.randomUUID());
            npcs.put(player.getUniqueId(), npc);
            npc.spawn(npcLocation);
        }

        activeCinematics.put(player.getUniqueId(), active);

        // Build the NPC visibility callback for mid-cinematic showCinematicPlayer overrides.
        // show=true  → spawn a fresh NPC at the saved location
        // show=false → remove the current NPC (if any)
        Consumer<Boolean> npcCallback = show -> {
            CinematicNpc existing = npcs.get(player.getUniqueId());
            if (show) {
                if (existing == null) {
                    Location npcLoc = savedLocations.get(player.getUniqueId());
                    if (npcLoc != null) {
                        CinematicNpc fresh = new CinematicNpc(player,
                                CinematicNpc.generateEntityId(), UUID.randomUUID());
                        npcs.put(player.getUniqueId(), fresh);
                        fresh.spawn(npcLoc);
                    }
                }
            } else {
                if (existing != null) {
                    existing.remove();
                    npcs.remove(player.getUniqueId());
                }
            }
        };

        CameraEngine engine = new CameraEngine(plugin, active,
                () -> finishCinematic(player, CinematicStopEvent.Reason.FINISHED),
                npcCallback);
        engines.put(player.getUniqueId(), engine);
        engine.start();
    }

    @Override
    public void stop(Player player) {
        stopInternal(player, CinematicStopEvent.Reason.INTERRUPTED);
    }

    private void finishCinematic(Player player, CinematicStopEvent.Reason reason) {
        stopInternal(player, reason);
    }

    private void stopInternal(Player player, CinematicStopEvent.Reason reason) {
        UUID uuid = player.getUniqueId();
        ActiveCinematicImpl active = activeCinematics.remove(uuid);
        if (active == null) return;

        CameraEngine engine = engines.remove(uuid);
        if (engine != null) engine.stop();

        CinematicNpc npc = npcs.remove(uuid);
        if (npc != null) npc.remove();

        // Restore visibility of all players
        for (Player other : plugin.getServer().getOnlinePlayers()) {
            if (!other.equals(player)) {
                player.showPlayer(plugin, other);
            }
        }

        plugin.getServer().getPluginManager().callEvent(
                new CinematicStopEvent(player, active, reason));

        if (plugin.getConfigManager().isRestoreGamemode()) {
            GameMode saved = savedGameModes.remove(uuid);
            if (saved != null) player.setGameMode(saved);
        }
        if (plugin.getConfigManager().isRestorePosition()) {
            Location saved = savedLocations.remove(uuid);
            if (saved != null) plugin.getSchedulerAdapter().teleport(player, saved);
        }
    }

    @Override
    public boolean isPlaying(Player player) {
        return activeCinematics.containsKey(player.getUniqueId());
    }

    @Override
    public Optional<ActiveCinematic> getActive(UUID playerUuid) {
        return Optional.ofNullable(activeCinematics.get(playerUuid));
    }

    public void handlePlayerQuit(Player player) {
        if (isPlaying(player)) {
            stopInternal(player, CinematicStopEvent.Reason.PLAYER_QUIT);
        }
    }
}