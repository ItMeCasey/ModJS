package com.itmecasey.modjs.registry;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.fish.WaterAnimal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

/** Registers where a scripted entity may spawn naturally: the game's own spawn rules for monsters, animals, water animals or any ground. */
final class EntitySpawns {
    private EntitySpawns() {
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static void place(RegisterSpawnPlacementsEvent event, EntityType<?> type, EntityBuilderJS def) {
        if (def.spawns().isEmpty()) {
            return;
        }
        String rule = def.spawnRule();
        boolean water = rule.equals("water");
        event.register((EntityType) type, water ? SpawnPlacementTypes.IN_WATER : SpawnPlacementTypes.ON_GROUND,
            water ? Heightmap.Types.OCEAN_FLOOR : Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            (SpawnPlacements.SpawnPredicate) (t, level, reason, pos, random) -> check(rule, (EntityType) t, (ServerLevelAccessor) level, (EntitySpawnReason) reason, (BlockPos) pos, (RandomSource) random),
            RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static boolean check(String rule, EntityType type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        return switch (rule) {
            case "monster" -> Monster.checkMonsterSpawnRules(type, level, reason, pos, random);
            case "animal" -> Animal.checkAnimalSpawnRules(type, level, reason, pos, random);
            case "water" -> WaterAnimal.checkSurfaceWaterAnimalSpawnRules(type, level, reason, pos, random);
            default -> Mob.checkMobSpawnRules(type, level, reason, pos, random);
        };
    }
}
