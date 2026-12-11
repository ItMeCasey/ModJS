package com.itmecasey.modjs.registry;

import org.mozilla.javascript.Context;

/**
 * Configuration for a simple particle type created by {@code StartupEvents.registry('particle_type', ...)}. The pictures come from the
 * pack ({@code assets/<namespace>/textures/particle/<id>.png}, or numbered frames {@code <id>_0.png}, {@code <id>_1.png} and so on);
 * ModJS writes the {@code particles/<id>.json} that lists them.
 */
public final class ParticleTypeBuilderJS {
    private final String id;
    private final String namespace;
    private boolean alwaysShow;
    private int lifetime = 20;
    private float gravity;
    private float scale = 0.1f;

    ParticleTypeBuilderJS(String rawId) {
        RegistryNames.Id parsed = RegistryNames.parse(rawId);
        this.namespace = parsed.namespace();
        this.id = parsed.path();
    }

    public String id() {
        return id;
    }

    public String namespace() {
        return namespace;
    }

    public String fullId() {
        return namespace + ":" + id;
    }

    /** True when the particle shows even when the player's particle setting is Decreased or Minimal. */
    public boolean isAlwaysShow() {
        return alwaysShow;
    }

    public int lifetime() {
        return lifetime;
    }

    public float gravity() {
        return gravity;
    }

    public float scale() {
        return scale;
    }

    private RuntimeException problem(IllegalArgumentException e) {
        return Context.reportRuntimeError("particle type " + fullId() + ": " + e.getMessage());
    }

    /** Shows the particle at any particle setting and from further away. */
    public ParticleTypeBuilderJS alwaysShow(boolean alwaysShow) {
        this.alwaysShow = alwaysShow;
        return this;
    }

    /** How many ticks a particle lasts (1 to 1200, default 20). The frames play over this time. */
    public ParticleTypeBuilderJS lifetime(int ticks) {
        try {
            this.lifetime = ContentRules.intRange(ticks, 1, 1200, "lifetime");
        } catch (IllegalArgumentException e) {
            throw problem(e);
        }
        return this;
    }

    /** How fast the particle falls (negative rises), -1 to 1, default 0. */
    public ParticleTypeBuilderJS gravity(double gravity) {
        try {
            this.gravity = ContentRules.range(gravity, -1.0, 1.0, "gravity");
        } catch (IllegalArgumentException e) {
            throw problem(e);
        }
        return this;
    }

    /** The size of the particle in blocks, 0.01 to 2, default 0.1. */
    public ParticleTypeBuilderJS scale(double scale) {
        try {
            this.scale = ContentRules.range(scale, 0.01, 2.0, "scale");
        } catch (IllegalArgumentException e) {
            throw problem(e);
        }
        return this;
    }
}
