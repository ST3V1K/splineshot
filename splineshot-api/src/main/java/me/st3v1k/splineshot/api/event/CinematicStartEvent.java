package me.st3v1k.splineshot.api.event;

import me.st3v1k.splineshot.api.cinematic.ActiveCinematic;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/** Fired before a cinematic starts for a player. Cancellable. */
public class CinematicStartEvent extends Event implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final ActiveCinematic cinematic;
    private boolean cancelled;

    public CinematicStartEvent(Player player, ActiveCinematic cinematic) {
        this.player = player;
        this.cinematic = cinematic;
    }

    public Player getPlayer() {
        return player;
    }

    public ActiveCinematic getCinematic() {
        return cinematic;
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
