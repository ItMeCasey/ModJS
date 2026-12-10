// priority: 5
const extras = require('./lib/extras_util');
console.log('SELFTEST script: require loaded ' + extras.rareItem());

ServerEvents.advancements(e => e.add('modjs:selftest/root', {
  parent: 'minecraft:story/root', icon: 'minecraft:stick', title: 'Self test', description: 'Added by a script',
  criteria: { c: 'minecraft:impossible' },
  rewards: { experience: 1 }
}));

ServerEvents.lootDrops(e => {
  if (e.table !== 'minecraft:empty') console.log('SELFTEST script: lootDrops table ' + e.table);
  if (e.table.endsWith('spawn_bonus_chest')) e.add(extras.rareItem(), 3);
});
