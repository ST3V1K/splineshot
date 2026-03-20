package me.st3v1k.splineshot.plugin.trigger;

import me.st3v1k.splineshot.api.trigger.CinematicTrigger;
import me.st3v1k.splineshot.plugin.SplineShotPlugin;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Base class for all built-in trigger types.
 *
 * <h3>Level 3 state management</h3>
 * <ul>
 *   <li><b>Cooldown</b> — per-player, in-memory. Time between fires.</li>
 *   <li><b>Once</b> — per-player, persisted to {@code trigger-state.yml} via
 *       {@link TriggerStateManager}. A player who has seen the cinematic won't see it again
 *       even after a server restart.</li>
 *   <li><b>Permission</b> — optional node. Empty string means anyone can trigger it.</li>
 *   <li><b>Cancel-if-playing</b> — skip if the player is already watching a cinematic.</li>
 * </ul>
 *
 * <p>Subclasses implement Bukkit {@link Listener} and add {@code @EventHandler} methods
 * that call {@link #fire(Player)} when the appropriate event fires.
 */
public abstract class AbstractTrigger implements CinematicTrigger, Listener {

    private final String id;
    private final String cinematicId;

    /** Cooldown between fires per player, in seconds. 0 = no cooldown. */
    private final int cooldownSeconds;

    /** If true, only fires once per player ever. Persisted across restarts. */
    private final boolean once;

    /** Required permission node. Empty string = no permission required. */
    private final String permission;

    /** If true, won't fire if the player is already watching a cinematic. */
    private final boolean cancelIfPlaying;

    protected final SplineShotPlugin plugin;

    // ── Per-player state ─────────────────────────────────────────────────────────

    /** Maps player UUID to the System.currentTimeMillis() when they last triggered. */
    private final Map<UUID, Long> lastFiredAt = new HashMap<>();

    /**
     * Set of player UUIDs who have fired this trigger and for whom it should never fire again
     * (when {@code once = true}). Populated from disk at load time via {@link #loadFiredOnce}.
     */
    private final Set<UUID> firedOnce = new HashSet<>();

    // ────────────────────────────────────────────────────────────────────────────

    /** Speed multiplier for the cinematic when fired by this trigger. 1.0 = normal. */
    private final double speedMultiplier;

    protected AbstractTrigger(String id, String cinematicId, SplineShotPlugin plugin,
                              int cooldownSeconds, boolean once,
                              String permission, boolean cancelIfPlaying,
                              double speedMultiplier) {
        this.id = id;
        this.cinematicId = cinematicId;
        this.plugin = plugin;
        this.cooldownSeconds = cooldownSeconds;
        this.once = once;
        this.permission = permission;
        this.cancelIfPlaying = cancelIfPlaying;
        this.speedMultiplier = speedMultiplier;
    }

    // ── CinematicTrigger ─────────────────────────────────────────────────────────

    @Override
    public String getId() {
        return id;
    }

    @Override
    public String getCinematicId() {
        return cinematicId;
    }

    @Override
    public boolean canFire(Player player) {
        UUID uuid = player.getUniqueId();

        if (once && firedOnce.contains(uuid)) return false;

        if (!permission.isEmpty() && !player.hasPermission(permission)) return false;

        if (cancelIfPlaying && plugin.getCinematicManager().isPlaying(player)) return false;

        if (cooldownSeconds > 0) {
            Long last = lastFiredAt.get(uuid);
            if (last != null) {
                long elapsedSeconds = (System.currentTimeMillis() - last) / 1000L;
                if (elapsedSeconds < cooldownSeconds) return false;
            }
        }

        return true;
    }

    @Override
    public void fire(Player player) {
        if (!canFire(player)) return;

        UUID uuid = player.getUniqueId();

        // Record state before playing — prevents re-entrant double-fires.
        if (cooldownSeconds > 0) lastFiredAt.put(uuid, System.currentTimeMillis());
        if (once) {
            firedOnce.add(uuid);
            // Persist immediately so a crash / restart doesn't let the trigger re-fire.
            TriggerStateManager.save(plugin, id, this);
        }

        // Ensure the cinematic is started on the correct region thread (Folia safety).
        plugin.getSchedulerAdapter().runAtLocation(
                player.getLocation(),
                () -> plugin.getCinematicManager().play(player, cinematicId, speedMultiplier));
    }

    @Override
    public void register(Plugin owner) {
        owner.getServer().getPluginManager().registerEvents(this, owner);
    }

    @Override
    public void unregister() {
        HandlerList.unregisterAll(this);
    }

    // ── State management helpers (called by TriggerStateManager) ─────────────────

    /** Restores once-fired UUIDs from disk. Called once at load time. */
    public void loadFiredOnce(Set<UUID> uuids) {
        firedOnce.addAll(uuids);
    }

    /** Returns an immutable snapshot of once-fired UUIDs for persistence. */
    public Set<UUID> getFiredOnce() {
        return Set.copyOf(firedOnce);
    }

    /**
     * Returns the remaining cooldown in seconds for a player, or 0 if not on cooldown.
     * Used by {@code /ss triggers} to display status.
     */
    public long remainingCooldown(Player player) {
        if (cooldownSeconds <= 0) return 0;
        Long last = lastFiredAt.get(player.getUniqueId());
        if (last == null) return 0;
        long elapsed = (System.currentTimeMillis() - last) / 1000L;
        return Math.max(0, cooldownSeconds - elapsed);
    }

    // ── Accessors for /ss triggers info display ───────────────────────────────────

    public int getCooldownSeconds() {
        return cooldownSeconds;
    }

    public boolean isOnce() {
        return once;
    }

    public String getPermission() {
        return permission;
    }

    public boolean isCancelIfPlaying() {
        return cancelIfPlaying;
    }

    public double getSpeedMultiplier() {
        return speedMultiplier;
    }
}
