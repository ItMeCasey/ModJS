package com.itmecasey.modjs.registry;

import org.mozilla.javascript.Context;

import java.util.ArrayList;
import java.util.List;

/**
 * Configuration for an enchantment created by {@code StartupEvents.registry('enchantment', ...)}. Enchantments are data from Minecraft
 * 1.21 on; ModJS writes {@code data/<namespace>/enchantment/<id>.json} (and the tags that put it in the enchanting table and the trades).
 * On older versions creating one is an error.
 */
public final class EnchantmentBuilderJS {
    /** A cost that grows with the level: {@code base + perLevelAboveFirst * (level - 1)}. */
    public record Cost(int base, int perLevelAboveFirst) {
    }

    /** An attribute change while the enchanted item is in its slot; the amount is {@code base + perLevelAboveFirst * (level - 1)}. */
    public record AttributeChange(String attribute, double base, double perLevelAboveFirst, String operation) {
    }

    /** Items or enchantments given as one tag ({@code #minecraft:enchantable/weapon}) or a list of ids. */
    public record IdSet(String tag, List<String> ids) {
        public boolean isEmpty() {
            return tag == null && ids.isEmpty();
        }
    }

    private final String id;
    private final String namespace;
    private String displayName;
    private int maxLevel = 1;
    private int weight = 10;
    private int anvilCost = 2;
    private Cost minCost = new Cost(1, 11);
    private Cost maxCost = new Cost(21, 11);
    private final List<String> slots = new ArrayList<>();
    private IdSet supportedItems = new IdSet(null, List.of());
    private IdSet primaryItems = new IdSet(null, List.of());
    private IdSet exclusiveWith = new IdSet(null, List.of());
    private double damageBase;
    private double damagePerLevel;
    private boolean hasDamage;
    private final List<AttributeChange> attributes = new ArrayList<>();
    private boolean inEnchantingTable = true;
    private boolean tradeable = true;

    EnchantmentBuilderJS(String rawId) {
        if (!com.itmecasey.modjs.script.PlatformBinding.atLeast(1, 21)) {
            throw Context.reportRuntimeError("Enchantments are data-driven from Minecraft 1.21 on; this is Minecraft "
                + new com.itmecasey.modjs.script.PlatformBinding().getMcVersion() + ", so StartupEvents.registry('enchantment') is not available here");
        }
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

    public String displayName() {
        return displayName != null ? displayName : RegistryNames.titleCase(id);
    }

    /** The lang key of the name: {@code enchantment.modjs.frostbite_touch}. */
    public String nameKey() {
        return "enchantment." + namespace + "." + id.replace('/', '.');
    }

    public int maxLevel() {
        return maxLevel;
    }

    public int weight() {
        return weight;
    }

    public int anvilCost() {
        return anvilCost;
    }

    public Cost minCost() {
        return minCost;
    }

    public Cost maxCost() {
        return maxCost;
    }

    /** The slot groups the enchantment works in; {@code any} when the script gave none. */
    public List<String> slotGroups() {
        return slots.isEmpty() ? List.of("any") : slots;
    }

    public IdSet supportedItemSet() {
        return supportedItems;
    }

    public IdSet primaryItemSet() {
        return primaryItems;
    }

    public IdSet exclusiveSet() {
        return exclusiveWith;
    }

    public boolean hasDamageBonus() {
        return hasDamage;
    }

    public double damageBase() {
        return damageBase;
    }

    public double damagePerLevel() {
        return damagePerLevel;
    }

    public List<AttributeChange> attributes() {
        return attributes;
    }

    public boolean isInEnchantingTable() {
        return inEnchantingTable;
    }

    public boolean isTradeable() {
        return tradeable;
    }

    /** What is wrong with the finished enchantment, or null. */
    public String problem() {
        if (supportedItems.isEmpty()) {
            return "enchantment " + fullId() + ": supportedItems is required (a tag such as '#minecraft:enchantable/weapon' or item ids)";
        }
        if (minCost.base() > maxCost.base()) {
            return "enchantment " + fullId() + ": the maximum cost base is lower than the minimum cost base";
        }
        return null;
    }

    private RuntimeException problem(IllegalArgumentException e) {
        return Context.reportRuntimeError("enchantment " + fullId() + ": " + e.getMessage());
    }

    /** One id set for the {@code supported_items}, {@code primary_items} and {@code exclusive_set} fields. */
    private static IdSet idSet(String[] raw, String what) {
        if (raw == null || raw.length == 0) {
            throw new IllegalArgumentException("Give at least one " + what + " (or one tag)");
        }
        List<String> ids = new ArrayList<>();
        String tag = null;
        for (String value : raw) {
            if (value != null && value.trim().startsWith("#")) {
                if (raw.length > 1) {
                    throw new IllegalArgumentException("A tag stands alone: use '" + value.trim() + "' as the only " + what + ", or list ids");
                }
                tag = "#" + EffectRules.resourceId(value.trim().substring(1), what + " tag");
            } else {
                String full = EffectRules.resourceId(value, what);
                if (ids.contains(full)) {
                    throw new IllegalArgumentException("The " + what + " " + full + " is listed twice");
                }
                ids.add(full);
            }
        }
        return new IdSet(tag, List.copyOf(ids));
    }

    public EnchantmentBuilderJS displayName(String name) {
        this.displayName = name;
        return this;
    }

    /** The highest level, 1 to 255. */
    public EnchantmentBuilderJS maxLevel(int level) {
        try {
            this.maxLevel = ContentRules.intRange(level, 1, 255, "maximum level");
        } catch (IllegalArgumentException e) {
            throw problem(e);
        }
        return this;
    }

    /** How often the enchanting table and loot pick it compared to others, 1 to 1024 (common vanilla ones are 10, rare ones 1 to 5). */
    public EnchantmentBuilderJS weight(int weight) {
        try {
            this.weight = ContentRules.intRange(weight, 1, 1024, "weight");
        } catch (IllegalArgumentException e) {
            throw problem(e);
        }
        return this;
    }

    /** What combining it in an anvil costs per level, 0 or more. */
    public EnchantmentBuilderJS anvilCost(int cost) {
        try {
            this.anvilCost = ContentRules.intRange(cost, 0, 1000, "anvil cost");
        } catch (IllegalArgumentException e) {
            throw problem(e);
        }
        return this;
    }

    /** The lowest enchanting power that offers level N: {@code base + perLevelAboveFirst * (N - 1)}. */
    public EnchantmentBuilderJS minCost(int base, int perLevelAboveFirst) {
        this.minCost = new Cost(base, perLevelAboveFirst);
        return this;
    }

    /** The highest enchanting power that offers level N: {@code base + perLevelAboveFirst * (N - 1)}. */
    public EnchantmentBuilderJS maxCost(int base, int perLevelAboveFirst) {
        this.maxCost = new Cost(base, perLevelAboveFirst);
        return this;
    }

    /** The equipment slots it works in: {@code any}, {@code mainhand}, {@code offhand}, {@code hand}, {@code feet}, {@code legs}, {@code chest}, {@code head}, {@code armor}, {@code body}, {@code saddle}. */
    public EnchantmentBuilderJS slots(String... names) {
        try {
            if (names == null || names.length == 0) {
                throw new IllegalArgumentException("slots needs at least one slot");
            }
            slots.clear();
            for (String name : names) {
                String slot = ContentRules.slotGroup(name);
                if (!slots.contains(slot)) {
                    slots.add(slot);
                }
            }
        } catch (IllegalArgumentException e) {
            throw problem(e);
        }
        return this;
    }

    /** The items it can be put on: one item tag ({@code '#minecraft:enchantable/weapon'}) or a list of item ids. */
    public EnchantmentBuilderJS supportedItems(String... items) {
        try {
            this.supportedItems = idSet(items, "item");
        } catch (IllegalArgumentException e) {
            throw problem(e);
        }
        return this;
    }

    /** The items the enchanting table offers it for (a subset of the supported items); the supported items when not set. */
    public EnchantmentBuilderJS primaryItems(String... items) {
        try {
            this.primaryItems = idSet(items, "item");
        } catch (IllegalArgumentException e) {
            throw problem(e);
        }
        return this;
    }

    /** Enchantments it cannot be combined with: one enchantment tag or a list of enchantment ids. */
    public EnchantmentBuilderJS exclusiveWith(String... enchantments) {
        try {
            this.exclusiveWith = idSet(enchantments, "enchantment");
        } catch (IllegalArgumentException e) {
            throw problem(e);
        }
        return this;
    }

    /** Adds melee damage: {@code base + perLevelAboveFirst * (level - 1)} extra damage. */
    public EnchantmentBuilderJS damageBonus(double base, double perLevelAboveFirst) {
        try {
            this.damageBase = ContentRules.finite(base, "damage bonus");
            this.damagePerLevel = ContentRules.finite(perLevelAboveFirst, "damage bonus per level");
            this.hasDamage = true;
        } catch (IllegalArgumentException e) {
            throw problem(e);
        }
        return this;
    }

    /**
     * Changes an attribute of the wearer or holder while the item is in one of its slots: the amount is
     * {@code base + perLevelAboveFirst * (level - 1)}, {@code operation} is {@code add}, {@code multiply_base} or {@code multiply_total}.
     */
    public EnchantmentBuilderJS attribute(String attribute, double base, double perLevelAboveFirst, String operation) {
        try {
            String attributeId = EffectRules.resourceId(attribute, "attribute");
            String op = EffectRules.operation(operation);
            ContentRules.finite(base, "attribute amount");
            ContentRules.finite(perLevelAboveFirst, "attribute amount per level");
            for (AttributeChange existing : attributes) {
                if (existing.attribute().equals(attributeId)) {
                    throw new IllegalArgumentException("The attribute " + attributeId + " is already changed by this enchantment");
                }
            }
            attributes.add(new AttributeChange(attributeId, base, perLevelAboveFirst, op));
        } catch (IllegalArgumentException e) {
            throw problem(e);
        }
        return this;
    }

    public EnchantmentBuilderJS attribute(String attribute, double base, double perLevelAboveFirst) {
        return attribute(attribute, base, perLevelAboveFirst, "add");
    }

    /** Whether the enchanting table can offer it (default true). */
    public EnchantmentBuilderJS inEnchantingTable(boolean value) {
        this.inEnchantingTable = value;
        return this;
    }

    /** Whether librarian villagers can sell it as a book (default true). */
    public EnchantmentBuilderJS tradeable(boolean value) {
        this.tradeable = value;
        return this;
    }
}
