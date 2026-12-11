// Twerking: sneaking rapidly near trees or crops applies bonemeal growth around you.

(function () {
  const cfg = Config.register('twerk_grow', {
    enabled: Config.bool(true, { comment: 'Enable sneak-to-grow bonemeal effect' }),
    growTrees: Config.bool(true, { comment: 'Apply bonemeal to nearby saplings (#minecraft:saplings)' }),
    growCrops: Config.bool(true, { comment: 'Apply bonemeal to nearby crops (#minecraft:crops)' }),
    radius: Config.integer(3, { min: 1, max: 6, comment: 'Horizontal/vertical search radius in blocks' }),
    chance: Config.number(0.35, { min: 0.05, max: 1.0, comment: 'Chance (0.05-1.0) per nearby plant on each sneak' })
  });

  PlayerEvents.sneakStarted(event => {
    if (!cfg.enabled || !event.world) return;
    const world = event.world;
    const px = Math.floor(event.x);
    const py = Math.floor(event.y);
    const pz = Math.floor(event.z);
    const r = Math.min(6, Math.max(1, Number(cfg.radius) || 3));
    const chance = Math.min(1.0, Math.max(0.05, Number(cfg.chance) || 0.35));

    const targets = [];
    if (cfg.growTrees) {
      const saplings = world.findBlocksAround(px, py, pz, r, '#minecraft:saplings');
      for (let i = 0; i < saplings.length; i++) targets.push(saplings[i]);
    }
    if (cfg.growCrops) {
      const crops = world.findBlocksAround(px, py, pz, r, '#minecraft:crops');
      for (let i = 0; i < crops.length; i++) targets.push(crops[i]);
    }

    for (let i = 0; i < targets.length; i++) {
      const p = targets[i];
      if (Utils.rollChance(chance)) {
        if (world.bonemeal(p.x, p.y, p.z)) {
          Utils.spawnParticles(event.dimension, 'minecraft:happy_villager', p.x + 0.5, p.y + 0.5, p.z + 0.5, 4, 0.25, 0.25, 0.25, 0.02);
        }
      }
    }
  });
})();
