package me.st3v1k.splineshot.plugin.camera;

import lombok.RequiredArgsConstructor;
import me.st3v1k.splineshot.api.cinematic.ActiveCinematic;
import me.st3v1k.splineshot.api.cinematic.CinematicManager;
import me.st3v1k.splineshot.api.event.CinematicStartEvent;
import me.st3v1k.splineshot.api.event.CinematicStopEvent;
import me.st3v1k.splineshot.keyframe.Keyframe;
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
        play(player, cinematicId, 1.0);
    }

    @Override
    public void play(Player player, String cinematicId, double speedMultiplier) {
        plugin.getCinematicStorage().load(cinematicId).ifPresentOrElse(
                path -> plugin.getSchedulerAdapter().runAtLocation(
                        player.getLocation(),
                        () -> startCinematic(player, cinematicId, path, speedMultiplier)),
                () -> plugin.getLogger().warning("Cinematic not found: " + cinematicId)
        );
    }

    private void startCinematic(Player player, String id, CameraPath path, double speedMultiplier) {
        ActiveCinematicImpl active = new ActiveCinematicImpl(player, path, speedMultiplier);

        CinematicStartEvent event = new CinematicStartEvent(player, active);
        plugin.getServer().getPluginManager().callEvent(event);
        if (event.isCancelled()) return;

        savedGameModes.put(player.getUniqueId(), player.getGameMode());
        savedLocations.put(player.getUniqueId(), player.getLocation().clone());

        player.setGameMode(GameMode.SPECTATOR);

        // Hide HUD — clears title area and action bar via BukkitAudiences
        if (plugin.getConfigManager().isHideHud()) {
            plugin.hideHud(player);
        }

        // Resolve initial visibility: kf[0] overrides take precedence over path defaults.
        List<Keyframe> keyframes = path.getKeyframes();
        boolean initialShowPlayers = path.isShowPlayers();
        boolean initialShowCinematicPlayer = path.isShowCinematicPlayer();
        if (!keyframes.isEmpty()) {
            Keyframe kf0 = keyframes.getFirst();
            if (kf0.showPlayers() != null) initialShowPlayers = kf0.showPlayers();
            if (kf0.showCinematicPlayer() != null) initialShowCinematicPlayer = kf0.showCinematicPlayer();
        }

        // Hide all other players from the cinematic player if the flag says so
        if (!initialShowPlayers) {
            for (Player other : plugin.getServer().getOnlinePlayers()) {
                if (!other.equals(player)) player.hidePlayer(plugin, other);
            }
        }

        // Spawn NPC — only when both showPlayers and showCinematicPlayer allow it
        if (initialShowPlayers && initialShowCinematicPlayer) {
            Location npcLoc = savedLocations.get(player.getUniqueId());
            CinematicNpc npc = new CinematicNpc(player, CinematicNpc.generateEntityId(), UUID.randomUUID());
            npcs.put(player.getUniqueId(), npc);
            npc.spawn(npcLoc, path.isShowNpcToOthers());
        }

        activeCinematics.put(player.getUniqueId(), active);

        // NPC visibility callback for mid-cinematic showCinematicPlayer keyframe overrides
        Consumer<Boolean> npcCallback = show -> {
            CinematicNpc existing = npcs.get(player.getUniqueId());
            if (show) {
                if (existing == null) {
                    Location npcLoc = savedLocations.get(player.getUniqueId());
                    if (npcLoc != null) {
                        CinematicNpc fresh = new CinematicNpc(player,
                                CinematicNpc.generateEntityId(), UUID.randomUUID());
                        npcs.put(player.getUniqueId(), fresh);
                        fresh.spawn(npcLoc, path.isShowNpcToOthers());
                    }
                }
            } else {
                if (existing != null) {
                    existing.remove(path.isShowNpcToOthers());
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
        if (engine != null) engine.stop(); // stop() already removes DARKNESS and resets FOV

        CinematicNpc npc = npcs.remove(uuid);
        if (npc != null) npc.remove(active.getPath().isShowNpcToOthers());

        // Restore visibility of all players to the cinematic player
        for (Player other : plugin.getServer().getOnlinePlayers()) {
            if (!other.equals(player)) player.showPlayer(plugin, other);
        }

        plugin.getServer().getPluginManager().callEvent(
                new CinematicStopEvent(player, active, reason));

        if (plugin.getConfigManager().isRestoreGamemode()) {
            GameMode saved = savedGameModes.remove(uuid);
            if (saved != null) player.setGameMode(saved);
        } else {
            savedGameModes.remove(uuid);
        }
        if (plugin.getConfigManager().isRestorePosition()) {
            Location saved = savedLocations.remove(uuid);
            if (saved != null) plugin.getSchedulerAdapter().teleport(player, saved);
        } else {
            savedLocations.remove(uuid);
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
        if (isPlaying(player)) stopInternal(player, CinematicStopEvent.Reason.PLAYER_QUIT);
    }

    /**
     * Called when a new player joins while a cinematic with {@code showNpcToOthers=true} is
     * running. Sends the NPC spawn packet to the joining player for each active cinematic.
     */
    public void handlePlayerJoin(Player joiningPlayer) {
        for (Map.Entry<UUID, ActiveCinematicImpl> entry : activeCinematics.entrySet()) {
            CameraPath path = entry.getValue().getPath();
            if (!path.isShowNpcToOthers()) continue;

            CinematicNpc npc = npcs.get(entry.getKey());
            if (npc == null) continue;

            Location npcLoc = savedLocations.get(entry.getKey());
            if (npcLoc == null) continue;

            npc.spawnForLateJoin(joiningPlayer, npcLoc);
        }
    }
}
