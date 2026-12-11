// Fast Leaf Decay: rapidly decays unsupported leaves after a log is broken.

(function () {
  const cfg = Config.register('fast_leaf_decay', {
    enabled: Config.bool(true, { comment: 'Accelerate leaf decay when logs are chopped' }),
    delayTicks: Config.integer(6, { min: 2, max: 40, comment: 'Ticks to wait before decaying nearby leaves' }),
    radius: Config.integer(4, { min: 2, max: 6, comment: 'Leaf search radius around broken log' })
  });

  BlockEvents.broken('#minecraft:logs', event => {
    if (!cfg.enabled || !event.world) return;
    const world = event.world;
    const ox = event.x;
    const oy = event.y;
    const oz = event.z;
    const delay = Math.max(2, Number(cfg.delayTicks) || 6);
    const radius = Math.min(6, Math.max(2, Number(cfg.radius) || 4));

    Utils.runAfter(delay, () => {
      const leaves = world.findBlocksAround(ox, oy, oz, radius, '#minecraft:leaves');
      for (let i = 0; i < leaves.length; i++) {
        const p = leaves[i];
        const block = world.getBlock(p.x, p.y, p.z);
        if (!block) continue;
        if (block.properties && block.properties.persistent === 'true') continue;
        const nearbyLogs = world.findBlocksAround(p.x, p.y, p.z, 3, '#minecraft:logs');
        if (nearbyLogs.length === 0) {
          world.destroyBlock(p.x, p.y, p.z, true);
        }
      }
    });
  });
})();
