package com.itmecasey.modjs.data;

import com.itmecasey.modjs.pack.GeneratedData;
import com.itmecasey.modjs.script.ScriptManager;
import com.itmecasey.modjs.script.ScriptType;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Loads registries again, without the ModJS files that broke them, until the load works or the errors are not ModJS's. The
 * loader mixins call {@link #record} where the game collects its errors, and {@link #now} or {@link #later} around the load.
 */
public final class BrokenDataRetry {
    private static final Logger LOGGER = LoggerFactory.getLogger("modjs");
    private static final ThreadLocal<Boolean> INSIDE = new ThreadLocal<>();
    private static final ThreadLocal<Map<String, Throwable>> LAST = new ThreadLocal<>();
    private static final Map<Throwable, Map<String, Throwable>> BY_REPORT = Collections.synchronizedMap(new WeakHashMap<>());

    private BrokenDataRetry() {
    }

    /** True while a load started here runs its setup, so that the mixin lets that call through. */
    public static boolean inside() {
        return INSIDE.get() != null;
    }

    /** Keeps the loader's errors. {@code report} is the exception the loader throws for them, or null when it is thrown on this thread. */
    public static void record(Map<?, ? extends Throwable> errors, Throwable report) {
        Map<String, Throwable> copy = new HashMap<>();
        errors.forEach((key, error) -> copy.put(String.valueOf(key), error));
        if (report == null) {
            LAST.set(copy);
        } else {
            BY_REPORT.put(report, copy);
        }
    }

    /** For a loader that returns its result. {@code loading} holds the registry keys being loaded, as text. */
    public static <T> T now(Collection<String> loading, Supplier<T> load) {
        while (true) {
            LAST.remove();
            try {
                return call(load);
            } catch (RuntimeException e) {
                Map<String, Throwable> errors = LAST.get();
                if (errors == null || !skip(errors, loading)) {
                    throw e;
                }
            } finally {
                LAST.remove();
            }
        }
    }

    /** For a loader that returns a future. */
    public static <T> CompletableFuture<T> later(Collection<String> loading, Supplier<CompletableFuture<T>> load) {
        return call(load).handle((value, failure) -> {
            if (failure == null) {
                return CompletableFuture.completedFuture(value);
            }
            Throwable cause = failure;
            while (cause instanceof CompletionException && cause.getCause() != null) {
                cause = cause.getCause();
            }
            Map<String, Throwable> errors = BY_REPORT.remove(cause);
            if (errors == null || !skip(errors, loading)) {
                return CompletableFuture.<T>failedFuture(cause);
            }
            return later(loading, load);
        }).thenCompose(next -> next);
    }

    private static <T> T call(Supplier<T> load) {
        INSIDE.set(true);
        try {
            return load.get();
        } finally {
            INSIDE.remove();
        }
    }

    private static boolean skip(Map<String, Throwable> errors, Collection<String> loading) {
        List<String> ids = loading.stream().map(BrokenDataRetry::id).toList();
        List<String> messages = BrokenData.drop(GeneratedData.SERVER, errors, ids);
        for (String message : messages) {
            LOGGER.error("ModJS: {}", message);
            ScriptManager.of(ScriptType.SERVER).addError(message);
        }
        if (!messages.isEmpty()) {
            LOGGER.warn("ModJS: loading the registries again without {} broken file(s)", messages.size());
        }
        return !messages.isEmpty();
    }

    /** {@code ResourceKey[minecraft:root / minecraft:loot_table]} is the registry {@code minecraft:loot_table}. */
    private static String id(String registryKey) {
        int start = registryKey.indexOf(" / ");
        return start < 0 ? registryKey : registryKey.substring(start + 3, registryKey.length() - 1);
    }
}
