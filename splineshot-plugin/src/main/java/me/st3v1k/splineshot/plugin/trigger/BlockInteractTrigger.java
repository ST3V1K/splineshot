package me.st3v1k.splineshot.plugin.trigger;

import me.st3v1k.splineshot.plugin.SplineShotPlugin;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;

/**
 * Fires when a player right-clicks a specific block.
 *
 * <p>YAML configuration:
 * <pre>
 * my-trigger:
 *   type: BLOCK_INTERACT
 *   cinematic: my-cinematic
 *   world: world
 *   x: 50
 *   y: 65
 *   z: 200
 *   cooldown: 60
 *   once: false
 *   permission: ""
 *   cancel-if-playing: true
 * </pre>
 */
public class BlockInteractTrigger extends AbstractTrigger {

    private final World world;
    private final int blockX, blockY, blockZ;

    public BlockInteractTrigger(String id, String cinematicId, SplineShotPlugin plugin,
                                int cooldownSeconds, boolean once,
                                String permission, boolean cancelIfPlaying,
                                double speedMultiplier,
                                World world, int blockX, int blockY, int blockZ) {
        super(id, cinematicId, plugin, cooldownSeconds, once, permission, cancelIfPlaying, speedMultiplier);
        this.world = world;
        this.blockX = blockX;
        this.blockY = blockY;
        this.blockZ = blockZ;
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getClickedBlock() == null) return;

        Location loc = event.getClickedBlock().getLocation();
        if (loc.getWorld() == null || !loc.getWorld().equals(world)) return;
        if (loc.getBlockX() != blockX || loc.getBlockY() != blockY || loc.getBlockZ() != blockZ) return;

        Player player = event.getPlayer();
        if (canFire(player)) {
            event.setCancelled(true); // prevent block interaction from also doing something
            fire(player);
        }
    }

    // Accessors for /ss triggers info display
    public World getWorld() {
        return world;
    }

    public int getBlockX() {
        return blockX;
    }

    public int getBlockY() {
        return blockY;
    }

    public int getBlockZ() {
        return blockZ;
    }
}
