package com.itmecasey.modjs.game;

import com.itmecasey.modjs.effects.Effects;
import com.itmecasey.modjs.script.ScriptManager;
import com.itmecasey.modjs.script.ScriptType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.resources.Identifier;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.ScriptableObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Self test checks for entity data, sounds and particles, advancements, loot and modules; returns how many failed. */
final class SelfTestExtras {
    private static final Logger LOGGER = LoggerFactory.getLogger("modjs");
    private static int failures;

    private SelfTestExtras() {
    }

    private static void check(String name, boolean ok) {
        if (!ok) {
            failures++;
        }
        LOGGER.info("SELFTEST {} {}", ok ? "PASS" : "FAIL", name);
    }

    private static boolean parses(MinecraftServer server, CommandSourceStack source, String command) {
        var parse = server.getCommands().getDispatcher().parse(command, source);
        return !parse.getReader().canRead() && parse.getExceptions().isEmpty();
    }

    private static Object script(String source) {
        return ScriptManager.of(ScriptType.SERVER).eval(source, "selftest-extras");
    }

    static int run(MinecraftServer server) {
        failures = 0;
        ServerLevel level = server.overworld();
        CommandSourceStack source = server.createCommandSourceStack().withSuppressedOutput();
        try {
            ScriptManager manager = ScriptManager.of(ScriptType.SERVER);
            check("modules: a script required a library file", manager.errors().stream().noneMatch(e -> e.contains("selftest_extras")));

            server.getCommands().performPrefixedCommand(source, "summon minecraft:armor_stand 1 101 1");
            ArmorStand stand = level.getEntitiesOfClass(ArmorStand.class, new AABB(-3, 99, -3, 4, 105, 4)).stream().findFirst().orElse(null);
            check("entity data: a test entity was summoned", stand != null);
            if (stand != null) {
                com.itmecasey.modjs.script.ModJSContextFactory.INSTANCE.call(cx -> {
                    ScriptableObject.putProperty(manager.scope(), "extrasEntity", Context.javaToJS(stand, manager.scope()));
                    return null;
                });
                check("entity data: mergeNbt changes saved data and readNbt sees it", Boolean.TRUE.equals(script(
                    "Utils.mergeNbt(extrasEntity, { Invulnerable: true, Tags: ['modjs_extras'] });"
                    + " const entityData = Utils.readNbt(extrasEntity); (entityData.Invulnerable === true || Number(entityData.Invulnerable) === 1) && entityData.Tags[0] === 'modjs_extras' && entityData.Pos.length === 3")));
                check("entity data: the entity itself changed", stand.isInvulnerable());
                check("entity data: persistent data round trips", Boolean.TRUE.equals(script(
                    "Utils.mergePersistentData(extrasEntity, { quest: 3, nested: { a: 'b' } }); const persisted = Utils.persistentData(extrasEntity); persisted.quest === 3 && persisted.nested.a === 'b'")));
                stand.discard();
            }

            BlockPos chest = new BlockPos(6, 100, 6);
            level.setBlock(chest, Blocks.CHEST.defaultBlockState(), 3);
            Object chestResult = script(
                "const chestEntity = Utils.blockEntity('minecraft:overworld', 6, 100, 6); chestEntity.setItem(0, 'minecraft:stick', 2);"
                + " const before = chestEntity.getItems().size(); const chestData = Utils.readNbt(chestEntity); Utils.mergeNbt(chestEntity, { Items: [] });"
                + " chestData.id + '|' + before + '|' + chestEntity.getItems().size()");
            LOGGER.info("SELFTEST detail block entity result: {}", chestResult);
            check("block entity data: readNbt and mergeNbt reach the block entity", "minecraft:chest|1|0".equals(String.valueOf(chestResult)));
            level.setBlock(chest, Blocks.AIR.defaultBlockState(), 3);

            check("sound command parses", parses(server, source, Effects.playSound("minecraft:overworld", "minecraft:entity.player.levelup", "master", 0, 100, 0, 1, 1)));
            check("sound-to-player command parses", parses(server, source, Effects.playSoundTo("ModJSTester", "minecraft:entity.player.levelup", "player", 1, 1)));
            check("particle command parses", parses(server, source, Effects.spawnParticles("minecraft:overworld", "minecraft:flame", 0, 101, 0, 5, 0.1, 0.1, 0.1, 0.01, false)));
            check("advancement command parses", parses(server, source, Effects.grantAdvancement("ModJSTester", "modjs:selftest/root", null)));
            check("Utils sound, particle and advancement calls run", Boolean.TRUE.equals(script(
                "Utils.playSound('minecraft:overworld', 'minecraft:entity.player.levelup', 0, 100, 0)"
                + " && Utils.spawnParticles('minecraft:overworld', 'minecraft:flame', 0, 101, 0, 3)"
                + " && Utils.grantAdvancement('Nobody', 'modjs:selftest/root')")));

            check("entities: the scripted types and the golem's spawn egg are registered",
                net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.keySet().stream().anyMatch(k -> k.toString().equals("modjs:selftest_golem"))
                && net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.keySet().stream().anyMatch(k -> k.toString().equals("modjs:selftest_pig"))
                && net.minecraft.core.registries.BuiltInRegistries.ITEM.keySet().stream().anyMatch(k -> k.toString().equals("modjs:selftest_golem_spawn_egg"))
                && net.minecraft.core.registries.BuiltInRegistries.ITEM.keySet().stream().noneMatch(k -> k.toString().equals("modjs:selftest_pig_spawn_egg")));
            server.getCommands().performPrefixedCommand(source, "summon modjs:selftest_golem 2 101 2");
            server.getCommands().performPrefixedCommand(source, "summon modjs:selftest_pig 3 101 3");
            net.minecraft.world.entity.Mob golem = null;
            net.minecraft.world.entity.Mob scriptPig = null;
            for (net.minecraft.world.entity.Mob mob : level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new AABB(0, 99, 0, 6, 105, 6))) {
                String key = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
                if (key.equals("modjs:selftest_golem")) {
                    golem = mob;
                } else if (key.equals("modjs:selftest_pig")) {
                    scriptPig = mob;
                }
            }
            check("entities: the hostile preset is a monster with the script's attributes and goals", golem instanceof net.minecraft.world.entity.monster.Monster
                && golem.getMaxHealth() == 30.0f
                && golem.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) == 5.0
                && golem.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) == 0.3
                && golem.goalSelector.getAvailableGoals().size() == 5 && golem.targetSelector.getAvailableGoals().size() == 2);
            check("entities: the passive preset is a plain creature", scriptPig != null && !(scriptPig instanceof net.minecraft.world.entity.monster.Monster)
                && scriptPig.getMaxHealth() == 8.0f && scriptPig.targetSelector.getAvailableGoals().isEmpty() && scriptPig.goalSelector.getAvailableGoals().size() == 5);
            server.getCommands().performPrefixedCommand(source, "summon modjs:selftest_ai 4 101 4");
            net.minecraft.world.entity.Mob aiMob = null;
            for (net.minecraft.world.entity.Mob mob : level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new AABB(0, 99, 0, 6, 105, 6))) {
                if (net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString().equals("modjs:selftest_ai")) {
                    aiMob = mob;
                }
            }
            check("entity goals: clearGoals drops the preset and the script's goals and targets are added",
                aiMob != null && aiMob.goalSelector.getAvailableGoals().size() == 4 && aiMob.targetSelector.getAvailableGoals().size() == 2);
            if (aiMob != null) {
                for (var wrapped : aiMob.goalSelector.getAvailableGoals()) {
                    if (wrapped.getPriority() == 4) {
                        boolean canUse = wrapped.getGoal().canUse();
                        wrapped.getGoal().start();
                        wrapped.getGoal().tick();
                        check("entity goals: a script goal's functions run with the mob helper", canUse
                            && "modjs:selftest_ai|1|12".equals(String.valueOf(script("global.aiCalled + '|' + global.aiStarted + '|' + global.aiTicked"))));
                    }
                }
                aiMob.discard();
            }

            server.getCommands().performPrefixedCommand(source, "summon modjs:selftest_flyer 2 103 2");
            server.getCommands().performPrefixedCommand(source, "summon modjs:selftest_swimmer 5 103 5");
            net.minecraft.world.entity.Mob flyer = null;
            net.minecraft.world.entity.Mob swimmer = null;
            for (net.minecraft.world.entity.Mob mob : level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new AABB(0, 99, 0, 8, 108, 8))) {
                String key = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
                if (key.equals("modjs:selftest_flyer")) {
                    flyer = mob;
                } else if (key.equals("modjs:selftest_swimmer")) {
                    swimmer = mob;
                }
            }
            check("movement: a flyer has flying navigation and controls, a flying speed and no fall damage", flyer != null
                && flyer.getNavigation() instanceof net.minecraft.world.entity.ai.navigation.FlyingPathNavigation
                && flyer.getMoveControl() instanceof net.minecraft.world.entity.ai.control.FlyingMoveControl
                && flyer.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.FLYING_SPEED) == 0.4
                && flyer.goalSelector.getAvailableGoals().stream().anyMatch(g -> g.getGoal() instanceof net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal)
                && flyer.goalSelector.getAvailableGoals().stream().noneMatch(g -> g.getGoal() instanceof net.minecraft.world.entity.ai.goal.FloatGoal));
            check("movement: a swimmer is a water animal with water navigation, swimming controls and a swimming goal", swimmer instanceof net.minecraft.world.entity.animal.fish.WaterAnimal
                && swimmer.getNavigation() instanceof net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation
                && swimmer.getMoveControl() instanceof net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl
                && swimmer.getType().getCategory() == net.minecraft.world.entity.MobCategory.WATER_CREATURE
                && swimmer.goalSelector.getAvailableGoals().stream().anyMatch(g -> g.getGoal() instanceof net.minecraft.world.entity.ai.goal.RandomSwimmingGoal));
            check("spawning: placement rules are registered for the types that spawn naturally", golem != null && swimmer != null
                && net.minecraft.world.entity.SpawnPlacements.getPlacementType(golem.getType()) == net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND
                && net.minecraft.world.entity.SpawnPlacements.getHeightmapType(golem.getType()) == net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES
                && net.minecraft.world.entity.SpawnPlacements.getPlacementType(swimmer.getType()) == net.minecraft.world.entity.SpawnPlacementTypes.IN_WATER
                && net.minecraft.world.entity.SpawnPlacements.getHeightmapType(swimmer.getType()) == net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR);
            check("spawning: the water rule refuses dry air and the monster rule is the game's", swimmer != null
                && !net.minecraft.world.entity.SpawnPlacements.checkSpawnRules(swimmer.getType(), level, net.minecraft.world.entity.EntitySpawnReason.NATURAL, new BlockPos(0, 120, 0), level.getRandom()));
            check("spawning: entity spawns are written as biome modifiers", com.itmecasey.modjs.pack.GeneratedData.SERVER.has("modjs",
                com.itmecasey.modjs.format.LoaderNames.biomeModifierFolder() + "modjs_selftest_golem_spawn0.json")
                && com.itmecasey.modjs.pack.GeneratedData.SERVER.has("modjs", com.itmecasey.modjs.format.LoaderNames.biomeModifierFolder() + "modjs_selftest_swimmer_spawn0.json"));
            var plainsBiome = server.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BIOME).getValue(net.minecraft.resources.Identifier.parse("minecraft:plains"));
            var oceanBiome = server.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BIOME).getValue(net.minecraft.resources.Identifier.parse("minecraft:ocean"));
            check("spawning: the biomes of the game got the entities", plainsBiome != null && oceanBiome != null
                && plainsBiome.getMobSettings().getMobs(net.minecraft.world.entity.MobCategory.MONSTER).unwrap().stream()
                    .anyMatch(s -> net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(s.value().type()).toString().equals("modjs:selftest_golem"))
                && plainsBiome.getMobSettings().getMobs(net.minecraft.world.entity.MobCategory.CREATURE).unwrap().stream()
                    .anyMatch(s -> net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(s.value().type()).toString().equals("modjs:selftest_flyer"))
                && oceanBiome.getMobSettings().getMobs(net.minecraft.world.entity.MobCategory.WATER_CREATURE).unwrap().stream()
                    .anyMatch(s -> net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(s.value().type()).toString().equals("modjs:selftest_swimmer")));
            if (flyer != null) {
                flyer.discard();
            }
            if (swimmer != null) {
                swimmer.discard();
            }

            if (golem != null) {
                golem.discard();
            }
            if (scriptPig != null) {
                scriptPig.discard();
            }

            check("advancements: a script added modjs:selftest/root to the game", server.getAdvancements().get(Identifier.tryParse("modjs:selftest/root")) != null);

            server.getCommands().performPrefixedCommand(source, "loot spawn 4 101 4 loot minecraft:chests/spawn_bonus_chest");
            int stars = 0;
            for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(2, 99, 2, 7, 105, 7))) {
                if (item.getItem().is(Items.NETHER_STAR)) {
                    stars += item.getItem().getCount();
                }
                item.discard();
            }
            check("lootDrops: a script added 3 nether stars to a rolled table", stars == 3);

            effectChecks(server, level, source);
            recipeTypeChecks(server, level);
            contentTypeChecks(server, level, source);
            blockStateChecks(level);
            sidedAccessChecks(level);
            featureChecks();
            structureChecks(server, level);
        } catch (RuntimeException e) {
            LOGGER.error("SELFTEST extras threw", e);
            check("extras ran without an exception", false);
        }
        return failures;
    }
    /** Platform.supports and Platform.features report what this build supports: enchantments exist from Minecraft 1.21 on. */
    private static void featureChecks() {
        check("features: Platform.supports('enchantment') is true", Boolean.TRUE.equals(script("Platform.supports('enchantment')")));
        check("features: Platform.supports('mob_effect') is true", Boolean.TRUE.equals(script("Platform.supports('mob_effect')")));
        check("features: Platform.features() is a script array that lists the enchantment as true", Boolean.TRUE.equals(script(
            "Array.isArray(Platform.features()) && Platform.features().filter(f => f.id === 'enchantment')[0].supported === true")));
    }

    /** Mob effects and potions registered from startup scripts: registries, effect ticks and callbacks, the attribute change, and the brewing recipe. */
    private static void effectChecks(MinecraftServer server, ServerLevel level, CommandSourceStack source) {
        Identifier frostId = Identifier.parse("modjs_test:frost");
        Identifier brewId = Identifier.parse("modjs_test:frost_brew");
        var frost = net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.get(frostId).orElse(null);
        var brew = net.minecraft.core.registries.BuiltInRegistries.POTION.get(brewId).orElse(null);
        check("effects: the script effect and potion are registered", frost != null && brew != null
            && frost.value().getCategory() == net.minecraft.world.effect.MobEffectCategory.HARMFUL && frost.value().getColor() == 0x88CCFF);
        check("effects: the potion holds its effects and its name key", brew != null && brew.value().getEffects().size() == 2
            && brew.value().getEffects().get(0).getDuration() == 1800 && brew.value().getEffects().get(0).getEffect().equals(frost)
            && brew.value().getEffects().get(1).getAmplifier() == 1 && brew.value().name().equals("modjs_test.frost_brew"));
        if (frost == null || brew == null) {
            return;
        }
        var awkward = net.minecraft.world.item.alchemy.PotionContents.createItemStack(Items.POTION, net.minecraft.world.item.alchemy.Potions.AWKWARD);
        var mixed = server.potionBrewing().mix(new net.minecraft.world.item.ItemStack(Items.SNOWBALL), awkward);
        check("effects: brewing awkward with a snowball gives the script potion", mixed.getOrDefault(net.minecraft.core.component.DataComponents.POTION_CONTENTS,
            net.minecraft.world.item.alchemy.PotionContents.EMPTY).potion().filter(p -> p.equals(brew)).isPresent()
            && server.potionBrewing().hasPotionMix(awkward, new net.minecraft.world.item.ItemStack(Items.SNOWBALL)));
        check("effects: an unrelated ingredient does not brew it", server.potionBrewing().mix(new net.minecraft.world.item.ItemStack(Items.STICK), awkward) == awkward);

        server.getCommands().performPrefixedCommand(source, "summon minecraft:pig 8 101 8");
        net.minecraft.world.entity.animal.pig.Pig pig = level.getEntitiesOfClass(net.minecraft.world.entity.animal.pig.Pig.class, new AABB(6, 99, 6, 10, 105, 10)).stream().findFirst().orElse(null);
        check("effects: a test pig was summoned", pig != null);
        if (pig == null) {
            return;
        }
        pig.setNoAi(true);
        com.itmecasey.modjs.script.ModJSContextFactory.INSTANCE.call(cx -> {
            ScriptableObject.putProperty(ScriptManager.of(ScriptType.SERVER).scope(), "effectPig", Context.javaToJS(pig, ScriptManager.of(ScriptType.SERVER).scope()));
            return null;
        });
        double base = pig.getAttributeBaseValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        check("effects: Utils.addEffect puts the script effect on an entity", Boolean.TRUE.equals(script(
            "global.frostTicks = 0; global.frostApplied = 0; global.frostRemoved = 0; Utils.addEffect(effectPig, 'modjs_test:frost', 100, 0)"
            + " && Utils.hasEffect(effectPig, 'modjs_test:frost') && Utils.getEffectAmplifier(effectPig, 'modjs_test:frost') === 0"
            + " && Utils.getEffectAmplifier(effectPig, 'minecraft:speed') === -1")));
        check("effects: onApplied ran once", "1".equals(String.valueOf(script("global.frostApplied + ''"))));
        check("effects: the attribute change is applied (multiply_base -0.15)",
            Math.abs(pig.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) - base * 0.85) < 1.0e-6);
        for (int i = 0; i < 60; i++) {
            pig.tick();
        }
        check("effects: onTick ran every 20 ticks with the amplifier (3 times in 60 ticks)",
            "3|0".equals(String.valueOf(script("global.frostTicks + '|' + global.frostAmplifier"))));
        check("effects: Utils.addEffect at a higher amplifier raises the attribute change to -0.30", Boolean.TRUE.equals(script(
            "Utils.addEffect(effectPig, 'modjs_test:frost', 100, 1)"))
            && Math.abs(pig.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) - base * 0.70) < 1.0e-6);
        check("effects: Utils.removeEffect takes it off, runs onRemoved and restores the attribute", Boolean.TRUE.equals(script(
            "Utils.removeEffect(effectPig, 'modjs_test:frost') && !Utils.hasEffect(effectPig, 'modjs_test:frost') && global.frostRemoved === 1"))
            && Math.abs(pig.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) - base) < 1.0e-6);
        script("global.frostRemoved = 0; Utils.addEffect(effectPig, 'modjs_test:frost', 3, 0)");
        for (int i = 0; i < 5; i++) {
            pig.tick();
        }
        check("effects: an effect that runs out runs onRemoved and leaves the entity", "1|false".equals(String.valueOf(script(
            "global.frostRemoved + '|' + Utils.hasEffect(effectPig, 'modjs_test:frost')"))));
        check("effects: vanilla effects work with the helpers", Boolean.TRUE.equals(script(
            "Utils.addEffect(effectPig, 'minecraft:speed', 40, 2) && Utils.getEffectAmplifier(effectPig, 'speed') === 2 && Utils.removeEffect(effectPig, 'minecraft:speed')")));
        pig.discard();
    }
    /** Sound events, particle types, damage types and enchantments registered from startup scripts. */
    private static void contentTypeChecks(MinecraftServer server, ServerLevel level, CommandSourceStack source) {
        Identifier chimeId = Identifier.parse("modjs_test:chime");
        Identifier sparkId = Identifier.parse("modjs_test:spark");
        var chime = net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.get(chimeId).orElse(null);
        var rustle = net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.get(Identifier.parse("modjs_test:rustle")).orElse(null);
        check("sounds: the script sound events are registered under their ids", chime != null && rustle != null
            && chime.value().location().equals(chimeId));
        var spark = net.minecraft.core.registries.BuiltInRegistries.PARTICLE_TYPE.get(sparkId).orElse(null);
        check("particles: the script particle type is registered, a simple type that overrides the limiter",
            spark != null && spark.value() instanceof net.minecraft.core.particles.SimpleParticleType simple && simple.getOverrideLimiter());
        check("sounds and particles: the game's commands accept the script ids", parses(server, source, Effects.playSound("minecraft:overworld", "modjs_test:chime", "master", 0, 100, 0, 1, 1))
            && parses(server, source, Effects.spawnParticles("minecraft:overworld", "modjs_test:spark", 0, 101, 0, 3, 0.1, 0.1, 0.1, 0.01, false)));
        check("sounds and particles: Utils plays the script sound and spawns the script particle", Boolean.TRUE.equals(script(
            "Utils.playSound('minecraft:overworld', 'modjs_test:chime', 0, 100, 0, 1, 1.2) && Utils.spawnParticles('minecraft:overworld', 'modjs_test:spark', 0, 101, 0, 3)")));

        com.itmecasey.modjs.pack.GeneratedData assets = new com.itmecasey.modjs.pack.GeneratedData();
        assets.putBytes("modjs_test", "textures/particle/spark_0.png", new byte[] {1});
        assets.putBytes("modjs_test", "textures/particle/spark_1.png", new byte[] {1});
        com.itmecasey.modjs.registry.RegistryManager.writeAssets(assets);
        String sounds = text(assets.get("modjs_test", "sounds.json"));
        check("sounds: sounds.json lists both sounds with their options and the subtitle key", sounds.contains("\"chime\"") && sounds.contains("\"rustle\"")
            && sounds.contains("modjs_test:rustle_a") && sounds.contains("modjs_test:rustle_b") && sounds.contains("\"stream\": true")
            && sounds.contains("subtitles.modjs_test.chime") && sounds.contains("0.8"));
        String particles = text(assets.get("modjs_test", "particles/spark.json"));
        check("particles: particles/spark.json lists the pack's frames", particles.contains("modjs_test:spark_0") && particles.contains("modjs_test:spark_1"));
        String lang = text(assets.get("modjs_test", "lang/en_us.json"));
        check("lang: the subtitle, the death message and the enchantment name are written", lang.contains("subtitles.modjs_test.chime") && lang.contains("death.attack.modjs_test_frostbite")
            && lang.contains("%1$s froze solid") && lang.contains("enchantment.modjs_test.frostbite_touch"));
        check("data: the damage type and enchantment files were generated for the server pack",
            com.itmecasey.modjs.pack.GeneratedData.SERVER.has("modjs_test", "damage_type/frostbite.json")
                && com.itmecasey.modjs.pack.GeneratedData.SERVER.has("modjs_test", "enchantment/frostbite_touch.json"));

        var damageTypes = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE);
        var frostbite = damageTypes.get(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE, Identifier.parse("modjs_test:frostbite"))).orElse(null);
        check("damage types: the script damage type is in the server's registry with its fields", frostbite != null && frostbite.value().msgId().equals("modjs_test_frostbite")
            && frostbite.value().scaling() == net.minecraft.world.damagesource.DamageScaling.NEVER && Math.abs(frostbite.value().exhaustion() - 0.1f) < 1.0e-6
            && frostbite.value().effects() == net.minecraft.world.damagesource.DamageEffects.FREEZING);

        var enchantments = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
        var touch = enchantments.get(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENCHANTMENT, Identifier.parse("modjs_test:frostbite_touch"))).orElse(null);
        check("enchantments: the script enchantment decoded from its data with its fields", touch != null && touch.value().getMaxLevel() == 3 && touch.value().getWeight() == 5
            && touch.value().definition().maxCost().base() == 21 && touch.value().matchingSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND)
            && !touch.value().matchingSlot(net.minecraft.world.entity.EquipmentSlot.HEAD));
        check("enchantments: it supports swords, excludes sharpness and carries a damage and an attribute effect", touch != null
            && new net.minecraft.world.item.ItemStack(Items.IRON_SWORD).is(touch.value().getSupportedItems())
            && !new net.minecraft.world.item.ItemStack(Items.STICK).is(touch.value().getSupportedItems())
            && touch.value().exclusiveSet().stream().anyMatch(h -> h.is(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS))
            && touch.value().effects().has(net.minecraft.world.item.enchantment.EnchantmentEffectComponents.DAMAGE)
            && touch.value().effects().has(net.minecraft.world.item.enchantment.EnchantmentEffectComponents.ATTRIBUTES));
        check("enchantments: it is in the enchanting table and trade tags", touch != null && touch.is(net.minecraft.tags.EnchantmentTags.IN_ENCHANTING_TABLE)
            && touch.is(net.minecraft.tags.EnchantmentTags.TRADEABLE));
        if (touch != null) {
            var stack = new net.minecraft.world.item.ItemStack(Items.IRON_SWORD);
            stack.enchant(touch, 2);
            check("enchantments: a sword takes the enchantment at level 2", net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(touch, stack) == 2);
        }

        server.getCommands().performPrefixedCommand(source, "summon minecraft:pig 8 101 8");
        net.minecraft.world.entity.animal.pig.Pig pig = level.getEntitiesOfClass(net.minecraft.world.entity.animal.pig.Pig.class, new AABB(6, 99, 6, 10, 105, 10)).stream().findFirst().orElse(null);
        check("damage types: a test pig was summoned", pig != null);
        if (pig == null) {
            return;
        }
        pig.setNoAi(true);
        com.itmecasey.modjs.script.ModJSContextFactory.INSTANCE.call(cx -> {
            ScriptableObject.putProperty(ScriptManager.of(ScriptType.SERVER).scope(), "damagePig", Context.javaToJS(pig, ScriptManager.of(ScriptType.SERVER).scope()));
            return null;
        });
        // selftest.js has an EntityEvents.hurt handler that doubles every amount, so a hit of 3 takes 6
        float before = pig.getHealth();
        check("damage types: Utils.hurt hurts an entity with the script damage type", Boolean.TRUE.equals(script("Utils.hurt(damagePig, 'modjs_test:frostbite', 1)"))
            && Math.abs(before - pig.getHealth() - 2.0f) < 1.0e-4);
        pig.invulnerableTime = 0;
        check("damage types: Utils.hurt also takes a vanilla damage type and an attacker", Boolean.TRUE.equals(script("Utils.hurt(damagePig, 'magic', 0.5, null)")));
        pig.invulnerableTime = 0;
        check("damage types: Utils.hurt with an unknown damage type reports it", Boolean.TRUE.equals(script(
            "try { Utils.hurt(damagePig, 'modjs_test:missing', 1); false } catch (e) { String(e).indexOf('Unknown damage type') >= 0 }")));
        pig.invulnerableTime = 0;
        script("Utils.hurt(damagePig, 'modjs_test:frostbite', 100)");
        var killing = pig.getLastDamageSource();
        var message = killing == null ? null : killing.getLocalizedDeathMessage(pig);
        check("damage types: the kill is reported with the death message key", pig.isDeadOrDying() && killing.getMsgId().equals("modjs_test_frostbite")
            && message.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents tc && tc.getKey().equals("death.attack.modjs_test_frostbite"));
        pig.discard();
    }

    /** Blocks with state properties declared in startup scripts: the block class, the default state, reading and writing states from scripts, and the generated blockstate. */
    private static void sidedAccessChecks(ServerLevel level) {
        var block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(Identifier.parse("modjs_test:sided_machine")).orElse(null);
        check("sided access: the block with sides is registered", block != null);
        if (block == null) {
            return;
        }
        BlockPos pos = new BlockPos(14, 100, 14);
        level.setBlock(pos, block.defaultBlockState(), 3);
        var machine = level.getBlockEntity(pos);
        check("sided access: the block entity is a sided container", machine instanceof net.minecraft.world.WorldlyContainer);
        if (!(machine instanceof net.minecraft.world.WorldlyContainer sided)) {
            return;
        }
        var expected = java.util.Map.of(net.minecraft.core.Direction.UP, new int[] {0, 2}, net.minecraft.core.Direction.DOWN, new int[] {1, 2},
            net.minecraft.core.Direction.NORTH, new int[] {0, 1}, net.minecraft.core.Direction.SOUTH, new int[0],
            net.minecraft.core.Direction.EAST, new int[] {0}, net.minecraft.core.Direction.WEST, new int[] {1});
        boolean slotsMatch = true;
        boolean handlerSizesMatch = true;
        for (var entry : expected.entrySet()) {
            slotsMatch &= java.util.Arrays.equals(sided.getSlotsForFace(entry.getKey()), entry.getValue());
            var handler = net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.SIDED.find(level, pos, entry.getKey());
            handlerSizesMatch &= slotCount(handler) == entry.getValue().length;
        }
        check("sided access: every face of the container exposes the configured slots", slotsMatch);
        check("sided access: the item handler of every face has the configured number of slots", handlerSizesMatch);

        var cobble = net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(Items.COBBLESTONE);
        var dirt = net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(Items.DIRT);
        var east = net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.SIDED.find(level, pos, net.minecraft.core.Direction.EAST);
        var west = net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.SIDED.find(level, pos, net.minecraft.core.Direction.WEST);
        var south = net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.SIDED.find(level, pos, net.minecraft.core.Direction.SOUTH);
        var up = net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.SIDED.find(level, pos, net.minecraft.core.Direction.UP);
        check("sided access: a handler takes an accepted item into its listed slot", handlerInsert(east, cobble, 3) == 3
            && sided.getItem(0).is(Items.COBBLESTONE) && sided.getItem(0).getCount() == 3);
        check("sided access: a handler refuses an item the slot does not accept", handlerInsert(east, dirt, 1) == 0 && sided.getItem(2).isEmpty());
        check("sided access: a handler refuses to fill an output slot", handlerInsert(west, cobble, 1) == 0 && sided.getItem(1).isEmpty());
        check("sided access: a face with no slots takes nothing", handlerInsert(south, cobble, 1) == 0 && sided.getItem(0).getCount() == 3);
        check("sided access: the top face reaches the unrestricted slot too", handlerInsert(up, dirt, 2) == 2 && sided.getItem(2).is(Items.DIRT) && sided.getItem(2).getCount() == 2);
        check("sided access: a handler cannot take items out of a noExtract slot", handlerExtract(up, dirt, 2) == 0 && sided.getItem(2).getCount() == 2);
        check("sided access: a handler takes items out of an exposed slot", handlerExtract(up, cobble, 2) == 2 && sided.getItem(0).getCount() == 1);
        check("sided access: an output slot can be emptied through its face", extractFromOutput(sided, west) == 2);
        for (int slot = 0; slot < sided.getContainerSize(); slot++) {
            sided.setItem(slot, net.minecraft.world.item.ItemStack.EMPTY);
        }

        // A real hopper above fills the machine through its top face: cobblestone to slot 0, other items to slot 2.
        BlockPos above = pos.above();
        level.setBlock(above, Blocks.HOPPER.defaultBlockState(), 3);
        var topHopper = (net.minecraft.world.level.block.entity.HopperBlockEntity) level.getBlockEntity(above);
        topHopper.setItem(0, new net.minecraft.world.item.ItemStack(Items.COBBLESTONE, 2));
        topHopper.setItem(1, new net.minecraft.world.item.ItemStack(Items.DIRT, 1));
        tickHopper(level, above, topHopper);
        check("sided access: a real hopper above pushes into the top face's slots", sided.getItem(0).is(Items.COBBLESTONE) && sided.getItem(0).getCount() == 2
            && sided.getItem(2).is(Items.DIRT) && sided.getItem(2).getCount() == 1 && sided.getItem(1).isEmpty() && topHopper.isEmpty());
        level.setBlock(above, Blocks.AIR.defaultBlockState(), 3);

        // A real hopper below pulls only what the bottom face exposes and lets the noExtract slot be.
        sided.setItem(1, new net.minecraft.world.item.ItemStack(Items.DIAMOND, 3));
        BlockPos below = pos.below();
        level.setBlock(below, Blocks.HOPPER.defaultBlockState(), 3);
        var bottomHopper = (net.minecraft.world.level.block.entity.HopperBlockEntity) level.getBlockEntity(below);
        tickHopper(level, below, bottomHopper);
        int diamonds = 0;
        int dirtInHopper = 0;
        for (int i = 0; i < bottomHopper.getContainerSize(); i++) {
            diamonds += bottomHopper.getItem(i).is(Items.DIAMOND) ? bottomHopper.getItem(i).getCount() : 0;
            dirtInHopper += bottomHopper.getItem(i).is(Items.DIRT) ? bottomHopper.getItem(i).getCount() : 0;
        }
        check("sided access: a real hopper below pulls the output slot's items", diamonds == 3 && sided.getItem(1).isEmpty());
        check("sided access: a real hopper below leaves the noExtract slot and the slot the bottom does not list", dirtInHopper == 0
            && sided.getItem(2).is(Items.DIRT) && sided.getItem(0).getCount() == 2);
        level.setBlock(below, Blocks.AIR.defaultBlockState(), 3);
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
    }

    private static void tickHopper(ServerLevel level, BlockPos pos, net.minecraft.world.level.block.entity.HopperBlockEntity hopper) {
        for (int i = 0; i < 80; i++) {
            net.minecraft.world.level.block.entity.HopperBlockEntity.pushItemsTick(level, pos, level.getBlockState(pos), hopper);
        }
    }

    private static int slotCount(net.fabricmc.fabric.api.transfer.v1.storage.Storage<net.fabricmc.fabric.api.transfer.v1.item.ItemVariant> storage) {
        if (storage == null) {
            return 0;
        }
        int count = 0;
        for (var view : storage) {
            count++;
        }
        return storage instanceof net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage<?> slotted ? slotted.getSlotCount() : count;
    }

    private static int handlerInsert(net.fabricmc.fabric.api.transfer.v1.storage.Storage<net.fabricmc.fabric.api.transfer.v1.item.ItemVariant> handler,
                                     net.fabricmc.fabric.api.transfer.v1.item.ItemVariant resource, int amount) {
        try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            int inserted = handler == null ? 0 : (int) handler.insert(resource, amount, tx);
            tx.commit();
            return inserted;
        }
    }

    private static int handlerExtract(net.fabricmc.fabric.api.transfer.v1.storage.Storage<net.fabricmc.fabric.api.transfer.v1.item.ItemVariant> handler,
                                      net.fabricmc.fabric.api.transfer.v1.item.ItemVariant resource, int amount) {
        try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            int extracted = handler == null ? 0 : (int) handler.extract(resource, amount, tx);
            tx.commit();
            return extracted;
        }
    }

    /** Fills the output slot as a script would and takes it out through the west face. */
    private static int extractFromOutput(net.minecraft.world.WorldlyContainer sided,
                                         net.fabricmc.fabric.api.transfer.v1.storage.Storage<net.fabricmc.fabric.api.transfer.v1.item.ItemVariant> west) {
        sided.setItem(1, new net.minecraft.world.item.ItemStack(Items.DIAMOND, 2));
        int taken = handlerExtract(west, net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(Items.DIAMOND), 2);
        return taken;
    }

    private static void blockStateChecks(ServerLevel level) {
        Identifier cropId = Identifier.parse("modjs_test:state_crop");
        var crop = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(cropId).orElse(null);
        check("block states: the block with properties is registered", crop != null);
        if (crop == null) {
            return;
        }
        var defaults = crop.defaultBlockState();
        java.util.List<String> names = defaults.getProperties().stream().map(p -> p.getName()).sorted().toList();
        check("block states: the block has the three properties", names.equals(java.util.List.of("age", "lit", "mode")));
        check("block states: the default state holds the default values", describe(defaults).equals("age=0,lit=false,mode=idle"));
        check("block states: every combination is a state", crop.getStateDefinition().getPossibleStates().size() == 24);
        var machine = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(Identifier.parse("modjs_test:state_machine")).orElse(null);
        check("block states: an orientable block keeps facing next to its own property", machine != null
            && machine.defaultBlockState().getProperties().stream().map(p -> p.getName()).sorted().toList().equals(java.util.List.of("facing", "running"))
            && machine.getStateDefinition().getPossibleStates().size() == 8);

        ScriptManager manager = ScriptManager.of(ScriptType.SERVER);
        com.itmecasey.modjs.script.ModJSContextFactory.INSTANCE.call(cx -> {
            ScriptableObject.putProperty(manager.scope(), "statesWorld", Context.javaToJS(
                new com.itmecasey.modjs.worldcraft.LevelJS(new com.itmecasey.modjs.worldcraft.WorldCraftAdapters.Level(level)), manager.scope()));
            return null;
        });
        check("block states: setBlock with a state string reads back through getBlock", "2|true|idle".equals(String.valueOf(script(
            "statesWorld.setBlock(10, 100, 10, 'modjs_test:state_crop[age=2,lit=true]');"
            + " const placed = statesWorld.getBlock(10, 100, 10); [placed.properties.age, placed.properties.lit, placed.properties.mode].join('|')"))));
        check("block states: the state in the world matches", describe(level.getBlockState(new BlockPos(10, 100, 10))).equals("age=2,lit=true,mode=idle"));
        check("block states: setBlockProperty changes one property and keeps the others", Boolean.TRUE.equals(script(
            "statesWorld.setBlockProperty(10, 100, 10, 'age', 3) && statesWorld.setBlockProperty(10, 100, 10, 'mode', 'active')"))
            && describe(level.getBlockState(new BlockPos(10, 100, 10))).equals("age=3,lit=true,mode=active"));
        check("block states: setBlockProperty takes a boolean and reports no change for the same value", Boolean.TRUE.equals(script(
            "statesWorld.setBlockProperty(10, 100, 10, 'lit', false) && !statesWorld.setBlockProperty(10, 100, 10, 'lit', false)"))
            && describe(level.getBlockState(new BlockPos(10, 100, 10))).equals("age=3,lit=false,mode=active"));
        check("block states: an unknown property is an error that lists the properties", Boolean.TRUE.equals(script(
            "try { statesWorld.setBlockProperty(10, 100, 10, 'size', 1); false } catch (e) { String(e).indexOf(\"no property 'size'\") >= 0 && String(e).indexOf('age') >= 0 }")));
        check("block states: an invalid value is an error that lists the values", Boolean.TRUE.equals(script(
            "try { statesWorld.setBlockProperty(10, 100, 10, 'age', 9); false } catch (e) { String(e).indexOf(\"'9' is not a value of property 'age'\") >= 0 && String(e).indexOf('[0, 1, 2, 3]') >= 0 }"))
            && Boolean.TRUE.equals(script(
            "try { statesWorld.setBlockProperty(10, 100, 10, 'mode', 'gone'); false } catch (e) { String(e).indexOf('is not a value of property') >= 0 }"))
            && describe(level.getBlockState(new BlockPos(10, 100, 10))).equals("age=3,lit=false,mode=active"));
        check("block states: setBlockProperty works on a vanilla block's property too", Boolean.TRUE.equals(script(
            "statesWorld.setBlock(11, 100, 10, 'minecraft:wheat[age=1]'); statesWorld.setBlockProperty(11, 100, 10, 'age', 5) && statesWorld.getBlock(11, 100, 10).properties.age === '5'")));
        level.setBlock(new BlockPos(11, 100, 10), Blocks.AIR.defaultBlockState(), 3);
        script("statesWorld.setBlock(10, 100, 10, 'modjs_test:state_machine[facing=east,running=true]')");
        check("block states: an orientable block takes facing and its property in one state string", describe(level.getBlockState(new BlockPos(10, 100, 10))).equals("facing=east,running=true"));
        level.setBlock(new BlockPos(10, 100, 10), Blocks.AIR.defaultBlockState(), 3);

        com.itmecasey.modjs.pack.GeneratedData assets = new com.itmecasey.modjs.pack.GeneratedData();
        com.itmecasey.modjs.registry.RegistryManager.writeAssets(assets);
        String cropState = text(assets.get("modjs_test", "blockstates/state_crop.json"));
        check("block states: the generated blockstate lists every state and the models they use", cropState.contains("age=0,lit=false,mode=idle") && cropState.contains("age=3,lit=true,mode=broken")
            && cropState.contains("modjs_test:block/state_crop_ripe") && cropState.contains("modjs_test:block/state_crop_state_1") && cropState.contains("modjs_test:block/state_crop\""));
        check("block states: the texture model for lit states is generated", text(assets.get("modjs_test", "models/block/state_crop_state_1.json")).contains("state_crop_lit"));
        String machineState = text(assets.get("modjs_test", "blockstates/state_machine.json"));
        check("block states: the orientable blockstate keeps the facing rotations with the property", machineState.contains("facing=east,running=true") && machineState.contains("\"y\": 90"));
    }

    private static String idAt(ServerLevel level, int x, int y, int z) {
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(new BlockPos(x, y, z)).getBlock()).toString();
    }

    private static int solidCount(ServerLevel level, int x, int y, int z, int sx, int sy, int sz) {
        int count = 0;
        for (int dx = 0; dx < sx; dx++) {
            for (int dy = 0; dy < sy; dy++) {
                for (int dz = 0; dz < sz; dz++) {
                    if (!level.getBlockState(new BlockPos(x + dx, y + dy, z + dz)).isAir()) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    /** world.placeStructure and structureSize: a template built in the world, placed again with rotation, mirror, integrity and air options. */
    private static void structureChecks(MinecraftServer server, ServerLevel level) {
        final int ox = 20;
        final int oz = 20;
        // the world is new every run: clear the whole test area first so natural terrain or trees cannot sit inside the boxes the checks count
        for (int cx = ox - 1; cx <= ox + 6; cx++) {
            for (int cy = 104; cy <= 140; cy++) {
                for (int cz = oz - 1; cz <= oz + 6; cz++) {
                    level.setBlock(new BlockPos(cx, cy, cz), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        // a 3 x 2 x 4 template: stone at 0,0,0, an oak log at 2,0,0, gold at 0,0,3, glass at 1,1,1, the rest air
        var air = Blocks.AIR.defaultBlockState();
        for (int dx = 0; dx < 3; dx++) {
            for (int dy = 0; dy < 2; dy++) {
                for (int dz = 0; dz < 4; dz++) {
                    level.setBlock(new BlockPos(ox + dx, 104 + dy, oz + dz), air, 3);
                }
            }
        }
        level.setBlock(new BlockPos(ox, 104, oz), Blocks.STONE.defaultBlockState(), 3);
        level.setBlock(new BlockPos(ox + 2, 104, oz), Blocks.OAK_LOG.defaultBlockState(), 3);
        level.setBlock(new BlockPos(ox, 104, oz + 3), Blocks.GOLD_BLOCK.defaultBlockState(), 3);
        level.setBlock(new BlockPos(ox + 1, 105, oz + 1), Blocks.GLASS.defaultBlockState(), 3);
        Identifier id = Identifier.parse("modjs_test:ruins");
        var template = server.getStructureManager().getOrCreate(id);
        template.fillFromWorld(level, new BlockPos(ox, 104, oz), new net.minecraft.core.Vec3i(3, 2, 4), false, java.util.List.of());
        for (int dx = 0; dx < 3; dx++) {
            for (int dy = 0; dy < 2; dy++) {
                for (int dz = 0; dz < 4; dz++) {
                    level.setBlock(new BlockPos(ox + dx, 104 + dy, oz + dz), air, 3);
                }
            }
        }

        ScriptManager manager = ScriptManager.of(ScriptType.SERVER);
        com.itmecasey.modjs.script.ModJSContextFactory.INSTANCE.call(cx -> {
            ScriptableObject.putProperty(manager.scope(), "structWorld", Context.javaToJS(
                new com.itmecasey.modjs.worldcraft.LevelJS(new com.itmecasey.modjs.worldcraft.WorldCraftAdapters.Level(level)), manager.scope()));
            return null;
        });
        check("structures: structureSize matches the template", "3,2,4".equals(String.valueOf(script("const sz = structWorld.structureSize('modjs_test:ruins'); [sz.x, sz.y, sz.z].join(',')"))));
        check("structures: a vanilla structure has a size too", Boolean.TRUE.equals(script("structWorld.structureSize('minecraft:igloo/top').x > 0")));

        check("structures: placing returns true", Boolean.TRUE.equals(script("structWorld.placeStructure('modjs_test:ruins', " + ox + ", 110, " + oz + ")")));
        check("structures: the blocks read back at the template's offsets", idAt(level, ox, 110, oz).equals("minecraft:stone") && idAt(level, ox + 2, 110, oz).equals("minecraft:oak_log")
            && idAt(level, ox, 110, oz + 3).equals("minecraft:gold_block") && idAt(level, ox + 1, 111, oz + 1).equals("minecraft:glass") && solidCount(level, ox, 110, oz, 3, 2, 4) == 4);

        script("structWorld.placeStructure('modjs_test:ruins', " + ox + ", 116, " + oz + ", { rotation: 90 })");
        // turned 90 degrees clockwise the template is 4 wide and 3 deep, and its minimum corner is still the position:
        // (x, z) goes to (-z, x), so stone 0,0 -> 3,0; the log 2,0 -> 3,2; the gold 0,3 -> 0,0
        check("structures: rotation 90 moves the blocks", idAt(level, ox + 3, 116, oz).equals("minecraft:stone") && idAt(level, ox + 3, 116, oz + 2).equals("minecraft:oak_log")
            && idAt(level, ox, 116, oz).equals("minecraft:gold_block") && solidCount(level, ox, 116, oz, 4, 2, 3) == 4);

        script("structWorld.placeStructure('modjs_test:ruins', " + ox + ", 122, " + oz + ", { integrity: 0 })");
        check("structures: integrity 0 places nothing", solidCount(level, ox, 122, oz, 4, 2, 4) == 0);

        script("structWorld.placeStructure('modjs_test:ruins', " + ox + ", 128, " + oz + ", { integrity: 0.5, seed: 5 })");
        script("structWorld.placeStructure('modjs_test:ruins', " + ox + ", 134, " + oz + ", { integrity: 0.5, seed: 5 })");
        boolean same = true;
        for (int dx = 0; dx < 3; dx++) {
            for (int dy = 0; dy < 2; dy++) {
                for (int dz = 0; dz < 4; dz++) {
                    same &= idAt(level, ox + dx, 128 + dy, oz + dz).equals(idAt(level, ox + dx, 134 + dy, oz + dz));
                }
            }
        }
        check("structures: the same seed gives the same pattern", same);

        script("structWorld.placeStructure('modjs_test:ruins', " + ox + ", 140, " + oz + ", { mirror: 'left_right' })");
        // left_right flips z: gold 0,3 -> 0,0; stone 0,0 -> 0,3; the log 2,0 -> 2,3
        check("structures: mirror left_right flips the blocks", idAt(level, ox, 140, oz).equals("minecraft:gold_block") && idAt(level, ox, 140, oz + 3).equals("minecraft:stone")
            && idAt(level, ox + 2, 140, oz + 3).equals("minecraft:oak_log"));

        level.setBlock(new BlockPos(ox + 1, 146, oz), Blocks.DIRT.defaultBlockState(), 3);
        level.setBlock(new BlockPos(ox + 1, 152, oz), Blocks.DIRT.defaultBlockState(), 3);
        script("structWorld.placeStructure('modjs_test:ruins', " + ox + ", 146, " + oz + ", { replaceAir: false })");
        script("structWorld.placeStructure('modjs_test:ruins', " + ox + ", 152, " + oz + ")");
        check("structures: replaceAir false keeps blocks where the template has air, true clears them", idAt(level, ox + 1, 146, oz).equals("minecraft:dirt")
            && idAt(level, ox, 146, oz).equals("minecraft:stone") && idAt(level, ox + 1, 152, oz).equals("minecraft:air"));

        check("structures: an unknown id throws a clear error", Boolean.TRUE.equals(script(
            "try { structWorld.placeStructure('modjs_test:nope', 20, 110, 20); false } catch (e) { String(e).indexOf(\"Unknown structure 'modjs_test:nope'\") >= 0 }"))
            && Boolean.TRUE.equals(script("try { structWorld.structureSize('modjs_test:nope'); false } catch (e) { String(e).indexOf('Unknown structure') >= 0 }")));
        check("structures: an unloaded area throws and places nothing", Boolean.TRUE.equals(script(
            "try { structWorld.placeStructure('modjs_test:ruins', 5000, 110, 5000); false } catch (e) { String(e).indexOf('not loaded') >= 0 && String(e).indexOf('forceLoad') >= 0 }")));
        check("structures: a bad option throws", Boolean.TRUE.equals(script(
            "try { structWorld.placeStructure('modjs_test:ruins', 20, 110, 20, { rotation: 45 }); false } catch (e) { String(e).indexOf('rotation must be 0, 90, 180 or 270') >= 0 }")));

        // a structure file served by the script pack (GeneratedData) is found by the template manager after the resources reload
        try {
            var tag = template.save(new net.minecraft.nbt.CompoundTag());
            var bytes = new java.io.ByteArrayOutputStream();
            net.minecraft.nbt.NbtIo.writeCompressed(tag, bytes);
            com.itmecasey.modjs.pack.GeneratedData.SERVER.putBytes("modjs_test", com.itmecasey.modjs.format.DataFolders.structure() + "/packed.nbt", bytes.toByteArray());
            server.getStructureManager().onResourceManagerReload(server.getResourceManager());
            check("structures: a .nbt in the script pack's data is found by the template manager", "3,2,4".equals(String.valueOf(script(
                "const pk = structWorld.structureSize('modjs_test:packed'); [pk.x, pk.y, pk.z].join(',')"))));
        } catch (java.io.IOException e) {
            check("structures: a .nbt in the script pack's data is found by the template manager", false);
        } finally {
            com.itmecasey.modjs.pack.GeneratedData.SERVER.remove("modjs_test", com.itmecasey.modjs.format.DataFolders.structure() + "/packed.nbt");
            server.getStructureManager().remove(id);
        }

        for (int y = 104; y <= 153; y++) {
            for (int dx = 0; dx < 4; dx++) {
                for (int dz = 0; dz < 4; dz++) {
                    level.setBlock(new BlockPos(ox + dx, y, oz + dz), air, 3);
                }
            }
        }
    }

    private static String describe(net.minecraft.world.level.block.state.BlockState state) {
        return state.getProperties().stream().sorted(java.util.Comparator.comparing(p -> p.getName()))
            .map(p -> p.getName() + "=" + propertyValue(state, p)).collect(java.util.stream.Collectors.joining(","));
    }

    private static <T extends Comparable<T>> String propertyValue(net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.block.state.properties.Property<T> property) {
        return property.getName(state.getValue(property));
    }

    private static String text(byte[] bytes) {
        return bytes == null ? "" : new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
    }

    /** Recipe types registered from startup scripts: registries, recipes loaded into the recipe manager, removal by type, and the lookups machines use. */
    private static void recipeTypeChecks(MinecraftServer server, ServerLevel level) {
        Identifier crushing = Identifier.parse("modjs_test:crushing");
        Identifier washing = Identifier.parse("modjs_test:washing");
        var registries = net.minecraft.core.registries.BuiltInRegistries.RECIPE_TYPE;
        check("recipe types: the script types are in the recipe type and serializer registries", registries.containsKey(crushing) && registries.containsKey(washing)
            && net.minecraft.core.registries.BuiltInRegistries.RECIPE_SERIALIZER.containsKey(crushing)
            && net.minecraft.core.registries.BuiltInRegistries.RECIPE_SERIALIZER.containsKey(washing));
        java.util.Map<String, com.itmecasey.modjs.registry.ScriptMachineRecipe> loaded = new java.util.TreeMap<>();
        for (var holder : server.getRecipeManager().getRecipes()) {
            if (holder.value() instanceof com.itmecasey.modjs.registry.ScriptMachineRecipe recipe) {
                loaded.put(holder.id().identifier().toString(), recipe);
            }
        }
        check("recipe types: the recipes a script added are in the running recipe manager", loaded.keySet().equals(java.util.Set.of(
            "modjs_test:crush_gravel", "modjs_test:crush_big", "modjs_test:crush_logs")));
        var gravel = loaded.get("modjs_test:crush_gravel");
        check("recipe types: a recipe holds its parsed data", gravel != null && gravel.data().time() == 100 && gravel.data().ingredients().size() == 1
            && gravel.data().ingredients().get(0).item().equals("minecraft:cobblestone") && gravel.data().ingredients().get(0).count() == 2
            && gravel.data().results().get(0).id().equals("minecraft:gravel") && gravel.data().results().get(0).count() == 2
            && gravel.data().data().get("xp").getAsInt() == 3 && gravel.getType() == gravel.kind().type());
        var logs = loaded.get("modjs_test:crush_logs");
        check("recipe types: removal by type took the washing recipe out and replaceOutput rewrote a recipe of the type", logs != null
            && logs.data().results().get(1).id().equals("minecraft:sand") && logs.data().results().get(1).chance() == 0.5
            && logs.data().ingredients().get(0).isTag() && logs.data().ingredients().get(1).count() == 2
            && server.getRecipeManager().getRecipes().stream().noneMatch(h -> h.id().identifier().toString().equals("modjs_test:wash_sand")));
        if (gravel != null) {
            check("recipe types: the recipe matches stacks through the recipe API", gravel.matches(
                new net.minecraft.world.item.crafting.SingleRecipeInput(new net.minecraft.world.item.ItemStack(Items.COBBLESTONE, 2)), level)
                && !gravel.matches(new net.minecraft.world.item.crafting.SingleRecipeInput(new net.minecraft.world.item.ItemStack(Items.COBBLESTONE, 1)), level)
                && gravel.assemble(new net.minecraft.world.item.crafting.SingleRecipeInput(new net.minecraft.world.item.ItemStack(Items.COBBLESTONE, 2)))
                    .is(Items.GRAVEL));
            var ops = server.registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE);
            var encoded = net.minecraft.world.item.crafting.Recipe.CODEC.encodeStart(ops, gravel).result().orElse(null);
            var decoded = encoded == null ? null : net.minecraft.world.item.crafting.Recipe.CODEC.parse(ops, encoded).result().orElse(null);
            check("recipe types: the serializer codec round trips through JSON", encoded != null && decoded instanceof com.itmecasey.modjs.registry.ScriptMachineRecipe back
                && back.data().equals(gravel.data()));
            var buf = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), server.registryAccess());
            net.minecraft.world.item.crafting.Recipe.STREAM_CODEC.encode(buf, gravel);
            check("recipe types: the stream codec round trips", net.minecraft.world.item.crafting.Recipe.STREAM_CODEC.decode(buf)
                instanceof com.itmecasey.modjs.registry.ScriptMachineRecipe back && back.data().equals(gravel.data()));
        }

        check("recipe types: Utils.findRecipe returns the plain recipe object for matching items", Boolean.TRUE.equals(script(
            "const r = Utils.findRecipe('modjs_test:crushing', ['minecraft:cobblestone*2']);"
            + " r !== null && r.id === 'modjs_test:crush_gravel' && r.type === 'modjs_test:crushing' && r.time === 100 && r.ingredients[0].id === 'minecraft:cobblestone'"
            + " && r.ingredients[0].count === 2 && r.results[0].id === 'minecraft:gravel' && r.results[0].count === 2 && r.results[0].chance === 1 && r.data.xp === 3 && r.data.tier === 'basic'")));
        check("recipe types: the first match by recipe id wins and extra items do not matter", Boolean.TRUE.equals(script(
            "Utils.findRecipe('modjs_test:crushing', ['minecraft:dirt', 'minecraft:cobblestone*5', '', null]).id === 'modjs_test:crush_big'"
            + " && Utils.findRecipe('modjs_test:crushing', ['minecraft:cobblestone*3', 'minecraft:cobblestone*3']).id === 'modjs_test:crush_big'")));
        check("recipe types: tags in the game match and counts are checked", Boolean.TRUE.equals(script(
            "const t = Utils.findRecipe('modjs_test:crushing', ['minecraft:birch_log', 'minecraft:stick*2']);"
            + " t !== null && t.id === 'modjs_test:crush_logs' && t.ingredients[0].tag === 'minecraft:logs' && t.results[1].id === 'minecraft:sand' && t.results[1].chance === 0.5")));
        check("recipe types: Utils.findRecipe returns null when nothing fits", Boolean.TRUE.equals(script(
            "Utils.findRecipe('modjs_test:crushing', ['minecraft:birch_log', 'minecraft:stick']) === null && Utils.findRecipe('modjs_test:crushing', ['minecraft:cobblestone']) === null"
            + " && Utils.findRecipe('modjs_test:crushing', []) === null && Utils.findRecipe('modjs_test:crushing', ['minecraft:stone*64']) === null")));
        check("recipe types: Utils.recipesOfType is a real array in id order", Boolean.TRUE.equals(script(
            "const all = Utils.recipesOfType('modjs_test:crushing');"
            + " Array.isArray(all) && all.length === 3 && all.map(x => x.id).join(',') === 'modjs_test:crush_big,modjs_test:crush_gravel,modjs_test:crush_logs'"
            + " && all[1].data.xp === 3 && Array.isArray(all[2].results) && Array.isArray(Utils.recipesOfType('modjs_test:washing')) && Utils.recipesOfType('modjs_test:washing').length === 0")));
        check("recipe types: an unknown type is reported", Boolean.TRUE.equals(script(
            "let reported = ''; try { Utils.findRecipe('modjs_test:nothing', ['minecraft:dirt']); } catch (e) { reported = String(e); } reported.indexOf('Unknown recipe type') >= 0")));
    }
}
