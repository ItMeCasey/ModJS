// A sound event, a particle type, a damage type and an enchantment, for the headless self test.
StartupEvents.registry('sound_event', e => {
  e.create('modjs_test:chime').subtitle('Chime').volume(0.8);
  e.create('modjs_test:rustle').variants('rustle_a', 'rustle_b').stream(true);
});

StartupEvents.registry('particle_type', e => {
  e.create('modjs_test:spark').alwaysShow(true).lifetime(30).gravity(0.02);
});

StartupEvents.registry('damage_type', e => {
  e.create('modjs_test:frostbite').exhaustion(0.1).scaling('never').effects('freezing')
    .messageId('modjs_test_frostbite').deathMessage('%1$s froze solid');
});

StartupEvents.registry('enchantment', e => {
  e.create('modjs_test:frostbite_touch').displayName('Frostbite Touch').maxLevel(3).weight(5).slots('mainhand')
    .supportedItems('#minecraft:enchantable/weapon').exclusiveWith('minecraft:sharpness')
    .damageBonus(1.0, 0.5).attribute(Platform.mcVersion.startsWith('26') ? 'minecraft:attack_speed' : 'minecraft:generic.attack_speed', 0.1, 0.05, 'multiply_base');
});
