package me.st3v1k.splineshot.plugin.scheduler;

import lombok.RequiredArgsConstructor;
import me.st3v1k.splineshot.plugin.SplineShotPlugin;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.List;

@RequiredArgsConstructor
public class BukkitSchedulerAdapter implements SchedulerAdapter {

    private final SplineShotPlugin plugin;
    private final List<BukkitTask> tasks = new ArrayList<>();

    @Override
    public ScheduledTask runGlobalTimer(Runnable task, long delayTicks, long periodTicks) {
        BukkitTask t = plugin.getServer().getScheduler().runTaskTimer(plugin, task, delayTicks, periodTicks);
        tasks.add(t);
        return wrap(t);
    }

    @Override
    public ScheduledTask runEntityTimer(Entity entity, Runnable task, long delayTicks, long periodTicks) {
        BukkitTask t = plugin.getServer().getScheduler().runTaskTimer(plugin, task, delayTicks, periodTicks);
        tasks.add(t);
        return wrap(t);
    }

    @Override
    public ScheduledTask runLocationTimer(Location location, Runnable task, long delayTicks, long periodTicks) {
        BukkitTask t = plugin.getServer().getScheduler().runTaskTimer(plugin, task, delayTicks, periodTicks);
        tasks.add(t);
        return wrap(t);
    }

    @Override
    public void runAtLocation(Location location, Runnable task) {
        plugin.getServer().getScheduler().runTask(plugin, task);
    }

    @Override
    public void runNextTick(Runnable task) {
        plugin.getServer().getScheduler().runTask(plugin, task);
    }

    @Override
    public void runAsync(Runnable task) {
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, task);
    }

    @Override
    public void teleport(Entity entity, Location location) {
        entity.teleport(location);
    }

    @Override
    public void cancelAll() {
        tasks.forEach(BukkitTask::cancel);
        tasks.clear();
    }

    private ScheduledTask wrap(BukkitTask t) {
        return new ScheduledTask() {
            @Override
            public void cancel() {
                t.cancel();
                tasks.remove(t); // prune immediately so the list doesn't grow unbounded
            }

            @Override
            public boolean isCancelled() {
                return t.isCancelled();
            }
        };
    }
}
