package com.itmecasey.modjs.registry;

import org.mozilla.javascript.Context;

import java.util.ArrayList;
import java.util.List;

/**
 * Configuration for a sound event created by {@code StartupEvents.registry('sound_event', ...)}. The audio comes from the pack
 * ({@code assets/<namespace>/sounds/<id>.ogg}); ModJS registers the event and writes the {@code sounds.json} entry.
 */
public final class SoundEventBuilderJS {
    private final String id;
    private final String namespace;
    private boolean stream;
    private float volume = 1.0f;
    private float pitch = 1.0f;
    private String subtitle;
    private final List<String> variants = new ArrayList<>();

    SoundEventBuilderJS(String rawId) {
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

    /** The full registry id, such as {@code modjs:chime}. */
    public String fullId() {
        return namespace + ":" + id;
    }

    public boolean isStream() {
        return stream;
    }

    public float volume() {
        return volume;
    }

    public float pitch() {
        return pitch;
    }

    /** The subtitle text, or null when the sound has none. */
    public String subtitle() {
        return subtitle;
    }

    /** The lang key of the subtitle: {@code subtitles.modjs.chime}. */
    public String subtitleKey() {
        return "subtitles." + namespace + "." + id.replace('/', '.');
    }

    /** The sound files this event picks from, as full ids ({@code modjs:chime} when no variants were given). */
    public List<String> files() {
        return variants.isEmpty() ? List.of(fullId()) : List.copyOf(variants);
    }

    private RuntimeException problem(IllegalArgumentException e) {
        return Context.reportRuntimeError("sound event " + fullId() + ": " + e.getMessage());
    }

    /** Streams the file from disk while it plays instead of loading it first; use it for long sounds and music. */
    public SoundEventBuilderJS stream(boolean stream) {
        this.stream = stream;
        return this;
    }

    /** The volume the file plays at, 0 to 2 (1 is the file's own volume). */
    public SoundEventBuilderJS volume(double volume) {
        try {
            this.volume = ContentRules.range(volume, 0.0, 2.0, "volume");
        } catch (IllegalArgumentException e) {
            throw problem(e);
        }
        return this;
    }

    /** The pitch the file plays at, 0.5 to 2 (1 is the file's own pitch). */
    public SoundEventBuilderJS pitch(double pitch) {
        try {
            this.pitch = ContentRules.range(pitch, 0.5, 2.0, "pitch");
        } catch (IllegalArgumentException e) {
            throw problem(e);
        }
        return this;
    }

    /** The text the subtitles show while it plays (it becomes a lang entry). */
    public SoundEventBuilderJS subtitle(String text) {
        this.subtitle = text == null || text.isBlank() ? null : text;
        return this;
    }

    /** Plays one of several files at random: {@code variants('chime_a', 'chime_b')} uses {@code sounds/chime_a.ogg} and {@code sounds/chime_b.ogg}. */
    public SoundEventBuilderJS variants(String... files) {
        try {
            if (files == null || files.length == 0) {
                throw new IllegalArgumentException("variants needs at least one file name");
            }
            for (String file : files) {
                String full = ContentRules.soundFile(file, namespace);
                if (variants.contains(full)) {
                    throw new IllegalArgumentException("The sound file " + full + " is already listed");
                }
                variants.add(full);
            }
        } catch (IllegalArgumentException e) {
            throw problem(e);
        }
        return this;
    }
}
