package com.hexvane.cozytalesranching;

import com.hypixel.hytale.logger.HytaleLogger;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Delayed and periodic tasks for the mod.
 * <p>
 * Game 0.8 removed {@code HytaleServer.SCHEDULED_EXECUTOR}. Plugins schedule through their own
 * {@code TaskRegistry}, which cancels its tasks when the plugin shuts down and refuses new ones while the plugin is
 * not enabled. The old executor never refused, so a refusal here is dropped (logged at FINE) rather than thrown into
 * a tick system or command. Tasks run on a pool thread; hand world work to the world with {@code world.execute}.
 */
public final class RanchScheduler {
    private static final HytaleLogger LOG = HytaleLogger.forEnclosingClass();

    private RanchScheduler() {}

    @Nullable
    public static ScheduledFuture<?> schedule(@Nonnull Runnable task, long delay, @Nonnull TimeUnit unit) {
        CozyTalesRanchingPlugin plugin = CozyTalesRanchingPlugin.get();
        if (plugin == null) return dropped("plugin not running");
        try {
            return plugin.getTaskRegistry().schedule(quiet(task), delay, unit);
        } catch (RejectedExecutionException notRunning) {
            return dropped(notRunning.getMessage());
        }
    }

    @Nullable
    public static ScheduledFuture<?> scheduleAtFixedRate(@Nonnull Runnable task, long initialDelay, long period, @Nonnull TimeUnit unit) {
        CozyTalesRanchingPlugin plugin = CozyTalesRanchingPlugin.get();
        if (plugin == null) return dropped("plugin not running");
        try {
            return plugin.getTaskRegistry().scheduleAtFixedRate(quiet(task), initialDelay, period, unit);
        } catch (RejectedExecutionException notRunning) {
            return dropped(notRunning.getMessage());
        }
    }

    /**
     * A task that hands work to a world with {@code world.execute} throws {@link IllegalThreadStateException} once
     * that world stops. The old executor swallowed it; the registry logs every task failure at SEVERE, which turned a
     * normal shutdown into errors (seen in Aetherhaven). Only that case is dropped.
     */
    @Nonnull
    private static Runnable quiet(@Nonnull Runnable task) {
        return () -> {
            try {
                task.run();
            } catch (RuntimeException e) {
                Throwable cause = e instanceof IllegalThreadStateException ? e : e.getCause();
                if (!(cause instanceof IllegalThreadStateException)) throw e;
                LOG.atFine().log("Ranch task skipped, its world is stopping: %s", cause.getMessage());
            }
        };
    }

    @Nullable
    private static ScheduledFuture<?> dropped(@Nullable String why) {
        LOG.atFine().log("Ranch task not scheduled: %s", why);
        return null;
    }
}
