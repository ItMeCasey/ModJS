package com.itmecasey.modjs.registry;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.itmecasey.modjs.data.DataBuilder;
import com.itmecasey.modjs.event.EventGroups;
import com.itmecasey.modjs.format.VersionFormat;
import com.itmecasey.modjs.pack.GeneratedData;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Collects the content scripts declare in startup scripts and writes the assets and data it needs (models,
 * blockstates, lang, block loot tables). The actual game registration lives in {@code ContentRegistry}.
 */
public final class RegistryManager {
    public static final String NAMESPACE = "modjs";

    private static final Map<String, ItemBuilderJS> ITEMS = new LinkedHashMap<>();
    private static final Map<String, BlockBuilderJS> BLOCKS = new LinkedHashMap<>();
    private static final Map<String, ToolTierBuilderJS> TIERS = new LinkedHashMap<>();
    private static final Map<String, ArmorMaterialBuilderJS> ARMOR_MATERIALS = new LinkedHashMap<>();
    private static final Map<String, FluidBuilderJS> FLUIDS = new LinkedHashMap<>();
    private static final Map<String, CreativeTabBuilderJS> TABS = new LinkedHashMap<>();
    private static final Map<String, ProfessionBuilderJS> PROFESSIONS = new LinkedHashMap<>();
    private static final Map<String, EntityBuilderJS> ENTITIES = new LinkedHashMap<>();
    private static final Map<String, MobEffectBuilderJS> MOB_EFFECTS = new LinkedHashMap<>();
    private static final Map<String, PotionBuilderJS> POTIONS = new LinkedHashMap<>();
    private static final Map<String, SoundEventBuilderJS> SOUND_EVENTS = new LinkedHashMap<>();
    private static final Map<String, ParticleTypeBuilderJS> PARTICLE_TYPES = new LinkedHashMap<>();
    private static final Map<String, DamageTypeBuilderJS> DAMAGE_TYPES = new LinkedHashMap<>();
    private static final Map<String, EnchantmentBuilderJS> ENCHANTMENTS = new LinkedHashMap<>();
    private static final Map<String, RecipeTypeBuilderJS> RECIPE_TYPES = new LinkedHashMap<>();
    private static final Map<String, ProfessionBuilderJS> DIRECT_PROFESSIONS = new LinkedHashMap<>();
    private static final Map<String, com.itmecasey.modjs.unify.UnifyMaterials.Entry> UNIFY_ENTRIES = new LinkedHashMap<>();
    private static boolean contributorsInstalled;
    private static boolean UNIFY_FILE_READ;

    private RegistryManager() {
    }

    /** Posts the registry events. Call once, after startup scripts have loaded. */
    public static synchronized void collect() {
        ITEMS.clear();
        BLOCKS.clear();
        TABS.clear();
        FLUIDS.clear();
        TIERS.clear();
        ARMOR_MATERIALS.clear();
        PROFESSIONS.clear();
        ENTITIES.clear();
        MOB_EFFECTS.clear();
        POTIONS.clear();
        SOUND_EVENTS.clear();
        PARTICLE_TYPES.clear();
        DAMAGE_TYPES.clear();
        ENCHANTMENTS.clear();
        RECIPE_TYPES.clear();
        UNIFY_ENTRIES.clear();
        com.itmecasey.modjs.item.ItemModifications.clear();
        com.itmecasey.modjs.block.BlockModifications.clear();
        EventGroups.BLOCK.post("modification", new com.itmecasey.modjs.block.BlockModifications.ModificationEventJS());
        EventGroups.ITEM.post("modification", new com.itmecasey.modjs.item.ItemModifications.ModificationEventJS());
        EventGroups.STARTUP.postExact("registry", "creative_tab", new RegistryEventJS<>("creative tab", TABS, CreativeTabBuilderJS::new));
        EventGroups.STARTUP.postExact("registry", "tool_tier", new RegistryEventJS<>("tool tier", TIERS, ToolTierBuilderJS::new));
        EventGroups.STARTUP.postExact("registry", "armor_material", new RegistryEventJS<>("armor material", ARMOR_MATERIALS, ArmorMaterialBuilderJS::new));
        EventGroups.STARTUP.postExact("registry", "fluid", new RegistryEventJS<>("fluid", FLUIDS, FluidBuilderJS::new));
        EventGroups.STARTUP.postExact("registry", "block", new RegistryEventJS<>("block", BLOCKS, BlockBuilderJS::new));
        EventGroups.STARTUP.postExact("registry", "item", new RegistryEventJS<>("item", ITEMS, ItemBuilderJS::new));
        EventGroups.STARTUP.postExact("registry", "villager_profession", new RegistryEventJS<>("villager profession", PROFESSIONS, ProfessionBuilderJS::new));
        EventGroups.STARTUP.postExact("registry", "entity_type", new RegistryEventJS<>("entity type", ENTITIES, EntityBuilderJS::new));
        EventGroups.STARTUP.postExact("registry", "mob_effect", new RegistryEventJS<>("mob effect", MOB_EFFECTS, MobEffectBuilderJS::new));
        EventGroups.STARTUP.postExact("registry", "potion", new RegistryEventJS<>("potion", POTIONS, PotionBuilderJS::new));
        EventGroups.STARTUP.postExact("registry", "sound_event", new RegistryEventJS<>("sound event", SOUND_EVENTS, SoundEventBuilderJS::new));
        EventGroups.STARTUP.postExact("registry", "particle_type", new RegistryEventJS<>("particle type", PARTICLE_TYPES, ParticleTypeBuilderJS::new));
        EventGroups.STARTUP.postExact("registry", "damage_type", new RegistryEventJS<>("damage type", DAMAGE_TYPES, DamageTypeBuilderJS::new));
        EventGroups.STARTUP.postExact("registry", "enchantment", new RegistryEventJS<>("enchantment", ENCHANTMENTS, EnchantmentBuilderJS::new));
        EventGroups.STARTUP.postExact("registry", "recipe_type", new RegistryEventJS<>("recipe type", RECIPE_TYPES, RecipeTypeBuilderJS::new));
        ENCHANTMENTS.values().removeIf(enchantment -> {
            String problem = enchantment.problem();
            if (problem != null) {
                com.itmecasey.modjs.script.ScriptManager.of(com.itmecasey.modjs.script.ScriptType.STARTUP).addError(problem);
                return true;
            }
            return false;
        });
        collectProfessions();
        for (BlockBuilderJS block : BLOCKS.values()) {
            if (!block.isNoItem() && ITEMS.remove(block.fullId()) != null) {
                com.itmecasey.modjs.script.ScriptManager.of(com.itmecasey.modjs.script.ScriptType.STARTUP)
                    .addError("Item '" + block.fullId() + "' has the same id as a block with an item; the block item is kept and the item is dropped");
            }
        }
        if (!UNIFY_FILE_READ) {
            UNIFY_FILE_READ = true;
            com.itmecasey.modjs.unify.UnifyFile.applyStartup(com.itmecasey.modjs.script.ScriptManager.root());
        }
        addUnifiedMaterials();
        for (ItemBuilderJS item : ITEMS.values()) {
            if (item.unifyTag() != null) {
                com.itmecasey.modjs.unify.UnifyConfig.addCanonicalItem(item.unifyTag(), item.fullId());
            }
        }
        for (BlockBuilderJS block : BLOCKS.values()) {
            if (block.unifyTag() != null) {
                com.itmecasey.modjs.unify.UnifyConfig.addCanonicalItem(block.unifyTag(), block.fullId());
            }
        }
        for (FluidBuilderJS fluid : FLUIDS.values()) {
            if (fluid.unifyTag() != null) {
                com.itmecasey.modjs.unify.UnifyConfig.addCanonicalFluid(fluid.unifyTag(), fluid.fullId());
            }
        }
        if (!contributorsInstalled) {
            contributorsInstalled = true;
            DataBuilder.addClientContributor(RegistryManager::writeAssets);
            DataBuilder.addServerContributor(RegistryManager::writeData);
        }
    }

    /** {@code Villagers.profession(...)} in a startup script: collected next to the ones made in the registry event. */
    public static synchronized void addProfession(ProfessionBuilderJS profession) {
        if (DIRECT_PROFESSIONS.containsKey(profession.fullId())) {
            throw org.mozilla.javascript.Context.reportRuntimeError("Duplicate villager profession id '" + profession.fullId() + "'");
        }
        DIRECT_PROFESSIONS.put(profession.fullId(), profession);
    }

    private static void collectProfessions() {
        for (ProfessionBuilderJS direct : DIRECT_PROFESSIONS.values()) {
            if (PROFESSIONS.containsKey(direct.fullId())) {
                com.itmecasey.modjs.script.ScriptManager.of(com.itmecasey.modjs.script.ScriptType.STARTUP).addError("Duplicate villager profession id '" + direct.fullId() + "'");
            } else {
                PROFESSIONS.put(direct.fullId(), direct);
            }
        }
        PROFESSIONS.values().removeIf(profession -> {
            String problem = profession.problem();
            if (problem != null) {
                com.itmecasey.modjs.script.ScriptManager.of(com.itmecasey.modjs.script.ScriptType.STARTUP).addError(problem);
                return true;
            }
            return false;
        });
        java.util.List<com.itmecasey.modjs.villager.TradeOps.Op> trades = new java.util.ArrayList<>();
        for (ProfessionBuilderJS profession : PROFESSIONS.values()) {
            profession.tradesByLevel().forEach((level, specs) -> trades.add(new com.itmecasey.modjs.villager.TradeOps.Op(
                com.itmecasey.modjs.villager.TradeOps.Kind.ADD, profession.fullId(), level, specs, null, null)));
        }
        com.itmecasey.modjs.villager.TradeOps.setProfessionOps(trades);
    }

    /** Forgets every profession (tests). */
    public static synchronized void forgetProfessions() {
        PROFESSIONS.clear();
        DIRECT_PROFESSIONS.clear();
    }

    public static Collection<EntityBuilderJS> entities() {
        return ENTITIES.values();
    }

    /** The entity type builder for a full id, or null. */
    public static EntityBuilderJS entity(String fullId) {
        return ENTITIES.get(fullId);
    }

    public static Collection<MobEffectBuilderJS> mobEffects() {
        return MOB_EFFECTS.values();
    }

    /** The mob effect builder for a full id, or null. */
    public static MobEffectBuilderJS mobEffect(String fullId) {
        return MOB_EFFECTS.get(fullId);
    }

    public static Collection<PotionBuilderJS> potions() {
        return POTIONS.values();
    }

    public static Collection<SoundEventBuilderJS> soundEvents() {
        return SOUND_EVENTS.values();
    }

    /** The sound event builder for a full id, or null. */
    public static SoundEventBuilderJS soundEvent(String fullId) {
        return SOUND_EVENTS.get(fullId);
    }

    public static Collection<ParticleTypeBuilderJS> particleTypes() {
        return PARTICLE_TYPES.values();
    }

    /** The particle type builder for a full id, or null. */
    public static ParticleTypeBuilderJS particleType(String fullId) {
        return PARTICLE_TYPES.get(fullId);
    }

    public static Collection<RecipeTypeBuilderJS> recipeTypes() {
        return RECIPE_TYPES.values();
    }

    /** The recipe type builder for a full id, or null. */
    public static RecipeTypeBuilderJS recipeType(String fullId) {
        return RECIPE_TYPES.get(fullId);
    }

    public static Collection<DamageTypeBuilderJS> damageTypes() {
        return DAMAGE_TYPES.values();
    }

    public static Collection<EnchantmentBuilderJS> enchantments() {
        return ENCHANTMENTS.values();
    }

    public static Collection<ProfessionBuilderJS> professions() {
        return PROFESSIONS.values();
    }

    /** Registers the canonical items {@code Unify.materials} asked for, unless a script already made the same id. */
    private static void addUnifiedMaterials() {
        for (com.itmecasey.modjs.unify.UnifyMaterials.Spec spec : com.itmecasey.modjs.unify.UnifyConfig.materialSpecs()) {
            for (com.itmecasey.modjs.unify.UnifyMaterials.Entry entry : com.itmecasey.modjs.unify.UnifyMaterials.expand(spec)) {
                String key = NAMESPACE + ":" + entry.id();
                if (ITEMS.containsKey(key) || BLOCKS.containsKey(key)) {
                    continue;
                }
                if (entry.block()) {
                    BlockBuilderJS block = new BlockBuilderJS(entry.id()).displayName(entry.displayName()).hardness(3).resistance(6).unify(entry.tag());
                    if (entry.dropId() != null) {
                        block.drops(entry.dropId()).requiresTool(true);
                    }
                    BLOCKS.put(key, block);
                } else {
                    ItemBuilderJS item = new ItemBuilderJS(entry.id()).displayName(entry.displayName()).unify(entry.tag());
                    if (entry.kind().equals("rod")) {
                        item.parentModel("minecraft:item/handheld");
                    }
                    ITEMS.put(key, item);
                }
                UNIFY_ENTRIES.put(key, entry);
            }
        }
    }

    public static Collection<ItemBuilderJS> items() {
        return ITEMS.values();
    }

    public static Collection<BlockBuilderJS> blocks() {
        return BLOCKS.values();
    }

    public static Collection<ToolTierBuilderJS> toolTiers() {
        return TIERS.values();
    }

    public static Collection<ArmorMaterialBuilderJS> armorMaterials() {
        return ARMOR_MATERIALS.values();
    }

    public static Collection<FluidBuilderJS> fluids() {
        return FLUIDS.values();
    }

    public static Collection<CreativeTabBuilderJS> tabs() {
        return TABS.values();
    }

    private static JsonObject lang(Map<String, JsonObject> langs, String namespace) {
        return langs.computeIfAbsent(namespace, k -> new JsonObject());
    }

    /** Writes the client assets the registered content needs into {@code data} (also used by the self test). */
    public static void writeAssets(GeneratedData data) {
        Map<String, JsonObject> langs = new LinkedHashMap<>();
        Map<String, com.itmecasey.modjs.model.EntityModels.Bundle> bundles = new LinkedHashMap<>();
        for (ItemBuilderJS item : ITEMS.values()) {
            lang(langs, item.namespace()).addProperty("item." + item.namespace() + "." + item.id(), item.displayName());
            if (VersionFormat.current().usesItemDefinitions()) {
                writeItemDefinition(data, item.namespace(), item.id(), item.namespace() + ":item/" + item.id());
            }
            JsonObject model = new JsonObject();
            model.addProperty("parent", item.parentModel());
            JsonObject textures = new JsonObject();
            textures.addProperty("layer0", item.texture());
            model.add("textures", textures);
            data.putJson(item.namespace(), "models/item/" + item.id(), model);
        }
        for (CreativeTabBuilderJS tab : TABS.values()) {
            lang(langs, tab.namespace()).addProperty("itemGroup." + tab.namespace() + "." + tab.id(), tab.displayName());
        }
        for (FluidBuilderJS fluid : FLUIDS.values()) {
            lang(langs, fluid.namespace()).addProperty("block." + fluid.namespace() + "." + fluid.id(), fluid.displayName());
            lang(langs, fluid.namespace()).addProperty("fluid_type." + fluid.namespace() + "." + fluid.id(), fluid.displayName());
            JsonObject particle = new JsonObject();
            JsonObject particleTextures = new JsonObject();
            particleTextures.addProperty("particle", "minecraft:block/water_still");
            particle.add("textures", particleTextures);
            data.putJson(fluid.namespace(), "models/block/" + fluid.id(), particle);
            JsonObject variant = new JsonObject();
            variant.addProperty("model", fluid.namespace() + ":block/" + fluid.id());
            JsonObject variants = new JsonObject();
            variants.add("", variant);
            JsonObject state = new JsonObject();
            state.add("variants", variants);
            data.putJson(fluid.namespace(), "blockstates/" + fluid.id(), state);
            if (!fluid.isNoBucket()) {
                lang(langs, fluid.namespace()).addProperty("item." + fluid.namespace() + "." + fluid.id() + "_bucket", fluid.displayName() + " Bucket");
                if (VersionFormat.current().usesItemDefinitions()) {
                    writeItemDefinition(data, fluid.namespace(), fluid.id() + "_bucket", fluid.namespace() + ":item/" + fluid.id() + "_bucket");
                }
                JsonObject bucket = new JsonObject();
                bucket.addProperty("parent", "minecraft:item/generated");
                JsonObject bucketTextures = new JsonObject();
                bucketTextures.addProperty("layer0", "minecraft:item/water_bucket");
                bucket.add("textures", bucketTextures);
                data.putJson(fluid.namespace(), "models/item/" + fluid.id() + "_bucket", bucket);
            }
        }
        for (BlockBuilderJS block : BLOCKS.values()) {
            lang(langs, block.namespace()).addProperty("block." + block.namespace() + "." + block.id(), block.displayName());
            if (!block.isNoItem()) {
                lang(langs, block.namespace()).addProperty("item." + block.namespace() + "." + block.id(), block.displayName());
                if (VersionFormat.current().usesItemDefinitions()) {
                    writeItemDefinition(data, block.namespace(), block.id(), BlockShapes.itemModel(block));
                } else {
                    JsonObject itemModel = new JsonObject();
                    itemModel.addProperty("parent", BlockShapes.itemModel(block));
                    data.putJson(block.namespace(), "models/item/" + block.id(), itemModel);
                }
            }
            if (!block.type().equals("basic")) {
                BlockShapes.write(data, block);
                continue;
            }
            BlockModels.write(data, block);
        }
        for (ArmorMaterialBuilderJS material : ARMOR_MATERIALS.values()) {
            ArmorTextures.write(data, material, VersionFormat.current().usesItemDefinitions());
        }
        for (com.itmecasey.modjs.unify.UnifyMaterials.Entry entry : UNIFY_ENTRIES.values()) {
            String path = "textures/" + (entry.block() ? "block/" : "item/") + entry.id() + ".png";
            if (!data.has(NAMESPACE, path)) {
                data.putBytes(NAMESPACE, path, com.itmecasey.modjs.unify.UnifyMaterials.texture(entry.kind(), entry.color()));
            }
        }
        for (EntityBuilderJS entity : ENTITIES.values()) {
            JsonObject names = lang(langs, entity.namespace());
            names.addProperty("entity." + entity.namespace() + "." + entity.id(), entity.displayName());
            com.itmecasey.modjs.model.EntityModels.Bundle bundle = EntityModelLoader.load(data, entity, bundles);
            EntityAssets.writeSkin(data, entity, bundle == null ? 64 : bundle.model().textureWidth(),
                bundle == null ? (entity.model().equals("pig") ? 32 : 64) : bundle.model().textureHeight());
            if (entity.hasSpawnEgg()) {
                names.addProperty("item." + entity.namespace() + "." + entity.eggPath(), entity.displayName() + " Spawn Egg");
                JsonObject eggModel = new JsonObject();
                if (VersionFormat.current().usesItemDefinitions()) {
                    // newer versions draw each spawn egg from its own picture
                    writeItemDefinition(data, entity.namespace(), entity.eggPath(), entity.namespace() + ":item/" + entity.eggPath());
                    eggModel.addProperty("parent", "minecraft:item/generated");
                    JsonObject eggTextures = new JsonObject();
                    eggTextures.addProperty("layer0", entity.namespace() + ":item/" + entity.eggPath());
                    eggModel.add("textures", eggTextures);
                    if (!data.has(entity.namespace(), "textures/item/" + entity.eggPath() + ".png")) {
                        data.putBytes(entity.namespace(), "textures/item/" + entity.eggPath() + ".png", EntityAssets.spawnEgg(entity.eggPrimary(), entity.eggSecondary()));
                    }
                } else {
                    // older versions tint the game's egg template with the colors given to the item
                    eggModel.addProperty("parent", "minecraft:item/template_spawn_egg");
                }
                data.putJson(entity.namespace(), "models/item/" + entity.eggPath(), eggModel);
            }
        }
        com.itmecasey.modjs.model.EntityModels.replaceAll(bundles);
        for (ProfessionBuilderJS profession : PROFESSIONS.values()) {
            JsonObject names = lang(langs, profession.namespace());
            names.addProperty("entity." + profession.namespace() + ".villager." + profession.id(), profession.displayName());
            names.addProperty("entity.minecraft.villager." + profession.id(), profession.displayName());
            names.addProperty("entity.minecraft.villager." + profession.namespace() + "." + profession.id(), profession.displayName());
            ProfessionAssets.copyTexture(data, profession);
        }
        for (MobEffectBuilderJS effect : MOB_EFFECTS.values()) {
            lang(langs, effect.namespace()).addProperty("effect." + effect.namespace() + "." + effect.id().replace('/', '.'), effect.displayName());
            String icon = "textures/mob_effect/" + effect.id() + ".png";
            if (!data.has(effect.namespace(), icon)) {
                data.putBytes(effect.namespace(), icon, EffectAssets.defaultIcon(effect.color()));
            }
        }
        for (PotionBuilderJS potion : POTIONS.values()) {
            EffectRules.Forms forms = EffectRules.potionForms(potion.displayName());
            JsonObject names = lang(langs, potion.namespace());
            names.addProperty("item.minecraft.potion.effect." + potion.potionName(), forms.potion());
            names.addProperty("item.minecraft.splash_potion.effect." + potion.potionName(), forms.splash());
            names.addProperty("item.minecraft.lingering_potion.effect." + potion.potionName(), forms.lingering());
            names.addProperty("item.minecraft.tipped_arrow.effect." + potion.potionName(), forms.arrow());
        }
        ContentJson.writeSounds(data, SOUND_EVENTS.values(), (sound, text) -> lang(langs, sound.namespace()).addProperty(sound.subtitleKey(), text));
        for (ParticleTypeBuilderJS particle : PARTICLE_TYPES.values()) {
            ContentJson.writeParticle(data, particle);
        }
        for (DamageTypeBuilderJS type : DAMAGE_TYPES.values()) {
            if (type.deathMessage() != null) {
                JsonObject names = lang(langs, type.namespace());
                names.addProperty("death.attack." + type.messageId(), type.deathMessage());
                // used when no attacker is known but a player gets the kill credit, and when the attacker holds a named item; extra arguments are ignored
                names.addProperty("death.attack." + type.messageId() + ".player", type.deathMessage());
                names.addProperty("death.attack." + type.messageId() + ".item", type.deathMessage());
            }
        }
        for (EnchantmentBuilderJS enchantment : ENCHANTMENTS.values()) {
            lang(langs, enchantment.namespace()).addProperty(enchantment.nameKey(), enchantment.displayName());
        }
        for (Map.Entry<String, JsonObject> entry : langs.entrySet()) {
            if (entry.getValue().size() > 0) {
                data.putJson(entry.getKey(), "lang/en_us", entry.getValue());
            }
        }
    }

    private static void writeItemDefinition(GeneratedData data, String namespace, String id, String model) {
        JsonObject inner = new JsonObject();
        inner.addProperty("type", "minecraft:model");
        inner.addProperty("model", model);
        JsonObject definition = new JsonObject();
        definition.add("model", inner);
        data.putJson(namespace, "items/" + id, definition);
    }

    static void writeData(GeneratedData data) {
        for (DamageTypeBuilderJS type : DAMAGE_TYPES.values()) {
            data.putJson(type.namespace(), "damage_type/" + type.id(), ContentJson.damageType(type));
        }
        Map<String, java.util.List<String>> enchantmentTags = new LinkedHashMap<>();
        for (EnchantmentBuilderJS enchantment : ENCHANTMENTS.values()) {
            data.putJson(enchantment.namespace(), "enchantment/" + enchantment.id(), ContentJson.enchantment(enchantment));
            if (enchantment.isInEnchantingTable()) {
                enchantmentTags.computeIfAbsent("minecraft:in_enchanting_table", k -> new java.util.ArrayList<>()).add(enchantment.fullId());
            }
            if (enchantment.isTradeable()) {
                enchantmentTags.computeIfAbsent("minecraft:tradeable", k -> new java.util.ArrayList<>()).add(enchantment.fullId());
            }
        }
        writeTags(data, "enchantment", enchantmentTags);
        if (!PROFESSIONS.isEmpty() && com.itmecasey.modjs.script.PlatformBinding.atLeast(26, 1)) {
            com.itmecasey.modjs.villager.TradeData.writeProfessions(data, PROFESSIONS.values());
        }
        Map<String, java.util.List<String>> itemTags = new LinkedHashMap<>();
        Map<String, java.util.List<String>> blockTags = new LinkedHashMap<>();
        for (ItemBuilderJS item : ITEMS.values()) {
            if (item.unifyTag() != null) {
                itemTags.computeIfAbsent(item.unifyTag(), k -> new java.util.ArrayList<>()).add(item.fullId());
            }
        }
        for (BlockBuilderJS block : BLOCKS.values()) {
            if (block.unifyTag() != null) {
                itemTags.computeIfAbsent(block.unifyTag(), k -> new java.util.ArrayList<>()).add(block.fullId());
                blockTags.computeIfAbsent(block.unifyTag(), k -> new java.util.ArrayList<>()).add(block.fullId());
            }
        }
        for (BlockBuilderJS block : BLOCKS.values()) {
            if (block.requiresTool()) {
                blockTags.computeIfAbsent("minecraft:mineable/pickaxe", k -> new java.util.ArrayList<>()).add(block.fullId());
                if (block.dropItem() != null) {
                    blockTags.computeIfAbsent("minecraft:needs_stone_tool", k -> new java.util.ArrayList<>()).add(block.fullId());
                }
            }
        }
        Map<String, java.util.List<String>> fluidTags = new LinkedHashMap<>();
        for (FluidBuilderJS fluid : FLUIDS.values()) {
            if (fluid.unifyTag() != null) {
                fluidTags.computeIfAbsent(fluid.unifyTag(), k -> new java.util.ArrayList<>()).add(fluid.fullId());
            }
        }
        writeTags(data, "fluid", fluidTags);
        Map<String, java.util.List<String>> repairTags = new LinkedHashMap<>();
        for (ArmorMaterialBuilderJS material : ARMOR_MATERIALS.values()) {
            if (material.repair() != null) {
                repairTags.computeIfAbsent(material.namespace() + ":repairs_armor_" + material.id(), k -> new java.util.ArrayList<>()).add(material.repair());
            }
        }
        for (ToolTierBuilderJS tier : TIERS.values()) {
            if (tier.repair() != null) {
                repairTags.computeIfAbsent(tier.namespace() + ":repairs_tool_" + tier.id(), k -> new java.util.ArrayList<>()).add(tier.repair());
            }
        }
        writeTags(data, "item", repairTags);
        writeTags(data, "item", itemTags);
        writeTags(data, "block", blockTags);
        for (BlockBuilderJS block : BLOCKS.values()) {
            JsonObject table = new JsonObject();
            table.addProperty("type", "minecraft:block");
            JsonArray pools = new JsonArray();
            if (!block.isDropsNothing() && !(block.isNoItem() && block.dropItem() == null)) {
                JsonObject entry = new JsonObject();
                entry.addProperty("type", "minecraft:item");
                entry.addProperty("name", block.dropItem() != null ? block.dropItem() : block.fullId());
                if (block.type().equals("slab")) {
                    JsonObject setCount = new JsonObject();
                    setCount.addProperty("function", "minecraft:set_count");
                    setCount.addProperty("count", 2);
                    JsonObject properties = new JsonObject();
                    properties.addProperty("type", "double");
                    JsonObject isDouble = new JsonObject();
                    isDouble.addProperty("condition", "minecraft:block_state_property");
                    isDouble.addProperty("block", block.fullId());
                    isDouble.add("properties", properties);
                    JsonArray fnConditions = new JsonArray();
                    fnConditions.add(isDouble);
                    setCount.add("conditions", fnConditions);
                    JsonArray functions = new JsonArray();
                    functions.add(setCount);
                    entry.add("functions", functions);
                }
                JsonArray entries = new JsonArray();
                entries.add(entry);
                JsonObject condition = new JsonObject();
                condition.addProperty("condition", "minecraft:survives_explosion");
                JsonArray conditions = new JsonArray();
                conditions.add(condition);
                JsonObject pool = new JsonObject();
                pool.addProperty("rolls", 1);
                pool.add("entries", entries);
                pool.add("conditions", conditions);
                pools.add(pool);
            }
            table.add("pools", pools);
            data.putJson(block.namespace(), com.itmecasey.modjs.format.DataFolders.lootTable() + "/blocks/" + block.id(), table);
        }
    }

    private static void writeTags(GeneratedData data, String registry, Map<String, java.util.List<String>> tags) {
        for (Map.Entry<String, java.util.List<String>> entry : tags.entrySet()) {
            String tag = entry.getKey();
            int colon = tag.indexOf(':');
            JsonObject json = new JsonObject();
            json.addProperty("replace", false);
            JsonArray values = new JsonArray();
            entry.getValue().forEach(values::add);
            json.add("values", values);
            data.putJson(tag.substring(0, colon), com.itmecasey.modjs.format.DataFolders.tags(registry) + "/" + tag.substring(colon + 1), json);
        }
    }
}
