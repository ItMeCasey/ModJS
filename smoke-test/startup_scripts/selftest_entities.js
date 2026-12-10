StartupEvents.registry('entity_type', e => {
  e.create('selftest_golem').name('Self Test Golem').ai('hostile').health(30).speed(0.3).attackDamage(5).size(0.8, 2.0)
    .spawnEgg(0x336699, '#ffcc00').spawn({ biomes: '#minecraft:is_overworld', weight: 3, minCount: 1, maxCount: 2 });
  e.create('selftest_pig').ai('passive').model('pig').category('creature').size(0.9, 0.9).health(8).noSpawnEgg();
});

StartupEvents.registry('entity_type', e => {
  e.create('selftest_ai').ai('none').clearGoals().health(12).size(0.6, 1.0).noSpawnEgg()
    .goal(1, 'panic', { speed: 2 })
    .goal(2, 'wander')
    .goal(3, 'avoid', { type: 'minecraft:zombie', distance: 6 })
    .goal(4, {
      canUse: m => { global.aiCalled = m.type; return m.age >= 0; },
      start: m => { global.aiStarted = (global.aiStarted || 0) + 1; },
      tick: m => { global.aiTicked = m.health; }
    })
    .target(1, 'hurt_by')
    .target(2, 'nearest', { type: 'minecraft:villager', mustSee: false });
});

StartupEvents.registry('entity_type', e => {
  e.create('selftest_flyer').movement('fly').ai('passive').category('creature').size(0.5, 0.5).health(6).speed(0.4).noSpawnEgg().spawn({ biomes: 'minecraft:plains', rule: 'any' });
  e.create('selftest_swimmer').movement('swim').ai('passive').size(0.8, 0.5).health(8).speed(0.15).noSpawnEgg().spawn({ weight: 5 });
});
