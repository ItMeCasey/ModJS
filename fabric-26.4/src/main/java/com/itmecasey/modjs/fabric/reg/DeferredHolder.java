package com.itmecasey.modjs.fabric.reg;

import java.util.function.Supplier;

/** A registry entry that exists once its {@link DeferredRegister} has run. */
public final class DeferredHolder<R, T extends R> implements Supplier<T> {
    private T value;

    void bind(T value) {
        this.value = value;
    }

    @Override
    public T get() {
        if (value == null) {
            throw new IllegalStateException("Registry entry used before it was registered");
        }
        return value;
    }
}
