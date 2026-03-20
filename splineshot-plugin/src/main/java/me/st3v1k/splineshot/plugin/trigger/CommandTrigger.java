package me.st3v1k.splineshot.plugin.trigger;

import me.st3v1k.splineshot.plugin.SplineShotPlugin;
import org.bukkit.plugin.Plugin;

/**
 * A trigger with no automatic activation — fired explicitly via
 * {@code /ss trigger <id> <player>} or programmatically via {@link #fire}.
 *
 * <p>Useful as an escape hatch: command blocks, other plugins, or scripts can fire any
 * registered cinematic with full cooldown/once/permission enforcement without writing
 * Java code.
 *
 * <p>YAML configuration:
 * <pre>
 * my-trigger:
 *   type: COMMAND
 *   cinematic: my-cinematic
 *   cooldown: 0
 *   once: false
 *   permission: "splineshot.admin"
 *   cancel-if-playing: true
 * </pre>
 */
public class CommandTrigger extends AbstractTrigger {

    public CommandTrigger(String id, String cinematicId, SplineShotPlugin plugin,
                          int cooldownSeconds, boolean once,
                          String permission, boolean cancelIfPlaying,
                          double speedMultiplier) {
        super(id, cinematicId, plugin, cooldownSeconds, once, permission, cancelIfPlaying, speedMultiplier);
    }

    /** No event listeners to register — activation is via command. */
    @Override
    public void register(Plugin owner) {
        // intentionally empty
    }

    /** Nothing to unregister. */
    @Override
    public void unregister() {
        // intentionally empty
    }
}
