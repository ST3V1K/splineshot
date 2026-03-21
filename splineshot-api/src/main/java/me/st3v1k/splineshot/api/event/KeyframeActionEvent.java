package me.st3v1k.splineshot.api.event;

import me.st3v1k.splineshot.action.KeyframeAction;
import me.st3v1k.splineshot.path.CameraPath;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Fired before each {@link KeyframeAction} is executed for a player.
 *
 * <p>Cancelling this event prevents the action from executing, allowing external plugins
 * to intercept or override any keyframe action without modifying the cinematic files.
 *
 * <p>This event fires on the same region thread as the cinematic tick, so handlers
 * must not perform heavy blocking operations.
 */
public class KeyframeActionEvent extends Event implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final CameraPath path;
    private final int keyframeIndex;
    private final KeyframeAction action;
    private boolean cancelled;

    public KeyframeActionEvent(Player player, CameraPath path,
                               int keyframeIndex, KeyframeAction action) {
        this.player = player;
        this.path = path;
        this.keyframeIndex = keyframeIndex;
        this.action = action;
    }

    /** The player watching the cinematic. */
    public Player getPlayer() {
        return player;
    }

    /** The path being played. */
    public CameraPath getPath() {
        return path;
    }

    /** Index of the keyframe whose action is about to fire. */
    public int getKeyframeIndex() {
        return keyframeIndex;
    }

    /** The action that is about to be executed. */
    public KeyframeAction getAction() {
        return action;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancel) {
        this.cancelled = cancel;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
