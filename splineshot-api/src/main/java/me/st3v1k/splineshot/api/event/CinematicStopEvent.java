package me.st3v1k.splineshot.api.event;

import me.st3v1k.splineshot.api.cinematic.ActiveCinematic;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/** Fired after a cinematic stops for a player. */
public class CinematicStopEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    public enum Reason {FINISHED, PLAYER_QUIT, INTERRUPTED}

    private final Player player;
    private final ActiveCinematic cinematic;
    private final Reason reason;

    public CinematicStopEvent(Player player, ActiveCinematic cinematic, Reason reason) {
        this.player = player;
        this.cinematic = cinematic;
        this.reason = reason;
    }

    public Player getPlayer() {
        return player;
    }

    public ActiveCinematic getCinematic() {
        return cinematic;
    }

    public Reason getReason() {
        return reason;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
