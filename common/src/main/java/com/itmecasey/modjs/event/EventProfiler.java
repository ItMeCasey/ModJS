package com.itmecasey.modjs.event;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;

/**
 * Lightweight opt-in script event profiler ({@code /modjs profile on|off|report|reset}).
 * Zero allocation and near-zero overhead when disabled (single volatile boolean read).
 */
public final class EventProfiler {
    public static final class Stats {
        public final String key;
        private final LongAdder calls = new LongAdder();
        private final LongAdder totalNanos = new LongAdder();
        private final AtomicLong maxNanos = new AtomicLong();

        Stats(String key) {
            this.key = key;
        }

        void add(long nanos) {
            calls.increment();
            totalNanos.add(nanos);
            long prev;
            do {
                prev = maxNanos.get();
                if (nanos <= prev) {
                    break;
                }
            } while (!maxNanos.compareAndSet(prev, nanos));
        }

        public long calls() {
            return calls.sum();
        }

        public double totalMs() {
            return totalNanos.sum() / 1_000_000.0;
        }

        public double avgMs() {
            long c = calls.sum();
            return c == 0 ? 0.0 : totalMs() / c;
        }

        public double maxMs() {
            return maxNanos.get() / 1_000_000.0;
        }
    }

    private static volatile boolean enabled;
    private static final Map<String, Stats> STATS = new ConcurrentHashMap<>();

    private EventProfiler() {
    }

    public static boolean enabled() {
        return enabled;
    }

    public static void start() {
        enabled = true;
    }

    public static void stop() {
        enabled = false;
    }

    public static void reset() {
        STATS.clear();
    }

    public static void record(String key, long nanos) {
        if (!enabled || nanos < 0) {
            return;
        }
        STATS.computeIfAbsent(key, Stats::new).add(nanos);
    }

    /** Returns up to {@code limit} hottest event keys sorted by total execution time descending. */
    public static List<Stats> top(int limit) {
        List<Stats> list = new ArrayList<>(STATS.values());
        list.sort(Comparator.comparingDouble(Stats::totalMs).reversed());
        return list.size() > limit ? list.subList(0, limit) : list;
    }

    /** Formats a readable report for chat or logs. */
    public static List<String> report(int limit) {
        List<Stats> top = top(limit);
        if (top.isEmpty()) {
            return List.of("ModJS profiler: no samples recorded" + (enabled ? " yet." : " (profiling is off; use /modjs profile on)."));
        }
        List<String> lines = new ArrayList<>(top.size() + 1);
        lines.add("ModJS profiler (" + (enabled ? "ON" : "OFF") + ") - top " + top.size() + " event(s):");
        for (Stats s : top) {
            lines.add(String.format(java.util.Locale.ROOT, "  %s: %.2fms total, %.3fms avg, %.2fms max (%d calls)",
                s.key, s.totalMs(), s.avgMs(), s.maxMs(), s.calls()));
        }
        return lines;
    }
}
