package me.st3v1k.splineshot.plugin.trigger;

import me.st3v1k.splineshot.plugin.SplineShotPlugin;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Fires when a player enters a defined axis-aligned bounding box.
 *
 * <p>Tracks which players are currently inside the region so the trigger only fires on
 * the <em>entry</em> edge — moving around inside the region does not re-trigger.
 * Leaving and re-entering is subject to the configured cooldown and once-flag.
 *
 * <p>YAML configuration:
 * <pre>
 * my-trigger:
 *   type: REGION_ENTER
 *   cinematic: my-cinematic
 *   world: world
 *   min: [-100, 60, -100]
 *   max: [100,  80,  100]
 *   cooldown: 300          # seconds, 0 = no cooldown
 *   once: false
 *   permission: ""
 *   cancel-if-playing: true
 * </pre>
 */
public class RegionEnterTrigger extends AbstractTrigger {

    private final World world;
    private final double minX, minY, minZ;
    private final double maxX, maxY, maxZ;

    /** Players currently inside the region. Prevents repeated firing while inside. */
    private final Set<UUID> insidePlayers = new HashSet<>();

    public RegionEnterTrigger(String id, String cinematicId, SplineShotPlugin plugin,
                              int cooldownSeconds, boolean once,
                              String permission, boolean cancelIfPlaying,
                              double speedMultiplier,
                              World world,
                              double minX, double minY, double minZ,
                              double maxX, double maxY, double maxZ) {
        super(id, cinematicId, plugin, cooldownSeconds, once, permission, cancelIfPlaying, speedMultiplier);
        this.world = world;
        // Normalize so min < max regardless of how the user wrote them in YAML
        this.minX = Math.min(minX, maxX);
        this.minY = Math.min(minY, maxY);
        this.minZ = Math.min(minZ, maxZ);
        this.maxX = Math.max(minX, maxX);
        this.maxY = Math.max(minY, maxY);
        this.maxZ = Math.max(minZ, maxZ);
    }

    private boolean isInside(Location loc) {
        if (loc == null || loc.getWorld() == null || !loc.getWorld().equals(world)) return false;
        return loc.getX() >= minX && loc.getX() <= maxX
                && loc.getY() >= minY && loc.getY() <= maxY
                && loc.getZ() >= minZ && loc.getZ() <= maxZ;
    }

    /** Only process if the player's block position actually changed (reduces event overhead). */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Location from = event.getFrom();
        Location to = event.getTo();
        if (from.getBlockX() == to.getBlockX()
                && from.getBlockY() == to.getBlockY()
                && from.getBlockZ() == to.getBlockZ()) return;

        checkBoundary(event.getPlayer(), to);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        checkBoundary(event.getPlayer(), event.getTo());
    }

    private void checkBoundary(Player player, Location to) {
        UUID uuid = player.getUniqueId();
        boolean nowInside = isInside(to);
        boolean wasInside = insidePlayers.contains(uuid);

        if (nowInside && !wasInside) {
            insidePlayers.add(uuid);
            fire(player);
        } else if (!nowInside) {
            insidePlayers.remove(uuid);
        }
    }

    // Accessors for /ss triggers info display
    public World getWorld() {
        return world;
    }

    public double getMinX() {
        return minX;
    }

    public double getMinY() {
        return minY;
    }

    public double getMinZ() {
        return minZ;
    }

    public double getMaxX() {
        return maxX;
    }

    public double getMaxY() {
        return maxY;
    }

    public double getMaxZ() {
        return maxZ;
    }
}
