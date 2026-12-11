// startup_scripts: two scripted mobs. Put skins in modjs/assets/mypack/textures/entity/ (ruby_golem.png is 64x64, ruby_pig.png is 64x32);
// without a file ModJS draws a plain placeholder skin. Drops, spawns and events use the normal script APIs.
StartupEvents.registry('entity_type', event => {
  event.create('mypack:ruby_golem')
    .name('Ruby Golem')
    .ai('hostile')            // hostile, neutral, passive or none
    .model('humanoid')        // humanoid (zombie model, 64x64 skin) or pig (four legs, 64x32 skin)
    .size(0.8, 2.0)
    .health(40).speed(0.28).attackDamage(6).armor(4).knockbackResistance(0.5)
    .fireImmune()
    .spawnEgg(0xa31621, 0xf2c14e);

  event.create('mypack:ruby_pig')
    .name('Ruby Pig')
    .ai('passive').model('pig').category('creature')
    .size(0.9, 0.9).health(10)
    .spawnEgg('#ff5577', '#ffd0d8');
});

// server_scripts: what it drops, and a reaction when it is hurt
// ServerEvents.entityLootTables(event => event.add('mypack:ruby_golem', t => t.addPool(p => p.addItem('mypack:ruby'))));
// EntityEvents.hurt(e => { if (e.entityId === 'mypack:ruby_golem') e.setAmount(e.amount / 2); });

// A mob with its own Blockbench model and animations (files in modjs/assets/mypack/...), and AI you write:
StartupEvents.registry('entity_type', event => {
  event.create('mypack:crystal_beast')
    .geometry('mypack:models/entity/crystal_beast.geo.json')
    .texture('mypack:textures/entity/crystal_beast.png')
    .animations('mypack:animations/crystal_beast.animation.json')   // idle, walk and attack are found by name
    .size(1.4, 1.6).health(30).speed(0.3).attackDamage(5)
    .clearGoals()
    .goal(1, 'float')
    .goal(2, 'avoid', { type: 'minecraft:wolf', distance: 8, walkSpeed: 1.0, sprintSpeed: 1.4 })
    .goal(3, {                                            // chase and bite whatever it targets
      canUse: mob => mob.target != null,
      canContinue: mob => mob.target != null && mob.distanceTo(mob.target) < 24,
      tick: mob => {
        mob.lookAt(mob.target);
        mob.moveToEntity(mob.target, 1.2);
        if (mob.distanceTo(mob.target) < 2.2 && mob.age % 20 === 0) mob.attack(mob.target);
      },
      stop: mob => mob.stopMoving()
    })
    .goal(5, 'wander', { speed: 0.8 })
    .goal(6, 'look_at_player', { range: 10 })
    .target(1, 'hurt_by')
    .target(2, 'nearest', { type: 'minecraft:player', mustSee: true });
});

// Flying and swimming mobs
StartupEvents.registry('entity_type', event => {
  event.create('mypack:glow_moth').movement('fly').ai('passive').category('ambient').size(0.5, 0.4).health(4).speed(0.3).noSpawnEgg();
  event.create('mypack:reef_shark').movement('swim').ai('hostile').size(1.2, 0.6).health(24).speed(0.2).attackDamage(4)
    .target(2, 'nearest', { type: 'minecraft:cod', mustSee: false });   // hunts cod as well as players
});

// Natural spawning: where, how often, and which of the game's spawn rules applies
//   event.create('mypack:ruby_golem')....spawn({ biomes: '#minecraft:is_mountain', weight: 6, minCount: 1, maxCount: 2 });
//   event.create('mypack:glow_moth')....spawn({ biomes: ['minecraft:flower_forest', 'minecraft:meadow'], rule: 'any' });
//   event.create('mypack:reef_shark')....spawn({ biomes: '#minecraft:is_ocean', weight: 4 });   // rule 'water' by default for swimmers
