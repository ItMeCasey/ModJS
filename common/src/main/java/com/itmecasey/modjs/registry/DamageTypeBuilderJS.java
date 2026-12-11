package com.itmecasey.modjs.registry;

import org.mozilla.javascript.Context;

/**
 * Configuration for a damage type created by {@code StartupEvents.registry('damage_type', ...)}. A damage type is data in every version
 * since 1.19.4; ModJS writes {@code data/<namespace>/damage_type/<id>.json} and the death message lang lines.
 */
public final class DamageTypeBuilderJS {
    private final String id;
    private final String namespace;
    private float exhaustion = 0.0f;
    private String scaling = "when_caused_by_living_non_player";
    private String effects = "hurt";
    private String messageId;
    private String deathMessage;

    DamageTypeBuilderJS(String rawId) {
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

    public float exhaustion() {
        return exhaustion;
    }

    public String scaling() {
        return scaling;
    }

    public String effects() {
        return effects;
    }

    /** The id the death message is built from ({@code death.attack.<messageId>}); the path of the id with {@code /} as {@code _} unless set. */
    public String messageId() {
        return messageId != null ? messageId : id.replace('/', '_');
    }

    /** The death message text with {@code %1$s} for the victim and {@code %2$s} for the attacker, or null when the script gave none. */
    public String deathMessage() {
        return deathMessage;
    }

    private RuntimeException problem(IllegalArgumentException e) {
        return Context.reportRuntimeError("damage type " + fullId() + ": " + e.getMessage());
    }

    /** The hunger the damage costs a player, 0 to 10, default 0. */
    public DamageTypeBuilderJS exhaustion(double exhaustion) {
        try {
            this.exhaustion = ContentRules.range(exhaustion, 0.0, 10.0, "exhaustion");
        } catch (IllegalArgumentException e) {
            throw problem(e);
        }
        return this;
    }

    /** {@code never}, {@code when_caused_by_living_non_player} (the default) or {@code always}: whether the damage grows with the difficulty. */
    public DamageTypeBuilderJS scaling(String scaling) {
        try {
            this.scaling = ContentRules.scaling(scaling);
        } catch (IllegalArgumentException e) {
            throw problem(e);
        }
        return this;
    }

    /** The hurt sound: {@code hurt} (the default), {@code thorns}, {@code drowning}, {@code burning}, {@code poking} or {@code freezing}. */
    public DamageTypeBuilderJS effects(String effects) {
        try {
            this.effects = ContentRules.damageEffects(effects);
        } catch (IllegalArgumentException e) {
            throw problem(e);
        }
        return this;
    }

    /** The word the death message key is built from: {@code messageId('frostbite')} uses {@code death.attack.frostbite}. */
    public DamageTypeBuilderJS messageId(String messageId) {
        if (messageId == null || !messageId.matches("[A-Za-z0-9_.]+")) {
            throw problem(new IllegalArgumentException("The message id uses letters, digits, _ and ., got '" + messageId + "'"));
        }
        this.messageId = messageId;
        return this;
    }

    /** The death message text: {@code '%1$s froze solid'} (%1$s is the victim, %2$s the attacker when there is one). */
    public DamageTypeBuilderJS deathMessage(String text) {
        if (text == null || text.isBlank()) {
            throw problem(new IllegalArgumentException("The death message cannot be empty"));
        }
        this.deathMessage = text;
        return this;
    }
}
