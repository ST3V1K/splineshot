package me.st3v1k.splineshot.plugin.scheduler;

/** A cancellable task handle returned by SchedulerAdapter. */
public interface ScheduledTask {
    void cancel();

    boolean isCancelled();
}
