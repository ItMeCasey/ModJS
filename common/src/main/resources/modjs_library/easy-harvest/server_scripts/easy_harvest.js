// Easy Harvest: right-click mature crops to harvest and automatically replant.

(function () {
  const cfg = Config.register('easy_harvest', {
    enabled: Config.bool(true, { comment: 'Enable right-click crop harvesting and replanting' })
  });

  const MATURE_AGE = {
    'minecraft:wheat': '7',
    'minecraft:carrots': '7',
    'minecraft:potatoes': '7',
    'minecraft:beetroots': '3',
    'minecraft:nether_wart': '3'
  };

  Object.keys(MATURE_AGE).forEach(cropId => {
    const maxAge = MATURE_AGE[cropId];
    BlockEvents.rightClicked(cropId + '[age=' + maxAge + ']', event => {
      if (!cfg.enabled || !event.player) return;
      const x = event.x;
      const y = event.y;
      const z = event.z;
      if (event.breakBlock(x, y, z)) {
        event.world.setBlock(x, y, z, cropId + '[age=0]');
        event.cancel();
      }
    });
  });
})();
