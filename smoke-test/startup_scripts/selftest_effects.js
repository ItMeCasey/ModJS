// A mob effect with an attribute change and callbacks, and a potion that uses it and is brewed from awkward, for the headless self test.
StartupEvents.registry('mob_effect', e => {
  e.create('modjs_test:frost').displayName('Frost').category('harmful').color(0x88CCFF).instant(false)
    .attribute('minecraft:movement_speed', -0.15, 'multiply_base')
    .onTick(20, (entity, amplifier) => {
      global.frostTicks = (global.frostTicks || 0) + 1;
      global.frostAmplifier = amplifier;
    })
    .onApplied((entity, amplifier) => { global.frostApplied = (global.frostApplied || 0) + 1; })
    .onRemoved((entity, amplifier) => { global.frostRemoved = (global.frostRemoved || 0) + 1; });
});

StartupEvents.registry('potion', e => {
  e.create('modjs_test:frost_brew').displayName('Potion of Frost')
    .effect('modjs_test:frost', 1800, 0)
    .effect('minecraft:slowness', 200, 1)
    .brewedFrom('minecraft:awkward', 'minecraft:snowball');
});
