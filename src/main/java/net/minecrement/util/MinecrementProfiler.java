package net.minecrement.util;

import net.bytebuddy.asm.Advice;
import net.minestom.server.MinecraftServer;
import net.minestom.server.timer.TaskSchedule;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;

/**
 * A lightweight sampling profiler. A ByteBuddy {@link ProfilerAdvice} woven into instrumented methods
 * accumulates per-class time spent, and a scheduled task prints (and resets) a percentage breakdown
 * every 60 seconds. The {@link #ENTERED} guard prevents the advice from recursively profiling its own
 * recording calls.
 */
public class MinecrementProfiler {
    public static final Map<String, LongAdder> classMetrics = new ConcurrentHashMap<>();

    /** Re-entrancy guard so the advice does not profile its own recording path. */
    public static final ThreadLocal<Boolean> ENTERED = ThreadLocal.withInitial(() -> false);

    /**
     * ByteBuddy advice woven into instrumented methods: records the wall-clock time each call spends,
     * attributed to its declaring class.
     */
    public static class ProfilerAdvice {
        @Advice.OnMethodEnter
        public static long onEnter() {
            return System.nanoTime();
        }

        @Advice.OnMethodExit(onThrowable = Throwable.class)
        public static void onExit(@Advice.Enter long startTime,
                                  @Advice.Origin("#t") String className) {
            if (ENTERED.get()) return;

            try {
                ENTERED.set(true);
                long duration = System.nanoTime() - startTime;
                MinecrementProfiler.record(className, duration);
            } finally {
                ENTERED.set(false);
            }
        }
    }

    /**
     * Adds a duration sample to a class's running total.
     *
     * @param className the class the time is attributed to
     * @param nanos     the duration in nanoseconds
     */
    public static void record(String className, long nanos) {
        classMetrics.computeIfAbsent(className, k -> new LongAdder()).add(nanos);
    }

    /**
     * Starts the repeating task that prints and resets the profiler report every 60 seconds.
     */
    public static void init() {
        MinecraftServer.getSchedulerManager().submitTask(() -> {
            printAndReset();
            return TaskSchedule.seconds(60);
        });
    }

    /**
     * Prints each class's share of the total profiled time over the last window (those above 0.1%) and
     * resets the accumulators. Does nothing if no time has been recorded.
     */
    public static void printAndReset() {
        long totalNanos = classMetrics.values().stream().mapToLong(LongAdder::sum).sum();

        if (totalNanos == 0) {
            return;
        }

        System.out.println("=== [Minecrement Profiler - 60s Report] ===");

        classMetrics.entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue().sum(), a.getValue().sum()))
                .forEach(entry -> {
                    long spent = entry.getValue().sumThenReset();
                    double percent = (spent * 100.0) / totalNanos;

                    if (percent > 0.1) {
                        System.out.printf("[%s] Usage: %.2f%%\n", entry.getKey(), percent);
                    }
                });
        System.out.println("===========================================");
    }
}