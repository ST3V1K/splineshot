package me.st3v1k.splineshot.plugin.scheduler;

import org.bukkit.Location;
import org.bukkit.entity.Entity;

/** Abstracts Bukkit and Folia schedulers so the rest of the plugin never needs to check isFolia. */
public interface SchedulerAdapter {

    /** Schedules a repeating task on the global region scheduler (Folia-safe for all-player iteration). */
    ScheduledTask runGlobalTimer(Runnable task, long delayTicks, long periodTicks);

    ScheduledTask runEntityTimer(Entity entity, Runnable task, long delayTicks, long periodTicks);

    ScheduledTask runLocationTimer(Location location, Runnable task, long delayTicks, long periodTicks);

    /** Run {@code task} once on the region thread that owns {@code location}. */
    void runAtLocation(Location location, Runnable task);

    void runNextTick(Runnable task);

    void runAsync(Runnable task);

    /** Teleport an entity safely — async on Folia, sync on Bukkit. */
    void teleport(Entity entity, Location location);

    void cancelAll();
}