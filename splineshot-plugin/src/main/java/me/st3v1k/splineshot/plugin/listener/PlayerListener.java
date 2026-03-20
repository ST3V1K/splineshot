package me.st3v1k.splineshot.plugin.listener;

import me.st3v1k.splineshot.plugin.SplineShotPlugin;
import me.st3v1k.splineshot.plugin.camera.CinematicManagerImpl;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class PlayerListener implements Listener {

    private final SplineShotPlugin plugin;

    public PlayerListener(SplineShotPlugin plugin) {
        this.plugin = plugin;
    }

    /** Stop cinematic and clean up when a player disconnects. */
    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        getManager().handlePlayerQuit(event.getPlayer());
    }

    /**
     * When a player joins, check if any running cinematic has showNpcToOthers=true and send
     * them the NPC spawn packet so they see the cinematic player standing normally.
     */
    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        getManager().handlePlayerJoin(event.getPlayer());
    }

    /** Cancel damage to players while they're in a cinematic. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onEntityDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player
                && plugin.getCinematicManager().isPlaying(player)) {
            event.setCancelled(true);
        }
    }

    // Note: PlayerMoveEvent is intentionally NOT handled here.
    // Cancelling movement blocks server-side teleports from CameraEngine too,
    // since teleport() fires PlayerMoveEvent internally.
    // Spectator mode already prevents the player from interacting with the world.

    private CinematicManagerImpl getManager() {
        return (CinematicManagerImpl) plugin.getCinematicManager();
    }
}
