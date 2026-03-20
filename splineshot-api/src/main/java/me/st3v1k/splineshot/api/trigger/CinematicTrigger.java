package me.st3v1k.splineshot.api.trigger;

import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * A trigger that fires a cinematic for a player when a condition is met.
 *
 * <h3>Implementation contract</h3>
 * <ul>
 *   <li>{@link #register(Plugin)} is called once by {@link TriggerRegistry} when the trigger
 *       is added. Implementations should hook any Bukkit event listeners here.</li>
 *   <li>{@link #unregister()} is called on reload or plugin disable. Implementations should
 *       call {@code HandlerList.unregisterAll(this)} or equivalent.</li>
 *   <li>{@link #canFire(Player)} must be side-effect-free — it only tests preconditions.</li>
 *   <li>{@link #fire(Player)} plays the cinematic and records any state changes
 *       (cooldown timestamp, once-flag, etc). Implementations must call {@code canFire}
 *       before playing.</li>
 * </ul>
 *
 * <h3>External plugin usage</h3>
 * <pre>{@code
 * SplineShotAPI.getTriggerRegistry().register(new MyCustomTrigger(...));
 * }</pre>
 */
public interface CinematicTrigger {

    /** Unique identifier for this trigger, used in commands and trigger-state.yml. */
    String getId();

    /** ID of the cinematic that this trigger will play. */
    String getCinematicId();

    /**
     * Returns {@code true} if this trigger is currently allowed to fire for the given player.
     * Checks cooldown, once-flag, permission, and any subclass-specific conditions.
     * This method must be side-effect-free.
     */
    boolean canFire(Player player);

    /**
     * Fires the trigger — plays the cinematic for {@code player} and records state.
     * Implementations must call {@link #canFire(Player)} internally before acting.
     */
    void fire(Player player);

    /**
     * Register Bukkit event listeners under {@code owner}.
     * Called by {@link TriggerRegistry} when this trigger is added.
     * {@code owner} is always the SplineShot plugin instance.
     */
    void register(Plugin owner);

    /**
     * Unregister all Bukkit event listeners.
     * Called by {@link TriggerRegistry} on {@code unregister(id)} or {@code unregisterAll()}.
     */
    void unregister();
}
