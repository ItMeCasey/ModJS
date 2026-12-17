package com.itmecasey.modjs.fabric.event;

/** Base of the events a script can cancel. */
public abstract class Cancellable {
    private boolean canceled;

    public boolean isCanceled() {
        return canceled;
    }

    public void setCanceled(boolean canceled) {
        this.canceled = canceled;
    }
}
