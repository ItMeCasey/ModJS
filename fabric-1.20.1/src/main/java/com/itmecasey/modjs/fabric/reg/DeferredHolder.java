package com.itmecasey.modjs.fabric.reg;

import java.util.function.Supplier;

/** A registry entry that exists once its {@link DeferredRegister} has run. */
public final class DeferredHolder<R, T extends R> implements Supplier<T> {
    private T value;

    private net.minecraft.core.Holder<R> holder;

    void bind(T value, net.minecraft.core.Holder<R> holder) {
        this.value = value;
        this.holder = holder;
    }

    /** The registry's own holder of the entry, for the game's APIs that take one. */
    public net.minecraft.core.Holder<R> holder() {
        get();
        return holder;
    }

    @Override
    public T get() {
        if (value == null) {
            throw new IllegalStateException("Registry entry used before it was registered");
        }
        return value;
    }
}
