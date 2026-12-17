package com.itmecasey.modjs.fabric;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * ModJS's own small event bus on Fabric. {@link FabricEvents}, the client hooks and the mixins post the events in
 * {@code fabric.event}; the bridges listen here, so they read like the ones in the NeoForge module.
 */
public final class Bus {
    private static final Map<Class<?>, List<Consumer<?>>> LISTENERS = new ConcurrentHashMap<>();

    private Bus() {
    }

    public static <E> void on(Class<E> type, Consumer<? super E> listener) {
        LISTENERS.computeIfAbsent(type, key -> new CopyOnWriteArrayList<>()).add(listener);
    }

    /** Runs the listeners in registration order. A cancelled event reaches no further listeners, as on NeoForge. */
    @SuppressWarnings("unchecked")
    public static <E> E post(E event) {
        List<Consumer<?>> listeners = LISTENERS.get(event.getClass());
        if (listeners != null) {
            for (Consumer<?> listener : listeners) {
                if (event instanceof com.itmecasey.modjs.fabric.event.Cancellable c && c.isCanceled()) {
                    break;
                }
                ((Consumer<E>) listener).accept(event);
            }
        }
        return event;
    }
}
