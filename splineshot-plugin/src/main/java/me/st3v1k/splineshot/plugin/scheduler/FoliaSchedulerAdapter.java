package me.st3v1k.splineshot.plugin.scheduler;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import lombok.RequiredArgsConstructor;
import me.st3v1k.splineshot.plugin.SplineShotPlugin;
import org.bukkit.Location;
import org.bukkit.entity.Entity;

import java.util.ArrayList;
import java.util.List;

@RequiredArgsConstructor
public class FoliaSchedulerAdapter implements me.st3v1k.splineshot.plugin.scheduler.SchedulerAdapter {

    private final SplineShotPlugin plugin;
    private final List<ScheduledTask> tasks = new ArrayList<>();

    @Override
    public me.st3v1k.splineshot.plugin.scheduler.ScheduledTask runGlobalTimer(
            Runnable task, long delayTicks, long periodTicks) {
        ScheduledTask t = plugin.getServer().getGlobalRegionScheduler().runAtFixedRate(
                plugin, st -> task.run(), delayTicks, periodTicks);
        if (t != null) tasks.add(t);
        return wrap(t);
    }

    @Override
    public me.st3v1k.splineshot.plugin.scheduler.ScheduledTask runEntityTimer(
            Entity entity, Runnable task, long delayTicks, long periodTicks) {
        ScheduledTask t = entity.getScheduler().runAtFixedRate(
                plugin, st -> task.run(), null, delayTicks, periodTicks);
        if (t != null) tasks.add(t);
        return wrap(t);
    }

    @Override
    public me.st3v1k.splineshot.plugin.scheduler.ScheduledTask runLocationTimer(
            Location location, Runnable task, long delayTicks, long periodTicks) {
        ScheduledTask t = plugin.getServer().getRegionScheduler().runAtFixedRate(
                plugin, location, st -> task.run(), delayTicks, periodTicks);
        tasks.add(t);
        return wrap(t);
    }

    @Override
    public void runAtLocation(Location location, Runnable task) {
        plugin.getServer().getRegionScheduler().run(plugin, location, st -> task.run());
    }

    @Override
    public void runNextTick(Runnable task) {
        plugin.getServer().getGlobalRegionScheduler().run(plugin, st -> task.run());
    }

    @Override
    public void runAsync(Runnable task) {
        plugin.getServer().getAsyncScheduler().runNow(plugin, st -> task.run());
    }

    @Override
    public void teleport(Entity entity, Location location) {
        entity.teleportAsync(location);
    }

    @Override
    public void cancelAll() {
        tasks.forEach(ScheduledTask::cancel);
        tasks.clear();
    }

    private me.st3v1k.splineshot.plugin.scheduler.ScheduledTask wrap(ScheduledTask t) {
        return new me.st3v1k.splineshot.plugin.scheduler.ScheduledTask() {
            @Override
            public void cancel() {
                if (t != null) t.cancel();
            }

            @Override
            public boolean isCancelled() {
                return t == null || t.isCancelled();
            }
        };
    }
}